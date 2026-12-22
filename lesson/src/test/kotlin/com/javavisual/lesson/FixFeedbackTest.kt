package com.javavisual.lesson

import com.javavisual.lesson.engine.Feedback
import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.eventName
import com.javavisual.lesson.model.FixFeedback
import com.javavisual.lesson.model.Lesson
import com.javavisual.lesson.model.StepRef
import com.javavisual.lesson.validate.LessonValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A Fix may tell its planted bug in its own words (`fix.feedback`, LESSON_FORMAT section 8): Day 75 for the recursion that
 * prints once too often, Day 98 for the thrown-away `toUpperCase()`. Also the rules that keep such an entry honest (V37), and
 * the Day 85 return-type diagnostic that no longer advises a cast on the test's own line.
 */
class FixFeedbackTest {
    private val grader = TestLessons.grader
    private val day75 = TestLessons.lesson("java-s05-l13")
    private val day98 = TestLessons.lesson("java-s07-l02")
    private val day85 = TestLessons.lesson("java-s06-l03")

    /** The feedback for the planted bug of [lesson]'s Fix, with [own] as the Fix's wording. */
    private fun explainedBug(lesson: Lesson, own: List<FixFeedback>): Feedback {
        val fix = lesson.fix
        val report = grader.runTests(lesson, fix.mode, fix.code, fix.tests, fix.fixed, fix.strictWhitespace)
        return grader.explain(lesson, report, emptyList(), fix.fixed, fix.tests, fix.strictWhitespace, own = own)
    }

    @Test
    fun day75TellsTheRecursionInsteadOfALoop() {
        val shared = explainedBug(day75, emptyList())
        // The program calls itself and has no loop, so the shared sentence names none.
        assertTrue(shared.why!!, "prints more after it" in shared.why!! && "loop" !in shared.why!!)

        val told = explainedBug(day75, day75.fix.feedback)
        assertEquals("output-too-long", told.misconceptionId)
        assertEquals(day75.fix.feedback.single().why, told.why)
        assertTrue(told.why!!, "calls itself" in told.why!! && "loop" !in told.why!!)
        // Nothing else changes: the replay still opens on the step that printed the extra 0.
        assertEquals(shared.replay!!.stepIndex, told.replay!!.stepIndex)
        assertEquals(shared.headline, told.headline)
    }

    @Test
    fun day98TellsTheThrownAwayResultAndReplaysTheCall() {
        val shared = explainedBug(day98, emptyList())
        assertEquals("case-only", shared.misconceptionId)
        assertTrue(shared.why!!, "spelling" in shared.why!!)

        val told = explainedBug(day98, day98.fix.feedback)
        assertEquals("case-only", told.misconceptionId)
        assertEquals(day98.fix.feedback.single().why, told.why)
        assertTrue(told.why!!, "toUpperCase()" in told.why!! && "thrown away" in told.why!!)
        // The replay opens on the line with the call: the Op step of `s.toUpperCase();`, not the print that came later.
        val replay = told.replay!!
        val step = replay.trace.steps[replay.stepIndex]
        assertEquals("Op", step.eventName)
        assertEquals("s.toUpperCase();", step.let { replay.trace.source.lines()[it.line - 1].trim() })
        assertNotEquals(shared.replay!!.stepIndex, replay.stepIndex)
    }

    @Test
    fun anEntryForAnotherKindOfFailureIsNotUsed() {
        val other = listOf(FixFeedback("case-only", "Some other words."))
        val told = explainedBug(day75, other)
        assertEquals(explainedBug(day75, emptyList()).why, told.why)
    }

    @Test
    fun aReplayLineTheRunNeverReachesFallsBackToTheStepWhereTheOutputDiffers() {
        val lost = listOf(FixFeedback("case-only", "Words.", StepRef(line = 99)))
        val told = explainedBug(day98, lost)
        assertEquals("Words.", told.why)
        assertEquals(explainedBug(day98, emptyList()).replay!!.stepIndex, told.replay!!.stepIndex)
    }

    /** The answers the device check gave to Day 91 `p2` and Day 93 `p1` were told only "That is not how many times it runs.". */
    @Test
    fun everyWrongAnswerOfDay91P2AndDay93P1IsToldItsOwnMisconception() {
        val cases = listOf(
            Triple("java-s06-l09", "p2", listOf("2", "4", "6")),
            Triple("java-s06-l11", "p1", listOf("1", "7", "2")),
        )
        for ((id, item, answers) in cases) {
            val lesson = TestLessons.lesson(id)
            val asked = lesson.predict.single { it.id == item }
            assertEquals("$id $item", answers, asked.wrong.map { it.answer })
            assertEquals("$id $item: one sentence for each", answers.size, asked.wrong.map { it.why }.distinct().size)
            for (answer in answers) {
                val told = requireNotNull(grader.gradePredict(lesson, asked, answer)) { "$id $item $answer is not wrong" }
                assertEquals("$id $item $answer", asked.wrong.single { it.answer == answer }.why, told.why)
                assertTrue("$id $item $answer opens a replay", told.replay != null)
            }
        }
    }

    // ---- V37 ----

    private val validator = LessonValidator(TestLessons.programs)
    private val exampleText = TestLessons.lessonText(TestLessons.EXAMPLE_ID)!!
    private val anchor = "\"bugWhy\": \"j started at i and ran up to n, so the rows got shorter. Start j at 1 and stop it at i.\","

    private fun problemsWith(feedback: String): List<LessonValidator.Problem> {
        check(anchor in exampleText)
        return validator.validate(
            TestLessons.devCourseText,
            { id -> if (id == TestLessons.EXAMPLE_ID) exampleText.replace(anchor, "$anchor\n    \"feedback\": [$feedback],") else TestLessons.devLessonText(id) },
            TestLessons.genericText,
        ).problems
    }

    @Test
    fun v37AnEntryMustNameARuleThatThePlantedBugGives() {
        assertEquals(emptyList<LessonValidator.Problem>(), problemsWith(""))
        val unknown = problemsWith("""{ "rule": "no-such-rule", "why": "Words." }""")
        assertEquals(unknown.joinToString("\n"), listOf("V37"), unknown.map { it.rule }.distinct())
        assertTrue(unknown.single().message, "not a rule" in unknown.single().message)
        // The bug of the example prints its rows the wrong way round: no rule of the shared file names that, so none can be replaced.
        val never = problemsWith("""{ "rule": "output-too-long", "why": "Words." }""")
        assertEquals(never.joinToString("\n"), listOf("V37"), never.map { it.rule }.distinct())
        assertTrue(never.single().message, "never gives" in never.single().message)
    }

    /** Day 75's own file, alone in a course of its own (its warm-up names a lesson that course lacks: V05 is not what is looked at). */
    private val day75Text = TestLessons.lessonText("java-s05-l13")!!
    private val day75Course = """{ "schema": 1, "language": "java", "title": "Java", "stages": [ { "id": "s05", "number": 5, "title": "Methods", "lessons": ["java-s05-l13"] } ] }"""
    private val written = day75Text.substring(day75Text.indexOf("\"feedback\": ["), day75Text.indexOf("],", day75Text.indexOf("\"feedback\": [")) + 2)

    private fun day75Problems(feedback: String): List<LessonValidator.Problem> =
        validator.validate(day75Course, { day75Text.replace(written, feedback) }, TestLessons.genericText).problems.filter { it.rule != "V05" }

    @Test
    fun v37AnEntryThatThePlantedBugGivesIsAccepted() {
        assertEquals(emptyList<LessonValidator.Problem>(), day75Problems(written))
        assertEquals(emptyList<LessonValidator.Problem>(), day75Problems("\"feedback\": [],"))
    }

    @Test
    fun v37AnEntryIsWrittenOnceAndItsReplayMustRun() {
        val entry = """{ "rule": "output-too-long", "why": "Words." }"""
        val twice = day75Problems("\"feedback\": [$entry, $entry],")
        assertEquals(twice.joinToString("\n"), listOf("V37"), twice.map { it.rule }.distinct())
        assertTrue(twice.single().message, "written twice" in twice.single().message)

        val runs = day75Problems("\"feedback\": [{ \"rule\": \"output-too-long\", \"why\": \"Words.\", \"replay\": { \"line\": 4 } }],")
        assertEquals(runs.joinToString("\n"), emptyList<LessonValidator.Problem>(), runs)
        val lost = day75Problems("\"feedback\": [{ \"rule\": \"output-too-long\", \"why\": \"Words.\", \"replay\": { \"line\": 99 } }],")
        assertEquals(lost.joinToString("\n"), listOf("V37"), lost.map { it.rule }.distinct())
        assertTrue(lost.single().message, "matches no step" in lost.single().message)

        val long = day75Problems("\"feedback\": [{ \"rule\": \"output-too-long\", \"why\": \"${"W".repeat(161)}\" }],")
        assertTrue(long.joinToString("\n"), long.any { "why" in it.message })
        // A rule of the shared file that the planted bug does not give is as dead as an unknown one.
        val dead = day75Problems("\"feedback\": [{ \"rule\": \"case-only\", \"why\": \"Words.\" }],")
        assertEquals(dead.joinToString("\n"), listOf("V37"), dead.map { it.rule }.distinct())
    }

    // ---- Day 85: a return type that does not fit the test ----

    @Test
    fun aReturnTypeThatDoesNotFitTheTestIsToldWithoutAdviceToCastTheTestsOwnLine() {
        val write = day85.write
        val wrong = write.solution.map { it.replace("static int spread", "static double spread").replace("int max", "double max").replace("int min", "double min") }
        val report = grader.runTests(day85, write.mode, wrong, write.tests, write.solution)
        assertTrue(report.rejected.isNotEmpty())
        val raw = report.rejected.first()
        assertEquals("E002", raw.code)
        assertTrue(raw.hint!!, "Write (int) in front" in raw.hint!!)

        val shown = Misconceptions.forLearner(report.rejected, report.rejectedIn).first()
        assertEquals("E002", shown.code)
        assertEquals(raw.span, shown.span)
        assertEquals("Your method gives back a double, but the test keeps the result in an int.", shown.message)
        assertEquals("Change the return type of your method. The test line cannot change.", shown.hint)
        assertNotNull(shown.hint)
    }

    @Test
    fun aCastAdviceOnTheLearnersOwnLineStaysAsTheRuntimeSaidIt() {
        // `int n = 5 / 2.0;` on the learner's own line: there the cast is the learner's to write.
        val write = day85.write
        val own = write.solution.map { it.replace("int min = a[0];", "int min = 1.5;") }
        val report = grader.runTests(day85, write.mode, own, write.tests, write.solution)
        assertTrue(report.rejected.isNotEmpty())
        assertEquals(report.rejected, Misconceptions.forLearner(report.rejected, report.rejectedIn))
    }
}
