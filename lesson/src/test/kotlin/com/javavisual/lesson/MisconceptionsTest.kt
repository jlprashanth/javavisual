package com.javavisual.lesson

import com.javavisual.interp.ts.NodeOracle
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
import com.javavisual.trace.WriteMode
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

    // ---- TypeScript (TS8): the tsc codes of a driver line ----

    private class TsCase(val code: String, val line: Int, val misconception: Misconception?)

    /**
     * Runs [code] with [driver] through the TypeScript runtime in [mode]; it must be rejected. The diagnostic the rule was found
     * for must be one the real tsc gives too, with the same code and line (when Node.js and tsc are installed). [tscSays] is
     * tsc's own code where the checker's differs for the same mistake (the checker says TS2322 where tsc names the missing member, TS2741).
     */
    private fun tsRejected(mode: WriteMode, code: String, driver: String, show: String? = null, tscSays: String? = null): TsCase {
        val test = TestCase(id = "t1", driver = driver.trimIndent().split('\n'), show = show)
        val assembled = TsLessons.programs.assemble(LanguageId.TYPESCRIPT, mode, code.trimIndent().split('\n'), test)
        val ran = TsLessons.programs.run(LanguageId.TYPESCRIPT, assembled.source, Programs.LEARNER_LIMITS, overrides = test.inputs)
        val diagnostics = (ran as? RunResult.Rejected)?.diagnostics ?: throw AssertionError("not rejected:\n${assembled.source}")
        if (NodeOracle.available) {
            val tsc = NodeOracle.ask(mapOf("x" to assembled.source)).getValue("x").diagnostics
            for (d in diagnostics) {
                assertTrue("tsc gives ${d.code} on line ${d.span.startLine}: ${tsc.map { "TS${it.code}@${it.line}" }}\n${assembled.source}", tsc.any { "TS${it.code}" == (tscSays ?: d.code) && it.line == d.span.startLine })
            }
        }
        val found = Misconceptions.rejectedBy(diagnostics, assembled, test, LanguageId.TYPESCRIPT)
        return TsCase(found?.first?.code ?: diagnostics.first().code, found?.first?.span?.startLine ?: diagnostics.first().span.startLine, found?.second)
    }

    private fun assertTsRule(rule: String?, case: TsCase, call: String? = null) {
        assertEquals(case.code, rule, case.misconception?.id)
        if (call != null) assertEquals(call, case.misconception?.values?.get("call"))
    }

    private val total = "function total(items: number[]): number {\n  return items.length;\n}"
    private val playlist = "class Playlist {\n  private songs: string[] = [];\n  constructor(public name: String) {}\n  add(song: string): void {\n    this.songs.push(song);\n  }\n}"

    @Test
    fun aTypeScriptNameThatIsNotThereIsAMissingFunctionOrClass() {
        val fn = tsRejected(WriteMode.FUNCTIONS, "function totl(items: number[]): number {\n  return 0;\n}", "console.log(total([1, 2]));", "total([1, 2])")
        assertTsRule("no-such-function", fn.also { assertEquals("TS2552", it.code) }, "total([1, 2])")
        val far = tsRejected(WriteMode.FUNCTIONS, "function count(items: number[]): number {\n  return 0;\n}", "console.log(sum([1, 2]));")
        assertEquals("TS2304", far.code)
        assertTsRule("no-such-function", far, "console.log(sum([1, 2]));")
        val cls = tsRejected(WriteMode.TYPES, "class Playlst {\n}", "const p = new Playlist(\"run\");\nconsole.log(p);")
        assertEquals("no-such-class", cls.misconception?.id)
        val far2 = tsRejected(WriteMode.TYPES, "class Songs {\n}", "const p = new Playlist(\"run\");\nconsole.log(p);")
        assertEquals("TS2304", far2.code)
        assertEquals("no-such-class", far2.misconception?.id)
    }

    @Test
    fun aTypeScriptPropertyThatIsNotThereIsAMissingMethodOrField() {
        val method = tsRejected(WriteMode.TYPES, "class Playlist {\n  add(song: string): void {}\n}", "const p = new Playlist();\np.add(\"a\");\nconsole.log(p.next());", "add, next")
        assertEquals("TS2339", method.code)
        assertTsRule("no-such-method", method, "add, next")
        val near = tsRejected(WriteMode.TYPES, "class Playlist {\n  nxt(): string { return \"\"; }\n}", "const p = new Playlist();\nconsole.log(p.next());")
        assertEquals("TS2551", near.code)
        assertEquals("no-such-method", near.misconception?.id)
        val field = tsRejected(WriteMode.TYPES, "class Playlist {\n  constructor(title: string) {}\n}", "const p = new Playlist(\"run\");\nconsole.log(p.name);")
        assertEquals("TS2339", field.code)
        assertEquals("no-such-field", field.misconception?.id)
    }

    @Test
    fun aTypeScriptPrivateMemberIsToldItIsPrivate() {
        val field = tsRejected(WriteMode.TYPES, "class Playlist {\n  constructor(private name: string) {}\n}", "const p = new Playlist(\"run\");\nconsole.log(p.name);")
        assertEquals("TS2341", field.code)
        assertEquals("private-member", field.misconception?.id)
        val method = tsRejected(WriteMode.TYPES, "class Playlist {\n  private next(): string { return \"\"; }\n}", "const p = new Playlist();\nconsole.log(p.next());")
        assertEquals("private-member", method.misconception?.id)
        val prot = tsRejected(WriteMode.TYPES, "class Playlist {\n  protected next(): string { return \"\"; }\n}", "const p = new Playlist();\nconsole.log(p.next());")
        assertEquals("TS2445", prot.code)
        assertEquals("private-member", prot.misconception?.id)
    }

    @Test
    fun aTypeScriptCallThatDoesNotFitTheParametersIsWrongParametersOrWrongConstructor() {
        val tooMany = tsRejected(WriteMode.FUNCTIONS, "function total(items: number[], extra: number): number {\n  return 0;\n}", "console.log(total([1, 2]));", "total([1, 2])")
        assertEquals("TS2554", tooMany.code)
        assertTsRule("wrong-parameters", tooMany, "total([1, 2])")
        val none = tsRejected(WriteMode.FUNCTIONS, "function total(): number {\n  return 0;\n}", "console.log(total([1, 2]));")
        assertEquals("wrong-parameters", none.misconception?.id)
        val wrongType = tsRejected(WriteMode.FUNCTIONS, "function total(items: string): number {\n  return 0;\n}", "console.log(total([1, 2]));")
        assertEquals("TS2345", wrongType.code)
        assertEquals("wrong-parameters", wrongType.misconception?.id)
        val method = tsRejected(WriteMode.TYPES, "class Playlist {\n  add(song: number): void {}\n}", "const p = new Playlist();\np.add(\"a\");")
        assertEquals("TS2345", method.code)
        assertEquals("wrong-parameters", method.misconception?.id)
        val ctorFew = tsRejected(WriteMode.TYPES, "class Playlist {\n  constructor(a: string, b: number) {}\n}", "const p = new Playlist(\"run\");\nconsole.log(p);")
        assertEquals("TS2554", ctorFew.code)
        assertEquals("wrong-constructor", ctorFew.misconception?.id)
        val ctorMany = tsRejected(WriteMode.TYPES, "class Playlist {\n}", "const p = new Playlist(\"run\");\nconsole.log(p);")
        assertEquals("wrong-constructor", ctorMany.misconception?.id)
        val ctorType = tsRejected(WriteMode.TYPES, "class Playlist {\n  constructor(n: number) {}\n}", "const p = new Playlist(\"run\");\nconsole.log(p);")
        assertEquals("TS2345", ctorType.code)
        assertEquals("wrong-constructor", ctorType.misconception?.id)
    }

    @Test
    fun aTypeScriptDriverDataThatDoesNotFitTheLearnersTypeIsWrongParameters() {
        val excess = tsRejected(WriteMode.FUNCTIONS, "interface Item {\n  name: string;\n}\nfunction names(items: Item[]): string {\n  return \"\";\n}", "console.log(names([\n  { name: \"pen\", price: 2 },\n]));")
        assertEquals("TS2353", excess.code)
        assertEquals("wrong-parameters", excess.misconception?.id)
        val missing = tsRejected(WriteMode.FUNCTIONS, "interface Item {\n  name: string;\n  price: number;\n  stock: number;\n}\nfunction names(items: Item[]): string {\n  return \"\";\n}", "console.log(names([\n  { name: \"pen\", price: 2 },\n]));")
        assertEquals("TS2741", missing.code)
        assertEquals("wrong-parameters", missing.misconception?.id)
        val inCtor = tsRejected(WriteMode.TYPES, "interface Spec {\n  name: string;\n  size: number;\n}\nclass Box {\n  constructor(spec: Spec) {}\n}", "const b = new Box({ name: \"a\" });\nconsole.log(b);")
        assertEquals("wrong-constructor", inCtor.misconception?.id)
    }

    @Test
    fun aTypeScriptValueOfTheWrongKindIsWrongReturnType() {
        val label = "function label(n: number): string {\n  return \"x\";\n}"
        val assigned = tsRejected(WriteMode.FUNCTIONS, label, "const n: number = label(3);\nconsole.log(n);", "label(3)")
        assertEquals("TS2322", assigned.code)
        assertTsRule("wrong-return-type", assigned, "label(3)")
        val inLibrary = tsRejected(WriteMode.FUNCTIONS, label, "console.log(Math.round(label(3)));")
        assertEquals("TS2345", inLibrary.code)
        assertEquals("wrong-return-type", inLibrary.misconception?.id)
        val member = tsRejected(WriteMode.FUNCTIONS, label, "console.log(label(3).push(1));")
        assertEquals("TS2339", member.code)
        assertEquals("wrong-return-type", member.misconception?.id)
        val kept = tsRejected(WriteMode.FUNCTIONS, "function nums(): number {\n  return 1;\n}", "const q = nums();\nconsole.log(q.length);")
        assertEquals("TS2339", kept.code)
        assertEquals("wrong-return-type", kept.misconception?.id)
        val indexed = tsRejected(WriteMode.FUNCTIONS, "function nums(): number {\n  return 1;\n}", "const q = nums();\nconsole.log(q[0]);")
        assertEquals("TS7053", indexed.code)
        assertEquals("wrong-return-type", indexed.misconception?.id)
    }

    @Test
    fun aTypeScriptValueOfOneOfTheProgramsClassesWhereAnotherIsNeededIsNotAKindOf() {
        val classes = "class Animal {\n  legs = 4;\n}\nclass Bird {\n  wings = 2;\n}\nfunction pet(): Bird {\n  return new Bird();\n}"
        val assigned = tsRejected(WriteMode.TYPES, classes, "const a: Animal = pet();\nconsole.log(a);", tscSays = "TS2741")
        assertEquals("TS2322", assigned.code)
        assertEquals("not-a-kind-of", assigned.misconception?.id)
        // tsc names the missing member (TS2741) where the checker says TS2322: the same rule.
        val source = Assembled(source = "class Animal {\n  legs = 4;\n}\nclass Bird {\n  wings = 2;\n}\n\nconst a: Animal = new Bird();\n", editableFromLine = 1, editableLineCount = 5, indent = 0)
        val missing = Diagnostic(DiagnosticKind.COMPILE, "TS2741", Span(8, 7, 8, 8), "legs is missing, but Animal needs it.")
        assertEquals("not-a-kind-of", Misconceptions.rejected(listOf(missing), source, TestCase(id = "t1", driver = listOf("const a: Animal = new Bird();")), LanguageId.TYPESCRIPT)!!.id)
        val argument = tsRejected(WriteMode.TYPES, classes + "\nfunction walk(a: Animal): number {\n  return a.legs;\n}", "console.log(walk(pet()));")
        assertEquals("TS2345", argument.code)
        assertEquals("not-a-kind-of", argument.misconception?.id)
    }

    @Test
    fun aTypeScriptFunctionThatLogsWhereItShouldReturnIsToldSo() {
        val logs = tsRejected(WriteMode.FUNCTIONS, "function total(items: number[]): number {\n  console.log(items.length);\n}", "console.log(total([1, 2]));", "total([1, 2])")
        assertEquals("TS2355", logs.code)
        assertEquals(1, logs.line)
        assertTsRule("prints-instead-of-returns", logs, "total([1, 2])")
        // Without show, the first driver line is the call.
        val bare = tsRejected(WriteMode.FUNCTIONS, "function total(items: number[]): number {\n  console.log(items.length);\n}", "console.log(total([1, 2]));")
        assertEquals("console.log(total([1, 2]));", bare.misconception?.values?.get("call"))
        // A void value kept in a variable or tested: the driver line is about it.
        val kept = tsRejected(WriteMode.FUNCTIONS, "function total(items: number[]): void {\n  console.log(items.length);\n}", "const n: number = total([1, 2]);\nconsole.log(n);", "total([1, 2])")
        assertEquals("TS2322", kept.code)
        assertTsRule("prints-instead-of-returns", kept, "total([1, 2])")
        // The checker does not report TS1345 (a void value tested) as tsc does; the rule is for the compiler's code.
        val driver = Assembled(source = "function total(items: number[]): void {\n}\n\nif (total([1, 2])) {\n}\n", editableFromLine = 1, editableLineCount = 2, indent = 0)
        val test = TestCase(id = "t1", driver = listOf("if (total([1, 2])) {", "}"), show = "total([1, 2])")
        val tested = Diagnostic(DiagnosticKind.COMPILE, "TS1345", Span(4, 5, 4, 19), "A value of type void cannot be tested.")
        assertEquals("prints-instead-of-returns", Misconceptions.rejected(listOf(tested), driver, test, LanguageId.TYPESCRIPT)!!.id)
    }

    @Test
    fun aTypeScriptErrorOnTheLearnersOwnLinesIsShownAsItIs() {
        // TS2355 on a function that does not log, and every other code on an own line.
        val silent = tsRejected(WriteMode.FUNCTIONS, "function total(items: number[]): number {\n  const n = items.length;\n}", "console.log(total([1, 2]));")
        assertEquals("TS2355", silent.code)
        assertNull(silent.misconception)
        val own = tsRejected(WriteMode.FUNCTIONS, "function total(items: number[]): number {\n  return \"x\";\n}", "console.log(total([1, 2]));")
        assertEquals("TS2322", own.code)
        assertNull(own.misconception)
        assertNull(tsRejected(WriteMode.FUNCTIONS, "function total(items: number[]): number {\n  return items.size;\n}", "console.log(total([1, 2]));").misconception)
    }

    @Test
    fun aTypeScriptDiagnosticWithoutARuleLeavesTheCompilersMessage() {
        // A callback parameter without a type on a driver line: not about the learner's function.
        val other = tsRejected(WriteMode.FUNCTIONS, total, "console.log(total([1, 2].map((n) => n)));\nconst q = [1].map((n) => n + 1);\nconsole.log(missing);", null)
        assertNull(other.misconception?.takeIf { it.id == "prints-instead-of-returns" })
        // A name that is not called and is not a new class is not a missing function.
        val variable = tsRejected(WriteMode.FUNCTIONS, total, "console.log(totals);")
        assertEquals("TS2552", variable.code)
        assertNull(variable.misconception)
    }

    @Test
    fun theJavaRulesAreNotChangedByTheTypeScriptOnes() {
        val test = TestCase(id = "t1", driver = listOf("System.out.println(show(7));"), show = "show(7)")
        assertEquals("prints-instead-of-returns", Misconceptions.rejected(listOf(diagnostic("E008", 6)), assembled, test)!!.id)
        assertEquals("prints-instead-of-returns", Misconceptions.rejected(listOf(diagnostic("E008", 6)), assembled, test, LanguageId.JAVA)!!.id)
        // A Java code means nothing to a TypeScript lesson, and a tsc code nothing to a Java one.
        assertNull(Misconceptions.rejected(listOf(diagnostic("E008", 6)), assembled, test, LanguageId.TYPESCRIPT))
        assertNull(Misconceptions.rejected(listOf(diagnostic("TS2304", 6)), assembled, test))
        // H001 is the same in both.
        val inputs = TestCase(id = "t1", inputs = mapOf("n" to "5"))
        assertEquals("input-variable-missing", Misconceptions.rejected(listOf(diagnostic("H001", 2, "There is no variable named n with a starting value.")), assembled, inputs, LanguageId.TYPESCRIPT)!!.id)
    }
}
