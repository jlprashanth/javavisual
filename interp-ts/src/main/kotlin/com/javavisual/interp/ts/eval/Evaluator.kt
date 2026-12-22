package com.javavisual.interp.ts.eval

import com.javavisual.interp.ts.ast.ClassDecl
import com.javavisual.interp.ts.ast.Declarator
import com.javavisual.interp.ts.ast.Expr
import com.javavisual.interp.ts.ast.Func
import com.javavisual.interp.ts.ast.FuncKind
import com.javavisual.interp.ts.ast.ObjProp
import com.javavisual.interp.ts.ast.Pat
import com.javavisual.interp.ts.ast.Program
import com.javavisual.interp.ts.ast.Stmt
import com.javavisual.interp.ts.ast.VarKind
import com.javavisual.interp.ts.check.Sym
import com.javavisual.interp.ts.feature.Features
import com.javavisual.interp.ts.lib.Lib
import com.javavisual.interp.ts.lib.LibError
import com.javavisual.interp.ts.narrate.Calc
import com.javavisual.interp.ts.narrate.Narrator
import com.javavisual.trace.AsyncKind
import com.javavisual.trace.Construct
import com.javavisual.trace.Event
import com.javavisual.trace.FrameState
import com.javavisual.trace.JumpKind
import com.javavisual.trace.LanguageId
import com.javavisual.trace.LimitKind
import com.javavisual.trace.Limits
import com.javavisual.trace.Loc
import com.javavisual.trace.LoopPhase
import com.javavisual.trace.LoopPart
import com.javavisual.trace.LoopPos
import com.javavisual.trace.Outcome
import com.javavisual.trace.ScopeKind
import com.javavisual.trace.Span
import com.javavisual.trace.Trace
import com.javavisual.trace.Value
import java.util.IdentityHashMap

/**
 * Runs a checked program and records every step (INTERPRETER_SPEC section 4, as `ARCHITECTURE.md` section 15 words it for
 * TypeScript). One step per executed statement, emitted after its effect. A tree walk: the checker has already given every
 * name its variable and every function the variables it closes over.
 */
internal class Evaluator(
    private val program: Program,
    private val source: String,
    private val limits: Limits = Limits(),
) {
    private val machine = Machine(limits)
    private val trace = TraceBuilder(machine, limits)
    private val text = SourceText(source)

    /** The span of the library call that is running, for the steps of the callbacks it makes. */
    private var libSpan: Span = Span(1, 1, 1, 1)
    private val lib = Lib(limits.maxTextChars, machine) { f, args -> callFromLibrary(f, args) }

    private class Target(val isLoop: Boolean, val label: String?)

    /** Innermost last: the statements a `break` can leave. */
    private val targets = ArrayList<Target>()

    /** For each loop line: how many times that loop statement has been entered (`LoopPos.run`). */
    private val runs = HashMap<Int, Int>()

    /** What each name had when the current statement read it: the values the narration fills in. */
    private var identValues = IdentityHashMap<Expr.Ident, String>()

    /** `&&`, `||` and `??` that skipped their right side, with what the left side gave (N15). */
    private var skipped = IdentityHashMap<Expr.Binary, RV>()

    /** Set while a library call on a string, number or boolean runs, so that a statement that throws its value away is told. */
    private var primitiveReceiver = false

    // ---- The event loop ----

    private val usesAsync = program.usesAsync

    /** What the event loop asks of the evaluator. */
    private val host = object : AsyncHost {
        override fun emit(event: Event, span: Span, narration: String) {
            trace.emit(event, span, narration, moveLine = false)
        }

        override fun call(fn: RV, args: List<RV>, span: Span): RV = when (fn) {
            is RV.Fn -> invoke(fn.callable, frameName(fn.callable, fn.name), args, null, span, fromLoop = true)
            is RV.Native -> {
                nativeSpan = span
                fn.call(args)
            }
            else -> typeError("${Ops.show(fn)} is not a function", span)
        }

        override fun show(v: RV): String = Ops.show(v)
    }

    private val async = AsyncRt(machine, host)

    /** The paused or running body of each async frame, by frame id. */
    private val coroutines = HashMap<Int, Coroutine>()

    /** The promise each running async frame will settle. */
    private val asyncFrames = HashMap<Int, RV.Prom>()
    private var liveCoroutines = 0

    /** Where the call of the `resolve` or `reject` function that is running was written. */
    private var nativeSpan: Span = Span(1, 1, 1, 1)

    init {
        if (usesAsync) trace.asyncState = { async.state() }
    }

    fun run(): Trace {
        val outcome = try {
            runScript()
        } finally {
            for (co in coroutines.values.toList()) co.abort()
        }
        return Trace(
            language = LanguageId.TYPESCRIPT,
            source = source,
            steps = trace.steps,
            stdout = machine.out.toString(),
            outcome = outcome,
        )
    }

    private fun runScript(): Outcome {
        val first = program.stmts.firstOrNull()?.span ?: Span(1, 1, 1, 1)
        machine.pushFrame(FRAME_NAME, first.startLine, null, null, null)
        machine.pushScope(ScopeKind.MODULE, program.declared)
        return try {
            hoistFunctions(program.stmts)
            trace.emit(Event.Start, Span(first.startLine, first.startCol, first.startLine, first.startCol), Narrator.start())
            statements(program.stmts)
            val end = program.span
            val endSpan = Span(end.endLine, maxOf(end.endCol - 1, 1), end.endLine, end.endCol)
            // With async code the script's frame is done once its last line has run: the loop runs on an empty stack.
            if (usesAsync) machine.leaveScript()
            if (!usesAsync) {
                trace.emit(Event.End, endSpan, Narrator.end(), last = true)
            } else {
                val work = async.hasWork
                if (!work) async.phase = LoopPhase.IDLE
                trace.emit(Event.End, endSpan, if (!work && machine.suspended.isNotEmpty()) Narrator.loopIdle(machine.suspended.size) else Narrator.scriptDone(work), last = !work, moveLine = false)
                if (work) {
                    async.runLoop()
                    trace.emit(Event.End, endSpan, Narrator.loopIdle(machine.suspended.size), last = true, moveLine = false)
                }
            }
            Outcome.Normal
        } catch (thrown: JsThrow) {
            // Nothing catches: every frame has been left already, and the script's own is abandoned here.
            machine.returnScript()
            machine.setState(FrameState.UNWINDING)
            val rejection = thrown as? UnhandledRejection
            val at = if (rejection != null) trace.steps.lastOrNull()?.span ?: thrown.at else thrown.at
            val told = if (rejection != null) {
                Narrator.unhandledRejection(async.name(rejection.promise), "${thrown.typeName}: ${thrown.detail}".trimEnd(':', ' '))
            } else {
                Narrator.uncaught(thrown.typeName)
            }
            trace.emit(Event.Unwind(machine.frameId, FRAME_NAME), at, told, last = true, moveLine = false)
            Outcome.Uncaught(thrown.typeName, thrown.detail, thrown.error)
        } catch (limit: LimitSignal) {
            // The step that reached the limit is the last one. Everything stays as it was there.
            Outcome.LimitHit(limit.kind)
        }
    }

    private fun emit(event: Event, span: Span, narration: String) = trace.emit(event, span, narration)

    // ---- Errors ----

    private fun throwJs(typeName: String, message: String, span: Span, narration: String): Nothing {
        val id = machine.allocError(typeName, message)
        emit(Event.Throw(id, typeName, message), span, narration)
        throw JsThrow(typeName, message, id, span)
    }

    private fun typeError(message: String, span: Span): Nothing = throwJs("TypeError", message, span, Narrator.throwBecause(message, "TypeError"))

    /** Runs a library call; an error it raises becomes a `Throw` step. */
    private fun <T> library(span: Span, block: () -> T): T {
        val saved = libSpan
        libSpan = span
        try {
            val result = block()
            if (lib.textCut) {
                lib.textCut = false
                trace.textCut = true
            }
            return result
        } catch (e: LibError) {
            throwJs(e.type, e.msg, span, Narrator.throwBecause(e.msg, e.type))
        } catch (u: UnsupportedAtRun) {
            throw UnsupportedAtRun(u.feature, span)
        } finally {
            libSpan = saved
        }
    }

    /** A function the library calls (the callback of `map`, `sort`, ...): an ordinary call of the program. */
    private fun callFromLibrary(f: RV, args: List<RV>): RV = callValue(f, args, libSpan, null, Narrator.clipValue(Ops.show(f)))

    // ---- Statements ----

    private fun statements(list: List<Stmt>) {
        for (s in list) statement(s)
    }

    /** Functions are there from the start of their scope: each declaration in [list] becomes a value now. */
    private fun hoistFunctions(list: List<Stmt>) {
        for (s in list) {
            if (s is Stmt.FuncDeclaration) {
                val sym = s.func.sym ?: continue
                machine.init(machine.cell(sym), makeClosure(s.func, null))
            }
        }
    }

    private fun statement(s: Stmt) {
        when (s) {
            is Stmt.VarDecl -> for (d in s.decls) declare(s.kind, d)
            is Stmt.ExprStmt -> expressionStatement(s.expr)
            is Stmt.Block -> {
                machine.pushScope(ScopeKind.BLOCK, s.declared)
                hoistFunctions(s.stmts)
                statements(s.stmts)
                machine.popScope()
            }
            is Stmt.If -> ifStatement(s)
            is Stmt.While -> whileLoop(s, null)
            is Stmt.DoWhile -> doWhileLoop(s, null)
            is Stmt.For -> forLoop(s, null)
            is Stmt.ForOf -> forOfLoop(s, null)
            is Stmt.Switch -> switchStatement(s, null)
            is Stmt.Labeled -> labeled(s)
            is Stmt.Break -> {
                emit(Event.Jump(JumpKind.BREAK, s.label), s.span, breakNarration(s.label))
                throw BreakSignal(s.label)
            }
            is Stmt.Continue -> {
                emit(Event.Jump(JumpKind.CONTINUE, s.label), s.span, Narrator.continueJump(s.label))
                throw ContinueSignal(s.label)
            }
            is Stmt.Throw -> throwStatement(s)
            is Stmt.Try -> tryStatement(s)
            is Stmt.Return -> returnStatement(s)
            is Stmt.ClassDeclaration -> classDeclaration(s)
            is Stmt.Empty, is Stmt.FuncDeclaration, is Stmt.Interface, is Stmt.TypeAlias -> {}
        }
    }

    private fun breakNarration(label: String?): String {
        if (label == null) return Narrator.breakJump(null, inSwitch = !targets.last().isLoop)
        var loops = 0
        for (i in targets.indices.reversed()) {
            if (targets[i].isLoop) loops++
            if (targets[i].label == label) break
        }
        return Narrator.breakJump(label, inSwitch = false, loops = loops)
    }

    private fun declare(kind: VarKind, d: Declarator) {
        val pat = d.pat
        val init = d.init
        if (pat !is Pat.Name) {
            val value = evalTop(init!!)
            val src = text.text(init.span)
            destructure(pat, value, src) { leaf, v, from -> declareLeaf(kind, leaf as Pat.Name, v, from) }
            return
        }
        val sym = d.sym!!
        if (init == null) {
            if (kind == VarKind.VAR) {
                val current = machine.peek(sym)
                val (loc, shown) = machine.store(machine.cell(sym), current)
                emit(Event.Declare(loc, shown), d.span, Narrator.varNoValue(sym.name, Ops.show(current)))
            } else {
                val (loc, shown) = machine.store(machine.cell(sym), RV.Undef)
                emit(Event.Declare(loc, shown), d.span, Narrator.declareUndefined(kind.word, sym.name))
            }
            return
        }
        val value = evalTop(init, sym.name)
        if (kind == VarKind.VAR) {
            val old = machine.peek(sym)
            val (loc, shown) = machine.store(machine.cell(sym), value)
            emit(Event.Assign(loc, machine.toValue(old), shown, "="), d.span, Narrator.varSet(sym.name, Ops.show(old), Ops.show(value), explain(init, value)))
        } else {
            val (loc, shown) = machine.store(machine.cell(sym), value)
            emit(Event.Declare(loc, shown), d.span, Narrator.declare(kind.word, sym.name, Ops.show(value), explain(init, value)))
        }
    }

    /** A name of a destructuring declaration gets its part of the value. */
    private fun declareLeaf(kind: VarKind, leaf: Pat.Name, value: RV, from: String) {
        val sym = leaf.sym!!
        val cell = machine.cell(sym)
        if (kind == VarKind.VAR) {
            val old = cell.value
            val (loc, shown) = machine.store(cell, value)
            emit(Event.Assign(loc, machine.toValue(old), shown, "="), leaf.span, Narrator.assignFrom(sym.name, Ops.show(old), Ops.show(value), from))
        } else {
            val (loc, shown) = machine.store(cell, value)
            emit(Event.Declare(loc, shown), leaf.span, Narrator.declareFrom(kind.word, sym.name, Ops.show(value), from))
        }
    }

    /** An expression used as a statement. Also one part of the update of a `for`. */
    private fun expressionStatement(expr: Expr) {
        identValues.clear()
        when (val e = unwrap(expr)) {
            is Expr.Assign -> assign(e, top = true)
            is Expr.AssignPattern -> assignPattern(e)
            is Expr.Update -> update(e, top = true)
            is Expr.Call -> callStatement(e)
            is Expr.Comma -> e.parts.forEach { expressionStatement(it) }
            else -> eval(e)
        }
    }

    private fun unwrap(e: Expr): Expr = when (e) {
        is Expr.Paren -> unwrap(e.inner)
        is Expr.NonNull -> unwrap(e.inner)
        is Expr.As -> unwrap(e.inner)
        else -> e
    }

    private fun callStatement(e: Expr.Call) {
        val callee = unwrap(e.callee)
        val before = trace.steps.size
        primitiveReceiver = false
        val result = call(e)
        // A string or number method whose value is thrown away does nothing to anything: the step says so.
        if (callee is Expr.Member && primitiveReceiver && trace.steps.size == before) {
            val obj = unwrap(callee.obj)
            val receiver = if (obj is Expr.Ident && obj.sym != null) obj.name else null
            val receiverShown = (obj as? Expr.Ident)?.let { identValues[it] } ?: ""
            emit(
                Event.Op(null, callee.name, emptyList(), machine.toValue(result)),
                e.span,
                Narrator.discarded(filled(e), Ops.show(result), receiver, receiverShown),
            )
        }
        primitiveReceiver = false
    }

    private fun isErrorConstructor(e: Expr): Boolean = e is Expr.New && e.callee.let { it is Expr.Ident && it.sym == null && it.name in ERROR_NAMES }

    private fun throwStatement(s: Stmt.Throw) {
        val inner = unwrap(s.value)
        if (inner is Expr.New && isErrorConstructor(inner)) {
            identValues.clear()
            val args = inner.args.map { eval(it) }
            val message = if (args.isNotEmpty() && args[0] !== RV.Undef) Ops.toStr(args[0]) else ""
            throwJs(inner.name, message, s.span, Narrator.throwError(text.text(inner.span), inner.name, message))
        }
        // `throw e` of an error that exists already (a caught one, a variable): the same object goes on.
        val v = evalTop(s.value)
        val err = v as? RV.Err ?: throw UnsupportedAtRun(Features.THROW_OTHER, s.span)
        emit(Event.Throw(err.id, err.name, err.message), s.span, Narrator.throwAgain(text.text(s.value.span), err.name, err.message))
        throw JsThrow(err.name, err.message, err.id, s.span)
    }

    // ---- try, catch, finally ----

    /**
     * The frame of each `try` with a `finally` that has not started its `finally` yet. Async functions take turns, so
     * this is not a stack: an entry is found by its frame.
     */
    private val finallyAhead = ArrayList<Int>()

    private fun tryStatement(s: Stmt.Try) {
        val scopeDepth = machine.scopeDepth
        val loopDepth = machine.loopDepth
        val handlerDepth = machine.handlerDepth
        val targetDepth = targets.size
        machine.pushHandler(com.javavisual.trace.Handler(s.span.startLine, if (s.handler != null) listOf("any error") else emptyList(), s.finalizer != null))
        if (s.finalizer != null) finallyAhead.add(machine.frameId)
        var pending: Signal? = null

        fun restore() {
            machine.popScopesTo(scopeDepth)
            machine.popLoopsTo(loopDepth)
            while (targets.size > targetDepth) targets.removeAt(targets.lastIndex)
            machine.setState(FrameState.RUNNING)
        }

        try {
            statement(s.block)
        } catch (thrown: JsThrow) {
            restore()
            if (s.handler == null) {
                pending = thrown
            } else {
                machine.popHandlersTo(handlerDepth)
                if (s.finalizer != null) machine.pushHandler(com.javavisual.trace.Handler(s.span.startLine, emptyList(), true))
                val sym = s.paramSym
                machine.pushScope(ScopeKind.CATCH, listOfNotNull(sym))
                if (sym != null) machine.init(machine.cell(sym), thrown.value)
                val h = s.handler
                val at = s.param?.span ?: Span(h.span.startLine, h.span.startCol, h.span.startLine, h.span.startCol + 1)
                emit(Event.Catch(thrown.error, thrown.typeName), at, Narrator.caught(thrown.typeName, thrown.detail, s.param?.name))
                try {
                    statement(h)
                } catch (sig: Signal) {
                    if (sig is LimitSignal || sig is UnsupportedAtRun) throw sig
                    pending = sig
                }
                machine.popScopesTo(scopeDepth)
            }
        } catch (sig: Signal) {
            if (sig is LimitSignal || sig is UnsupportedAtRun) throw sig
            pending = sig
        }
        machine.popHandlersTo(handlerDepth)
        val fin = s.finalizer
        if (fin != null) {
            if (machine.frameState() != FrameState.RUNNING) machine.setState(FrameState.RUNNING)
            finallyAhead.removeAt(finallyAhead.lastIndexOf(machine.frameId))
            emit(Event.Finally, Span(fin.span.startLine, fin.span.startCol, fin.span.startLine, fin.span.startCol + 1), Narrator.finallyRuns())
            try {
                statement(fin)
            } catch (sig: Signal) {
                if (sig is LimitSignal || sig is UnsupportedAtRun) throw sig
                pending = sig
            }
        }
        pending?.let { throw it }
    }

    // ---- if, switch, loops ----

    private fun ifStatement(s: Stmt.If) {
        identValues.clear()
        skipped.clear()
        val v = eval(s.test)
        val result = Ops.truthy(v)
        emit(
            Event.Condition(Construct.IF, text.text(s.test.span), filled(s.test), result),
            s.test.span,
            Narrator.ifCondition(conditionExplain(s.test, v), result, s.orElse != null),
        )
        if (result) statement(s.then) else if (s.orElse != null) statement(s.orElse)
    }

    /** The first sentence of a condition's narration: the working, the truthiness, or the short circuit. */
    private fun conditionExplain(test: Expr, value: RV): String {
        val inner = unwrap(test)
        if (inner is Expr.Bool) return Narrator.constantTest(inner.value)
        if (inner is Expr.Binary && inner in skipped) {
            return Narrator.shortCircuit(filled(inner.left), inner.op, Ops.show(skipped[inner]!!))
        }
        if (value !is RV.Bool) return Narrator.truthiness(text.text(test.span), Ops.show(value), Ops.truthy(value))
        return Narrator.test(Calc(text.text(test.span), filled(test), Ops.show(value)))
    }

    private fun switchStatement(s: Stmt.Switch, label: String?) {
        identValues.clear()
        val disc = eval(s.disc)
        val shown = Ops.show(disc)
        var start = -1
        for ((i, case) in s.cases.withIndex()) {
            val test = case.test ?: continue
            if (Ops.strictEquals(disc, eval(test))) {
                start = i
                break
            }
        }
        val defaultIndex = s.cases.indexOfFirst { it.test == null }
        if (start < 0) start = defaultIndex
        val targetText = when {
            start < 0 -> "none"
            s.cases[start].test == null -> "default"
            else -> "case " + text.text(s.cases[start].test!!.span)
        }
        emit(
            Event.Switch(machine.toValue(disc), targetText),
            s.disc.span,
            Narrator.switchJump(text.text(s.disc.span), shown, if (start < 0) null else targetText),
        )
        if (start < 0) return
        val depth = machine.scopeDepth
        targets.add(Target(false, label))
        machine.pushScope(ScopeKind.BLOCK, s.declared)
        for (c in s.cases) hoistFunctions(c.body)
        try {
            for (i in start until s.cases.size) {
                if (i > start) trace.fellInto = if (s.cases[i].test == null) "default" else "case " + text.text(s.cases[i].test!!.span)
                statements(s.cases[i].body)
            }
            trace.fellInto = null
        } catch (b: BreakSignal) {
            if (b.label != null && b.label != label) throw b
            trace.fellInto = null
            machine.popScopesTo(depth + 1)
        } finally {
            targets.removeAt(targets.lastIndex)
        }
        machine.popScope()
    }

    private fun labeled(s: Stmt.Labeled) {
        when (val body = s.body) {
            is Stmt.While -> whileLoop(body, s.label)
            is Stmt.DoWhile -> doWhileLoop(body, s.label)
            is Stmt.For -> forLoop(body, s.label)
            is Stmt.ForOf -> forOfLoop(body, s.label)
            is Stmt.Switch -> switchStatement(body, s.label)
            else -> {
                val depth = machine.scopeDepth
                targets.add(Target(false, s.label))
                try {
                    statement(body)
                } catch (b: BreakSignal) {
                    if (b.label != s.label) throw b
                    machine.popScopesTo(depth)
                } finally {
                    targets.removeAt(targets.lastIndex)
                }
            }
        }
    }

    /** What a loop does when its body ends in `break` or `continue`. */
    private enum class Exit { NORMAL, BREAK, CONTINUE }

    /**
     * Runs one round of a loop's body. [scopeKeep] and [loopBase] say what to close when the body ends in `break` (the loop's
     * own entry goes too) or `continue` (the loop's own entry stays).
     */
    private fun runBody(body: Stmt, label: String?, scopeKeep: Int, loopBase: Int): Exit {
        try {
            statement(body)
            return Exit.NORMAL
        } catch (b: BreakSignal) {
            if (b.label != null && b.label != label) throw b
            machine.popScopesTo(scopeKeep)
            machine.popLoopsTo(loopBase)
            return Exit.BREAK
        } catch (c: ContinueSignal) {
            if (c.label != null && c.label != label) throw c
            machine.popScopesTo(scopeKeep)
            machine.popLoopsTo(loopBase + 1)
            return Exit.CONTINUE
        }
    }

    private fun enterLoop(line: Int): Int {
        val run = (runs[line] ?: 0) + 1
        runs[line] = run
        return run
    }

    private fun whileLoop(s: Stmt.While, label: String?) {
        val line = s.span.startLine
        val run = enterLoop(line)
        val scopeDepth = machine.scopeDepth
        val loopDepth = machine.loopDepth
        machine.pushLoop(LoopPos(line, run, 0, LoopPart.CONDITION))
        targets.add(Target(true, label))
        try {
            var round = 0
            while (true) {
                round++
                trace.round()
                machine.setLoop(LoopPos(line, run, round, LoopPart.CONDITION))
                if (!condition(s.test, Construct.WHILE, round)) break
                machine.setLoop(LoopPos(line, run, round, LoopPart.BODY))
                if (runBody(s.body, label, scopeDepth, loopDepth) == Exit.BREAK) return
            }
        } finally {
            targets.removeAt(targets.lastIndex)
        }
        machine.popLoopsTo(loopDepth)
    }

    private fun doWhileLoop(s: Stmt.DoWhile, label: String?) {
        val line = s.span.startLine
        val run = enterLoop(line)
        val scopeDepth = machine.scopeDepth
        val loopDepth = machine.loopDepth
        machine.pushLoop(LoopPos(line, run, 1, LoopPart.BODY))
        targets.add(Target(true, label))
        try {
            var round = 1
            while (true) {
                machine.setLoop(LoopPos(line, run, round, LoopPart.BODY))
                if (runBody(s.body, label, scopeDepth, loopDepth) == Exit.BREAK) return
                machine.setLoop(LoopPos(line, run, round, LoopPart.CONDITION))
                if (!condition(s.test, Construct.DO_WHILE, round + 1)) break
                round++
                trace.round()
            }
        } finally {
            targets.removeAt(targets.lastIndex)
        }
        machine.popLoopsTo(loopDepth)
    }

    private fun forLoop(s: Stmt.For, label: String?) {
        val line = s.span.startLine
        val run = enterLoop(line)
        val scopeDepth = machine.scopeDepth
        val loopDepth = machine.loopDepth
        machine.pushScope(ScopeKind.LOOP, s.declared)
        machine.pushLoop(LoopPos(line, run, 0, LoopPart.INIT))
        targets.add(Target(true, label))
        try {
            s.init?.let { statement(it) }
            var round = 0
            while (true) {
                round++
                trace.round()
                machine.setLoop(LoopPos(line, run, round, LoopPart.CONDITION))
                if (s.test != null && !condition(s.test, Construct.FOR, round)) break
                machine.setLoop(LoopPos(line, run, round, LoopPart.BODY))
                val exit = runBody(s.body, label, scopeDepth + 1, loopDepth)
                if (exit == Exit.BREAK) {
                    machine.popScopesTo(scopeDepth)
                    return
                }
                // Each round has a variable of its own for a closure made in it: the next round starts from a copy.
                for (sym in s.declared) machine.renew(sym)
                machine.setLoop(LoopPos(line, run, round, LoopPart.UPDATE))
                for (u in s.update) expressionStatement(u)
            }
        } finally {
            targets.removeAt(targets.lastIndex)
        }
        machine.popLoopsTo(loopDepth)
        machine.popScopesTo(scopeDepth)
    }

    private fun forOfLoop(s: Stmt.ForOf, label: String?) {
        val line = s.span.startLine
        val run = enterLoop(line)
        val scopeDepth = machine.scopeDepth
        val loopDepth = machine.loopDepth
        identValues.clear()
        val iterable = eval(s.iterable)
        val subject = text.text(s.iterable.span)
        val subjectShown = Ops.show(iterable)
        val isArray = iterable is RV.Arr
        val chars = ArrayList<RV>()
        when (iterable) {
            is RV.Arr -> {}
            is RV.Str -> chars.addAll(codePoints(iterable.s))
            else -> typeError(notIterable(iterable, subject), s.iterable.span)
        }
        machine.pushScope(ScopeKind.LOOP, s.declared)
        machine.pushLoop(LoopPos(line, run, 0, LoopPart.CONDITION))
        targets.add(Target(true, label))
        val header = "${s.decl.name.ifEmpty { text.text(s.decl.pat.span) }} of $subject"
        try {
            var i = 0
            while (true) {
                trace.round()
                val has = if (isArray) i < (iterable as RV.Arr).items.size else i < chars.size
                machine.setLoop(LoopPos(line, run, i + 1, LoopPart.CONDITION))
                if (!has) {
                    emit(Event.Condition(Construct.FOR_EACH, header, "$header = $subjectShown", false), s.iterable.span, if (isArray) Narrator.forOfDoneItems(subject) else Narrator.forOfDone(subject))
                    break
                }
                emit(
                    Event.Condition(Construct.FOR_EACH, header, "$header = $subjectShown", true),
                    s.iterable.span,
                    if (isArray) Narrator.forOfNextItem(subject, i) else Narrator.forOfNext(subject, i),
                )
                machine.setLoop(LoopPos(line, run, i + 1, LoopPart.BODY))
                val value = if (isArray) (iterable as RV.Arr).items[i].also { trace.reads.add(Loc.Element(iterable.id, i)) } else chars[i]
                for (sym in s.declared) machine.renew(sym)
                val pat = s.decl.pat
                if (pat is Pat.Name) {
                    val sym = pat.sym!!
                    val cell = machine.cell(sym)
                    if (s.kind == VarKind.VAR) {
                        val old = cell.value
                        val (loc, shown) = machine.store(cell, value)
                        emit(Event.Assign(loc, machine.toValue(old), shown, "="), s.decl.span, Narrator.assign(sym.name, Ops.show(old), Ops.show(value)))
                    } else {
                        val (loc, shown) = machine.store(cell, value)
                        val told = if (isArray) Narrator.forOfDeclareItem(sym.name, Ops.show(value), subject, i) else Narrator.forOfDeclare(sym.name, Ops.show(value), subject, i)
                        emit(Event.Declare(loc, shown), s.decl.span, told)
                    }
                } else {
                    destructure(pat, value, "$subject[$i]") { leaf, v, from -> declareLeaf(s.kind, leaf as Pat.Name, v, from) }
                }
                if (runBody(s.body, label, scopeDepth + 1, loopDepth) == Exit.BREAK) {
                    machine.popScopesTo(scopeDepth)
                    return
                }
                i++
            }
        } finally {
            targets.removeAt(targets.lastIndex)
        }
        machine.popLoopsTo(loopDepth)
        machine.popScopesTo(scopeDepth)
    }

    private fun codePoints(s: String): List<RV> {
        val out = ArrayList<RV>()
        var k = 0
        while (k < s.length) {
            val cp = s.codePointAt(k)
            out.add(RV.Str(String(Character.toChars(cp))))
            k += Character.charCount(cp)
        }
        return out
    }

    private fun notIterable(v: RV, sourceText: String): String = when (v) {
        RV.Undef, RV.Null -> "${Ops.toStr(v)} is not iterable (cannot read property Symbol(Symbol.iterator))"
        else -> "$sourceText is not iterable"
    }

    /** One check of a loop: the step, and whether to go on. */
    private fun condition(test: Expr, construct: Construct, round: Int): Boolean {
        identValues.clear()
        skipped.clear()
        val v = eval(test)
        val result = Ops.truthy(v)
        val explain = conditionExplain(test, v)
        val told = if (construct == Construct.DO_WHILE) Narrator.doWhileCondition(explain, result, round) else Narrator.loopCondition(explain, result, round)
        emit(Event.Condition(construct, text.text(test.span), filled(test), result), test.span, told)
        return result
    }

    // ---- Expressions ----

    /** The value of an expression that is a whole statement's value (a starting value, a condition): forgets what earlier ones read. */
    private fun evalTop(e: Expr, hint: String? = null): RV {
        identValues.clear()
        skipped.clear()
        return evalNamed(e, hint)
    }

    /** A function written where a name is given to it (`const f = () => ...`, `{ f: () => ... }`) has that name. */
    private fun evalNamed(e: Expr, hint: String?): RV {
        if (hint != null) {
            val inner = unwrap(e)
            if (inner is Expr.FuncExpr && inner.func.name == null) return makeClosure(inner.func, hint)
        }
        return eval(e)
    }

    private fun nullish(v: RV) = v === RV.Null || v === RV.Undef

    private fun eval(e: Expr): RV = when (e) {
        is Expr.Num -> RV.Num(e.value)
        is Expr.Str -> RV.Str(e.value)
        is Expr.Bool -> RV.of(e.value)
        is Expr.Null -> RV.Null
        is Expr.Paren -> eval(e.inner)
        is Expr.Template -> template(e)
        is Expr.Ident -> ident(e)
        is Expr.Unary -> unary(e)
        is Expr.Update -> update(e, top = false)
        is Expr.Binary -> binary(e)
        is Expr.Cond -> if (Ops.truthy(eval(e.test))) eval(e.then) else eval(e.orElse)
        is Expr.Assign -> assign(e, top = false)
        is Expr.AssignPattern -> assignPattern(e)
        is Expr.Comma -> {
            var last: RV = RV.Undef
            for (p in e.parts) last = eval(p)
            last
        }
        is Expr.Call -> call(e)
        is Expr.Member -> member(e)
        is Expr.Index -> index(e)
        is Expr.OptChain -> eval(e.inner).let { if (it === RV.Short) RV.Undef else it }
        is Expr.As -> eval(e.inner)
        is Expr.NonNull -> eval(e.inner)
        is Expr.New -> newExpression(e)
        is Expr.Await -> awaitValue(e)
        is Expr.ArrayLit -> arrayLiteral(e)
        is Expr.ObjectLit -> objectLiteral(e)
        is Expr.FuncExpr -> makeClosure(e.func, null)
        is Expr.This -> machine.thisValue ?: RV.Undef
        is Expr.Spread -> error("spread outside a list")
        is Expr.Super -> error("super outside a call")
    }

    private fun ident(e: Expr.Ident): RV {
        val sym = e.sym
        if (sym == null) {
            return when (e.name) {
                "undefined" -> RV.Undef
                "NaN" -> RV.Num(Double.NaN)
                "Infinity" -> RV.Num(Double.POSITIVE_INFINITY)
                else -> error("${e.name} is a global that is not a value")
            }
        }
        val v = read(sym, e.span)
        if (v !is RV.Ref) identValues[e] = Ops.show(v)
        return v
    }

    /** Reads a variable. One still in the dead zone is a `ReferenceError`. */
    private fun read(sym: Sym, span: Span): RV {
        val v = machine.peek(sym)
        if (v === RV.Unset) {
            val message = "Cannot access '${sym.name}' before initialization"
            throwJs("ReferenceError", message, span, Narrator.throwBecause(message, "ReferenceError"))
        }
        return v
    }

    private fun template(e: Expr.Template): RV {
        val sb = StringBuilder(e.quasis[0])
        for ((i, part) in e.exprs.withIndex()) {
            sb.append(strOf(eval(part), part.span))
            sb.append(e.quasis[i + 1])
        }
        return limited(sb.toString())
    }

    /** Joined text longer than `maxTextChars` is cut there and ends the run at the next step (rule 4.8). */
    private fun limited(s: String): RV.Str {
        if (s.length > limits.maxTextChars) {
            trace.textCut = true
            return RV.Str(s.substring(0, limits.maxTextChars))
        }
        return RV.Str(s)
    }

    private fun unary(e: Expr.Unary): RV {
        if (e.op == "typeof") {
            // `typeof` of a name in the dead zone still throws, as in JavaScript.
            return RV.Str(Ops.typeOf(eval(e.operand)))
        }
        val v = eval(e.operand)
        return when (e.op) {
            "!" -> RV.of(!Ops.truthy(v))
            "-" -> RV.Num(-Ops.toNumber(v))
            "+" -> RV.Num(Ops.toNumber(v))
            "~" -> RV.Num(JsNumber.toInt32(Ops.toNumber(v)).inv().toDouble())
            "void" -> RV.Undef
            else -> error("unary ${e.op}")
        }
    }

    private fun binary(e: Expr.Binary): RV {
        when (e.op) {
            "&&" -> {
                val l = eval(e.left)
                if (!Ops.truthy(l)) {
                    skipped[e] = l
                    return l
                }
                return eval(e.right)
            }
            "||" -> {
                val l = eval(e.left)
                if (Ops.truthy(l)) {
                    skipped[e] = l
                    return l
                }
                return eval(e.right)
            }
            "??" -> {
                val l = eval(e.left)
                if (!nullish(l)) {
                    skipped[e] = l
                    return l
                }
                return eval(e.right)
            }
        }
        val l = eval(e.left)
        val r = eval(e.right)
        return operate(e.op, l, r, e.span)
    }

    /** `String(v)`: an object whose class writes its own `toString` is converted by calling it. */
    private fun strOf(v: RV, span: Span): String {
        if (v is RV.Rec) {
            val m = v.cls?.findMethod("toString")
            if (m != null) return Ops.toStr(invoke(m.second, frameName(m.second, "toString"), emptyList(), v, span))
        }
        return Ops.toStr(v)
    }

    private fun operate(op: String, l: RV, r: RV, span: Span? = null): RV = when (op) {
        "+" -> {
            val lc = if (span != null && l is RV.Rec) RV.Str(strOf(l, span)) else l
            val rc = if (span != null && r is RV.Rec) RV.Str(strOf(r, span)) else r
            val v = Ops.add(lc, rc)
            if (v is RV.Str) limited(v.s) else v
        }
        "-", "*", "/", "%", "**", "&", "|", "^", "<<", ">>", ">>>" -> Ops.arithmetic(op, l, r)
        "<", ">", "<=", ">=" -> RV.of(Ops.compare(op, l, r))
        "==" -> RV.of(Ops.looseEquals(l, r))
        "!=" -> RV.of(!Ops.looseEquals(l, r))
        "===" -> RV.of(Ops.strictEquals(l, r))
        "!==" -> RV.of(!Ops.strictEquals(l, r))
        else -> error("binary $op")
    }

    // ---- Places: what an assignment writes to ----

    private sealed class Place(val text: String) {
        class Var(val sym: Sym, text: String, val span: Span) : Place(text)
        class Field(val rec: RV.Rec, val key: String, text: String) : Place(text)
        class Elem(val arr: RV.Arr, val index: Int, text: String) : Place(text)
        class Static(val owner: ClassRt, val key: String, text: String) : Place(text)
    }

    private fun resolvePlace(target: Expr): Place {
        val t = unwrap(target)
        return when (t) {
            is Expr.Ident -> Place.Var(t.sym!!, t.name, t.span)
            is Expr.Member -> {
                val obj = eval(t.obj)
                memberPlace(obj, t.name, text.text(t.span), t.nameSpan, t.span)
            }
            is Expr.Index -> {
                val obj = eval(t.obj)
                val idx = eval(t.index)
                if (nullish(obj)) typeError("Cannot set properties of ${Ops.toStr(obj)} (setting '${Ops.toStr(idx)}')", t.span)
                val key = Ops.toStr(idx)
                if (obj is RV.Arr) {
                    val i = (idx as? RV.Num)?.v ?: key.toIntOrNull()?.toDouble()
                    if (i != null && i >= 0 && Math.floor(i) == i && i < Int.MAX_VALUE) return Place.Elem(obj, i.toInt(), text.text(t.span))
                    typeError("Cannot set non-index properties of an array: '$key'", t.span)
                }
                memberPlace(obj, key, text.text(t.span), t.index.span, t.span)
            }
            else -> error("not a place")
        }
    }

    private fun memberPlace(obj: RV, key: String, shown: String, keySpan: Span, span: Span): Place = when {
        nullish(obj) -> typeError("Cannot set properties of ${Ops.toStr(obj)} (setting '$key')", span)
        obj is RV.Rec -> Place.Field(obj, key, shown)
        obj is RV.Cls -> Place.Static(obj.rt.findStaticValueOwner(key) ?: obj.rt, key, shown)
        else -> typeError("Cannot create property '$key' on ${Ops.typeOf(obj)} '${Ops.toStr(obj)}'", span)
    }

    private fun placeRead(p: Place, span: Span): RV = when (p) {
        is Place.Var -> read(p.sym, span)
        is Place.Field -> p.rec.props[p.key]?.also { trace.reads.add(Loc.Field(p.rec.id, p.key)) } ?: RV.Undef
        is Place.Elem -> if (p.index < p.arr.items.size) p.arr.items[p.index].also { trace.reads.add(Loc.Element(p.arr.id, p.index)) } else RV.Undef
        is Place.Static -> p.owner.staticValues[p.key] ?: RV.Undef
    }

    /** Writes a value; returns where it was written and what is shown there. */
    private fun placeWrite(p: Place, v: RV): Pair<Loc, Value> = when (p) {
        is Place.Var -> machine.store(machine.cell(p.sym), v)
        is Place.Field -> {
            machine.recSet(p.rec, p.key, v)
            Loc.Field(p.rec.id, p.key) to machine.toValue(v)
        }
        is Place.Elem -> {
            if (p.index < p.arr.items.size) {
                machine.arrSet(p.arr, p.index, v)
            } else {
                // Writing past the end leaves holes in JavaScript; here the gap is filled with undefined.
                while (p.arr.items.size < p.index) machine.arrAdd(p.arr, RV.Undef)
                machine.arrAdd(p.arr, v)
            }
            Loc.Element(p.arr.id, p.index) to machine.toValue(v)
        }
        is Place.Static -> {
            p.owner.staticValues[p.key] = v
            machine.setStatic(p.owner.name, p.key, v) to machine.toValue(v)
        }
    }

    private fun checkWritable(p: Place, span: Span) {
        if (p is Place.Var && p.sym.isConst) typeError("Assignment to constant variable.", span)
    }

    // ---- Assignment ----

    private fun assign(e: Expr.Assign, top: Boolean): RV {
        val place = resolvePlace(e.target)
        val old = placeRead(place, e.target.span.let { if (place is Place.Var) it else e.span })
        checkWritable(place, e.target.span)
        val op = e.op
        val value: RV
        var assigned = true
        var operand: RV = RV.Undef
        when (op) {
            "=" -> value = evalNamed(e.value, if (place is Place.Var) place.sym.name else (place as? Place.Field)?.key)
            "&&=", "||=", "??=" -> {
                val keep = when (op) {
                    "&&=" -> !Ops.truthy(old)
                    "||=" -> Ops.truthy(old)
                    else -> !nullish(old)
                }
                if (keep) {
                    value = old
                    assigned = false
                } else {
                    value = eval(e.value)
                }
            }
            else -> {
                operand = eval(e.value)
                value = operate(op.dropLast(1), old, operand, e.span)
            }
        }
        if (!assigned && !top) return value
        val (loc, shown) = placeWrite(place, value)
        val oldShown = Ops.show(old)
        val newShown = Ops.show(value)
        val name = place.text
        val narration = when {
            op == "=" && top -> if (place is Place.Var) Narrator.assign(name, oldShown, newShown, explain(e.value, value)) else Narrator.assignPlace(name, oldShown, newShown, explain(e.value, value))
            op == "&&=" || op == "||=" || op == "??=" ->
                Narrator.logicalAssign(text.text(e.span), op, name, oldShown, !assigned, newShown)
            op != "=" && top -> Narrator.compound(text.text(e.span), op, Ops.show(operand), name, oldShown, newShown)
            else -> Narrator.assignInside(text.text(e.span), name, newShown)
        }
        emit(Event.Assign(loc, machine.toValue(old), shown, op), e.span, narration)
        return value
    }

    private fun update(e: Expr.Update, top: Boolean): RV {
        val place = resolvePlace(e.target)
        val old = placeRead(place, e.target.span)
        checkWritable(place, e.target.span)
        val oldNumber = Ops.toNumber(old)
        val newNumber = if (e.op == "++") oldNumber + 1 else oldNumber - 1
        val (loc, shown) = placeWrite(place, RV.Num(newNumber))
        val oldShown = Ops.show(RV.Num(oldNumber))
        val newShown = Ops.show(RV.Num(newNumber))
        val src = text.text(e.span)
        val name = place.text
        val narration = when {
            top -> Narrator.incDecStatement(src, e.op, name, Ops.show(old), newShown)
            e.prefix -> Narrator.prefixInside(src, name, newShown)
            else -> Narrator.postfixInside(src, name, oldShown, newShown)
        }
        emit(Event.Assign(loc, machine.toValue(old), shown, e.op), e.span, narration)
        return RV.Num(if (e.prefix) newNumber else oldNumber)
    }

    /** `[a, b] = [b, a]`: each target gets its part of the value, one step each. */
    private fun assignPattern(e: Expr.AssignPattern): RV {
        val value = eval(e.value)
        destructure(e.pat, value, text.text(e.value.span)) { leaf, v, from -> assignLeaf(leaf, v, from) }
        return value
    }

    private fun assignLeaf(leaf: Pat, value: RV, from: String) {
        val target = (leaf as Pat.Target).expr
        val place = resolvePlace(target)
        val old = placeRead(place, target.span)
        checkWritable(place, target.span)
        val (loc, shown) = placeWrite(place, value)
        val narration = if (place is Place.Var) Narrator.assignFrom(place.text, Ops.show(old), Ops.show(value), from)
        else Narrator.assignPlace(place.text, Ops.show(old), Ops.show(value), null)
        emit(Event.Assign(loc, machine.toValue(old), shown, "="), target.span, narration)
    }

    // ---- Destructuring ----

    /** Takes [value] apart as [pat] says; [bind] receives every name or place that gets a value, with where the value came from. */
    private fun destructure(pat: Pat, value: RV, from: String, bind: (Pat, RV, String) -> Unit) {
        when (pat) {
            is Pat.Name, is Pat.Target -> bind(pat, value, from)
            is Pat.ObjectPat -> {
                if (nullish(value)) {
                    val first = pat.props.firstOrNull()
                    val what = Ops.toStr(value)
                    val message = if (first != null) "Cannot destructure property '${first.key}' of '$from' as it is $what." else "Cannot destructure '$from' as it is $what."
                    typeError(message, pat.span)
                }
                val used = ArrayList<String>()
                for (p in pat.props) {
                    val key = if (p.computed != null) Ops.toStr(eval(p.computed)) else p.key
                    used.add(key)
                    var v = getMember(value, key)
                    if (v === RV.Undef && p.default != null) v = evalNamed(p.default, (p.target as? Pat.Name)?.name)
                    destructure(p.target, v, "$from.$key", bind)
                }
                pat.rest?.let { restPat ->
                    val r = machine.allocRec(null)
                    when (value) {
                        is RV.Rec -> for (k in value.keys()) if (k !in used) r.props[k] = value.props[k]!!
                        is RV.Arr -> for ((i, item) in value.items.withIndex()) if (i.toString() !in used) r.props[i.toString()] = item
                        else -> {}
                    }
                    machine.putRec(r)
                    destructure(restPat, r, from, bind)
                }
            }
            is Pat.ArrayPat -> {
                val items: List<RV> = when (value) {
                    is RV.Arr -> value.items
                    is RV.Str -> codePoints(value.s)
                    else -> typeError(notIterable(value, from), pat.span)
                }
                for ((i, el) in pat.elements.withIndex()) {
                    if (el == null) continue
                    if (value is RV.Arr && i < items.size) trace.reads.add(Loc.Element(value.id, i))
                    var v = items.getOrElse(i) { RV.Undef }
                    if (v === RV.Undef && el.default != null) v = evalNamed(el.default, (el.target as? Pat.Name)?.name)
                    destructure(el.target, v, "$from[$i]", bind)
                }
                pat.rest?.let { restPat ->
                    destructure(restPat, machine.allocArray(if (items.size > pat.elements.size) items.subList(pat.elements.size, items.size) else emptyList()), from, bind)
                }
            }
        }
    }

    // ---- Members and indexes ----

    private fun isNamespace(e: Expr): Boolean {
        val inner = unwrap(e)
        return inner is Expr.Ident && inner.sym == null && inner.name in NAMESPACES
    }

    /** `value.name` for any value that is not null or undefined. */
    private fun getMember(recv: RV, name: String): RV = when (recv) {
        is RV.Rec -> {
            val own = recv.props[name]
            if (own != null) {
                trace.reads.add(Loc.Field(recv.id, name))
                own
            } else {
                recv.cls?.findMethod(name)?.let { (owner, callable) -> methodValue(owner, name, callable) } ?: RV.Undef
            }
        }
        is RV.Cls -> {
            val owner = recv.rt.findStaticValueOwner(name)
            if (owner != null) {
                owner.staticValues[name]!!
            } else {
                recv.rt.findStatic(name)?.let { (o, callable) -> methodValue(o, name, callable) } ?: lib.property(recv, name)
            }
        }
        is RV.Arr -> if (name == "length") RV.of(recv.items.size) else RV.Undef
        else -> lib.property(recv, name)
    }

    /** A method read as a value is one function for every read. */
    private fun methodValue(owner: ClassRt, name: String, callable: Callable): RV.Fn =
        owner.methodValues.getOrPut((if (callable.func.isStatic) "static " else "") + name) {
            machine.allocFn(callable, name, text.raw(callable.func.span), "${owner.name}.$name")
        }

    private fun member(e: Expr.Member): RV {
        if (isNamespace(e.obj)) {
            val ns = (unwrap(e.obj) as Expr.Ident).name
            return lib.constant(ns, e.name)
        }
        val receiver = eval(e.obj)
        if (receiver === RV.Short) return RV.Short
        if (nullish(receiver)) {
            if (e.optional) return RV.Short
            typeError("Cannot read properties of ${Ops.toStr(receiver)} (reading '${e.name}')", e.nameSpan)
        }
        return getMember(receiver, e.name)
    }

    private fun index(e: Expr.Index): RV {
        val receiver = eval(e.obj)
        if (receiver === RV.Short) return RV.Short
        if (nullish(receiver) && e.optional) return RV.Short
        val idx = eval(e.index)
        if (nullish(receiver)) typeError("Cannot read properties of ${Ops.toStr(receiver)} (reading '${Ops.toStr(idx)}')", e.span)
        return getIndexed(receiver, idx)
    }

    private fun getIndexed(receiver: RV, idx: RV): RV {
        when (receiver) {
            is RV.Str -> {
                if (idx is RV.Num) {
                    val i = idx.v
                    return if (i >= 0 && i < receiver.s.length && Math.floor(i) == i) RV.Str(receiver.s[i.toInt()].toString()) else RV.Undef
                }
                val key = Ops.toStr(idx)
                if (key == "length") return RV.of(receiver.s.length)
                val n = key.toIntOrNull()
                return if (n != null && n >= 0 && n < receiver.s.length && n.toString() == key) RV.Str(receiver.s[n].toString()) else RV.Undef
            }
            is RV.Arr -> {
                val i = (idx as? RV.Num)?.v
                if (i != null) {
                    if (i >= 0 && i < receiver.items.size && Math.floor(i) == i) {
                        trace.reads.add(Loc.Element(receiver.id, i.toInt()))
                        return receiver.items[i.toInt()]
                    }
                    // A box that is not there reads `undefined`: it is still a read, and the boxes show it in the error colour.
                    if (Math.floor(i) == i) trace.reads.add(Loc.Element(receiver.id, i.toInt()))
                    return getMember(receiver, JsNumber.toString(i))
                }
                val key = Ops.toStr(idx)
                val n = key.toIntOrNull()
                if (n != null && n >= 0 && n < receiver.items.size && n.toString() == key) {
                    trace.reads.add(Loc.Element(receiver.id, n))
                    return receiver.items[n]
                }
                return getMember(receiver, key)
            }
            else -> return getMember(receiver, Ops.toStr(idx))
        }
    }

    // ---- Array and object literals ----

    private fun spreadItems(v: RV, span: Span): List<RV> = when (v) {
        is RV.Arr -> v.items
        is RV.Str -> codePoints(v.s)
        else -> typeError(notIterable(v, text.text(span)), span)
    }

    private fun arrayLiteral(e: Expr.ArrayLit): RV {
        val arr = machine.allocArray(emptyList())
        val items = ArrayList<RV>()
        for (el in e.elements) {
            if (el is Expr.Spread) items.addAll(spreadItems(eval(el.inner), el.inner.span)) else items.add(eval(el))
        }
        machine.arrReplace(arr, items)
        return arr
    }

    private fun objectLiteral(e: Expr.ObjectLit): RV {
        val rec = machine.allocRec(null)
        for (p in e.props) {
            when (p.kind) {
                ObjProp.Kind.SPREAD -> {
                    val v = eval(p.value!!)
                    when (v) {
                        is RV.Rec -> for (k in v.keys()) rec.props[k] = v.props[k]!!
                        is RV.Arr -> for ((i, item) in v.items.withIndex()) rec.props[i.toString()] = item
                        is RV.Str -> for ((i, ch) in v.s.withIndex()) rec.props[i.toString()] = RV.Str(ch.toString())
                        else -> {}
                    }
                }
                ObjProp.Kind.SHORTHAND -> {
                    rec.props[p.key] = eval(p.value!!)
                }
                ObjProp.Kind.VALUE -> {
                    val key = if (p.computed != null) Ops.toStr(eval(p.computed)) else p.key
                    rec.props[key] = evalNamed(p.value!!, key)
                }
                ObjProp.Kind.METHOD -> {
                    val key = if (p.computed != null) Ops.toStr(eval(p.computed)) else p.key
                    rec.props[key] = makeClosure((p.value as Expr.FuncExpr).func, key)
                }
            }
        }
        machine.putRec(rec)
        return rec
    }

    // ---- Functions ----

    /** Makes the function value for [func]: it holds the variables the checker found it uses. */
    private fun makeClosure(func: Func, hint: String?): RV.Fn {
        val captured = HashMap<Sym, Cell>()
        var selfCell: Cell? = null
        for (sym in func.captures) {
            if (sym === func.selfSym) {
                selfCell = Cell(sym, RV.Unset)
                captured[sym] = selfCell
            } else {
                captured[sym] = machine.cell(sym)
            }
        }
        val callable = Callable(func, captured, machine.homeClass, if (func.isArrow) machine.thisValue else null)
        val name = func.name ?: hint ?: func.inferredName ?: ""
        val params = func.params.joinToString(", ") { (if (it.rest) "..." else "") + it.name.ifEmpty { "_" } }
        val label = if (func.isArrow) "($params) =>" else "${name.ifEmpty { "function" }}($params)"
        val fn = machine.allocFn(callable, name, text.raw(func.span), label)
        selfCell?.let { it.value = fn }
        return fn
    }

    /** The name the frame of a call shows. */
    private fun frameName(callable: Callable, fnName: String): String {
        val func = callable.func
        return when {
            func.kind == FuncKind.METHOD && callable.home != null -> "${callable.home.name}.${func.name}"
            func.kind == FuncKind.CONSTRUCTOR && callable.home != null -> "new ${callable.home.name}"
            fnName.isEmpty() -> "anonymous"
            else -> fnName
        }
    }

    /** The part of a function's first line that names it: the name, or the start up to the end of that line. */
    private fun headerSpan(func: Func): Span {
        if (func.name != null && func.nameSpan.startLine > 0 && func.kind != FuncKind.EXPRESSION) return func.nameSpan
        val line = func.span.startLine
        val endCol = if (func.span.endLine == line) func.span.endCol else text.lineEndCol(line)
        return Span(line, func.span.startCol, line, maxOf(endCol, func.span.startCol + 1))
    }

    /** Calls any value: a function of the program; anything else is a `TypeError`. */
    private fun callValue(f: RV, args: List<RV>, span: Span, thisVal: RV?, calleeText: String): RV = when (f) {
        is RV.Fn -> invoke(f.callable, frameName(f.callable, f.name), args, if (f.callable.func.isArrow) f.callable.thisVal else thisVal, span)
        is RV.Cls -> typeError("Class constructor ${f.rt.name} cannot be invoked without 'new'", span)
        is RV.Native -> {
            nativeSpan = span
            val before = trace.steps.size
            val r = f.call(args)
            if (trace.steps.size == before) emit(Event.Op(null, f.name, emptyList(), null), span, Narrator.nativeNoop(f.name))
            r
        }
        else -> typeError("$calleeText is not a function", span)
    }

    /**
     * A call of code of the program (INTERPRETER_SPEC 4.4): arguments are already worked out; the frame goes on the stack with
     * its parameters, a `Call` step, the body's steps, a `Return` step, and the frame goes.
     */
    private fun invoke(c: Callable, name: String, args: List<RV>, thisVal: RV?, callSpan: Span, fromLoop: Boolean = false): RV {
        val func = c.func
        if (machine.frameCount >= limits.maxCallDepth) {
            val message = "Maximum call stack size exceeded"
            throwJs("RangeError", message, callSpan, Narrator.throwBecause(message, "RangeError"))
        }
        if (func.isAsync) return invokeAsync(c, name, args, thisVal, callSpan, fromLoop)
        val savedIdents = IdentityHashMap(identValues)
        val savedSkipped = IdentityHashMap(skipped)
        val savedTargets = ArrayList(targets)
        val callerName = if (fromLoop) "the event loop" else machine.frameName
        if (!fromLoop) machine.setCallerWaiting(callSpan.startLine)
        val header = headerSpan(func)
        machine.pushFrame(name, func.span.startLine, (thisVal as? RV.Rec)?.id, c, thisVal)
        val frameId = machine.frameId
        machine.pushScope(ScopeKind.PARAMETERS, func.paramSyms)
        machine.pushClosureScope()
        machine.pushScope(ScopeKind.BLOCK, func.bodyDeclared)
        func.body?.let { hoistFunctions(it.stmts) }
        targets.clear()
        try {
            val bindings = bindParameters(func, args)
            emit(Event.Call(frameId, name, args.map { machine.toValue(it) }), header, Narrator.call(name, bindings))
            val isBaseConstructor = func.kind == FuncKind.CONSTRUCTOR && c.home != null && c.home.parent == null
            if (isBaseConstructor) initMembers(c.home!!, thisVal as RV.Rec)
            var result: RV = RV.Undef
            try {
                val body = func.body
                if (body != null) {
                    statements(body.stmts)
                    returnStep(name, null, body.closeBrace, callerName)
                } else {
                    val e = func.exprBody!!
                    identValues.clear()
                    skipped.clear()
                    val v = evalNamed(e, null)
                    returnStep(name, v, e.span, callerName)
                    result = v
                }
            } catch (r: ReturnSignal) {
                result = r.value
            }
            machine.popFrame()
            if (!fromLoop) machine.setRunning()
            return result
        } catch (thrown: JsThrow) {
            machine.setState(FrameState.UNWINDING)
            trace.emit(Event.Unwind(frameId, name), thrown.at, Narrator.unwind(name))
            machine.popFrame()
            thrown.at = callSpan
            throw thrown
        } finally {
            identValues = savedIdents
            skipped = savedSkipped
            targets.clear()
            targets.addAll(savedTargets)
        }
    }

    // ---- Async functions ----

    private class Env(
        val idents: IdentityHashMap<Expr.Ident, String>,
        val skipped: IdentityHashMap<Expr.Binary, RV>,
        val targets: List<Target>,
        val libSpan: Span,
        val primitive: Boolean,
    )

    private fun saveEnv() = Env(IdentityHashMap(identValues), IdentityHashMap(skipped), ArrayList(targets), libSpan, primitiveReceiver)

    private fun restoreEnv(e: Env) {
        identValues = e.idents
        skipped = e.skipped
        targets.clear()
        targets.addAll(e.targets)
        libSpan = e.libSpan
        primitiveReceiver = e.primitive
    }

    /** Runs [co] until it pauses or ends; what the evaluator was in the middle of is still as it was when this returns. */
    private fun switchInto(co: Coroutine) {
        val saved = saveEnv()
        try {
            co.resume()
        } finally {
            restoreEnv(saved)
        }
    }

    /**
     * A call of an async function: the frame goes on the stack and the body runs on a thread of its own until its first
     * `await`; the caller gets the promise back. Whoever is waiting for the call goes on as soon as the body pauses or ends.
     */
    private fun invokeAsync(c: Callable, name: String, args: List<RV>, thisVal: RV?, callSpan: Span, fromLoop: Boolean): RV {
        val func = c.func
        if (liveCoroutines >= MAX_COROUTINES) throw LimitSignal(LimitKind.HEAP)
        val promise = async.newPromise()
        if (!fromLoop) machine.setCallerWaiting(callSpan.startLine)
        val header = headerSpan(func)
        machine.pushFrame(name, func.span.startLine, (thisVal as? RV.Rec)?.id, c, thisVal)
        val frameId = machine.frameId
        machine.pushScope(ScopeKind.PARAMETERS, func.paramSyms)
        machine.pushClosureScope()
        machine.pushScope(ScopeKind.BLOCK, func.bodyDeclared)
        func.body?.let { hoistFunctions(it.stmts) }
        asyncFrames[frameId] = promise
        val co = Coroutine { asyncBody(c, name, args, promise, frameId, header) }
        co.firstSegment = !fromLoop
        coroutines[frameId] = co
        liveCoroutines++
        switchInto(co)
        return promise
    }

    /** The code of an async call, on its own thread. */
    private fun asyncBody(c: Callable, name: String, args: List<RV>, promise: RV.Prom, frameId: Int, header: Span) {
        val func = c.func
        val co = coroutines[frameId]!!
        identValues = IdentityHashMap()
        skipped = IdentityHashMap()
        targets.clear()
        primitiveReceiver = false
        try {
            try {
                val bindings = bindParameters(func, args)
                emit(Event.Call(frameId, name, args.map { machine.toValue(it) }), header, Narrator.callAsync(name, bindings))
                var result: RV = RV.Undef
                try {
                    val body = func.body
                    if (body != null) {
                        statements(body.stmts)
                        asyncReturnStep(name, null, body.closeBrace, promise)
                    } else {
                        val e = func.exprBody!!
                        identValues.clear()
                        skipped.clear()
                        val v = evalNamed(e, null)
                        asyncReturnStep(name, v, e.span, promise)
                        result = v
                    }
                } catch (r: ReturnSignal) {
                    result = r.value
                }
                machine.popFrame()
                backToCaller(co)
                async.resolveWith(promise, result, lastAsyncReturn)
            } catch (thrown: JsThrow) {
                machine.setState(FrameState.UNWINDING)
                trace.emit(Event.Unwind(frameId, name), thrown.at, Narrator.unwindAsync(name, async.name(promise)))
                machine.popFrame()
                backToCaller(co)
                async.rejectWith(promise, thrown.value, thrown.span)
            }
        } finally {
            liveCoroutines--
            coroutines.remove(frameId)
            asyncFrames.remove(frameId)
        }
    }

    /** The first stretch of an async call is over (it paused or ended): the caller that waited for it runs again. */
    private fun backToCaller(co: Coroutine) {
        if (co.firstSegment) {
            co.firstSegment = false
            machine.setRunning()
        }
    }

    /** Where the return of the async call that ended last was written: the promise settles there. */
    private var lastAsyncReturn: Span = Span(1, 1, 1, 1)

    private fun asyncReturnStep(name: String, value: RV?, span: Span, promise: RV.Prom) {
        lastAsyncReturn = span
        machine.setReturning(value)
        val later = machine.frameId in finallyAhead
        emit(Event.Return(machine.frameId, name, value?.let { machine.toValue(it) }), span, Narrator.returnsAsync(name, value?.let { Ops.show(it) }, async.name(promise), later))
    }

    /** `await x`: the function's frame leaves the stack and waits on the shelf; the rest of the function is a microtask. */
    private fun awaitValue(e: Expr.Await): RV {
        val operand = eval(e.operand)
        val fid = machine.frameId
        val co = coroutines[fid] ?: throw UnsupportedAtRun("await outside an async function", e.span)
        val fn = machine.frameName
        val p = async.promiseResolve(operand, e.span, silent = true)
        machine.setLine(e.span.startLine)
        machine.suspendTop()
        backToCaller(co)
        var rejected = false
        var result: RV = RV.Undef
        fun wake(isRejected: Boolean, v: RV) {
            rejected = isRejected
            result = v
            machine.resumeFrame(fid)
            val shown = if (isRejected) ((v as? RV.Err)?.let { "${it.name}: ${it.message}" } ?: Ops.show(v)) else Ops.show(v)
            host.emit(Event.Async(AsyncKind.AWAIT_RESUME, async.currentTask, fid, p.id), e.span, Narrator.awaitResumes(fn, shown, isRejected))
            switchInto(co)
        }
        val reaction = Reaction(
            ReactionKind.AWAIT,
            Handler.Lib { v -> wake(false, v).let { RV.Undef } },
            Handler.Lib { err -> wake(true, err).let { RV.Undef } },
            null,
            "resume $fn",
            e.span.startLine,
            fid,
        )
        host.emit(Event.Async(AsyncKind.AWAIT_SUSPEND, null, fid, p.id), e.span, Narrator.awaitSuspends(fn, async.name(p), text.text(e.span)))
        async.performThen(p, reaction, e.span)
        val saved = saveEnv()
        co.pause()
        restoreEnv(saved)
        if (rejected) throw async.throwOf(result, e.span)
        return result
    }

    private fun labelOf(fn: RV, fallback: String): String = when {
        fn is RV.Fn && fn.name.isNotEmpty() -> fn.name
        fn is RV.Native -> fn.name
        else -> "$fallback callback"
    }

    private fun timerCall(e: Expr.Call, name: String): RV {
        val args = evalArgs(e.args)
        when (name) {
            "setTimeout" -> {
                val fn = args.getOrElse(0) { RV.Undef }
                return async.addTimer(fn, args.getOrNull(1), if (args.size > 2) args.subList(2, args.size) else emptyList(), labelOf(fn, "timer"), e.span)
            }
            "clearTimeout" -> async.clearTimer(args.getOrNull(0), e.span)
            else -> {
                val fn = args.getOrElse(0) { RV.Undef }
                async.queueMicrotask(fn, labelOf(fn, "microtask"), e.span)
            }
        }
        return RV.Undef
    }

    private fun promiseStatic(e: Expr.Call, name: String, args: List<RV>): RV {
        val first = args.getOrElse(0) { RV.Undef }
        return when (name) {
            "resolve" -> async.promiseResolve(first, e.span)
            "reject" -> async.newPromise().also { async.rejectWith(it, first, e.span) }
            "all", "race", "allSettled" -> {
                val items = (first as? RV.Arr)?.items ?: typeError("${Ops.show(first)} is not iterable", e.span)
                when (name) {
                    "all" -> async.all(items, e.span)
                    "race" -> async.race(items, e.span)
                    else -> async.allSettled(items, e.span)
                }
            }
            else -> throw UnsupportedAtRun("Promise.$name", e.span)
        }
    }

    private fun promiseMethod(e: Expr.Call, callee: Expr.Member, p: RV.Prom): RV {
        val args = evalArgs(e.args)
        val first = args.getOrElse(0) { RV.Undef }
        val second = args.getOrElse(1) { RV.Undef }
        val before = trace.steps.size
        val derived = when (callee.name) {
            "then" -> async.then(p, first, second, ReactionKind.THEN, labelOf(if (first is RV.Fn) first else second, "then"), e.span)
            "catch" -> async.then(p, RV.Undef, first, ReactionKind.CATCH, labelOf(first, "catch"), e.span)
            "finally" -> async.finallyOf(p, first, labelOf(first, "finally"), e.span)
            else -> typeError("${text.text(callee.span)} is not a function", e.span)
        }
        if (trace.steps.size == before) {
            emit(Event.Op(p.id, callee.name, emptyList(), machine.toValue(derived)), e.span, Narrator.thenRegistered(async.name(p), callee.name, async.name(derived)))
        }
        return derived
    }

    private fun newError(e: Expr.New, name: String): RV {
        val args = e.args.map { eval(it) }
        val message = if (args.isNotEmpty() && args[0] !== RV.Undef) Ops.toStr(args[0]) else ""
        return machine.allocErr(name, message)
    }

    /** `new Promise((resolve, reject) => ...)`: the executor runs now, and may settle the promise now or later. */
    private fun newPromise(e: Expr.New): RV {
        val executor = eval(e.args[0])
        val p = async.newPromise()
        val resolve = machine.allocNative("resolve") { a -> async.resolveWith(p, a.getOrElse(0) { RV.Undef }, nativeSpan).let { RV.Undef } }
        val reject = machine.allocNative("reject") { a -> async.rejectWith(p, a.getOrElse(0) { RV.Undef }, nativeSpan).let { RV.Undef } }
        try {
            callValue(executor, listOf(resolve, reject), e.span, null, "the executor")
        } catch (thrown: JsThrow) {
            async.rejectWith(p, thrown.value, e.span)
        }
        return p
    }

    /** The `Return` step: the frame is still there, in the state RETURNING, with the value. */
    private fun returnStep(name: String, value: RV?, span: Span, callerName: String) {
        machine.setReturning(value)
        val later = machine.frameId in finallyAhead
        val told = if (value == null) Narrator.finished(name, callerName, later) else Narrator.returns(name, Ops.show(value), callerName, later)
        emit(Event.Return(machine.frameId, name, value?.let { machine.toValue(it) }), span, told)
    }

    private fun returnStatement(s: Stmt.Return) {
        val v = s.value?.let { evalTop(it) }
        val promise = asyncFrames[machine.frameId]
        if (promise != null) asyncReturnStep(machine.frameName, v, s.span, promise)
        else returnStep(machine.frameName, v, s.span, machine.parentFrameName ?: FRAME_NAME)
        throw ReturnSignal(v ?: RV.Undef)
    }

    /** Gives the parameters their values (defaults, rest and patterns included) and returns `x = 3` for each, for the narration. */
    private fun bindParameters(func: Func, args: List<RV>): List<String> {
        val shown = ArrayList<String>()
        for ((i, p) in func.params.withIndex()) {
            var v: RV = if (p.rest) machine.allocArray(if (i < args.size) args.subList(i, args.size) else emptyList()) else args.getOrElse(i) { RV.Undef }
            if (v === RV.Undef && p.default != null && !p.rest) v = evalNamed(p.default, (p.pat as? Pat.Name)?.name)
            val pat = p.pat
            if (pat is Pat.Name) {
                machine.init(machine.cell(pat.sym!!), v)
                shown.add("${pat.name} = ${Narrator.clipValue(Ops.show(v), 20)}")
            } else {
                destructure(pat, v, "the argument") { leaf, value, _ -> machine.init(machine.cell((leaf as Pat.Name).sym!!), value) }
            }
        }
        return shown
    }

    private fun evalArgs(args: List<Expr>): List<RV> {
        val out = ArrayList<RV>(args.size)
        for (a in args) {
            if (a is Expr.Spread) out.addAll(spreadItems(eval(a.inner), a.inner.span)) else out.add(eval(a))
        }
        return out
    }

    // ---- Calls ----

    private fun call(e: Expr.Call): RV {
        val callee = unwrap(e.callee)
        when {
            callee is Expr.Super -> return superCall(e)
            callee is Expr.Ident && callee.sym == null && (callee.name == "setTimeout" || callee.name == "clearTimeout" || callee.name == "queueMicrotask") ->
                return timerCall(e, callee.name)
            callee is Expr.Ident && callee.sym == null -> {
                val args = evalArgs(e.args).toMutableList()
                if (callee.name == "String" && args.isNotEmpty() && args[0] is RV.Rec) args[0] = RV.Str(strOf(args[0], e.span))
                return library(e.span) { lib.callGlobal(callee.name, args) }
            }
            callee is Expr.Member && unwrap(callee.obj) is Expr.Super -> return superMethodCall(e, callee)
            callee is Expr.Member && isNamespace(callee.obj) -> {
                val ns = (unwrap(callee.obj) as Expr.Ident).name
                val args = evalArgs(e.args)
                if (ns == "console") return log(e, args)
                if (ns == "Promise") return promiseStatic(e, callee.name, args)
                return library(e.span) { lib.callStatic(ns, callee.name, args) }
            }
            callee is Expr.Member -> return methodCall(e, callee)
            else -> {
                val f = eval(callee)
                if (f === RV.Short) return RV.Short
                if (e.optional && nullish(f)) return RV.Short
                val args = evalArgs(e.args)
                return callValue(f, args, e.span, null, text.text(callee.span))
            }
        }
    }

    private fun methodCall(e: Expr.Call, callee: Expr.Member): RV {
        val receiver = eval(callee.obj)
        if (receiver === RV.Short) return RV.Short
        if (nullish(receiver)) {
            if (callee.optional) return RV.Short
            typeError("Cannot read properties of ${Ops.toStr(receiver)} (reading '${callee.name}')", callee.nameSpan)
        }
        val calleeText = text.text(callee.span)
        // The function to call: an own property that holds one, a method of the class, or a built-in method.
        val found: RV? = when (receiver) {
            is RV.Rec -> receiver.props[callee.name]
            is RV.Cls -> receiver.rt.findStaticValueOwner(callee.name)?.staticValues?.get(callee.name)
            else -> null
        }
        if (found != null) {
            if (e.optional && nullish(found)) return RV.Short
            val args = evalArgs(e.args)
            return callValue(found, args, e.span, receiver, calleeText)
        }
        if (receiver is RV.Rec) {
            val m = receiver.cls?.findMethod(callee.name)
            if (m != null) {
                if (e.optional && false) return RV.Short
                val args = evalArgs(e.args)
                return invoke(m.second, frameName(m.second, callee.name), args, receiver, e.span)
            }
        }
        if (receiver is RV.Cls) {
            val m = receiver.rt.findStatic(callee.name)
            if (m != null) {
                val args = evalArgs(e.args)
                return invoke(m.second, frameName(m.second, callee.name), args, receiver, e.span)
            }
        }
        if (receiver is RV.Prom) return promiseMethod(e, callee, receiver)
        if (!lib.hasMethod(receiver, callee.name)) {
            if (e.optional) return RV.Short
            val args = evalArgs(e.args)
            if (args.isEmpty() || true) typeError("$calleeText is not a function", e.span)
        }
        val args = evalArgs(e.args)
        if (receiver is RV.Str || receiver is RV.Num || receiver is RV.Bool) primitiveReceiver = true
        val result = library(e.span) { lib.callMethod(receiver, callee.name, args) }
        if (receiver is RV.Arr && lib.mutates(callee.name)) arrayOp(e, callee, receiver, args, result)
        return result
    }

    /** An array method that changes its array makes one `Op` step (INTERPRETER_SPEC 4.6). */
    private fun arrayOp(e: Expr.Call, callee: Expr.Member, arr: RV.Arr, args: List<RV>, result: RV) {
        val src = text.text(e.span)
        val shown = Narrator.clipValue(Ops.show(arr), 40)
        val given = args.joinToString(", ") { Narrator.clipValue(Ops.show(it), 20) }
        val effect = when (callee.name) {
            "push" -> "puts $given at the end: $shown."
            "unshift" -> "puts $given at the front: $shown."
            "pop" -> if (result === RV.Undef) "finds nothing to remove: $shown." else "removes ${Narrator.clipValue(Ops.show(result), 20)} from the end: $shown."
            "shift" -> if (result === RV.Undef) "finds nothing to remove: $shown." else "removes ${Narrator.clipValue(Ops.show(result), 20)} from the front: $shown."
            "splice" -> {
                val removed = (result as? RV.Arr)?.items?.size ?: 0
                val added = maxOf(args.size - 2, 0)
                "removes $removed and adds $added: $shown."
            }
            "sort" -> "sorts the array in place: $shown."
            "reverse" -> "reverses the array in place: $shown."
            else -> "fills the array: $shown."
        }
        emit(Event.Op(arr.id, callee.name, args.map { machine.toValue(it) }, machine.toValue(result)), e.span, Narrator.op(src, effect))
    }

    private fun log(e: Expr.Call, args: List<RV>): RV {
        val printed = library(e.span) { lib.format(args) }
        val line = if (printed.length > limits.maxOutputChars) printed.substring(0, limits.maxOutputChars) else printed
        machine.out.append(line).append('\n')
        val explain = if (e.args.size == 1 && !isLiteral(e.args[0])) explain(e.args[0], args[0]) else null
        emit(Event.Print(line + "\n"), e.span, Narrator.print(line, explain))
        return RV.Undef
    }

    private fun isLiteral(e: Expr): Boolean = when (e) {
        is Expr.Num, is Expr.Str, is Expr.Bool, is Expr.Null, is Expr.ArrayLit, is Expr.ObjectLit, is Expr.FuncExpr -> true
        is Expr.Paren -> isLiteral(e.inner)
        is Expr.Template -> e.exprs.isEmpty()
        else -> false
    }

    // ---- Classes ----

    private fun classDeclaration(s: Stmt.ClassDeclaration) {
        val decl = s.decl
        var parent: ClassRt? = null
        decl.superName?.let { superName ->
            val v = eval(superName)
            parent = (v as? RV.Cls)?.rt ?: typeError("Class extends value ${Ops.show(v)} is not a constructor or null", superName.span)
        }
        val rt = ClassRt(decl, decl.name, parent)
        rt.text = text.raw(decl.span)
        rt.env = machine.visibleCells()
        fun callableOf(f: Func): Callable {
            val captured = HashMap<Sym, Cell>()
            for (sym in f.captures) captured[sym] = machine.cell(sym)
            return Callable(f, captured, rt, null).also { machine.capture(it) }
        }
        for (m in decl.methods) {
            val name = m.name ?: continue
            if (m.isStatic) rt.staticMethods[name] = callableOf(m) else rt.methods[name] = callableOf(m)
        }
        decl.ctor?.let { rt.ctor = callableOf(it) }
        val cls = machine.allocClass(rt, "class ${decl.name}")
        // The class's own name is there while its static fields are set (`static instance = new Singleton()`).
        val cell = machine.cell(decl.sym!!)
        machine.init(cell, cls)
        val staticFields = decl.fields.filter { it.isStatic }
        machine.declareStatics(decl.name, staticFields.map { it.name to it.span.startLine })
        for (f in staticFields) {
            val v = f.init?.let { init -> machine.withThisAndEnv(cls, rt.env) { evalTop(init, f.name) } } ?: RV.Undef
            rt.staticValues[f.name] = v
            machine.setStatic(decl.name, f.name, v)
        }
        val (loc, shown) = machine.store(cell, cls)
        emit(Event.Declare(loc, shown), s.span, Narrator.classReady(decl.name))
    }

    private fun newExpression(e: Expr.New): RV {
        val named = unwrap(e.callee)
        if (named is Expr.Ident && named.sym == null) {
            if (named.name in ERROR_NAMES) return newError(e, named.name)
            if (named.name == "Promise") return newPromise(e)
        }
        val cls = eval(e.callee)
        val rt = (cls as? RV.Cls)?.rt ?: typeError("${text.text(e.callee.span)} is not a constructor", e.span)
        val obj = instantiate(rt)
        emit(Event.New(obj.id, rt.name), e.span, Narrator.newObject(rt.name))
        val args = evalArgs(e.args)
        construct(rt, obj, args, e.span)
        return obj
    }

    /** The object, on the heap with every field `undefined`, in the order JavaScript creates them: the parent's first. */
    private fun instantiate(rt: ClassRt): RV.Rec {
        val obj = machine.allocRec(rt)
        for (c in rt.chain()) {
            for (p in c.decl.paramProps) obj.props[p.name] = RV.Undef
            for (f in c.decl.fields) if (!f.isStatic) obj.props[f.name] = RV.Undef
        }
        machine.putRec(obj)
        return obj
    }

    /** Runs the constructors from [rt] up. A class that writes none makes no frame (INTERPRETER_SPEC 4.5). */
    private fun construct(rt: ClassRt, obj: RV.Rec, args: List<RV>, span: Span) {
        val ctor = rt.ctor
        if (ctor != null) {
            invoke(ctor, frameName(ctor, rt.name), args, obj, span)
        } else {
            if (rt.parent != null) construct(rt.parent, obj, args, span)
            initMembers(rt, obj)
        }
    }

    /** The fields a class sets itself, in the order TypeScript emits them: every field with a starting value, then the parameter properties of its constructor. */
    private fun initMembers(rt: ClassRt, obj: RV.Rec) {
        for (f in rt.decl.fields) {
            if (f.isStatic) continue
            val init = f.init ?: continue
            identValues.clear()
            skipped.clear()
            val v = machine.withThisAndEnv(obj, rt.env) { evalNamed(init, f.name) }
            setField(obj, f.name, v, f.span, explain(init, v))
        }
        rt.ctor?.let { ctor ->
            for (p in ctor.func.params) {
                if (!p.isProperty) continue
                val sym = (p.pat as Pat.Name).sym!!
                setField(obj, p.name, machine.cell(sym).value, p.span, null)
            }
        }
    }

    private fun setField(obj: RV.Rec, name: String, value: RV, span: Span, explain: String?) {
        val old = obj.props[name] ?: RV.Undef
        machine.recSet(obj, name, value)
        emit(
            Event.Assign(Loc.Field(obj.id, name), machine.toValue(old), machine.toValue(value), "="),
            span,
            Narrator.assignPlace("this.$name", Ops.show(old), Ops.show(value), explain),
        )
    }

    private fun superCall(e: Expr.Call): RV {
        val home = machine.homeClass!!
        val obj = machine.thisValue as RV.Rec
        val args = evalArgs(e.args)
        construct(home.parent!!, obj, args, e.span)
        initMembers(home, obj)
        return RV.Undef
    }

    private fun superMethodCall(e: Expr.Call, callee: Expr.Member): RV {
        val home = machine.homeClass!!
        val args = evalArgs(e.args)
        val found = home.parent?.findMethod(callee.name) ?: typeError("(intermediate value).${callee.name} is not a function", e.span)
        return invoke(found.second, frameName(found.second, callee.name), args, machine.thisValue, e.span)
    }

    // ---- Explaining ----

    /** The first sentence for a value: `a + b is 3 + 4 = 7.` Nothing for a literal, which explains itself. */
    private fun explain(e: Expr, value: RV): String? {
        if (isLiteral(e)) return null
        return Narrator.calc(Calc(text.text(e.span), filled(e), Ops.show(value)))
    }

    /** The source of [e] with every name it read replaced by the value it had. */
    private fun filled(e: Expr): String {
        val from = text.offset(e.span.startLine, e.span.startCol)
        val to = text.offset(e.span.endLine, e.span.endCol)
        if (from >= to) return ""
        val found = ArrayList<Pair<Int, Expr.Ident>>()
        collect(e, found)
        var raw = source.substring(from, to)
        for ((offset, ident) in found.sortedByDescending { it.first }) {
            val shown = identValues[ident] ?: continue
            val a = offset - from
            val b = a + ident.name.length
            if (a < 0 || b > raw.length) continue
            raw = raw.substring(0, a) + shown + raw.substring(b)
        }
        return raw.replace(BLANKS, " ").trim()
    }

    private fun collect(e: Expr, out: MutableList<Pair<Int, Expr.Ident>>) {
        when (e) {
            is Expr.Ident -> out.add(text.offset(e.span.startLine, e.span.startCol) to e)
            is Expr.Paren -> collect(e.inner, out)
            is Expr.Unary -> collect(e.operand, out)
            is Expr.Update -> collect(e.target, out)
            is Expr.Binary -> {
                collect(e.left, out)
                collect(e.right, out)
            }
            is Expr.Cond -> {
                collect(e.test, out)
                collect(e.then, out)
                collect(e.orElse, out)
            }
            is Expr.Assign -> {
                collect(e.target, out)
                collect(e.value, out)
            }
            is Expr.Comma -> e.parts.forEach { collect(it, out) }
            is Expr.Call -> {
                collect(e.callee, out)
                e.args.forEach { collect(it, out) }
            }
            is Expr.Member -> collect(e.obj, out)
            is Expr.Index -> {
                collect(e.obj, out)
                collect(e.index, out)
            }
            is Expr.As -> collect(e.inner, out)
            is Expr.NonNull -> collect(e.inner, out)
            is Expr.OptChain -> collect(e.inner, out)
            is Expr.Spread -> collect(e.inner, out)
            is Expr.Await -> collect(e.operand, out)
            is Expr.Template -> e.exprs.forEach { collect(it, out) }
            is Expr.New -> e.args.forEach { collect(it, out) }
            is Expr.ArrayLit -> e.elements.forEach { collect(it, out) }
            else -> {}
        }
    }

    private companion object {
        const val FRAME_NAME = "script"
        val NAMESPACES = setOf("Math", "Number", "String", "Boolean", "console", "Array", "Object", "JSON", "Promise")
        val ERROR_NAMES = setOf("Error", "TypeError", "RangeError", "ReferenceError", "SyntaxError", "EvalError", "URIError")

        /** Live async calls at once. Each one has a thread; a program that needs more than this is stopped like one that fills the heap. */
        const val MAX_COROUTINES = 128
        val BLANKS = Regex("\\s+")
    }
}
