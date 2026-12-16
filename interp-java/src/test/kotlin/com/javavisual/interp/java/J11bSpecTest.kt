package com.javavisual.interp.java

import com.javavisual.trace.Outcome
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The programs of `docs/curriculum/stage-11.md` for Days 142 to 148 (streams, collectors, `Optional`) run here with the step counts P11 counted without an interpreter. The markdown is
 * the test data: nothing is retyped. A Watch segment gives `(N steps)` and an `Output:` block, a Predict item `N steps` and its
 * `Answer:`, a Trace `(R rows, N steps)`.
 */
class J11bSpecTest {
    private class Program(val id: String, val source: String, val steps: Int, val output: String?, val crash: String? = null)

    private fun stage11(): List<Program> {
        val docs = CatalogParser.catalogDir.parentFile
        val lines = File(docs, "curriculum/stage-11.md").readLines()
        val out = ArrayList<Program>()
        var day = 0
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            Regex("""^### Day (\d+) ·""").find(line)?.let { day = it.groupValues[1].toInt() }
            if (day in FIRST_DAY..LAST_DAY) {
                val watch = Regex("""^Watch \d+ · `(w\d)` · .* \((\d+) steps(?:; `ends`: `crash:(\w+)`)?\)""").find(line)
                val predict = Regex("""^`(p\d)` · .*; (\d+) steps\.""").find(line)
                val trace = Regex("""^`(t\d)` · .* \((\d+) rows, (\d+) steps\)""").find(line)
                val found = watch?.let { it.groupValues[1] to it.groupValues[2].toInt() }
                    ?: predict?.let { it.groupValues[1] to it.groupValues[2].toInt() }
                    ?: trace?.let { it.groupValues[1] to it.groupValues[3].toInt() }
                if (found != null) {
                    var j = i + 1
                    while (!lines[j].startsWith("```java")) j++
                    val start = ++j
                    while (!lines[j].startsWith("```")) j++
                    val source = lines.subList(start, j).joinToString("\n") + "\n"
                    var output: String? = null
                    // The text of `Output:` (Watch) or `Answer:` (Predict) follows, before the next heading.
                    var k = j + 1
                    while (k < lines.size && !lines[k].startsWith("Watch ") && !lines[k].startsWith("`") && !lines[k].startsWith("###")) {
                        if (lines[k] == "Output:") {
                            var m = k + 1
                            while (!lines[m].startsWith("```text")) m++
                            val from = ++m
                            while (!lines[m].startsWith("```")) m++
                            output = lines.subList(from, m).joinToString("\n") + "\n"
                            break
                        }
                        k++
                    }
                    out.add(Program("Day $day ${found.first}", source, found.second, output, watch?.groupValues?.get(3)?.ifEmpty { null }))
                    i = j
                }
            }
            i++
        }
        return out
    }

    @Test
    fun theProgramsOfDays142To148RunAsTheSpecificationCounted() {
        val runtime = JavaRuntime()
        val programs = stage11()
        assertEquals("seven days of 3 Watch, 2 Predict and 1 Trace program", 42, programs.size)
        val failures = ArrayList<String>()
        for (p in programs) {
            when (val result = runtime.run(RunRequest(p.source))) {
                is RunResult.Rejected -> failures.add("${p.id}: rejected: ${result.diagnostics.joinToString { it.message + " @" + it.span.startLine }}")
                is RunResult.Ran -> {
                    val trace = result.trace
                    if (trace.steps.size != p.steps) failures.add("${p.id}: ${trace.steps.size} steps, the specification counted ${p.steps}")
                    if (p.output != null && trace.stdout != p.output) failures.add("${p.id}: printed ${trace.stdout.trim()}, the specification says ${p.output.trim()}")
                    val ended = trace.outcome
                    if (p.crash == null && ended != Outcome.Normal) failures.add("${p.id}: ended $ended")
                    if (p.crash != null && !(ended is Outcome.Uncaught && ended.typeName == p.crash)) failures.add("${p.id}: ended $ended, the specification says it crashes with ${p.crash}")
                }
            }
        }
        assertEquals(failures.joinToString("\n"), 0, failures.size)
    }

    private companion object {
        const val FIRST_DAY = 142
        const val LAST_DAY = 148
    }
}
