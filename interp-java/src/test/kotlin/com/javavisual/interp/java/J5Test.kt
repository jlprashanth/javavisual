package com.javavisual.interp.java

import com.javavisual.trace.DiagnosticKind
import com.javavisual.trace.Event
import com.javavisual.trace.FrameState
import com.javavisual.trace.Limits
import com.javavisual.trace.LimitKind
import com.javavisual.trace.Outcome
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.Trace
import com.javavisual.trace.brief
import com.javavisual.trace.show
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Level J5: static methods, overloading, recursion, static fields, `return`, the call-depth limit,
 * and the flow check (a method that must return, code that can never run). The catalog's J5 cases
 * are `CatalogTest`; this holds what they do not pin down.
 */
class J5Test {
    private val runtime = JavaRuntime()

    private fun ran(source: String, limits: Limits = Limits()): Trace = when (val result = runtime.run(RunRequest(source, limits))) {
        is RunResult.Ran -> result.trace
        is RunResult.Rejected -> throw AssertionError("rejected: ${result.diagnostics}\n$source")
    }

    private fun codes(source: String): List<String> = runtime.check(source).map { "${it.code}@${it.span.startLine}" }

    private fun file(vararg members: String): String =
        "public class Main {\n" + members.joinToString("\n") { it.trimEnd() } + "\n}\n"

    private fun mainWith(body: String, vararg members: String): String =
        file(*members, "    public static void main(String[] args) {\n$body\n    }")

    /** The program must print what the JDK prints and end the way it ends. */
    private fun sameAsJava(source: String) {
        val real = DifferentialRunner.run(source)
        val ours = ran(source)
        assertEquals(source, real.stdout, ours.stdout)
        assertEquals(source, real.exceptionType, (ours.outcome as? Outcome.Uncaught)?.typeName)
        assertEquals(source, real.exceptionMessage, (ours.outcome as? Outcome.Uncaught)?.message)
    }

    // ---- Same as the JDK ----

    @Test
    fun programsPrintWhatTheJdkPrints() {
        val programs = listOf(
            // mutual recursion and a forward call
            file(
                "    static boolean isEven(int n) { return n == 0 ? true : isOdd(n - 1); }",
                "    static boolean isOdd(int n) { return n == 0 ? false : isEven(n - 1); }",
                "    public static void main(String[] args) {",
                "        System.out.println(isEven(10) + \" \" + isOdd(7) + \" \" + isEven(7));",
                "    }",
            ),
            // every return type, converted at the return
            file(
                "    static char grade(int m) { if (m >= 50) { return 'P'; } return 'F'; }",
                "    static String label(int n) { return \"n=\" + n; }",
                "    static double avg(int a, int b) { return (a + b) / 2; }",
                "    static long wide(int a) { return a; }",
                "    static Integer boxed(int a) { return a; }",
                "    static int unboxed(Integer a) { return a; }",
                "    static float small() { return 1; }",
                "    public static void main(String[] args) {",
                "        System.out.println(grade(70) + \" \" + grade(10) + \" \" + label(4) + \" \" + avg(3, 4) + \" \" + wide(5) + \" \" + boxed(7) + \" \" + unboxed(8) + \" \" + small());",
                "    }",
            ),
            // static fields: initializers in order, defaults, a field changed by calls, Main.name
            file(
                "    static int a = 5;",
                "    static int b = a * 2;",
                "    static String s;",
                "    static double d;",
                "    static boolean flag;",
                "    static char c;",
                "    static long total = 1L << 40;",
                "    static void bump() { a++; Main.b += 10; total += a; }",
                "    public static void main(String[] args) {",
                "        bump();",
                "        bump();",
                "        System.out.println(a + \" \" + b + \" \" + s + \" \" + d + \" \" + flag + \" \" + (int) c + \" \" + total + \" \" + Main.a);",
                "    }",
            ),
            // a parameter is a copy; a local hides a field; a parameter hides a field
            file(
                "    static int x = 7;",
                "    static void change(int x) { x = x + 1; System.out.println(\"in \" + x); }",
                "    static int viaField() { return x; }",
                "    public static void main(String[] args) {",
                "        change(x);",
                "        int y = viaField();",
                "        System.out.println(x + \" \" + y);",
                "    }",
            ),
            // arguments left to right, calls inside calls
            file(
                "    static int tick = 0;",
                "    static int next() { tick++; return tick; }",
                "    static int pair(int a, int b) { return a * 10 + b; }",
                "    public static void main(String[] args) {",
                "        System.out.println(pair(next(), next()) + \" \" + pair(pair(next(), next()), next()));",
                "    }",
            ),
            // overloads: widening before boxing, boxing before nothing, most specific
            file(
                "    static String f(int x) { return \"int\"; }",
                "    static String f(long x) { return \"long\"; }",
                "    static String f(double x) { return \"double\"; }",
                "    static String f(Integer x) { return \"Integer\"; }",
                "    static String g(long x) { return \"long\"; }",
                "    static String g(Integer x) { return \"Integer\"; }",
                "    static String h(double x) { return \"double\"; }",
                "    static String h(Integer x) { return \"Integer\"; }",
                "    static String k(long x) { return \"long\"; }",
                "    static String m(Integer x) { return \"Integer\"; }",
                "    public static void main(String[] args) {",
                "        byte b = 1; short s = 2; char c = 'c'; float fl = 1f; Integer boxed = 3;",
                "        System.out.println(f(b) + f(s) + f(c) + f(4) + f(5L) + f(fl) + f(2.5) + f(boxed));",
                "        System.out.println(g(1) + g(boxed) + h(1) + h(boxed) + k(boxed) + m(6));",
                "    }",
            ),
            // recursion: a table of answers, and a count of calls kept in a field
            file(
                "    static int calls;",
                "    static long power(long base, int exp) { calls++; if (exp == 0) return 1; return base * power(base, exp - 1); }",
                "    static int ackermann(int m, int n) { if (m == 0) return n + 1; if (n == 0) return ackermann(m - 1, 1); return ackermann(m - 1, ackermann(m, n - 1)); }",
                "    static int collatz(int n) { if (n == 1) return 0; return 1 + collatz(n % 2 == 0 ? n / 2 : 3 * n + 1); }",
                "    public static void main(String[] args) {",
                "        System.out.println(power(3, 13) + \" \" + calls + \" \" + ackermann(2, 3) + \" \" + collatz(27));",
                "    }",
            ),
            // return inside loops and switches; void with an early return
            file(
                "    static int firstOver(int limit) { for (int i = 1; ; i++) { if (i * i > limit) return i; } }",
                "    static String name(int d) { switch (d) { case 1: return \"one\"; case 2: return \"two\"; default: return \"many\"; } }",
                "    static void say(int n) { if (n < 0) { System.out.println(\"negative\"); return; } System.out.println(\"ok \" + n); }",
                "    static int lastLoop(int n) { while (true) { n--; if (n < 3) { return n; } } }",
                "    public static void main(String[] args) {",
                "        System.out.println(firstOver(50) + \" \" + name(1) + name(2) + name(9) + \" \" + lastLoop(10));",
                "        say(-1);",
                "        say(2);",
                "    }",
            ),
            // overflow, integer division and a caller that ignores a result
            file(
                "    static int fact(int n) { if (n <= 1) return 1; return n * fact(n - 1); }",
                "    static int half(int n) { return n / 2; }",
                "    public static void main(String[] args) {",
                "        fact(5);",
                "        System.out.println(fact(13) + \" \" + half(-7) + \" \" + half(half(9)));",
                "    }",
            ),
            // an uncaught exception from inside a call stops the program
            file(
                "    static int div(int a, int b) { return a / b; }",
                "    static int twice(int a, int b) { return div(a, b) * 2; }",
                "    public static void main(String[] args) {",
                "        System.out.println(twice(8, 2));",
                "        System.out.println(twice(1, 0));",
                "        System.out.println(\"never\");",
                "    }",
            ),
            // a method with the same name as a variable, and the class's own name in front
            file(
                "    static int count(int count) { return count + 1; }",
                "    public static void main(String[] args) {",
                "        int count = 4;",
                "        count = Main.count(count);",
                "        System.out.println(count);",
                "    }",
            ),
        )
        for (program in programs) sameAsJava(program)
    }

    // ---- Frames and steps ----

    private val square = file(
        "    static int square(int x) {",
        "        int result = x * x;",
        "        return result;",
        "    }",
        "    public static void main(String[] args) {",
        "        int a = 3;",
        "        int b = square(a);",
        "        System.out.println(b);",
        "    }",
    )

    @Test
    fun aCallPutsAFrameOnTheStackAndTheCallerWaitsOnTheLineOfTheCall() {
        val trace = ran(square)
        val call = trace.steps.first { it.event is Event.Call }
        assertEquals(listOf("main", "square"), call.frames.map { it.name })
        assertEquals(listOf(FrameState.WAITING, FrameState.RUNNING), call.frames.map { it.state })
        assertEquals("the callee is on its declaration line", 2, call.line)
        assertEquals("the caller waits on the line of the call", 8, call.frames[0].line)
        assertEquals(1, call.frames[1].id)
        assertEquals(0, call.frames[1].parentId)
        assertEquals("x", call.frames[1].scopes[0].variables.single().name)
        assertEquals(com.javavisual.trace.ScopeKind.PARAMETERS, call.frames[1].scopes[0].kind)
        assertEquals("Call(square)", call.event.brief(call.heap))
        assertEquals(listOf("3"), (call.event as Event.Call).args.map { it.show(call.heap) })
    }

    @Test
    fun aReturnStepKeepsTheFrameAndTheNextStepRemovesIt() {
        val trace = ran(square)
        val index = trace.steps.indexOfFirst { it.event is Event.Return }
        val returning = trace.steps[index]
        assertEquals(listOf(FrameState.WAITING, FrameState.RETURNING), returning.frames.map { it.state })
        assertEquals("9", returning.frames.last().returnValue?.show(returning.heap))
        assertEquals(4, returning.line)
        val after = trace.steps[index + 1]
        assertEquals(listOf("main"), after.frames.map { it.name })
        assertEquals(FrameState.RUNNING, after.frames.single().state)
        assertEquals("the caller's own step comes next, a Declare of b", "Declare(b=9)", after.event.brief(after.heap))
    }

    @Test
    fun theStepsOfARecursiveCallStackUpAndComeBackOneByOne() {
        val source = file(
            "    static int sum(int n) {",
            "        if (n == 0) return 0;",
            "        return n + sum(n - 1);",
            "    }",
            "    public static void main(String[] args) {",
            "        System.out.println(sum(3));",
            "    }",
        )
        val trace = ran(source)
        assertEquals("6\n", trace.stdout)
        // Start, Call, Cond, Call, Cond, Call, Cond, Call, Cond, Return(0), Return(1), Return(3), Return(6), Print, End
        val depths = trace.steps.map { it.frames.size }
        assertEquals(listOf(1, 2, 2, 3, 3, 4, 4, 5, 5, 5, 4, 3, 2, 1, 1), depths)
        assertEquals(
            listOf("0", "1", "3", "6"),
            trace.steps.filter { it.event is Event.Return }.map { (it.event as Event.Return).value!!.show(it.heap) },
        )
        // Every frame but the last one waits; the last one runs, or is on its way out.
        for (step in trace.steps) {
            step.frames.dropLast(1).forEach { assertEquals(FrameState.WAITING, it.state) }
            val expected = if (step.event is Event.Return) FrameState.RETURNING else FrameState.RUNNING
            assertEquals(step.event.brief(step.heap), expected, step.frames.last().state)
        }
        // A waiting frame is on the line of the call it made; the new frame is on its declaration.
        val deepest = trace.steps.first { it.frames.size == 5 }
        assertEquals(listOf(7, 4, 4, 4, 2), deepest.frames.map { it.line })
        assertEquals(listOf(3, 2, 1, 0), deepest.frames.drop(1).map { it.scopes[0].variables.single().value.show(deepest.heap).toInt() })
    }

    @Test
    fun aVoidMethodEndsWithAReturnOnItsClosingBraceAndAStatementCallMakesNoStepOfItsOwn() {
        val source = file(
            "    static void greet() {",
            "        System.out.println(\"hi\");",
            "    }",
            "    public static void main(String[] args) {",
            "        greet();",
            "    }",
        )
        val trace = ran(source)
        assertEquals(listOf("Start", "Call(greet)", "Print(\"hi\\n\")", "Return()", "End"), trace.steps.map { it.event.brief(it.heap) })
        assertEquals(listOf(5, 2, 3, 4, 7), trace.steps.map { it.line })
    }

    @Test
    fun returnInMainEndsTheProgramThroughItsEndStep() {
        val trace = ran(mainWith("        System.out.println(\"a\");\n        if (true) { return; }\n        System.out.println(\"b\");"))
        assertEquals("a\n", trace.stdout)
        val events = trace.steps.map { it.event.brief(it.heap) }
        assertEquals(listOf("Start", "Print(\"a\\n\")", "Condition(IF)", "Return()", "End"), events.map { it.substringBefore(" ").let { e -> if (e.startsWith("Condition")) "Condition(IF)" else e } })
        assertEquals(Outcome.Normal, trace.outcome)
        assertEquals(FrameState.RUNNING, trace.steps.last().frames.single().state)
        assertEquals(FrameState.RETURNING, trace.steps[trace.steps.size - 2].frames.single().state)
    }

    @Test
    fun narrationOfCallAndReturn() {
        val trace = ran(
            file(
                "    static int add(int a, int b) { return a + b; }",
                "    static int square(int x) { int r = x * x; return r; }",
                "    static void hello() { System.out.println(\"hi\"); }",
                "    public static void main(String[] args) {",
                "        hello();",
                "        System.out.println(square(add(1, 2)));",
                "    }",
            ),
        )
        val told = trace.steps.map { it.narration }
        assertTrue(told.toString(), "Call hello. A new frame goes on the stack." in told)
        assertTrue(told.toString(), "Call add with a = 1, b = 2. A new frame goes on the stack." in told)
        assertTrue(told.toString(), "Call square with x = 3. A new frame goes on the stack." in told)
        assertTrue(told.toString(), "hello is finished. Back to main." in told)
        // The working of the returned calculation comes first, as in a declaration.
        assertTrue(told.toString(), "a + b is 1 + 2 = 3. add returns 3 to main. Its frame is removed." in told)
        assertTrue(told.toString(), "square returns 9 to main. Its frame is removed." in told)
        assertTrue(told.toString(), "x * x is 3 * 3 = 9. New variable r holds 9." in told)
        for (step in trace.steps) assertTrue(step.narration, step.narration.length <= 110)
    }

    @Test
    fun aRecursiveReturnNamesTheCallerWhichIsTheSameMethod() {
        val trace = ran(
            file(
                "    static int fact(int n) {",
                "        if (n <= 1) { return 1; }",
                "        return n * fact(n - 1);",
                "    }",
                "    public static void main(String[] args) { System.out.println(fact(3)); }",
            ),
        )
        val told = trace.steps.map { it.narration }
        assertTrue(told.toString(), "fact returns 1 to fact. Its frame is removed." in told)
        assertTrue(told.toString(), "n * fact(n - 1) is 2 * 1 = 2. fact returns 2 to fact. Its frame is removed." in told)
        assertTrue(told.toString(), "n * fact(n - 1) is 3 * 2 = 6. fact returns 6 to main. Its frame is removed." in told)
    }

    // ---- The depth limit and unwinding ----

    @Test
    fun runawayRecursionEndsWithStackOverflowErrorAfterUnwindingEveryFrame() {
        val source = file(
            "    static int forever(int n) { return forever(n + 1); }",
            "    public static void main(String[] args) {",
            "        System.out.println(\"start\");",
            "        System.out.println(forever(1));",
            "    }",
        )
        val trace = ran(source)
        assertEquals("start\n", trace.stdout)
        val outcome = trace.outcome as Outcome.Uncaught
        assertEquals("StackOverflowError", outcome.typeName)
        assertNull("the JDK's StackOverflowError has no message", outcome.message)
        assertEquals(200, trace.steps.maxOf { it.frames.size })
        val throwStep = trace.steps.single { it.event is Event.Throw }
        assertEquals("the call that would make frame 201 throws", 200, throwStep.frames.size)
        assertEquals("the exception is raised in the frame that tried to call", "forever", throwStep.frames.last().name)
        val unwinds = trace.steps.filter { it.event is Event.Unwind }
        assertEquals(200, unwinds.size)
        assertEquals(List(199) { "forever" } + "main", unwinds.map { (it.event as Event.Unwind).name })
        assertEquals(FrameState.UNWINDING, unwinds.first().frames.last().state)
        assertEquals("each Unwind is on the line its frame was executing", listOf(5), unwinds.last().frames.map { it.line })
        assertEquals("no End step", "Unwind(main)", trace.steps.last().event.brief(trace.steps.last().heap))
        assertEquals("Nobody caught StackOverflowError. The program stops.", trace.steps.last().narration)
        assertEquals("forever has no matching catch. Its frame is thrown away.", unwinds.first().narration)
        assertEquals("The call stack is full: it holds 200 frames. Java throws StackOverflowError.", throwStep.narration)
    }

    @Test
    fun theDepthLimitIsTheLimitsAndAlsoStopsMutualRecursion() {
        val source = file(
            "    static void ping(int n) { pong(n + 1); }",
            "    static void pong(int n) { ping(n + 1); }",
            "    public static void main(String[] args) { ping(0); }",
        )
        val trace = ran(source, Limits(maxCallDepth = 7))
        assertEquals(7, trace.steps.maxOf { it.frames.size })
        assertEquals("StackOverflowError", (trace.outcome as Outcome.Uncaught).typeName)
        // Exactly the limit is allowed: a method that nests 6 deep under main fits in 7 frames.
        val fits = file(
            "    static int down(int n) { if (n == 0) return 0; return 1 + down(n - 1); }",
            "    public static void main(String[] args) { System.out.println(down(5)); }",
        )
        assertEquals("5\n", ran(fits, Limits(maxCallDepth = 7)).stdout)
        assertEquals("StackOverflowError", (ran(fits, Limits(maxCallDepth = 6)).outcome as Outcome.Uncaught).typeName)
    }

    @Test
    fun anExceptionLeavesEveryFrameOnTheLineItWasExecuting() {
        val source = file(
            "    static int div(int a, int b) {",
            "        return a / b;",
            "    }",
            "    static int twice(int a, int b) {",
            "        int q = div(a, b);",
            "        return q * 2;",
            "    }",
            "    public static void main(String[] args) {",
            "        System.out.println(twice(1, 0));",
            "    }",
        )
        val trace = ran(source)
        val tail = trace.steps.takeLast(4)
        assertEquals(listOf("Throw(ArithmeticException)", "Unwind(div)", "Unwind(twice)", "Unwind(main)"), tail.map { it.event.brief(it.heap) })
        assertEquals(listOf(3, 3, 6, 10), tail.map { it.line })
        assertEquals(listOf(3, 3, 2, 1), tail.map { it.frames.size })
        assertEquals(FrameState.UNWINDING, tail[1].frames.last().state)
        assertEquals(listOf("main", "twice"), tail[2].frames.map { it.name })
        assertEquals("div has no matching catch. Its frame is thrown away.", tail[1].narration)
        assertEquals("Nobody caught ArithmeticException. The program stops.", tail[3].narration)
        assertEquals("/ by zero", (trace.outcome as Outcome.Uncaught).message)
    }

    @Test
    fun theStepLimitStopsARunawayRecursionWithTheFramesStillOnTheStack() {
        // Day 78's Watch: under a 200-step limit the recursion is cut off long before the depth limit.
        val source = file(
            "    static void down(int n) { down(n - 2); }",
            "    public static void main(String[] args) { down(5); }",
        )
        val trace = ran(source, Limits(maxSteps = 50))
        assertEquals(Outcome.LimitHit(LimitKind.STEPS), trace.outcome)
        assertEquals(50, trace.steps.size)
        assertEquals(50, trace.steps.last().frames.size)
    }

    @Test
    fun deepRecursionWorksOnAnyThreadAndTheLimitHoldsForAnExpression() {
        // 199 frames below main, each in the middle of an expression with a call inside it.
        val source = file(
            "    static int depth(int n) { if (n == 0) { return 0; } return 1 + depth(n - 1) * 1; }",
            "    public static void main(String[] args) { System.out.println(depth(198)); }",
        )
        var out: String? = null
        val thread = Thread(null, { out = ran(source).stdout }, "small-stack", 256 * 1024)
        thread.start()
        thread.join()
        assertEquals("198\n", out)
    }

    // ---- The JDK comparison (V13) and a stack overflow ----

    @Test
    fun aStackOverflowInBothTheJdkAndTheInterpreterIsAgreement() {
        // Day 78's Fix: the planted bug never reaches its base case and prints nothing.
        val source = file(
            "    static int countDown(int n) { if (n == 0) { return 0; } return countDown(n - 2); }",
            "    public static void main(String[] args) { System.out.println(countDown(5)); }",
        )
        val jdk = DifferentialRunner.run(source)
        val ours = ran(source)
        val type = (ours.outcome as Outcome.Uncaught).typeName
        assertEquals("StackOverflowError", jdk.exceptionType)
        assertEquals("StackOverflowError", type)
        assertNull("the JDK's StackOverflowError has no message", jdk.exceptionMessage)
        assertNull(ours.outcome.let { (it as Outcome.Uncaught).message })
        assertTrue(DifferentialRunner.bothOverflowed(jdk, type))
        assertTrue(DifferentialRunner.sameOutput(jdk, ours.stdout, type))
        // How deep each went does not matter: the JDK is far deeper than the 200 frames here.
        assertTrue(ours.steps.maxOf { it.frames.size } == 200)
    }

    @Test
    fun theOverflowRuleStillCatchesADifferentOutputAndADifferentEnd() {
        val printsFirst = file(
            "    static void loop(int n) { System.out.println(\"in\"); loop(n + 1); }",
            "    public static void main(String[] args) { System.out.println(\"start\"); loop(0); }",
        )
        val jdk = DifferentialRunner.run(printsFirst)
        val ours = ran(printsFirst)
        val type = (ours.outcome as Outcome.Uncaught).typeName
        // The JDK prints far more "in" lines than the interpreter's 199, but they begin the same way.
        assertTrue(jdk.stdout.length > ours.stdout.length)
        assertTrue(DifferentialRunner.sameOutput(jdk, ours.stdout, type))
        assertFalse(DifferentialRunner.sameOutput(jdk, "other\n" + ours.stdout, type))
        // One side ending some other way is a disagreement, and so is a normal end against an overflow.
        assertFalse(DifferentialRunner.bothOverflowed(jdk, "ArithmeticException"))
        assertFalse(DifferentialRunner.bothOverflowed(jdk, null))
        assertFalse(DifferentialRunner.sameOutput(jdk, ours.stdout.dropLast(1) + "x", null))
    }

    // ---- Static fields ----

    @Test
    fun staticFieldsHaveTheirValuesAtStepZeroAndAreShownBesideTheFrames() {
        val source = file(
            "    static int a = 5;",
            "    static int b = a * 2, c;",
            "    static final String NAME = \"x\";",
            "    static double d;",
            "    public static void main(String[] args) {",
            "        a = 8;",
            "    }",
        )
        val trace = ran(source)
        val first = trace.steps.first()
        assertEquals("Start", first.event.brief(first.heap))
        val scope = first.statics.single()
        assertEquals("Main", scope.owner)
        assertEquals(
            listOf("int a=5", "int b=10", "int c=0", "String NAME=\"x\"", "double d=0.0"),
            scope.variables.map { "${it.typeName} ${it.name}=${it.value.show(first.heap)}" },
        )
        assertTrue(scope.variables.single { it.name == "NAME" }.isFinal)
        val assign = trace.steps.single { it.event is Event.Assign }
        assertEquals(com.javavisual.trace.Loc.Static("Main", "a"), (assign.event as Event.Assign).loc)
        assertEquals("a changes from 5 to 8.", assign.narration)
        assertEquals("8", assign.statics.single().variables.first().value.show(assign.heap))
        assertEquals("the first step's snapshot is not touched", "5", first.statics.single().variables.first().value.show(first.heap))
    }

    @Test
    fun aProgramWithoutStaticFieldsShowsNoStaticScope() {
        assertTrue(ran(square).steps.all { it.statics.isEmpty() })
    }

    @Test
    fun aFinalStaticConstantCanLabelACase() {
        val source = file(
            "    static final int LOW = 1;",
            "    static final int HIGH = LOW + 1;",
            "    public static void main(String[] args) {",
            "        int n = 2;",
            "        switch (n) { case LOW: System.out.println(\"low\"); break; case HIGH: System.out.println(\"high\"); break; }",
            "    }",
        )
        assertEquals("high\n", ran(source).stdout)
    }

    // ---- What the checker says ----

    @Test
    fun messagesOfTheNewCodes() {
        fun message(source: String, code: String): String =
            runtime.check(source).first { it.code == code }.let { it.message + (it.hint?.let { h -> " $h" } ?: "") }

        assertEquals(
            "This method must return int on every path.",
            message(file("    static int f(int n) { if (n > 0) { return 1; } }", "    public static void main(String[] args) { }"), "E006"),
        )
        assertEquals(
            "A void method cannot return a value.",
            message(file("    static void f() { return 1; }", "    public static void main(String[] args) { }"), "E012"),
        )
        assertEquals(
            "This method must return int.",
            message(file("    static int f() { return; }", "    public static void main(String[] args) { }"), "E012"),
        )
        assertEquals(
            "helper is not static, so static code cannot use it without an object.",
            message(file("    int helper() { return 1; }", "    public static void main(String[] args) { int x = helper(); }"), "E011"),
        )
        assertEquals(
            "No version of add takes (boolean). Available: add(int, int), add(double).",
            message(
                file("    static int add(int a, int b) { return a + b; }", "    static int add(double a) { return 1; }", "    public static void main(String[] args) { int x = add(true); }"),
                "E009",
            ),
        )
        assertEquals(
            "There is no method named add. Did you mean ad?",
            message(file("    static int ad(int a) { return a; }", "    public static void main(String[] args) { int x = add(1); }"), "E010"),
        )
        assertEquals(
            "x is already declared on line 2.",
            message(file("    static int f(int x, int x) { return x; }", "    public static void main(String[] args) { }"), "E004"),
        )
        assertEquals(
            "f(int) is already declared on line 2.",
            message(file("    static int f(int x) { return x; }", "    static int f(int y) { return y; }", "    public static void main(String[] args) { }"), "E004"),
        )
        assertEquals(
            "int does not fit into short without a cast. Write (short) in front if losing data is fine.",
            message(file("    static short f(int x) { return x + 1; }", "    public static void main(String[] args) { }"), "E002"),
        )
        assertEquals(
            "n is final. It cannot be changed.",
            message(file("    static void f(final int n) { n = 1; }", "    public static void main(String[] args) { }"), "E013"),
        )
        assertEquals(
            "LIMIT is final. It cannot be changed.",
            message(file("    static final int LIMIT = 3;", "    public static void main(String[] args) { LIMIT = 4; }"), "E013"),
        )
    }

    @Test
    fun methodWithTheWrongTypeOfArgumentOrReturnIsAMistakeOfTheLearner() {
        for (source in listOf(
            file("    static int f(int a) { return a; }", "    public static void main(String[] args) { String s = f(1); }"),
            file("    static String f() { return 1; }", "    public static void main(String[] args) { }"),
            file("    static int f(boolean b) { return 1; }", "    public static void main(String[] args) { f(1); }"),
        )) {
            val diagnostics = runtime.check(source)
            assertTrue(source, diagnostics.isNotEmpty() && diagnostics.all { it.kind == DiagnosticKind.COMPILE })
        }
    }

    @Test
    fun anInstanceMethodCanBeDeclaredButNotCalledFromStaticCode() {
        val declared = file("    int helper() { return 1; }", "    public static void main(String[] args) { }")
        assertEquals(emptyList<String>(), codes(declared))
        assertEquals(listOf("E011@4"), codes(file("    int helper() { return 1; }", "    public static void main(String[] args) {", "        helper();", "    }")))
        // Inside an instance method another one may be called: there is an object to call it on.
        val inside = file("    int a() { return b(); }", "    int b() { return 1; }", "    public static void main(String[] args) { }")
        assertEquals(emptyList<String>(), codes(inside))
    }

    @Test
    fun staticFieldMistakes() {
        // A field cannot be read above its own declaration.
        assertEquals(listOf("E001@2"), codes(file("    static int a = b;", "    static int b = 1;", "    public static void main(String[] args) { }")))
        assertEquals(emptyList<String>(), codes(file("    static int a = 1;", "    static int b = a;", "    public static void main(String[] args) { System.out.println(b); }")))
        // The same name twice.
        assertEquals(listOf("E004@3"), codes(file("    static int a = 1;", "    static int a = 2;", "    public static void main(String[] args) { }")))
        // A wrong value for the type of the field.
        assertEquals(listOf("E003@2"), codes(file("    static int a = \"x\";", "    public static void main(String[] args) { }")))
        // Main.nothing is a typo of the learner's, not a feature.
        assertEquals(listOf("E018@4"), codes(file("    static int a = 1;", "    public static void main(String[] args) {", "        int x = Main.b;", "    }")))
        // An initializer that would run steps is not supported yet.
        val calls = runtime.check(file("    static int f() { return 1; }", "    static int a = f();", "    public static void main(String[] args) { }"))
        assertEquals(listOf(DiagnosticKind.UNSUPPORTED), calls.map { it.kind })
        assertEquals("Not supported yet: a call or an assignment in the initializer of a static field.", calls.single().message)
        // An instance field is a field of J8a: it is fine, but static code cannot use it without an object.
        assertEquals(emptyList<String>(), codes(file("    int count;", "    public static void main(String[] args) { }")))
        assertEquals(listOf("E011@4"), codes(file("    int count;", "    public static void main(String[] args) {", "        count = 1;", "    }")))
    }

    // ---- The flow check, against javac ----

    /** javac's own verdict on [source]: null when it compiles, else its messages. */
    private fun javacSays(source: String): String? = try {
        DifferentialRunner.run(source)
        null
    } catch (e: IllegalStateException) {
        e.message
    }

    @Test
    fun theFlowCheckAcceptsWhatJavacAccepts() {
        val accepted = listOf(
            // a return as the last statement of a loop body: the update never runs, and javac accepts it
            file("    static int f(int n) { for (int i = 0; i < n; i++) { System.out.println(i); return i; } return -1; }", "    public static void main(String[] args) { System.out.println(f(3)); }"),
            file("    static int f(int n) { while (n > 0) { n--; return n; } return -1; }", "    public static void main(String[] args) { System.out.println(f(3)); }"),
            file("    static int f(int n) { do { n--; return n; } while (n > 0); }", "    public static void main(String[] args) { System.out.println(f(3)); }"),
            file("    static int f(int n) { for (int i = 0; i < n; i++) { if (i == 2) { return i; } else { return 7; } } return -1; }", "    public static void main(String[] args) { System.out.println(f(3)); }"),
            // a loop that never ends needs no return after it
            file("    static int f(int n) { while (true) { if (n > 5) { return n; } n++; } }", "    public static void main(String[] args) { System.out.println(f(3)); }"),
            file("    static int f(int n) { for (;;) { n++; if (n > 5) return n; } }", "    public static void main(String[] args) { System.out.println(f(3)); }"),
            file("    static int f(int n) { do { n++; if (n > 5) return n; } while (true); }", "    public static void main(String[] args) { System.out.println(f(3)); }"),
            file("    static int f(int n) { final boolean on = true; while (on) { n++; if (n > 5) return n; } }", "    public static void main(String[] args) { System.out.println(f(3)); }"),
            // both branches return
            file("    static int f(int n) { if (n > 0) { return 1; } else { return 2; } }", "    public static void main(String[] args) { System.out.println(f(3)); }"),
            file("    static int f(int n) { if (n > 0) return 1; else if (n < 0) return -1; else return 0; }", "    public static void main(String[] args) { System.out.println(f(3)); }"),
            // switch: every group returns and there is a default
            file("    static int f(int n) { switch (n) { case 1: return 1; case 2: case 3: return 5; default: return 0; } }", "    public static void main(String[] args) { System.out.println(f(3)); }"),
            file("    static int f(int n) { switch (n) { default: return 0; case 1: return 1; } }", "    public static void main(String[] args) { System.out.println(f(3)); }"),
            // `if (false)` is allowed: javac does not look at the condition of an if
            file("    static void f() { if (false) { System.out.println(\"x\"); } }", "    public static void main(String[] args) { f(); }"),
            file("    static int f() { if (true) { return 1; } return 2; }", "    public static void main(String[] args) { System.out.println(f()); }"),
            // code after a loop with a break
            file("    static int f(int n) { while (true) { if (n > 2) break; n++; } return n; }", "    public static void main(String[] args) { System.out.println(f(0)); }"),
            file("    static int f(int n) { outer: while (true) { while (true) { if (n > 2) break outer; n++; } } return n; }", "    public static void main(String[] args) { System.out.println(f(0)); }"),
            // a continue inside a loop that goes on
            file("    static int f(int n) { int s = 0; for (int i = 0; i < n; i++) { if (i % 2 == 0) { continue; } s += i; } return s; }", "    public static void main(String[] args) { System.out.println(f(9)); }"),
            // void methods may or may not end with a return
            file("    static void f(int n) { if (n > 0) { return; } System.out.println(n); }", "    public static void main(String[] args) { f(0); }"),
            file("    static void f(int n) { while (true) { if (n > 3) return; n++; } }", "    public static void main(String[] args) { f(0); }"),
            file("    static void f(int n) { System.out.println(n); return; }", "    public static void main(String[] args) { f(0); }"),
            // a switch with no default can be skipped altogether
            file("    static int f(int n) { switch (n) { case 1: return 1; } return 0; }", "    public static void main(String[] args) { System.out.println(f(1)); }"),
            // main may return
            mainWith("        if (1 > 2) { return; }"),
        )
        for (source in accepted) {
            assertEquals("javac: $source", null, javacSays(source))
            assertEquals(source, emptyList<String>(), codes(source))
        }
    }

    @Test
    fun theFlowCheckRejectsWhatJavacRejects() {
        val rejected = listOf(
            // missing return
            file("    static int f(int n) { if (n > 0) { return 1; } }", "    public static void main(String[] args) { }") to listOf("E006@2"),
            file("    static int f(int n) { while (n > 0) { return 1; } }", "    public static void main(String[] args) { }") to listOf("E006@2"),
            file("    static int f(int n) { for (int i = 0; i < n; i++) { return i; } }", "    public static void main(String[] args) { }") to listOf("E006@2"),
            file("    static int f(int n) { while (true) { if (n > 1) break; } }", "    public static void main(String[] args) { }") to listOf("E006@2"),
            file("    static int f(int n) { switch (n) { case 1: return 1; default: System.out.println(n); } }", "    public static void main(String[] args) { }") to listOf("E006@2"),
            file("    static int f(int n) { switch (n) { case 1: return 1; case 2: return 2; } }", "    public static void main(String[] args) { }") to listOf("E006@2"),
            file("    static int f(int n) { do { if (n > 0) return 1; } while (n > 5); }", "    public static void main(String[] args) { }") to listOf("E006@2"),
            file("    static int f(int n) { }", "    public static void main(String[] args) { }") to listOf("E006@2"),
            // unreachable
            file("    static int f() { return 1; System.out.println(); }", "    public static void main(String[] args) { }") to listOf("E007@2"),
            file("    static void f() { while (true) { } System.out.println(); }", "    public static void main(String[] args) { }") to listOf("E007@2"),
            file("    static void f() { for (;;) { } int x = 1; }", "    public static void main(String[] args) { }") to listOf("E007@2"),
            file("    static void f() { while (false) { System.out.println(); } }", "    public static void main(String[] args) { }") to listOf("E007@2"),
            file("    static int f(int n) { if (n > 0) { return 1; } else { return 2; } return 3; }", "    public static void main(String[] args) { }") to listOf("E007@2"),
            file("    static void f() { for (int i = 0; i < 3; i++) { break; System.out.println(i); } }", "    public static void main(String[] args) { }") to listOf("E007@2"),
            file("    static void f() { for (int i = 0; i < 3; i++) { continue; i++; } }", "    public static void main(String[] args) { }") to listOf("E007@2"),
            file("    static int f(int n) { while (true) { n++; } return n; }", "    public static void main(String[] args) { }") to listOf("E007@2"),
            file("    static void f(int n) { switch (n) { case 1: return; System.out.println(); } }", "    public static void main(String[] args) { }") to listOf("E007@2"),
            file("    static void f() { return; ; }", "    public static void main(String[] args) { }") to listOf("E007@2"),
            mainWith("        return;\n        System.out.println(1);") to listOf("E007@4"),
        )
        for ((source, expected) in rejected) {
            assertTrue("javac should refuse: $source", javacSays(source) != null)
            assertEquals(source, expected, codes(source))
        }
        // `do { break; } while (true);` is not an error: the break leaves the loop, so the next line can run.
        val doBreak = file("    static void f() { do { break; } while (true); int x = 1; }", "    public static void main(String[] args) { }")
        assertEquals(null, javacSays(doBreak))
        assertEquals(emptyList<String>(), codes(doBreak))
    }

    @Test
    fun oneUnreachableStatementIsReportedOncePerRegion() {
        val source = file(
            "    static void f() {",
            "        return;",
            "        int a = 1;",
            "        int b = 2;",
            "    }",
            "    public static void main(String[] args) { }",
        )
        assertEquals(listOf("E007@4"), codes(source))
        assertFalse(javacSays(source) == null)
    }

    // ---- Parse errors and shape ----

    @Test
    fun aMissingBraceOrSemicolonInAMethodIsASyntaxErrorOfTheLearner() {
        val missingSemicolon = file("    static int f() { return 1 }", "    public static void main(String[] args) { }")
        assertEquals(listOf("S001"), runtime.check(missingSemicolon).map { it.code })
        val unclosed = "public class Main {\n    static int f() { return 1;\n    public static void main(String[] args) { }\n}\n"
        assertEquals(listOf(DiagnosticKind.SYNTAX), runtime.check(unclosed).map { it.kind })
    }

    @Test
    fun aProgramCanDeclareMainAfterTheOtherMethods() {
        val source = file(
            "    public static void main(String[] args) { System.out.println(twice(4)); }",
            "    static int twice(int n) { return 2 * n; }",
        )
        assertEquals("8\n", ran(source).stdout)
    }

    @Test
    fun stackFramesAndStaticsOfTheCatalogCaseD09() {
        // The variables panel lists the caller frames below the running one (M24 acceptance).
        val trace = ran(CatalogParser.byId("TC-D09").source)
        val deepest = trace.steps.maxByOrNull { it.frames.size }!!
        assertEquals(listOf("main", "factorial", "factorial", "factorial", "factorial", "factorial"), deepest.frames.map { it.name })
        assertEquals(listOf("5", "4", "3", "2", "1"), deepest.frames.drop(1).map { it.scopes[0].variables.single().value.show(deepest.heap) })
    }
}
