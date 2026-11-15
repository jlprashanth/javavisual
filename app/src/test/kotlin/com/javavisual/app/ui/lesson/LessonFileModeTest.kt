package com.javavisual.app.ui.lesson

import com.javavisual.app.ProgressStore
import com.javavisual.app.data.db.LessonProgressEntity
import com.javavisual.app.data.repo.LessonRepository
import com.javavisual.app.lang.buildRegistry
import com.javavisual.app.testScope
import com.javavisual.lesson.engine.Grader
import com.javavisual.lesson.engine.Programs
import com.javavisual.lesson.model.Phase
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Write in `file` mode, the way the last lesson of a stage asks: the learner writes the whole
 * file and every test gives the input variables their values. No lesson file is in this mode
 * before M13, so Day 27 is read with its Write phase changed to it: the same triangle and the
 * same solution, as a complete file.
 */
class LessonFileModeTest {
    private val day27 = "java-s02-l15"
    private val store = ProgressStore()
    private val registry = buildRegistry()
    private val programs = Programs(registry)

    private val wrapperTop = listOf("public class Main {", "    public static void main(String[] args) {")
    private val wrapperEnd = listOf("    }", "}")

    private fun asFileMode(lessonText: String): String {
        val lesson = Json.parseToJsonElement(lessonText).jsonObject
        val write = lesson.getValue("write").jsonObject
        val body = write.getValue("solution").jsonArray.map { "        " + it.jsonPrimitive.content }
        val solution = wrapperTop + "        int n = 1;" + body + wrapperEnd
        fun test(id: String, n: String, extra: Pair<String, JsonPrimitive>? = null) = buildJsonObject {
            put("id", id)
            put("inputs", buildJsonObject { put("n", n) })
            extra?.let { put(it.first, it.second) }
        }
        val changed = JsonObject(
            write + mapOf(
                "mode" to JsonPrimitive("file"),
                "solution" to JsonArray(solution.map(::JsonPrimitive)),
                "mutants" to JsonArray(emptyList()),
                "tests" to buildJsonArray {
                    add(test("t1", "3", "example" to JsonPrimitive(true)))
                    add(test("t2", "5"))
                    add(test("t3", "0", "edge" to JsonPrimitive("zero rows")))
                },
            ),
        )
        return JsonObject(lesson + ("write" to changed)).toString()
    }

    private val lessons: LessonRepository = run {
        val assets = listOf(File("src/main/assets"), File("app/src/main/assets")).first { it.isDirectory }
        LessonRepository({ path -> File(assets, path).readText().let { if (path.endsWith("$day27.json")) asFileMode(it) else it } }, Dispatchers.Unconfined)
    }

    /** Day 27 in a verification build, on its Write phase. */
    private fun openWrite() = LessonViewModel(
        day27, lessons, store.repository(unlockAll = true), programs, registry, Dispatchers.Unconfined,
        { language -> Grader(programs, lessons.genericFeedback(language)) }, testScope(), testScope(), store.clock,
    ).also { it.selectPhase(Phase.WRITE) }

    private fun file(vararg body: String): String = (wrapperTop + body.map { "        $it" } + wrapperEnd).joinToString("\n")

    private val triangle = arrayOf(
        "for (int i = 1; i <= n; i++) {",
        "    for (int j = 1; j <= i; j++) {",
        "        System.out.print(j + \" \");",
        "    }",
        "    System.out.println();",
        "}",
    )

    private fun row(): LessonProgressEntity = store.lessons.rows.value.getValue(day27)

    @Test
    fun theEditorHoldsTheWholeFileAndStartsEmpty() {
        val code = openWrite().state.value.code!!
        val frame = code.frame!!
        // No fixed lines around the learner's text: the first line is line 1 and nothing is moved right.
        assertEquals("", frame.header)
        assertEquals("", frame.footer)
        assertEquals(1, frame.firstLineNumber)
        assertEquals(0, frame.indent)
        assertEquals("", code.start.text)
        // The example is named by its input.
        assertEquals(ExampleUi("n = 3", "1\n1 2\n1 2 3"), code.example)
    }

    @Test
    fun aFileThatDeclaresTheInputPassesWhateverValueItStartsWith() {
        val lesson = openWrite()
        lesson.runCode(file("int n = 42;", *triangle))
        assertEquals(LessonProgressEntity.PASSED, row().state)
        assertEquals(Phase.DONE, lesson.state.value.shown)
        // Both programs of the Done page are whole files: nothing is dimmed as wrapper.
        val done = lesson.state.value.done!!
        assertTrue("int n = 42;" in done.yours!!.source)
        assertEquals(1..11, done.yours!!.editableLines)
        assertTrue("int n = 1;" in done.solution!!.source)
    }

    @Test
    fun aFileWithoutTheInputVariableIsToldWhatMainMustDeclareAndCountsForNothing() {
        val lesson = openWrite()
        lesson.runCode(file("int rows = 3;", *triangle.map { it.replace("<= n", "<= rows") }.toTypedArray()))
        val code = lesson.state.value.code!!
        assertNull("no result page", code.result)
        assertEquals("H001", code.diagnostics.single().code)
        assertEquals("The tests need a variable named n declared in main.", code.diagnostics.single().message)
        assertEquals("main must declare a variable named n and give it a starting value.", code.rejectedWhy)
        // Nothing ran: no failed run, no attempt, no hint any nearer.
        assertEquals(0, row().failedWriteRuns)
        assertEquals(emptyList<Any>(), store.attempts.rows.value)
        assertEquals(3, code.hint!!.runsToNext)
        // The next edit takes the message and its reason away.
        lesson.onCodeEdited(file("int n = 3;"))
        assertTrue(lesson.state.value.code!!.diagnostics.isEmpty())
        assertNull(lesson.state.value.code!!.rejectedWhy)
    }

    @Test
    fun aFailedTestIsReplayedWithTheValueTheTestGave() {
        val lesson = openWrite()
        // Right for three rows, wrong for five: every row stops at 3.
        lesson.runCode(file("int n = 3;", *triangle.map { it.replace("j <= i", "j <= i && j <= 3") }.toTypedArray()))
        val result = lesson.state.value.code!!.result!!
        assertFalse(result.passed)
        assertEquals(listOf(true, false, true), result.tests.map { it.passed })
        assertEquals("n = 5", result.tests[1].input)
        assertEquals(1, row().failedWriteRuns)
        lesson.openReplay()
        val replay = lesson.state.value.replay!!
        // The learner's own file, run with the test's value in place of their own.
        assertTrue("int n = 5;" in replay.player.trace.source)
        assertEquals(1..11, replay.player.editableLines)
    }
}
