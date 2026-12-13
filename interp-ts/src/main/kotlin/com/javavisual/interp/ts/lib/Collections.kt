package com.javavisual.interp.ts.lib

import com.javavisual.interp.ts.eval.JsNumber
import com.javavisual.interp.ts.eval.Machine
import com.javavisual.interp.ts.eval.Ops
import com.javavisual.interp.ts.eval.RV

/** The library of arrays and objects: the methods of an array, `Array`, `Object` and `JSON`. Callbacks run through [call]. */
internal class Collections(
    private val machine: Machine,
    private val maxText: Int,
    private val call: (RV, List<RV>) -> RV,
    private val fit: (String) -> RV.Str,
) {
    private fun arg(args: List<RV>, i: Int): RV = args.getOrNull(i) ?: RV.Undef

    private fun has(args: List<RV>, i: Int): Boolean = i < args.size && args[i] !== RV.Undef

    private fun integer(args: List<RV>, i: Int, default: Double): Double =
        if (has(args, i)) JsNumber.toInteger(Ops.toNumber(args[i])) else default

    private fun clamp(i: Double, len: Int): Int = if (i < 0) 0 else if (i > len) len else i.toInt()

    /** A relative index: negative counts from the end. */
    private fun relative(i: Double, len: Int): Int = if (i < 0) clamp(len + i, len) else clamp(i, len)

    private fun array(items: List<RV>): RV.Arr = machine.allocArray(items)

    private fun num(i: Int): RV = RV.Num(i.toDouble())

    // ---- Array methods ----

    fun arrayMethod(a: RV.Arr, name: String, args: List<RV>): RV {
        val len = a.items.size
        return when (name) {
            "push" -> {
                for (v in args) machine.arrAdd(a, v)
                num(a.items.size)
            }
            "pop" -> {
                if (len == 0) return RV.Undef
                val last = a.items[len - 1]
                machine.arrReplace(a, a.items.subList(0, len - 1))
                last
            }
            "shift" -> {
                if (len == 0) return RV.Undef
                val first = a.items[0]
                machine.arrReplace(a, a.items.subList(1, len))
                first
            }
            "unshift" -> {
                machine.arrReplace(a, args + a.items)
                num(a.items.size)
            }
            "slice" -> {
                val from = relative(integer(args, 0, 0.0), len)
                val to = if (has(args, 1)) relative(integer(args, 1, 0.0), len) else len
                array(if (from < to) a.items.subList(from, to) else emptyList())
            }
            "splice" -> splice(a, args)
            "concat" -> {
                val out = ArrayList<RV>(a.items)
                for (v in args) if (v is RV.Arr) out.addAll(v.items) else out.add(v)
                array(out)
            }
            "join" -> {
                val sep = if (has(args, 0)) Ops.toStr(args[0]) else ","
                fit(Ops.joinArray(a, sep, HashSet()))
            }
            "toString" -> fit(Ops.joinArray(a, ",", HashSet()))
            "reverse" -> {
                machine.arrReplace(a, a.items.reversed())
                a
            }
            "sort" -> {
                val sorted = sort(a.items, arg(args, 0))
                machine.arrReplace(a, sorted)
                a
            }
            "indexOf" -> {
                var from = integer(args, 1, 0.0)
                if (from < 0) from = Math.max(0.0, len + from)
                var i = from.toInt()
                val target = arg(args, 0)
                while (i < len) {
                    if (Ops.strictEquals(a.items[i], target)) return num(i)
                    i++
                }
                num(-1)
            }
            "lastIndexOf" -> {
                var from = if (args.size > 1) JsNumber.toInteger(Ops.toNumber(args[1])) else (len - 1).toDouble()
                if (from < 0) from += len
                var i = Math.min(from, (len - 1).toDouble()).toInt()
                val target = arg(args, 0)
                while (i >= 0) {
                    if (Ops.strictEquals(a.items[i], target)) return num(i)
                    i--
                }
                num(-1)
            }
            "includes" -> {
                var from = integer(args, 1, 0.0)
                if (from < 0) from = Math.max(0.0, len + from)
                val target = arg(args, 0)
                for (i in from.toInt() until len) if (sameValueZero(a.items[i], target)) return RV.TRUE
                RV.FALSE
            }
            "at" -> {
                var i = integer(args, 0, 0.0)
                if (i < 0) i += len
                if (i >= 0 && i < len) a.items[i.toInt()] else RV.Undef
            }
            "fill" -> {
                val value = arg(args, 0)
                val from = relative(integer(args, 1, 0.0), len)
                val to = if (has(args, 2)) relative(integer(args, 2, 0.0), len) else len
                val out = ArrayList<RV>(a.items)
                for (i in from until to) out[i] = value
                machine.arrReplace(a, out)
                a
            }
            "flat" -> {
                val depth = integer(args, 0, 1.0)
                array(flatten(a.items, depth))
            }
            "find" -> {
                val f = arg(args, 0)
                for (i in 0 until len) {
                    if (i >= a.items.size) break
                    val item = a.items[i]
                    if (Ops.truthy(call(f, listOf(item, num(i), a)))) return item
                }
                RV.Undef
            }
            "findIndex" -> {
                val f = arg(args, 0)
                for (i in 0 until len) {
                    if (i >= a.items.size) break
                    if (Ops.truthy(call(f, listOf(a.items[i], num(i), a)))) return num(i)
                }
                num(-1)
            }
            "some" -> {
                val f = arg(args, 0)
                for (i in 0 until len) {
                    if (i >= a.items.size) break
                    if (Ops.truthy(call(f, listOf(a.items[i], num(i), a)))) return RV.TRUE
                }
                RV.FALSE
            }
            "every" -> {
                val f = arg(args, 0)
                for (i in 0 until len) {
                    if (i >= a.items.size) break
                    if (!Ops.truthy(call(f, listOf(a.items[i], num(i), a)))) return RV.FALSE
                }
                RV.TRUE
            }
            "filter" -> {
                val f = arg(args, 0)
                val out = ArrayList<RV>()
                for (i in 0 until len) {
                    if (i >= a.items.size) break
                    val item = a.items[i]
                    if (Ops.truthy(call(f, listOf(item, num(i), a)))) out.add(item)
                }
                array(out)
            }
            "map" -> {
                val f = arg(args, 0)
                val out = ArrayList<RV>()
                for (i in 0 until len) {
                    if (i >= a.items.size) break
                    out.add(call(f, listOf(a.items[i], num(i), a)))
                }
                array(out)
            }
            "forEach" -> {
                val f = arg(args, 0)
                for (i in 0 until len) {
                    if (i >= a.items.size) break
                    call(f, listOf(a.items[i], num(i), a))
                }
                RV.Undef
            }
            "flatMap" -> {
                val f = arg(args, 0)
                val out = ArrayList<RV>()
                for (i in 0 until len) {
                    if (i >= a.items.size) break
                    val r = call(f, listOf(a.items[i], num(i), a))
                    if (r is RV.Arr) out.addAll(r.items) else out.add(r)
                }
                array(out)
            }
            "reduce" -> {
                val f = arg(args, 0)
                var i = 0
                var acc: RV
                if (args.size >= 2) {
                    acc = args[1]
                } else {
                    if (len == 0) throw LibError("TypeError", "Reduce of empty array with no initial value")
                    acc = a.items[0]
                    i = 1
                }
                while (i < len) {
                    if (i >= a.items.size) break
                    acc = call(f, listOf(acc, a.items[i], num(i), a))
                    i++
                }
                acc
            }
            else -> error("no method Array.$name")
        }
    }

    private fun sameValueZero(a: RV, b: RV): Boolean =
        if (a is RV.Num && b is RV.Num && a.v.isNaN() && b.v.isNaN()) true else Ops.strictEquals(a, b)

    private fun splice(a: RV.Arr, args: List<RV>): RV {
        val len = a.items.size
        val start = relative(integer(args, 0, 0.0), len)
        val deleteCount = when {
            args.isEmpty() -> 0
            args.size == 1 -> len - start
            else -> clamp(integer(args, 1, 0.0), len - start)
        }
        val inserted = if (args.size > 2) args.subList(2, args.size) else emptyList()
        val removed = ArrayList(a.items.subList(start, start + deleteCount))
        val out = ArrayList<RV>(len - deleteCount + inserted.size)
        out.addAll(a.items.subList(0, start))
        out.addAll(inserted)
        out.addAll(a.items.subList(start + deleteCount, len))
        machine.arrReplace(a, out)
        return array(removed)
    }

    private fun flatten(items: List<RV>, depth: Double): List<RV> {
        val out = ArrayList<RV>()
        for (v in items) {
            if (v is RV.Arr && depth >= 1) out.addAll(flatten(v.items, depth - 1)) else out.add(v)
        }
        return out
    }

    /** A stable merge sort; the comparator is called through the program, so the sort shows its calls. */
    private fun sort(items: List<RV>, comparator: RV): List<RV> {
        val defined = items.filter { it !== RV.Undef }
        val undefinedCount = items.size - defined.size
        val compare: (RV, RV) -> Int = if (comparator === RV.Undef) {
            { x, y -> Ops.toStr(x).compareTo(Ops.toStr(y)) }
        } else {
            { x, y ->
                val r = Ops.toNumber(call(comparator, listOf(x, y)))
                if (r.isNaN()) 0 else if (r < 0) -1 else if (r > 0) 1 else 0
            }
        }
        val sorted = mergeSort(defined, compare)
        val out = ArrayList<RV>(sorted)
        repeat(undefinedCount) { out.add(RV.Undef) }
        return out
    }

    private fun mergeSort(list: List<RV>, compare: (RV, RV) -> Int): List<RV> {
        if (list.size <= 1) return list
        val mid = list.size / 2
        val left = mergeSort(list.subList(0, mid), compare)
        val right = mergeSort(list.subList(mid, list.size), compare)
        val out = ArrayList<RV>(list.size)
        var i = 0
        var j = 0
        while (i < left.size && j < right.size) {
            if (compare(left[i], right[j]) <= 0) out.add(left[i++]) else out.add(right[j++])
        }
        while (i < left.size) out.add(left[i++])
        while (j < right.size) out.add(right[j++])
        return out
    }

    // ---- Strings that make arrays ----

    fun split(s: String, args: List<RV>): RV {
        val limit = if (has(args, 1)) JsNumber.toUint32(Ops.toNumber(args[1])).toDouble() else 4294967295.0
        if (limit == 0.0) return array(emptyList())
        if (!has(args, 0)) return array(listOf(RV.Str(s)))
        val sep = Ops.toStr(args[0])
        val parts = ArrayList<RV>()
        if (sep.isEmpty()) {
            for (c in s) {
                parts.add(RV.Str(c.toString()))
                if (parts.size >= limit) break
            }
            return array(parts)
        }
        if (s.isEmpty()) return array(listOf(RV.Str("")))
        var from = 0
        while (true) {
            val at = s.indexOf(sep, from)
            if (at < 0) break
            parts.add(RV.Str(s.substring(from, at)))
            if (parts.size >= limit) return array(parts)
            from = at + sep.length
        }
        parts.add(RV.Str(s.substring(from)))
        return array(parts)
    }

    // ---- Array, Object ----

    fun arrayStatic(name: String, args: List<RV>): RV = when (name) {
        "isArray" -> RV.of(arg(args, 0) is RV.Arr)
        "from" -> {
            val source = arg(args, 0)
            val items: List<RV> = when (source) {
                is RV.Arr -> source.items
                is RV.Str -> {
                    val out = ArrayList<RV>()
                    var k = 0
                    while (k < source.s.length) {
                        val cp = source.s.codePointAt(k)
                        out.add(RV.Str(String(Character.toChars(cp))))
                        k += Character.charCount(cp)
                    }
                    out
                }
                is RV.Rec -> {
                    val n = JsNumber.toInteger(Ops.toNumber(source.props["length"] ?: RV.Undef))
                    val count = if (n.isNaN() || n < 0) 0 else Math.min(n, 100_000.0).toInt()
                    List(count) { i -> source.props[i.toString()] ?: RV.Undef }
                }
                RV.Null, RV.Undef -> throw LibError("TypeError", "${Ops.toStr(source)} is not iterable (cannot read property Symbol(Symbol.iterator))")
                else -> emptyList()
            }
            val f = arg(args, 1)
            if (f === RV.Undef) array(items) else array(items.mapIndexed { i, v -> call(f, listOf(v, num(i))) })
        }
        else -> error("no function Array.$name")
    }

    private fun ownKeys(v: RV): List<String> = when (v) {
        is RV.Rec -> v.keys()
        is RV.Arr -> v.items.indices.map { it.toString() }
        is RV.Str -> v.s.indices.map { it.toString() }
        is RV.Cls -> v.rt.staticValues.keys.toList()
        RV.Null, RV.Undef -> throw LibError("TypeError", "Cannot convert undefined or null to object")
        else -> emptyList()
    }

    private fun ownValue(v: RV, key: String): RV = when (v) {
        is RV.Rec -> v.props[key] ?: RV.Undef
        is RV.Arr -> v.items[key.toInt()]
        is RV.Str -> RV.Str(v.s[key.toInt()].toString())
        is RV.Cls -> v.rt.staticValues[key] ?: RV.Undef
        else -> RV.Undef
    }

    /** Whether `Object.assign` and friends changed their first argument. */
    fun objectStatic(name: String, args: List<RV>): RV = when (name) {
        "keys" -> array(ownKeys(arg(args, 0)).map { RV.Str(it) })
        "values" -> arg(args, 0).let { o -> array(ownKeys(o).map { ownValue(o, it) }) }
        "entries" -> arg(args, 0).let { o -> array(ownKeys(o).map { array(listOf(RV.Str(it), ownValue(o, it))) }) }
        "assign" -> {
            val target = arg(args, 0)
            if (target === RV.Null || target === RV.Undef) throw LibError("TypeError", "Cannot convert undefined or null to object")
            for (source in args.drop(1)) {
                if (source === RV.Null || source === RV.Undef) continue
                for (k in ownKeys(source)) {
                    val v = ownValue(source, k)
                    when (target) {
                        is RV.Rec -> machine.recSet(target, k, v)
                        is RV.Arr -> if (k.toIntOrNull()?.let { it in 0 until target.items.size } == true) machine.arrSet(target, k.toInt(), v)
                        else -> {}
                    }
                }
            }
            target
        }
        "fromEntries" -> {
            val r = machine.allocRec(null)
            val source = arg(args, 0)
            if (source is RV.Arr) {
                for (entry in source.items) {
                    if (entry !is RV.Arr) throw LibError("TypeError", "Iterator value ${Ops.toStr(entry)} is not an entry object")
                    r.props[Ops.toStr(entry.items.getOrElse(0) { RV.Undef })] = entry.items.getOrElse(1) { RV.Undef }
                }
            } else if (source === RV.Null || source === RV.Undef) {
                throw LibError("TypeError", "${Ops.toStr(source)} is not iterable")
            }
            machine.putRec(r)
            r
        }
        else -> error("no function Object.$name")
    }

    // ---- JSON ----

    fun stringify(args: List<RV>): RV {
        val value = arg(args, 0)
        val replacer = arg(args, 1)
        val space = arg(args, 2)
        val gap = when (space) {
            is RV.Num -> " ".repeat(Math.max(0, Math.min(10.0, JsNumber.toInteger(space.v)).toInt()))
            is RV.Str -> space.s.take(10)
            else -> ""
        }
        val allowed: Set<String>? = (replacer as? RV.Arr)?.items?.mapNotNull { if (it is RV.Str || it is RV.Num) Ops.toStr(it) else null }?.toSet()
        val fn = replacer.takeIf { it is RV.Fn }
        val out = StringBuilder()
        val stack = ArrayList<Pair<RV.Ref, String>>()
        val ok = write(out, "", value, gap, "", allowed, fn, stack, RV.Null)
        if (!ok) return RV.Undef
        return fit(out.toString())
    }

    /** Appends the JSON of [v]; false when there is nothing to write (undefined, a function). */
    private fun write(
        out: StringBuilder,
        key: String,
        raw: RV,
        gap: String,
        indent: String,
        allowed: Set<String>?,
        fn: RV?,
        stack: MutableList<Pair<RV.Ref, String>>,
        holder: RV,
    ): Boolean {
        var v = raw
        if (fn != null) v = call(fn, listOf(RV.Str(key), v))
        when (v) {
            RV.Null -> out.append("null")
            is RV.Bool -> out.append(if (v.b) "true" else "false")
            is RV.Num -> out.append(if (v.v.isNaN() || v.v.isInfinite()) "null" else JsNumber.toString(if (v.v == 0.0) 0.0 else v.v))
            is RV.Str -> quote(out, v.s)
            is RV.Fn, is RV.Cls, RV.Undef, RV.Unset, RV.Short -> return false
            is RV.Err -> out.append("{}")
            is RV.Ref -> {
                val at = stack.indexOfFirst { it.first === v }
                if (at >= 0) throw LibError("TypeError", circularMessage(stack, at, key, v))
                stack.add(v to key)
                val inner = indent + gap
                if (v is RV.Arr) {
                    if (v.items.isEmpty()) {
                        out.append("[]")
                    } else {
                        out.append('[')
                        for ((i, item) in v.items.withIndex()) {
                            if (i > 0) out.append(',')
                            if (gap.isNotEmpty()) out.append('\n').append(inner)
                            if (!write(out, i.toString(), item, gap, inner, allowed, fn, stack, v)) out.append("null")
                        }
                        if (gap.isNotEmpty()) out.append('\n').append(indent)
                        out.append(']')
                    }
                } else {
                    val rec = v as RV.Rec
                    var any = false
                    out.append('{')
                    for (k in rec.keys()) {
                        if (allowed != null && k !in allowed) continue
                        val mark = out.length
                        if (any) out.append(',')
                        if (gap.isNotEmpty()) out.append('\n').append(inner)
                        quote(out, k)
                        out.append(':')
                        if (gap.isNotEmpty()) out.append(' ')
                        if (write(out, k, rec.props[k]!!, gap, inner, allowed, fn, stack, rec)) {
                            any = true
                        } else {
                            out.setLength(mark)
                        }
                    }
                    if (any && gap.isNotEmpty()) out.append('\n').append(indent)
                    out.append('}')
                }
                stack.removeAt(stack.lastIndex)
            }
        }
        return true
    }

    private fun describeKey(k: String, parentIsArray: Boolean) = if (parentIsArray) "index $k" else "property '$k'"

    private fun ctorName(r: RV.Ref): String = when (r) {
        is RV.Arr -> "Array"
        is RV.Rec -> r.cls?.name ?: "Object"
        else -> "Object"
    }

    private fun circularMessage(stack: List<Pair<RV.Ref, String>>, at: Int, key: String, target: RV.Ref): String {
        val sb = StringBuilder("Converting circular structure to JSON\n    --> starting at object with constructor '${ctorName(stack[at].first)}'")
        val middle = stack.subList(at + 1, stack.size)
        for ((i, entry) in middle.withIndex()) {
            val parent = stack[at + i].first
            if (middle.size > 2 && i == 1) {
                sb.append("\n    |     ...")
                continue
            }
            if (middle.size > 2 && i in 1 until middle.size - 1) continue
            sb.append("\n    |     ${describeKey(entry.second, parent is RV.Arr)} -> object with constructor '${ctorName(entry.first)}'")
        }
        val last = stack.last().first
        sb.append("\n    --- ${describeKey(key, last is RV.Arr)} closes the circle")
        return sb.toString()
    }

    private fun quote(out: StringBuilder, s: String) {
        out.append('"')
        var i = 0
        while (i < s.length) {
            val c = s[i]
            when {
                c == '"' -> out.append("\\\"")
                c == '\\' -> out.append("\\\\")
                c == '\b' -> out.append("\\b")
                c == '\u000C' -> out.append("\\f")
                c == '\n' -> out.append("\\n")
                c == '\r' -> out.append("\\r")
                c == '\t' -> out.append("\\t")
                c < ' ' -> out.append("\\u").append(String.format("%04x", c.code))
                Character.isHighSurrogate(c) && i + 1 < s.length && Character.isLowSurrogate(s[i + 1]) -> {
                    out.append(c).append(s[i + 1])
                    i++
                }
                Character.isSurrogate(c) -> out.append("\\u").append(String.format("%04x", c.code))
                else -> out.append(c)
            }
            i++
        }
        out.append('"')
    }
}
