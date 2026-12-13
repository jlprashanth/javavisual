package com.javavisual.interp.ts.eval

/** JavaScript's conversions and operators on its primitive values. Nothing here knows about steps. */
internal object Ops {
    // ---- Conversions ----

    fun toNumber(v: RV): Double = when (v) {
        is RV.Num -> v.v
        is RV.Str -> JsNumber.fromString(v.s)
        is RV.Bool -> if (v.b) 1.0 else 0.0
        RV.Null -> 0.0
        RV.Undef -> Double.NaN
        is RV.Err -> Double.NaN
        RV.Unset -> Double.NaN
    }

    /** `String(v)`. */
    fun toStr(v: RV): String = when (v) {
        is RV.Num -> JsNumber.toString(v.v)
        is RV.Str -> v.s
        is RV.Bool -> if (v.b) "true" else "false"
        RV.Null -> "null"
        RV.Undef -> "undefined"
        is RV.Err -> if (v.message.isEmpty()) v.name else "${v.name}: ${v.message}"
        RV.Unset -> "undefined"
    }

    fun truthy(v: RV): Boolean = when (v) {
        is RV.Num -> !(v.v == 0.0 || v.v.isNaN())
        is RV.Str -> v.s.isNotEmpty()
        is RV.Bool -> v.b
        RV.Null, RV.Undef, RV.Unset -> false
        is RV.Err -> true
    }

    fun typeOf(v: RV): String = when (v) {
        is RV.Num -> "number"
        is RV.Str -> "string"
        is RV.Bool -> "boolean"
        RV.Undef, RV.Unset -> "undefined"
        RV.Null, is RV.Err -> "object"
    }

    // ---- Equality ----

    fun strictEquals(a: RV, b: RV): Boolean = when {
        a is RV.Num && b is RV.Num -> a.v == b.v
        a is RV.Str && b is RV.Str -> a.s == b.s
        a is RV.Bool && b is RV.Bool -> a.b == b.b
        a === RV.Null && b === RV.Null -> true
        a === RV.Undef && b === RV.Undef -> true
        a is RV.Err && b is RV.Err -> a.id == b.id
        else -> false
    }

    /** `==`: values of different types are made alike first. */
    fun looseEquals(a: RV, b: RV): Boolean {
        val nullishA = a === RV.Null || a === RV.Undef
        val nullishB = b === RV.Null || b === RV.Undef
        if (nullishA || nullishB) return nullishA && nullishB
        if (a is RV.Err || b is RV.Err) return strictEquals(a, b)
        if (a is RV.Num && b is RV.Num) return a.v == b.v
        if (a is RV.Str && b is RV.Str) return a.s == b.s
        if (a is RV.Bool && b is RV.Bool) return a.b == b.b
        // Different types: booleans and strings become numbers.
        return toNumber(a) == toNumber(b)
    }

    // ---- Operators ----

    fun add(a: RV, b: RV): RV =
        if (a is RV.Str || b is RV.Str) RV.Str(toStr(a) + toStr(b)) else RV.Num(toNumber(a) + toNumber(b))

    fun pow(base: Double, exp: Double): Double {
        if (exp.isNaN()) return Double.NaN
        if (exp == 0.0) return 1.0
        if ((base == 1.0 || base == -1.0) && exp.isInfinite()) return Double.NaN
        return StrictMath.pow(base, exp)
    }

    /** `<`, `>`, `<=`, `>=`. Two strings compare by their UTF-16 code units; anything else compares as numbers. */
    fun compare(op: String, a: RV, b: RV): Boolean {
        if (a is RV.Str && b is RV.Str) {
            val c = a.s.compareTo(b.s)
            return when (op) {
                "<" -> c < 0
                ">" -> c > 0
                "<=" -> c <= 0
                else -> c >= 0
            }
        }
        val x = toNumber(a)
        val y = toNumber(b)
        return when (op) {
            "<" -> x < y
            ">" -> x > y
            "<=" -> x <= y
            else -> x >= y
        }
    }

    /** `- * / % ** & | ^ << >> >>>` on numbers. */
    fun arithmetic(op: String, a: RV, b: RV): RV {
        val x = toNumber(a)
        val y = toNumber(b)
        return RV.Num(
            when (op) {
                "-" -> x - y
                "*" -> x * y
                "/" -> x / y
                "%" -> x % y
                "**" -> pow(x, y)
                "&" -> (JsNumber.toInt32(x) and JsNumber.toInt32(y)).toDouble()
                "|" -> (JsNumber.toInt32(x) or JsNumber.toInt32(y)).toDouble()
                "^" -> (JsNumber.toInt32(x) xor JsNumber.toInt32(y)).toDouble()
                "<<" -> (JsNumber.toInt32(x) shl (JsNumber.toInt32(y) and 31)).toDouble()
                ">>" -> (JsNumber.toInt32(x) shr (JsNumber.toInt32(y) and 31)).toDouble()
                ">>>" -> (JsNumber.toUint32(x) ushr (JsNumber.toInt32(y) and 31)).toDouble()
                else -> error("not an arithmetic operator: $op")
            },
        )
    }

    // ---- Showing values ----

    /** The text a value has in the variables panel: strings with double quotes, `-0` with its sign. */
    fun show(v: RV): String = when (v) {
        is RV.Num -> if (v.v == 0.0 && 1.0 / v.v < 0) "-0" else JsNumber.toString(v.v)
        is RV.Str -> quote(v.s)
        is RV.Err -> "${v.name}#${v.id.n}"
        RV.Unset -> "?"
        else -> toStr(v)
    }

    fun quote(s: String): String {
        val sb = StringBuilder(s.length + 2)
        sb.append('"')
        for (c in s) {
            when (c) {
                '\n' -> sb.append("\\n")
                '\t' -> sb.append("\\t")
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                else -> sb.append(c)
            }
        }
        sb.append('"')
        return sb.toString()
    }

    /** One argument of `console.log`: text is written as it is, everything else as Node's `util.inspect` writes it. */
    fun logText(v: RV): String = when (v) {
        is RV.Str -> v.s
        is RV.Num -> if (v.v == 0.0 && 1.0 / v.v < 0) "-0" else JsNumber.toString(v.v)
        else -> toStr(v)
    }

    /** `util.inspect` of a value nested in something (or after `%o`): strings in single quotes. */
    fun inspect(v: RV): String = when (v) {
        is RV.Str -> inspectString(v.s)
        else -> logText(v)
    }

    /** Node picks the quote that needs the fewest escapes: single, else double, else backtick. */
    private fun inspectString(s: String): String {
        val quote = when {
            '\'' !in s -> '\''
            '"' !in s -> '"'
            '`' !in s && "\${" !in s -> '`'
            else -> '\''
        }
        val sb = StringBuilder()
        sb.append(quote)
        for (c in s) {
            when {
                c == quote -> sb.append('\\').append(c)
                c == '\n' -> sb.append("\\n")
                c == '\t' -> sb.append("\\t")
                c == '\r' -> sb.append("\\r")
                c == '\b' -> sb.append("\\b")
                c == '\u000C' -> sb.append("\\f")
                c == '\u000B' -> sb.append("\\v")
                c == '\\' -> sb.append("\\\\")
                c < ' ' || c == '\u007F' -> sb.append("\\x").append(String.format("%02X", c.code))
                else -> sb.append(c)
            }
        }
        sb.append(quote)
        return sb.toString()
    }
}
