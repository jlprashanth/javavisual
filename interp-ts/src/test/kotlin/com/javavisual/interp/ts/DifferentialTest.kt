package com.javavisual.interp.ts

import com.javavisual.trace.Outcome
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.Random

/**
 * Programs made by a seeded generator, run by the interpreter and by real Node.js; the compiler must find them clean.
 * The oracle is the only authority: no expected value is written here.
 */
class DifferentialTest {
    private val runtime = TsRuntime()

    private fun compare(programs: Map<String, String>) {
        if (!NodeOracle.available) {
            println("SKIPPED: node or scripts/ts-tools/node_modules is missing; run `npm ci` in scripts/ts-tools")
            return
        }
        val answers = NodeOracle.ask(programs)
        val failures = ArrayList<String>()
        for ((id, source) in programs) {
            val real = answers.getValue(id)
            if (real.diagnostics.isNotEmpty()) {
                failures.add("$id: tsc rejects it: ${real.diagnostics.take(2)}\n$source")
                continue
            }
            when (val result = runtime.run(RunRequest(source))) {
                is RunResult.Rejected -> failures.add("$id: rejected ${result.diagnostics.map { it.code + " " + it.message }}\n$source")
                is RunResult.Ran -> {
                    val outcome = result.trace.outcome
                    val ours = (outcome as? Outcome.Uncaught)
                    if (result.trace.stdout != real.stdout) failures.add("$id: Node printed ${real.stdout.escape()}, we printed ${result.trace.stdout.escape()}\n$source")
                    else if (ours?.typeName != real.errorName || (ours != null && ours.message != real.errorMessage)) {
                        failures.add("$id: Node ended with ${real.errorName}: ${real.errorMessage}, we with ${ours?.typeName}: ${ours?.message}\n$source")
                    }
                }
            }
        }
        if (failures.isNotEmpty()) fail(failures.take(12).joinToString("\n---\n", prefix = "${failures.size} of ${programs.size} differ:\n"))
    }

    private fun String.escape() = replace("\n", "\\n")

    /** Numbers printed by `console.log` and `String()`: the shortest digits, exponents, -0. */
    @Test
    fun numberFormattingMatchesNode() {
        val r = Random(System.getenv("JV_FUZZ_SEED")?.toLong() ?: 20260101L)
        val programs = LinkedHashMap<String, String>()
        for (batch in 0 until (System.getenv("JV_FUZZ_COUNT")?.toInt()?.div(12) ?: 12)) {
            val lines = StringBuilder()
            for (i in 0 until 40) {
                val a = randomNumber(r)
                val b = randomNumber(r)
                when (r.nextInt(5)) {
                    0 -> lines.append("console.log($a);\n")
                    1 -> lines.append("console.log($a * $b, $a / $b, $a + $b, $a - $b);\n")
                    2 -> lines.append("console.log(String($a), ($a).toFixed(${r.nextInt(8)}), ($a).toString(${2 + r.nextInt(35)}));\n")
                    3 -> lines.append("console.log($a % $b, ($a) ** ${r.nextInt(3)}, Math.round($a), Math.floor($a), Math.trunc($b));\n")
                    else -> lines.append("console.log(Number(\"$a\"), parseFloat(\"$a\"), parseInt(\"$a\"), parseInt(\"$a\", ${2 + r.nextInt(35)}));\n")
                }
            }
            programs["numbers-$batch"] = lines.toString()
        }
        compare(programs)
    }

    private fun randomNumber(r: Random): String = when (r.nextInt(8)) {
        0 -> r.nextInt(2000).toString()
        1 -> "-" + r.nextInt(2000)
        2 -> String.format("%.${1 + r.nextInt(6)}f", r.nextDouble() * 1000).trimEnd('0').trimEnd('.').ifEmpty { "0" }
        3 -> "${r.nextInt(100)}.${r.nextInt(1000)}e${r.nextInt(40) - 20}"
        4 -> (r.nextInt(9) + 1).toString() + "e" + (r.nextInt(60) - 30)
        5 -> (r.nextLong() % 1_000_000_000_000L).toString()
        6 -> "0.${r.nextInt(100)}"
        else -> "${r.nextInt(10)}.${r.nextInt(100)}"
    }

    /** Statements over number, string and any variables: operators, conversions, control flow. */
    @Test
    fun generatedProgramsMatchNode() {
        val r = Random(System.getenv("JV_FUZZ_SEED")?.toLong() ?: 7L)
        val programs = LinkedHashMap<String, String>()
        for (n in 0 until (System.getenv("JV_FUZZ_COUNT")?.toInt() ?: 150)) programs["gen-$n"] = generate(r)
        compare(programs)
    }

    private val anyValues = listOf("0", "1", "-1", "\"\"", "\"0\"", "\"1\"", "\"abc\"", "true", "false", "null", "undefined", "NaN", "2.5", "\" 7 \"")
    private val numVars = listOf("a", "b", "c")
    private val strVars = listOf("s", "t")
    private val anyVars = listOf("p", "q")

    private fun strLiteral(r: Random): String = listOf("\"x\"", "\"hello\"", "\"\"", "\"a b\"", "\" 42 \"")[r.nextInt(5)]

    private fun numExpr(r: Random, depth: Int): String {
        if (depth <= 0 || r.nextInt(4) == 0) return if (r.nextBoolean()) numVars[r.nextInt(3)] else (r.nextInt(21) - 10).toString().let { if (it.startsWith("-")) "($it)" else it }
        val l = numExpr(r, depth - 1)
        val rr = numExpr(r, depth - 1)
        return when (r.nextInt(12)) {
            0 -> "($l + $rr)"
            1 -> "($l - $rr)"
            2 -> "($l * $rr)"
            3 -> "($l / $rr)"
            4 -> "($l % $rr)"
            5 -> "($l & $rr)"
            6 -> "($l | $rr)"
            7 -> "($l << ($rr & 31))"
            8 -> "($l >>> ($rr & 31))"
            9 -> "(${boolExpr(r, depth - 1)} ? $l : $rr)"
            10 -> "Math.max($l, $rr)"
            else -> "(-$l)"
        }
    }

    private fun strExpr(r: Random, depth: Int): String {
        if (depth <= 0 || r.nextInt(4) == 0) return if (r.nextBoolean()) strVars[r.nextInt(2)] else listOf("\"x\"", "\"hello\"", "\"\"", "\"a b\"")[r.nextInt(4)]
        val l = strExpr(r, depth - 1)
        return when (r.nextInt(10)) {
            0 -> "($l + ${strExpr(r, depth - 1)})"
            1 -> "($l + ${numExpr(r, depth - 1)})"
            2 -> "$l.toUpperCase()"
            3 -> "$l.slice(${r.nextInt(5) - 2}, ${r.nextInt(7) - 2})"
            4 -> "$l.substring(${r.nextInt(5)}, ${r.nextInt(5)})"
            5 -> "$l.padStart(${r.nextInt(8)}, \"-\")"
            6 -> "$l.repeat(${r.nextInt(3)})"
            7 -> "$l.charAt(${r.nextInt(5)})"
            8 -> "`[\${${numExpr(r, depth - 1)}}:\${$l}]`"
            else -> "$l.trim()"
        }
    }

    private fun boolExpr(r: Random, depth: Int): String {
        if (depth <= 0) return listOf("true", "false")[r.nextInt(2)]
        return when (r.nextInt(10)) {
            0 -> "(${numExpr(r, depth - 1)} < ${numExpr(r, depth - 1)})"
            1 -> "(${numVars[r.nextInt(3)]} === ${numExpr(r, depth - 1)})"
            2 -> "(${strExpr(r, depth - 1)} < ${strExpr(r, depth - 1)})"
            3 -> "(${strVars[r.nextInt(2)]} !== ${strExpr(r, depth - 1)})"
            4 -> "(${anyVars[r.nextInt(2)]} == ${anyVars[r.nextInt(2)]})"
            5 -> "(${anyVars[r.nextInt(2)]} === ${anyVars[r.nextInt(2)]})"
            6 -> "(${boolExpr(r, depth - 1)} && ${boolExpr(r, depth - 1)})"
            7 -> "(${boolExpr(r, depth - 1)} || ${boolExpr(r, depth - 1)})"
            8 -> "(!${boolExpr(r, depth - 1)})"
            else -> "(${strExpr(r, depth - 1)}.includes(${strExpr(r, 0)}))"
        }
    }

    private fun generate(r: Random): String {
        val sb = StringBuilder()
        sb.append("let a: number = ${r.nextInt(41) - 20};\nlet b: number = ${r.nextInt(7)};\nlet c: number = ${(r.nextDouble() * 10).toInt()}.5;\n")
        sb.append("let s: string = ${strLiteral(r)};\nlet t: string = ${strLiteral(r)};\n")
        sb.append("let p: any = ${anyValues[r.nextInt(anyValues.size)]};\nlet q: any = ${anyValues[r.nextInt(anyValues.size)]};\n")
        repeat(10) {
            when (r.nextInt(8)) {
                0 -> sb.append("console.log(${numExpr(r, 3)});\n")
                1 -> sb.append("console.log(${strExpr(r, 3)});\n")
                2 -> sb.append("console.log(${boolExpr(r, 3)});\n")
                3 -> sb.append("a = ${numExpr(r, 2)};\n")
                4 -> sb.append("if (${boolExpr(r, 2)}) { console.log(\"yes\", ${numExpr(r, 1)}); } else { s = ${strExpr(r, 2)}; }\n")
                5 -> sb.append("for (let i: number = 0; i < ${r.nextInt(4)}; i++) { b += i; if (b > ${r.nextInt(9)}) { break; } console.log(i, b); }\n")
                6 -> sb.append("console.log(p ${listOf("+", "||", "&&", "??")[r.nextInt(4)]} q, typeof p, !p, p == null);\n")
                else -> sb.append("switch (${numExpr(r, 1)} % 3) { case 0: console.log(\"zero\"); case 1: console.log(\"one\"); break; default: console.log(\"other\"); }\n")
            }
        }
        sb.append("console.log(a, b, c, s, t, p, q);\n")
        return sb.toString()
    }
}

/**
 * Math functions on random inputs. Every one must agree with Node to the last digit. (`pow` is the exception: V8 and the JDK differ in the
 * last digit on about 4 in 100 inexact results; `PowTest` below covers the cases lessons use.)
 */
class MathDifferentialTest {
    private val exact = listOf("abs", "ceil", "floor", "trunc", "round", "sign", "sqrt", "fround", "clz32")
    private val approximate = listOf(
        "acos", "acosh", "asin", "asinh", "atan", "atanh", "cbrt", "cos", "cosh", "exp", "expm1", "log", "log10", "log1p", "log2", "sin", "sinh", "tan", "tanh",
    )

    private fun inputs(r: Random): List<String> = List(60) {
        when (r.nextInt(5)) {
            0 -> (r.nextInt(2001) - 1000).toString()
            1 -> String.format("%.4f", r.nextDouble() * 4 - 2)
            2 -> String.format("%.3f", r.nextDouble() * 1000)
            3 -> "${r.nextInt(9) + 1}.${r.nextInt(100)}e${r.nextInt(30) - 15}"
            else -> "(-${r.nextInt(100)}.${r.nextInt(10)})"
        }
    }

    @Test
    fun mathFunctionsMatchNode() {
        if (!NodeOracle.available) return
        val r = Random(99)
        val args = inputs(r)
        val programs = (exact + approximate).associateWith { f -> args.joinToString("\n") { "console.log(Math.$f($it));" } + "\n" } +
            mapOf(
                "pow2" to args.joinToString("\n") { "console.log(Math.pow($it, 2), ($it) ** 2, Math.pow($it, 0.5), Math.pow($it, 0), Math.pow(2, 10), Math.pow(10, -2));" } + "\n",
                "powInts" to (2..12).flatMap { b -> (0..16).filter { e -> Math.pow(b.toDouble(), e.toDouble()) < 9007199254740992.0 }.map { e -> "console.log(Math.pow($b, $e), $b ** $e, (-$b) ** $e);" } }.joinToString("\n") + "\n",
                "hypot" to args.chunked(2).joinToString("\n") { "console.log(Math.hypot(${it.joinToString()}));" } + "\n",
                "atan2" to args.chunked(2).joinToString("\n") { "console.log(Math.atan2(${it.joinToString()}));" } + "\n",
            )
        val answers = NodeOracle.ask(programs)
        val failures = ArrayList<String>()
        val rates = StringBuilder()
        for ((name, source) in programs) {
            val real = answers.getValue(name)
            val ours = (TsRuntime().run(RunRequest(source)) as? RunResult.Ran)?.trace?.stdout
            if (ours == null) { failures.add("$name: rejected"); continue }
            val a = real.stdout.lines()
            val b = ours.lines()
            val bad = a.indices.count { a[it] != b.getOrNull(it) }
            rates.append("$name=$bad/${a.size - 1} ")
            if (name in exact && bad > 0) failures.add("$name differs from Node on $bad of ${a.size - 1} inputs, first: ${a.indices.first { a[it] != b.getOrNull(it) }.let { "node ${a[it]} ours ${b.getOrNull(it)}" }}")
            if (name !in exact && bad > 0) failures.add("$name differs from Node on $bad of ${a.size - 1} inputs, first: ${a.indices.first { a[it] != b.getOrNull(it) }.let { "input ${args[it]}: node ${a[it]} ours ${b.getOrNull(it)}" }}")
        }
        println("Math differences (inputs differing in the last digit): $rates")
        if (failures.isNotEmpty()) fail(failures.joinToString("\n"))
    }
}
