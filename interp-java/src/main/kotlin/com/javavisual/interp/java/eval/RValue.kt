package com.javavisual.interp.java.eval

import com.javavisual.interp.java.check.ClassInfo
import com.javavisual.interp.java.check.JType
import com.javavisual.trace.HeapId

/**
 * A value while the program runs. Kept in Kotlin's own types and turned into a trace
 * `Value` only when a snapshot needs it.
 */
internal sealed class RValue {
    abstract val jtype: JType

    /** True for the eight primitive types. */
    open val isPrimitive: Boolean get() = true

    data class IntV(val v: Int) : RValue() {
        override val jtype get() = JType.INT
    }

    data class LongV(val v: Long) : RValue() {
        override val jtype get() = JType.LONG
    }

    data class DoubleV(val v: Double) : RValue() {
        override val jtype get() = JType.DOUBLE
    }

    data class FloatV(val v: Float) : RValue() {
        override val jtype get() = JType.FLOAT
    }

    data class ByteV(val v: Byte) : RValue() {
        override val jtype get() = JType.BYTE
    }

    data class ShortV(val v: Short) : RValue() {
        override val jtype get() = JType.SHORT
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
        override val isPrimitive get() = false
    }

    /**
     * One `StringBuilder` (J7). It changes in place, so two variables hold the same builder when they hold the same
     * instance. [text] is what the program works with; the heap of the trace holds a copy that the machine keeps in
     * step with every change (`Machine.updateBuilder`).
     */
    class BuilderV(val text: StringBuilder) : RValue() {
        var heapId: HeapId? = null
        override val jtype get() = JType.STRING_BUILDER
        override val isPrimitive get() = false
    }

    /**
     * One wrapper object (`Integer`, `Double`, ...) holding [prim]. Like [StrV] it has identity,
     * so `==` on two of them asks whether they are the same object. Values from -128 to 127 are
     * shared (see `Machine.box`).
     */
    class BoxV(override val jtype: JType, val prim: RValue) : RValue() {
        var heapId: HeapId? = null
        override val isPrimitive get() = false
    }

    /**
     * One array (J6). It has identity: two variables hold the same array when they hold the same instance.
     * [elements] are the values the program works with; the heap of the trace holds a copy that the
     * machine keeps in step with every write. [heapId] is set when the array is made.
     */
    class ArrayV(override val jtype: JType.Arr, val elements: Array<RValue>) : RValue() {
        var heapId: HeapId? = null
        override val isPrimitive get() = false
    }

    /**
     * One object of a class of the program (J8a). It has identity and changes in place: [fields] hold the values the program
     * works with, in the order of `ClassInfo.instanceFields`; the heap of the trace holds a copy that the machine keeps in
     * step with every write. [heapId] is set when the object is made.
     */
    class ObjV(val cls: ClassInfo, val fields: Array<RValue>) : RValue() {
        var heapId: HeapId? = null
        override val jtype: JType get() = cls.type
        override val isPrimitive get() = false
    }

    /**
     * A lambda, a method reference, or a function the library makes (a `Comparator` from `Comparator.comparing`): a value of a
     * functional interface (J11a). A lambda keeps the values of the variables it uses ([captured], in the order of
     * `Expr.Lambda.captures`) and `this`; the library's own has [native] code and runs no frame. It has identity, and it reaches the
     * heap of the trace (as a `FuncObj`) the first time a snapshot shows it.
     */
    class FuncV(
        val label: String,
        override val jtype: JType,
        val lambda: com.javavisual.interp.java.ast.Expr.Lambda?,
        val captured: List<RValue>,
        val receiver: ObjV?,
        val native: ((List<RValue>) -> RValue)? = null,
    ) : RValue() {
        var heapId: HeapId? = null
        override val isPrimitive get() = false
    }

    data object NullV : RValue() {
        override val jtype get() = JType.NULL
        override val isPrimitive get() = false
    }
}

/** A wrapper that is `null` was unboxed. The evaluator turns it into a NullPointerException. */
internal object NullUnbox : Signal()

/** Java's arithmetic, shared by the evaluator and by constant folding in the checker. */
internal object Arith {
    /** The primitive inside a wrapper. A primitive stays as it is. Throws [NullUnbox] for `null`. */
    fun unbox(v: RValue): RValue = when (v) {
        is RValue.BoxV -> v.prim
        RValue.NullV -> throw NullUnbox
        else -> v
    }

    /** The truth value of a `boolean` or a `Boolean`. */
    fun truth(v: RValue): Boolean = (unbox(v) as RValue.BoolV).v

    /**
     * Every binary operator except `&&`, `||` and `+` on text.
     * Throws [DivideByZero] for integer `/` and `%` by zero and [NullUnbox] for a wrapper that is null.
     */
    fun binary(op: String, l: RValue, r: RValue): RValue {
        if (op == "==") return RValue.BoolV(same(l, r))
        if (op == "!=") return RValue.BoolV(!same(l, r))
        val a = unbox(l)
        val b = unbox(r)
        return when (op) {
            "+", "-", "*", "/", "%" -> arithmetic(op, a, b)
            "<", "<=", ">", ">=" -> RValue.BoolV(compare(op, a, b))
            "&", "|", "^" -> bitwise(op, a, b)
            "<<", ">>", ">>>" -> shift(op, a, b)
            else -> error("Unknown operator $op")
        }
    }

    fun unary(op: String, v: RValue): RValue = when (op) {
        "+" -> promoted(unbox(v))
        "-" -> when (val p = promoted(unbox(v))) {
            is RValue.IntV -> RValue.IntV(-p.v)
            is RValue.LongV -> RValue.LongV(-p.v)
            is RValue.FloatV -> RValue.FloatV(-p.v)
            is RValue.DoubleV -> RValue.DoubleV(-p.v)
            else -> error("- on $p")
        }
        "~" -> when (val p = promoted(unbox(v))) {
            is RValue.IntV -> RValue.IntV(p.v.inv())
            is RValue.LongV -> RValue.LongV(p.v.inv())
            else -> error("~ on $p")
        }
        "!" -> RValue.BoolV(!truth(v))
        else -> error("Unknown operator $op")
    }

    /** A cast between primitives, and also every conversion Java does by itself on assignment. */
    fun cast(value: RValue, to: JType): RValue {
        val v = if (value is RValue.BoxV && to.isNumeric) value.prim else value
        if (v.jtype == to || !to.isNumeric) return v
        return when (to) {
            JType.INT -> RValue.IntV(
                when (v) {
                    is RValue.LongV -> v.v.toInt()
                    is RValue.DoubleV -> v.v.toInt()
                    is RValue.FloatV -> v.v.toInt()
                    else -> int(v)
                },
            )
            JType.LONG -> RValue.LongV(
                when (v) {
                    is RValue.DoubleV -> v.v.toLong()
                    is RValue.FloatV -> v.v.toLong()
                    else -> long(v)
                },
            )
            JType.FLOAT -> RValue.FloatV(
                when (v) {
                    is RValue.DoubleV -> v.v.toFloat()
                    is RValue.LongV -> v.v.toFloat()
                    is RValue.FloatV -> v.v
                    else -> int(v).toFloat()
                },
            )
            JType.DOUBLE -> RValue.DoubleV(double(v))
            JType.CHAR -> RValue.CharV(narrowInt(v).toChar())
            JType.BYTE -> RValue.ByteV(narrowInt(v).toByte())
            JType.SHORT -> RValue.ShortV(narrowInt(v).toShort())
            else -> v
        }
    }

    /** What a cast to `char`, `byte` or `short` keeps: `double` and `float` first become `int`, `long` loses its high bits. */
    private fun narrowInt(v: RValue): Int = when (v) {
        is RValue.LongV -> v.v.toInt()
        is RValue.DoubleV -> v.v.toInt()
        is RValue.FloatV -> v.v.toInt()
        else -> int(v)
    }

    private fun promoted(v: RValue): RValue = when (v) {
        is RValue.CharV -> RValue.IntV(v.v.code)
        is RValue.ByteV -> RValue.IntV(v.v.toInt())
        is RValue.ShortV -> RValue.IntV(v.v.toInt())
        else -> v
    }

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
        l is RValue.FloatV || r is RValue.FloatV -> {
            val a = float(l)
            val b = float(r)
            RValue.FloatV(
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
            l is RValue.FloatV || r is RValue.FloatV -> {
                val a = float(l)
                val b = float(r)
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

    /**
     * `==`: numbers by value, booleans by value, objects by identity. A wrapper against a
     * primitive is unboxed first; two wrappers are compared as objects.
     */
    private fun same(left: RValue, right: RValue): Boolean {
        val l = if (left is RValue.BoxV && right.isPrimitive) left.prim else left
        val r = if (right is RValue.BoxV && left.isPrimitive) right.prim else right
        return when {
            l is RValue.BoolV && r is RValue.BoolV -> l.v == r.v
            l.isPrimitive && r.isPrimitive && l.jtype.isNumeric && r.jtype.isNumeric -> when {
                l is RValue.DoubleV || r is RValue.DoubleV -> double(l) == double(r)
                l is RValue.FloatV || r is RValue.FloatV -> float(l) == float(r)
                l is RValue.LongV || r is RValue.LongV -> long(l) == long(r)
                else -> int(l) == int(r)
            }
            else -> l === r
        }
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
        is RValue.ByteV -> v.v.toInt()
        is RValue.ShortV -> v.v.toInt()
        else -> error("Not an int: $v")
    }

    private fun long(v: RValue): Long = when (v) {
        is RValue.LongV -> v.v
        else -> int(v).toLong()
    }

    private fun float(v: RValue): Float = when (v) {
        is RValue.FloatV -> v.v
        is RValue.LongV -> v.v.toFloat()
        else -> int(v).toFloat()
    }

    private fun double(v: RValue): Double = when (v) {
        is RValue.DoubleV -> v.v
        is RValue.FloatV -> v.v.toDouble()
        is RValue.LongV -> v.v.toDouble()
        else -> int(v).toDouble()
    }
}
