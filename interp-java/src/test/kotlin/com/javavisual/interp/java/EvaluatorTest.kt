package com.javavisual.interp.java

import com.javavisual.trace.Construct
import com.javavisual.trace.Event
import com.javavisual.trace.FrameState
import com.javavisual.trace.HeapId
import com.javavisual.trace.LimitKind
import com.javavisual.trace.Limits
import com.javavisual.trace.Loc
import com.javavisual.trace.Outcome
import com.javavisual.trace.RecordObj
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.ScopeKind
import com.javavisual.trace.TextObj
import com.javavisual.trace.Trace
import com.javavisual.trace.Value
import com.javavisual.trace.WriteMode
import com.javavisual.trace.brief
import com.javavisual.trace.show
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the catalog does not pin down: the shape of the snapshots, and Java rules it has no case for. */
class EvaluatorTest {
    private val runtime = JavaRuntime()

    private fun wrap(body: String): String =
        "public class Main {\n    public static void main(String[] args) {\n$body\n    }\n}\n"

    private fun run(body: String, limits: Limits = Limits()): Trace = when (val result = runtime.run(RunRequest(wrap(body), limits))) {
        is RunResult.Ran -> result.trace
        is RunResult.Rejected -> throw AssertionError("rejected: ${result.diagnostics}")
    }

    private fun briefs(trace: Trace): List<String> = trace.steps.map { it.event.brief(it.heap) }

    // ---- Snapshots ----

    @Test
    fun startShowsAnEmptyEntryFrameAndEndKeepsTheFinalValues() {
        val trace = run("int a = 1;\nString s = \"x\";")
        val start = trace.steps.first()
        assertEquals(Event.Start, start.event)
        assertEquals(2, start.line)
        val frame = start.frames.single()
        assertEquals("main", frame.name)
        assertEquals(0, frame.id)
        assertNull(frame.parentId)
        assertNull(frame.receiver)
        assertEquals(FrameState.RUNNING, frame.state)
        // `String[] args` is never shown.
        assertEquals(ScopeKind.PARAMETERS, frame.scopes[0].kind)
        assertTrue(frame.scopes.all { it.variables.isEmpty() })
        assertTrue(start.heap.isEmpty())

        val end = trace.steps.last()
        assertEquals(Event.End, end.event)
        assertEquals(5, end.line)
        assertEquals(listOf("a", "s"), end.frames.single().scopes.flatMap { it.variables }.map { it.name })
        assertEquals(Outcome.Normal, trace.outcome)
    }

    @Test
    fun everyStepIsACompleteSnapshotSoSteppingBackwardRestoresEverything() {
        val trace = run("int i = 5;\nint a = i++;\n{\n    int inner = a;\n}\ni = 0;")
        val states = trace.steps.map { step ->
            step.frames.last().scopes.flatMap { it.variables }.joinToString { it.name + "=" + it.value.show(step.heap) }
        }
        assertEquals(listOf("", "i=5", "i=6", "i=6, a=5", "i=6, a=5, inner=5", "i=0, a=5", "i=0, a=5"), states)
        // Later steps did not change what earlier steps hold.
        assertEquals("5", trace.steps[1].frames.last().scopes[1].variables[0].value.show(trace.steps[1].heap))
    }

    @Test
    fun unchangedPartsAreSharedBetweenSteps() {
        val trace = run("String s = \"x\";\n{\n    int a = 1;\n    a = 2;\n}")
        val declareA = trace.steps[2]
        val assignA = trace.steps[3]
        // The outer scope did not change when the inner variable did: the same object is reused.
        assertSame(declareA.frames.last().scopes[1], assignA.frames.last().scopes[1])
        assertSame(declareA.heap, assignA.heap)
    }

    @Test
    fun aBlockIsAScopeThatDisappearsWhenItEnds() {
        val trace = run("int n = 1;\nif (n > 0) {\n    int y = 2;\n}\nint z = 3;")
        val declareY = trace.steps.first { (it.event as? Event.Declare)?.loc?.name == "y" }
        val scopes = declareY.frames.last().scopes
        assertEquals(listOf(ScopeKind.PARAMETERS, ScopeKind.BLOCK, ScopeKind.BLOCK), scopes.map { it.kind })
        assertEquals(listOf("y"), scopes.last().variables.map { it.name })
        assertEquals(Loc.Local(0, scopes.last().id, "y"), (declareY.event as Event.Declare).loc)
        val declareZ = trace.steps.first { (it.event as? Event.Declare)?.loc?.name == "z" }
        assertEquals(2, declareZ.frames.last().scopes.size)
        assertEquals(scopes.map { it.id }.distinct().size, scopes.size)
    }

    @Test
    fun variablesCarryTheirTypeLineAndFinal() {
        val trace = run("final double RATE = 1.5;\nchar c = 'x';\nlong big;")
        val variables = trace.steps.last().frames.last().scopes.flatMap { it.variables }
        assertEquals(listOf("double", "char", "long"), variables.map { it.typeName })
        assertEquals(listOf(3, 4, 5), variables.map { it.declLine })
        assertEquals(listOf(true, false, false), variables.map { it.isFinal })
        assertEquals(Value.Prim("double", "1.5"), variables[0].value)
        assertEquals(Value.Prim("char", "x"), variables[1].value)
        assertEquals(Value.Unset, variables[2].value)
    }

    @Test
    fun aStepPointsAtItsOwnPartOfTheLine() {
        val trace = run("int i = 5;\nint a = i++ + 1;")
        val inside = trace.steps[2]
        assertEquals("Assign(i 5->6 ++)", inside.event.brief(inside.heap))
        // `i++` in `int a = i++ + 1;`, which this test puts at the start of line 4.
        assertEquals(4, inside.line)
        assertEquals(9, inside.span.startCol)
        assertEquals(12, inside.span.endCol)
        val declare = trace.steps[3]
        assertEquals(5, declare.span.startCol)
        assertEquals(16, declare.span.endCol)
    }

    @Test
    fun conditionEventsHaveTheTextAndTheValues() {
        val trace = run("int marks = 75;\nif (marks >= 50) {\n}")
        val condition = trace.steps[2].event as Event.Condition
        assertEquals("marks >= 50", condition.text)
        assertEquals("75 >= 50", condition.evaluated)
        assertTrue(condition.result)
    }

    // ---- Strings on the heap ----

    @Test
    fun aStringReachesTheHeapOnlyWhenAVariableHoldsIt() {
        val trace = run("System.out.println(\"only printed\");\nString s = \"kept\";\nString t = s + 1;")
        assertTrue(trace.steps[1].heap.isEmpty())
        val last = trace.steps.last()
        assertEquals(
            listOf(TextObj(HeapId(1), "String", "kept", true), TextObj(HeapId(2), "String", "kept1", false)),
            last.heap.values.sortedBy { it.id.n },
        )
    }

    @Test
    fun equalLiteralsAreOneObject() {
        val trace = run("String a = \"hi\";\nString b = \"hi\";\nString c = \"h\" + \"i\";\nString d = a + \"\";")
        val values = trace.steps.last().frames.last().scopes.flatMap { it.variables }.associate { it.name to it.value }
        assertEquals(values["a"], values["b"])
        assertEquals(values["a"], values["c"])
        assertNotEquals(values["a"], values["d"])
    }

    // ---- A crash ----

    @Test
    fun anUncaughtExceptionEndsTheTraceWithTheFrameUnwinding() {
        val trace = run("int a = 5;\nint b = 0;\nSystem.out.println(\"before\");\nint c = a % b;\nSystem.out.println(\"after\");")
        assertEquals(listOf("Start", "Declare(a=5)", "Declare(b=0)", "Print(\"before\\n\")", "Throw(ArithmeticException)", "Unwind(main)"), briefs(trace))
        val thrown = trace.steps[4]
        assertEquals(6, thrown.line)
        assertEquals(FrameState.RUNNING, thrown.frames.single().state)
        val unwind = trace.steps[5]
        assertEquals(6, unwind.line)
        assertEquals(FrameState.UNWINDING, unwind.frames.single().state)
        val outcome = trace.outcome as Outcome.Uncaught
        assertEquals("ArithmeticException", outcome.typeName)
        assertEquals("/ by zero", outcome.message)
        val error = unwind.heap.getValue(outcome.error) as RecordObj
        assertEquals("ArithmeticException", error.typeName)
        assertEquals("\"/ by zero\"", error.fields.single { it.name == "message" }.value.show(unwind.heap))
        assertEquals("before\n", trace.stdout)
        // The variables are still there to look at.
        assertEquals(listOf("a", "b"), unwind.frames.single().scopes.flatMap { it.variables }.map { it.name })
    }

    @Test
    fun switchOnANullStringThrows() {
        val trace = run("String cmd = null;\nswitch (cmd) {\n    case \"go\":\n        break;\n}")
        assertEquals("NullPointerException", (trace.outcome as Outcome.Uncaught).typeName)
        assertEquals("cmd is null, so switch cannot use it. Java throws NullPointerException.", trace.steps[trace.steps.size - 2].narration)
    }

    // ---- Switch ----

    @Test
    fun aVariableDeclaredUnderAnotherCaseStillWorks() {
        val trace = run(
            "int n = 2;\nswitch (n) {\n    case 1:\n        int y = 1;\n        break;\n    case 2:\n        y = 20;\n        System.out.println(y);\n}",
        )
        assertEquals("20\n", trace.stdout)
        assertEquals(listOf("Start", "Declare(n=2)", "Switch(case 2)", "Assign(y ?->20 =)", "Print(\"20\\n\")", "End"), briefs(trace))
    }

    @Test
    fun aConstantVariableCanBeACaseLabel() {
        val trace = run("final int TWO = 2;\nint n = 2;\nswitch (n) {\n    case TWO:\n        System.out.println(\"two\");\n}")
        assertEquals("two\n", trace.stdout)
        assertEquals("Switch(case TWO)", trace.steps[3].event.brief(trace.steps[3].heap))
    }

    // ---- Loops ----

    /** `line:run:iteration:PART` for every loop the executing frame is inside, outermost first. */
    private fun positions(trace: Trace): List<String> = trace.steps.map { step ->
        step.frames.last().loops.joinToString(" ") { "${it.loopLine}:${it.run}:${it.iteration}:${it.part}" }
    }

    @Test
    fun aForLoopSaysWhereItIsAtEveryStep() {
        val trace = run("for (int i = 0; i < 2; i++) {\n    System.out.print(i);\n}")
        assertEquals(
            listOf(
                "", // Start
                "3:1:0:INIT",
                "3:1:1:CONDITION",
                "3:1:1:BODY",
                "3:1:1:UPDATE",
                "3:1:2:CONDITION",
                "3:1:2:BODY",
                "3:1:2:UPDATE",
                "3:1:3:CONDITION", // false: round 3 never starts
                "", // End
            ),
            positions(trace),
        )
        val check = trace.steps[2].event as Event.Condition
        assertEquals(Construct.FOR, check.construct)
        assertEquals("i < 2", check.text)
        assertEquals("0 < 2", check.evaluated)
    }

    @Test
    fun aDoWhileCheckCarriesTheRoundThatJustFinished() {
        val trace = run("int n = 0;\ndo {\n    n++;\n} while (n < 2);")
        assertEquals(listOf("", "", "4:1:1:BODY", "4:1:1:CONDITION", "4:1:2:BODY", "4:1:2:CONDITION", ""), positions(trace))
        val check = trace.steps[3]
        assertEquals(Construct.DO_WHILE, (check.event as Event.Condition).construct)
        // The step is on the line of the condition, not on the line of `do`.
        assertEquals(6, check.line)
    }

    @Test
    fun anInnerLoopCountsEveryTimeItIsEntered() {
        val trace = run("for (int i = 0; i < 2; i++) {\n    int j = 0;\n    while (j < 1) {\n        j++;\n    }\n}")
        val inBody = trace.steps.filter { it.line == 6 }
        assertEquals(listOf("3:1:1:BODY 5:1:1:BODY", "3:1:2:BODY 5:2:1:BODY"), positions(trace).filterIndexed { i, _ -> trace.steps[i].line == 6 })
        assertEquals(2, inBody.size)
        assertEquals(Construct.WHILE, (trace.steps.first { it.line == 5 }.event as Event.Condition).construct)
        // After the inner loop only the outer one is left, and after both, none.
        assertEquals("3:1:1:UPDATE", positions(trace)[trace.steps.indexOfFirst { it.event.brief(it.heap) == "Assign(i 0->1 ++)" }])
        assertTrue(trace.steps.last().frames.last().loops.isEmpty())
    }

    @Test
    fun loopVariablesLiveInScopesThatEndWithTheirLoop() {
        val trace = run(
            "int n = 2;\nfor (int i = 0; i < n; i++) {\n    int sq = i * i;\n    for (int j = 0; j < 1; j++) {\n        System.out.print(sq);\n    }\n}",
        )
        val print = trace.steps.first { it.event is Event.Print }
        val scopes = print.frames.last().scopes
        assertEquals(
            listOf(ScopeKind.PARAMETERS, ScopeKind.BLOCK, ScopeKind.LOOP, ScopeKind.BLOCK, ScopeKind.LOOP, ScopeKind.BLOCK),
            scopes.map { it.kind },
        )
        assertEquals(listOf(emptyList(), listOf("n"), listOf("i"), listOf("sq"), listOf("j"), emptyList()), scopes.map { scope -> scope.variables.map { it.name } })
        // `sq` is a new variable in every round.
        assertEquals(2, trace.steps.count { (it.event as? Event.Declare)?.loc?.name == "sq" })
        val end = trace.steps.last().frames.last()
        assertEquals(listOf("n"), end.scopes.flatMap { it.variables }.map { it.name })
        assertEquals(2, end.scopes.size)
    }

    @Test
    fun aForWithoutAConditionMakesNoConditionSteps() {
        val trace = run("int k = 0;\nfor (;;) {\n    k++;\n    if (k == 2) break;\n}")
        assertEquals(
            listOf("Start", "Declare(k=0)", "Assign(k 0->1 ++)", "Condition(false)", "Assign(k 1->2 ++)", "Condition(true)", "Jump(break)", "End"),
            briefs(trace),
        )
        assertEquals(listOf("", "", "4:1:1:BODY", "4:1:1:BODY", "4:1:2:BODY", "4:1:2:BODY", "4:1:2:BODY", ""), positions(trace))
    }

    @Test
    fun jumpsLeaveSwitchesBlocksAndLoopsCleanly() {
        val trace = run(
            """
            int n = 0;
            outer:
            for (int i = 0; i < 3; i++) {
                switch (i) {
                    case 0:
                        continue;
                    case 1: {
                        int inner = i;
                        n += inner;
                        continue outer;
                    }
                    default:
                        while (true) {
                            break outer;
                        }
                }
            }
            System.out.println(n);
            """.trimIndent(),
        )
        assertEquals("1\n", trace.stdout)
        assertEquals(listOf("Jump(continue)", "Jump(continue outer)", "Jump(break outer)"), briefs(trace).filter { it.startsWith("Jump") })
        // The step of a jump still shows what it is about to leave.
        val leave = trace.steps.first { it.event.brief(it.heap) == "Jump(break outer)" }
        assertEquals(2, leave.frames.last().loops.size)
        assertEquals(listOf("n", "i"), leave.frames.last().scopes.flatMap { it.variables }.map { it.name })
        // The update still runs after each continue, with the body's variables gone.
        val update = trace.steps.first { it.event.brief(it.heap) == "Assign(i 1->2 ++)" }
        assertEquals(listOf("n", "i"), update.frames.last().scopes.flatMap { it.variables }.map { it.name })
        assertEquals(1, update.frames.last().loops.size)
        val print = trace.steps.first { it.event is Event.Print }
        assertTrue(print.frames.last().loops.isEmpty())
        assertEquals(2, print.frames.last().scopes.size)
    }

    @Test
    fun steppingBackwardThroughNestedLoopsRestoresEverything() {
        val trace = run("for (int i = 1; i <= 2; i++) {\n    for (int j = 1; j <= 2; j++) {\n        System.out.print(i * j);\n    }\n}")
        val states = trace.steps.map { step ->
            step.frames.last().scopes.flatMap { it.variables }.joinToString { it.name + "=" + it.value.show(step.heap) } +
                " out=" + trace.stdout.substring(0, step.outLen)
        }
        assertEquals(" out=", states[0])
        assertEquals("i=1 out=", states[1])
        assertEquals("i=1, j=1 out=", states[3])
        assertEquals("i=1, j=2 out=1", states[6])
        // The inner loop has ended: j is gone until the next round declares it again.
        assertEquals("i=2 out=12", states[11])
        assertEquals("i=2, j=1 out=12", states[13])
        assertEquals(" out=1224", states.last())
    }

    // ---- Limits (rule 4.8) ----

    @Test
    fun aLoopThatNeverEndsIsCutOffAtTheStepLimit() {
        val body = "int i = 0;\nint total = 0;\nwhile (i < 3) {\n    total += 2;\n}"
        val short = run(body, Limits(maxSteps = 50))
        assertEquals(50, short.steps.size)
        assertEquals(Outcome.LimitHit(LimitKind.STEPS), short.outcome)
        assertEquals(49, short.steps.last().index)
        assertEquals("5:1:24:CONDITION", positions(short).last())
        // The frame is still there to look at, as it was at the last step.
        assertEquals(FrameState.RUNNING, short.steps.last().frames.single().state)

        val default = run(body)
        assertEquals(20_000, default.steps.size)
        assertEquals(Outcome.LimitHit(LimitKind.STEPS), default.outcome)
    }

    @Test
    fun aProgramThatEndsOnItsLastAllowedStepEndedNormally() {
        // Start, Declare, End.
        val whole = run("int a = 1;", Limits(maxSteps = 3))
        assertEquals(Outcome.Normal, whole.outcome)
        assertEquals(3, whole.steps.size)
        val cut = run("int a = 1;\nint b = 2;", Limits(maxSteps = 3))
        assertEquals(Outcome.LimitHit(LimitKind.STEPS), cut.outcome)
        assertEquals(listOf("Start", "Declare(a=1)", "Declare(b=2)"), briefs(cut))
    }

    @Test
    fun tooMuchOutputStopsTheRun() {
        val trace = run("while (true) {\n    System.out.print(\"abcd\");\n}", Limits(maxOutputChars = 10))
        assertEquals(Outcome.LimitHit(LimitKind.OUTPUT), trace.outcome)
        assertEquals("abcdabcdab", trace.stdout)
        val last = trace.steps.last()
        assertEquals(Event.Print("ab"), last.event)
        assertEquals(10, last.outLen)
    }

    @Test
    fun tooManyObjectsStopTheRun() {
        val trace = run("String s = \"\";\nwhile (true) {\n    s += \"x\";\n}", Limits(maxHeapObjects = 5))
        assertEquals(Outcome.LimitHit(LimitKind.HEAP), trace.outcome)
        assertEquals(5, trace.steps.last().heap.size)
        assertEquals("Assign(s \"xxx\"->\"xxxx\" +=)", briefs(trace).last())
    }

    @Test
    fun aTextThatGrowsTooLongStopsTheRun() {
        // 2, 4, 8 characters fit; 16 would not, so the text is cut at 10 and that step is the last.
        val doubling = run("String s = \"ab\";\nwhile (true) {\n    s += s;\n}", Limits(maxTextChars = 10))
        assertEquals(Outcome.LimitHit(LimitKind.TEXT), doubling.outcome)
        assertEquals("Assign(s \"abababab\"->\"ababababab\" +=)", briefs(doubling).last())
        assertEquals(5, doubling.steps.last().line)
        assertEquals(FrameState.RUNNING, doubling.steps.last().frames.single().state)

        // The same with `+` instead of `+=`, and inside a longer expression.
        val joined = run("String s = \"abc\";\nString t = s + s + \"!\";\nint after = 1;", Limits(maxTextChars = 5))
        assertEquals(Outcome.LimitHit(LimitKind.TEXT), joined.outcome)
        assertEquals(listOf("Start", "Declare(s=\"abc\")", "Declare(t=\"abcab\")"), briefs(joined))

        // A text of exactly the limit is allowed.
        val exact = run("String s = \"ab\";\ns += s;\nSystem.out.println(s);", Limits(maxTextChars = 4))
        assertEquals(Outcome.Normal, exact.outcome)
        assertEquals("abab\n", exact.stdout)
    }

    @Test
    fun doublingATextStopsLongBeforeItCouldFillTheMemory() {
        // Without the limit this would ask for a String of 2^40 characters.
        val trace = run("String s = \"x\";\nfor (int i = 0; i < 40; i++) {\n    s += s;\n}")
        assertEquals(Outcome.LimitHit(LimitKind.TEXT), trace.outcome)
        assertTrue(trace.steps.size < 60)
        val longest = trace.steps.last().heap.values.filterIsInstance<TextObj>().maxOf { it.text.length }
        assertEquals(10_000, longest)
    }

    // ---- Real Java as the judge, for rules the catalog has no case for ----

    @Test
    fun realJavaAgreesOnProgramsOutsideTheCatalog() {
        val programs = listOf(
            // Shifts, long arithmetic, compound operators with narrowing.
            """
            int a = 1 << 33;
            long b = 1L << 33;
            int c = -17 >> 2;
            int d = -17 >>> 28;
            long e = -17L >>> 60;
            int f = 7;
            f <<= 2;
            f ^= 5;
            f |= 64;
            f &= 0 + 111;
            f >>= 1;
            long g = 9223372036854775807L;
            g += 1;
            char h = 'A';
            h += 1.9;
            h *= 1;
            double i = 7;
            i /= 2;
            i %= 2;
            int j = 'a' + 'b';
            long k = 5 / 2 * 2L;
            System.out.println(a + " " + b + " " + c + " " + d + " " + e + " " + f + " " + g + " " + h + " " + i + " " + j + " " + k);
            System.out.println(-7 / 2 + " " + -7 % 2 + " " + 7.5 % 2 + " " + -7.5 / 0 + " " + (int) 1e20 + " " + (long) -1e30 + " " + (char) 65.7 + " " + (int) 'z');
            System.out.println((5 > 3 ? 'x' : 'y') + " " + (true ? 'a' : 0) + " " + (false ? 1 : 'b') + " " + (true ? 1 : 2L) + " " + (1 == 1.0) + " " + ('a' == 97));
            """,
            // Text: identity, null, escapes, char arithmetic.
            """
            String a = "hi";
            String b = "h" + "i";
            String c = a + "";
            String n = null;
            final String H = "h";
            String d = H + "i";
            System.out.println((a == b) + " " + (a == c) + " " + (a == d) + " " + (n == null) + " " + (a != n));
            System.out.println("tab\there \"quoted\" back\\slash" + '\'' + '\n' + n + 1 + 2 + 'c' + 1.50 + 10L + true);
            System.out.println(1 + 2 + "x" + 1 + 2 + ('a' + 1) + (char) ('a' + 1));
            String s = "";
            s += 'a';
            s += 1 + 2;
            s += null;
            s += 2.0 / 4;
            System.out.print(s);
            System.out.print('\n');
            System.out.println();
            System.out.println(100000 * 100000 + " " + 100000L * 100000 + " " + 0.1f);
            """.replace("0.1f", "0.1"),
            // Control flow: nesting, fallthrough into default, char and String switches, empty statements.
            """
            int x = 7;
            String size;
            if (x > 10) size = "big"; else if (x > 5) size = "medium"; else size = "small";
            ;
            switch (x % 4) {
                case 0:
                    System.out.println("zero");
                case 3: {
                    int local = x * 2;
                    System.out.println("three " + local);
                }
                default:
                    System.out.println("default");
                case 1:
                    System.out.println("one");
                    break;
                case 2:
                    System.out.println("two");
            }
            char grade = 'C';
            switch (grade) {
                case 'A': case 'B':
                    System.out.println("good");
                    break;
                case 67:
                    System.out.println("pass");
                    if (x > 5) break;
                    System.out.println("not here");
                default:
                    System.out.println("?");
            }
            switch (size) {
                case "medium":
                    switch (x) {
                        case 7:
                            System.out.println("inner 7");
                            break;
                    }
                    System.out.println("after inner");
                    break;
                case "big":
                    System.out.println("big");
            }
            boolean flag = x > 3 && x < 10 || x == 100;
            System.out.println(size + " " + flag + " " + !flag + " " + (flag ^ true) + " " + (x > 3 ? x < 5 ? "a" : "b" : "c"));
            """,
            // Loops: labels, jumps through switches, bodies without braces, side effects in conditions.
            """
            int total = 0;
            outer:
            for (int i = 0; i < 6; i++) {
                int j = 0;
                while (true) {
                    j++;
                    if (j > i) continue outer;
                    if ((i + j) % 4 == 0) break;
                    if (i * j > 12) break outer;
                    total += i * j;
                }
                System.out.print(i + ":" + j + " ");
            }
            System.out.println(total);
            int n = 5;
            do {
                n--;
                if (n % 2 == 0) continue;
                System.out.print(n);
            } while (n > 0);
            System.out.println();
            for (int a = 0, b = 10; a < b; a += 2, b--) System.out.print(a + b + ",");
            System.out.println();
            long f = 1;
            int k = 0;
            for (; k < 25; ) f *= ++k;
            System.out.println(f + " " + k);
            String s = "";
            for (char c = 'a'; c <= 'e'; c++) {
                switch (c) {
                    case 'b':
                        continue;
                    case 'd':
                        s += "D";
                        break;
                    default:
                        s += c;
                }
                s += '.';
            }
            System.out.println(s);
            int w = 10;
            while (w-- > 7) System.out.print(w + " ");
            System.out.println(w);
            int x = 0;
            for (int i = 0; i < 3; i++) for (int j = i; j < 3; j++) x += j;
            System.out.println(x);
            inner:
            do {
                x -= 3;
                if (x < 4) break inner;
            } while (true);
            System.out.println(x);
            int rounds = 0;
            for (int i = 0, j = 5; i != j && rounds < 10; i++, System.out.print(rounds)) {
                rounds++;
                if (i == 2) j--;
            }
            System.out.println();
            int crash = 3;
            while (crash >= 0) System.out.print(6 / crash-- + " ");
            """,
            // Loops around a switch whose variable is declared under another case; continue in a
            // do-while goes to the check; a labeled jump out of a for without a condition.
            """
            for (int i = 0; i < 4; i++) {
                switch (i % 3) {
                    case 0:
                        int y = i * 10;
                        System.out.print(y + " ");
                        break;
                    case 1:
                        y = i;
                        System.out.print(y + " ");
                    default:
                        y = -1;
                        System.out.print(y + " ");
                }
            }
            System.out.println();
            int count = 0;
            for (int i = 0; i < 3; i++) {
                int j = i;
                do {
                    count += j;
                    if (count > 4) continue;
                    j++;
                } while (j < 3 && count < 6);
            }
            System.out.println(count);
            int a = 0;
            loop:
            while (a < 10) {
                a++;
                for (int b = 0; ; b++) {
                    if (b == a) continue loop;
                    if (a + b > 12) break loop;
                }
            }
            System.out.println(a);
            """,
        )
        for (body in programs) {
            val source = wrap(body.trimIndent())
            val real = DifferentialRunner.run(source)
            val ours = when (val result = runtime.run(RunRequest(source))) {
                is RunResult.Ran -> result.trace
                is RunResult.Rejected -> throw AssertionError("rejected: ${result.diagnostics}\n$source")
            }
            assertEquals(source, real.stdout, ours.stdout)
            assertEquals(source, real.exceptionType, (ours.outcome as? Outcome.Uncaught)?.typeName)
        }
    }

    // ---- Never crash, never guess ----

    @Test
    fun runNeverThrowsWhateverTheInput() {
        val inputs = listOf("", "}", "public class Main {", "class A { void main() { } }", "public class Main { int x; }", "\u0000\u0001")
        for (input in inputs) {
            val result = runtime.run(RunRequest(input))
            assertTrue(input, result is RunResult.Rejected && result.diagnostics.isNotEmpty())
        }
    }

    // ---- assemble (section 10.1) ----

    @Test
    fun assembleBodyWrapsTheCodeInMain() {
        val assembled = runtime.assemble(WriteMode.BODY, code = listOf("int y = x * 2;", "", "System.out.println(y);"), given = listOf("int x = 4;"))
        assertEquals(
            "public class Main {\n" +
                "    public static void main(String[] args) {\n" +
                "        int x = 4;\n" +
                "        int y = x * 2;\n" +
                "\n" +
                "        System.out.println(y);\n" +
                "    }\n" +
                "}\n",
            assembled.source,
        )
        assertEquals(4, assembled.editableFromLine)
        assertEquals(3, assembled.editableLineCount)
        assertEquals(8, assembled.indent)
        val trace = (runtime.run(RunRequest(assembled.source)) as RunResult.Ran).trace
        assertEquals("8\n", trace.stdout)
        // The learner's first line is where `assemble` says it is.
        assertEquals(assembled.editableFromLine, trace.steps[2].line)
    }

    @Test
    fun assembleFileIsTheCodeItself() {
        val code = listOf("public class Main {", "    public static void main(String[] args) {", "    }", "}")
        val assembled = runtime.assemble(WriteMode.FILE, code)
        assertEquals(code.joinToString("\n") + "\n", assembled.source)
        assertEquals(1, assembled.editableFromLine)
        assertEquals(4, assembled.editableLineCount)
        assertEquals(0, assembled.indent)
        assertThrows(IllegalArgumentException::class.java) { runtime.assemble(WriteMode.FILE, code, given = listOf("int x = 1;")) }
        assertFalse(runtime.run(RunRequest(assembled.source)) is RunResult.Rejected)
    }
}
