package com.javavisual.interp.java

import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.concurrent.TimeUnit
import javax.tools.ToolProvider

/**
 * Real Java as the judge (INTERPRETER_SPEC section 10.2): compiles a program with the JDK
 * compiler, runs it in a child `java` process and reports what it printed and how it ended.
 * Test-time only.
 */
object DifferentialRunner {
    class Result(
        val stdout: String,
        /** Simple class name of the uncaught exception, or null when the program ended normally. */
        val exceptionType: String?,
        val exceptionMessage: String?,
    )

    private const val TIMEOUT_SECONDS = 10L
    private val PUBLIC_CLASS = Regex("""public\s+(?:final\s+)?class\s+(\w+)""")
    private val UNCAUGHT = Regex("""Exception in thread "main" ([\w.$]+)(?:: (.*))?""")

    fun run(source: String): Result {
        val compiler = ToolProvider.getSystemJavaCompiler() ?: error("The tests need a JDK, not a JRE")
        val className = PUBLIC_CLASS.find(source)?.groupValues?.get(1) ?: "Main"
        val dir = Files.createTempDirectory("javavisual-diff").toFile()
        try {
            val file = File(dir, "$className.java")
            file.writeText(source, Charsets.UTF_8)
            val messages = ByteArrayOutputStream()
            val status = compiler.run(null, messages, messages, "-d", dir.path, "-encoding", "UTF-8", "-nowarn", file.path)
            check(status == 0) { "javac rejected the program:\n${messages.toString(Charsets.UTF_8)}\n$source" }

            val java = File(System.getProperty("java.home"), "bin/java").path
            val out = File(dir, "stdout.txt")
            val err = File(dir, "stderr.txt")
            val process = ProcessBuilder(java, "-cp", dir.path, "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", className)
                .redirectOutput(out)
                .redirectError(err)
                .start()
            if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                process.destroyForcibly()
                error("The program did not finish in $TIMEOUT_SECONDS seconds:\n$source")
            }
            // println ends a line with the platform's separator; the catalog records \n.
            val stdout = out.readText(Charsets.UTF_8).replace("\r\n", "\n")
            val uncaught = UNCAUGHT.find(err.readText(Charsets.UTF_8))
            return Result(
                stdout = stdout,
                exceptionType = uncaught?.groupValues?.get(1)?.substringAfterLast('.'),
                exceptionMessage = uncaught?.groups?.get(2)?.value?.trimEnd('\r'),
            )
        } finally {
            dir.deleteRecursively()
        }
    }
}
