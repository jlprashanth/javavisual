package com.javavisual.interp.java.lib

import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.eval.EntryV
import com.javavisual.interp.java.eval.HashV
import com.javavisual.interp.java.eval.CollectorV
import com.javavisual.interp.java.eval.IterV
import com.javavisual.interp.java.eval.OptV
import com.javavisual.interp.java.eval.PipeV
import com.javavisual.interp.java.eval.RValue
import com.javavisual.interp.java.eval.SeqV
import com.javavisual.interp.java.eval.ViewV

/** How values turn into text. */
internal object Format {
    /**
     * How the text of an object of the program is made while a program runs: its own `toString()` if it wrote one (that is a
     * call, with steps), else `Name@hash`. Set by the evaluator for the thread that runs the program; empty outside a run.
     */
    private val objectText = ThreadLocal<((RValue.ObjV) -> String)?>()

    fun <T> withObjectText(hook: (RValue.ObjV) -> String, block: () -> T): T {
        val before = objectText.get()
        objectText.set(hook)
        try {
            return block()
        } finally {
            objectText.set(before)
        }
    }

    /** What `Object.toString()` gives: the class name, `@`, and the hash code in hexadecimal. */
    fun defaultText(v: RValue.ObjV, hash: Int): String {
        if (v.cls.isThrowable) {
            val message = (v.fields[0] as? RValue.StrV)?.text
            return v.cls.qualifiedName + (if (message != null) ": $message" else "")
        }
        return v.cls.name + "@" + Integer.toHexString(hash)
    }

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
        is RValue.ObjV -> objectText.get()?.invoke(v) ?: defaultText(v, (v.heapId?.n ?: 0) * 31)
        // `[1, 2, 3]` and `{a=1}`: what `AbstractCollection.toString` and `AbstractMap.toString` write (J9a).
        is SeqV, is HashV, is ViewV, is EntryV -> CollLib.text(v, ::text)
        is IterV -> "Iterator@" + Integer.toHexString((v.heapId?.n ?: 0) * 31)
        // A lambda's own text is `Main$$Lambda/0x...@hash` in Java, which changes from run to run; ours is the same every time.
        is RValue.FuncV -> "Main\$\$Lambda@" + Integer.toHexString((v.heapId?.n ?: 0) * 31)
        // `Optional[Cy]` and `Optional.empty`: what `Optional.toString` writes. A stream's own text has a hash that changes from run to run.
        is OptV -> if (v.value == null) v.kind + ".empty" else v.kind + "[" + text(v.value) + "]"
        is PipeV -> (if (v.isInt) "IntStream@" else "Stream@") + Integer.toHexString((v.heapId?.n ?: 0) * 31)
        is CollectorV -> "Collector@" + Integer.toHexString(v.name.hashCode())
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
        is SeqV, is HashV, is ViewV, is EntryV -> showColl(v, 0)
        is IterV -> "an Iterator"
        is RValue.FuncV -> v.label
        is OptV -> if (v.value == null) v.kind + ".empty" else v.kind + "[" + show(v.value) + "]"
        is PipeV -> if (v.isInt) "an IntStream" else "a Stream"
        // An object is told by its class, not by its text: asking for the text could run the program's own `toString()`.
        is RValue.ObjV -> (if (v.cls.name.first() in "AEIOU") "an " else "a ") + v.cls.name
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

    /** A collection as a narration line shows it: `[1, 2, 3]`, `{"a"=1}`, cut after [SHOWN_ELEMENTS] values and after three levels. */
    private fun showColl(v: RValue, depth: Int): String {
        if (depth >= 3) return "[...]"
        fun item(x: RValue) = if (x is SeqV || x is HashV || x is ViewV || x is EntryV) showColl(x, depth + 1) else show(x)
        fun cut(items: List<String>, open: String, close: String): String =
            (if (items.size > SHOWN_ELEMENTS) items.take(SHOWN_ELEMENTS) + "..." else items).joinToString(", ", open, close)
        return when {
            v is HashV && !v.setLike -> cut(v.table.nodes().map { item(it.key) + "=" + item(it.value ?: RValue.NullV) }, "{", "}")
            v is EntryV -> item(v.node.key) + "=" + item(v.node.value ?: RValue.NullV)
            else -> cut(CollLib.valuesOf(v).map { item(it) }, "[", "]")
        }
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
