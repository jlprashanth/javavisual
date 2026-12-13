package com.javavisual.interp.ts.eval

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

/**
 * JavaScript's numbers as text and from text. A number is an IEEE double; how it is written is fixed by the language
 * (ECMAScript `Number::toString`, `toFixed`, `StringToNumber`, `parseInt`, `parseFloat`). Written out here, with nothing taken
 * from the JVM's own `Double.toString`, so a phone gives the same text as Node.js does.
 */
internal object JsNumber {
    /** `String(x)`: the shortest digits that read back as the same number, in JavaScript's layout. */
    fun toString(d: Double): String {
        if (d.isNaN()) return "NaN"
        if (d == 0.0) return "0"
        if (d.isInfinite()) return if (d > 0) "Infinity" else "-Infinity"
        if (d < 0) return "-" + toString(-d)
        if (d < 1e15 && d == Math.floor(d)) return d.toLong().toString()
        val (digits, n) = shortestDigits(d)
        val k = digits.length
        return when {
            n in k..21 -> digits + "0".repeat(n - k)
            n in 1..21 -> digits.substring(0, n) + "." + digits.substring(n)
            n in -5..0 -> "0." + "0".repeat(-n) + digits
            else -> {
                val e = n - 1
                val sign = if (e < 0) "-" else "+"
                val head = if (k == 1) digits else digits[0] + "." + digits.substring(1)
                head + "e" + sign + Math.abs(e)
            }
        }
    }

    /** The shortest digit string that reads back as [d] (positive, finite) and the exponent [n]: d = 0.digits * 10^n. */
    private fun shortestDigits(d: Double): Pair<String, Int> {
        val exact = BigDecimal(d)
        for (p in 1..17) {
            val rounded = exact.round(MathContext(p, RoundingMode.HALF_EVEN))
            if (rounded.toDouble() == d || p == 17) {
                val unscaled = rounded.unscaledValue().toString()
                val n = unscaled.length - rounded.scale()
                return unscaled.trimEnd('0').ifEmpty { "0" } to n
            }
        }
        error("unreachable")
    }

    /** `x.toFixed(digits)`. */
    fun toFixed(x: Double, digits: Int): String {
        if (x.isNaN()) return "NaN"
        if (Math.abs(x) >= 1e21 || x.isInfinite()) return toString(x)
        val negative = x < 0
        val text = BigDecimal(Math.abs(x)).setScale(digits, RoundingMode.HALF_UP).toPlainString()
        return if (negative) "-$text" else text
    }

    private const val CHARS = "0123456789abcdefghijklmnopqrstuvwxyz"

    /** `x.toString(radix)` for radix 2 to 36, the algorithm V8 uses. */
    fun toRadix(x: Double, radix: Int): String {
        if (x.isNaN()) return "NaN"
        if (x == 0.0) return "0"
        if (x.isInfinite()) return if (x > 0) "Infinity" else "-Infinity"
        val negative = x < 0
        val value = Math.abs(x)
        var integer = Math.floor(value)
        var fraction = value - integer
        var delta = 0.5 * (Math.nextUp(value) - value)
        delta = Math.max(Math.nextUp(0.0), delta)
        val frac = StringBuilder()
        if (fraction >= delta) {
            do {
                fraction *= radix
                delta *= radix
                val digit = fraction.toInt()
                frac.append(CHARS[digit])
                fraction -= digit
                if (fraction > 0.5 || (fraction == 0.5 && (digit and 1) == 1)) {
                    if (fraction + delta > 1) {
                        // Round up, and carry into the digits before it.
                        while (true) {
                            if (frac.isEmpty()) {
                                integer += 1
                                break
                            }
                            val c = frac[frac.length - 1]
                            frac.setLength(frac.length - 1)
                            val d = if (c > '9') c - 'a' + 10 else c - '0'
                            if (d + 1 < radix) {
                                frac.append(CHARS[d + 1])
                                break
                            }
                        }
                        break
                    }
                }
            } while (fraction >= delta)
        }
        val intPart = StringBuilder()
        // Found by comparing with Node 22 on random large numbers: the digits are cut off while the number AFTER the next division is still too big to be exact.
        while (Math.getExponent(integer / radix) - 52 > 0) {
            integer /= radix
            intPart.append('0')
        }
        do {
            val remainder = integer % radix
            intPart.append(CHARS[remainder.toInt()])
            integer = (integer - remainder) / radix
        } while (integer > 0)
        intPart.reverse()
        val sb = StringBuilder()
        if (negative) sb.append('-')
        sb.append(intPart)
        if (frac.isNotEmpty()) sb.append('.').append(frac)
        return sb.toString()
    }

    // ---- From text ----

    private fun isSpace(c: Char): Boolean =
        c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == '\u000B' || c == '\u000C' || c == ' ' || c == '﻿' ||
            c == ' ' || c == ' ' || Character.getType(c) == Character.SPACE_SEPARATOR.toInt()

    fun trim(s: String): String {
        var a = 0
        var b = s.length
        while (a < b && isSpace(s[a])) a++
        while (b > a && isSpace(s[b - 1])) b--
        return s.substring(a, b)
    }

    fun trimStart(s: String): String {
        var a = 0
        while (a < s.length && isSpace(s[a])) a++
        return s.substring(a)
    }

    fun trimEnd(s: String): String {
        var b = s.length
        while (b > 0 && isSpace(s[b - 1])) b--
        return s.substring(0, b)
    }

    private val DECIMAL = Regex("""[+-]?(\d+\.?\d*([eE][+-]?\d+)?|\.\d+([eE][+-]?\d+)?)""")

    /** `Number(text)`: the whole text must be a number, spaces around it allowed; an empty text is 0. */
    fun fromString(text: String): Double {
        val s = trim(text)
        if (s.isEmpty()) return 0.0
        when (s) {
            "Infinity", "+Infinity" -> return Double.POSITIVE_INFINITY
            "-Infinity" -> return Double.NEGATIVE_INFINITY
        }
        if (s.length > 2 && s[0] == '0') {
            val radix = when (s[1]) {
                'x', 'X' -> 16
                'o', 'O' -> 8
                'b', 'B' -> 2
                else -> 0
            }
            if (radix != 0) {
                val body = s.substring(2)
                if (body.any { Character.digit(it, radix) < 0 }) return Double.NaN
                return BigInteger(body, radix).toDouble()
            }
        }
        if (!DECIMAL.matches(s)) return Double.NaN
        return s.toDouble()
    }

    private val FLOAT_PREFIX = Regex("""^[+-]?(Infinity|\d+\.?\d*([eE][+-]?\d+)?|\.\d+([eE][+-]?\d+)?)""")

    /** `parseFloat(text)`. */
    fun parseFloat(text: String): Double {
        val s = trimStart(text)
        val m = FLOAT_PREFIX.find(s) ?: return Double.NaN
        val t = m.value
        return when {
            t.endsWith("Infinity") -> if (t.startsWith("-")) Double.NEGATIVE_INFINITY else Double.POSITIVE_INFINITY
            else -> t.toDouble()
        }
    }

    /** `parseInt(text, radix)`; [radix] is already a 32-bit integer (0 when not given). */
    fun parseInt(text: String, radixArg: Int): Double {
        var s = trimStart(text)
        var sign = 1.0
        if (s.startsWith("-")) {
            sign = -1.0
            s = s.substring(1)
        } else if (s.startsWith("+")) {
            s = s.substring(1)
        }
        var radix = radixArg
        var stripPrefix = true
        if (radix != 0) {
            if (radix < 2 || radix > 36) return Double.NaN
            if (radix != 16) stripPrefix = false
        } else {
            radix = 10
        }
        if (stripPrefix && s.length >= 2 && s[0] == '0' && (s[1] == 'x' || s[1] == 'X')) {
            s = s.substring(2)
            radix = 16
        }
        var end = 0
        while (end < s.length && Character.digit(s[end], radix) >= 0 && s[end].code < 128) end++
        if (end == 0) return Double.NaN
        val digits = s.substring(0, end)
        if (radix == 10 || radix and (radix - 1) == 0) return sign * BigInteger(digits, radix).toDouble()
        return sign * v8Accumulate(digits, radix)
    }

    /**
     * V8 reads digits of a radix that is neither 10 nor a power of 2 in chunks that fit 32 bits and adds them up in doubles,
     * so a long number is not rounded once at the end: `result = result * multiplier + part` (the same rounding errors as Node).
     */
    private fun v8Accumulate(digits: String, radix: Int): Double {
        var result = 0.0
        var i = 0
        val maxMultiplier = 0xFFFFFFFFL / 36
        while (i < digits.length) {
            var part = 0L
            var multiplier = 1L
            while (i < digits.length) {
                val m = multiplier * radix
                if (m > maxMultiplier) break
                part = part * radix + Character.digit(digits[i], radix)
                multiplier = m
                i++
            }
            result = result * multiplier.toDouble() + part.toDouble()
        }
        return result
    }

    // ---- 32-bit conversions for the bit operators ----

    fun toInt32(d: Double): Int {
        if (d.isNaN() || d.isInfinite()) return 0
        var x = if (d < 0) Math.ceil(d) else Math.floor(d)
        x %= 4294967296.0
        if (x < 0) x += 4294967296.0
        return x.toLong().toInt()
    }

    fun toUint32(d: Double): Long = toInt32(d).toLong() and 0xFFFFFFFFL

    /** `ToIntegerOrInfinity` for arguments such as the `digits` of `toFixed`: NaN is 0, the rest is cut toward 0. */
    fun toInteger(d: Double): Double = if (d.isNaN()) 0.0 else if (d.isInfinite()) d else if (d < 0) Math.ceil(d) else Math.floor(d)
}
