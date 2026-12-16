package com.javavisual.interp.java.lib

import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.eval.EntryV
import com.javavisual.interp.java.eval.HashV
import com.javavisual.interp.java.eval.IterV
import com.javavisual.interp.java.eval.OptV
import com.javavisual.interp.java.eval.RValue
import com.javavisual.interp.java.eval.SeqV
import com.javavisual.interp.java.eval.ViewV

/**
 * The three methods every object has (J8a): `equals`, `hashCode` and `toString`. This is what runs when a class of the program
 * does not write its own; a class that does is found first (`ExprEval.libCall`). It also answers for a value that is not an
 * object of the program but is held in a variable of type `Object`: a String, a wrapper, an array.
 */
internal object ObjectLib {
    val methods: List<LibMethod> = listOf(
        // What `Object` itself does: the learner's own `equals` and `hashCode` were looked for first, so an object of the program is
        // compared by place here (`super.equals(o)` must not run the child's `equals` again).
        LibMethod("Object", "equals", false, listOf(JType.OBJECT), JType.BOOLEAN) { _, self, args ->
            RValue.BoolV(if (self is RValue.ObjV) self === args[0] else same(self!!, args[0]))
        },
        LibMethod("Object", "hashCode", false, emptyList(), JType.INT) { _, self, _ -> RValue.IntV(if (self is RValue.ObjV) placeHash(self) else hash(self!!)) },
        LibMethod("Object", "toString", false, emptyList(), JType.STRING) { env, self, _ -> env.text(Format.text(self!!)) },
    )

    /** The hash of an object whose class writes no `hashCode`: its place on the heap. */
    fun placeHash(v: RValue.ObjV): Int = (v.heapId?.n ?: 0) * 31

    /**
     * `a.equals(b)`: the learner's own `equals` for an object of the program that wrote one, else the same object. A String
     * compares its text, a wrapper its type and value, as theirs do. A collection compares what it holds.
     */
    fun same(a: RValue, b: RValue): Boolean = when {
        a === b -> true
        a is RValue.ObjV -> Users.current?.equals(a, b) ?: false
        a is RValue.StrV -> b is RValue.StrV && a.text == b.text
        // The numbers of an `IntStream` are compared by value.
        a is RValue.IntV -> b is RValue.IntV && a.v == b.v
        a is RValue.BoxV -> b is RValue.BoxV && a.jtype == b.jtype && a.prim == b.prim
        // Collections compare what they hold (J9a).
        a is SeqV || a is HashV || a is ViewV || a is EntryV -> CollLib.equalsOf(a, b)
        // Two `Optional`s are equal when both are empty or hold equal values.
        a is OptV -> b is OptV && a.kind == b.kind && (a.value == null && b.value == null || (a.value != null && b.value != null && same(a.value, b.value)))
        else -> false
    }

    /** The hash code of a value that has not written its own: a String's and a wrapper's are Java's; any other object's is its place on the heap. */
    fun hash(v: RValue): Int = when (v) {
        is RValue.StrV -> v.text.hashCode()
        is RValue.BoxV -> when (val p = v.prim) {
            is RValue.IntV -> p.v
            is RValue.LongV -> (p.v xor (p.v ushr 32)).toInt()
            is RValue.DoubleV -> java.lang.Double.hashCode(p.v)
            is RValue.CharV -> p.v.code
            is RValue.BoolV -> if (p.v) 1231 else 1237
            else -> 0
        }
        is RValue.ObjV -> Users.current?.hashCode(v) ?: placeHash(v)
        is RValue.ArrayV -> (v.heapId?.n ?: 0) * 31
        is RValue.BuilderV -> (v.heapId?.n ?: 0) * 31
        is SeqV, is HashV, is ViewV, is EntryV, is IterV -> CollLib.hashOf(v)
        is OptV -> v.value?.let { hash(it) } ?: 0
        else -> 0
    }
}
