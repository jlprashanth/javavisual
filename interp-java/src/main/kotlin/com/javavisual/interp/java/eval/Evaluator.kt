package com.javavisual.interp.java.eval

import com.javavisual.interp.java.ast.Builtin
import com.javavisual.interp.java.ast.CompilationUnit
import com.javavisual.interp.java.ast.Expr
import com.javavisual.interp.java.ast.MethodDecl
import com.javavisual.interp.java.ast.Stmt
import com.javavisual.interp.java.ast.SwitchLabel
import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.lib.Format
import com.javavisual.interp.java.narrate.Narrator
import com.javavisual.trace.Construct
import com.javavisual.trace.Event
import com.javavisual.trace.FrameState
import com.javavisual.trace.JumpKind
import com.javavisual.trace.LanguageId
import com.javavisual.trace.Outcome
import com.javavisual.trace.ScopeKind
import com.javavisual.trace.Span
import com.javavisual.trace.Trace

/**
 * Runs a checked program and records every step (INTERPRETER_SPEC section 4).
 * One step per executed statement, emitted after its effect.
 */
internal class Evaluator(private val unit: CompilationUnit, private val source: String) {
    private val machine = Machine()
    private val trace = TraceBuilder(machine)
    private val text = SourceText(source)
    private val exprs = ExprEval(machine, trace, text)

    /** How many switch statements the running code is inside. */
    private var switchDepth = 0

    fun run(): Trace {
        val main = unit.classes.first().methods.first { it.name == "main" }
        val outcome = runMain(main)
        return Trace(
            language = LanguageId.JAVA,
            source = source,
            steps = trace.steps,
            stdout = machine.out.toString(),
            outcome = outcome,
        )
    }

    private fun runMain(main: MethodDecl): Outcome {
        machine.pushFrame("main", main.nameSpan.startLine, main.slotCount)
        trace.emit(Event.Start, main.nameSpan, Narrator.start())
        // The body's scope stays open at the end, so the final values remain visible.
        machine.pushScope(ScopeKind.BLOCK)
        return try {
            statements(main.body.statements)
            val brace = main.body.span.let { Span(it.endLine, maxOf(it.endCol - 1, 1), it.endLine, it.endCol) }
            trace.emit(Event.End, brace, Narrator.end())
            Outcome.Normal
        } catch (thrown: JavaThrow) {
            // Nothing catches at this level: the only frame is abandoned and the trace ends here.
            machine.setState(FrameState.UNWINDING)
            trace.emit(Event.Unwind(machine.frameId, "main"), thrown.span, Narrator.uncaught(thrown.typeName))
            Outcome.Uncaught(thrown.typeName, thrown.detail, thrown.error)
        }
    }

    private fun emit(event: Event, span: Span, narration: String, line: Int = span.startLine) {
        trace.emit(event, span, narration, line)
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
            is Stmt.ExprStmt -> expressionStatement(s)
            is Stmt.If -> ifStatement(s)
            is Stmt.Switch -> switchStatement(s)
            is Stmt.Break -> {
                emit(Event.Jump(JumpKind.BREAK, s.label), s.span, Narrator.breakJump(s.label, inSwitch = switchDepth > 0))
                throw BreakSignal(s.label)
            }
            is Stmt.Empty -> {}
            else -> error("The checker lets no ${s::class.simpleName} statement through yet")
        }
    }

    private fun localVar(s: Stmt.LocalVar) {
        for (d in s.declarators) {
            val symbol = d.symbol!!
            val init = d.init
            if (init == null) {
                val (loc, shown) = machine.declare(symbol, null)
                emit(Event.Declare(loc, shown), d.span, Narrator.declareUnset(symbol.name))
            } else {
                val value = Arith.cast(exprs.top(init), symbol.type)
                val (loc, shown) = machine.declare(symbol, value)
                emit(Event.Declare(loc, shown), d.span, Narrator.declare(symbol.name, Format.show(value), exprs.explainValue(init, value)))
            }
        }
    }

    private fun expressionStatement(s: Stmt.ExprStmt) {
        when (val e = s.expr) {
            is Expr.Assign -> {
                val w = exprs.topAssign(e)
                val name = w.symbol.name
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
                val narration = Narrator.incDecStatement(text.text(e.span), e.op, w.symbol.name, Format.show(w.old!!), Format.show(w.new))
                emit(Event.Assign(w.loc, w.oldValue, w.newValue, e.op), e.span, narration)
            }
            is Expr.Call -> print(e)
            else -> error("Not a statement: ${text.text(e.span)}")
        }
    }

    private fun print(e: Expr.Call) {
        val newline = when (e.builtin) {
            Builtin.PRINTLN -> true
            Builtin.PRINT -> false
            null -> error("Unknown call ${e.name}")
        }
        val arg = e.args.firstOrNull()
        var printed = ""
        var explain: String? = null
        if (arg != null) {
            val value = exprs.top(arg)
            printed = Format.text(value)
            // Joining text is not explained; a calculation is: `7 / 2 is 3.`
            if (arg.jtype != JType.STRING) explain = exprs.explainValue(arg, value)
        }
        val written = if (newline) printed + "\n" else printed
        machine.out.append(written)
        emit(Event.Print(written), e.span, Narrator.print(printed, newline, explain))
    }

    private fun ifStatement(s: Stmt.If) {
        val value = exprs.top(s.condition)
        val result = (value as RValue.BoolV).v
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
            emit(Event.Throw(error, type, message), s.selector.span, Narrator.throwBecause("$selector is null, so switch cannot use it", type), s.span.startLine)
            throw JavaThrow(type, message, error, s.selector.span)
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
        switchDepth++
        try {
            for (i in target.first until s.groups.size) {
                if (i > target.first) trace.fellInto = labelText(s.groups[i].labels.first())
                statements(s.groups[i].body)
            }
        } catch (jump: BreakSignal) {
            if (jump.label != null) throw jump
        } finally {
            switchDepth--
        }
        trace.fellInto = null
        machine.popScopesTo(depth)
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

    private fun matches(value: RValue, label: RValue): Boolean = when {
        value is RValue.StrV -> label is RValue.StrV && value.text == label.text
        else -> code(value) == code(label)
    }

    private fun code(v: RValue): Int? = when (v) {
        is RValue.IntV -> v.v
        is RValue.CharV -> v.v.code
        else -> null
    }

    private fun labelText(label: SwitchLabel): String =
        label.value?.let { "case " + text.text(it.span) } ?: "default"
}
