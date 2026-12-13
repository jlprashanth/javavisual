package com.javavisual.lesson

import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.eventName
import com.javavisual.lesson.engine.find
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.traceTable
import com.javavisual.lesson.load.LessonJson
import com.javavisual.lesson.model.InputKind
import com.javavisual.lesson.model.ProgramFrame
import com.javavisual.trace.viz.VizSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Days 63 to 67 (M26), written to `docs/curriculum/stage-05.md`. The validator checks the form and
 * the JDK checks every output (V13); this holds what the specification says that no rule reads.
 *
 * P5 counted the steps of its programs with its own counter, because no J5 interpreter existed. M26
 * recounted them on the interpreter's real traces: every count below is the real one (and equals the
 * specification's), and `noteLandings` and `replayLandings` hold the step each note and each replay
 * lands on in the real trace, so a change to the step rules that moves one shows here. The values
 * of the Predict answers, the trace tables, the Fix and Write outputs and the mutants' failing tests
 * are the specification's, made with the JDK when it was written.
 */
class Stage5Days63To67Test {
    private val days = (1..5).map { TestLessons.lesson("java-s05-l%02d".format(it)) }
    private val grader = TestLessons.grader

    /** The step a note or a replay lands on: its index in the trace, its event and its line. */
    private data class Land(val step: Int, val event: String, val line: Int)

    private val stepCounts = listOf(
        Triple(listOf(8, 12, 4), listOf(10, 9), listOf(32)),
        Triple(listOf(36, 8, 8), listOf(7, 27), listOf(15)),
        Triple(listOf(8, 11, 10), listOf(9, 11), listOf(20)),
        Triple(listOf(8, 6, 7), listOf(7, 6), listOf(15)),
        Triple(listOf(5, 5, 14), listOf(8, 9), listOf(13)),
    )

    private val noteLandings = listOf(
        listOf(Land(1, "Print", 8), Land(2, "Call", 2), Land(5, "Return", 5), Land(6, "Print", 10), Land(6, "Call", 2), Land(9, "Return", 5), Land(2, "Print", 9)),
        listOf(Land(1, "Call", 2), Land(13, "Print", 6), Land(15, "Call", 2), Land(3, "Call", 2), Land(4, "Declare", 3), Land(3, "Call", 2), Land(5, "Print", 4)),
        listOf(Land(2, "Call", 2), Land(4, "Return", 4), Land(5, "Declare", 9), Land(5, "Call", 2), Land(8, "Declare", 9), Land(3, "Return", 4), Land(7, "Return", 6)),
        listOf(Land(2, "Print", 3), Land(6, "Return", 4), Land(2, "Return", 3), Land(4, "Print", 8), Land(2, "Print", 3), Land(5, "Print", 9)),
        listOf(Land(1, "Call", 2), Land(2, "Return", 3), Land(2, "Return", 3), Land(3, "Print", 7), Land(2, "Return", 3), Land(6, "Call", 6)),
    )

    private val replayLandings = listOf(
        listOf(Land(1, "Print", 7), Land(3, "Print", 3), Land(5, "Print", 3), Land(5, "Print", 3)),
        listOf(Land(3, "Call", 2), Land(12, "Call", 2), Land(10, "Print", 6)),
        listOf(Land(4, "Call", 2), Land(7, "Print", 9), Land(8, "Return", 5), Land(8, "Return", 5)),
        listOf(Land(2, "Print", 3), Land(2, "Print", 3), Land(4, "Print", 9)),
        listOf(Land(2, "Return", 3), Land(6, "Print", 8), Land(3, "Return", 4), Land(6, "Return", 6)),
    )

    private val predictAnswers = listOf(
        listOf("A\n---\nB\n---", "....!"),
        listOf("8", "12\n123"),
        listOf("18", "3"),
        listOf("5\n50", "4"),
        listOf("4.0", "24 30"),
    )

    private val traceCells = listOf(
        listOf(listOf("1", "1"), listOf("2", "3"), listOf("3", "6"), listOf("1", "1"), listOf("2", "3"), listOf("3", "6")),
        listOf(listOf("2", "3"), listOf("4", "1"), listOf("5", "4"), listOf("3", "2")),
        listOf(listOf("100", "10"), listOf("110", "11"), listOf("121", "12"), listOf("133", "13")),
        listOf(listOf("50", "25"), listOf("25", "12"), listOf("37", "18")),
        listOf(listOf("10", "4", "2.5"), listOf("9", "3", "3.0"), listOf("7", "2", "3.5")),
    )

    /** Per Fix test: what the fixed code prints, and what the planted bug prints (null: it passes). */
    private val fixOutputs = listOf(
        listOf("Name\n----\nAge\n----\n" to "Name\n----Age\n----\n", "----\n" to null, "----\n----\n----\n" to "------------\n"),
        listOf("---\n" to "-----\n", "-----\n" to null, "-\n--\n" to "-----\n-----\n"),
        listOf("3\n" to "1\n", "0\n" to null, "6\n" to "2\n"),
        listOf("150\n" to "120\n150\n", "120\n" to "60\n180\n120\n", "" to "300\n"),
        listOf("1.3333333333333333\n" to "1.0\n", "4.0\n" to null, "2.3333333333333335\n" to "2.0\n"),
    )

    private val writeOutputs = listOf(
        listOf("1 3 5 7 9 11 13 15\n", "1 3 5 7 9 11 13 15\n1 3 5 7 9 11 13 15\n", "Odd: 1 3 5 7 9 11 13 15\n", "1 3 5 7 9 11 13 15\ndone\n", "go\n1 3 5 7 9 11 13 15\n1 3 5 7 9 11 13 15\n1 3 5 7 9 11 13 15\n"),
        listOf("3 6 9 12\n", "5\n", "", "4 8 12\n", "1 2 3 4 5 6\n", "2 4 6\n10 20\n"),
        listOf("14\n", "1\n", "0\n", "55\n", "19\n", "60\n"),
        listOf("2\n", "0\n", "3\n", "2\n", "1\n", "40\n"),
        listOf("37.5\n", "25.0\n", "0.0\n", "7.5\n", "3.75\n", "25.0\n"),
    )

    private val mutantFails = listOf(
        mapOf("no-line-end" to listOf("t2", "t4", "t5"), "println-each" to listOf("t1", "t2", "t3", "t4", "t5"), "stops-at-13" to listOf("t1", "t2", "t3", "t4", "t5"), "every-number" to listOf("t1", "t2", "t3", "t4", "t5"), "starts-at-0" to listOf("t1", "t2", "t3", "t4", "t5")),
        mapOf("swapped" to listOf("t1", "t2", "t3", "t4", "t5", "t6"), "one-short" to listOf("t1", "t2", "t4", "t5", "t6"), "adds" to listOf("t1", "t2", "t4", "t5", "t6"), "from-zero" to listOf("t1", "t2", "t3", "t4", "t5", "t6"), "no-line-end" to listOf("t6")),
        mapOf("return-in-loop" to listOf("t1", "t4", "t5", "t6"), "no-square" to listOf("t1", "t4", "t5", "t6"), "assign" to listOf("t1", "t4", "t5", "t6"), "one-short" to listOf("t1", "t2", "t4", "t5", "t6")),
        mapOf("prints-too" to listOf("t1", "t2", "t3", "t4", "t5", "t6"), "if-once" to listOf("t1", "t3", "t4", "t6"), "every-digit" to listOf("t1", "t2", "t3", "t4", "t5", "t6"), "count-from-1" to listOf("t1", "t2", "t3", "t4", "t5", "t6")),
        mapOf("int-division" to listOf("t4", "t5"), "night-adds" to listOf("t1", "t3", "t5", "t6"), "night-inverted" to listOf("t1", "t2", "t4", "t5"), "night-per-km" to listOf("t1", "t5", "t6")),
    )

    // ---- The lessons ----

    @Test
    fun theHeadsDaysAndWarmUpsAreTheOnesOfTheSpecification() {
        assertEquals(listOf("Calling a method", "Parameters", "Return values", "Printing is not returning", "Choosing a signature"), days.map { it.title })
        assertEquals((63..67).toList(), days.map { it.day })
        assertEquals(listOf(5), days.map { it.stage }.distinct())
        assertEquals(
            listOf(
                "java-s04-l12" to "p1", "java-s05-l01" to "p2", "java-s05-l02" to "p1", "java-s05-l03" to "p2", "java-s05-l04" to "p2",
            ),
            days.map { d -> d.warmup!!.let { it.lesson to it.item } },
        )
        assertEquals(listOf(20, 20, 20, 20, 20), days.map { it.minutes })
        assertEquals(listOf(3, 3, 3, 3, 3), days.map { it.watch.size })
        assertEquals(listOf(2, 2, 2, 2, 2), days.map { it.predict.size })
        assertEquals(listOf(1, 1, 1, 1, 1), days.map { it.trace.size })
        assertEquals(listOf(3, 3, 3, 3, 3), days.map { it.fix.tests.size })
        assertEquals(listOf(5, 6, 6, 6, 6), days.map { it.write.tests.size })
        assertEquals(listOf(5, 5, 4, 4, 4), days.map { it.write.mutants.size })
        assertEquals(List(5) { "functions" }, days.map { it.write.mode.name.lowercase() })
        assertEquals(List(5) { "functions" }, days.map { it.fix.mode.name.lowercase() })
    }

    @Test
    fun theLearnListShowsStageFiveAfterStageFourInOrder() {
        val course = LessonJson.parseCourse(TestLessons.courseText)
        val stage = course.stages.first { it.id == "s05" }
        assertEquals("s05", stage.id)
        assertEquals(5, stage.number)
        assertEquals("Methods and recursion", stage.title)
        assertEquals((1..5).map { "java-s05-l%02d".format(it) }, stage.lessons.take(5))
        assertEquals((1..67).toList(), course.lessonIds.take(67).map { TestLessons.lesson(it).day })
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
            assertEquals("${lesson.id}: one warm-up source", 1, lesson.predict.count { it.warmupOk })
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

    private fun wrongReturnType(lesson: com.javavisual.lesson.model.Lesson, code: List<String>): com.javavisual.lesson.engine.Feedback {
        val report = grader.runTests(lesson, lesson.write.mode, code, lesson.write.tests, lesson.write.solution)
        assertTrue("${lesson.id}: the program is rejected", report.rejected.isNotEmpty())
        assertTrue(report.results.isEmpty())
        // The error is on the driver line, which is in main, not on the learner's lines.
        assertTrue("${lesson.id}: the error is below the learner's lines", report.rejected.first().span.startLine > code.size + 1)
        return grader.explain(lesson, report, lesson.write.mutants, lesson.write.solution, lesson.write.tests)
    }

    @Test
    fun aWriteThatShouldCatchAWrongReturnTypeHasATypedDriverLine() {
        val typed = Regex("""^(int|double|boolean|String) \w+ = \w+\(.*\);$""")
        // Days 65 to 67 are about the return type: each has a test whose driver stores the value in a variable of its type.
        for (lesson in days.drop(2)) {
            assertTrue("${lesson.id}: a test with a typed variable", lesson.write.tests.any { t -> t.driver.any { typed.matches(it.trim()) } })
        }
    }

    @Test
    fun aDoubleWhereAnIntIsNeededIsToldTheReturnType() {
        val day65 = days[2]
        val feedback = wrongReturnType(
            day65,
            listOf(
                "static double sumOfSquares(int n) {",
                "    double sum = 0;",
                "    for (int i = 1; i <= n; i++) {",
                "        sum = sum + i * i;",
                "    }",
                "    return sum;",
                "}",
            ),
        )
        assertEquals("wrong-return-type", feedback.misconceptionId)
        assertEquals("sumOfSquares(4) x 2 gives back a different kind of value than the test needs. Check the return type.", feedback.why)
        val day66 = days[3]
        val feedback66 = wrongReturnType(
            day66,
            listOf(
                "static double trailingZeros(int n) {",
                "    double count = 0;",
                "    while (n % 10 == 0) {",
                "        count = count + 1;",
                "        n = n / 10;",
                "    }",
                "    return count;",
                "}",
            ),
        )
        assertEquals("wrong-return-type", feedback66.misconceptionId)
        assertEquals("trailingZeros(250000) x 10 gives back a different kind of value than the test needs. Check the return type.", feedback66.why)
    }

    @Test
    fun aStringWhereADoubleIsNeededIsToldTheReturnTypeEvenThoughPrintingItLooksRight() {
        val day67 = days[4]
        val text = listOf(
            "static String fare(int km, boolean night) {",
            "    double cost = km * 2.5;",
            "    if (night) {",
            "        cost = cost * 1.5;",
            "    }",
            "    return \"\" + cost;",
            "}",
        )
        // Printing the text looks the same as printing the number: only the driver line that stores it in a double notices.
        val onlyPrinting = day67.write.tests.filter { t -> t.driver.size == 1 && t.driver[0].startsWith("System.out.println(") }
        for (test in onlyPrinting) {
            val assembled = TestLessons.programs.assemble(com.javavisual.trace.LanguageId.JAVA, day67.write.mode, text, test)
            assertTrue(TestLessons.programs.run(com.javavisual.trace.LanguageId.JAVA, assembled.source).let { it is com.javavisual.trace.RunResult.Ran })
        }
        val feedback = wrongReturnType(day67, text)
        assertEquals("wrong-return-type", feedback.misconceptionId)
        assertEquals("fare(4, false) + fare(4, true) gives back a different kind of value than the test needs. Check the return type.", feedback.why)
    }

    @Test
    fun aMethodThatPrintsWhereAValueIsNeededIsToldPrintingIsNotReturning() {
        val day65 = days[2]
        val code = listOf(
            "static void sumOfSquares(int n) {",
            "    int sum = 0;",
            "    for (int i = 1; i <= n; i++) {",
            "        sum = sum + i * i;",
            "    }",
            "    System.out.println(sum);",
            "}",
        )
        val report = grader.runTests(day65, day65.write.mode, code, day65.write.tests, day65.write.solution)
        val feedback = grader.explain(day65, report, day65.write.mutants, day65.write.solution, day65.write.tests)
        assertEquals("prints-instead-of-returns", feedback.misconceptionId)
        assertEquals("sumOfSquares(3) needs a value back. Your method prints instead of returning.", feedback.why)
    }
}
