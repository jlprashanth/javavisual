package com.javavisual.web

import com.javavisual.lesson.engine.Feedback
import com.javavisual.lesson.engine.GenericFeedback
import com.javavisual.lesson.engine.Grader
import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.Normalize
import com.javavisual.lesson.engine.Programs
import com.javavisual.lesson.engine.TestReport
import com.javavisual.lesson.engine.find
import com.javavisual.lesson.engine.testName
import com.javavisual.lesson.load.LessonJson
import com.javavisual.lesson.model.Lesson
import com.javavisual.lesson.model.TestCase
import com.javavisual.trace.Event
import com.javavisual.trace.LanguageId
import com.javavisual.trace.Loc
import com.javavisual.trace.RunResult
import com.javavisual.trace.RuntimeRegistry
import com.javavisual.trace.Value
import com.javavisual.trace.Variable
import com.javavisual.trace.show
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/*
 * What the page asks for, as JSON text. Lesson and feedback files are passed in as they are;
 * everything shown is computed by the app's own runtimes and Grader. The caller brings the
 * registry, so that each build of the engine holds only its own language. Each call makes its
 * own Programs, with an empty cache: a time that is measured is the time of a real run.
 */

private fun obj(vararg pairs: Pair<String, Any?>): JsonObject = JsonObject(pairs.associate { it.first to json(it.second) })

private fun json(value: Any?): JsonElement = when (value) {
    null -> JsonNull
    is JsonElement -> value
    is String -> JsonPrimitive(value)
    is Number -> JsonPrimitive(value)
    is Boolean -> JsonPrimitive(value)
    is Iterable<*> -> JsonArray(value.map(::json))
    else -> error("Cannot write ${value::class.simpleName} as JSON")
}

/** The first Watch segment of a lesson, with every step of its run. */
fun watchJson(registry: RuntimeRegistry, lessonText: String): String {
    val lesson = LessonJson.parseLesson(lessonText)
    val language = LanguageId(lesson.language)
    val programs = Programs(registry)
    val segment = lesson.watch.first()
    val assembled = programs.assemble(language, segment.program)
    val trace = when (val ran = programs.run(language, segment.program, segment.detail)) {
        is RunResult.Ran -> ran.trace
        is RunResult.Rejected -> error("The lesson's program does not run: ${ran.diagnostics}")
    }
    val notes = segment.notes.mapNotNull { note -> trace.find(note.at)?.let { obj("step" to it, "text" to note.text) } }
    val steps = trace.steps.map { step ->
        val written: Loc? = when (val event = step.event) {
            is Event.Declare -> event.loc
            is Event.Assign -> event.loc
            else -> null
        }
        fun variable(v: Variable, changed: Boolean) = obj(
            "type" to v.typeName,
            "name" to v.name,
            "value" to (if (v.value is Value.Ref) "→ " else "") + v.value.show(step.heap),
            "changed" to changed,
        )
        val frame = step.frames.lastOrNull()
        val scopes = frame?.scopes.orEmpty().filter { it.variables.isNotEmpty() }.map { scope ->
            scope.variables.map { v ->
                variable(
                    v,
                    written is Loc.Local && written.frameId == frame?.id && written.scopeId == scope.id && written.name == v.name,
                )
            }
        }
        val statics = step.statics.flatMap { scope ->
            scope.variables.map { v -> variable(v, written is Loc.Static && written.owner == scope.owner && written.name == v.name) }
        }
        obj(
            "line" to step.line,
            "span" to listOf(step.span.startLine, step.span.startCol, step.span.endLine, step.span.endCol),
            "narration" to step.narration,
            "frame" to frame?.name,
            "scopes" to scopes,
            "statics" to statics,
            "outLen" to step.outLen,
        )
    }
    return obj(
        "day" to lesson.day,
        "title" to lesson.title,
        "segmentTitle" to segment.title,
        "source" to trace.source,
        "editableFrom" to assembled.editableFromLine,
        "editableCount" to assembled.editableLineCount,
        "tokens" to registry.get(language).tokenize(trace.source).map { listOf(it.kind.name, it.start, it.end) },
        "stdout" to trace.stdout,
        "notes" to notes,
        "steps" to steps,
    ).toString()
}

/** What the Write page shows before anything is typed: the task, the frame and the editor's keys. */
fun writeInfoJson(registry: RuntimeRegistry, lessonText: String): String {
    val lesson = LessonJson.parseLesson(lessonText)
    val language = LanguageId(lesson.language)
    val write = lesson.write
    val programs = Programs(registry)
    val example = write.tests.firstOrNull { it.example } ?: write.tests.first()

    val assembled = programs.assemble(language, write.mode, listOf(""), example)
    val lines = assembled.source.removeSuffix("\n").split('\n')
    val before = assembled.editableFromLine - 1

    val reference = programs.assemble(language, write.mode, write.solution, example).source
    val expected = when (val ran = programs.run(language, reference, Programs.REFERENCE_LIMITS, overrides = example.inputs)) {
        is RunResult.Ran -> Normalize.output(ran.trace.stdout)
        is RunResult.Rejected -> error("The reference code does not run: ${ran.diagnostics}")
    }
    val profile = registry.get(language).editorProfile
    return obj(
        "day" to lesson.day,
        "title" to lesson.title,
        "prompt" to write.prompt,
        "exampleName" to testName(example),
        "exampleExpected" to expected,
        "header" to lines.take(before),
        "footer" to lines.drop(before + assembled.editableLineCount),
        "firstLineNumber" to assembled.editableFromLine,
        "indent" to assembled.indent,
        "profile" to obj(
            "symbolKeys" to profile.symbolKeys,
            "indentUnit" to profile.indentUnit,
            "blockOpen" to profile.blockOpen.toString(),
            "blockClose" to profile.blockClose.toString(),
            "snippetKeys" to profile.snippetKeys.map { obj("label" to it.label, "text" to it.text, "cursor" to it.cursor) },
        ),
    ).toString()
}

private fun feedbackFields(told: Feedback?, report: TestReport): Array<Pair<String, Any?>> {
    val diff = told?.diff
    return arrayOf(
        "headline" to told?.headline,
        "why" to told?.why,
        "step" to told?.replay?.stepIndex,
        "steps" to told?.replay?.trace?.steps?.size,
        "diff" to diff?.let { obj("expected" to it.expected, "actual" to it.actual, "line" to it.line, "column" to it.column) },
        "rejected" to Misconceptions.forLearner(report.rejected, report.rejectedIn).map {
            obj("line" to it.span.startLine, "message" to it.message, "hint" to it.hint, "kind" to it.kind.name)
        },
    )
}

private fun testRow(test: TestCase, passed: Boolean, expected: String, actual: String): JsonObject {
    // As in the app: an edge test goes by its label alone until it has failed.
    val hidden = test.edge != null && passed
    return obj(
        "label" to test.edge,
        "input" to if (hidden) null else testName(test),
        "passed" to passed,
        "expected" to expected,
        "actual" to actual,
    )
}

/** The Write of a lesson, graded as the app grades it: every test, then the feedback for the first that fails. */
fun gradeWriteJson(registry: RuntimeRegistry, lessonText: String, genericText: String, code: String): String {
    val lesson = LessonJson.parseLesson(lessonText)
    val write = lesson.write
    val grader = Grader(Programs(registry), LessonJson.parseGenericFeedback(genericText))
    val report = grader.runTests(lesson, write.mode, code.split('\n'), write.tests, write.solution, write.strictWhitespace)
    val told = if (report.passed) {
        null
    } else {
        grader.explain(lesson, report, write.mutants, write.solution, write.tests, write.strictWhitespace, write.viz)
    }
    val rows = report.results.map { result ->
        testRow(write.tests.first { it.id == result.testId }, result.passed, result.expected, result.actual)
    }
    return obj("passed" to report.passed, "tests" to rows, *feedbackFields(told, report)).toString()
}

/**
 * The lesson's buggy code, graded as the app grades a Fix. With [stopAtFirstFailure] the tests
 * after the first failing one are not run: a Fix has no mutants, so the feedback comes from that
 * test alone and is the same, and a program that never ends is run once instead of once a test.
 */
fun gradeBugJson(registry: RuntimeRegistry, lessonText: String, genericText: String, stopAtFirstFailure: Boolean): String {
    val lesson: Lesson = LessonJson.parseLesson(lessonText)
    val fix = lesson.fix
    val grader = Grader(Programs(registry), LessonJson.parseGenericFeedback(genericText))
    fun run(tests: List<TestCase>) = grader.runTests(lesson, fix.mode, fix.code, tests, fix.fixed, fix.strictWhitespace)

    var report: TestReport? = null
    var ran = 0
    if (stopAtFirstFailure) {
        for (test in fix.tests) {
            val one = run(listOf(test))
            ran++
            report = one
            if (!one.passed) break
        }
    } else {
        report = run(fix.tests)
        ran = fix.tests.size
    }
    val last = checkNotNull(report) { "the lesson has no tests" }
    val told = if (last.passed) {
        null
    } else {
        grader.explain(lesson, last, emptyList(), fix.fixed, fix.tests, fix.strictWhitespace, emptyList(), fix.feedback)
    }
    return obj("day" to lesson.day, "passed" to last.passed, "testsRun" to ran, *feedbackFields(told, last)).toString()
}
