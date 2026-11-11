package com.javavisual.interp.java.eval

import com.javavisual.interp.java.check.JType
import com.javavisual.trace.HeapId

/**
 * A value while the program runs. Kept in Kotlin's own types and turned into a trace
 * `Value` only when a snapshot needs it.
 */
internal sealed class RValue {
    abstract val jtype: JType

    data class IntV(val v: Int) : RValue() {
        override val jtype get() = JType.INT
    }

    data class LongV(val v: Long) : RValue() {
        override val jtype get() = JType.LONG
    }

    data class DoubleV(val v: Double) : RValue() {
        override val jtype get() = JType.DOUBLE
    }

    data class BoolV(val v: Boolean) : RValue() {
        override val jtype get() = JType.BOOLEAN
    }

    data class CharV(val v: Char) : RValue() {
        override val jtype get() = JType.CHAR
    }

    /**
     * One String object. Two of them are `==` in Java only when they are the same instance,
     * so this class has identity, not value, equality. It reaches the heap of the trace the
     * first time a snapshot shows it; text that is only printed never does.
     */
    class StrV(val text: String, val interned: Boolean) : RValue() {
        var heapId: HeapId? = null
        override val jtype get() = JType.STRING
    }

    data object NullV : RValue() {
        override val jtype get() = JType.NULL
    }
}

/** Java's arithmetic, shared by the evaluator and by constant folding in the checker. */
internal object Arith {
    /**
     * Every binary operator except `&&`, `||` and `+` on text.
     * Throws [DivideByZero] for integer `/` and `%` by zero.
     */
    fun binary(op: String, l: RValue, r: RValue): RValue = when (op) {
        "+", "-", "*", "/", "%" -> arithmetic(op, l, r)
        "<", "<=", ">", ">=" -> RValue.BoolV(compare(op, l, r))
        "==" -> RValue.BoolV(same(l, r))
        "!=" -> RValue.BoolV(!same(l, r))
        "&", "|", "^" -> bitwise(op, l, r)
        "<<", ">>", ">>>" -> shift(op, l, r)
        else -> error("Unknown operator $op")
    }

    fun unary(op: String, v: RValue): RValue = when (op) {
        "+" -> promoted(v)
        "-" -> when (val p = promoted(v)) {
            is RValue.IntV -> RValue.IntV(-p.v)
            is RValue.LongV -> RValue.LongV(-p.v)
            is RValue.DoubleV -> RValue.DoubleV(-p.v)
            else -> error("- on $p")
        }
        "~" -> when (val p = promoted(v)) {
            is RValue.IntV -> RValue.IntV(p.v.inv())
            is RValue.LongV -> RValue.LongV(p.v.inv())
            else -> error("~ on $p")
        }
        "!" -> RValue.BoolV(!(v as RValue.BoolV).v)
        else -> error("Unknown operator $op")
    }

    /** A cast, and also every conversion Java does by itself on assignment. */
    fun cast(v: RValue, to: JType): RValue {
        if (v.jtype == to || !to.isNumeric) return v
        return when (to) {
            JType.INT -> RValue.IntV(
                when (v) {
                    is RValue.LongV -> v.v.toInt()
                    is RValue.DoubleV -> v.v.toInt()
                    else -> int(v)
                },
            )
            JType.LONG -> RValue.LongV(if (v is RValue.DoubleV) v.v.toLong() else long(v))
            JType.DOUBLE -> RValue.DoubleV(double(v))
            JType.CHAR -> RValue.CharV(
                when (v) {
                    is RValue.LongV -> v.v.toInt().toChar()
                    is RValue.DoubleV -> v.v.toInt().toChar()
                    else -> int(v).toChar()
                },
            )
            else -> v
        }
    }

    private fun promoted(v: RValue): RValue = if (v is RValue.CharV) RValue.IntV(v.v.code) else v

    private fun arithmetic(op: String, l: RValue, r: RValue): RValue = when {
        l is RValue.DoubleV || r is RValue.DoubleV -> {
            val a = double(l)
            val b = double(r)
            RValue.DoubleV(
                when (op) {
                    "+" -> a + b
                    "-" -> a - b
                    "*" -> a * b
                    "/" -> a / b
                    else -> a % b
                },
            )
        }
        l is RValue.LongV || r is RValue.LongV -> {
            val a = long(l)
            val b = long(r)
            if ((op == "/" || op == "%") && b == 0L) throw DivideByZero
            RValue.LongV(
                when (op) {
                    "+" -> a + b
                    "-" -> a - b
                    "*" -> a * b
                    "/" -> a / b
                    else -> a % b
                },
            )
        }
        else -> {
            val a = int(l)
            val b = int(r)
            if ((op == "/" || op == "%") && b == 0) throw DivideByZero
            RValue.IntV(
                when (op) {
                    "+" -> a + b
                    "-" -> a - b
                    "*" -> a * b
                    "/" -> a / b
                    else -> a % b
                },
            )
        }
    }

    private fun compare(op: String, l: RValue, r: RValue): Boolean {
        val c = when {
            l is RValue.DoubleV || r is RValue.DoubleV -> {
                val a = double(l)
                val b = double(r)
                // NaN is neither smaller, larger nor equal.
                if (a.isNaN() || b.isNaN()) return false
                a.compareTo(b).let { if (a == b) 0 else it }
            }
            l is RValue.LongV || r is RValue.LongV -> long(l).compareTo(long(r))
            else -> int(l).compareTo(int(r))
        }
        return when (op) {
            "<" -> c < 0
            "<=" -> c <= 0
            ">" -> c > 0
            else -> c >= 0
        }
    }

    /** `==`: numbers by value, booleans by value, objects by identity. */
    private fun same(l: RValue, r: RValue): Boolean = when {
        l is RValue.BoolV && r is RValue.BoolV -> l.v == r.v
        l.jtype.isNumeric && r.jtype.isNumeric -> when {
            l is RValue.DoubleV || r is RValue.DoubleV -> double(l) == double(r)
            l is RValue.LongV || r is RValue.LongV -> long(l) == long(r)
            else -> int(l) == int(r)
        }
        else -> l === r
    }

    private fun bitwise(op: String, l: RValue, r: RValue): RValue = when {
        l is RValue.BoolV && r is RValue.BoolV -> RValue.BoolV(
            when (op) {
                "&" -> l.v and r.v
                "|" -> l.v or r.v
                else -> l.v xor r.v
            },
        )
        l is RValue.LongV || r is RValue.LongV -> {
            val a = long(l)
            val b = long(r)
            RValue.LongV(
                when (op) {
                    "&" -> a and b
                    "|" -> a or b
                    else -> a xor b
                },
            )
        }
        else -> {
            val a = int(l)
            val b = int(r)
            RValue.IntV(
                when (op) {
                    "&" -> a and b
                    "|" -> a or b
                    else -> a xor b
                },
            )
        }
    }

    /** The result has the type of the left side; only the low bits of the distance count. */
    private fun shift(op: String, l: RValue, r: RValue): RValue {
        val distance = long(r).toInt()
        return if (l is RValue.LongV) {
            RValue.LongV(
                when (op) {
                    "<<" -> l.v shl distance
                    ">>" -> l.v shr distance
                    else -> l.v ushr distance
                },
            )
        } else {
            val a = int(l)
            RValue.IntV(
                when (op) {
                    "<<" -> a shl distance
                    ">>" -> a shr distance
                    else -> a ushr distance
                },
            )
        }
    }

    private fun int(v: RValue): Int = when (v) {
        is RValue.IntV -> v.v
        is RValue.CharV -> v.v.code
        else -> error("Not an int: $v")
    }

    private fun long(v: RValue): Long = when (v) {
        is RValue.LongV -> v.v
        is RValue.IntV -> v.v.toLong()
        is RValue.CharV -> v.v.code.toLong()
        else -> error("Not a long: $v")
    }

    private fun double(v: RValue): Double = when (v) {
        is RValue.DoubleV -> v.v
        is RValue.LongV -> v.v.toDouble()
        is RValue.IntV -> v.v.toDouble()
        is RValue.CharV -> v.v.code.toDouble()
        else -> error("Not a number: $v")
    }
}
