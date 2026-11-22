package com.javavisual.interp.java.lib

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
        RValue.NullV -> "null"
    }

    /** How a value is written in a narration line: text in double quotes, a char in single quotes. */
    fun show(v: RValue): String = when (v) {
        is RValue.CharV -> "'" + escape(v.v.toString(), '\'') + "'"
        is RValue.StrV -> quote(v.text)
        is RValue.BoxV -> show(v.prim)
        else -> text(v)
    }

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
