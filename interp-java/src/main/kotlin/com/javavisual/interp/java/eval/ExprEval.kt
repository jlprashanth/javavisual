package com.javavisual.interp.java.eval

import com.javavisual.interp.java.ast.Expr
import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.check.VarSymbol
import com.javavisual.interp.java.lib.Format
import com.javavisual.interp.java.lib.LibEnv
import com.javavisual.interp.java.lib.LibError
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

    private val libEnv = LibEnv(machine)

    /** Turns a value into the type a variable or parameter has (boxing, unboxing, widening). [source] is the expression that gave it. */
    fun convert(v: RValue, to: JType, source: Expr): RValue =
        try {
            machine.convert(v, to)
        } catch (nothing: NullUnbox) {
            unboxFailed(source)
        }

    /** The value of a condition, which may be a `Boolean` object. */
    fun truth(v: RValue, source: Expr): Boolean =
        try {
            Arith.truth(v)
        } catch (nothing: NullUnbox) {
            unboxFailed(source)
        }

    private fun eval(e: Expr): RValue = when (e) {
        is Expr.Literal -> when (val c = e.constant) {
            null -> RValue.NullV
            is RValue.StrV -> machine.intern(c.text)
            else -> c
        }
        is Expr.Name -> machine.read(e.symbol!!).also { seen[e] = it }
        is Expr.Paren -> eval(e.inner)
        is Expr.Unary -> {
            val operand = eval(e.operand)
            try {
                Arith.unary(e.op, operand)
            } catch (nothing: NullUnbox) {
                unboxFailed(e.operand)
            }
        }
        is Expr.Binary -> binary(e)
        is Expr.Conditional -> {
            val taken = if (truth(eval(e.condition), e.condition)) e.whenTrue else e.whenFalse
            convert(eval(taken), e.jtype, taken).also { seen[e] = it }
        }
        is Expr.Cast -> convert(eval(e.operand), e.jtype, e.operand).also { seen[e] = it }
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
        is Expr.Select -> (e.constant ?: error("Not a value: ${source.text(e.span)}")).also { seen[e] = it }
        is Expr.Call -> libCall(e).also { seen[e] = it }
    }

    /** A call of a built-in method. The receiver comes first, then the arguments, left to right. */
    private fun libCall(e: Expr.Call): RValue {
        val method = e.lib ?: error("Not a value: ${source.text(e.span)}")
        val receiver = if (method.isStatic) null else eval(e.target!!)
        val args = ArrayList<RValue>(e.args.size)
        for ((i, arg) in e.args.withIndex()) args.add(convert(eval(arg), method.params[i], arg))
        if (receiver === RValue.NullV) {
            val target = source.text(e.target!!.span)
            val message = "Cannot call ${e.name}() because $target is null."
            throwJava(
                e.span, "NullPointerException", message,
                Narrator.throwBecause("$target is null, so ${e.name}() has nothing to work on", "NullPointerException"),
            )
        }
        return try {
            method.run(libEnv, receiver, args)
        } catch (error: LibError) {
            throwJava(e.span, error.type, error.detail, Narrator.throwNotAllowed(renderCall(e, args), error.type))
        }
    }

    /** The call with its argument values filled in: `Integer.parseInt("abc")`. */
    private fun renderCall(e: Expr.Call, args: List<RValue>): String {
        val callee = source.text(Span(e.span.startLine, e.span.startCol, e.nameSpan.endLine, e.nameSpan.endCol))
        return callee + "(" + args.joinToString(", ") { Format.show(it) } + ")"
    }

    private fun binary(e: Expr.Binary): RValue {
        if (e.op == "&&" || e.op == "||") {
            val left = truth(eval(e.left), e.left)
            // `&&` stops at false, `||` stops at true.
            if (left == (e.op == "||")) {
                skipped[e] = true
                return RValue.BoolV(left)
            }
            return RValue.BoolV(truth(eval(e.right), e.right))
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
        } catch (nothing: NullUnbox) {
            unboxFailed(if (left === RValue.NullV) e.left else e.right)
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
        // The sum is cast back to the variable's type: a byte at 127 becomes -128, an Integer gets a new object.
        val new = convert(Arith.cast(sumWithOne(e, old), symbol.type.prim), symbol.type, e.target)
        val (loc, before, after) = machine.assign(symbol, new)
        return Written(symbol, loc, before, after, old, new, result = if (e.prefix) new else old)
    }

    private fun sumWithOne(e: Expr.IncDec, old: RValue): RValue =
        try {
            Arith.binary(if (e.op == "++") "+" else "-", old, RValue.IntV(1))
        } catch (nothing: NullUnbox) {
            unboxFailed(e.target)
        }

    private fun assign(e: Expr.Assign): Written {
        val symbol = (e.target as Expr.Name).symbol!!
        if (e.op == "=") {
            val new = convert(eval(e.value), symbol.type, e.value)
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
                machine.convert(Arith.cast(Arith.binary(op, left, right), symbol.type.prim), symbol.type)
            } catch (zero: DivideByZero) {
                throwDivideByZero(e.span, "${Format.show(left)} $op ${Format.show(right)}")
            } catch (nothing: NullUnbox) {
                unboxFailed(if (left === RValue.NullV) e.target else e.value)
            }
        }
        // The right side may have changed the variable meanwhile, as k++ does in `k += k++`.
        val old = machine.peek(symbol)
        val (loc, before, after) = machine.assign(symbol, new)
        return Written(symbol, loc, before, after, old, new, result = new, operand = right)
    }

    private fun throwDivideByZero(span: Span, evaluated: String): Nothing =
        throwJava(span, "ArithmeticException", "/ by zero", Narrator.throwNotAllowed(evaluated, "ArithmeticException"))

    /** A wrapper that is `null` was needed as a number or a truth value. [source] is the expression that gave it. */
    private fun unboxFailed(source: Expr): Nothing {
        val text = this.source.text(source.span)
        val method = when (source.jtype) {
            JType.INTEGER -> "intValue"
            JType.LONG_BOX -> "longValue"
            JType.DOUBLE_BOX -> "doubleValue"
            JType.CHARACTER -> "charValue"
            else -> "booleanValue"
        }
        val type = "NullPointerException"
        throwJava(
            source.span, type, "Cannot call $method() because $text is null.",
            Narrator.throwBecause("$text is null, so it has no ${source.jtype.prim.display} value", type),
        )
    }

    /** Creates the exception, records the `Throw` step and starts the unwinding. */
    private fun throwJava(span: Span, type: String, message: String, narration: String): Nothing {
        val error = machine.newException(type, message)
        trace.emit(Event.Throw(error, type, message), span, narration)
        throw JavaThrow(type, message, error, span)
    }

    // ---- Text for narration and for Condition events ----

    /** True when the expression is a calculation worth telling: it has an operator. */
    fun isCalculation(e: Expr): Boolean = when (val core = strip(e)) {
        is Expr.Binary, is Expr.Conditional, is Expr.Cast -> true
        is Expr.Call -> core.lib != null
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
