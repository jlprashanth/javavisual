package com.javavisual.lesson

import com.javavisual.lesson.engine.Feedback
import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.TestReport
import com.javavisual.lesson.load.LessonJson
import com.javavisual.lesson.model.TestCase
import com.javavisual.lesson.validate.LessonValidator
import com.javavisual.trace.LanguageId
import com.javavisual.trace.WriteMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * The development lesson of M39 (`java-s00-l02`, kept out of `course.json`): the first lesson in
 * `types` mode. It proves the mode end to end: the assembled program (the learner's classes first,
 * then a generated `Main`), the validator, the reference runs against the real JDK, and the rules
 * for a mistake on a driver line, told from the real interpreter's own diagnostics.
 */
class TypesModeLessonTest {
    private val lessonId = "java-s00-l02"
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
        assertEquals(listOf("java-s00-l01", lessonId), LessonJson.parseCourse(developmentCourse).lessonIds)
        assertEquals(listOf(WriteMode.TYPES, WriteMode.TYPES), listOf(fix.mode, write.mode))
    }

    @Test
    fun theLessonPassesEveryValidatorRule() {
        val problems = validate().problems
        if (problems.isNotEmpty()) fail(problems.joinToString("\n", prefix = "${problems.size} problems:\n"))
    }

    /** Rule V13: the assembled programs of the Fix, the Write and its mutants, and the Watch, Predict and Trace programs. */
    @Test
    fun everyProgramPrintsTheSameUnderTheRealJdk() {
        val result = validate().programs.filter { lessonId in it.where }
        assertTrue(result.size > 30)
        val failures = JdkComparison.failures(result)
        if (failures.isNotEmpty()) fail(failures.joinToString("\n", prefix = "${failures.size} programs differ from the JDK:\n"))
    }

    // ---- Assembling ----

    @Test
    fun theWritePutsTheClassesFirstAndTheDriverInMain() {
        val example = write.tests.single { it.example }
        val assembled = TestLessons.programs.assemble(LanguageId.JAVA, WriteMode.TYPES, write.solution, example)
        assertEquals(
            """
            class Tally {
                int count = 0;

                void hit() {
                    count = count + 1;
                }

                int total() {
                    return count;
                }
            }

            public class Main {
                public static void main(String[] args) {
                    Tally t = new Tally();
                    t.hit();
                    t.hit();
                    t.hit();
                    System.out.println(t.total());
                }
            }

            """.trimIndent(),
            assembled.source,
        )
        // The code starts on line 1, unmoved: line N of the code is line N of the program.
        assertEquals(1, assembled.editableFromLine)
        assertEquals(11, assembled.editableLineCount)
        assertEquals(0, assembled.indent)
    }

    @Test
    fun theSolutionPassesEveryTestAndEveryMutantFailsWithItsOwnWords() {
        val report = runWrite(write.solution)
        assertTrue(report.passed)
        assertEquals(listOf("3\n", "0\n", "1\n2\n", "5\n"), report.results.map { it.expected })
        for (mutant in write.mutants) {
            val ran = runWrite(Misconceptions.mutate(write.solution, mutant)!!)
            assertFalse(mutant.id, ran.passed)
            val feedback = explainWrite(ran)
            assertEquals(mutant.id, feedback.misconceptionId)
            assertEquals(mutant.why, feedback.why)
        }
    }

    // ---- The rules for a driver line, told in the classes' own words ----

    private fun told(code: List<String>, tests: List<TestCase> = write.tests): Pair<Feedback, TestReport> {
        val report = grader.runTests(lesson, write.mode, code, tests, write.solution)
        assertTrue("the program is rejected", report.rejected.isNotEmpty())
        assertTrue(report.results.isEmpty())
        return grader.explain(lesson, report, write.mutants, write.solution, tests) to report
    }

    @Test
    fun aClassWithoutTheMethodTheDriverCallsIsToldThereIsNoMethodWithThatName() {
        val (feedback, report) = told(code("class Tally {\n    int count = 0;\n\n    void hit() {\n        count = count + 1;\n    }\n\n    int sum() {\n        return count;\n    }\n}"))
        assertEquals("no-such-method", feedback.misconceptionId)
        assertEquals("three hits needs a method that your class does not have. Check the name of the method and which class it is in.", feedback.why)
        assertEquals("Tally has no method named total.", feedback.headline)
        assertEquals("E018", report.rejected.first().code)
        // The error is on the driver line (line 19 of the assembled program), not on the learner's own lines.
        assertEquals(19, report.rejected.first().span.startLine)
        assertNull(feedback.replay)
    }

    @Test
    fun aClassWithAnotherNameIsToldItWasNotFound() {
        val (feedback, report) = told(code("class Counter {\n    int count = 0;\n\n    void hit() {\n        count = count + 1;\n    }\n\n    int total() {\n        return count;\n    }\n}"))
        assertEquals("no-such-class", feedback.misconceptionId)
        assertEquals("three hits needs a class that was not found. Check the name of your class.", feedback.why)
        assertEquals("E026", report.rejected.first().code)
    }

    @Test
    fun aConstructorThatTakesValuesTheDriverDoesNotGiveIsTold() {
        val (feedback, report) = told(code("class Tally {\n    int count;\n\n    Tally(int start) {\n        count = start;\n    }\n\n    void hit() {\n        count = count + 1;\n    }\n\n    int total() {\n        return count;\n    }\n}"))
        assertEquals("wrong-constructor", feedback.misconceptionId)
        assertEquals(
            "three hits makes an object with values that no constructor of yours takes. Check how many there are and their types.",
            feedback.why,
        )
        assertEquals("E009", report.rejected.first().code)
    }

    @Test
    fun aMethodWithTheWrongNumberOfValuesIsToldItDoesNotFit() {
        val (feedback, _) = told(code("class Tally {\n    int count = 0;\n\n    void hit(int by) {\n        count = count + by;\n    }\n\n    int total() {\n        return count;\n    }\n}"))
        assertEquals("wrong-parameters", feedback.misconceptionId)
    }

    @Test
    fun aMethodThatPrintsInsteadOfGivingTheCountBackIsToldTheTestsNeedAValue() {
        val (feedback, report) = told(code("class Tally {\n    int count = 0;\n\n    void hit() {\n        count = count + 1;\n    }\n\n    void total() {\n        System.out.println(count);\n    }\n}"))
        assertEquals("prints-instead-of-returns", feedback.misconceptionId)
        assertEquals("E008", report.rejected.first().code)
    }

    @Test
    fun aMethodThatGivesBackAnotherKindOfValueIsToldTheTestNeedsAnotherKind() {
        // t1 to t3 only print what total() gives back, so a text goes through them. t4 keeps it in an int.
        val (feedback, report) = told(code("class Tally {\n    int count = 0;\n\n    void hit() {\n        count = count + 1;\n    }\n\n    String total() {\n        return \"\" + count;\n    }\n}"))
        assertEquals("wrong-return-type", feedback.misconceptionId)
        assertEquals(write.tests.first { it.id == "t4" }, report.rejectedTest)
        assertEquals("E003", report.rejected.first().code)
    }

    @Test
    fun aPrivateMethodIsToldTheTestCannotReachIt() {
        val (feedback, report) = told(code("class Tally {\n    int count = 0;\n\n    void hit() {\n        count = count + 1;\n    }\n\n    private int total() {\n        return count;\n    }\n}"))
        assertEquals("private-member", feedback.misconceptionId)
        assertEquals("three hits uses something that is private. The test is outside your class, so it cannot reach it.", feedback.why)
        assertEquals("E019", report.rejected.first().code)
    }

    @Test
    fun aFieldTheDriverReadsThatTheClassLacksIsToldThereIsNoFieldWithThatName() {
        val tests = listOf(TestCase(id = "x1", driver = listOf("Score s = new Score();", "System.out.println(s.points);"), show = "points", example = true))
        val reference = code("class Score {\n    int points = 4;\n}")
        val report = grader.runTests(lesson, WriteMode.TYPES, code("class Score {\n    int total = 4;\n}"), tests, reference)
        val feedback = grader.explain(lesson, report, emptyList(), reference, tests)
        assertEquals("no-such-field", feedback.misconceptionId)
        assertEquals("points needs a field that your class does not have. Check the name of the field and which class it is in.", feedback.why)
    }

    @Test
    fun aClassThatIsNotAKindOfTheOtherIsToldToCheckExtends() {
        val reference = code("class Animal {\n}\n\nclass Dog extends Animal {\n}")
        val tests = listOf(TestCase(id = "x1", driver = listOf("Animal a = new Dog();", "System.out.println(a != null);"), show = "a Dog as an Animal", example = true))
        val report = grader.runTests(lesson, WriteMode.TYPES, code("class Animal {\n}\n\nclass Dog {\n}"), tests, reference)
        val feedback = grader.explain(lesson, report, emptyList(), reference, tests)
        assertEquals("not-a-kind-of", feedback.misconceptionId)
        assertEquals("a Dog as an Animal needs one of your classes to be a kind of another. Check extends and implements.", feedback.why)
    }

    @Test
    fun aParentWhereAChildIsNeededIsToldTheKindOfValueIsWrong() {
        val reference = code("class Animal {\n}\n\nclass Dog extends Animal {\n    Dog self() { return this; }\n}")
        val learner = code("class Animal {\n}\n\nclass Dog extends Animal {\n    Animal self() { return this; }\n}")
        val tests = listOf(TestCase(id = "x1", driver = listOf("Dog d = new Dog();", "Dog e = d.self();", "System.out.println(e == d);"), show = "self()", example = true))
        val report = grader.runTests(lesson, WriteMode.TYPES, learner, tests, reference)
        assertEquals("E027", report.rejected.first().code)
        val feedback = grader.explain(lesson, report, emptyList(), reference, tests)
        assertEquals("wrong-return-type", feedback.misconceptionId)
    }

    @Test
    fun anErrorOnTheLearnersOwnLineIsNotTakenForADriverLineMistake() {
        val report = runWrite(code("class Tally {\n    int count = \"x\";\n\n    void hit() {\n    }\n\n    int total() {\n        return count;\n    }\n}"))
        assertTrue(report.rejected.isNotEmpty())
        val feedback = explainWrite(report)
        assertNull(feedback.misconceptionId)
        assertNull(feedback.why)
        // It is on line 2 of the assembled program: line 2 of the learner's code, because the classes come first.
        assertEquals(2, report.rejected.first().span.startLine)
    }

    // ---- The Fix ----

    @Test
    fun theFixFailsBeforeTheChangeAndPassesAfterIt() {
        val buggy = runFix(fix.code)
        assertFalse(buggy.passed)
        assertEquals(listOf("5\n", "0\n", "5\n"), buggy.results.map { it.expected })
        assertEquals(listOf("0\n", "0\n", "0\n"), buggy.results.map { it.actual })
        assertEquals(listOf(false, true, false), buggy.results.map { it.passed })
        assertTrue(runFix(fix.fixed).passed)
    }

    @Test
    fun theFixAlsoTellsADriverLineMistake() {
        val report = runFix(code("class Scores {\n    int points = 0;\n}"))
        val feedback = grader.explain(lesson, report, emptyList(), fix.fixed, fix.tests)
        assertEquals("no-such-class", feedback.misconceptionId)
        assertEquals("add(5) needs a class that was not found. Check the name of your class.", feedback.why)
    }
}
