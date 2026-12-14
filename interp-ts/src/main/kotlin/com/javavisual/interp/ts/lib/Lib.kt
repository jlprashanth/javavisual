package com.javavisual.interp.ts.lib

import com.javavisual.interp.ts.eval.JsNumber
import com.javavisual.interp.ts.eval.Machine
import com.javavisual.interp.ts.eval.Ops
import com.javavisual.interp.ts.eval.RV

/** An error the library throws on the program's behalf: `RangeError`, `TypeError`. The evaluator turns it into a trace step. */
internal class LibError(val type: String, val msg: String) : RuntimeException(null, null, false, false)

/**
 * The behaviour of the library the checker's types describe: `Math`, `Number`, `String`, the methods of numbers and strings,
 * and how `console.log` writes its arguments. Each follows ECMAScript, with the exact results Node.js gives.
 */
internal class Lib(private val maxText: Int, machine: Machine, call: (RV, List<RV>) -> RV) {
    /** Set when a string had to be cut at [maxText] characters: the run ends at the next step (rule 4.8). */
    var textCut = false

    private fun fit(s: String): RV.Str {
        if (s.length > maxText) {
            textCut = true
            return RV.Str(s.substring(0, maxText))
        }
        return RV.Str(s)
    }

    private val collections = Collections(machine, maxText, call) { fit(it) }

    /** The array methods that change their array: each makes one `Op` step. */
    fun mutates(name: String): Boolean = name in ARRAY_MUTATORS

    private fun arg(args: List<RV>, i: Int): RV = args.getOrNull(i) ?: RV.Undef

    private fun has(args: List<RV>, i: Int): Boolean = i < args.size && args[i] !== RV.Undef

    private fun num(args: List<RV>, i: Int): Double = Ops.toNumber(arg(args, i))

    private fun int(args: List<RV>, i: Int, default: Double): Double = if (has(args, i)) JsNumber.toInteger(num(args, i)) else default

    private fun str(args: List<RV>, i: Int): String = Ops.toStr(arg(args, i))

    // ---- Global functions ----

    fun callGlobal(name: String, args: List<RV>): RV = when (name) {
        "Number" -> RV.Num(if (args.isEmpty()) 0.0 else Ops.toNumber(args[0]))
        "String" -> fit(if (args.isEmpty()) "" else Ops.toStr(args[0]))
        "Boolean" -> RV.of(args.isNotEmpty() && Ops.truthy(args[0]))
        "parseInt" -> RV.Num(JsNumber.parseInt(str(args, 0), JsNumber.toInt32(num(args, 1))))
        "parseFloat" -> RV.Num(JsNumber.parseFloat(str(args, 0)))
        "isNaN" -> RV.of(num(args, 0).isNaN())
        "isFinite" -> RV.of(num(args, 0).let { !it.isNaN() && !it.isInfinite() })
        else -> error("no global function $name")
    }

    // ---- Namespaces ----

    fun constant(ns: String, name: String): RV = RV.Num(
        when (ns to name) {
            "Math" to "E" -> Math.E
            "Math" to "LN10" -> 2.302585092994046
            "Math" to "LN2" -> 0.6931471805599453
            "Math" to "LOG10E" -> 0.4342944819032518
            "Math" to "LOG2E" -> 1.4426950408889634
            "Math" to "PI" -> Math.PI
            "Math" to "SQRT1_2" -> 0.7071067811865476
            "Math" to "SQRT2" -> 1.4142135623730951
            "Number" to "EPSILON" -> Math.ulp(1.0)
            "Number" to "MAX_SAFE_INTEGER" -> 9007199254740991.0
            "Number" to "MIN_SAFE_INTEGER" -> -9007199254740991.0
            "Number" to "MAX_VALUE" -> Double.MAX_VALUE
            "Number" to "MIN_VALUE" -> java.lang.Double.MIN_VALUE
            "Number" to "POSITIVE_INFINITY" -> Double.POSITIVE_INFINITY
            "Number" to "NEGATIVE_INFINITY" -> Double.NEGATIVE_INFINITY
            "Number" to "NaN" -> Double.NaN
            else -> error("no constant $ns.$name")
        },
    )

    fun callStatic(ns: String, name: String, args: List<RV>): RV = when (ns) {
        "Math" -> math(name, args)
        "Number" -> when (name) {
            "isInteger" -> RV.of(arg(args, 0).let { it is RV.Num && !it.v.isNaN() && !it.v.isInfinite() && Math.floor(it.v) == it.v })
            "isSafeInteger" -> RV.of(arg(args, 0).let { it is RV.Num && !it.v.isNaN() && !it.v.isInfinite() && Math.floor(it.v) == it.v && Math.abs(it.v) <= 9007199254740991.0 })
            "isFinite" -> RV.of(arg(args, 0).let { it is RV.Num && !it.v.isNaN() && !it.v.isInfinite() })
            "isNaN" -> RV.of(arg(args, 0).let { it is RV.Num && it.v.isNaN() })
            "parseFloat" -> callGlobal("parseFloat", args)
            "parseInt" -> callGlobal("parseInt", args)
            else -> error("no function Number.$name")
        }
        "String" -> when (name) {
            "fromCharCode" -> fit(args.joinToString("") { (JsNumber.toInt32(Ops.toNumber(it)) and 0xFFFF).toChar().toString() })
            "fromCodePoint" -> fit(
                buildString {
                    for (a in args) {
                        val n = Ops.toNumber(a)
                        if (n.isNaN() || n < 0 || n > 0x10FFFF || Math.floor(n) != n) throw LibError("RangeError", "Invalid code point ${Ops.toStr(a)}")
                        appendCodePoint(n.toInt())
                    }
                },
            )
            else -> error("no function String.$name")
        }
        "Array" -> collections.arrayStatic(name, args)
        "Object" -> collections.objectStatic(name, args)
        "JSON" -> collections.stringify(args)
        else -> error("no namespace $ns")
    }

    private fun math(name: String, args: List<RV>): RV {
        fun x() = num(args, 0)
        return RV.Num(
            when (name) {
                "abs" -> Math.abs(x())
                "acos" -> StrictMath.acos(x())
                "acosh" -> Fdlibm.acosh(x())
                "asin" -> StrictMath.asin(x())
                "asinh" -> Fdlibm.asinh(x())
                "atan" -> StrictMath.atan(x())
                "atanh" -> Fdlibm.atanh(x())
                "atan2" -> StrictMath.atan2(x(), num(args, 1))
                "cbrt" -> Fdlibm.cbrt(x())
                "ceil" -> Math.ceil(x())
                "clz32" -> Integer.numberOfLeadingZeros(JsNumber.toInt32(x())).toDouble()
                "cos" -> StrictMath.cos(x())
                "cosh" -> StrictMath.cosh(x())
                "exp" -> StrictMath.exp(x())
                "expm1" -> StrictMath.expm1(x())
                "floor" -> Math.floor(x())
                "fround" -> x().toFloat().toDouble()
                "imul" -> (JsNumber.toInt32(x()) * JsNumber.toInt32(num(args, 1))).toDouble()
                "log" -> StrictMath.log(x())
                "log10" -> StrictMath.log10(x())
                "log1p" -> StrictMath.log1p(x())
                "log2" -> Fdlibm.log2(x())
                "pow" -> Ops.pow(x(), num(args, 1))
                "round" -> round(x())
                "sign" -> x().let { if (it.isNaN() || it == 0.0) it else if (it > 0) 1.0 else -1.0 }
                "sin" -> StrictMath.sin(x())
                "sinh" -> StrictMath.sinh(x())
                "sqrt" -> Math.sqrt(x())
                "tan" -> StrictMath.tan(x())
                "tanh" -> Fdlibm.tanh(x())
                "trunc" -> x().let { if (it.isNaN() || it.isInfinite()) it else if (it < 0) Math.ceil(it) else Math.floor(it) }
                "max" -> extreme(args, max = true)
                "min" -> extreme(args, max = false)
                "hypot" -> hypot(args)
                else -> error("no function Math.$name")
            },
        )
    }

    private fun round(x: Double): Double {
        if (x.isNaN() || x.isInfinite()) return x
        val f = Math.floor(x)
        val r = if (x - f >= 0.5) f + 1 else f
        return if (r == 0.0 && (x < 0 || 1.0 / x < 0)) -0.0 else r
    }

    private fun extreme(args: List<RV>, max: Boolean): Double {
        var result = if (max) Double.NEGATIVE_INFINITY else Double.POSITIVE_INFINITY
        var nan = false
        for (a in args) {
            val v = Ops.toNumber(a)
            if (v.isNaN()) nan = true
            if (max) {
                if (v > result || (v == 0.0 && result == 0.0 && 1.0 / result < 0)) result = v
            } else {
                if (v < result || (v == 0.0 && result == 0.0 && 1.0 / v < 0)) result = v
            }
        }
        return if (nan) Double.NaN else result
    }

    private fun hypot(args: List<RV>): Double {
        val values = args.map { Ops.toNumber(it) }
        if (values.any { it.isInfinite() }) return Double.POSITIVE_INFINITY
        if (values.any { it.isNaN() }) return Double.NaN
        if (values.isEmpty()) return 0.0
        val big = values.maxOf { Math.abs(it) }
        if (big == 0.0) return 0.0
        var sum = 0.0
        var compensation = 0.0
        for (v in values) {
            val r = v / big
            val summand = r * r - compensation
            val preliminary = sum + summand
            compensation = (preliminary - sum) - summand
            sum = preliminary
        }
        return Math.sqrt(sum) * big
    }

    // ---- Methods and properties of primitives ----

    /** `value.name`: a property (only `length` of a string is one). */
    fun property(recv: RV, name: String): RV = when {
        recv is RV.Str && name == "length" -> RV.of(recv.s.length)
        recv is RV.Arr && name == "length" -> RV.of(recv.items.size)
        recv is RV.Fn && name == "name" -> RV.Str(recv.name)
        recv is RV.Fn && name == "length" -> RV.of(recv.callable.func.params.count { !it.optional && it.default == null && !it.rest })
        recv is RV.Cls && name == "name" -> RV.Str(recv.rt.name)
        recv is RV.Err && name == "message" -> RV.Str(recv.message)
        recv is RV.Err && name == "name" -> RV.Str(recv.name)
        recv is RV.Native && name == "name" -> RV.Str(recv.name)
        else -> RV.Undef
    }

    /** True when a method called [name] exists on a value like [recv]. */
    fun hasMethod(recv: RV, name: String): Boolean = when (recv) {
        is RV.Str -> name in STRING_METHODS
        is RV.Num -> name in NUMBER_METHODS
        is RV.Bool -> name == "toString" || name == "valueOf"
        is RV.Arr -> name in ARRAY_METHODS
        is RV.Err -> name == "toString"
        else -> false
    }

    fun callMethod(recv: RV, name: String, args: List<RV>): RV = when (recv) {
        is RV.Str -> stringMethod(recv.s, name, args)
        is RV.Num -> when (name) {
            "toFixed" -> {
                val digits = int(args, 0, 0.0)
                if (digits < 0 || digits > 100) throw LibError("RangeError", "toFixed() digits argument must be between 0 and 100")
                fit(JsNumber.toFixed(recv.v, digits.toInt()))
            }
            "toString" -> {
                val radix = int(args, 0, 10.0)
                if (radix < 2 || radix > 36) throw LibError("RangeError", "toString() radix must be between 2 and 36")
                fit(if (radix == 10.0) JsNumber.toString(recv.v) else JsNumber.toRadix(recv.v, radix.toInt()))
            }
            else -> recv
        }
        is RV.Bool -> if (name == "toString") RV.Str(Ops.toStr(recv)) else recv
        is RV.Arr -> collections.arrayMethod(recv, name, args)
        is RV.Err -> fit(Ops.toStr(recv))
        else -> error("no methods on $recv")
    }

    private fun clamp(i: Double, len: Int): Int = if (i < 0) 0 else if (i > len) len else i.toInt()

    private fun relative(i: Double, len: Int): Int = if (i < 0) clamp(len + i, len) else clamp(i, len)

    private fun stringMethod(s: String, name: String, args: List<RV>): RV {
        val len = s.length
        return when (name) {
            "charAt" -> {
                val i = int(args, 0, 0.0)
                RV.Str(if (i >= 0 && i < len) s[i.toInt()].toString() else "")
            }
            "charCodeAt" -> {
                val i = int(args, 0, 0.0)
                RV.Num(if (i >= 0 && i < len) s[i.toInt()].code.toDouble() else Double.NaN)
            }
            "codePointAt" -> {
                val i = int(args, 0, 0.0)
                if (i >= 0 && i < len) RV.of(s.codePointAt(i.toInt())) else RV.Undef
            }
            "at" -> {
                var i = int(args, 0, 0.0)
                if (i < 0) i += len
                if (i >= 0 && i < len) RV.Str(s[i.toInt()].toString()) else RV.Undef
            }
            "indexOf" -> RV.of(s.indexOf(str(args, 0), clamp(int(args, 1, 0.0), len)))
            "lastIndexOf" -> {
                val n = if (has(args, 1)) num(args, 1) else Double.NaN
                val from = if (n.isNaN()) len else clamp(JsNumber.toInteger(n), len)
                RV.of(s.lastIndexOf(str(args, 0), from))
            }
            "includes" -> {
                val search = arg(args, 0)
                RV.of(s.indexOf(Ops.toStr(search), clamp(int(args, 1, 0.0), len)) >= 0)
            }
            "startsWith" -> {
                val from = clamp(int(args, 1, 0.0), len)
                RV.of(s.startsWith(str(args, 0), from))
            }
            "endsWith" -> {
                val end = if (has(args, 1)) clamp(int(args, 1, 0.0), len) else len
                val search = str(args, 0)
                RV.of(end - search.length >= 0 && s.startsWith(search, end - search.length))
            }
            "slice" -> {
                val from = relative(int(args, 0, 0.0), len)
                val to = if (has(args, 1)) relative(int(args, 1, 0.0), len) else len
                RV.Str(if (from < to) s.substring(from, to) else "")
            }
            "substring" -> {
                var a = clamp(int(args, 0, 0.0), len)
                var b = if (has(args, 1)) clamp(int(args, 1, 0.0), len) else len
                if (a > b) {
                    val t = a
                    a = b
                    b = t
                }
                RV.Str(s.substring(a, b))
            }
            "toUpperCase" -> RV.Str(s.uppercase(java.util.Locale.ROOT))
            "toLowerCase" -> RV.Str(s.lowercase(java.util.Locale.ROOT))
            "trim" -> RV.Str(JsNumber.trim(s))
            "trimStart" -> RV.Str(JsNumber.trimStart(s))
            "trimEnd" -> RV.Str(JsNumber.trimEnd(s))
            "padStart", "padEnd" -> pad(s, args, start = name == "padStart")
            "repeat" -> {
                val n = int(args, 0, 0.0)
                if (n < 0 || n.isInfinite()) throw LibError("RangeError", "Invalid count value: ${Ops.toStr(arg(args, 0))}")
                if (n == 0.0 || s.isEmpty()) {
                    RV.Str("")
                } else if (n * len > maxText) {
                    fit(s.repeat(Math.max(1, maxText / len + 1)))
                } else {
                    RV.Str(s.repeat(n.toInt()))
                }
            }
            "concat" -> fit(s + args.joinToString("") { Ops.toStr(it) })
            "replace" -> replace(s, str(args, 0), str(args, 1), all = false)
            "replaceAll" -> replace(s, str(args, 0), str(args, 1), all = true)
            "split" -> collections.split(s, args)
            "toString", "valueOf" -> RV.Str(s)
            else -> error("no method String.$name")
        }
    }

    private fun pad(s: String, args: List<RV>, start: Boolean): RV {
        val target = int(args, 0, 0.0)
        val fill = if (has(args, 1)) str(args, 1) else " "
        if (target <= s.length || fill.isEmpty()) return RV.Str(s)
        val total = if (target > maxText) maxText + 1 else target.toInt()
        val need = total - s.length
        val filler = buildString {
            while (length < need) append(fill)
            setLength(need)
        }
        return fit(if (start) filler + s else s + filler)
    }

    private fun replace(s: String, search: String, replacement: String, all: Boolean): RV {
        if (all && search.isEmpty()) {
            // An empty search matches before every character and at the end.
            val out = StringBuilder()
            for (p in 0..s.length) {
                out.append(substitute(replacement, "", s, p))
                if (p < s.length) out.append(s[p])
            }
            return fit(out.toString())
        }
        var pos = s.indexOf(search)
        if (pos < 0) return RV.Str(s)
        val out = StringBuilder()
        var from = 0
        while (pos >= 0) {
            out.append(s, from, pos)
            out.append(substitute(replacement, search, s, pos))
            from = pos + search.length
            if (!all) break
            pos = s.indexOf(search, from)
        }
        out.append(s, from, s.length)
        return fit(out.toString())
    }

    /** `$$`, `$&`, `` $` `` and `$'` in a replacement text. */
    private fun substitute(replacement: String, match: String, whole: String, pos: Int): String {
        if ('$' !in replacement) return replacement
        val sb = StringBuilder()
        var i = 0
        while (i < replacement.length) {
            val c = replacement[i]
            if (c == '$' && i + 1 < replacement.length) {
                when (replacement[i + 1]) {
                    '$' -> {
                        sb.append('$')
                        i += 2
                        continue
                    }
                    '&' -> {
                        sb.append(match)
                        i += 2
                        continue
                    }
                    '`' -> {
                        sb.append(whole, 0, pos)
                        i += 2
                        continue
                    }
                    '\'' -> {
                        sb.append(whole, pos + match.length, whole.length)
                        i += 2
                        continue
                    }
                }
            }
            sb.append(c)
            i++
        }
        return sb.toString()
    }

    // ---- console.log ----

    /** What `console.log(...args)` writes, without the line break: Node's `util.format`. */
    fun format(args: List<RV>): String {
        if (args.isEmpty()) return ""
        val first = args[0]
        val sb = StringBuilder()
        var next = 1
        if (first is RV.Str && args.size > 1 && '%' in first.s) {
            val f = first.s
            var i = 0
            while (i < f.length) {
                val c = f[i]
                if (c == '%' && i + 1 < f.length) {
                    val spec = f[i + 1]
                    if (spec == '%') {
                        sb.append('%')
                        i += 2
                        continue
                    }
                    if (next < args.size && spec in "sdifjoOc") {
                        val a = args[next++]
                        when (spec) {
                            's' -> sb.append(if (a is RV.Ref && a !is RV.Fn) Inspect.inspect(a, 0) else Ops.toStr(a))
                            'd' -> sb.append(Ops.logText(RV.Num(Ops.toNumber(a))))
                            'i' -> sb.append(Ops.logText(RV.Num(JsNumber.parseInt(Ops.toStr(a), 0))))
                            'f' -> sb.append(Ops.logText(RV.Num(JsNumber.parseFloat(Ops.toStr(a)))))
                            'j' -> sb.append(json(a))
                            'o', 'O' -> sb.append(Ops.inspect(a))
                            'c' -> {}
                        }
                        i += 2
                        continue
                    }
                }
                sb.append(c)
                i++
            }
        } else {
            sb.append(Ops.logText(first))
        }
        while (next < args.size) {
            sb.append(' ')
            sb.append(Ops.logText(args[next++]))
        }
        return sb.toString()
    }

    private fun json(v: RV): String = when (val r = collections.stringify(listOf(v))) {
        is RV.Str -> r.s
        else -> "undefined"
    }

    private companion object {
        val STRING_METHODS = setOf(
            "charAt", "charCodeAt", "codePointAt", "at", "indexOf", "lastIndexOf", "includes", "startsWith", "endsWith", "slice",
            "substring", "toUpperCase", "toLowerCase", "trim", "trimStart", "trimEnd", "padStart", "padEnd", "repeat", "concat",
            "replace", "replaceAll", "toString", "valueOf", "split",
        )
        val ARRAY_METHODS = setOf(
            "push", "pop", "shift", "unshift", "slice", "splice", "concat", "join", "reverse", "sort", "indexOf", "lastIndexOf",
            "includes", "find", "findIndex", "filter", "map", "forEach", "some", "every", "reduce", "flat", "flatMap", "fill", "at", "toString",
        )
        val ARRAY_MUTATORS = setOf("push", "pop", "shift", "unshift", "splice", "sort", "reverse", "fill")
        val NUMBER_METHODS = setOf("toFixed", "toString", "valueOf")
    }
}
