package com.javavisual.lesson

import com.javavisual.lesson.engine.Misconception
import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.Programs
import com.javavisual.lesson.model.Mutant
import com.javavisual.lesson.model.MutantEdit
import com.javavisual.lesson.model.TestCase
import com.javavisual.trace.Assembled
import com.javavisual.trace.Diagnostic
import com.javavisual.trace.DiagnosticKind
import com.javavisual.trace.Event
import com.javavisual.trace.Frame
import com.javavisual.trace.FrameState
import com.javavisual.trace.HeapId
import com.javavisual.trace.LanguageId
import com.javavisual.trace.LoopPart
import com.javavisual.trace.Outcome
import com.javavisual.trace.RunResult
import com.javavisual.trace.Span
import com.javavisual.trace.Step
import com.javavisual.trace.Trace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MisconceptionsTest {
    private val solution = TestLessons.example.write.solution

    // ---- Mutants ----

    @Test
    fun aMutantChangesOneLineOfTheSolution() {
        val mutant = TestLessons.example.write.mutants.first { it.id == "inner-limit-n" }
        val code = Misconceptions.mutate(solution, mutant)!!
        assertEquals("    for (int j = 1; j <= n; j++) {", code[1])
        assertEquals(solution.filterIndexed { i, _ -> i != 1 }, code.filterIndexed { i, _ -> i != 1 })
        // The solution itself is not touched.
        assertEquals("    for (int j = 1; j <= i; j++) {", solution[1])
    }

    @Test
    fun anEmptyReplacementRemovesTheText() {
        val mutant = TestLessons.example.write.mutants.first { it.id == "no-line-break" }
        assertEquals("    ", Misconceptions.mutate(solution, mutant)!![4])
    }

    @Test
    fun aMutantThatDoesNotFitGivesNothing() {
        fun mutant(line: Int, find: String) = Mutant(id = "m", line = line, find = find, replace = "x", why = "why")
        assertNull("find is not on the line", Misconceptions.mutate(solution, mutant(2, "j <= n")))
        assertNull("find is on the line twice", Misconceptions.mutate(solution, mutant(2, "j")))
        assertNull("no such line", Misconceptions.mutate(solution, mutant(9, "j")))
        assertNull("no such line", Misconceptions.mutate(solution, mutant(0, "j")))
        assertNull("nothing to find", Misconceptions.mutate(solution, mutant(2, "")))
    }

    // ---- Two-line mutants ----

    private val rectangle = TestLessons.day24.write.solution

    private fun twoLines(line: Int, find: String, replace: String, also: MutantEdit) =
        Mutant(id = "m", line = line, find = find, replace = replace, also = also, why = "why")

    @Test
    fun aTwoLineMutantChangesBothLinesOfTheUnchangedSolution() {
        val mutant = TestLessons.day24.write.mutants.first { it.id == "limits-swapped" }
        val code = Misconceptions.mutate(rectangle, mutant)!!
        assertEquals("for (int i = 1; i <= cols; i++) {", code[0])
        assertEquals("    for (int j = 1; j <= rows; j++) {", code[1])
        assertEquals(rectangle.drop(2), code.drop(2))
        assertEquals("for (int i = 1; i <= rows; i++) {", rectangle[0])
    }

    @Test
    fun theSecondEditLooksAtTheSolutionNotAtWhatTheFirstEditLeft() {
        // Each edit writes the text the other one looks for, on the other's line: neither sees it.
        val mutant = twoLines(1, "i <= rows", "j <= cols", MutantEdit(2, "j <= cols", "i <= rows"))
        val code = Misconceptions.mutate(rectangle, mutant)!!
        assertEquals("for (int i = 1; j <= cols; i++) {", code[0])
        assertEquals("    for (int j = 1; i <= rows; j++) {", code[1])
        // The order of the two edits in the file does not matter.
        val turned = twoLines(2, "j <= cols", "i <= rows", MutantEdit(1, "i <= rows", "j <= cols"))
        assertEquals(code, Misconceptions.mutate(rectangle, turned))
    }

    @Test
    fun aStatementIsMovedByEmptyingItsLineAndAddingItToAnother() {
        val mutant = TestLessons.day24.write.mutants.first { it.id == "println-in-inner-loop" }
        val code = Misconceptions.mutate(rectangle, mutant)!!
        assertEquals("        System.out.print(\"*\"); System.out.println();", code[2])
        assertEquals("    ", code[4])
        assertEquals(rectangle.size, code.size)
    }

    @Test
    fun aSecondEditThatDoesNotFitGivesNothing() {
        fun mutant(also: MutantEdit) = twoLines(1, "i <= rows", "i <= cols", also)
        assertNull("find is not on the line", Misconceptions.mutate(rectangle, mutant(MutantEdit(2, "j <= rows", "x"))))
        assertNull("find is on the line twice", Misconceptions.mutate(rectangle, mutant(MutantEdit(2, "j", "x"))))
        assertNull("no such line", Misconceptions.mutate(rectangle, mutant(MutantEdit(7, "j", "x"))))
        assertNull("nothing to find", Misconceptions.mutate(rectangle, mutant(MutantEdit(2, "", "x"))))
        assertNull("the line of the first edit", Misconceptions.mutate(rectangle, mutant(MutantEdit(1, "int i", "int k"))))
        // A first edit that does not fit is not saved by a second one that does.
        assertNull(Misconceptions.mutate(rectangle, twoLines(1, "i <= cols", "x", MutantEdit(2, "j <= cols", "j <= rows"))))
    }

    @Test
    fun occursOnceIsWhatTheValidatorAsks() {
        assertTrue(Misconceptions.occursOnce(rectangle, 2, "j <= cols"))
        assertFalse(Misconceptions.occursOnce(rectangle, 2, "j"))
        assertFalse(Misconceptions.occursOnce(rectangle, 2, "i <= rows"))
        assertFalse(Misconceptions.occursOnce(rectangle, 0, "i"))
    }

    // ---- Crashes ----

    private val frame = Frame(0, null, "main", 4, null, emptyList(), emptyList(), emptyList(), FrameState.UNWINDING)

    /** A run that ended with an uncaught exception thrown in a method named [function]. */
    private fun crashed(type: String, message: String?, function: String = "main"): Trace {
        val thrown = Step(0, 4, Span(4, 1, 4, 2), Event.Throw(HeapId(1), type, message), listOf(frame.copy(name = function)), emptyList(), emptyMap(), 0, "")
        val unwind = thrown.copy(index = 1, event = Event.Unwind(0, "main"), frames = listOf(frame))
        return Trace(language = LanguageId.JAVA, source = "", steps = listOf(thrown, unwind), stdout = "", outcome = Outcome.Uncaught(type, message, HeapId(1)))
    }

    @Test
    fun aRealDivisionByZeroIsCrashArithmetic() {
        val trace = TestLessons.body("int a = 5;", "int b = a - a;", "System.out.println(a / b);")
        assertEquals(Misconception("crash-arithmetic"), Misconceptions.crash(trace))
    }

    @Test
    fun anIndexCrashNamesTheIndexAndTheLastValidOne() {
        val found = Misconceptions.crash(crashed("ArrayIndexOutOfBoundsException", "Index 5 out of bounds for length 5"))
        assertEquals(Misconception("crash-index", mapOf("index" to "5", "last" to "4")), found)
        assertEquals(
            Misconception("crash-index", mapOf("index" to "-1", "last" to "2")),
            Misconceptions.crash(crashed("StringIndexOutOfBoundsException", "Index -1 out of bounds for length 3")),
        )
        // Nothing to say about a last index: the general rule takes over.
        assertEquals("crash-other", Misconceptions.crash(crashed("ArrayIndexOutOfBoundsException", "Index 0 out of bounds for length 0"))!!.id)
        assertEquals("crash-other", Misconceptions.crash(crashed("StringIndexOutOfBoundsException", "begin 2, end 9, length 5"))!!.id)
    }

    @Test
    fun aNullCrashNamesTheVariableWhenTheMessageDoes() {
        val found = Misconceptions.crash(crashed("NullPointerException", "Cannot invoke \"String.length()\" because \"name\" is null"))
        assertEquals(Misconception("crash-null", mapOf("name" to "name")), found)
        assertEquals(
            Misconception("crash-other", mapOf("exception" to "NullPointerException")),
            Misconceptions.crash(crashed("NullPointerException", null)),
        )
    }

    @Test
    fun aStackOverflowNamesTheMethodThatWasRunning() {
        val found = Misconceptions.crash(crashed("StackOverflowError", null, function = "countDown"))
        assertEquals(Misconception("crash-stack", mapOf("function" to "countDown")), found)
    }

    @Test
    fun anyOtherCrashNamesTheException() {
        val found = Misconceptions.crash(crashed("NumberFormatException", "For input string: \"x\""))
        assertEquals(Misconception("crash-other", mapOf("exception" to "NumberFormatException")), found)
    }

    @Test
    fun aRunThatDidNotCrashHasNoCrashRule() {
        assertNull(Misconceptions.crash(TestLessons.body("int a = 5;")))
    }

    // ---- Loops that never end ----

    private fun learnerRun(vararg code: String): Trace {
        val source = "public class Main {\n    public static void main(String[] args) {\n" + code.joinToString("\n") + "\n    }\n}\n"
        return (TestLessons.programs.run(LanguageId.JAVA, source, Programs.LEARNER_LIMITS) as RunResult.Ran).trace
    }

    @Test
    fun theEndlessLoopIsTheOneThatKeepsGoingRound() {
        // The inner loop never ends: j is never changed. Line 4 is the inner loop.
        val trace = learnerRun("for (int i = 1; i <= 3; i++) {", "    for (int j = 1; j <= i; ) {", "        System.out.print(j);", "    }", "}")
        assertEquals(Outcome.LimitHit(com.javavisual.trace.LimitKind.STEPS), trace.outcome)
        val endless = Misconceptions.endlessLoop(trace)!!
        assertEquals(4, endless.loop.loopLine)
        assertEquals(Misconception("infinite-loop", mapOf("condition" to "j <= i")), Misconceptions.infiniteLoop(trace, endless))

        val third = trace.steps[Misconceptions.thirdRound(trace, endless)]
        val position = third.frames.last().loops.last()
        assertEquals(4, position.loopLine)
        assertEquals(3, position.iteration)
        // It is the very first step of that round.
        assertTrue(trace.steps[third.index - 1].frames.last().loops.none { it.loopLine == 4 && it.iteration >= 3 })
    }

    @Test
    fun anOuterLoopCanBeTheEndlessOne() {
        // The inner loop is fine; the outer counter is set back in every round. Line 3 is the outer loop.
        val trace = learnerRun("for (int i = 1; i <= 3; i++) {", "    for (int j = 1; j <= 2; j++) {", "        i = 1;", "    }", "}")
        val endless = Misconceptions.endlessLoop(trace)!!
        assertEquals(3, endless.loop.loopLine)
        assertEquals("i <= 3", Misconceptions.infiniteLoop(trace, endless).values["condition"])
    }

    @Test
    fun aDoWhileAndALoopWithoutAConditionAreNamedToo() {
        val doWhile = learnerRun("int i = 1;", "do {", "    System.out.print(i);", "} while (i < 3);")
        assertEquals("i < 3", Misconceptions.infiniteLoop(doWhile, Misconceptions.endlessLoop(doWhile)!!).values["condition"])
        val bare = learnerRun("int i = 1;", "for (;;) {", "    i++;", "}")
        assertEquals("for (;;)", Misconceptions.infiniteLoop(bare, Misconceptions.endlessLoop(bare)!!).values["condition"])
    }

    @Test
    fun aRunThatEndedHasNoEndlessLoop() {
        assertNull(Misconceptions.endlessLoop(TestLessons.body("for (int i = 1; i <= 3; i++) {", "}")))
    }

    @Test
    fun loopPartsAreWhatTheSearchReliesOn() {
        // The check of a loop is a Condition step whose innermost loop is at CONDITION.
        val trace = TestLessons.body("for (int i = 1; i <= 2; i++) {", "}")
        val checks = trace.steps.filter { it.event is Event.Condition }
        assertEquals(3, checks.size)
        assertTrue(checks.all { it.frames.last().loops.last().part == LoopPart.CONDITION })
    }

    // ---- The shape of a wrong output ----

    private fun shape(expected: String, actual: String) = Misconceptions.outputShape(expected, actual)?.id

    @Test
    fun outputShapeRules() {
        assertEquals("nothing-printed", shape("1\n2\n", ""))
        assertEquals("output-stops-early", shape("1\n2\n3\n", "1\n2\n"))
        assertEquals("output-stops-early", shape("1 2 3\n", "1 2\n"))
        assertEquals("output-too-long", shape("1\n2\n", "1\n2\n3\n"))
        assertEquals("output-too-long", shape("", "*\n"))
        assertEquals("extra-line-breaks", shape("123\n", "1\n2\n3\n"))
        // println(j + " ") where print(j + " ") was meant.
        assertEquals("extra-line-breaks", shape("1 2 3 \n", "1 \n2 \n3 \n"))
        assertEquals("missing-line-breaks", shape("*\n**\n", "***\n"))
        assertEquals("spacing-only", shape("1 2 3\n", "123\n"))
        assertEquals("spacing-only", shape("  *\n ***\n", "*\n***\n"))
        assertEquals("case-only", shape("Even\n", "even\n"))
        assertEquals("integer-division", shape("Average: 3.5\n", "Average: 3\n"))
        assertEquals("integer-division", shape("3.5\n2.25\n", "3.0\n2.0\n"))
    }

    @Test
    fun theFirstRuleThatFitsWins() {
        // Also a prefix of the expected output: stops early comes before missing line breaks.
        assertEquals("output-stops-early", shape("12\n3\n", "12\n"))
        // Only blank lines were printed: that is not "nothing", and not a right start either.
        assertNull(shape("1\n", "\n\n"))
    }

    @Test
    fun outputsThatFitNoRule() {
        assertNull(shape("1\n2\n", "2\n1\n"))
        assertNull(shape("3.5\n", "4\n"))
        assertNull("equal after normalizing", shape("1 \n", "1\n\n"))
        // As many line breaks, in other places.
        assertNull(shape("12\n3\n", "1\n23\n"))
    }

    // ---- Programs that were rejected ----

    private val assembled = Assembled(
        source = "public class Main {\n    static void show(int n) {\n    }\n\n    public static void main(String[] args) {\n        System.out.println(show(7));\n    }\n}\n",
        editableFromLine = 2,
        editableLineCount = 2,
        indent = 4,
    )

    private fun diagnostic(code: String, line: Int, message: String = "message") =
        Diagnostic(if (code == "H001") DiagnosticKind.HARNESS else DiagnosticKind.COMPILE, code, Span(line, 9, line, 20), message)

    @Test
    fun anErrorOnADriverLineIsAboutTheLearnersMethod() {
        val test = TestCase(id = "t1", driver = listOf("System.out.println(show(7));"), show = "show(7)")
        fun rule(code: String) = Misconceptions.rejected(listOf(diagnostic(code, 6)), assembled, test)
        assertEquals(Misconception("prints-instead-of-returns", mapOf("call" to "show(7)")), rule("E008"))
        assertEquals("no-such-function", rule("E010")!!.id)
        // An unknown class is its own rule since M39 (a `types` driver names the learner's classes).
        assertEquals("no-such-class", rule("E026")!!.id)
        assertEquals("no-such-method", rule("E018")!!.id)
        assertEquals("private-member", rule("E019")!!.id)
        assertEquals("wrong-return-type", rule("E027")!!.id)
        assertEquals("wrong-parameters", rule("E009")!!.id)
        assertEquals("not-static", rule("E011")!!.id)
        assertEquals("wrong-return-type", rule("E002")!!.id)
        assertEquals("wrong-return-type", rule("E003")!!.id)
        assertNull("another error on a driver line", rule("E004"))
    }

    @Test
    fun anErrorOnTheLearnersOwnLinesIsShownAsItIs() {
        val test = TestCase(id = "t1", driver = listOf("System.out.println(show(7));"), show = "show(7)")
        assertNull(Misconceptions.rejected(listOf(diagnostic("E002", 2)), assembled, test))
        assertNull(Misconceptions.rejected(listOf(diagnostic("E009", 3)), assembled, test))
        // The first diagnostic that is about the driver decides.
        val found = Misconceptions.rejected(listOf(diagnostic("E002", 3), diagnostic("E011", 6)), assembled, test)
        assertEquals("not-static", found!!.id)
    }

    @Test
    fun withoutShowTheDriverLineItselfIsTheCall() {
        val test = TestCase(id = "t1", driver = listOf("System.out.println(show(7));"))
        val found = Misconceptions.rejected(listOf(diagnostic("E008", 6)), assembled, test)
        assertEquals("System.out.println(show(7));", found!!.values["call"])
    }

    @Test
    fun aMissingInputVariableIsNamed() {
        val test = TestCase(id = "t1", inputs = mapOf("n" to "5", "name" to "\"Ada\""))
        val found = Misconceptions.rejected(listOf(diagnostic("H001", 2, "main has no variable named name with a starting value.")), assembled, test)
        assertEquals(Misconception("input-variable-missing", mapOf("name" to "name")), found)
    }

    // ---- The wording ----

    @Test
    fun theTextOfARuleHasItsPlaceholdersFilledIn() {
        val generic = TestLessons.generic
        assertEquals("j <= i never becomes false. Nothing in the loop changes it.", generic.text(Misconception("infinite-loop", mapOf("condition" to "j <= i"))))
        assertEquals("Index 5 does not exist. The last valid index is 4.", generic.text(Misconception("crash-index", mapOf("index" to "5", "last" to "4"))))
        assertNull(generic.text(Misconception("no-such-rule")))
    }

    @Test
    fun everyRuleOfTheFileIsKnownAndInTheOrderOfTheDocument() {
        assertEquals(Misconceptions.RULES.map { it.id }, TestLessons.generic.rules.map { it.id })
    }
}
