package com.javavisual.lesson

import com.javavisual.interp.java.DifferentialRunner
import com.javavisual.lesson.validate.LessonValidator
import com.javavisual.trace.Outcome
import java.util.concurrent.Callable
import java.util.concurrent.Executors

/** Rule V13: every program a validator run has handed on is run under the real JDK and must print the same. */
internal object JdkComparison {
    /** What differs, one line for each program that does not agree with the JDK. */
    fun failures(programs: List<LessonValidator.CheckedProgram>): List<String> {
        // The same program text is checked once, however many items use it.
        val distinct = programs.distinctBy { it.source }
        val pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors().coerceIn(1, 8))
        return try {
            pool.invokeAll(distinct.map { program -> Callable { compare(program) } }).mapNotNull { it.get() }
        } finally {
            pool.shutdown()
        }
    }

    /** Null when the JDK agrees; otherwise what differs. */
    private fun compare(program: LessonValidator.CheckedProgram): String? {
        val jdk = try {
            DifferentialRunner.run(program.source)
        } catch (e: IllegalStateException) {
            return "V13 ${program.where}: ${e.message}"
        }
        val trace = program.trace
        val outcome = trace.outcome
        val thrown = (outcome as? Outcome.Uncaught)?.typeName
        if (!DifferentialRunner.sameOutput(jdk, trace.stdout, thrown)) {
            return "V13 ${program.where}: the JDK prints ${quoted(jdk.stdout)}, here it prints ${quoted(trace.stdout)}"
        }
        if (jdk.exceptionType != thrown) return "V13 ${program.where}: the JDK ends with ${jdk.exceptionType ?: "a normal end"}, here it ends with ${thrown ?: "a normal end"}"
        // The JDK's wording for these two depends on how the program was compiled; a stack overflow has no message
        // in the JDK, and how deep it went is not compared (see DifferentialRunner.bothOverflowed).
        val messageMatters = thrown != null && thrown != "NullPointerException" && thrown != "ClassCastException" &&
            thrown != DifferentialRunner.STACK_OVERFLOW
        if (messageMatters && jdk.exceptionMessage != (outcome as Outcome.Uncaught).message) {
            return "V13 ${program.where}: the JDK's message is ${jdk.exceptionMessage}, here it is ${outcome.message}"
        }
        return null
    }

    private fun quoted(text: String) = "\"" + text.replace("\n", "\\n") + "\""
}
