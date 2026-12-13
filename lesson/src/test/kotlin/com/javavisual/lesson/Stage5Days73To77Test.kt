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
 * Days 73 to 77 (M28), written to `docs/curriculum/stage-05.md`. The validator checks the form and
 * the JDK checks every output (V13); this holds what the specification says that no rule reads.
 *
 * M28 recounted P5's step counts on the interpreter's real traces: every count below is the real
 * one (and equals the specification's), and `noteLandings` and `replayLandings` hold the step each
 * note and each replay lands on in the real trace (each was read against the narration of its step),
 * so a change to the step rules that moves one shows here. The Predict answers, the trace tables,
 * the Fix and Write outputs and the mutants' failing tests are the specification's, made with the
 * JDK when it was written. Day 74's Write is the wallet (`spend` and `left`), not the specification's
 * first `add` and `average`, by the user's decision of 2026-12-13 (it overlapped Stage 6's Day 84).
 */
class Stage5Days73To77Test {
    private val days = (11..15).map { TestLessons.lesson("java-s05-l%02d".format(it)) }
    private val grader = TestLessons.grader

    /** The step a note or a replay lands on: its index in the trace, its event and its line. */
    private data class Land(val step: Int, val event: String, val line: Int)

    private val stepCounts = listOf(
        Triple(listOf(58, 49), listOf(50, 94), listOf(109)),
        Triple(listOf(15, 18, 11), listOf(18, 7), listOf(21)),
        Triple(listOf(18, 17), listOf(22, 21), listOf(22)),
        Triple(listOf(18, 18, 18), listOf(15, 20, 15), listOf(22)),
        Triple(listOf(17, 17, 20), listOf(21, 22), listOf(21)),
    )

    private val noteLandings = listOf(
        listOf(Land(3, "Call", 2), Land(53, "Print", 9), Land(30, "Call", 2), Land(44, "Print", 9)),
        listOf(Land(2, "Assign", 5), Land(10, "Assign", 5), Land(13, "Print", 13), Land(2, "Declare", 5), Land(16, "Print", 14), Land(5, "Assign", 5), Land(8, "Print", 9)),
        listOf(Land(1, "Call", 2), Land(4, "Call", 2), Land(12, "Print", 4), Land(14, "Return", 9), Land(12, "Return", 4)),
        listOf(Land(11, "Return", 4), Land(12, "Return", 6), Land(15, "Return", 6), Land(11, "Return", 4), Land(15, "Return", 6), Land(11, "Return", 4), Land(15, "Return", 6)),
        // Watch 3's first note is on the check of the call with n = 0 (step 11): three frames wait there. P5 had it on the third print before the call (step 9).
        listOf(Land(3, "Print", 6), Land(10, "Print", 7), Land(14, "Print", 7), Land(11, "Condition", 3), Land(13, "Print", 8)),
    )

    private val replayLandings = listOf(
        listOf(Land(17, "Call", 2), Land(17, "Call", 2), Land(56, "Call", 2), Land(19, "Call", 2)),
        listOf(Land(6, "Assign", 5), Land(10, "Assign", 10), Land(2, "Assign", 5), Land(1, "Call", 4)),
        listOf(Land(14, "Condition", 3), Land(4, "Call", 2), Land(13, "Call", 2), Land(4, "Call", 2)),
        listOf(Land(12, "Return", 6), Land(11, "Print", 7), Land(14, "Print", 7), Land(9, "Return", 4)),
        listOf(Land(13, "Print", 8), Land(3, "Print", 6), Land(12, "Print", 7)),
    )

    private val predictAnswers = listOf(
        listOf("***\n  *\n **", "5"),
        listOf("11 12 1", "6\n1"),
        listOf("7 5 3 1 |", "5"),
        listOf("16", "1\n3\n6", "7"),
        listOf("321123", "1 4 9 16"),
    )

    private val traceCells = listOf(
        listOf(listOf("2", "4"), listOf("1", "4"), listOf("0", "4"), listOf("1", "1"), listOf("0", "1")),
        listOf(listOf("4", "0"), listOf("9", "4"), listOf("2", "9"), listOf("9", "9"), listOf("11", "9")),
        listOf(listOf("1", "9"), listOf("2", "8"), listOf("3", "7"), listOf("4", "6"), listOf("5", "5")),
        listOf(listOf("2", "2"), listOf("3", "6"), listOf("4", "24"), listOf("5", "120")),
        listOf(listOf("1", "4"), listOf("5", "3"), listOf("15", "2"), listOf("45", "1")),
    )

    /** Per Fix test: what the fixed code prints, and what the planted bug prints (null: it passes). */
    private val fixOutputs = listOf(
        listOf("***\n **\n  *\n" to "***\n\n **\n\n  *\n", "*\n" to null, "**\n *\n*\n" to "**\n\n *\n\n*\n"),
        listOf("101\n102\n103\n" to "101\n101\n101\n", "101\n" to null, "1\n" to "0\n"),
        listOf("3\n2\n1\n" to "3\n2\n1\n0\n", "" to "0\n", "1\nend\n" to "1\n0\nend\n"),
        listOf("10\n" to "4\n", "0 1\n" to null, "12\n" to "6\n"),
        listOf("1 2 3\n" to "3 2 1\n", "1\n" to null, "1 2 3 4 5\n" to "5 4 3 2 1\n"),
    )

    private val writeOutputs = listOf(
        listOf("  *\n ***\n*****\n  *\n  *\n", "*\n*\n*\n", "  ***\n", "****\n", " *\n***\n *\n *\n", "\n *\n", "   *\n  ***\n *****\n*******\n   *\n   *\n"),
        listOf("true 70\n", "100\n", "false 100\n", "true 0\n", "true false 40\n", "true true true 40\n"),
        listOf("3 6 12 24 48\n", "1\n", "\n", "1 2 4 8 16 32 64\n", "5 10 20 40\n", "1 2 4\n2 4 8\n"),
        listOf("12\n", "0\n", "0\n", "6\n", "9\n", "12\n"),
        listOf("110\n", "1\n", "1000\n", "1101\n", "11111111\n", "101 10\n"),
    )

    private val mutantFails = listOf(
        mapOf(
            "trunk-shift" to listOf("t1", "t2", "t5", "t7"), "even-rows" to listOf("t1", "t2", "t5", "t7"), "spaces-grow" to listOf("t1", "t5", "t7"),
            "no-line-end" to listOf("t1", "t2", "t5", "t6", "t7"), "one-trunk-row" to listOf("t1", "t2", "t5", "t7"),
        ),
        mapOf("strict" to listOf("t4"), "inverted" to listOf("t1", "t3", "t5", "t6"), "local-coins" to listOf("t1", "t4", "t5", "t6"), "adds" to listOf("t1", "t4", "t5", "t6")),
        mapOf("base-equal" to listOf("t2", "t5", "t6"), "no-line-end" to listOf("t6"), "adds" to listOf("t1", "t4", "t5", "t6"), "print-after" to listOf("t1", "t2", "t4", "t5", "t6")),
        mapOf(
            "base-one" to listOf("t1", "t2", "t3", "t4", "t5", "t6"), "base-a" to listOf("t1", "t2", "t4", "t5", "t6"),
            "adds-b" to listOf("t1", "t3", "t4", "t5", "t6"), "drops-a" to listOf("t1", "t4", "t5", "t6"),
        ),
        mapOf(
            "before" to listOf("t1", "t3", "t4", "t6"), "prints-n" to listOf("t1", "t3", "t4", "t5", "t6"),
            "base-1" to listOf("t1", "t2", "t3", "t4", "t5", "t6"), "line-each" to listOf("t1", "t3", "t4", "t5", "t6"),
        ),
    )

    // ---- The lessons ----

    @Test
    fun theHeadsDaysAndWarmUpsAreTheOnesOfTheSpecification() {
        assertEquals(
            listOf("Splitting a problem into methods", "Static fields and hiding", "Recursion: a method that calls itself", "Recursion: values coming back", "Before or after the call"),
            days.map { it.title },
        )
        assertEquals((73..77).toList(), days.map { it.day })
        assertEquals(listOf(5), days.map { it.stage }.distinct())
        assertEquals(
            listOf(
                "java-s05-l10" to "p2", "java-s05-l11" to "p2", "java-s05-l12" to "p1", "java-s04-l09" to "p1", "java-s05-l14" to "p2",
            ),
            days.map { d -> d.warmup!!.let { it.lesson to it.item } },
        )
        assertEquals(listOf(25, 20, 20, 25, 20), days.map { it.minutes })
        assertEquals(listOf(2, 3, 2, 3, 3), days.map { it.watch.size })
        assertEquals(listOf(2, 2, 2, 3, 2), days.map { it.predict.size })
        assertEquals(listOf(1, 1, 1, 1, 1), days.map { it.trace.size })
        assertEquals(listOf(3, 3, 3, 3, 3), days.map { it.fix.tests.size })
        assertEquals(listOf(7, 6, 6, 6, 6), days.map { it.write.tests.size })
        assertEquals(listOf(5, 4, 4, 4, 4), days.map { it.write.mutants.size })
        assertEquals(List(5) { "functions" }, days.map { it.write.mode.name.lowercase() })
        assertEquals(List(5) { "functions" }, days.map { it.fix.mode.name.lowercase() })
    }

    /**
     * Each lesson marks the Predict items that later lessons use as their warm-up: the next lesson's
     * (Days 73, 75, 76, 77 mark one each; Day 76's own warm-up is a Stage 4 item). Day 74 marks two:
     * `p1` is Day 75's warm-up and `p2` is Day 109's (`stage-08.md` asks M28 to mark it).
     */
    @Test
    fun theWarmUpItemsOfLaterLessonsAreMarked() {
        assertEquals(
            listOf(listOf("p2"), listOf("p1", "p2"), listOf("p2"), listOf("p2"), listOf("p1")),
            days.map { l -> l.predict.filter { it.warmupOk }.map { it.id } },
        )
    }

    @Test
    fun theLearnListShowsStageFiveAfterStageFourInOrder() {
        val course = LessonJson.parseCourse(TestLessons.courseText)
        val stage = course.stages.first { it.id == "s05" }
        assertEquals("s05", stage.id)
        assertEquals(5, stage.number)
        assertEquals("Methods and recursion", stage.title)
        assertEquals((1..15).map { "java-s05-l%02d".format(it) }, stage.lessons.take(15))
        assertEquals((1..77).toList(), course.lessonIds.take(77).map { TestLessons.lesson(it).day })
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

    /** Days 75 to 77 call themselves, so every program shows the call tree (except none: the Fix of Day 78 is the one the spec leaves out). */
    @Test
    fun theRecursiveLessonsShowTheCallTreeAndDay73ShowsTheCharacterGrid() {
        for (lesson in days.drop(2)) {
            val all = lesson.watch.map { it.viz } + lesson.predict.map { it.viz } + lesson.trace.map { it.viz } + listOf(lesson.fix.viz, lesson.write.viz)
            for (viz in all) assertTrue("${lesson.id}: call tree", VizSpec.CallTree() in viz)
        }
        val day73 = days[0]
        val all = day73.watch.map { it.viz } + day73.predict.map { it.viz } + day73.trace.map { it.viz } + listOf(day73.fix.viz, day73.write.viz)
        // Day 73's `p2` is the one program that asks about calls and shows the frames alone.
        for ((i, viz) in all.withIndex()) {
            if (i != day73.watch.size + 1) assertTrue("Day 73: character grid on item $i", VizSpec.CharGrid in viz)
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

    /** Where each Watch note lands, in the real trace. Every one was read against its text (M28). */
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
            val answers = lesson.predict.map { norm(predictAnswer(it, TestLessons.trace(it.program))) }
            assertEquals(lesson.id, expected, answers)
        }
    }

    /** "How many times does it start" is asked as a count of `Call` steps on the method's declaration line (Days 73 and 75). */
    @Test
    fun theCountQuestionsAskForCallStepsOnTheDeclarationLine() {
        val day73 = days[0].predict[1]
        assertEquals(com.javavisual.lesson.model.Ask(com.javavisual.lesson.model.AskKind.COUNT, line = 2, event = "Call"), day73.ask)
        val day75 = days[2].predict[1]
        assertEquals(com.javavisual.lesson.model.Ask(com.javavisual.lesson.model.AskKind.COUNT, line = 2, event = "Call"), day75.ask)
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
                val answer = norm(predictAnswer(item, TestLessons.trace(item.program)))
                val expected = if (answer.contains(Char(10))) InputKind.CHOICE else InputKind.TEXT
                assertEquals("${lesson.id} ${item.id}", expected, item.input)
            }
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

    // ---- The Write that replaced `add` and `average` on Day 74 ----

    @Test
    fun day74WriteIsTheWalletAndNoLongerAnAverage() {
        val day74 = days[1]
        val text = (day74.write.prompt + day74.write.solution + day74.write.hints).joinToString(" ")
        assertFalse("no average: Stage 6's Day 84 has the sum and the average", "average" in text.lowercase())
        assertEquals(listOf("static int coins = 100;"), day74.write.solution.filter { it.startsWith("static int coins") })
        assertEquals(
            listOf("static boolean spend(int price) {", "static int left() {"),
            day74.write.solution.filter { it.startsWith("static ") && it.endsWith("{") },
        )
        // The Write of Days 74 and the examples of the Fix share nothing but the field idea: the Fix is `ticket()`.
        assertTrue(day74.fix.fixed.any { it.contains("static int number = 100;") })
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
        for (index in listOf(1, 3)) {
            val lesson = days[index]
            assertTrue("${lesson.id}: a test with a typed variable", lesson.write.tests.any { t -> t.driver.any { typed.matches(it.trim()) } })
        }
        // Day 74: every test stores `spend` in a boolean and `left` in an int, so no test takes any kind of value.
        val day74 = days[1]
        for (test in day74.write.tests) {
            assertTrue("${test.id}: typed lines", test.driver.any { typed.matches(it.trim()) })
        }
    }

    @Test
    fun anIntWhereABooleanIsNeededOnDay74IsToldTheReturnType() {
        val day74 = days[1]
        val feedback = rejectedOnTheDriver(
            day74,
            listOf(
                "static int coins = 100;",
                "",
                "static int spend(int price) {",
                "    if (price > coins) {",
                "        return 0;",
                "    }",
                "    coins = coins - price;",
                "    return 1;",
                "}",
                "",
                "static int left() {",
                "    return coins;",
                "}",
            ),
        )
        assertEquals("wrong-return-type", feedback.misconceptionId)
        assertEquals("spend(30), left() gives back a different kind of value than the test needs. Check the return type.", feedback.why)
    }

    @Test
    fun aDoubleWhereAnIntIsNeededOnDay76IsToldTheReturnType() {
        // Day 76: multiply is typed in test 6 (int a = multiply(2, 3);); a double would print 12.0 where the other tests print 12.
        val day76 = days[3]
        val feedback = rejectedOnTheDriver(
            day76,
            listOf(
                "static double multiply(int a, int b) {",
                "    if (b == 0) {",
                "        return 0;",
                "    }",
                "    return a + multiply(a, b - 1);",
                "}",
            ),
        )
        assertEquals("wrong-return-type", feedback.misconceptionId)
        assertEquals("multiply(2, 3) + multiply(3, 2) gives back a different kind of value than the test needs. Check the return type.", feedback.why)
    }

    @Test
    fun aMethodThatPrintsWhereAValueIsNeededIsToldPrintingIsNotReturningOnDay74And76() {
        val day74 = days[1]
        val wallet = listOf(
            "static int coins = 100;",
            "",
            "static void spend(int price) {",
            "    coins = coins - price;",
            "}",
            "",
            "static int left() {",
            "    return coins;",
            "}",
        )
        val report74 = grader.runTests(day74, day74.write.mode, wallet, day74.write.tests, day74.write.solution)
        val feedback74 = grader.explain(day74, report74, day74.write.mutants, day74.write.solution, day74.write.tests)
        assertEquals("prints-instead-of-returns", feedback74.misconceptionId)

        val day76 = days[3]
        val code = listOf(
            "static void multiply(int a, int b) {",
            "    System.out.println(a * b);",
            "}",
        )
        val report76 = grader.runTests(day76, day76.write.mode, code, day76.write.tests, day76.write.solution)
        val feedback76 = grader.explain(day76, report76, day76.write.mutants, day76.write.solution, day76.write.tests)
        assertEquals("prints-instead-of-returns", feedback76.misconceptionId)
    }

    // ---- The Writes with two methods and a helper ----

    @Test
    fun aDay73AnswerWithoutTheHelperIsToldItHasNoSuchMethod() {
        val day73 = days[0]
        val onlyTree = listOf(
            "static void tree(int n) {",
            "    for (int r = 1; r <= n; r++) {",
            "        printRow(n - r, 2 * r - 1);",
            "    }",
            "}",
        )
        val report = grader.runTests(day73, day73.write.mode, onlyTree, day73.write.tests, day73.write.solution)
        assertTrue("printRow is missing, so the program is rejected", report.rejected.isNotEmpty())
        val feedback = grader.explain(day73, report, day73.write.mutants, day73.write.solution, day73.write.tests)
        // The missing name is called from the learner's own code (line 3 of the code, line 4 assembled), so the compile message is shown.
        assertEquals("There is no method named printRow.", feedback.headline)
        assertEquals(4, report.rejected.first().span.startLine)
    }

    // ---- A recursive Write that never stops ends with a clear message, not a hang ----

    @Test
    fun aRecursiveWriteWithNoBaseCaseEndsWithAStackOverflowNotAHang() {
        val day75 = days[2]
        val noBase = listOf(
            "static void doubling(int n, int limit) {",
            "    System.out.print(n + \" \");",
            "    doubling(n * 2, limit);",
            "}",
        )
        val report = grader.runTests(day75, day75.write.mode, noBase, day75.write.tests, day75.write.solution)
        assertTrue("it compiles", report.rejected.isEmpty())
        assertFalse(report.passed)
    }
}
