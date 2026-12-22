package com.javavisual.interp.java.eval

import com.javavisual.interp.java.ast.Builtin
import com.javavisual.interp.java.ast.CatchClause
import com.javavisual.interp.java.ast.CompilationUnit
import com.javavisual.interp.java.ast.Expr
import com.javavisual.interp.java.ast.MethodDecl
import com.javavisual.interp.java.ast.Stmt
import com.javavisual.interp.java.ast.SwitchLabel
import com.javavisual.interp.java.check.ClassInfo
import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.lib.CollLib
import com.javavisual.interp.java.lib.Format
import com.javavisual.interp.java.lib.LibError
import com.javavisual.interp.java.lib.Users
import com.javavisual.trace.RunOptions
import com.javavisual.interp.java.narrate.Explain
import com.javavisual.interp.java.narrate.Narrator
import com.javavisual.trace.Construct
import com.javavisual.trace.Event
import com.javavisual.trace.FrameState
import com.javavisual.trace.Handler
import com.javavisual.trace.JumpKind
import com.javavisual.trace.LanguageId
import com.javavisual.trace.Limits
import com.javavisual.trace.LoopPart
import com.javavisual.trace.LoopPos
import com.javavisual.trace.Outcome
import com.javavisual.trace.ScopeKind
import com.javavisual.trace.Span
import com.javavisual.trace.Trace
import com.javavisual.trace.Value

/**
 * Runs a checked program and records every step (INTERPRETER_SPEC section 4).
 * One step per executed statement, emitted after its effect.
 */
internal class Evaluator(
    private val unit: CompilationUnit,
    private val source: String,
    private val limits: Limits = Limits(),
    options: RunOptions = RunOptions(),
) {
    private val machine = Machine()
    private val trace = TraceBuilder(machine, limits)
    private val text = SourceText(source)
    private val exprs = ExprEval(machine, trace, text, limits.maxTextChars)

    /** A statement the running code is inside that `break` can leave: a switch or a loop. */
    private class Target(val isLoop: Boolean, val label: String?)

    /** Innermost last. */
    private val targets = ArrayList<Target>()

    /** For each loop line: how many times that loop statement has been entered (`LoopPos.run`). */
    private val runs = HashMap<Int, Int>()

    /** The method each open frame is running, innermost last: what `return` gives back to. */
    private val methods = ArrayList<MethodDecl>()

    /** The frame of each `try` with a `finally` that has not started its `finally` yet. */
    private val finallyAhead = ArrayList<Int>()

    init {
        machine.elementBudget = limits.maxArrayElements
        machine.libraryClasses = unit.libraryClasses
        exprs.invoke = ::invoke
        exprs.invokeFunc = ::invokeFunc
        exprs.implicitConstruct = ::implicitConstruct
        exprs.hashSteps = options.hashSteps
    }

    fun run(): Trace {
        val entry = unit.entry ?: unit.classes.first()
        val main = entry.methods.first { it.name == "main" }
        // An object written with `+` or `println` asks its class for the text, which is a call with steps of its own.
        // The library also calls the program's `hashCode`, `equals`, `compareTo` and `compare` (J9b).
        val outcome = Users.with(exprs.userCalls) { Format.withObjectText(exprs::textOfObject) { runMain(main) } }
        return Trace(
            language = LanguageId.JAVA,
            source = source,
            steps = trace.steps,
            stdout = machine.out.toString(),
            outcome = outcome,
        )
    }

    private fun runMain(main: MethodDecl): Outcome {
        machine.pushFrame(main.frameName, main.nameSpan.startLine, main.slotCount)
        methods.add(main)
        return try {
            // Static fields have their values at step 0 and make no steps of their own.
            initStatics()
            trace.emit(Event.Start, main.nameSpan, Narrator.start())
            // The body's scope stays open at the end, so the final values remain visible.
            machine.pushScope(ScopeKind.BLOCK)
            try {
                statements(main.body.statements)
            } catch (done: ReturnSignal) {
                // `return;` in main: the program goes on to its end.
                machine.setState(FrameState.RUNNING)
            }
            val brace = main.body.span.let { Span(it.endLine, maxOf(it.endCol - 1, 1), it.endLine, it.endCol) }
            trace.emit(Event.End, brace, Narrator.end(), last = true)
            Outcome.Normal
        } catch (thrown: JavaThrow) {
            // Nothing catches at this level: the only frame is abandoned and the trace ends here.
            machine.setState(FrameState.UNWINDING)
            trace.emit(Event.Unwind(machine.frameId, main.frameName), thrown.span, Narrator.uncaught(thrown.typeName), last = true)
            Outcome.Uncaught(thrown.typeName, thrown.detail, thrown.error)
        } catch (limit: LimitSignal) {
            // The step that reached the limit is the last one. Everything stays as it was there.
            Outcome.LimitHit(limit.kind)
        }
    }

    private fun emit(event: Event, span: Span, narration: String, line: Int = span.startLine) {
        trace.emit(event, span, narration, line)
    }

    /**
     * The static fields of every class, in source order: the value of the initializer, else the default of the type. A class whose
     * static fields are read by the starting values of another is set first.
     */
    private fun initStatics() {
        val done = HashSet<ClassInfo>()
        fun set(cls: ClassInfo) {
            if (!done.add(cls)) return
            cls.staticDependencies.forEach { set(it) }
            for (field in cls.decl.fields) {
                for (d in field.declarators) {
                    val symbol = d.symbol ?: continue
                    if (!symbol.isStatic) continue
                    val init = d.init
                    val value = if (init == null) machine.defaultValue(symbol.type) else exprs.convert(exprs.top(init), symbol.type, init)
                    machine.declareStatic(cls.name, symbol, value)
                }
            }
        }
        val entry = unit.entry
        if (entry != null) set(entry.info!!)
        for (c in unit.classes) set(c.info!!)
    }

    // ---- Calls and return (rule 4.4) ----

    /**
     * Runs a method or constructor of the program, with the arguments already turned into the parameter types. [span] is the
     * call. [receiver] is `this` (null for a static method). Gives back what it returns, or null for a `void` method.
     */
    private fun invoke(span: Span, method: MethodDecl, receiver: RValue.ObjV?, args: List<RValue>): RValue? =
        invoke(span, method, receiver, args, null)

    /**
     * Runs the lambda or method reference [f] with [args] (J11a). A lambda is a call like any other, in a frame named `lambda` that also
     * holds the variables it captured; a method reference runs the method it names with no frame of its own; the library's own
     * functions (a `Comparator` from `Comparator.comparing`) run their Kotlin code and call the learner's functions where they must.
     */
    private fun invokeFunc(span: Span, f: RValue.FuncV, args: List<RValue>): RValue? {
        f.native?.let { return it(args) }
        val lambda = f.lambda ?: error("A function with no code")
        if (lambda.isReference) return runReference(f, lambda, args)
        return invoke(span, lambda.decl!!, f.receiver, args, f)
    }

    /** `String::length`, `Main::cost`: the call the reference stands for, made on [args], with no `Call` or `Return` step of its own. */
    private fun runReference(f: RValue.FuncV, lambda: Expr.Lambda, args: List<RValue>): RValue? {
        val decl = lambda.decl!!
        machine.pushHidden(decl.slotCount, f.receiver)
        try {
            for ((i, pair) in lambda.captures.withIndex()) machine.bindHidden(pair.second.slot, f.captured[i])
            for ((i, symbol) in decl.paramSymbols.withIndex()) machine.bindHidden(symbol.slot, args[i])
            return when (val s = decl.body.statements.single()) {
                is Stmt.Return -> exprs.convert(exprs.top(s.value!!), decl.returns, s.value)
                else -> {
                    statement(s)
                    null
                }
            }
        } finally {
            machine.popHidden()
        }
    }

    private fun invoke(span: Span, method: MethodDecl, receiver: RValue.ObjV?, args: List<RValue>, closure: RValue.FuncV?): RValue? {
        // The constructor of an exception class of the JDK (`super(message)`): it only keeps the message and has no frame (J10).
        if (method.owner?.isLibrary == true) {
            val message = args.firstOrNull()
            if (message != null && receiver != null) {
                machine.toValue(message)
                machine.storeField(receiver, receiver.cls.instanceFields[0], message)
            }
            return null
        }
        // The call that would make frame maxCallDepth + 1 is a throw instead (rule 4.8).
        if (machine.frames.size >= limits.maxCallDepth) {
            exprs.throwJava(span, "StackOverflowError", null, Narrator.stackFull(limits.maxCallDepth))
        }
        // While the callee runs, the caller waits on the line of the call.
        machine.setLine(span.startLine)
        val name = method.frameName
        machine.pushFrame(name, method.nameSpan.startLine, method.slotCount, receiver)
        methods.add(method)
        try {
            val shown = ArrayList<Value>(args.size)
            for ((i, symbol) in method.paramSymbols.withIndex()) shown.add(machine.declare(symbol, args[i]).second)
            val named = method.paramSymbols.mapIndexed { i, symbol -> symbol.name to Format.show(args[i]) }
            // A lambda also holds the variables it has captured, in a scope of their own.
            val captures = closure?.lambda?.captures.orEmpty()
            if (captures.isNotEmpty()) {
                machine.pushScope(ScopeKind.LAMBDA)
                for ((i, pair) in captures.withIndex()) machine.declare(pair.second, closure!!.captured[i])
            }
            emit(Event.Call(machine.frameId, name, shown), method.nameSpan, Narrator.call(name, named), line = method.nameSpan.startLine)
            machine.pushScope(ScopeKind.BLOCK)
            var result: RValue? = null
            try {
                if (method.isConstructor) constructorBody(method, receiver!!) else statements(method.body.statements)
                // Off the end of a `void` method; the checker has seen to it that nothing else gets here.
                val brace = method.body.span.let { Span(it.endLine, maxOf(it.endCol - 1, 1), it.endLine, it.endCol) }
                machine.setReturning(null)
                emit(Event.Return(machine.frameId, name, null), brace, Narrator.returns(name, machine.callerName, null))
            } catch (done: ReturnSignal) {
                result = done.value
            }
            methods.removeAt(methods.lastIndex)
            machine.popFrame()
            return result
        } catch (thrown: JavaThrow) {
            // Nothing in this frame catches it: the frame is thrown away, and the call it came from is next.
            machine.setState(FrameState.UNWINDING)
            emit(Event.Unwind(machine.frameId, name), thrown.span, Narrator.unwind(name))
            methods.removeAt(methods.lastIndex)
            machine.popFrame()
            thrown.span = span
            throw thrown
        }
    }

    /**
     * The body of a constructor (rule 4.5): `this(...)` first if it starts with one, which makes another constructor of the class
     * do the work; `super(...)` (written, or the one Java adds) makes the parent's constructor run first, then the class's own
     * fields get their written starting values; then the rest of the statements.
     */
    private fun constructorBody(ctor: MethodDecl, obj: RValue.ObjV) {
        val statements = ctor.body.statements
        val first = statements.firstOrNull() as? Stmt.CtorCall
        val owner = ctor.owner!!
        if (first == null) {
            runParent(obj, owner, ctor.nameSpan)
            initFields(obj, owner)
            statements(statements)
            return
        }
        val target = first.target
        val args = exprs.arguments(first.args, target?.paramTypes ?: emptyList())
        if (first.isSuper) {
            if (target != null) invoke(first.span, target, obj, args) else owner.superclass?.let { implicitConstruct(obj, it, first.span) }
            initFields(obj, owner)
        } else {
            invoke(first.span, target!!, obj, args)
        }
        statements(statements.drop(1))
    }

    /** The parent's constructor with no values (a class that writes none gives only its starting values), as Java does when no `super(...)` is written. */
    private fun runParent(obj: RValue.ObjV, cls: ClassInfo, span: Span) {
        val parent = cls.superclass ?: return
        val ctor = parent.constructors.firstOrNull { it.params.isEmpty() }?.decl
        if (ctor != null) invoke(span, ctor, obj, emptyList()) else implicitConstruct(obj, parent, span)
    }

    /** Java's empty constructor of a class that writes none: no frame of its own; the parent's constructor runs, then the starting values. */
    private fun implicitConstruct(obj: RValue.ObjV, cls: ClassInfo, span: Span) {
        runParent(obj, cls, span)
        initFields(obj, cls)
    }

    /** The fields of [obj] that were written with a starting value get it, one step each, in the order they are declared. */
    private fun initFields(obj: RValue.ObjV, cls: ClassInfo) {
        // For a class with no constructor this runs in the frame that made the object: the initializers still see the new object as `this`.
        machine.withReceiver(obj) {
            for (field in cls.decl.fields) {
                for (d in field.declarators) {
                    val symbol = d.symbol ?: continue
                    val init = d.init
                    if (symbol.isStatic || init == null) continue
                    val value = exprs.convert(exprs.top(init), symbol.type, init)
                    val old = obj.fields[symbol.slot]
                    val (loc, before, after) = machine.storeField(obj, symbol, value)
                    emit(
                        Event.Assign(loc, before, after, "="),
                        d.span,
                        Narrator.assign("this." + symbol.name, Format.show(old), Format.show(value), exprs.explainValue(init, value)),
                    )
                }
            }
        }
    }

    /** `return;` and `return value;`: the value is worked out and turned into the return type, then the frame ends. */
    private fun returnStatement(s: Stmt.Return) {
        val method = methods.last()
        val expr = s.value
        val later = machine.frameId in finallyAhead
        if (expr == null) {
            machine.setReturning(null)
            emit(Event.Return(machine.frameId, method.frameName, null), s.span, Narrator.returns(method.frameName, machine.callerName, null, finallyAhead = later))
            throw ReturnSignal(null)
        }
        val worked = exprs.top(expr)
        val value = exprs.convert(worked, method.returns, expr)
        val shown = machine.toValue(value)
        machine.setReturning(shown)
        emit(
            Event.Return(machine.frameId, method.frameName, shown),
            s.span,
            Narrator.returns(method.frameName, machine.callerName, Format.show(value), exprs.explainValue(expr, worked), later),
        )
        throw ReturnSignal(value)
    }

    // ---- Statements ----

    private fun statements(list: List<Stmt>) {
        for (s in list) statement(s)
    }

    private fun statement(s: Stmt) {
        when (s) {
            is Stmt.Block -> {
                machine.pushScope(ScopeKind.BLOCK)
                statements(s.statements)
                machine.popScope()
            }
            is Stmt.LocalVar -> localVar(s)
            is Stmt.ExprStmt -> expressionStatement(s.expr)
            is Stmt.If -> ifStatement(s)
            is Stmt.Switch -> switchStatement(s)
            is Stmt.While -> whileLoop(s, null)
            is Stmt.DoWhile -> doWhileLoop(s, null)
            is Stmt.For -> forLoop(s, null)
            is Stmt.ForEach -> forEachLoop(s, null)
            is Stmt.Labeled -> when (val body = s.body) {
                is Stmt.While -> whileLoop(body, s.label)
                is Stmt.DoWhile -> doWhileLoop(body, s.label)
                is Stmt.For -> forLoop(body, s.label)
                is Stmt.ForEach -> forEachLoop(body, s.label)
                else -> error("The checker lets a label through only on a loop")
            }
            is Stmt.Return -> returnStatement(s)
            is Stmt.Throw -> throwStatement(s)
            is Stmt.Try -> tryStatement(s)
            is Stmt.Break -> {
                emit(Event.Jump(JumpKind.BREAK, s.label), s.span, breakNarration(s.label))
                throw BreakSignal(s.label)
            }
            is Stmt.Continue -> {
                emit(Event.Jump(JumpKind.CONTINUE, s.label), s.span, Narrator.continueJump(s.label))
                throw ContinueSignal(s.label)
            }
            is Stmt.Empty -> {}
            is Stmt.CtorCall -> error("The checker lets this(...) through only as the first statement of a constructor")
        }
    }

    // ---- Exceptions (J10) ----

    /** `throw value;`: the `Throw` step, then the exception travels up (rule 4.7). A `null` value throws NullPointerException instead. */
    private fun throwStatement(s: Stmt.Throw) {
        val value = exprs.top(s.value)
        if (value !is RValue.ObjV) {
            val shown = text.text(s.value.span)
            exprs.throwJava(
                s.span, "NullPointerException", "Cannot throw exception because $shown is null.",
                Narrator.throwBecause("$shown is null, so there is nothing to throw", "NullPointerException"),
            )
        }
        val message = machine.messageOf(value)
        emit(Event.Throw(value.heapId!!, value.cls.name, message), s.span, Narrator.thrown(value.cls.name, message))
        throw JavaThrow(value, message, s.span)
    }

    /** Closes whatever the `try` had open inside it: blocks, loops and the scopes of both. */
    private fun backTo(scopes: Int, loops: Int) {
        machine.popLoopsTo(loops)
        machine.popScopesTo(scopes)
    }

    /** A block run as a statement of its own: the body of a `try` or a `finally`. */
    private fun block(b: Stmt.Block) {
        machine.pushScope(ScopeKind.BLOCK)
        statements(b.statements)
        machine.popScope()
    }

    /**
     * `try`, `catch` and `finally` (rule 4.7). The body runs with the `try` listed in the frame's handlers. An exception that a
     * `catch` matches goes to the first one that does (a `Catch` step, the variable in a `CATCH` scope). A `finally` starts with a
     * `Finally` step and runs whatever happened: the body ended, a `catch` ran, or a `break`, `continue`, `return` or exception is on
     * its way out; what was on its way goes on afterwards, unless the `finally` itself leaves by a way of its own.
     */
    private fun tryStatement(s: Stmt.Try) {
        val scopes = machine.scopeDepth
        val loops = machine.loopDepth
        val handlers = machine.handlerDepth
        val line = s.tryKeyword.startLine
        val hasFinally = s.finallyBlock != null
        val names = s.catches.flatMap { c -> c.types.map { it.name.substringAfterLast('.') } }
        machine.pushHandler(Handler(line, names, hasFinally))
        if (hasFinally) finallyAhead.add(machine.frameId)
        var pending: Signal? = null
        try {
            block(s.block)
        } catch (thrown: JavaThrow) {
            backTo(scopes, loops)
            val hit = s.catches.firstNotNullOfOrNull { c -> c.classes.firstOrNull { thrown.obj.cls.isSubclassOf(it) }?.let { c to it } }
            if (hit == null) {
                pending = thrown
            } else {
                // From here the catches of this `try` no longer apply; its `finally`, if it has one, still does.
                if (hasFinally) machine.setHandler(handlers, Handler(line, emptyList(), true)) else machine.popHandlersTo(handlers)
                pending = runCatch(hit.first, hit.second, thrown, scopes, loops)
            }
        } catch (limit: LimitSignal) {
            throw limit
        } catch (signal: Signal) {
            backTo(scopes, loops)
            pending = signal
        }
        val finallyBlock = s.finallyBlock
        if (finallyBlock != null) {
            backTo(scopes, loops)
            machine.setHandler(handlers, Handler(line, emptyList(), true))
            machine.setRunning()
            finallyAhead.removeAt(finallyAhead.lastIndexOf(machine.frameId))
            val keyword = s.finallyKeyword!!
            emit(Event.Finally, keyword, Narrator.finallyRuns(), line = keyword.startLine)
            try {
                block(finallyBlock)
            } catch (limit: LimitSignal) {
                throw limit
            } catch (signal: Signal) {
                machine.popHandlersTo(handlers)
                throw signal
            }
        }
        machine.popHandlersTo(handlers)
        pending?.let { throw it }
    }

    /** The `catch` that matched [matched]: the `Catch` step with the exception in its variable, then the body. Gives back what leaves the body, if anything does. */
    private fun runCatch(c: CatchClause, matched: ClassInfo, thrown: JavaThrow, scopes: Int, loops: Int): Signal? {
        machine.pushScope(ScopeKind.CATCH)
        machine.declare(c.symbol!!, thrown.obj)
        val header = c.types.joinToString(" | ") { it.name } + " " + c.name
        val span = Span(c.keywordSpan.startLine, c.keywordSpan.startCol, c.nameSpan.endLine, c.nameSpan.endCol)
        emit(Event.Catch(thrown.error, matched.name), span, Narrator.caught(header), line = c.keywordSpan.startLine)
        return try {
            statements(c.body.statements)
            machine.popScopesTo(scopes)
            null
        } catch (limit: LimitSignal) {
            throw limit
        } catch (signal: Signal) {
            backTo(scopes, loops)
            signal
        }
    }

    /** N18. A labeled break says how many loops it leaves. */
    private fun breakNarration(label: String?): String {
        if (label == null) return Narrator.breakJump(null, inSwitch = !targets.last().isLoop)
        var loops = 0
        for (i in targets.indices.reversed()) {
            if (targets[i].isLoop) loops++
            if (targets[i].label == label) break
        }
        return Narrator.breakJump(label, inSwitch = false, loops = loops)
    }

    private fun localVar(s: Stmt.LocalVar) {
        for (d in s.declarators) {
            val symbol = d.symbol!!
            val init = d.init
            if (init == null) {
                val (loc, shown) = machine.declare(symbol, null)
                emit(Event.Declare(loc, shown), d.span, Narrator.declareUnset(symbol.name))
            } else {
                val value = exprs.convert(exprs.top(init), symbol.type, init)
                val (loc, shown) = machine.declare(symbol, value)
                emit(Event.Declare(loc, shown), d.span, Narrator.declare(symbol.name, Format.show(value), exprs.explainValue(init, value)))
            }
        }
    }

    /** An expression used as a statement. Also one part of the update of a `for`. */
    private fun expressionStatement(expr: Expr) {
        when (val e = expr) {
            is Expr.Assign -> {
                val w = exprs.topAssign(e)
                val name = w.name
                val new = Format.show(w.new)
                val narration = if (e.op == "=") {
                    Narrator.assign(name, w.old?.let { Format.show(it) }, new, exprs.explainValue(e.value, w.new))
                } else {
                    Narrator.compound(text.text(e.span), e.op, Format.show(w.operand!!), name, Format.show(w.old!!), new)
                }
                emit(Event.Assign(w.loc, w.oldValue, w.newValue, e.op), e.span, narration)
            }
            is Expr.IncDec -> {
                val w = exprs.topIncDec(e)
                val narration = Narrator.incDecStatement(text.text(e.span), e.op, w.name, Format.show(w.old!!), Format.show(w.new))
                emit(Event.Assign(w.loc, w.oldValue, w.newValue, e.op), e.span, narration)
            }
            is Expr.Call -> if (e.builtin != null) print(e) else exprs.discardedCall(e, exprs.top(e))
            // `new Counter();` alone: the object is made (its own steps) and nothing keeps it.
            is Expr.NewObject -> exprs.top(e)
            else -> error("Not a statement: ${text.text(e.span)}")
        }
    }

    private fun print(e: Expr.Call) {
        var newline = when (e.builtin) {
            Builtin.PRINTLN -> true
            Builtin.PRINT, Builtin.PRINTF -> false
            null -> error("Unknown call ${e.name}")
        }
        val arg = e.args.firstOrNull()
        var printed = ""
        var explain: Explain? = null
        if (e.builtin == Builtin.PRINTF) {
            printed = exprs.printfText(e)
            newline = false
        } else if (arg != null) {
            val value = exprs.top(arg)
            exprs.textSpan = arg.span
            printed = if (value is RValue.ArrayV && value.jtype.element == JType.CHAR) {
                value.elements.joinToString("") { (it as RValue.CharV).v.toString() }
            } else {
                Format.text(value)
            }
            // Joining text is not explained; a calculation is: `7 / 2 is 3.`
            if (arg.jtype != JType.STRING) explain = exprs.explainValue(arg, value)
        }
        // The output never grows past its limit: the print that reaches it is cut there, and the run stops.
        val room = (limits.maxOutputChars - machine.out.length).coerceAtLeast(0)
        val written = (if (newline) printed + "\n" else printed).take(room)
        machine.out.append(written)
        // printf may end the line itself (`%n`): the narration then says so.
        val tellsNewline = newline || (e.builtin == Builtin.PRINTF && printed.endsWith("\n"))
        val told = if (e.builtin == Builtin.PRINTF && printed.endsWith("\n")) printed.removeSuffix("\n") else printed
        emit(Event.Print(written), e.span, Narrator.print(told, tellsNewline, explain))
    }

    private fun ifStatement(s: Stmt.If) {
        val value = exprs.top(s.condition)
        val result = exprs.truth(value, s.condition)
        val calc = exprs.calc(s.condition, value)
        emit(
            Event.Condition(Construct.IF, calc.text, calc.evaluated, result),
            s.condition.span,
            Narrator.ifCondition(exprs.explainTest(s.condition, value), result, hasElse = s.elseBranch != null),
            line = s.span.startLine,
        )
        if (result) statement(s.thenBranch) else s.elseBranch?.let { statement(it) }
    }

    private fun switchStatement(s: Stmt.Switch) {
        val value = exprs.top(s.selector)
        if (value == RValue.NullV) {
            val type = "NullPointerException"
            val selector = text.text(s.selector.span)
            val message = "Cannot switch on $selector because it is null."
            val error = machine.newException(type, message)
            emit(Event.Throw(error.heapId!!, type, message), s.selector.span, Narrator.throwBecause("$selector is null, so switch cannot use it", type), s.span.startLine)
            throw JavaThrow(error, message, s.selector.span)
        }
        val target = findCase(s, value)
        val label = target?.let { labelText(it.second) }
        emit(
            Event.Switch(machine.toValue(value), label ?: "none"),
            s.selector.span,
            Narrator.switchJump(text.text(s.selector.span), Format.show(value), label),
            line = s.span.startLine,
        )
        if (target == null) return

        val depth = machine.scopeDepth
        machine.pushScope(ScopeKind.BLOCK)
        targets.add(Target(isLoop = false, label = null))
        try {
            for (i in target.first until s.groups.size) {
                if (i > target.first) trace.fellInto = labelText(s.groups[i].labels.first())
                statements(s.groups[i].body)
            }
        } catch (jump: BreakSignal) {
            // A labeled break is on its way to a loop around this switch.
            if (jump.label != null) throw jump
        } finally {
            targets.removeAt(targets.lastIndex)
            trace.fellInto = null
        }
        machine.popScopesTo(depth)
    }

    // ---- Loops ----

    private fun whileLoop(s: Stmt.While, label: String?) {
        val line = s.span.startLine
        val run = enterLoop(line)
        val scopes = machine.scopeDepth
        val loops = machine.loopDepth
        machine.pushLoop(LoopPos(line, run, 1, LoopPart.CONDITION))
        targets.add(Target(isLoop = true, label = label))
        try {
            var round = 1
            while (true) {
                machine.setLoop(LoopPos(line, run, round, LoopPart.CONDITION))
                if (!loopCondition(Construct.WHILE, s.condition, round)) break
                machine.setLoop(LoopPos(line, run, round, LoopPart.BODY))
                if (!loopBody(s.body, label, scopes, loops + 1)) break
                round++
            }
        } finally {
            targets.removeAt(targets.lastIndex)
        }
        machine.popLoopsTo(loops)
        machine.popScopesTo(scopes)
    }

    private fun doWhileLoop(s: Stmt.DoWhile, label: String?) {
        val line = s.span.startLine
        val run = enterLoop(line)
        val scopes = machine.scopeDepth
        val loops = machine.loopDepth
        machine.pushLoop(LoopPos(line, run, 1, LoopPart.BODY))
        targets.add(Target(isLoop = true, label = label))
        try {
            var round = 1
            while (true) {
                machine.setLoop(LoopPos(line, run, round, LoopPart.BODY))
                if (!loopBody(s.body, label, scopes, loops + 1)) break
                // The check comes after the body: it carries the round that just finished.
                machine.setLoop(LoopPos(line, run, round, LoopPart.CONDITION))
                if (!loopCondition(Construct.DO_WHILE, s.condition, round + 1)) break
                round++
            }
        } finally {
            targets.removeAt(targets.lastIndex)
        }
        machine.popLoopsTo(loops)
        machine.popScopesTo(scopes)
    }

    private fun forLoop(s: Stmt.For, label: String?) {
        val line = s.span.startLine
        val run = enterLoop(line)
        val outerScopes = machine.scopeDepth
        val loops = machine.loopDepth
        // The variables of the init part live in a scope of their own, around every round.
        machine.pushScope(ScopeKind.LOOP)
        machine.pushLoop(LoopPos(line, run, 0, LoopPart.INIT))
        statements(s.init)
        val scopes = machine.scopeDepth
        targets.add(Target(isLoop = true, label = label))
        try {
            var round = 1
            while (true) {
                machine.setLoop(LoopPos(line, run, round, LoopPart.CONDITION))
                // No condition means no check and no step: the loop goes on until a break.
                val condition = s.condition
                if (condition != null && !loopCondition(Construct.FOR, condition, round)) break
                machine.setLoop(LoopPos(line, run, round, LoopPart.BODY))
                if (!loopBody(s.body, label, scopes, loops + 1)) break
                machine.setLoop(LoopPos(line, run, round, LoopPart.UPDATE))
                for (update in s.update) expressionStatement(update)
                round++
            }
        } finally {
            targets.removeAt(targets.lastIndex)
        }
        machine.popLoopsTo(loops)
        machine.popScopesTo(outerScopes)
    }

    /** `for (int x : nums)`: a check, then a new loop variable holding a copy of the next element, in every round. */
    private fun forEachLoop(s: Stmt.ForEach, label: String?) {
        if (s.iterable.jtype is JType.Coll) {
            collectionForEach(s, label)
            return
        }
        val line = s.span.startLine
        val run = enterLoop(line)
        val scopes = machine.scopeDepth
        val loops = machine.loopDepth
        val array = exprs.forEachArray(s.iterable)
        val symbol = s.symbol!!
        val iterable = text.text(s.iterable.span)
        val header = text.text(s.type.span) + " " + s.name + " : " + iterable
        val size = array.elements.size
        machine.pushLoop(LoopPos(line, run, 1, LoopPart.CONDITION))
        targets.add(Target(isLoop = true, label = label))
        try {
            var round = 1
            while (true) {
                machine.setLoop(LoopPos(line, run, round, LoopPart.CONDITION))
                val index = round - 1
                val more = index < size
                emit(
                    Event.Condition(Construct.FOR_EACH, header, "$index < $size", more),
                    s.iterable.span,
                    Narrator.loopCondition(
                        Explain(if (more) Narrator.forEachNext(iterable, index) else Narrator.forEachDone(iterable)), more, round,
                    ),
                )
                if (!more) break
                machine.pushScope(ScopeKind.LOOP)
                val value = exprs.convert(array.elements[index], symbol.type, s.iterable)
                val (loc, shown) = machine.declare(symbol, value)
                exprs.noteElementRead(array, index)
                emit(Event.Declare(loc, shown), s.nameSpan, Narrator.forEachDeclare(s.name, Format.show(value), iterable, index))
                machine.setLoop(LoopPos(line, run, round, LoopPart.BODY))
                val ok = loopBody(s.body, label, scopes + 1, loops + 1)
                machine.popScopesTo(scopes)
                if (!ok) break
                round++
            }
        } finally {
            targets.removeAt(targets.lastIndex)
        }
        machine.popLoopsTo(loops)
        machine.popScopesTo(scopes)
    }

    /**
     * `for (String s : list)` over a collection (J9a): like an array's loop, a check, then a new loop variable holding the next
     * value, in every round. The check is the iterator's `hasNext` and the value its `next`, so a list changed during the loop
     * fails as the JDK's does (`ConcurrentModificationException`, rule 7 item 22).
     */
    private fun collectionForEach(s: Stmt.ForEach, label: String?) {
        val line = s.span.startLine
        val run = enterLoop(line)
        val scopes = machine.scopeDepth
        val loops = machine.loopDepth
        val collection = exprs.forEachCollection(s.iterable)
        val iterator = CollLib.iteratorOf(collection)
        val symbol = s.symbol!!
        val iterable = text.text(s.iterable.span)
        val header = text.text(s.type.span) + " " + s.name + " : " + iterable
        machine.pushLoop(LoopPos(line, run, 1, LoopPart.CONDITION))
        targets.add(Target(isLoop = true, label = label))
        try {
            var round = 1
            while (true) {
                machine.setLoop(LoopPos(line, run, round, LoopPart.CONDITION))
                val more = iterator.hasNext()
                emit(
                    Event.Condition(Construct.FOR_EACH, header, iterator.test(), more),
                    s.iterable.span,
                    Narrator.loopCondition(
                        Explain(if (more) Narrator.forEachMore(iterable) else Narrator.forEachNoMore(iterable)), more, round,
                    ),
                )
                if (!more) break
                val element = try {
                    iterator.next()
                } catch (error: LibError) {
                    exprs.throwFromLibrary(s.iterable.span, error, "The next value of $iterable")
                }
                machine.pushScope(ScopeKind.LOOP)
                val value = exprs.convert(element, symbol.type, s.iterable)
                val (loc, shown) = machine.declare(symbol, value)
                (collection as? SeqV)?.let { exprs.noteListRead(it, iterator.given - 1) }
                emit(Event.Declare(loc, shown), s.nameSpan, Narrator.forEachDeclareNext(s.name, Format.show(value), iterable))
                machine.setLoop(LoopPos(line, run, round, LoopPart.BODY))
                val ok = loopBody(s.body, label, scopes + 1, loops + 1)
                machine.popScopesTo(scopes)
                if (!ok) break
                round++
            }
        } finally {
            targets.removeAt(targets.lastIndex)
        }
        machine.popLoopsTo(loops)
        machine.popScopesTo(scopes)
    }

    /** Counts one more entry of the loop statement on [line]. */
    private fun enterLoop(line: Int): Int {
        val run = (runs[line] ?: 0) + 1
        runs[line] = run
        return run
    }

    /** One check of a loop condition. [round] is the round that starts when it is true. */
    private fun loopCondition(construct: Construct, condition: Expr, round: Int): Boolean {
        val value = exprs.top(condition)
        val result = exprs.truth(value, condition)
        val calc = exprs.calc(condition, value)
        emit(
            Event.Condition(construct, calc.text, calc.evaluated, result),
            condition.span,
            Narrator.loopCondition(exprs.explainTest(condition, value), result, round),
        )
        return result
    }

    /**
     * One round of a loop body. False when a `break` left the loop. A `continue` ends the round:
     * whatever the body had open is closed, down to [scopes] scopes and [loops] loops.
     */
    private fun loopBody(body: Stmt, label: String?, scopes: Int, loops: Int): Boolean {
        try {
            statement(body)
        } catch (jump: BreakSignal) {
            if (jump.label != null && jump.label != label) throw jump
            return false
        } catch (jump: ContinueSignal) {
            if (jump.label != null && jump.label != label) throw jump
            machine.popLoopsTo(loops)
            machine.popScopesTo(scopes)
        }
        return true
    }

    /** The group to jump to and the label that matched: the equal `case`, else `default`, else nothing. */
    private fun findCase(s: Stmt.Switch, value: RValue): Pair<Int, SwitchLabel>? {
        var fallback: Pair<Int, SwitchLabel>? = null
        for ((i, group) in s.groups.withIndex()) {
            for (label in group.labels) {
                val constant = label.value?.constant
                if (constant == null) {
                    if (label.value == null) fallback = i to label
                } else if (matches(value, constant)) {
                    return i to label
                }
            }
        }
        return fallback
    }

    private fun matches(selected: RValue, label: RValue): Boolean {
        val value = if (selected is RValue.BoxV) selected.prim else selected
        return if (value is RValue.StrV) label is RValue.StrV && value.text == label.text else code(value) == code(label)
    }

    private fun code(v: RValue): Int? = when (v) {
        is RValue.IntV -> v.v
        is RValue.CharV -> v.v.code
        is RValue.ShortV -> v.v.toInt()
        is RValue.ByteV -> v.v.toInt()
        else -> null
    }

    private fun labelText(label: SwitchLabel): String =
        label.value?.let { "case " + text.text(it.span) } ?: "default"
}
