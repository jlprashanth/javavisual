package com.javavisual.lesson

import com.javavisual.lesson.engine.Feedback
import com.javavisual.lesson.engine.TestReport
import com.javavisual.lesson.load.LessonJson
import com.javavisual.lesson.validate.LessonValidator
import com.javavisual.trace.LanguageId
import com.javavisual.trace.WriteMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * The development lesson of M25 (`java-s00-l01`, kept out of `course.json`): the first lesson
 * in `functions` mode. It proves the mode end to end: the assembled program, the validator, the
 * reference runs against the real JDK, and the five feedback rules for a test's driver line
 * (LESSON_FORMAT section 10), told from the real interpreter's own diagnostics.
 */
class FunctionsModeLessonTest {
    private val lessonId = "java-s00-l01"
    private val lesson = TestLessons.lesson(lessonId)
    private val write = lesson.write
    private val fix = lesson.fix
    private val grader = TestLessons.grader
    private val developmentCourse = File(TestLessons.assetsDir, "lessons/java/course-dev.json").readText()

    private fun validate() =
        LessonValidator(TestLessons.programs).validate(developmentCourse, TestLessons::lessonText, TestLessons.genericText)

    private fun runWrite(code: List<String>): TestReport = grader.runTests(lesson, write.mode, code, write.tests, write.solution)

    private fun explainWrite(report: TestReport): Feedback = grader.explain(lesson, report, write.mutants, write.solution, write.tests)

    private fun runFix(code: List<String>): TestReport = grader.runTests(lesson, fix.mode, code, fix.tests, fix.fixed)

    /** Learner code, one line for each `\n`. */
    private fun code(text: String): List<String> = text.trimIndent().split('\n')

    // ---- The file and the course ----

    @Test
    fun theDevelopmentLessonIsNotInTheCourse() {
        assertFalse(lessonId in TestLessons.courseText)
        assertFalse(lessonId in LessonJson.parseCourse(TestLessons.courseText).lessonIds)
        val development = LessonJson.parseCourse(developmentCourse)
        assertEquals(listOf(lessonId, "java-s00-l02"), development.lessonIds)
        assertEquals(listOf(WriteMode.FUNCTIONS, WriteMode.FUNCTIONS), listOf(fix.mode, write.mode))
    }

    @Test
    fun theLessonPassesEveryValidatorRule() {
        val problems = validate().problems
        if (problems.isNotEmpty()) fail(problems.joinToString("\n", prefix = "${problems.size} problems:\n"))
    }

    /** Rule V13: the assembled programs of the Fix, the Write, its mutants, and the Watch, Predict and Trace programs. */
    @Test
    fun everyProgramPrintsTheSameUnderTheRealJdk() {
        val result = validate()
        // Watch 2, Predict 1 and 2, Trace 1, two Fix runs for each test, the Write and its mutants for each test.
        assertTrue(result.programs.size > 30)
        val failures = JdkComparison.failures(result.programs)
        if (failures.isNotEmpty()) fail(failures.joinToString("\n", prefix = "${failures.size} programs differ from the JDK:\n"))
    }

    // ---- Assembling ----

    @Test
    fun theWritePutsTheMethodsInTheClassAndTheDriverInMain() {
        val example = write.tests.single { it.example }
        val assembled = TestLessons.programs.assemble(LanguageId.JAVA, WriteMode.FUNCTIONS, write.solution, example)
        assertEquals(
            """
            public class Main {
                static int total = 0;

                static int add(int n) {
                    total = total + n;
                    return total;
                }

                public static void main(String[] args) {
                    System.out.println(add(5));
                }
            }

            """.trimIndent(),
            assembled.source,
        )
        // The code starts on line 2, under `public class Main {`, with its static field first, and is moved 4 to the right.
        assertEquals(2, assembled.editableFromLine)
        assertEquals(6, assembled.editableLineCount)
        assertEquals(4, assembled.indent)
    }

    @Test
    fun staticFieldsBeforeTheMethodsAreAccepted() {
        // The reference solution of the Write starts with its field, and the validator has run it on every test.
        assertTrue(write.solution.first().startsWith("static int total"))
        assertEquals(emptyList<LessonValidator.Problem>(), validate().problems)
        // So is a field that comes after the method, and several fields.
        val after = code(
            """
            static int add(int n) {
                total = total + n;
                return total;
            }

            static int total = 0;
            static int calls = 0;
            """,
        )
        assertTrue(runWrite(after).passed)
        assertTrue(runWrite(code("static int total = 0;\nstatic int calls = 0;\n\nstatic int add(int n) {\n    calls++;\n    total += n;\n    return total;\n}")).passed)
    }

    @Test
    fun theSolutionPassesAllFiveTestsAndEveryMutantFails() {
        val report = runWrite(write.solution)
        assertTrue(report.passed)
        assertEquals(listOf("t1", "t2", "t3", "t4", "t5"), report.results.map { it.testId })
        assertEquals(listOf("5\n", "5\n8\n", "0\n", "6\n", "-4\n-3\n"), report.results.map { it.expected })
        // Each mutant gets its own explanation.
        for (mutant in write.mutants) {
            val mutated = com.javavisual.lesson.engine.Misconceptions.mutate(write.solution, mutant)!!
            val ran = runWrite(mutated)
            assertFalse(mutant.id, ran.passed)
            val feedback = explainWrite(ran)
            assertEquals(mutant.id, mutant.id, feedback.misconceptionId)
            assertEquals(mutant.why, feedback.why)
        }
    }

    // ---- The five rules for a driver line, on this lesson ----

    private fun told(code: List<String>): Pair<Feedback, TestReport> {
        val report = runWrite(code)
        assertTrue("the program is rejected", report.rejected.isNotEmpty())
        assertTrue(report.results.isEmpty())
        return explainWrite(report) to report
    }

    @Test
    fun aMethodThatPrintsInsteadOfReturningIsToldTheTestsNeedAValueBack() {
        val (feedback, report) = told(
            code(
                """
                static int total = 0;

                static void add(int n) {
                    total = total + n;
                    System.out.println(total);
                }
                """,
            ),
        )
        assertEquals("prints-instead-of-returns", feedback.misconceptionId)
        assertEquals("add(5) needs a value back. Your method prints instead of returning.", feedback.why)
        // The headline is the runtime's own sentence, and the error is on the driver line, not on the learner's lines.
        assertEquals("E008", report.rejected.first().code)
        assertEquals("add is void: it gives nothing back, so there is no value to use here.", feedback.headline)
        assertEquals(10, report.rejected.first().span.startLine)
        assertNull(feedback.replay)
    }

    @Test
    fun aMethodThatIsNotStaticIsToldAMethodCalledFromMainMustBeStatic() {
        val (feedback, report) = told(
            code(
                """
                static int total = 0;

                int add(int n) {
                    total = total + n;
                    return total;
                }
                """,
            ),
        )
        assertEquals("not-static", feedback.misconceptionId)
        assertEquals("add(5) is called from main, which is static. Your method must be static too.", feedback.why)
        assertEquals("E011", report.rejected.first().code)
        assertEquals(10, report.rejected.first().span.startLine)
    }

    @Test
    fun aMethodWithTheWrongNumberOfParametersIsToldSoAndShownTheCall() {
        val (feedback, report) = told(
            code(
                """
                static int total = 0;

                static int add(int a, int b) {
                    total = total + a + b;
                    return total;
                }
                """,
            ),
        )
        assertEquals("wrong-parameters", feedback.misconceptionId)
        assertEquals(
            "add(5) does not fit the parameters of your method. Check how many there are and their types.",
            feedback.why,
        )
        assertEquals("E009", report.rejected.first().code)
        // The runtime says what the method takes, so the learner can compare it with the call.
        assertTrue(report.rejected.first().message, "int, int" in (report.rejected.first().hint ?: "") || "int" in report.rejected.first().message)
        assertEquals(10, report.rejected.first().span.startLine)
    }

    @Test
    fun aMethodWithAnotherNameIsToldItWasNotFound() {
        val (feedback, report) = told(
            code(
                """
                static int total = 0;

                static int plus(int n) {
                    total = total + n;
                    return total;
                }
                """,
            ),
        )
        assertEquals("no-such-function", feedback.misconceptionId)
        assertEquals("add(5) was not found. Check the name of your method.", feedback.why)
        assertEquals("E010", report.rejected.first().code)
    }

    @Test
    fun aMethodThatGivesBackAnotherKindOfValueIsToldTheTestNeedsAnotherKind() {
        // t1 to t3 print what the method gives back, so a text goes through them. t4 keeps it in an int.
        val (feedback, report) = told(
            code(
                """
                static int total = 0;

                static String add(int n) {
                    total = total + n;
                    return "" + total;
                }
                """,
            ),
        )
        assertEquals("wrong-return-type", feedback.misconceptionId)
        assertEquals(
            "add(2) three times gives back a different kind of value than the test needs. Check the return type.",
            feedback.why,
        )
        assertTrue(report.rejected.first().code in listOf("E002", "E003"))
        assertEquals(write.tests.first { it.id == "t4" }, report.rejectedTest)
    }

    @Test
    fun anErrorOnTheLearnersOwnLineIsNotTakenForADriverLineMistake() {
        val report = runWrite(code("static int total = \"x\";\n\nstatic int add(int n) {\n    return total;\n}"))
        assertTrue(report.rejected.isNotEmpty())
        val feedback = explainWrite(report)
        assertNull(feedback.misconceptionId)
        assertNull(feedback.why)
        assertNotNull(feedback.headline)
        // It is on line 2 of the assembled program: the first line of the learner's code.
        assertEquals(2, report.rejected.first().span.startLine)
    }

    // ---- The Fix ----

    @Test
    fun theFixFailsBeforeTheChangeAndPassesAfterIt() {
        val buggy = runFix(fix.code)
        assertFalse(buggy.passed)
        // sumTo(4) gives back 1: the loop returns after its first round.
        assertEquals(listOf("10\n", "1\n", "0\n"), buggy.results.map { it.expected })
        assertEquals(listOf("1\n", "1\n", "0\n"), buggy.results.map { it.actual })
        assertEquals(listOf(false, true, true), buggy.results.map { it.passed })
        assertTrue(runFix(fix.fixed).passed)
    }

    @Test
    fun theFixAlsoTellsADriverLineMistake() {
        val report = runFix(code("static void sumTo(int n) {\n    System.out.println(n);\n}"))
        val feedback = grader.explain(lesson, report, emptyList(), fix.fixed, fix.tests)
        assertEquals("prints-instead-of-returns", feedback.misconceptionId)
        assertEquals("sumTo(4) needs a value back. Your method prints instead of returning.", feedback.why)
    }
}
