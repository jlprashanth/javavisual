package com.javavisual.interp.ts.eval

/** JavaScript's conversions and operators on its primitive values. Nothing here knows about steps. */
internal object Ops {
    // ---- Conversions ----

    fun toNumber(v: RV): Double = when (v) {
        is RV.Num -> v.v
        is RV.Str -> JsNumber.fromString(v.s)
        is RV.Bool -> if (v.b) 1.0 else 0.0
        RV.Null -> 0.0
        RV.Undef, RV.Unset, RV.Short -> Double.NaN
        is RV.Ref -> JsNumber.fromString(toStr(v))
    }

    /** `String(v)`. */
    fun toStr(v: RV): String = when (v) {
        is RV.Num -> JsNumber.toString(v.v)
        is RV.Str -> v.s
        is RV.Bool -> if (v.b) "true" else "false"
        RV.Null -> "null"
        RV.Undef, RV.Unset, RV.Short -> "undefined"
        is RV.Err -> if (v.message.isEmpty()) v.name else "${v.name}: ${v.message}"
        is RV.Arr -> joinArray(v, ",", HashSet())
        is RV.Rec -> "[object Object]"
        is RV.Fn -> v.text
        is RV.Cls -> v.rt.text
        is RV.Prom -> "[object Promise]"
        is RV.Native -> "function ${v.name}() { [native code] }"
        is RV.Timer -> "[object Object]"
    }

    /** `Array.prototype.join`: null and undefined are empty, nested arrays are joined with commas. */
    fun joinArray(a: RV.Arr, sep: String, seen: MutableSet<RV.Arr>): String {
        if (!seen.add(a)) return ""
        val sb = StringBuilder()
        for ((i, item) in a.items.withIndex()) {
            if (i > 0) sb.append(sep)
            when (item) {
                RV.Null, RV.Undef -> {}
                is RV.Arr -> sb.append(joinArray(item, ",", seen))
                else -> sb.append(toStr(item))
            }
        }
        seen.remove(a)
        return sb.toString()
    }

    fun truthy(v: RV): Boolean = when (v) {
        is RV.Num -> !(v.v == 0.0 || v.v.isNaN())
        is RV.Str -> v.s.isNotEmpty()
        is RV.Bool -> v.b
        RV.Null, RV.Undef, RV.Unset, RV.Short -> false
        is RV.Ref -> true
    }

    fun typeOf(v: RV): String = when (v) {
        is RV.Num -> "number"
        is RV.Str -> "string"
        is RV.Bool -> "boolean"
        RV.Undef, RV.Unset, RV.Short -> "undefined"
        RV.Null, is RV.Err, is RV.Arr, is RV.Rec, is RV.Prom, is RV.Timer -> "object"
        is RV.Fn, is RV.Cls, is RV.Native -> "function"
    }

    /** The type name a variable of an object shows for a value: `number`, `string`, the name of a class, ... */
    fun typeName(v: RV): String = when (v) {
        is RV.Num -> "number"
        is RV.Str -> "string"
        is RV.Bool -> "boolean"
        RV.Null -> "null"
        RV.Undef, RV.Unset, RV.Short -> "undefined"
        is RV.Err -> v.name
        is RV.Arr -> "Array"
        is RV.Rec -> v.typeName
        is RV.Fn, is RV.Native -> "Function"
        is RV.Cls -> "class"
        is RV.Prom -> "Promise"
        is RV.Timer -> "Timeout"
    }

    // ---- Equality ----

    fun strictEquals(a: RV, b: RV): Boolean = when {
        a is RV.Num && b is RV.Num -> a.v == b.v
        a is RV.Str && b is RV.Str -> a.s == b.s
        a is RV.Bool && b is RV.Bool -> a.b == b.b
        a === RV.Null && b === RV.Null -> true
        a === RV.Undef && b === RV.Undef -> true
        a is RV.Ref && b is RV.Ref -> a.id == b.id
        else -> false
    }

    /** `==`: values of different types are made alike first. */
    fun looseEquals(a: RV, b: RV): Boolean {
        val nullishA = a === RV.Null || a === RV.Undef
        val nullishB = b === RV.Null || b === RV.Undef
        if (nullishA || nullishB) return nullishA && nullishB
        if (a is RV.Ref && b is RV.Ref) return a.id == b.id
        if (a is RV.Ref || b is RV.Ref) {
            // An object against a primitive: the object becomes its text.
            val x: RV = if (a is RV.Ref) RV.Str(toStr(a)) else a
            val y: RV = if (b is RV.Ref) RV.Str(toStr(b)) else b
            return looseEquals(x, y)
        }
        if (a is RV.Num && b is RV.Num) return a.v == b.v
        if (a is RV.Str && b is RV.Str) return a.s == b.s
        if (a is RV.Bool && b is RV.Bool) return a.b == b.b
        // Different types: booleans and strings become numbers.
        return toNumber(a) == toNumber(b)
    }

    // ---- Operators ----

    fun add(a: RV, b: RV): RV =
        if (a is RV.Str || b is RV.Str || a is RV.Ref || b is RV.Ref) RV.Str(toStr(a) + toStr(b)) else RV.Num(toNumber(a) + toNumber(b))

    fun pow(base: Double, exp: Double): Double {
        if (exp.isNaN()) return Double.NaN
        if (exp == 0.0) return 1.0
        if ((base == 1.0 || base == -1.0) && exp.isInfinite()) return Double.NaN
        return StrictMath.pow(base, exp)
    }

    /** `<`, `>`, `<=`, `>=`. Two strings compare by their UTF-16 code units; anything else compares as numbers. */
    fun compare(op: String, a: RV, b: RV): Boolean {
        if (a is RV.Ref || b is RV.Ref) return compare(op, if (a is RV.Ref) RV.Str(toStr(a)) else a, if (b is RV.Ref) RV.Str(toStr(b)) else b)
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
        is RV.Timer -> "Timeout#${v.id.n}"
        RV.Unset -> "?"
        is RV.Ref -> com.javavisual.interp.ts.lib.Inspect.short(v)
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
        is RV.Ref -> com.javavisual.interp.ts.lib.Inspect.inspect(v)
        else -> toStr(v)
    }

    /** `util.inspect` of a value nested in something (or after `%o`): strings in single quotes. */
    fun inspect(v: RV): String = when (v) {
        is RV.Str -> inspectString(v.s)
        is RV.Ref -> com.javavisual.interp.ts.lib.Inspect.inspect(v)
        else -> logText(v)
    }

    /** Node picks the quote that needs the fewest escapes: single, else double, else backtick. */
    fun inspectString(s: String): String {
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
