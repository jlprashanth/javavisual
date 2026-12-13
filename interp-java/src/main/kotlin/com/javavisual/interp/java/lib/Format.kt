package com.javavisual.interp.java.lib

import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.eval.RValue

/** How values turn into text. */
internal object Format {
    /** What `System.out.print` writes for a value, and what `+` joins onto a String. */
    fun text(v: RValue): String = when (v) {
        is RValue.IntV -> v.v.toString()
        is RValue.ByteV -> v.v.toString()
        is RValue.ShortV -> v.v.toString()
        // The platform's own Float.toString, like Double.toString below.
        is RValue.FloatV -> v.v.toString()
        is RValue.BoxV -> text(v.prim)
        is RValue.LongV -> v.v.toString()
        // The platform's own Double.toString, as INTERPRETER_SPEC section 7 item 8 asks.
        is RValue.DoubleV -> v.v.toString()
        is RValue.BoolV -> v.v.toString()
        is RValue.CharV -> v.v.toString()
        is RValue.StrV -> v.text
        is RValue.BuilderV -> v.text.toString()
        // Java prints `[I@` and a number that changes from run to run; ours is the same every time.
        is RValue.ArrayV -> typeCode(v.jtype) + "@" + Integer.toHexString((v.heapId?.n ?: 0) * 31)
        RValue.NullV -> "null"
    }

    /** `[I` for an `int[]`, `[[D` for a `double[][]`, `[Ljava.lang.String;` for a `String[]`: how the JDK names an array class. */
    private fun typeCode(type: JType): String = when (type) {
        is JType.Arr -> "[" + typeCode(type.element)
        JType.INT -> "I"
        JType.LONG -> "J"
        JType.DOUBLE -> "D"
        JType.FLOAT -> "F"
        JType.BOOLEAN -> "Z"
        JType.CHAR -> "C"
        JType.BYTE -> "B"
        JType.SHORT -> "S"
        else -> "Ljava.lang." + type.display + ";"
    }

    /** How a value is written in a narration line: text in double quotes, a char in single quotes. */
    fun show(v: RValue): String = when (v) {
        is RValue.CharV -> "'" + escape(v.v.toString(), '\'') + "'"
        is RValue.StrV -> quote(v.text)
        is RValue.BuilderV -> quote(v.text.toString())
        is RValue.BoxV -> show(v.prim)
        is RValue.ArrayV -> showArray(v, 0)
        else -> text(v)
    }

    /** `[1, 2, 3]`. Long arrays are cut after [SHOWN_ELEMENTS] elements, and arrays inside arrays after three levels. */
    private fun showArray(v: RValue.ArrayV, depth: Int): String {
        if (depth >= 3) return "[...]"
        val sb = StringBuilder("[")
        for ((i, element) in v.elements.withIndex()) {
            if (i > 0) sb.append(", ")
            if (i >= SHOWN_ELEMENTS) {
                sb.append("...")
                break
            }
            sb.append(if (element is RValue.ArrayV) showArray(element, depth + 1) else show(element))
        }
        return sb.append("]").toString()
    }

    private const val SHOWN_ELEMENTS = 20

    fun quote(text: String): String = "\"" + escape(text, '"') + "\""

    private fun escape(text: String, quoteChar: Char): String {
        val sb = StringBuilder(text.length + 2)
        for (c in text) {
            when (c) {
                '\n' -> sb.append("\\n")
                '\t' -> sb.append("\\t")
                '\\' -> sb.append("\\\\")
                quoteChar -> sb.append('\\').append(c)
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }
}
