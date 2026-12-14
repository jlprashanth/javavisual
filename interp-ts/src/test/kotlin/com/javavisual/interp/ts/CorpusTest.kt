package com.javavisual.interp.ts

import com.javavisual.trace.Outcome
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import org.junit.Assert.fail
import org.junit.Test

/**
 * A corpus of TS2 programs (`corpus-ts2.txt`, `=== name` starts each one). Each is run by Node.js, checked by the TypeScript
 * compiler and run by the interpreter: output, the way it ended and the error message must be the same. Node is the authority;
 * no expected value is written down.
 */
class CorpusTest {
    private val runtime = TsRuntime()

    private fun corpus(name: String): Map<String, String> {
        val text = CorpusTest::class.java.getResourceAsStream("/$name")!!.readBytes().toString(Charsets.UTF_8)
        val out = LinkedHashMap<String, String>()
        var id: String? = null
        val body = StringBuilder()
        fun flush() {
            id?.let { out[it] = body.toString() }
            body.setLength(0)
        }
        for (line in text.lines()) {
            if (line.startsWith("=== ")) {
                flush()
                id = line.substring(4).trim()
            } else {
                body.append(line).append('\n')
            }
        }
        flush()
        return out
    }

    @Test
    fun theTs2CorpusRunsLikeNode() = runCorpus("corpus-ts2.txt")

    @Test
    fun theTs4CorpusRunsLikeNode() = runCorpus("corpus-ts4.txt")

    private fun runCorpus(file: String) {
        if (!NodeOracle.available) {
            println("SKIPPED: node or scripts/ts-tools/node_modules is missing; run `npm ci` in scripts/ts-tools")
            return
        }
        val programs = corpus(file)
        val answers = NodeOracle.ask(programs)
        val failures = ArrayList<String>()
        for ((id, source) in programs) {
            val real = answers.getValue(id)
            if (real.diagnostics.isNotEmpty()) {
                failures.add("$id: tsc rejects it: ${real.diagnostics.take(2)}")
                continue
            }
            when (val result = runtime.run(RunRequest(source))) {
                is RunResult.Rejected -> failures.add("$id: rejected ${result.diagnostics.map { it.code + " L" + it.span.startLine + " " + (it.feature ?: it.message) }}")
                is RunResult.Ran -> {
                    val ours = result.trace.outcome as? Outcome.Uncaught
                    if (result.trace.stdout != real.stdout) {
                        failures.add("$id: output differs\n  Node: ${real.stdout.escape()}\n  ours: ${result.trace.stdout.escape()}")
                    } else if (ours?.typeName != real.errorName || (ours != null && ours.message != real.errorMessage)) {
                        failures.add("$id: Node ended with ${real.errorName}: ${real.errorMessage}, we with ${ours?.typeName}: ${ours?.message}")
                    } else if (result.trace.outcome is Outcome.LimitHit) {
                        failures.add("$id: hit a limit ${result.trace.outcome}")
                    }
                }
            }
        }
        if (failures.isNotEmpty()) fail(failures.joinToString("\n", prefix = "${failures.size} of ${programs.size} differ:\n"))
    }

    private fun String.escape() = replace("\n", "\\n")
}
