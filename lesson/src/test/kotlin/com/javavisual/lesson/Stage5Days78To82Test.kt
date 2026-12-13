package com.javavisual.lesson

import com.javavisual.lesson.engine.Feedback
import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.eventName
import com.javavisual.lesson.engine.find
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.traceTable
import com.javavisual.lesson.load.LessonJson
import com.javavisual.lesson.model.Ask
import com.javavisual.lesson.model.AskKind
import com.javavisual.lesson.model.InputKind
import com.javavisual.lesson.model.Lesson
import com.javavisual.lesson.model.Program
import com.javavisual.lesson.model.ProgramFrame
import com.javavisual.lesson.model.StepRef
import com.javavisual.trace.Value
import com.javavisual.trace.WriteMode
import com.javavisual.trace.viz.VizSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Days 78 to 82 (M29), written to `docs/curriculum/stage-05.md`. The validator checks the form and
 * the JDK checks every output (V13); this holds what the specification says that no rule reads.
 *
 * M29 recounted P5's step counts on the interpreter's real traces: every count below is the real
 * one (and equals the specification's), and `noteLandings` and `replayLandings` hold the step each
 * note and each replay lands on in the real trace (each was read against the narration of its step),
 * so a change to the step rules that moves one shows here. One note was moved (Day 80, Watch 2).
 * The Predict answers, the trace tables, the Fix and Write outputs and the mutants' failing tests
 * are the specification's, made with the JDK when it was written.
 */
class Stage5Days78To82Test {
    private val days = (16..20).map { TestLessons.lesson("java-s05-l%02d".format(it)) }
    private val grader = TestLessons.grader

    /** The step a note or a replay lands on: its index in the trace, its event and its line. */
    private data class Land(val step: Int, val event: String, val line: Int)

    private val stepCounts = listOf(
        Triple(listOf(18, 200, 18), listOf(18, 18), listOf(30)),
        Triple(listOf(15, 15, 21), listOf(15, 18, 22), listOf(26)),
        Triple(listOf(30, 48), listOf(30, 96), listOf(38)),
        Triple(listOf(19, 18, 33), listOf(15, 18), listOf(15)),
        Triple(listOf(48, 6), listOf(23, 22), listOf(131)),
    )

    private val noteLandings = listOf(
        listOf(Land(12, "Return", 4), Land(8, "Condition", 3), Land(10, "Call", 2), Land(199, "Call", 2), Land(12, "Return", 4)),
        listOf(Land(3, "Call", 2), Land(9, "Return", 4), Land(12, "Return", 6), Land(12, "Return", 6), Land(13, "Return", 4), Land(18, "Return", 6)),
        // Watch 2's first note ("fib(4) is done with its 9 calls. Now fib(3) is worked out all over again.") is on the eleventh call (step 30),
        // the first call of fib(3) after fib(4)'s nine calls; P5 had it on line 2, hit 9 (step 22), which is inside fib(4).
        listOf(Land(3, "Call", 2), Land(9, "Return", 4), Land(27, "Return", 6), Land(30, "Call", 2), Land(45, "Return", 6)),
        listOf(Land(14, "Assign", 6), Land(16, "Return", 8), Land(9, "Call", 2), Land(15, "Return", 6), Land(21, "Return", 4)),
        listOf(Land(19, "Assign", 13), Land(31, "Assign", 13), Land(45, "Return", 15), Land(3, "Return", 15)),
    )

    private val replayLandings = listOf(
        listOf(Land(11, "Return", 4), Land(15, "Return", 6), Land(11, "Return", 4), Land(15, "Return", 6)),
        listOf(Land(9, "Return", 4), Land(9, "Return", 4), Land(15, "Return", 6), Land(11, "Return", 4), Land(3, "Print", 6)),
        listOf(Land(23, "Call", 2), Land(25, "Return", 4), Land(93, "Return", 6)),
        listOf(Land(11, "Condition", 3), Land(3, "Print", 7), Land(11, "Condition", 3)),
        listOf(Land(20, "Return", 11), Land(20, "Return", 11), Land(19, "Assign", 17), Land(13, "Assign", 16)),
    )

    private val predictAnswers = listOf(
        listOf("16", "4"),
        listOf("5", "81", "2741"),
        listOf("9", "16"),
        listOf("10 6 2", "10 6 2"),
        listOf("29", "5"),
    )

    private val traceCells = listOf(
        listOf(listOf("11", "0"), listOf("12", "1"), listOf("6", "2"), listOf("3", "3"), listOf("4", "4"), listOf("2", "5"), listOf("1", "6")),
        listOf(listOf("6", "0"), listOf("62", "1"), listOf("627", "1"), listOf("6271", "2")),
        listOf(
            listOf("4", "0"), listOf("3", "1"), listOf("2", "2"), listOf("1", "3"), listOf("0", "3"),
            listOf("1", "2"), listOf("2", "1"), listOf("1", "2"), listOf("0", "2"),
        ),
        listOf(listOf("48", "18"), listOf("18", "12"), listOf("12", "6"), listOf("6", "0")),
        listOf(listOf("16", "7"), listOf("17", "8"), listOf("18", "9"), listOf("19", "1"), listOf("20", "2"), listOf("21", "3")),
    )

    /** Per Fix test: what the fixed code prints, and what the planted bug prints (null: it passes). Day 78's bug crashes and prints nothing. */
    private val fixOutputs = listOf(
        listOf("9\n" to "", "12\n" to null, "1\n" to ""),
        listOf("13\n" to "9\n", "7\n" to "0\n", "11\n" to "5\n"),
        listOf("5\n" to "8\n", "1 2\n" to null, "13\n" to "32\n"),
        listOf("3\n" to "2\n", "1\n" to "0\n", "7\n" to "5\n"),
        listOf("11\n" to "7\n", "11\n" to null, "17 2\n" to "13 2\n"),
    )

    private val writeOutputs = listOf(
        listOf("6\n", "0\n", "1\n", "4\n", "7\n", "9\n"),
        listOf("9\n", "7\n", "1\n", "6\n", "9\n", "8\n", "6\n"),
        listOf("6\n", "1\n", "1\n", "2\n", "10\n", "4\n", "70\n"),
        listOf("true true\n", "true true\n", "false false\n", "false false\n", "true true\n", "false false\n"),
        listOf("13 17 31 37 \n", "\n", "13 \n", "\n", "13 17 \n", "13 17 31 37 71 73 \n"),
    )

    private val mutantFails = listOf(
        mapOf(
            "base-one" to listOf("t1", "t2", "t3", "t4", "t5", "t6"), "halve-always" to listOf("t1", "t5", "t6"),
            "swapped" to listOf("t5"), "halving-not-counted" to listOf("t1", "t4", "t5", "t6"),
        ),
        mapOf(
            "smallest" to listOf("t1", "t3", "t4", "t5", "t6", "t7"), "last-only" to listOf("t3", "t7"),
            "base-zero" to listOf("t2", "t3"), "rest-as-number" to listOf("t1", "t3", "t5", "t6", "t7"),
        ),
        mapOf(
            "base-zero" to listOf("t1", "t2", "t3", "t4", "t5", "t6", "t7"), "one-way" to listOf("t1", "t4", "t5", "t6", "t7"),
            "down-twice" to listOf("t1", "t5", "t6", "t7"), "plus-one" to listOf("t1", "t4", "t5", "t6", "t7"),
        ),
        mapOf(
            "loop-ends-0" to listOf("t1", "t2", "t5"), "loop-odd-left" to listOf("t3", "t4", "t6"),
            "rec-base-false" to listOf("t1", "t2", "t5"), "rec-even-false" to listOf("t1", "t4", "t5"),
        ),
        mapOf(
            "palindromes-too" to listOf("t1", "t2", "t3", "t4", "t5", "t6"), "reverse-not-checked" to listOf("t1", "t5", "t6"),
            "one-short" to listOf("t3"), "divisor-1" to listOf("t1", "t3", "t5", "t6"),
        ),
    )

    // ---- The lessons ----

    @Test
    fun theHeadsDaysAndWarmUpsAreTheOnesOfTheSpecification() {
        assertEquals(
            listOf("When the base case is wrong", "Recursion on digits", "Tree recursion", "Loop or recursion", "Stage 5 finale: a program of three methods"),
            days.map { it.title },
        )
        assertEquals((78..82).toList(), days.map { it.day })
        assertEquals(listOf(5), days.map { it.stage }.distinct())
        assertEquals(
            listOf("java-s05-l15" to "p1", "java-s05-l16" to "p2", "java-s04-l10" to "p2", "java-s04-l11" to "p1", "java-s05-l19" to "p1"),
            days.map { d -> d.warmup!!.let { it.lesson to it.item } },
        )
        assertEquals(listOf(25, 25, 20, 25, 30), days.map { it.minutes })
        assertEquals(listOf(3, 3, 2, 3, 2), days.map { it.watch.size })
        assertEquals(listOf(2, 3, 2, 2, 2), days.map { it.predict.size })
        assertEquals(listOf(1, 1, 1, 1, 1), days.map { it.trace.size })
        assertEquals(listOf(3, 3, 3, 3, 3), days.map { it.fix.tests.size })
        assertEquals(listOf(6, 7, 7, 6, 6), days.map { it.write.tests.size })
        assertEquals(listOf(4, 4, 4, 4, 4), days.map { it.write.mutants.size })
        assertEquals(List(5) { "functions" }, days.map { it.fix.mode.name.lowercase() })
        assertEquals(List(4) { "functions" } + "file", days.map { it.write.mode.name.lowercase() })
    }

    /** Each lesson marks the Predict item that a later lesson uses as its warm-up (Day 79 `p1`, Day 80 `p2` and Day 82 `p1` are for later stages). */
    @Test
    fun theWarmUpItemsOfLaterLessonsAreMarked() {
        assertEquals(
            listOf(listOf("p2"), listOf("p1"), listOf("p2"), listOf("p1"), listOf("p1")),
            days.map { l -> l.predict.filter { it.warmupOk }.map { it.id } },
        )
    }

    @Test
    fun theLearnListShowsStageFiveToDay82InOrder() {
        val course = LessonJson.parseCourse(TestLessons.courseText)
        val stage = course.stages.first { it.id == "s05" }
        assertEquals("s05", stage.id)
        assertEquals("Methods and recursion", stage.title)
        assertEquals((1..20).map { "java-s05-l%02d".format(it) }, stage.lessons)
        assertEquals((1..82).toList(), course.lessonIds.take(82).map { TestLessons.lesson(it).day })
    }

    @Test
    fun everyWatchPredictAndTraceProgramIsAWholeFileWithStackFramesAndTheCallTree() {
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

    /**
     * The call tree is on every program of Days 78 to 80 except Day 78's Fix (its planted bug calls itself
     * until the stack is full, and a call tree of 200 calls in one line shows nothing the frames do not).
     * On Day 81 it is on the recursive programs only: Watch 1 and Predict `p1` are the loop versions (stack
     * frames and the iteration table). Day 82 has no recursion.
     */
    @Test
    fun theCallTreeIsOnTheRecursiveProgramsAndOnlyThere() {
        fun all(l: Lesson) = l.watch.map { it.id to it.viz } + l.predict.map { it.id to it.viz } + l.trace.map { it.id to it.viz } + listOf("fix" to l.fix.viz, "write" to l.write.viz)
        for ((index, lesson) in days.withIndex()) {
            for ((id, viz) in all(lesson)) {
                val hasTree = VizSpec.CallTree() in viz
                val expected = when (index) {
                    0 -> id != "fix"
                    1, 2 -> true
                    3 -> id != "w1" && id != "p1"
                    else -> false
                }
                assertEquals("${lesson.id} $id: call tree", expected, hasTree)
            }
        }
    }

    /**
     * The user's decision for Day 79 (2026-12-13): the digits passed to a new call are seen in the
     * Stack tab (each frame's own `n`), not in the Digits tab. No program of Days 78 to 82 asks for `digitPeel`.
     */
    @Test
    fun day79ShowsTheDigitsInTheStackTabAndNotTheDigitsTab() {
        for (lesson in days) {
            val every = lesson.watch.map { it.viz } + lesson.predict.map { it.viz } + lesson.trace.map { it.viz } + listOf(lesson.fix.viz, lesson.write.viz)
            for (viz in every) assertTrue("${lesson.id}: no digit peeling tab", viz.none { it is VizSpec.DigitPeel })
        }
        // The Stack tab holds each frame's n: the frames of digitSum(472) carry 472, 47, 4 and 0.
        val trace = TestLessons.trace(days[1].watch[0].program)
        val deepest = trace.steps.maxByOrNull { it.frames.size }!!
        assertEquals(listOf("472", "47", "4", "0"), deepest.frames.drop(1).map { frame -> (frame.scopes.first().variables.single { it.name == "n" }.value as Value.Prim).text })
    }

    @Test
    fun day81sLoopVersionsShowTheIterationTable() {
        val day81 = days[3]
        assertTrue(day81.watch[0].viz.any { it is VizSpec.IterationTable && it.loopLine == 4 && it.columns == listOf("n", "sum") })
        assertTrue(day81.predict[0].viz.any { it is VizSpec.IterationTable && it.loopLine == 3 && it.columns == listOf("n") })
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

    private fun landings(refs: List<StepRef>, program: Program): List<Land> {
        val trace = TestLessons.trace(program)
        return refs.map { ref ->
            val step = trace.steps[requireNotNull(trace.find(ref)) { "no step for $ref" }]
            Land(step.index, step.eventName, step.line)
        }
    }

    /** Where each Watch note lands, in the real trace. Every one was read against its text (M29). */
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

    /** "How many times does fib start" is asked as a count of `Call` steps on the method's declaration line (Day 80). */
    @Test
    fun theCountQuestionOfDay80AsksForCallStepsOnTheDeclarationLine() {
        val p1 = days[2].predict[0]
        assertEquals(Ask(AskKind.COUNT, line = 2, event = "Call"), p1.ask)
        assertEquals("9", predictAnswer(p1, TestLessons.trace(p1.program)).trim())
        // fib(5) takes 15 calls (Watch 2): the note says so.
        val calls = TestLessons.trace(days[2].watch[1].program).steps.count { it.line == 2 && it.eventName == "Call" }
        assertEquals(15, calls)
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

    /** Stage 5 rule: an answer of one line is typed, one of several lines is chosen; Day 78's two items are chosen on purpose. */
    @Test
    fun aOneLineAnswerIsTypedAndAMultiLineAnswerIsChosenExceptDay78() {
        for ((index, lesson) in days.withIndex()) {
            for (item in lesson.predict) {
                val answer = norm(predictAnswer(item, TestLessons.trace(item.program)))
                val expected = if (answer.contains(Char(10)) || index == 0) InputKind.CHOICE else InputKind.TEXT
                assertEquals("${lesson.id} ${item.id}", expected, item.input)
            }
        }
        // Day 78: one option of each is StackOverflowError, which the learner has to choose, not type.
        for (item in days[0].predict) assertTrue(item.wrong.any { it.answer == "StackOverflowError" })
    }

    // ---- Day 78: a run that never ends ----

    @Test
    fun day78Watch2EndsAtTheStepLimitWithSixtyEightFramesAndThePlantedBugOverflowsTheStack() {
        val watch2 = days[0].watch[1]
        assertEquals("limit", watch2.program.ends)
        val trace = TestLessons.trace(watch2.program)
        assertEquals(200, trace.steps.size)
        assertEquals(68, trace.steps.last().frames.size)
        // The Fix: the planted bug ends in StackOverflowError on 5 and 1, and its feedback says the method kept calling itself.
        val fix = days[0].fix
        val buggy = grader.runTests(days[0], fix.mode, fix.code, fix.tests, fix.fixed)
        assertEquals(listOf(false, true, false), buggy.results.map { it.passed })
        val feedback = grader.explain(days[0], buggy, emptyList(), fix.fixed, fix.tests)
        assertEquals("crash-stack", feedback.misconceptionId)
        assertEquals("sumDown kept calling itself and never reached a case that stops.", feedback.why)
    }

    @Test
    fun day78StepsOfTwoLandOnZeroFromSixAndMissItFromFive() {
        assertEquals("6 4 2 \n", TestLessons.trace(days[0].watch[0].program).stdout.replace("\r", ""))
        // From 5 the steps are 5, 3, 1, -1, -3 ... and none is 0: the printed numbers go below zero.
        assertTrue(TestLessons.trace(days[0].watch[1].program).stdout.startsWith("5 3 1 -1 -3 "))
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

    /** Extra acceptance of M26 to M29: no Write prompt in this stage shows a method signature. */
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
            // The prompt says in words whether a method prints, gives back or answers; Day 82 is a whole program that prints.
            val words = if (lesson.day == 82) listOf("Print") else listOf("gives back", "answers whether")
            assertTrue("${lesson.id}: says what comes out: $prompt", words.any { it in prompt })
            for (header in lesson.write.solution.map { it.trim() }.filter { it.startsWith("static ") && it.endsWith("{") }) {
                assertFalse("${lesson.id}: the header $header", header.trimEnd('{').trim() in prompt)
            }
        }
    }

    /** Each method that gives back a value has a test whose driver stores it in a variable of its type. */
    @Test
    fun everyWriteThatGivesBackAValueHasATypedDriverLine() {
        val typed = Regex("""^(int|double|boolean|String) \w+ = \w+\(.*\);$""")
        for (lesson in days.take(4)) {
            assertTrue("${lesson.id}: a test with a typed variable", lesson.write.tests.any { t -> t.driver.any { typed.matches(it.trim()) } })
        }
        // Day 81 types both methods in one test.
        val typedLines = days[3].write.tests.flatMap { it.driver }.filter { typed.matches(it.trim()) }
        assertEquals(listOf("boolean a = isPowLoop(96);", "boolean b = isPowRec(96);"), typedLines)
    }

    // ---- The mistakes a typed driver line catches (M25 found that println(add(2)) takes any value) ----

    private fun rejectedOnTheDriver(lesson: Lesson, code: List<String>): Feedback {
        val report = grader.runTests(lesson, lesson.write.mode, code, lesson.write.tests, lesson.write.solution)
        assertTrue("${lesson.id}: the program is rejected", report.rejected.isNotEmpty())
        assertTrue(report.results.isEmpty())
        assertTrue("${lesson.id}: the error is below the learner's lines", report.rejected.first().span.startLine > code.size + 1)
        return grader.explain(lesson, report, lesson.write.mutants, lesson.write.solution, lesson.write.tests)
    }

    @Test
    fun aDoubleWhereAnIntIsNeededOnDays78To80IsToldTheReturnType() {
        val day78 = rejectedOnTheDriver(
            days[0],
            listOf(
                "static double stepsToZero(int n) {",
                "    if (n == 0) {",
                "        return 0;",
                "    }",
                "    if (n % 2 == 0) {",
                "        return 1 + stepsToZero(n / 2);",
                "    }",
                "    return 1 + stepsToZero(n - 1);",
                "}",
            ),
        )
        assertEquals("wrong-return-type", day78.misconceptionId)
        assertEquals("stepsToZero(100) gives back a different kind of value than the test needs. Check the return type.", day78.why)

        val day79 = rejectedOnTheDriver(
            days[1],
            listOf(
                "static double maxDigit(int n) {",
                "    if (n < 10) {",
                "        return n;",
                "    }",
                "    double rest = maxDigit(n / 10);",
                "    int last = n % 10;",
                "    if (last > rest) {",
                "        return last;",
                "    }",
                "    return rest;",
                "}",
            ),
        )
        assertEquals("wrong-return-type", day79.misconceptionId)
        assertEquals("maxDigit(12) + maxDigit(340) gives back a different kind of value than the test needs. Check the return type.", day79.why)

        val day80 = rejectedOnTheDriver(
            days[2],
            listOf(
                "static double paths(int r, int c) {",
                "    if (r == 0 || c == 0) {",
                "        return 1;",
                "    }",
                "    return paths(r - 1, c) + paths(r, c - 1);",
                "}",
            ),
        )
        assertEquals("wrong-return-type", day80.misconceptionId)
        assertEquals("paths(4, 4) gives back a different kind of value than the test needs. Check the return type.", day80.why)
    }

    @Test
    fun anIntWhereABooleanIsNeededOnDay81IsToldTheReturnType() {
        val feedback = rejectedOnTheDriver(
            days[3],
            listOf(
                "static int isPowLoop(int n) {",
                "    while (n % 2 == 0) {",
                "        n = n / 2;",
                "    }",
                "    if (n == 1) {",
                "        return 1;",
                "    }",
                "    return 0;",
                "}",
                "",
                "static boolean isPowRec(int n) {",
                "    if (n == 1) {",
                "        return true;",
                "    }",
                "    if (n % 2 == 1) {",
                "        return false;",
                "    }",
                "    return isPowRec(n / 2);",
                "}",
            ),
        )
        assertEquals("wrong-return-type", feedback.misconceptionId)
        assertEquals("isPowLoop(96), isPowRec(96) gives back a different kind of value than the test needs. Check the return type.", feedback.why)
    }

    @Test
    fun aMethodThatPrintsWhereAValueIsNeededIsToldPrintingIsNotReturning() {
        val code = listOf(
            "static void maxDigit(int n) {",
            "    System.out.println(n % 10);",
            "}",
        )
        val report = grader.runTests(days[1], days[1].write.mode, code, days[1].write.tests, days[1].write.solution)
        val feedback = grader.explain(days[1], report, days[1].write.mutants, days[1].write.solution, days[1].write.tests)
        assertEquals("prints-instead-of-returns", feedback.misconceptionId)
    }

    // ---- Day 81: two methods ----

    @Test
    fun day81AnAnswerWithOnlyTheLoopMethodIsToldTheOtherOneIsMissing() {
        val day81 = days[3]
        val onlyLoop = listOf(
            "static boolean isPowLoop(int n) {",
            "    while (n % 2 == 0) {",
            "        n = n / 2;",
            "    }",
            "    return n == 1;",
            "}",
        )
        val report = grader.runTests(day81, day81.write.mode, onlyLoop, day81.write.tests, day81.write.solution)
        assertTrue("isPowRec is missing, so the program is rejected", report.rejected.isNotEmpty())
        val feedback = grader.explain(day81, report, day81.write.mutants, day81.write.solution, day81.write.tests)
        assertEquals("There is no method named isPowRec.", feedback.headline)
    }

    // ---- Day 82: a whole file of three methods ----

    @Test
    fun day82WriteIsAWholeFileOfThreeMethodsWithTheInputN() {
        val write = days[4].write
        assertEquals(WriteMode.FILE, write.mode)
        assertEquals(
            listOf("static boolean isPrime(int n) {", "static int reverse(int n) {", "public static void main(String[] args) {"),
            write.solution.map { it.trim() }.filter { it.startsWith("static ") || it.startsWith("public static") }.filter { it.endsWith("{") },
        )
        assertEquals(List(6) { setOf("n") }, write.tests.map { it.inputs.keys })
        assertEquals(listOf("40", "12", "13", "2", "20", "75"), write.tests.map { it.inputs.getValue("n") })
        assertTrue(write.solution.contains("        int n = 40;"))
    }

    @Test
    fun day82NoTestCanAskForTheHelpersSoAnAnswerAllInMainPasses() {
        val day82 = days[4]
        val write = day82.write
        // Known and chosen (the spec says a third helper "would only split main's loop, which no test can ask for"): an answer with all the work in main passes.
        val inline = listOf(
            "public class Main {",
            "    public static void main(String[] args) {",
            "        int n = 40;",
            "        for (int k = 2; k <= n; k++) {",
            "            boolean p = k >= 2;",
            "            for (int d = 2; d * d <= k; d++) {",
            "                if (k % d == 0) {",
            "                    p = false;",
            "                }",
            "            }",
            "            int rev = 0;",
            "            int m = k;",
            "            while (m > 0) {",
            "                rev = rev * 10 + m % 10;",
            "                m = m / 10;",
            "            }",
            "            boolean q = rev >= 2;",
            "            for (int d = 2; d * d <= rev; d++) {",
            "                if (rev % d == 0) {",
            "                    q = false;",
            "                }",
            "            }",
            "            if (p && q && rev != k) {",
            "                System.out.print(k + \" \");",
            "            }",
            "        }",
            "        System.out.println();",
            "    }",
            "}",
        )
        val report = grader.runTests(day82, write.mode, inline, write.tests, write.solution)
        assertTrue("every test passes", report.passed)
    }

    @Test
    fun day82FixAndPredictItemsUseTheHelpersTheWriteNeeds() {
        val fix = days[4].fix
        assertTrue(fix.code.any { it.startsWith("static boolean isPrime") })
        assertTrue(fix.code.any { it.startsWith("static int nextPrime") })
        assertEquals("    int k = n;", fix.code.single { it.contains("int k") })
        assertEquals("    int k = n + 1;", fix.fixed.single { it.contains("int k") })
    }
}
