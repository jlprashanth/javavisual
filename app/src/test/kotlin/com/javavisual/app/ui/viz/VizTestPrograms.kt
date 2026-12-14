package com.javavisual.app.ui.viz

import com.javavisual.app.lang.buildRegistry
import com.javavisual.trace.LanguageId
import com.javavisual.trace.RunOptions
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.Trace

/** Small programs for the visualizer tests, run by the real interpreter. The first body line is line 3. */
internal object VizTestPrograms {
    private val runtime = buildRegistry().get(LanguageId.JAVA)

    fun run(body: String): Trace {
        val source = "public class Main {\n    public static void main(String[] args) {\n$body\n    }\n}\n"
        return when (val result = runtime.run(RunRequest(source))) {
            is RunResult.Ran -> result.trace
            is RunResult.Rejected -> throw AssertionError("rejected: ${result.diagnostics}")
        }
    }

    /** Runs a whole file. */
    fun runFile(source: String, options: RunOptions = RunOptions()): Trace = when (val result = runtime.run(RunRequest(source, options = options))) {
        is RunResult.Ran -> result.trace
        is RunResult.Rejected -> throw AssertionError("rejected: ${result.diagnostics}")
    }

    /**
     * Runs a program of `docs/catalog`, by its id. The catalog is read where it stands, so no
     * catalog program is typed again in a test.
     */
    fun runCatalog(id: String, options: RunOptions = RunOptions()): Trace = runFile(CatalogPrograms.java(id), options)

    /** Line 5 is the `while`. Adds 1, 2 and 3. */
    const val WHILE_SUM = "int i = 1;\nint sum = 0;\nwhile (i <= 3) {\n    sum += i;\n    i++;\n}\nSystem.out.println(sum);"

    /** Line 4 is the `for`. */
    const val FOR_SUM = "int sum = 0;\nfor (int i = 1; i <= 2; i++) {\n    sum += i;\n}"

    /** Line 4 is the outer `for`, line 5 the inner one. Prints a triangle of three rows. */
    const val TRIANGLE =
        "int n = 3;\nfor (int i = 1; i <= n; i++) {\n    for (int j = 1; j <= i; j++) {\n        System.out.print(\"*\");\n    }\n    System.out.println();\n}"
}
