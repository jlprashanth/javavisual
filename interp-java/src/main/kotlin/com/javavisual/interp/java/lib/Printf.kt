package com.javavisual.interp.java.lib

import com.javavisual.interp.java.eval.RValue
import java.util.IllegalFormatException
import java.util.Locale

/**
 * `System.out.printf` and `String.format` (J7). The platform's own `Formatter` does the work, with the
 * locale fixed, so every flag, width and precision it knows gives what the JDK gives (`%.1f` of 2.25 is 2.3,
 * rounding half up). A format that Java refuses is an exception here too, with Java's type and message
 * (`IllegalFormatConversionException`: `d != java.lang.Double`).
 */
internal object Printf {
    fun format(env: LibEnv, pattern: RValue, extras: List<RValue>): String {
        val written = (pattern as? RValue.StrV)?.text ?: env.fail("NullPointerException", "Cannot use a format that is null.")
        val format = ownLineEnd(written)
        val args = extras.map { javaValue(it) }.toTypedArray()
        return try {
            String.format(Locale.ROOT, format, *args)
        } catch (e: IllegalFormatException) {
            env.fail(e.javaClass.simpleName, e.message ?: "")
        }
    }

    /** `%n` is always a line feed here, as on the phone: the JDK on Windows would write a carriage return too. `%%n` is a percent sign and an n. */
    private fun ownLineEnd(format: String): String {
        if (!format.contains("%n")) return format
        val out = StringBuilder()
        var i = 0
        while (i < format.length) {
            val c = format[i]
            when {
                c == '%' && i + 1 < format.length && format[i + 1] == '%' -> {
                    out.append("%%")
                    i += 2
                }
                c == '%' && i + 1 < format.length && format[i + 1] == 'n' -> {
                    out.append('\n')
                    i += 2
                }
                else -> {
                    out.append(c)
                    i++
                }
            }
        }
        return out.toString()
    }

    /** The value as a Java object of the kind the program had: `%d` takes an `Integer`, `%f` a `Double`, `%c` a `Character`. */
    private fun javaValue(v: RValue): Any? = when (v) {
        is RValue.IntV -> v.v
        is RValue.LongV -> v.v
        is RValue.ShortV -> v.v
        is RValue.ByteV -> v.v
        is RValue.FloatV -> v.v
        is RValue.DoubleV -> v.v
        is RValue.BoolV -> v.v
        is RValue.CharV -> v.v
        is RValue.BoxV -> javaValue(v.prim)
        RValue.NullV -> null
        else -> Format.text(v)
    }
}
