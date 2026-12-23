package com.javavisual.web

import com.javavisual.interp.java.JavaRuntime
import com.javavisual.interp.ts.TsRuntime
import com.javavisual.trace.RuntimeRegistry
import java.io.File

/*
 * The same questions as web/scripts/run-engine.mjs, answered on the JVM, so the two can be
 * compared: whatever differs was changed by the compilation to JavaScript.
 * Run with: gradlew -p web/engine jvmAnswers
 */
fun main(args: Array<String>) {
    val assets = File(args[0])
    val out = File(args[1]).apply { mkdirs() }
    fun read(path: String) = assets.resolve(path).readText()

    val day15 = read("lessons/java/s02/java-s02-l03.json")
    val java = read("feedback/generic_java.json")
    val typescript = read("feedback/generic_typescript.json")
    val solution = com.javavisual.lesson.load.LessonJson.parseLesson(day15).write.solution.joinToString("\n")
    val registry = RuntimeRegistry(listOf(JavaRuntime(), TsRuntime()))
    fun write(code: String) = gradeWriteJson(registry, day15, java, code)
    fun bug(lesson: String, generic: String) = gradeBugJson(registry, read(lesson), generic, stopAtFirstFailure = true)

    val cases = linkedMapOf<String, () -> String>(
        "watch" to { watchJson(registry, day15) },
        "writeInfo" to { writeInfoJson(registry, day15) },
        "writeSolution" to { write(solution) },
        "writeOneShort" to { write(solution.replace("i <= 10", "i < 10")) },
        "writeEmpty" to { write("") },
        "writeSyntaxError" to { write(solution.replace(";", "")) },
        "writeEndless" to { write("while (true) {\n}") },
        "day19" to { bug("lessons/java/s02/java-s02-l07.json", java) },
        "day78" to { bug("lessons/java/s05/java-s05-l16.json", java) },
        "typescript14" to { bug("lessons/typescript/s01/typescript-s01-l14.json", typescript) },
    )
    // Day 78 recurses deeply, and the engine no longer makes a big stack of its own.
    val worker = Thread(null, { for ((name, answer) in cases) out.resolve("$name.json").writeText(answer()) }, "answers", 64L * 1024 * 1024)
    var failure: Throwable? = null
    worker.setUncaughtExceptionHandler { _, e -> failure = e }
    worker.start()
    worker.join()
    failure?.let { throw it }
}
