package com.javavisual.lesson

import com.javavisual.lesson.engine.Feedback
import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.eventName
import com.javavisual.lesson.engine.find
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.traceTable
import com.javavisual.lesson.load.LessonJson
import com.javavisual.lesson.model.InputKind
import com.javavisual.lesson.model.Lesson
import com.javavisual.lesson.model.Program
import com.javavisual.lesson.model.ProgramFrame
import com.javavisual.lesson.model.StepRef
import com.javavisual.trace.Outcome
import com.javavisual.trace.viz.VizSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Days 97 to 101 (M35), written to `docs/curriculum/stage-07.md`. The validator checks the form and the JDK
 * checks every output (V13); this holds what the specification says that no rule reads.
 *
 * M35 recounted P7's step counts on the interpreter's real traces (dumped by a temporary test, removed):
 * all 15 Watch, 12 Predict and 5 Trace programs take exactly the specification's number of steps (with
 * the recount for a statement that is only a reading call, Day 98), every note and replay was read against
 * the narration of the step it lands on, and none had to move. `noteLandings` and `replayLandings` hold
 * the step each lands on in the real trace.
 */
class Stage7Days97To101Test {
    private val days = (1..5).map { TestLessons.lesson("java-s07-l%02d".format(it)) }
    private val grader = TestLessons.grader

    /** The step a note or a replay lands on: its index in the trace, its event and its line. */
    private data class Land(val step: Int, val event: String, val line: Int)

    private val stepCounts = listOf(
        Triple(listOf(8, 17, 18), listOf(6, 37), listOf(20)),
        Triple(listOf(8, 7, 7), listOf(6, 6, 21), listOf(16)),
        Triple(listOf(8, 8, 8), listOf(6, 7, 6), listOf(15)),
        Triple(listOf(18, 18, 9), listOf(7, 16), listOf(15)),
        Triple(listOf(22, 13, 7), listOf(16, 20), listOf(25))
    )

    private val noteLandings = listOf(
        listOf(Land(1, "Declare", 3), Land(2, "Print", 4), Land(3, "Print", 5), Land(5, "Declare", 7), Land(2, "Declare", 4), Land(10, "Print", 5), Land(15, "Condition", 4), Land(15, "Condition", 4), Land(16, "Throw", 5)),
        listOf(Land(3, "Print", 5), Land(4, "Declare", 6), Land(6, "Print", 8), Land(2, "Declare", 4), Land(3, "Declare", 5), Land(4, "Print", 6), Land(5, "Print", 7), Land(5, "Print", 7)),
        listOf(Land(3, "Declare", 5), Land(4, "Declare", 6), Land(6, "Print", 8), Land(2, "Declare", 4), Land(5, "Print", 7), Land(2, "Print", 4), Land(3, "Print", 5), Land(4, "Print", 6), Land(6, "Print", 8)),
        listOf(Land(4, "Assign", 5), Land(7, "Assign", 5), Land(16, "Print", 7), Land(1, "Declare", 3), Land(4, "Op", 5), Land(16, "Print", 7), Land(2, "Op", 4), Land(3, "Op", 5), Land(4, "Op", 6), Land(6, "Declare", 8)),
        listOf(Land(3, "Declare", 5), Land(5, "Assign", 6), Land(19, "Condition", 5), Land(4, "Condition", 6), Land(10, "Condition", 6), Land(11, "Print", 10), Land(4, "Condition", 6), Land(5, "Print", 10))
    )

    private val replayLandings = listOf(
        listOf(Land(2, "Declare", 4), Land(4, "Print", 6), Land(9, "Assign", 7), Land(35, "Print", 10)),
        listOf(Land(4, "Print", 6), Land(3, "Declare", 5), Land(4, "Print", 6), Land(4, "Print", 6), Land(16, "Assign", 7), Land(5, "Condition", 6)),
        listOf(Land(2, "Declare", 4), Land(2, "Declare", 4), Land(4, "Declare", 6), Land(3, "Declare", 5), Land(3, "Condition", 5)),
        listOf(Land(4, "Op", 6), Land(3, "Op", 5), Land(11, "Assign", 6), Land(13, "Condition", 5)),
        listOf(Land(5, "Assign", 6), Land(13, "Condition", 5), Land(18, "Print", 12), Land(18, "Print", 12))
    )

    private val predictAnswers = listOf(listOf("6 at", "3"), listOf("cat car", "false true", "aba"), listOf("ybo ard 3", "[10][45]", "peach"), listOf("xabc4", "lem"), listOf("rew", "3 a"))

    private val traceCells = listOf(
        listOf(listOf("0", "\"jc\""), listOf("1", "\"jcao\""), listOf("2", "\"jcaovd\""), listOf("3", "\"jcaovdae\"")),
        listOf(listOf("0", "\"ab0\"", "\"ab\""), listOf("1", "\"ab01\"", "\"ab\""), listOf("2", "\"ab012\"", "\"ab\"")),
        listOf(listOf("\"bb,ccc,d\"", "2"), listOf("\"ccc,d\"", "3"), listOf("\"d\"", "-1")),
        listOf(listOf("1", "\"b_nana!\""), listOf("3", "\"b_n_na!\""), listOf("5", "\"b_n_n_!\"")),
        listOf(listOf("1", "4", "\"tlanep\""), listOf("2", "3", "\"teanlp\""), listOf("3", "2", "\"tenalp\""))
    )

    /** What the fixed code prints, and what the planted bug prints (null: the same). */
    private val fixOutputs = listOf(
        listOf("1" to "0", "2" to "1", "0" to null),
        listOf("HI!" to "hi!", "OK!" to null, "GO ON!" to "Go on!"),
        listOf("[ab]" to null, "[]" to "[-x]", "[abc]" to null),
        listOf("a_b_c" to "a b c", "ab" to null, ".x." to " x"),
        listOf("true" to "false", "false" to null, "true" to null, "true" to "false")
    )

    private val writeOutputs = listOf(
        listOf("3", "0", "0", "1", "1", "1", "2"),
        listOf("2", "0", "0", "2", "0", "2"),
        listOf("cream-ice", "hello", "up-", "-up", "b-c-a", "y-x"),
        listOf("****5678", "***", "abc", "ab", "", "*****t"),
        listOf("1", "0", "0", "0", "1", "3", "2")
    )

    private val mutantFails = listOf(
        mapOf("counts-same" to listOf("t1", "t2", "t4", "t5", "t6", "t7"), "starts-at-1" to listOf("t4", "t5"), "stops-early" to listOf("t4", "t6"), "one-word" to listOf("t1", "t4", "t5", "t6", "t7")),
        mapOf("uses-==" to listOf("t4"), "compares-first" to listOf("t1", "t5"), "stops-early" to listOf("t1", "t4", "t6"), "counts-different" to listOf("t1", "t4", "t5", "t6")),
        mapOf("keeps-dash" to listOf("t1", "t3", "t4", "t5", "t6"), "above-0" to listOf("t3"), "no-dash" to listOf("t1", "t3", "t4", "t5", "t6"), "last-dash" to listOf("t5"), "same-order" to listOf("t1", "t3", "t4", "t5", "t6")),
        mapOf("returns-s" to listOf("t1", "t2", "t6"), "one-less" to listOf("t1", "t2", "t6"), "keeps-first" to listOf("t1", "t2", "t6")),
        mapOf("stops-at-first" to listOf("t6", "t7"), "counts-same" to listOf("t2", "t5", "t6", "t7"), "counts-twice" to listOf("t1", "t5", "t6", "t7"), "only-i-moves" to listOf("t1", "t2", "t6"))
    )

    private fun programsOf(l: Lesson) = l.watch.map { it.id to (it.program to it.viz) } + l.predict.map { it.id to (it.program to it.viz) } + l.trace.map { it.id to (it.program to it.viz) }

    /** Output as the grader compares it: no trailing spaces on a line, no trailing empty lines. */
    private fun norm(text: String): String = text.lines().joinToString("\n") { it.trimEnd() }.trimEnd(Char(10))

    // ---- The lessons ----

    @Test
    fun theHeadsDaysAndWarmUpsAreTheOnesOfTheSpecification() {
        assertEquals(
            listOf("A String is indexed characters", "Strings never change", "The core methods", "StringBuilder", "Reverse and palindrome"),
            days.map { it.title },
        )
        assertEquals((97..101).toList(), days.map { it.day })
        assertEquals(listOf(7), days.map { it.stage }.distinct())
        assertEquals(
            listOf("java-s06-l01" to "p2", "java-s01-l11" to "p2", "java-s07-l01" to "p1", "java-s07-l02" to "p1", "java-s06-l07" to "p1"),
            days.map { d -> d.warmup!!.let { it.lesson to it.item } },
        )
        assertEquals(listOf(20, 25, 25, 25, 25), days.map { it.minutes })
        assertEquals(List(5) { 3 }, days.map { it.watch.size })
        assertEquals(listOf(2, 3, 3, 2, 2), days.map { it.predict.size })
        assertEquals(List(5) { 1 }, days.map { it.trace.size })
        assertEquals(listOf(3, 3, 3, 3, 4), days.map { it.fix.tests.size })
        assertEquals(listOf(7, 6, 6, 6, 7), days.map { it.write.tests.size })
        assertEquals(listOf(4, 4, 5, 3, 4), days.map { it.write.mutants.size })
        assertEquals(List(5) { "functions" }, days.map { it.fix.mode.name.lowercase() })
        assertEquals(List(5) { "functions" }, days.map { it.write.mode.name.lowercase() })
    }

    /** Each Stage 7 lesson marks exactly the item the specification names; M35 also marks three older items. */
    @Test
    fun theWarmUpItemsAreMarked() {
        // Day 98 also marks `p2` since M41 (Day 113's warm-up), so it has two marked items.
        assertEquals(listOf("p1", "p1", "p1", "p1", "p2"), days.map { l -> l.predict.filter { it.warmupOk }.map { it.id }.first() })
        assertEquals(listOf("p1", "p2"), days[1].predict.filter { it.warmupOk }.map { it.id })
        assertEquals(listOf("p1", "p2"), TestLessons.lesson("java-s01-l11").predict.filter { it.warmupOk }.map { it.id })
        assertEquals(listOf("p1", "p2"), TestLessons.lesson("java-s06-l01").predict.filter { it.warmupOk }.map { it.id })
        assertEquals(listOf("p1", "p2"), TestLessons.lesson("java-s06-l07").predict.filter { it.warmupOk }.map { it.id })
    }

    @Test
    fun theLearnListHoldsDays97To101InStageSeven() {
        val course = LessonJson.parseCourse(TestLessons.courseText)
        val stage = course.stages.single { it.id == "s07" }
        assertEquals("Strings", stage.title)
        assertEquals(7, stage.number)
        assertEquals((1..10).map { "java-s07-l%02d".format(it) }, stage.lessons)
        assertEquals(course.stages[course.stages.size - 3], stage)
        assertEquals((1..126).toList(), course.lessonIds.map { TestLessons.lesson(it).day })
    }

    @Test
    fun everyProgramIsAWholeFileAndShowsTheBoxesOrTheHeapGraph() {
        for (lesson in days) {
            for ((id, pv) in programsOf(lesson)) {
                val (program, viz) = pv
                assertEquals(ProgramFrame.FILE, program.frame)
                assertEquals("${lesson.id} $id", "public class Main {", program.code.first())
                assertTrue("${lesson.id} $id: boxes or the heap graph", viz.any { it is VizSpec.IndexedBoxes || it is VizSpec.HeapGraph })
                assertFalse("${lesson.id} $id: a method besides main", program.code.any { it.trim().startsWith("static ") })
                assertFalse("${lesson.id} $id: frames", VizSpec.StackFrames in viz)
            }
            assertTrue("${lesson.id}: the Fix shows the frames", VizSpec.StackFrames in lesson.fix.viz)
            assertTrue("${lesson.id}: the Write shows the frames", VizSpec.StackFrames in lesson.write.viz)
            val code = lesson.fix.code + lesson.fix.fixed + lesson.write.solution + lesson.fix.tests.flatMap { it.driver } + lesson.write.tests.flatMap { it.driver }
            assertTrue("${lesson.id}: no import or Arrays in functions mode", code.none { "Arrays" in it || it.startsWith("import") })
        }
    }

    /** The heap graph with the Strings drawn: every Watch, `p1`, `p2`, the Trace and the Fix of Day 98, and Day 100's Watch 1. */
    @Test
    fun theHeapGraphIsOnDay98AndDay100Watch1() {
        fun heap(viz: List<VizSpec>) = viz.filterIsInstance<VizSpec.HeapGraph>().map { it.showStrings }
        val day98 = days[1]
        for (w in day98.watch) assertEquals("98 ${w.id}", listOf(true), heap(w.viz))
        for (p in day98.predict) assertEquals("98 ${p.id}", if (p.id == "p3") listOf<Boolean>() else listOf(true), heap(p.viz))
        assertEquals(listOf(true), heap(day98.trace[0].viz))
        assertEquals(listOf(true), heap(day98.fix.viz))
        assertEquals(listOf(true), heap(days[3].watch[0].viz))
        assertEquals(listOf<Boolean>(), heap(days[3].watch[1].viz))
        for (i in listOf(0, 2, 4)) assertEquals(listOf<Boolean>(), days[i].watch.flatMap { heap(it.viz) })
    }

    @Test
    fun thePointersAreThoseOfTheSpecification() {
        fun boxes(v: List<VizSpec>) = v.filterIsInstance<VizSpec.IndexedBoxes>().single()
        assertEquals(listOf("i"), boxes(days[0].watch[1].viz).pointers)
        assertEquals(listOf("s"), boxes(days[0].watch[0].viz).vars)
        assertEquals(listOf("a", "b"), boxes(days[0].trace[0].viz).vars)
        assertEquals(listOf("cut"), boxes(days[2].watch[0].viz).pointers)
        assertEquals(listOf("sb"), boxes(days[3].watch[1].viz).vars)
        assertEquals(listOf("i", "j"), boxes(days[4].watch[1].viz).pointers)
        assertEquals(listOf("i", "j"), boxes(days[4].write.viz).pointers)
        assertEquals(listOf("words"), boxes(days[1].write.viz).vars)
    }

    @Test
    fun everyProgramTakesTheNumberOfStepsOfTheSpecification() {
        for ((lesson, counts) in days.zip(stepCounts)) {
            assertEquals("${lesson.id} watch", counts.first, lesson.watch.map { TestLessons.trace(it.program).steps.size })
            assertEquals("${lesson.id} predict", counts.second, lesson.predict.map { TestLessons.trace(it.program).steps.size })
            assertEquals("${lesson.id} trace", counts.third, lesson.trace.map { TestLessons.trace(it.program).steps.size })
        }
    }

    private fun landings(refs: List<StepRef>, program: Program): List<Land> {
        val trace = TestLessons.trace(program)
        return refs.map { ref ->
            val step = trace.steps[requireNotNull(trace.find(ref)) { "no step for $ref" }]
            Land(step.index, step.eventName, step.line)
        }
    }

    @Test
    fun everyWatchNoteLandsOnTheStepItDescribes() {
        for ((lesson, expected) in days.zip(noteLandings)) {
            val actual = lesson.watch.flatMap { w -> landings(w.notes.map { it.at }, w.program) }
            assertEquals(lesson.id, expected, actual)
        }
    }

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
            for (item in lesson.predict) {
                assertEquals("${lesson.id} ${item.id}: a one-line answer is typed", InputKind.TEXT, item.input)
                assertFalse("${lesson.id} ${item.id}: no wrong answer is the answer", item.wrong.any { norm(it.answer) == norm(predictAnswer(item, TestLessons.trace(item.program))) })
            }
        }
    }

    @Test
    fun theTraceTablesHoldTheValuesTheirColumnNotesTalkAbout() {
        for ((lesson, expected) in days.zip(traceCells)) {
            val item = lesson.trace[0]
            val key = traceTable(item, TestLessons.trace(item.program))
            assertEquals(lesson.id, expected, key.cells.map { row -> row.map { it.trim() } })
            assertTrue("${lesson.id}: 3 to 12 rows", key.cells.size in 3..12)
        }
    }

    /** Only Day 97's Watch 3 crashes, and it says so; the JDK's message is the interpreter's. */
    @Test
    fun onlyDay97Watch3CrashesWithTheJdksMessage() {
        for (lesson in days) for (w in lesson.watch) {
            assertEquals("${lesson.id} ${w.id}", if (lesson.id == "java-s07-l01" && w.id == "w3") "crash:StringIndexOutOfBoundsException" else "normal", w.program.ends)
        }
        val outcome = TestLessons.trace(days[0].watch[2].program).outcome as Outcome.Uncaught
        assertEquals("StringIndexOutOfBoundsException", outcome.typeName)
        assertEquals("Index 4 out of bounds for length 4", outcome.message)
    }

    // ---- The Fix ----

    @Test
    fun theBuggyCodeOfEveryFixPrintsWhatTheSpecificationSaysAndTheFixedCodePasses() {
        for ((i, lesson) in days.withIndex()) {
            val expected = fixOutputs[i]
            val fix = lesson.fix
            val buggy = grader.runTests(lesson, fix.mode, fix.code, fix.tests, fix.fixed)
            val fixed = grader.runTests(lesson, fix.mode, fix.fixed, fix.tests, fix.fixed)
            assertTrue("${lesson.id}: the fixed code passes every test", fixed.passed)
            assertEquals("${lesson.id}: what the fixed code prints", expected.map { norm(it.first) }, fixed.results.map { norm(it.actual) })
            assertEquals("${lesson.id}: the tests the planted bug fails", expected.map { it.second == null }, buggy.results.map { it.passed })
            assertEquals("${lesson.id}: what the planted bug prints", expected.map { norm(it.second ?: it.first) }, buggy.results.map { norm(it.actual) })
        }
    }

    // ---- The Write ----

    @Test
    fun theSolutionPrintsWhatTheSpecificationSaysOnEveryTest() {
        for ((lesson, expected) in days.zip(writeOutputs)) {
            val write = lesson.write
            val report = grader.runTests(lesson, write.mode, write.solution, write.tests, write.solution)
            assertTrue("${lesson.id}: the solution passes every test", report.passed)
            assertEquals(lesson.id, expected, report.results.map { norm(it.expected) })
        }
    }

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

    /** Day 101's `only-i-moves` removes a line: `j--;` is replaced by nothing. */
    @Test
    fun day101OneMutantRemovesALine() {
        val m = days[4].write.mutants.single { it.id == "only-i-moves" }
        assertEquals("", m.replace)
        val code = Misconceptions.mutate(days[4].write.solution, m)!!
        assertFalse(code.any { it.trim() == "j--;" })
        assertTrue(days.flatMap { it.write.mutants }.none { it.also != null })
    }

    @Test
    fun noWritePromptShowsAMethodSignature() {
        val typedParameter = Regex("""\w+\s*\(\s*(int|double|boolean|String|char)(\[\])*\s+\w+""")
        for (lesson in days) {
            val prompt = lesson.write.prompt.joinToString(" ")
            assertTrue("${lesson.id}: at most 4 lines", lesson.write.prompt.size <= 4)
            for (line in lesson.write.prompt) {
                assertTrue("${lesson.id}: a prompt line is at most 50 characters: $line", line.length <= 50)
                assertFalse("${lesson.id}: $line shows a parameter type", typedParameter.containsMatchIn(line))
                for (word in listOf("static", "void", "public", "return type")) {
                    assertFalse("${lesson.id}: '$word' in $line", Regex("\\b${Regex.escape(word)}\\b").containsMatchIn(line))
                }
            }
            for (header in lesson.write.solution.map { it.trim() }.filter { it.startsWith("static ") && it.endsWith("{") }) {
                assertFalse("${lesson.id}: the header $header", header.trimEnd('{').trim() in prompt)
            }
        }
        assertTrue("gives back" in days[0].write.prompt.joinToString(" "))
    }

    /** Each Write has a test whose driver stores the value in a variable of its type (the M25 finding). */
    @Test
    fun everyWriteHasATypedDriverLine() {
        val typed = Regex("""^(int|String) \w+ = \w+\(.*\);$""")
        for (lesson in days) {
            val lines = lesson.write.tests.flatMap { it.driver }.filter { typed.matches(it.trim()) }
            assertEquals("${lesson.id}: one typed driver line", 1, lines.size)
        }
    }

    // ---- The mistakes a typed driver line catches ----

    private fun rejectedOnTheDriver(lesson: Lesson, code: List<String>): Feedback {
        val report = grader.runTests(lesson, lesson.write.mode, code, lesson.write.tests, lesson.write.solution)
        assertTrue("${lesson.id}: the program is rejected", report.rejected.isNotEmpty())
        assertTrue(report.results.isEmpty())
        assertTrue("${lesson.id}: the error is below the learner's lines", report.rejected.first().span.startLine > code.size + 1)
        return grader.explain(lesson, report, lesson.write.mutants, lesson.write.solution, lesson.write.tests)
    }

    @Test
    fun aWrongReturnTypeIsToldTheReturnType() {
        val wrong = listOf(
            listOf("static boolean differ(String a, String b) {", "    return a.length() > 0;", "}"),
            listOf("static boolean repeats(String[] words) {", "    return words.length > 0;", "}"),
            listOf("static int swap(String s) {", "    return s.length();", "}"),
            listOf("static int hide(String s, int k) {", "    return k;", "}"),
            listOf("static boolean fixes(String s) {", "    return s.length() > 0;", "}"),
        )
        for ((lesson, code) in days.zip(wrong)) {
            val feedback = rejectedOnTheDriver(lesson, code)
            assertEquals(lesson.id, "wrong-return-type", feedback.misconceptionId)
        }
    }

    // ---- Lesson-specific checks ----

    /** Day 98's test 4 needs `new String("ab")` so that the `==` mutant fails: equal literals are one object. */
    @Test
    fun day98TheEqualsSignMutantNeedsWordsMadeWhileTheProgramRuns() {
        val write = days[1].write
        assertTrue(write.tests[3].driver.any { "new String(" in it })
        assertEquals(listOf("t4"), mutantFails[1].getValue("uses-=="))
    }

    /** Day 99: a dash at place 0 is a real place; -1 is the only "not there". */
    @Test
    fun day99TheDashAtPlaceZeroAndNoDash() {
        val write = days[2].write
        val report = grader.runTests(days[2], write.mode, write.solution, write.tests, write.solution)
        assertEquals("up-", norm(report.results[2].actual))
        assertEquals("-up", norm(report.results[3].actual))
        assertEquals("hello", norm(report.results[1].actual))
    }

    /** Day 100: k bigger than the length hides everything, and an empty text gives one empty line. */
    @Test
    fun day100KBiggerThanTheLengthAndAnEmptyText() {
        val write = days[3].write
        val report = grader.runTests(days[3], write.mode, write.solution, write.tests, write.solution)
        assertEquals("ab", norm(report.results[3].actual))
        assertEquals("", norm(report.results[4].actual))
        assertEquals("\n", report.results[4].actual.replace("\r", ""))
    }
}
