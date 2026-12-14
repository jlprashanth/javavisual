package com.javavisual.interp.ts

import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * TS6: a field written by name and then overwritten by a later spread with the same required field is an error in tsc
 * (TS2783). T9's lessons found that the checker accepted it. Where tsc is installed the codes and lines are compared with it.
 */
class Ts6SpreadTest {
    private fun codes(source: String): List<Pair<String, Int>> = when (val r = TsRuntime().run(RunRequest(source))) {
        is RunResult.Ran -> emptyList()
        is RunResult.Rejected -> r.diagnostics.map { it.code to it.span.startLine }
    }

    private val programs = mapOf(
        "overwritten" to ("interface P { name: string; age: number }\nconst p: P = { name: \"a\", age: 1 };\nconst q = { age: 1, ...p };\nconsole.log(q);\n" to listOf("TS2783" to 3)),
        "spreadFirst" to ("interface P { name: string; age: number }\nconst p: P = { name: \"a\", age: 1 };\nconst q = { ...p, age: 2 };\nconsole.log(q);\n" to emptyList()),
        "optionalField" to ("const s: { age?: number; z: number } = { z: 2 };\nconst u = { age: 1, ...s };\nconsole.log(u);\n" to emptyList()),
        "anyIsFine" to ("const o: any = {};\nconst v = { age: 1, ...o };\nconsole.log(v);\n" to emptyList()),
        "otherField" to ("const p = { name: \"a\" };\nconst q = { age: 1, ...p };\nconsole.log(q);\n" to emptyList()),
    )

    @Test
    fun aSpreadThatOverwritesAnEarlierFieldIsReportedAsTscDoesAndNothingElseIs() {
        for ((name, pair) in programs) assertEquals(name, pair.second, codes(pair.first))
    }

    @Test
    fun tscAgreesOnEveryProgram() {
        assumeTrue("Node.js and TypeScript are not installed", NodeOracle.available)
        val answers = NodeOracle.ask(programs.mapValues { it.value.first })
        for ((name, pair) in programs) {
            val tsc = answers.getValue(name).diagnostics.map { "TS${it.code}" to it.line }
            assertEquals(name, pair.second, tsc)
        }
        assertTrue(true)
    }
}
