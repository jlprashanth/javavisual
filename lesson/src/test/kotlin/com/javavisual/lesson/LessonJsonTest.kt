package com.javavisual.lesson

import com.javavisual.lesson.load.LessonFormatException
import com.javavisual.lesson.load.LessonJson
import com.javavisual.lesson.model.AskKind
import com.javavisual.lesson.model.Hit
import com.javavisual.lesson.model.InputKind
import com.javavisual.lesson.model.MutantEdit
import com.javavisual.lesson.model.ProgramFrame
import com.javavisual.lesson.model.StepRef
import com.javavisual.trace.WriteMode
import com.javavisual.trace.viz.VizSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonJsonTest {
    private val exampleText = TestLessons.lessonText(TestLessons.EXAMPLE_ID)!!

    @Test
    fun theCourseListsItsLessonsInOrder() {
        val course = LessonJson.parseCourse(TestLessons.devCourseText)
        assertEquals("java", course.language)
        assertEquals(listOf("java-s02-l12", "java-s02-l15"), course.lessonIds)
        assertEquals(2, course.stageOf("java-s02-l15")?.number)
    }

    @Test
    fun theExampleLessonIsReadFieldForField() {
        val lesson = TestLessons.example
        assertEquals("java-s02-l15", lesson.id)
        assertEquals(27, lesson.day)
        assertEquals("The inner limit can be the outer counter", lesson.title)
        assertEquals("java-s02-l12", lesson.warmup?.lesson)
        assertEquals(listOf("w1", "w2", "w3"), lesson.watch.map { it.id })

        val w1 = lesson.watch[0]
        assertEquals(ProgramFrame.BODY, w1.program.frame)
        assertEquals("normal", w1.program.ends)
        assertEquals(listOf(VizSpec.CounterGrid(4, 5), VizSpec.CharGrid), w1.viz)
        assertEquals(StepRef(line = 5, event = "Condition", hit = Hit.Nth(4)), w1.notes[0].at)
        assertEquals(VizSpec.IterationTable(5, listOf("i", "j", "count")), lesson.watch[2].viz[1])

        val p1 = lesson.predict[0]
        assertEquals(AskKind.OUTPUT, p1.ask.kind)
        assertEquals(InputKind.CHOICE, p1.input)
        assertEquals("1\n12\n123", p1.wrong[0].answer)
        assertEquals(AskKind.COUNT, lesson.predict[1].ask.kind)
        assertEquals(6, lesson.predict[1].ask.line)
        assertEquals(InputKind.GRID, lesson.predict[2].input)

        val t1 = lesson.trace[0]
        assertEquals(listOf("i", "j", "count"), t1.columns.map { it.`var` })
        assertEquals(listOf(listOf(0, 0), listOf(0, 1), listOf(0, 2)), t1.given)
        assertEquals("j goes back to 1 each time i changes.", t1.columnWhy["j"])

        assertEquals(WriteMode.BODY, lesson.fix.mode)
        assertEquals("one row", lesson.fix.tests[2].edge)
        assertEquals(WriteMode.BODY, lesson.write.mode)
        assertTrue(lesson.write.tests[0].example)
        assertEquals(5, lesson.write.mutants.size)
        assertEquals("", lesson.write.mutants[3].replace)
        assertEquals(false, lesson.write.strictWhitespace)
    }

    @Test
    fun theFirstLessonOfTheCourseHasNoWarmup() {
        val lesson = TestLessons.day24
        assertNull(lesson.warmup)
        assertEquals(Hit.Last, lesson.watch[0].notes[2].at.hit)
        assertEquals("count", lesson.predict[1].ask.name)
    }

    @Test
    fun aMutantMayHaveASecondEdit() {
        val mutants = TestLessons.day24.write.mutants
        assertEquals(6, mutants.size)
        val swapped = mutants.first { it.id == "limits-swapped" }
        assertEquals(1, swapped.line)
        assertEquals(MutantEdit(line = 2, find = "j <= cols", replace = "j <= rows"), swapped.also)
        assertEquals("", mutants.first { it.id == "println-in-inner-loop" }.replace)
        // A one-line mutant has none.
        assertNull(mutants.first { it.id == "outer-uses-cols" }.also)
        assertTrue(TestLessons.example.write.mutants.all { it.also == null })
    }

    @Test
    fun theSecondEditIsReadAsStrictlyAsTheFirst() {
        val text = TestLessons.devLessonText(TestLessons.DAY24_ID)!!
        val also = "\"also\": { \"line\": 2, \"find\": \"j <= cols\", \"replace\": \"j <= rows\" }"
        fun rejected(to: String, names: String? = null) {
            val changed = text.replace(also, to)
            assertNotEquals("the test changes the file", text, changed)
            val error = assertThrows(LessonFormatException::class.java) { LessonJson.parseLesson(changed) }
            if (names != null) assertTrue(error.message, names in error.message!!)
        }
        rejected("\"also\": { \"line\": 2, \"find\": \"j <= cols\", \"replace\": \"j <= rows\", \"why\": \"x\" }", "why")
        rejected("\"also\": { \"line\": 2, \"find\": \"j <= cols\" }", "replace")
        rejected("\"also\": { \"line\": \"two\", \"find\": \"j <= cols\", \"replace\": \"j <= rows\" }")
        // One second edit, not a list of them.
        rejected("\"also\": [ { \"line\": 2, \"find\": \"j <= cols\", \"replace\": \"j <= rows\" } ]")
    }

    @Test
    fun anUnknownKeyIsAnError() {
        val text = exampleText.replace("\"minutes\": 25,", "\"minutes\": 25, \"minuets\": 25,")
        assertNotEquals(exampleText, text)
        val error = assertThrows(LessonFormatException::class.java) { LessonJson.parseLesson(text) }
        assertTrue(error.message, "minuets" in error.message!!)
        assertThrows(LessonFormatException::class.java) {
            LessonJson.parseCourse(TestLessons.devCourseText.replace("\"title\": \"Java\",", "\"title\": \"Java\", \"extra\": 1,"))
        }
    }

    @Test
    fun aMissingKeyIsAnError() {
        val noGoal = exampleText.replace(Regex("\"goal\": \"[^\"]*\",\\s*"), "")
        assertNotEquals(exampleText, noGoal)
        val error = assertThrows(LessonFormatException::class.java) { LessonJson.parseLesson(noGoal) }
        assertTrue(error.message, "goal" in error.message!!)
    }

    @Test
    fun aValueOfTheWrongKindIsAnError() {
        fun rejected(from: String, to: String) {
            val text = exampleText.replace(from, to)
            assertNotEquals("the test changes the file", exampleText, text)
            assertThrows(LessonFormatException::class.java) { LessonJson.parseLesson(text) }
        }
        rejected("\"input\": \"grid\"", "\"input\": \"drawing\"")
        rejected("\"mode\": \"body\"", "\"mode\": \"Body\"")
        rejected("\"hit\": 4 }", "\"hit\": \"fourth\" }")
        rejected("\"frame\": \"body\"", "\"frame\": \"snippet\"")
        rejected("\"type\": \"charGrid\"", "\"type\": \"charGrit\"")
        assertThrows(LessonFormatException::class.java) { LessonJson.parseLesson("not json") }
    }

    @Test
    fun theGenericFeedbackFileIsRead() {
        val generic = TestLessons.generic
        assertEquals("java", generic.language)
        assertEquals(20, generic.rules.size)
        assertEquals("{condition} never becomes false. Nothing in the loop changes it.", generic.rules.first { it.id == "infinite-loop" }.text)
    }
}
