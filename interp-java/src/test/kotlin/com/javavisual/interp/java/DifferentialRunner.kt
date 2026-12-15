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

    /**
     * A run that ends in `StackOverflowError` in the JDK and in the interpreter agrees (M24, the user's decision
     * for V13). How deep each went is not compared: the JDK overflows after thousands of frames, the interpreter
     * at its depth limit of 200; and the JDK's error has no message. So the message is not compared, and of what was
     * printed before the crash the shorter text must be the start of the longer one.
     */
    fun bothOverflowed(jdk: Result, oursType: String?): Boolean =
        jdk.exceptionType == STACK_OVERFLOW && oursType == STACK_OVERFLOW

    /** What was printed agrees: the same text, or for [bothOverflowed] runs one text is the start of the other. */
    fun sameOutput(jdk: Result, ours: String, oursType: String?): Boolean =
        if (bothOverflowed(jdk, oursType)) jdk.stdout.startsWith(ours) || ours.startsWith(jdk.stdout) else jdk.stdout == ours

    const val STACK_OVERFLOW = "StackOverflowError"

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
            // The line separator is \n as on the phone, so that `%n` and `System.lineSeparator()` give the same
            // text on a Windows PC as in the interpreter (a program can read their length).
            val process = ProcessBuilder(java, "-cp", dir.path, "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-Dline.separator=\n", className)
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
