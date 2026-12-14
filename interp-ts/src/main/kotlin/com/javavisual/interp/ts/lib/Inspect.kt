package com.javavisual.interp.ts.lib

import com.javavisual.interp.ts.eval.JsNumber
import com.javavisual.interp.ts.eval.Ops
import com.javavisual.interp.ts.eval.RV
import com.javavisual.interp.ts.eval.UnsupportedAtRun
import com.javavisual.interp.ts.feature.Features
import com.javavisual.trace.PromiseState
import com.javavisual.trace.Span
import java.util.IdentityHashMap

/**
 * Node's `util.inspect`, as `console.log` uses it (depth 2, line width 80, `compact: 3`), for the values the interpreter has:
 * primitives, arrays, objects, instances of classes of the program, functions and classes. A port of the way Node lays the text out,
 * line breaks and the grouping of long arrays included, so that the output equals Node's.
 */
internal object Inspect {
    private const val MAX_ARRAY_LENGTH = 100
    private const val MAX_STRING_LENGTH = 10_000
    private const val MIN_LINE_WIDTH = 16

    private class Ctx(val depth: Int, val breakLength: Int, val compact: Int, val grouping: Boolean) {
        val seen = ArrayList<RV.Ref>()
        var circular: IdentityHashMap<RV.Ref, Int>? = null
        var indentationLvl = 0
        var currentDepth = 0
    }

    /** As `console.log` writes an object. */
    fun inspect(v: RV, depth: Int = 2): String = formatValue(Ctx(depth, 80, 3, true), v, 0)

    /** One line, for the narration: the same text without the line breaks and grouping. */
    /** A value as the panel and the narration show it. An error inside it cannot be printed (Node adds its stack), so it is named. */
    fun short(v: RV): String = try {
        formatValue(Ctx(2, Int.MAX_VALUE / 2, Int.MAX_VALUE / 8, false), v, 0)
    } catch (u: UnsupportedAtRun) {
        if (v is RV.Prom) "Promise#${v.id.n}" else "object"
    }

    private fun formatValue(ctx: Ctx, v: RV, recurseTimes: Int): String = when (v) {
        is RV.Ref -> {
            if (ctx.seen.any { it === v }) {
                val map = ctx.circular ?: IdentityHashMap<RV.Ref, Int>().also { ctx.circular = it }
                val index = map[v] ?: (map.size + 1).also { map[v] = it }
                "[Circular *$index]"
            } else {
                formatRaw(ctx, v, recurseTimes)
            }
        }
        is RV.Str -> formatString(ctx, v.s)
        is RV.Num -> if (v.v == 0.0 && 1.0 / v.v < 0) "-0" else JsNumber.toString(v.v)
        else -> Ops.toStr(v)
    }

    private fun formatString(ctx: Ctx, s: String): String {
        var text = s
        var trailer = ""
        if (text.length > MAX_STRING_LENGTH) {
            val remaining = text.length - MAX_STRING_LENGTH
            text = text.substring(0, MAX_STRING_LENGTH)
            trailer = "... $remaining more character${if (remaining > 1) "s" else ""}"
        }
        if (text.length > MIN_LINE_WIDTH && text.length > ctx.breakLength - ctx.indentationLvl - 4) {
            val parts = ArrayList<String>()
            var from = 0
            for (i in text.indices) {
                if (text[i] == '\n') {
                    parts.add(text.substring(from, i + 1))
                    from = i + 1
                }
            }
            if (from < text.length) parts.add(text.substring(from))
            if (parts.size > 1) return parts.joinToString(" +\n" + " ".repeat(ctx.indentationLvl + 2)) { Ops.inspectString(it) } + trailer
        }
        return Ops.inspectString(text) + trailer
    }

    private val KEY = Regex("^[a-zA-Z_][a-zA-Z_0-9]*$")

    private fun formatKey(key: String): String = if (KEY.matches(key)) key else Ops.inspectString(key)

    private fun formatRaw(ctx: Ctx, v: RV.Ref, recurseTimesIn: Int): String {
        var recurseTimes = recurseTimesIn
        var base = ""
        var braces: Array<String>
        var isArray = false
        val keys: List<String>
        when (v) {
            is RV.Arr -> {
                isArray = true
                keys = emptyList()
                if (v.items.isEmpty()) return "[]"
                braces = arrayOf("[", "]")
            }
            is RV.Rec -> {
                keys = v.keys()
                val prefix = if (v.cls != null) v.cls.name + " " else ""
                if (keys.isEmpty()) return "$prefix{}"
                braces = arrayOf("$prefix{", "}")
            }
            is RV.Fn -> {
                keys = emptyList()
                base = if (v.name.isEmpty()) "[Function (anonymous)]" else "[Function: ${v.name}]"
                return base
            }
            is RV.Cls -> {
                keys = v.rt.staticValues.keys.toList()
                val extends = v.rt.parent?.let { " extends ${it.name}" } ?: ""
                base = "[class ${v.rt.name.ifEmpty { "(anonymous)" }}$extends]"
                if (keys.isEmpty()) return base
                braces = arrayOf("{", "}")
            }
            is RV.Err -> throw UnsupportedAtRun(Features.PRINT_ERROR, Span(1, 1, 1, 1))
            is RV.Prom -> {
                keys = emptyList()
                braces = arrayOf("Promise {", "}")
            }
            is RV.Native -> {
                keys = emptyList()
                return if (v.name.isEmpty()) "[Function (anonymous)]" else "[Function: ${v.name}]"
            }
            is RV.Timer -> throw UnsupportedAtRun("printing a timer", Span(1, 1, 1, 1))
        }
        if (recurseTimes > ctx.depth) {
            return when (v) {
                is RV.Arr -> "[Array]"
                is RV.Rec -> "[${v.cls?.name ?: "Object"}]"
                else -> "[Object]"
            }
        }
        recurseTimes += 1
        ctx.seen.add(v)
        ctx.currentDepth = recurseTimes
        val output = ArrayList<String>()
        if (v is RV.Arr) {
            val length = minOf(MAX_ARRAY_LENGTH, v.items.size)
            for (i in 0 until length) {
                ctx.indentationLvl += 2
                output.add(formatValue(ctx, v.items[i], recurseTimes))
                ctx.indentationLvl -= 2
            }
            val remaining = v.items.size - length
            if (remaining > 0) output.add("... $remaining more item${if (remaining > 1) "s" else ""}")
        } else if (v is RV.Prom) {
            ctx.indentationLvl += 2
            output.add(
                when (v.state) {
                    PromiseState.PENDING -> "<pending>"
                    PromiseState.FULFILLED -> formatValue(ctx, v.result, recurseTimes)
                    PromiseState.REJECTED -> "<rejected> " + formatValue(ctx, v.result, recurseTimes)
                },
            )
            ctx.indentationLvl -= 2
        } else {
            for (k in keys) {
                val value = when (v) {
                    is RV.Rec -> v.props[k]!!
                    is RV.Cls -> v.rt.staticValues[k]!!
                    else -> RV.Undef
                }
                ctx.indentationLvl += 2
                val text = formatValue(ctx, value, recurseTimes)
                ctx.indentationLvl -= 2
                output.add("${formatKey(k)}: $text")
            }
        }
        ctx.seen.removeAt(ctx.seen.lastIndex)
        val index = ctx.circular?.get(v)
        if (index != null) {
            val reference = "<ref *$index>"
            base = if (base.isEmpty()) reference else "$reference $base"
        }
        return reduceToSingleString(ctx, output, base, braces, isArray, recurseTimes, v)
    }

    private fun isBelowBreakLength(ctx: Ctx, output: List<String>, start: Int, base: String): Boolean {
        var total = output.size.toLong() + start
        if (total + output.size > ctx.breakLength) return false
        for (s in output) {
            total += s.length
            if (total > ctx.breakLength) return false
        }
        return base.isEmpty() || '\n' !in base
    }

    private fun reduceToSingleString(
        ctx: Ctx,
        outputIn: List<String>,
        base: String,
        braces: Array<String>,
        isArray: Boolean,
        recurseTimes: Int,
        value: RV.Ref,
    ): String {
        var output = outputIn
        val entries = output.size
        if (isArray && entries > 6 && ctx.grouping) output = groupArrayElements(ctx, output, value as RV.Arr)
        if (ctx.currentDepth - recurseTimes < ctx.compact && entries == output.size) {
            val start = output.size + ctx.indentationLvl + braces[0].length + base.length + 10
            if (isBelowBreakLength(ctx, output, start, base)) {
                val joined = output.joinToString(", ")
                if ('\n' !in joined) {
                    return (if (base.isNotEmpty()) "$base " else "") + braces[0] + " " + joined + " " + braces[1]
                }
            }
        }
        val indentation = "\n" + " ".repeat(ctx.indentationLvl)
        return (if (base.isNotEmpty()) "$base " else "") + braces[0] + indentation + "  " + output.joinToString(",$indentation  ") + indentation + braces[1]
    }

    private fun groupArrayElements(ctx: Ctx, output: List<String>, value: RV.Arr): List<String> {
        var totalLength = 0
        var maxLength = 0
        var outputLength = output.size
        if (MAX_ARRAY_LENGTH < value.items.size) outputLength--
        val separatorSpace = 2
        val dataLen = IntArray(outputLength)
        for (i in 0 until outputLength) {
            val len = output[i].length
            dataLen[i] = len
            totalLength += len + separatorSpace
            if (maxLength < len) maxLength = len
        }
        val actualMax = maxLength + separatorSpace
        if (actualMax * 3 + ctx.indentationLvl < ctx.breakLength && (totalLength.toDouble() / actualMax > 5 || maxLength <= 6)) {
            val approxCharHeights = 2.5
            val averageBias = Math.sqrt(actualMax - totalLength.toDouble() / output.size)
            val biasedMax = Math.max(actualMax - 3 - averageBias, 1.0)
            val columns = minOf(
                Math.round(Math.sqrt(approxCharHeights * biasedMax * outputLength) / biasedMax).toInt(),
                Math.floor((ctx.breakLength - ctx.indentationLvl).toDouble() / actualMax).toInt(),
                ctx.compact * 4,
                15,
            )
            if (columns <= 1) return output
            val tmp = ArrayList<String>()
            val maxLineLength = ArrayList<Int>()
            for (i in 0 until columns) {
                var lineLength = 0
                var j = i
                while (j < outputLength) {
                    if (dataLen[j] > lineLength) lineLength = dataLen[j]
                    j += columns
                }
                maxLineLength.add(lineLength + separatorSpace)
            }
            var padStart = true
            for (i in 0 until output.size) {
                val item = value.items.getOrNull(i)
                if (item !is RV.Num) {
                    padStart = false
                    break
                }
            }
            var i = 0
            while (i < outputLength) {
                val max = minOf(i + columns, outputLength)
                val sb = StringBuilder()
                var j = i
                while (j < max - 1) {
                    val cell = output[j] + ", "
                    val width = maxLineLength[j - i]
                    if (padStart) sb.append(cell.padStart(width)) else sb.append(cell.padEnd(width))
                    j++
                }
                if (padStart) {
                    sb.append(output[j].padStart(maxLineLength[j - i] - separatorSpace))
                } else {
                    sb.append(output[j])
                }
                tmp.add(sb.toString())
                i += columns
            }
            if (MAX_ARRAY_LENGTH < value.items.size) tmp.add(output[outputLength])
            return tmp
        }
        return output
    }
}
