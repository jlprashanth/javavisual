package com.javavisual.lesson

import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.eventName
import com.javavisual.lesson.engine.find
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.traceTable
import com.javavisual.lesson.load.LessonJson
import com.javavisual.lesson.model.InputKind
import com.javavisual.lesson.model.ProgramFrame
import com.javavisual.trace.viz.VizAutoSelect
import com.javavisual.trace.viz.VizSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Days 68 to 72 (M27), written to `docs/curriculum/stage-05.md`. The validator checks the form and
 * the JDK checks every output (V13); this holds what the specification says that no rule reads.
 *
 * M27 recounted P5's step counts on the interpreter's real traces: every count below is the real
 * one (and equals the specification's), and `noteLandings` and `replayLandings` hold the step each
 * note and each replay lands on in the real trace (each was read against the narration of its step),
 * so a change to the step rules that moves one shows here. The Predict answers, the trace tables,
 * the Fix and Write outputs and the mutants' failing tests are the specification's, made with the
 * JDK when it was written.
 */
class Stage5Days68To72Test {
    private val days = (6..10).map { TestLessons.lesson("java-s05-l%02d".format(it)) }
    private val grader = TestLessons.grader

    /** The step a note or a replay lands on: its index in the trace, its event and its line. */
    private data class Land(val step: Int, val event: String, val line: Int)

    private val stepCounts = listOf(
        Triple(listOf(7, 8, 22), listOf(8, 15), listOf(22)),
        Triple(listOf(11, 7, 8), listOf(8, 12), listOf(23)),
        Triple(listOf(14, 10, 9), listOf(12, 9), listOf(17)),
        Triple(listOf(12, 14, 22), listOf(26, 12), listOf(32)),
        Triple(listOf(8, 10, 8), listOf(11, 7), listOf(21)),
    )

    private val noteLandings = listOf(
        listOf(Land(2, "Call", 2), Land(3, "Declare", 3), Land(5, "Print", 10), Land(5, "Assign", 9), Land(9, "Declare", 4), Land(19, "Print", 8)),
        listOf(Land(3, "Call", 2), Land(6, "Assign", 5), Land(9, "Print", 13), Land(3, "Assign", 3), Land(5, "Print", 10), Land(5, "Assign", 9)),
        listOf(Land(6, "Print", 3), Land(7, "Return", 4), Land(10, "Print", 15), Land(3, "Call", 2), Land(8, "Print", 20), Land(2, "Call", 2), Land(3, "Return", 3), Land(5, "Return", 8)),
        listOf(Land(9, "Return", 8), Land(10, "Condition", 6), Land(11, "Return", 11), Land(18, "Return", 9), Land(19, "Condition", 14)),
        listOf(Land(1, "Call", 2), Land(4, "Call", 6), Land(5, "Call", 2), Land(7, "Return", 7), Land(1, "Call", 2), Land(4, "Call", 6)),
    )

    private val replayLandings = listOf(
        listOf(Land(6, "Print", 10), Land(5, "Declare", 9), Land(6, "Declare", 3)),
        listOf(Land(6, "Print", 10), Land(4, "Print", 4), Land(10, "Print", 11), Land(10, "Print", 11)),
        listOf(Land(4, "Print", 3), Land(9, "Print", 3), Land(4, "Call", 2), Land(7, "Print", 11)),
        listOf(Land(22, "Return", 8), Land(8, "Return", 5), Land(8, "Return", 3), Land(2, "Return", 3)),
        listOf(Land(7, "Call", 2), Land(4, "Call", 6), Land(2, "Return", 3), Land(4, "Return", 7)),
    )

    private val predictAnswers = listOf(
        listOf("7 9", "3"),
        listOf("12\n4", "1 21"),
        listOf("1\n2\n3\n2", "13"),
        listOf("true false", "true false false"),
        listOf("one 5\ntwo 5 6\none 11", "4 4.5"),
    )

    private val traceCells = listOf(
        listOf(listOf("1", "2"), listOf("2", "4"), listOf("3", "8"), listOf("4", "16")),
        listOf(listOf("1", "6"), listOf("11", "6"), listOf("11", "16"), listOf("32", "16")),
        listOf(listOf("2", "3", "6"), listOf("2", "4", "8"), listOf("3", "4", "12")),
        listOf(listOf("7531", "1"), listOf("753", "3"), listOf("75", "5"), listOf("7", "7"), listOf("3749", "9"), listOf("374", "4")),
        listOf(listOf("40", "0"), listOf("40", "70"), listOf("70", "70"), listOf("70", "85")),
    )

    /** Per Fix test: what the fixed code prints, and what the planted bug prints (null: it passes). */
    private val fixOutputs = listOf(
        listOf("1 3 6 10\n" to "1 2 3 4\n", "1\n" to null, "1 3 6 10 15 21\n" to "1 2 3 4 5 6\n"),
        listOf("40\n" to "4096\n", "0\n" to "57\n", "1234\n" to "123456\n"),
        listOf("90\n" to "-1149\n", "60\n" to null, "30\n" to "-383\n"),
        listOf("false\n" to "true\n", "true\n" to null, "false false\n" to "false true\n"),
        listOf("9\n" to "5\n", "9\n" to null, "7 3\n" to "7 2\n"),
    )

    private val writeOutputs = listOf(
        listOf("24\n", "7\n", "0\n", "1\n", "81\n", "30 352\n"),
        listOf("4\n", "7\n", "1\n", "9\n", "5 582\n", "9\n"),
        listOf("true\n", "true\n", "false\n", "130\n", "false\n", "true\n", "25 false\n"),
        listOf("true\n", "true\n", "false\n", "false\n", "true\n", "false\n", "false true\n"),
        listOf("12\n", "10\n", "5\n", "0\n", "0\n", "21\n", "55\n"),
    )

    private val mutantFails = listOf(
        mapOf("starts-at-0" to listOf("t1", "t2", "t4", "t5", "t6"), "no-brackets" to listOf("t1", "t5", "t6"), "adds" to listOf("t1", "t2", "t3", "t4", "t5", "t6"), "skips-first" to listOf("t1", "t2", "t5", "t6")),
        mapOf("over-10" to listOf("t3"), "to-zero" to listOf("t1", "t2", "t3", "t4", "t5", "t6"), "last-digit" to listOf("t1", "t3", "t5", "t6"), "two-left" to listOf("t1", "t3", "t4", "t5", "t6")),
        mapOf("if-once" to listOf("t1", "t6"), "inverted" to listOf("t1", "t2", "t3", "t5", "t6", "t7"), "assign" to listOf("t4"), "doubles" to listOf("t1", "t4", "t6", "t7")),
        mapOf("allows-equal" to listOf("t3"), "decreasing" to listOf("t1", "t4", "t5", "t6", "t7"), "whole-rest" to listOf("t1", "t5"), "answer-false" to listOf("t1", "t2", "t5", "t7")),
        mapOf("one-short" to listOf("t1", "t2", "t3", "t6", "t7"), "from-one" to listOf("t1", "t3", "t4", "t6"), "starts-at-a" to listOf("t1", "t2", "t3", "t4", "t5", "t6", "t7"), "n-minus-1" to listOf("t2", "t6", "t7")),
    )

    // ---- The lessons ----

    @Test
    fun theHeadsDaysAndWarmUpsAreTheOnesOfTheSpecification() {
        assertEquals(listOf("Scope", "Pass-by-value", "Methods calling methods", "boolean methods and early return", "Overloading"), days.map { it.title })
        assertEquals((68..72).toList(), days.map { it.day })
        assertEquals(listOf(5), days.map { it.stage }.distinct())
        assertEquals(
            listOf(
                "java-s05-l05" to "p1", "java-s05-l06" to "p1", "java-s05-l07" to "p2", "java-s05-l08" to "p2", "java-s05-l09" to "p2",
            ),
            days.map { d -> d.warmup!!.let { it.lesson to it.item } },
        )
        assertEquals(listOf(20, 20, 25, 25, 20), days.map { it.minutes })
        assertEquals(listOf(3, 3, 3, 3, 3), days.map { it.watch.size })
        assertEquals(listOf(2, 2, 2, 2, 2), days.map { it.predict.size })
        assertEquals(listOf(1, 1, 1, 1, 1), days.map { it.trace.size })
        assertEquals(listOf(3, 3, 3, 3, 3), days.map { it.fix.tests.size })
        assertEquals(listOf(6, 6, 7, 7, 7), days.map { it.write.tests.size })
        assertEquals(listOf(4, 4, 4, 4, 4), days.map { it.write.mutants.size })
        assertEquals(List(5) { "functions" }, days.map { it.write.mode.name.lowercase() })
        // Day 69's bug (a returned value main does not store) can only be fixed in main, which is the read-only driver in functions mode.
        assertEquals(listOf("functions", "file", "functions", "functions", "functions"), days.map { it.fix.mode.name.lowercase() })
        // Each lesson marks exactly the Predict item the next lesson's warm-up names (Days 68 to 72 are the sources of Days 69 to 73).
        // Day 69 has two: `p2` is Day 70's warm-up and `p1` is Day 86's (marked by M31, as stage-06.md asks).
        assertEquals(listOf("p1", "p1, p2", "p2", "p2", "p2"), days.map { l -> l.predict.filter { it.warmupOk }.joinToString(", ") { it.id } })
    }

    @Test
    fun theLearnListShowsStageFiveAfterStageFourInOrder() {
        val course = LessonJson.parseCourse(TestLessons.courseText)
        val stage = course.stages.first { it.id == "s05" }
        assertEquals("s05", stage.id)
        assertEquals(5, stage.number)
        assertEquals("Methods and recursion", stage.title)
        assertEquals((1..10).map { "java-s05-l%02d".format(it) }, stage.lessons.take(10))
        assertEquals((1..72).toList(), course.lessonIds.take(72).map { TestLessons.lesson(it).day })
    }

    @Test
    fun everyWatchPredictAndTraceProgramIsAWholeFileWithStackFrames() {
        for (lesson in days) {
            val programs = lesson.watch.map { it.program to it.viz } + lesson.predict.map { it.program to it.viz } + lesson.trace.map { it.program to it.viz }
            for ((program, viz) in programs) {
                assertEquals(ProgramFrame.FILE, program.frame)
                assertEquals("${lesson.id}: public class Main { is line 1", "public class Main {", program.code.first())
                assertTrue("${lesson.id}: stack frames", VizSpec.StackFrames in viz)
            }
            assertTrue("${lesson.id}: the Fix shows stack frames", VizSpec.StackFrames in lesson.fix.viz)
            assertTrue("${lesson.id}: the Write shows stack frames", VizSpec.StackFrames in lesson.write.viz)
        }
    }

    // ---- The recount on the real interpreter ----

    @Test
    fun everyProgramTakesTheNumberOfStepsOfTheSpecification() {
        for ((lesson, counts) in days.zip(stepCounts)) {
            assertEquals("${lesson.id} watch", counts.first, lesson.watch.map { TestLessons.trace(it.program).steps.size })
            assertEquals("${lesson.id} predict", counts.second, lesson.predict.map { TestLessons.trace(it.program).steps.size })
            assertEquals("${lesson.id} trace", counts.third, lesson.trace.map { TestLessons.trace(it.program).steps.size })
        }
    }

    /** Output as the grader compares it: no trailing spaces on a line, no trailing empty lines. */
    private fun norm(text: String): String = text.lines().joinToString("\n") { it.trimEnd() }.trimEnd(Char(10))

    private fun landings(refs: List<com.javavisual.lesson.model.StepRef>, program: com.javavisual.lesson.model.Program): List<Land> {
        val trace = TestLessons.trace(program)
        return refs.map { ref ->
            val step = trace.steps[requireNotNull(trace.find(ref)) { "no step for $ref" }]
            Land(step.index, step.eventName, step.line)
        }
    }

    /** Where each Watch note lands, in the real trace. Every one was read against its text (M26). */
    @Test
    fun everyWatchNoteLandsOnTheStepItDescribes() {
        for ((lesson, expected) in days.zip(noteLandings)) {
            val actual = lesson.watch.flatMap { w -> landings(w.notes.map { it.at }, w.program) }
            assertEquals(lesson.id, expected, actual)
        }
    }

    /** Where each wrong answer's replay lands, in the real trace. */
    @Test
    fun everyReplayLandsOnTheStepWhereThatThinkingBreaks() {
        for ((lesson, expected) in days.zip(replayLandings)) {
            val actual = lesson.predict.flatMap { p -> landings(p.wrong.map { it.replay }, p.program) }
            assertEquals(lesson.id, expected, actual)
        }
    }

    @Test
    fun thePredictAnswersAreTheOnesTheWrongAnswersAreWrongAbout() {
        for ((lesson, expected) in days.zip(predictAnswers)) {
            val answers = lesson.predict.map { predictAnswer(it, TestLessons.trace(it.program)).trimEnd(Char(10)) }
            assertEquals(lesson.id, expected, answers)
        }
    }

    /** The trace rows are the steps the prompt names, and the cells are the specification's. */
    @Test
    fun theTraceTablesHoldTheValuesTheirColumnNotesTalkAbout() {
        for ((lesson, expected) in days.zip(traceCells)) {
            val item = lesson.trace[0]
            val key = traceTable(item, TestLessons.trace(item.program))
            assertEquals(lesson.id, expected, key.cells.map { row -> row.map { it.trim() } })
            assertTrue("${lesson.id}: 3 to 12 rows", key.cells.size in 3..12)
        }
    }

    /** Stage 5 rule: an answer of one line is typed, one of several lines is chosen. */
    @Test
    fun aOneLineAnswerIsTypedAndAMultiLineAnswerIsChosen() {
        for (lesson in days) {
            for (item in lesson.predict) {
                val answer = predictAnswer(item, TestLessons.trace(item.program)).trimEnd(Char(10))
                val expected = if (answer.contains(Char(10))) InputKind.CHOICE else InputKind.TEXT
                assertEquals("${lesson.id} ${item.id}", expected, item.input)
            }
            assertEquals("${lesson.id}: warm-up sources", if (lesson.day == 69) 2 else 1, lesson.predict.count { it.warmupOk })
        }
    }

    // ---- The Fix ----

    @Test
    fun theBuggyCodeOfEveryFixPrintsWhatTheSpecificationSaysAndTheFixedCodePasses() {
        for ((lesson, expected) in days.zip(fixOutputs)) {
            val fix = lesson.fix
            val buggy = grader.runTests(lesson, fix.mode, fix.code, fix.tests, fix.fixed)
            val fixed = grader.runTests(lesson, fix.mode, fix.fixed, fix.tests, fix.fixed)
            assertTrue("${lesson.id}: the fixed code passes every test", fixed.passed)
            assertEquals("${lesson.id}: what the fixed code prints", expected.map { norm(it.first) }, fixed.results.map { norm(it.actual) })
            assertEquals("${lesson.id}: what the planted bug prints", expected.map { norm(it.second ?: it.first) }, buggy.results.map { norm(it.actual) })
            assertEquals("${lesson.id}: the tests the planted bug fails", expected.map { it.second == null }, buggy.results.map { it.passed })
        }
    }

    // ---- The Write ----

    @Test
    fun theSolutionPrintsWhatTheSpecificationSaysOnEveryTest() {
        for ((lesson, expected) in days.zip(writeOutputs)) {
            val write = lesson.write
            val report = grader.runTests(lesson, write.mode, write.solution, write.tests, write.solution)
            assertTrue("${lesson.id}: the solution passes every test", report.passed)
            assertEquals(lesson.id, expected.map { norm(it) }, report.results.map { norm(it.expected) })
        }
    }

    /** Every mistake is recognised, fails the tests the specification names, and returns its own `why`. */
    @Test
    fun everyMutantFailsTheNamedTestsAndReturnsItsWhy() {
        for ((lesson, expected) in days.zip(mutantFails)) {
            val write = lesson.write
            assertEquals(lesson.id, expected.keys.toList(), write.mutants.map { it.id })
            for (mutant in write.mutants) {
                val code = Misconceptions.mutate(write.solution, mutant)!!
                val report = grader.runTests(lesson, write.mode, code, write.tests, write.solution)
                assertTrue("${lesson.id} ${mutant.id}: it compiles", report.rejected.isEmpty())
                assertEquals("${lesson.id} ${mutant.id}: the tests it fails", expected.getValue(mutant.id), report.results.filter { !it.passed }.map { it.testId })
                val feedback = grader.explain(lesson, report, write.mutants, write.solution, write.tests)
                assertEquals("${lesson.id} ${mutant.id}", mutant.why, feedback.why)
                assertEquals("${lesson.id} ${mutant.id}", mutant.id, feedback.misconceptionId)
            }
        }
    }

    /** Extra acceptance of M26 to M29: no Write prompt shows a method signature. */
    @Test
    fun noWritePromptShowsAMethodSignature() {
        val typedParameter = Regex("""\w+\s*\(\s*(int|double|boolean|String)\s+\w+""")
        for (lesson in days) {
            val prompt = lesson.write.prompt.joinToString(" ")
            for (line in lesson.write.prompt) {
                assertTrue("${lesson.id}: a prompt line is at most 50 characters: $line", line.length <= 50)
                assertFalse("${lesson.id}: $line shows a parameter type", typedParameter.containsMatchIn(line))
                for (word in listOf("static", "void", "public", "return type")) {
                    assertFalse("${lesson.id}: '$word' in $line", Regex("\\b${Regex.escape(word)}\\b").containsMatchIn(line))
                }
            }
            // The prompt names the method and says in words whether it prints, gives back or answers.
            assertTrue("${lesson.id}: says what comes out: $prompt", listOf("prints", "gives back", "answers whether").any { it in prompt })
            // No header of the solution's methods appears in a prompt line (V35 reads the same).
            for (header in lesson.write.solution.filter { it.startsWith("static ") && it.endsWith("{") }) {
                assertFalse("${lesson.id}: the header ${header.trimEnd('{').trim()}", header.trimEnd('{').trim() in prompt)
            }
        }
    }

    // ---- The mistakes a typed driver line catches (M25 found that println(add(2)) takes any value) ----

    private fun rejectedOnTheDriver(lesson: com.javavisual.lesson.model.Lesson, code: List<String>): com.javavisual.lesson.engine.Feedback {
        val report = grader.runTests(lesson, lesson.write.mode, code, lesson.write.tests, lesson.write.solution)
        assertTrue("${lesson.id}: the program is rejected", report.rejected.isNotEmpty())
        assertTrue(report.results.isEmpty())
        // The error is on the driver line, which is in main, not on the learner's lines.
        assertTrue("${lesson.id}: the error is below the learner's lines", report.rejected.first().span.startLine > code.size + 1)
        return grader.explain(lesson, report, lesson.write.mutants, lesson.write.solution, lesson.write.tests)
    }

    /** Each Write that gives back a value has a test whose driver stores it in a variable of its type. */
    @Test
    fun everyWriteThatGivesBackAValueHasATypedDriverLine() {
        val typed = Regex("""^(int|double|boolean|String) \w+ = \w+\(.*\);$""")
        for (lesson in days) {
            assertTrue("${lesson.id}: a test with a typed variable", lesson.write.tests.any { t -> t.driver.any { typed.matches(it.trim()) } })
        }
    }

    @Test
    fun aDoubleWhereAnIntIsNeededIsToldTheReturnType() {
        // Day 70: digitSquares is typed in test 7 (int s = digitSquares(5);).
        val day70 = days[2]
        val feedback = rejectedOnTheDriver(
            day70,
            listOf(
                "static double digitSquares(int n) {",
                "    double sum = 0;",
                "    while (n > 0) {",
                "        int d = n % 10;",
                "        sum = sum + d * d;",
                "        n = n / 10;",
                "    }",
                "    return sum;",
                "}",
                "",
                "static boolean isHappy(int n) {",
                "    while (n != 1 && n != 4) {",
                "        n = (int) digitSquares(n);",
                "    }",
                "    return n == 1;",
                "}",
            ),
        )
        assertEquals("wrong-return-type", feedback.misconceptionId)
        assertEquals("digitSquares(5), isHappy(20) gives back a different kind of value than the test needs. Check the return type.", feedback.why)
        // Day 72: sumOf is typed in test 6 (int a = sumOf(3);).
        val day72 = days[4]
        val feedback72 = rejectedOnTheDriver(
            day72,
            listOf(
                "static double sumOf(int a, int b) {",
                "    double sum = 0;",
                "    for (int i = a; i <= b; i++) {",
                "        sum = sum + i;",
                "    }",
                "    return sum;",
                "}",
                "",
                "static double sumOf(int n) {",
                "    return sumOf(1, n);",
                "}",
            ),
        )
        assertEquals("wrong-return-type", feedback72.misconceptionId)
        assertEquals("sumOf(3) + sumOf(4, 6) gives back a different kind of value than the test needs. Check the return type.", feedback72.why)
    }

    @Test
    fun anIntWhereABooleanIsNeededIsToldTheReturnType() {
        // Day 71: an answer of 1 and 0 prints 1 and 0, which looks like an answer; the typed lines (boolean a = isIncreasing(21);) notice.
        val day71 = days[3]
        val feedback = rejectedOnTheDriver(
            day71,
            listOf(
                "static int isIncreasing(int n) {",
                "    while (n >= 10) {",
                "        if (n / 10 % 10 >= n % 10) {",
                "            return 0;",
                "        }",
                "        n = n / 10;",
                "    }",
                "    return 1;",
                "}",
            ),
        )
        assertEquals("wrong-return-type", feedback.misconceptionId)
        assertEquals("isIncreasing(21), isIncreasing(12) gives back a different kind of value than the test needs. Check the return type.", feedback.why)
    }

    @Test
    fun aMethodThatPrintsWhereAValueIsNeededIsToldPrintingIsNotReturning() {
        val day68 = days[0]
        val code = listOf(
            "static void digitProduct(int n) {",
            "    int product = 1;",
            "    while (n > 0) {",
            "        product = product * (n % 10);",
            "        n = n / 10;",
            "    }",
            "    System.out.println(product);",
            "}",
        )
        val report = grader.runTests(day68, day68.write.mode, code, day68.write.tests, day68.write.solution)
        val feedback = grader.explain(day68, report, day68.write.mutants, day68.write.solution, day68.write.tests)
        assertEquals("prints-instead-of-returns", feedback.misconceptionId)
        assertEquals("digitProduct(234) needs a value back. Your method prints instead of returning.", feedback.why)
    }

    // ---- Fix-up A: a Write replay shows the views the lesson names ----

    @Test
    fun aWriteReplayShowsTheViewsTheLessonNamesAndOtherwiseThePickedOnes() {
        val day69 = days[1]
        val write = day69.write
        val code = Misconceptions.mutate(write.solution, write.mutants.first())!!
        val report = grader.runTests(day69, write.mode, code, write.tests, write.solution)
        val named = grader.explain(day69, report, write.mutants, write.solution, write.tests, named = write.viz)
        assertEquals("the Write names Stack and Digits", write.viz, named.replay!!.viz)
        assertTrue(named.replay!!.viz.any { it is VizSpec.DigitPeel })
        // A line number of the lesson does not fit the learner's code: a loop table it names is the one picked for the run.
        val withLoop = grader.explain(day69, report, write.mutants, write.solution, write.tests, named = listOf(VizSpec.IterationTable(99, listOf("n"))))
        assertTrue(withLoop.replay!!.viz.none { it is VizSpec.IterationTable && it.loopLine == 99 })
        // Naming none leaves the choice to the run.
        val picked = grader.explain(day69, report, write.mutants, write.solution, write.tests)
        assertEquals(VizAutoSelect.select(picked.replay!!.trace), picked.replay!!.viz)
    }

    // ---- The Write of Day 70 has two methods ----

    @Test
    fun aWriteWithTwoMethodsThatLacksTheHelperIsToldWhichMethodIsMissing() {
        val day70 = days[2]
        val onlyOne = listOf(
            "static boolean isHappy(int n) {",
            "    return n == 1;",
            "}",
        )
        val report = grader.runTests(day70, day70.write.mode, onlyOne, day70.write.tests, day70.write.solution)
        assertTrue("digitSquares is missing, so the program is rejected", report.rejected.isNotEmpty())
        val feedback = grader.explain(day70, report, day70.write.mutants, day70.write.solution, day70.write.tests)
        assertEquals("no-such-function", feedback.misconceptionId)
        assertEquals("digitSquares(97) was not found. Check the name of your method.", feedback.why)
    }
}
