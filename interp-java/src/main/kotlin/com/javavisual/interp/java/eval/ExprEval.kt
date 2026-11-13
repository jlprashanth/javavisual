package com.javavisual.interp.java.eval

import com.javavisual.interp.java.ast.Expr
import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.check.VarSymbol
import com.javavisual.interp.java.lib.Format
import com.javavisual.interp.java.narrate.Calc
import com.javavisual.interp.java.narrate.Narrator
import com.javavisual.trace.Event
import com.javavisual.trace.Loc
import com.javavisual.trace.Span
import com.javavisual.trace.Value
import java.util.IdentityHashMap

/** What an assignment or `++` did, for the step that reports it. */
internal class Written(
    val symbol: VarSymbol,
    val loc: Loc.Local,
    /** What the variable held just before the write. */
    val oldValue: Value,
    val newValue: Value,
    /** The same two in the evaluator's form. [old] is null when the variable had no value yet. */
    val old: RValue?,
    val new: RValue,
    /** The value of the expression itself: the old value for `i++`, the new one otherwise. */
    val result: RValue,
    /** For `+=` and friends: the value of the right side. */
    val operand: RValue? = null,
)

/**
 * Evaluates expressions, strictly left to right. A side effect that is not the statement's own
 * top-level expression emits its own Assign step the moment it happens (rule 4.3).
 */
internal class ExprEval(
    private val machine: Machine,
    private val trace: TraceBuilder,
    private val source: SourceText,
    /** The longest text one String may hold (`Limits.maxTextChars`). */
    private val maxTextChars: Int,
) {
    /** The value each part of the current expression gave, so the narration can fill values in. */
    private val seen = IdentityHashMap<Expr, RValue>()

    /** `&&` and `||` nodes whose right side was not run. */
    private val skipped = IdentityHashMap<Expr, Boolean>()

    /** Evaluates one whole expression of a statement. */
    fun top(e: Expr): RValue {
        seen.clear()
        skipped.clear()
        return eval(e)
    }

    /** The statement `x = ...;` or `x += ...;`. The caller emits the step. */
    fun topAssign(e: Expr.Assign): Written {
        seen.clear()
        skipped.clear()
        return assign(e)
    }

    /** The statement `i++;`. The caller emits the step. */
    fun topIncDec(e: Expr.IncDec): Written {
        seen.clear()
        skipped.clear()
        return incDec(e)
    }

    private fun eval(e: Expr): RValue = when (e) {
        is Expr.Literal -> when (val c = e.constant) {
            null -> RValue.NullV
            is RValue.StrV -> machine.intern(c.text)
            else -> c
        }
        is Expr.Name -> machine.read(e.symbol!!).also { seen[e] = it }
        is Expr.Paren -> eval(e.inner)
        is Expr.Unary -> Arith.unary(e.op, eval(e.operand))
        is Expr.Binary -> binary(e)
        is Expr.Conditional -> {
            val chosen = if ((eval(e.condition) as RValue.BoolV).v) eval(e.whenTrue) else eval(e.whenFalse)
            Arith.cast(chosen, e.jtype).also { seen[e] = it }
        }
        is Expr.Cast -> Arith.cast(eval(e.operand), e.jtype).also { seen[e] = it }
        is Expr.IncDec -> {
            val w = incDec(e)
            val name = w.symbol.name
            val narration = if (e.prefix) {
                Narrator.prefixInside(source.text(e.span), name, Format.show(w.new))
            } else {
                Narrator.postfixInside(source.text(e.span), name, Format.show(w.old!!), Format.show(w.new))
            }
            trace.emit(Event.Assign(w.loc, w.oldValue, w.newValue, e.op), e.span, narration)
            seen[e] = w.result
            w.result
        }
        is Expr.Assign -> {
            val w = assign(e)
            val narration = Narrator.assignInside(source.text(e.span), w.symbol.name, Format.show(w.new))
            trace.emit(Event.Assign(w.loc, w.oldValue, w.newValue, e.op), e.span, narration)
            seen[e] = w.result
            w.result
        }
        is Expr.Call, is Expr.Select -> error("Not a value: ${source.text(e.span)}")
    }

    private fun binary(e: Expr.Binary): RValue {
        if (e.op == "&&" || e.op == "||") {
            val left = (eval(e.left) as RValue.BoolV).v
            // `&&` stops at false, `||` stops at true.
            if (left == (e.op == "||")) {
                skipped[e] = true
                return RValue.BoolV(left)
            }
            return eval(e.right)
        }
        val left = eval(e.left)
        val right = eval(e.right)
        if (e.jtype == JType.STRING && e.op == "+") {
            val text = join(left, right)
            // A constant expression is one shared object, like a literal.
            return if (e.constant != null) machine.intern(text) else RValue.StrV(text, interned = false)
        }
        return try {
            Arith.binary(e.op, left, right)
        } catch (zero: DivideByZero) {
            throwDivideByZero(e.span, render(e))
        }
    }

    /**
     * `+` on text. A String never grows past the limit: a longer result is cut there, like output
     * at its limit, and the run stops at the step that shows it. Without this a loop that doubles
     * a String (`s += s;`) would use up the device's memory long before the step limit.
     */
    private fun join(left: RValue, right: RValue): String {
        val a = Format.text(left)
        val b = Format.text(right)
        if (a.length.toLong() + b.length <= maxTextChars) return a + b
        trace.textCut = true
        return if (a.length >= maxTextChars) a.take(maxTextChars) else a + b.take(maxTextChars - a.length)
    }

    private fun incDec(e: Expr.IncDec): Written {
        val symbol = (e.target as Expr.Name).symbol!!
        val old = machine.read(symbol)
        val new = Arith.cast(Arith.binary(if (e.op == "++") "+" else "-", old, RValue.IntV(1)), symbol.type)
        val (loc, before, after) = machine.assign(symbol, new)
        return Written(symbol, loc, before, after, old, new, result = if (e.prefix) new else old)
    }

    private fun assign(e: Expr.Assign): Written {
        val symbol = (e.target as Expr.Name).symbol!!
        if (e.op == "=") {
            val new = Arith.cast(eval(e.value), symbol.type)
            val old = machine.peek(symbol)
            val (loc, before, after) = machine.assign(symbol, new)
            return Written(symbol, loc, before, after, old, new, result = new)
        }
        // The variable is read before the right side runs: in `k += k++` the left k is the old one.
        val left = machine.read(symbol)
        val right = eval(e.value)
        val op = e.op.dropLast(1)
        val new = if (symbol.type == JType.STRING) {
            RValue.StrV(join(left, right), interned = false)
        } else {
            try {
                // Compound assignment casts the result back to the variable's type.
                Arith.cast(Arith.binary(op, left, right), symbol.type)
            } catch (zero: DivideByZero) {
                throwDivideByZero(e.span, "${Format.show(left)} $op ${Format.show(right)}")
            }
        }
        // The right side may have changed the variable meanwhile, as k++ does in `k += k++`.
        val old = machine.peek(symbol)
        val (loc, before, after) = machine.assign(symbol, new)
        return Written(symbol, loc, before, after, old, new, result = new, operand = right)
    }

    private fun throwDivideByZero(span: Span, evaluated: String): Nothing {
        val type = "ArithmeticException"
        val message = "/ by zero"
        val error = machine.newException(type, message)
        trace.emit(Event.Throw(error, type, message), span, Narrator.throwNotAllowed(evaluated, type))
        throw JavaThrow(type, message, error, span)
    }

    // ---- Text for narration and for Condition events ----

    /** True when the expression is a calculation worth telling: it has an operator. */
    fun isCalculation(e: Expr): Boolean = when (val core = strip(e)) {
        is Expr.Binary, is Expr.Conditional, is Expr.Cast -> true
        is Expr.Unary -> strip(core.operand) !is Expr.Literal
        else -> false
    }

    /** The source text, the text with values filled in, and the result, of the expression just evaluated. */
    fun calc(e: Expr, result: RValue): Calc = Calc(source.text(e.span), render(e), Format.show(result))

    /** The first sentence for a value: a calculation, or a skipped right side (N15), or nothing. */
    fun explainValue(e: Expr, result: RValue): String? =
        shortCircuit(e) ?: if (isCalculation(e)) Narrator.calc(calc(e, result)) else null

    /** The first sentence for a condition. */
    fun explainTest(e: Expr, result: RValue): String {
        shortCircuit(e)?.let { return it }
        // `while (true)`: "true is true" would say nothing.
        if (strip(e) is Expr.Literal && result is RValue.BoolV) return Narrator.constantTest(result.v)
        return Narrator.test(calc(e, result))
    }

    private fun shortCircuit(e: Expr): String? {
        val core = strip(e)
        if (core !is Expr.Binary || skipped[core] != true) return null
        return Narrator.shortCircuit(source.text(core.left.span), core.op, leftResult = core.op == "||")
    }

    /** The expression with every value that was read written in place of its name: `3 <= 5`. */
    fun render(e: Expr): String = when (e) {
        is Expr.Literal -> e.text
        is Expr.Name -> seen[e]?.let { Format.show(it) } ?: e.name
        // Brackets stay around a calculation; around a single value they would only be noise.
        is Expr.Paren -> if (e.inner is Expr.Binary || e.inner is Expr.Unary) "(" + render(e.inner) + ")" else render(e.inner)
        is Expr.Unary -> {
            val operand = render(e.operand)
            // `- -5` must not turn into `--5`.
            if (operand.startsWith(e.op)) e.op + " " + operand else e.op + operand
        }
        is Expr.Binary -> render(e.left) + " " + e.op + " " + render(e.right)
        // Parts that are not plain names show the value they gave, or their source when they never ran.
        else -> seen[e]?.let { Format.show(it) } ?: source.text(e.span)
    }

    private fun strip(e: Expr): Expr {
        var core = e
        while (core is Expr.Paren) core = core.inner
        return core
    }
}
