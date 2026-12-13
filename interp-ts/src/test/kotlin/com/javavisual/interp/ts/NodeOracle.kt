package com.javavisual.interp.ts

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.util.concurrent.TimeUnit

/** What the real TypeScript compiler said about one line. */
data class TscDiagnostic(val code: Int, val line: Int, val col: Int, val message: String)

/** What real Node.js and the real TypeScript compiler did with one program. */
class OracleAnswer(
    val id: String,
    val diagnostics: List<TscDiagnostic>,
    val stdout: String,
    val errorName: String?,
    val errorMessage: String?,
    val timedOut: Boolean,
)

/**
 * The second opinion (ARCHITECTURE section 15.2): Node.js 22 runs the program, TypeScript 5.9 checks it.
 * `scripts/ts-tools` holds the two tools (`npm ci` there). Without them [available] is false and the
 * differential tests say so and stop; the recorded catalog still runs.
 */
object NodeOracle {
    private val toolsDir: File by lazy {
        File(System.getProperty("javavisual.tsTools") ?: error("System property javavisual.tsTools is not set"))
    }

    val available: Boolean by lazy {
        File(toolsDir, "node_modules/typescript").isDirectory && try {
            val p = ProcessBuilder("node", "--version").redirectErrorStream(true).start()
            p.inputStream.readBytes()
            p.waitFor(30, TimeUnit.SECONDS) && p.exitValue() == 0
        } catch (e: Exception) {
            false
        }
    }

    private val cache = HashMap<String, OracleAnswer>()

    /** Asks the tools about many programs at once (starting Node and loading TypeScript costs seconds). */
    fun ask(programs: Map<String, String>, maxMs: Int = 4000): Map<String, OracleAnswer> {
        val todo = programs.filter { (id, source) -> cache["$id\u0000$source"] == null }
        if (todo.isNotEmpty()) {
            val input = JsonArray(
                todo.map { (id, source) ->
                    JsonObject(mapOf("id" to JsonPrimitive(id), "source" to JsonPrimitive(source), "maxMs" to JsonPrimitive(maxMs)))
                },
            ).toString()
            val process = ProcessBuilder("node", File(toolsDir, "oracle.mjs").path).directory(toolsDir).redirectErrorStream(false).start()
            val err = Thread { process.errorStream.readBytes() }.also { it.start() }
            process.outputStream.use { it.write(input.toByteArray(Charsets.UTF_8)) }
            val text = process.inputStream.readBytes().toString(Charsets.UTF_8)
            if (!process.waitFor(300, TimeUnit.SECONDS) || process.exitValue() != 0) error("The oracle failed: $text")
            err.join()
            for (item in Json.parseToJsonElement(text).jsonArray) {
                val o = item.jsonObject
                val id = o["id"]!!.jsonPrimitive.content
                val error = o["error"]
                val answer = OracleAnswer(
                    id = id,
                    diagnostics = o["diagnostics"]!!.jsonArray.map {
                        val d = it.jsonObject
                        TscDiagnostic(d["code"]!!.jsonPrimitive.int, d["line"]!!.jsonPrimitive.int, d["col"]!!.jsonPrimitive.int, d["message"]!!.jsonPrimitive.content)
                    },
                    stdout = o["stdout"]!!.jsonPrimitive.content,
                    errorName = if (error == null || error is JsonNull) null else error.jsonObject["name"]!!.jsonPrimitive.content,
                    errorMessage = if (error == null || error is JsonNull) null else error.jsonObject["message"]!!.jsonPrimitive.content,
                    timedOut = o["timedOut"]!!.jsonPrimitive.content.toBoolean(),
                )
                cache["$id\u0000${programs[id]}"] = answer
            }
        }
        return programs.mapValues { (id, source) -> cache["$id\u0000$source"] ?: error("The oracle did not answer for $id") }
    }
}
