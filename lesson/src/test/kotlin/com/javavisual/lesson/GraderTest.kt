package com.javavisual.lesson

import com.javavisual.lesson.engine.Feedback
import com.javavisual.lesson.engine.TestReport
import com.javavisual.lesson.engine.find
import com.javavisual.lesson.engine.traceTable
import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.model.Hit
import com.javavisual.lesson.model.StepRef
import com.javavisual.lesson.model.TestCase
import com.javavisual.trace.DiagnosticKind
import com.javavisual.trace.Event
import com.javavisual.trace.LimitKind
import com.javavisual.trace.Outcome
import com.javavisual.trace.WriteMode
import com.javavisual.trace.viz.VizSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Grading on the example lesson, Day 27: the number triangle. */
class GraderTest {
    private val lesson = TestLessons.example
    private val grader = TestLessons.grader
    private val write = lesson.write
    private val fix = lesson.fix

    private fun runWrite(code: List<String>): TestReport = grader.runTests(lesson, write.mode, code, write.tests, write.solution)

    private fun explainWrite(report: TestReport): Feedback = grader.explain(lesson, report, write.mutants, write.solution, write.tests)

    /** The solution with one line replaced. [line] counts from 1. */
    private fun solutionWith(line: Int, text: String): List<String> = write.solution.toMutableList().also { it[line - 1] = text }

    // ---- Write: the checks of the milestone ----

    @Test
    fun aCorrectSolutionPassesAllFiveTests() {
        val report = runWrite(write.solution)
        assertTrue(report.passed)
        assertEquals(listOf("t1", "t2", "t3", "t4", "t5"), report.results.map { it.testId })
        assertTrue(report.results.all { it.passed && it.expected == it.actual })
        assertEquals("1 \n1 2 \n1 2 3 \n", report.results[0].expected)
        assertEquals("", report.results[3].expected)
    }

    @Test
    fun anotherCorrectSolutionPassesToo() {
        // A while loop, and no blank at the end of a row.
        val code = listOf(
            "int i = 1;",
            "while (i <= n) {",
            "    for (int j = 1; j <= i; j++) {",
            "        System.out.print(j);",
            "        if (j < i) {",
            "            System.out.print(\" \");",
            "        }",
            "    }",
            "    System.out.println();",
            "    i++;",
            "}",
        )
        assertTrue(runWrite(code).passed)
        // The same code fails when blanks at the end of a line count.
        val strict = grader.runTests(lesson, write.mode, code, write.tests, write.solution, strictWhitespace = true)
        assertFalse(strict.passed)
        assertEquals(listOf(false, false, false, true, false), strict.results.map { it.passed })
    }

    @Test
    fun eachOfTheFiveMutantsIsRecognisedAndReturnsItsWhy() {
        assertEquals(5, write.mutants.size)
        for (mutant in write.mutants) {
            val code = Misconceptions.mutate(write.solution, mutant)!!
            val report = runWrite(code)
            assertFalse(mutant.id, report.passed)
            assertTrue(mutant.id, report.rejected.isEmpty())
            val feedback = explainWrite(report)
            assertEquals(mutant.id, mutant.why, feedback.why)
            assertEquals(mutant.id, feedback.misconceptionId)
            assertNotNull(mutant.id, feedback.replay)
            assertNotNull(mutant.id, feedback.diff)
        }
    }

    @Test
    fun theInnerLimitMistakeReplaysTheFirstWrongCharacter() {
        // Acceptance check of M9: j <= n instead of j <= i.
        val report = runWrite(solutionWith(2, "    for (int j = 1; j <= n; j++) {"))
        assertEquals(listOf(false, false, true, true, false), report.results.map { it.passed })
        val feedback = explainWrite(report)
        assertEquals("Every row shows all n numbers. The inner limit must be i, the row number.", feedback.why)
        assertEquals("Line 1, position 3: expected the line to end, but your code printed \"2\".", feedback.headline)

        val replay = feedback.replay!!
        assertTrue("it is the learner's own run", replay.trace === report.results[0].trace)
        assertEquals(Event.Print("2 "), replay.trace.steps[replay.stepIndex].event)
        assertEquals(1, feedback.diff!!.line)
        assertEquals(3, feedback.diff!!.column)
        assertEquals("1 \n1 2 \n1 2 3 \n", feedback.diff!!.expected)
        assertEquals("1 2 3 \n1 2 3 \n1 2 3 \n", feedback.diff!!.actual)
        // The lesson's line numbers do not fit the learner's code: the views are picked from the run.
        assertTrue(replay.viz.any { it is VizSpec.CounterGrid })
        assertFalse(replay.hideSource)
    }

    @Test
    fun anEndlessLoopYieldsInfiniteLoop() {
        // j++ removed.
        val report = runWrite(solutionWith(2, "    for (int j = 1; j <= i; ) {"))
        assertFalse(report.passed)
        val first = report.results[0]
        assertEquals(Outcome.LimitHit(LimitKind.STEPS), first.trace!!.outcome)
        // With no rows the loop is never reached.
        assertTrue(report.results[3].passed)

        val feedback = explainWrite(report)
        assertEquals("infinite-loop", feedback.misconceptionId)
        assertEquals("j <= i never becomes false. Nothing in the loop changes it.", feedback.why)
        assertEquals("The program did not stop.", feedback.headline)
        assertNull(feedback.diff)
        val step = feedback.replay!!.trace.steps[feedback.replay!!.stepIndex]
        // The inner loop is on line 5 (after the wrapper and "int n = 3;"), and this is its third round.
        val position = step.frames.last().loops.last()
        assertEquals(5, position.loopLine)
        assertEquals(3, position.iteration)
    }

    @Test
    fun scannerCodeYieldsARejectedReportWithAnUnsupportedDiagnostic() {
        val code = listOf("java.util.Scanner in = new java.util.Scanner(System.in);", "int rows = in.nextInt();") + write.solution
        val report = runWrite(code)
        assertFalse(report.passed)
        assertTrue(report.results.isEmpty())
        assertTrue(report.rejected.isNotEmpty())
        assertTrue(report.rejected.all { it.kind == DiagnosticKind.UNSUPPORTED })
        assertEquals("Scanner (keyboard input)", report.rejected[0].feature)
        // Nothing ran, so there is nothing to replay: the message is the diagnostic's.
        val feedback = explainWrite(report)
        assertEquals("Not supported yet: Scanner (keyboard input).", feedback.headline)
        assertNull(feedback.replay)
        assertNull(feedback.why)
    }

    @Test
    fun aSyntaxErrorIsRejectedOnTheLineOfTheAssembledProgram() {
        val report = runWrite(solutionWith(3, "        System.out.print(j + \" \")"))
        assertEquals("S001", report.rejected.single().code)
        // Line 3 of the code is line 6 of the program: two wrapper lines and "int n = 3;" come first.
        assertEquals(6, report.rejected.single().span.startLine)
    }

    // ---- Write: other failures ----

    @Test
    fun aCrashReplaysTheStepThatThrew() {
        val code = listOf("int rows = n / (n - n);") + write.solution
        val report = runWrite(code)
        val feedback = explainWrite(report)
        assertEquals("crash-arithmetic", feedback.misconceptionId)
        assertEquals(TestLessons.generic.rules.first { it.id == "crash-arithmetic" }.text, feedback.why)
        assertEquals("The program crashed on line 4.", feedback.headline)
        val step = feedback.replay!!.trace.steps[feedback.replay!!.stepIndex]
        assertTrue(step.event is Event.Throw)
    }

    @Test
    fun aMistakeThatIsNoMutantGetsAGenericRule() {
        // No blank between the numbers.
        val spacing = explainWrite(runWrite(solutionWith(3, "        System.out.print(j);")))
        assertEquals("spacing-only", spacing.misconceptionId)
        assertEquals(TestLessons.generic.rules.first { it.id == "spacing-only" }.text, spacing.why)
        assertEquals("Line 2, position 2: expected \" \", but your code printed \"2\".", spacing.headline)

        // The whole triangle twice.
        val twice = explainWrite(runWrite(write.solution + write.solution))
        assertEquals("output-too-long", twice.misconceptionId)
        assertEquals("Line 4, position 1: expected the output to end, but your code printed \"1\".", twice.headline)
        assertTrue(twice.why!!, twice.why!!.endsWith("A loop runs too long."))

        // Nothing at all.
        val nothing = explainWrite(runWrite(listOf("int x = n;")))
        assertEquals("nothing-printed", nothing.misconceptionId)
        assertEquals("Line 1, position 1: expected \"1\", but your output ended.", nothing.headline)
        assertEquals(nothing.replay!!.trace.steps.lastIndex, nothing.replay!!.stepIndex)
    }

    @Test
    fun theTooLongSentenceNamesALoopOnlyWhenTheProgramHasOne() {
        val rule = TestLessons.generic.rules.first { it.id == "output-too-long" }
        assertTrue("loop" !in rule.text)
        // Everything expected, then one more line, printed by lines with no loop of their own.
        val expected = explainWrite(runWrite(write.solution + "System.out.println(\"more\");")).let { it }
        assertEquals("output-too-long", expected.misconceptionId)
        assertTrue("the solution has loops", expected.why!!.endsWith("A loop runs too long."))
        val straight = runWrite(listOf("System.out.println(\"1\"); // for while do", "System.out.println(\"1 2\");", "System.out.println(\"1 2 3\");", "System.out.println(\"do it for a while\");"))
        val told = explainWrite(straight)
        assertEquals("output-too-long", told.misconceptionId)
        assertEquals(rule.text, told.why)
    }

    @Test
    fun aMistakeNobodyForesawStillGetsTheFirstDifference() {
        // Counts down in every row.
        val feedback = explainWrite(runWrite(solutionWith(2, "    for (int j = i; j >= 1; j--) {")))
        assertNull(feedback.why)
        assertNull(feedback.misconceptionId)
        assertEquals("Line 2, position 1: expected \"1\", but your code printed \"2\".", feedback.headline)
        assertEquals(Event.Print("2 "), feedback.replay!!.trace.steps[feedback.replay!!.stepIndex].event)
    }

    @Test
    fun aRowThatEndsEarlyIsDescribedAsSuch() {
        // Row i shows 1 to i - 1, so row 2 ends after "1 ".
        val report = runWrite(solutionWith(2, "    for (int j = 1; j < i; j++) {"))
        val feedback = explainWrite(report)
        assertEquals("inner-stops-early", feedback.misconceptionId)
        assertEquals("Line 1, position 1: expected \"1\", but your code ended the line.", feedback.headline)
        assertEquals(Event.Print("\n"), feedback.replay!!.trace.steps[feedback.replay!!.stepIndex].event)
    }

    // ---- Write: two-line mutants, on Day 24's rectangle of stars ----

    private val day24 = TestLessons.day24

    private fun explainRectangle(vararg code: String): Feedback {
        val write = day24.write
        val report = grader.runTests(day24, write.mode, code.toList(), write.tests, write.solution)
        assertFalse(report.passed)
        return grader.explain(day24, report, write.mutants, write.solution, write.tests)
    }

    @Test
    fun bothLimitsSwappedIsRecognisedAsOneMistake() {
        // The learner's own code: other counter names, a while loop outside. Only the outputs are compared.
        val feedback = explainRectangle(
            "int line = 1;",
            "while (line <= cols) {",
            "    for (int star = 1; star <= rows; star++) {",
            "        System.out.print(\"*\");",
            "    }",
            "    System.out.println();",
            "    line++;",
            "}",
        )
        val mutant = day24.write.mutants.first { it.id == "limits-swapped" }
        assertEquals("limits-swapped", feedback.misconceptionId)
        assertEquals(mutant.why, feedback.why)
        // 3 rows of 4 were asked for; 4 rows of 3 came out: the first line ends one star early.
        assertEquals("Line 1, position 4: expected \"*\", but your code ended the line.", feedback.headline)
        assertEquals(Event.Print("\n"), feedback.replay!!.trace.steps[feedback.replay!!.stepIndex].event)
        assertEquals("****\n****\n****\n", feedback.diff!!.expected)
        assertEquals("***\n***\n***\n***\n", feedback.diff!!.actual)
    }

    @Test
    fun oneSwappedLimitIsStillToldApartFromBoth() {
        val outer = explainRectangle(
            "for (int i = 1; i <= cols; i++) {",
            "    for (int j = 1; j <= cols; j++) {",
            "        System.out.print(\"*\");",
            "    }",
            "    System.out.println();",
            "}",
        )
        assertEquals("outer-uses-cols", outer.misconceptionId)
        val inner = explainRectangle(
            "for (int i = 1; i <= rows; i++) {",
            "    for (int j = 1; j <= rows; j++) {",
            "        System.out.print(\"*\");",
            "    }",
            "    System.out.println();",
            "}",
        )
        assertEquals("inner-uses-rows", inner.misconceptionId)
    }

    @Test
    fun theLineBreakInsideTheInnerLoopIsRecognisedAsOneMistake() {
        // println() on a line of its own inside the inner loop, and none after it.
        val feedback = explainRectangle(
            "for (int i = 1; i <= rows; i++) {",
            "    for (int j = 1; j <= cols; j++) {",
            "        System.out.print(\"*\");",
            "        System.out.println();",
            "    }",
            "}",
        )
        val mutant = day24.write.mutants.first { it.id == "println-in-inner-loop" }
        assertEquals("println-in-inner-loop", feedback.misconceptionId)
        assertEquals(mutant.why, feedback.why)
        assertEquals("Line 1, position 2: expected \"*\", but your code ended the line.", feedback.headline)
        assertEquals(Event.Print("\n"), feedback.replay!!.trace.steps[feedback.replay!!.stepIndex].event)

        // println("*") with the line break after the inner loop kept is the other mistake: an empty line after every row.
        val perStar = explainRectangle(
            "for (int i = 1; i <= rows; i++) {",
            "    for (int j = 1; j <= cols; j++) {",
            "        System.out.println(\"*\");",
            "    }",
            "    System.out.println();",
            "}",
        )
        assertEquals("println-per-star", perStar.misconceptionId)
    }

    @Test
    fun explainNeedsAFailingTest() {
        assertThrows(IllegalArgumentException::class.java) { explainWrite(runWrite(write.solution)) }
    }

    // ---- Fix ----

    @Test
    fun theBuggyCodeFailsAndTheFixedCodePasses() {
        val buggy = grader.runTests(lesson, fix.mode, fix.code, fix.tests, fix.fixed)
        assertFalse(buggy.passed)
        // With one row the bug does not show.
        assertEquals(listOf(false, false, true), buggy.results.map { it.passed })
        assertEquals("*\n**\n***\n****\n", buggy.results[0].expected)
        assertEquals("****\n***\n**\n*\n", buggy.results[0].actual)

        val feedback = grader.explain(lesson, buggy, emptyList(), fix.fixed, fix.tests)
        assertEquals("Line 1, position 2: expected the line to end, but your code printed \"*\".", feedback.headline)
        assertNotNull(feedback.replay)

        assertTrue(grader.runTests(lesson, fix.mode, fix.fixed, fix.tests, fix.fixed).passed)
        // The fix the acceptance check of M9 types in.
        val learner = fix.code.toMutableList().also { it[1] = "    for (int j = 1; j <= i; j++) {" }
        assertTrue(grader.runTests(lesson, fix.mode, learner, fix.tests, fix.fixed).passed)
    }

    // ---- Predict ----

    @Test
    fun theRightAnswerIsCorrectHoweverItsLineEndsAreTyped() {
        val p1 = lesson.predict[0]
        assertNull(grader.gradePredict(lesson, p1, "1\n22\n333"))
        assertNull(grader.gradePredict(lesson, p1, "1\n22\n333\n"))
        assertNull(grader.gradePredict(lesson, p1, "1 \n22\n333\n\n"))
        assertNull(grader.gradePredict(lesson, lesson.predict[1], "10"))
        assertNull(grader.gradePredict(lesson, lesson.predict[1], " 10 "))
        assertNull(grader.gradePredict(lesson, lesson.predict[2], "\n*\n**\n***"))
    }

    @Test
    fun aForeseenWrongAnswerGetsItsWhyAndItsReplayStep() {
        // Acceptance check of M8: choosing 1 / 12 / 123.
        val p1 = lesson.predict[0]
        val feedback = grader.gradePredict(lesson, p1, "1\n12\n123")!!
        assertEquals("That would be print(j). This prints i, and i stays the same for a whole row.", feedback.why)
        assertEquals("p1.wrong1", feedback.misconceptionId)
        assertEquals("That is not what this program prints.", feedback.headline)
        assertNull("the answer is never given away", feedback.diff)
        val replay = feedback.replay!!
        assertEquals(p1.viz, replay.viz)
        // The step that prints the second 2.
        val step = replay.trace.steps[replay.stepIndex]
        assertEquals(Event.Print("2"), step.event)
        assertEquals("1\n22", replay.trace.stdout.substring(0, step.outLen))

        val third = grader.gradePredict(lesson, p1, "123\n123\n123\n")!!
        assertEquals(p1.wrong[2].why, third.why)
        assertEquals("p1.wrong3", third.misconceptionId)
    }

    @Test
    fun theTriangleWithoutItsEmptyFirstLineIsExplained() {
        // Acceptance check of M8, predict 3.
        val p3 = lesson.predict[2]
        val feedback = grader.gradePredict(lesson, p3, "*\n**\n***")!!
        assertEquals(p3.wrong[1].why, feedback.why)
        assertEquals(feedback.replay!!.trace.find(StepRef(line = 7, hit = Hit.Nth(1))), feedback.replay!!.stepIndex)
    }

    @Test
    fun anAnswerNobodyForesawReplaysTheFirstCharacterItGetsWrong() {
        val p1 = lesson.predict[0]
        // Right up to the last character of row 3.
        val feedback = grader.gradePredict(lesson, p1, "1\n22\n33")!!
        assertNull(feedback.why)
        assertNull(feedback.misconceptionId)
        val replay = feedback.replay!!
        val step = replay.trace.steps[replay.stepIndex]
        assertEquals(Event.Print("3"), step.event)
        assertEquals("1\n22\n333", replay.trace.stdout.substring(0, step.outLen))

        // More than the program prints: the end of the run shows that nothing follows.
        val longer = grader.gradePredict(lesson, p1, "1\n22\n333\n4444")!!
        val last = longer.replay!!.trace.steps[longer.replay!!.stepIndex]
        assertEquals(false, (last.event as Event.Condition).result)
    }

    @Test
    fun aCountQuestionComparesTheNumber() {
        val p2 = lesson.predict[1]
        val sixteen = grader.gradePredict(lesson, p2, "16")!!
        assertEquals(p2.wrong[0].why, sixteen.why)
        assertEquals("That is not how many times it runs.", sixteen.headline)

        val seven = grader.gradePredict(lesson, p2, "7")!!
        assertNull(seven.why)
        // The first run of the line that is counted.
        assertEquals(seven.replay!!.trace.find(StepRef(line = 6)), seven.replay!!.stepIndex)
        assertNotNull(grader.gradePredict(lesson, p2, ""))
    }

    @Test
    fun aVariableQuestionComparesTheValue() {
        val day24 = TestLessons.day24
        val p2 = day24.predict[1]
        assertNull(grader.gradePredict(day24, p2, "15"))
        val eight = grader.gradePredict(day24, p2, "8")!!
        assertEquals(p2.wrong[0].why, eight.why)
        assertEquals("That is not the value of count.", eight.headline)
        val other = grader.gradePredict(day24, p2, "12")!!
        assertNull(other.why)
        assertEquals(other.replay!!.trace.steps.lastIndex, other.replay!!.stepIndex)
    }

    // ---- Trace table ----

    private val table = lesson.trace[0]
    private val correctCells = traceTable(table, TestLessons.trace(table.program)).cells

    private fun cellsWith(row: Int, column: Int, value: String): List<List<String>> =
        correctCells.mapIndexed { r, cells -> cells.mapIndexed { c, cell -> if (r == row && c == column) value else cell } }

    @Test
    fun aTableWithEveryCellRightIsCorrect() {
        assertNull(grader.gradeTrace(lesson, table, correctCells))
        assertNull(grader.gradeTrace(lesson, table, correctCells.map { row -> row.map { " $it " } }))
    }

    @Test
    fun aWrongCellReportsTheRightRow() {
        // Acceptance check of M8: a wrong j in row 3.
        val feedback = grader.gradeTrace(lesson, table, cellsWith(2, 1, "1"))!!
        assertEquals("Row 3, column j is not right.", feedback.headline)
        assertEquals("j goes back to 1 each time i changes.", feedback.why)
        assertNull(feedback.diff)
        // No correct value is in the message.
        assertFalse("2" in feedback.headline.removePrefix("Row 3"))

        val replay = feedback.replay!!
        val key = traceTable(table, replay.trace)
        assertEquals(key.rowSteps[2], replay.stepIndex)
        assertEquals(table.viz, replay.viz)
        // That step is the third run of line 6, where j is 2.
        val step = replay.trace.steps[replay.stepIndex]
        assertEquals(6, step.line)
        assertEquals(replay.trace.find(StepRef(line = 6, hit = Hit.Nth(3))), replay.stepIndex)
    }

    @Test
    fun theFirstWrongCellInReadingOrderDecides() {
        val cells = cellsWith(4, 0, "9").mapIndexed { r, row -> if (r == 1) listOf(row[0], row[1], "7") else row }
        val feedback = grader.gradeTrace(lesson, table, cells)!!
        assertEquals("Row 2, column count is not right.", feedback.headline)
        assertEquals("count goes up once per inner step, not once per row.", feedback.why)
    }

    @Test
    fun anEmptyOrMissingCellIsWrong() {
        assertEquals("Row 1, column i is not right.", grader.gradeTrace(lesson, table, emptyList())!!.headline)
        assertEquals("Row 6, column count is not right.", grader.gradeTrace(lesson, table, cellsWith(5, 2, ""))!!.headline)
        assertEquals("Row 6, column i is not right.", grader.gradeTrace(lesson, table, correctCells.dropLast(1))!!.headline)
    }

    // ---- Write in file mode: the learner writes the whole file, a test gives the inputs ----

    private fun fileOf(vararg body: String): List<String> =
        listOf("public class Main {", "    public static void main(String[] args) {") + body.map { "        $it" } + listOf("    }", "}")

    /** Day 27 asked the way the last lesson of a stage asks: the same triangle, as a whole file. */
    private val fileSolution = fileOf("int n = 1;", *write.solution.toTypedArray())
    private val fileTests = listOf(
        TestCase("t1", inputs = mapOf("n" to "3"), example = true),
        TestCase("t2", inputs = mapOf("n" to "5")),
        TestCase("t3", inputs = mapOf("n" to "0"), edge = "zero rows"),
    )
    private val fileLesson = lesson.copy(write = write.copy(mode = WriteMode.FILE, tests = fileTests, solution = fileSolution, mutants = emptyList()))

    private fun runFile(code: List<String>): TestReport = grader.runTests(fileLesson, WriteMode.FILE, code, fileTests, fileSolution)

    @Test
    fun aFileIsRunWithTheInputsOfEachTest() {
        // The learner's own starting value does not matter.
        val report = runFile(fileOf("int n = 99;", *write.solution.toTypedArray()))
        assertTrue(report.passed)
        assertEquals("1 \n1 2 \n1 2 3 \n", report.results[0].expected)
        assertEquals(5, report.results[1].actual.lines().count { it.isNotEmpty() })
        assertEquals("", report.results[2].actual)
        // The run shows the value the test gave.
        assertTrue("int n = 5;" in report.results[1].trace!!.source)
    }

    @Test
    fun aFileWithoutTheInputVariableIsToldWhatMainMustDeclare() {
        val code = fileOf("int rows = 3;", *write.solution.map { it.replace("<= n", "<= rows") }.toTypedArray())
        val report = runFile(code)
        assertFalse(report.passed)
        assertEquals("H001", report.rejected.single().code)
        assertTrue(report.results.isEmpty())
        // The report says what was rejected, and with which test.
        assertEquals(code.joinToString("\n", postfix = "\n"), report.rejectedIn!!.source)
        assertEquals(fileTests[0], report.rejectedTest)

        val feedback = grader.explain(fileLesson, report, emptyList(), fileSolution, fileTests)
        assertEquals("The tests need a variable named n declared in main.", feedback.headline)
        assertEquals("main must declare a variable named n and give it a starting value.", feedback.why)
        assertEquals("input-variable-missing", feedback.misconceptionId)
        assertNull(feedback.replay)
        assertNull(feedback.diff)
    }

    @Test
    fun aRejectedProgramSaysWhereItWasRejected() {
        val report = runWrite(solutionWith(3, "        System.out.print(j + \" \")"))
        assertEquals(write.tests[0], report.rejectedTest)
        assertEquals(report.rejected.single().span.startLine, report.rejectedIn!!.editableFromLine + 2)
        // An error in the learner's own lines has no rule behind it: the message is all there is.
        val feedback = explainWrite(report)
        assertEquals(report.rejected.single().message, feedback.headline)
        assertNull(feedback.why)
        assertNull(feedback.misconceptionId)
    }
}
