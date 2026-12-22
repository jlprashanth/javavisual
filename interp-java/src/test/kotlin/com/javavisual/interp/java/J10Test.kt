package com.javavisual.interp.java

import com.javavisual.trace.Event
import com.javavisual.trace.FrameState
import com.javavisual.trace.Handler
import com.javavisual.trace.Outcome
import com.javavisual.trace.RecordObj
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.ScopeKind
import com.javavisual.trace.Step
import com.javavisual.trace.Trace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Level J10: exceptions (M48). The catalog's J10 cases are `CatalogTest`; this holds what they do not pin down. The JDK is the
 * judge: what the programs print, how they end, the messages of the exceptions. Then the steps (rule 4.7) and what the frames
 * list while a `try` is open, and the compile errors javac gives for exceptions.
 */
class J10Test {
    private val runtime = JavaRuntime()

    private fun ran(source: String): Trace = when (val result = runtime.run(RunRequest(source))) {
        is RunResult.Ran -> result.trace
        is RunResult.Rejected -> throw AssertionError("rejected: ${result.diagnostics}\n$source")
    }

    private fun codes(source: String): List<String> = runtime.check(source).map { "${it.code}@${it.span.startLine}" }

    /** `Main` with [methods] (static methods, each ending in a blank line) above `main` holding [body], then [classes] after it. */
    private fun program(body: String, methods: String = "", classes: String = "", imports: String = "") =
        "${imports}public class Main {\n$methods    public static void main(String[] args) {\n$body\n    }\n}\n$classes"

    /** The line of the [nth] time [marker] is found in [source]. */
    private fun lineOf(source: String, marker: String, nth: Int = 1): Int {
        var index = -1
        repeat(nth) {
            index = source.indexOf(marker, index + 1)
            assertTrue("'$marker' is not in\n$source", index >= 0)
        }
        return source.substring(0, index).count { it == '\n' } + 1
    }

    private fun sameAsJava(source: String) {
        val real = DifferentialRunner.run(source)
        val ours = ran(source)
        for ((i, step) in ours.steps.withIndex()) {
            assertEquals(i, step.index)
            assertTrue("step $i has no narration", step.narration.isNotBlank())
            assertTrue("step $i narration is long: ${step.narration}", step.narration.length <= 160)
            assertEquals("step $i: the running frame is on the step's line", step.line, step.frames.last().line)
        }
        assertEquals(source, real.stdout, ours.stdout)
        assertEquals(source, real.exceptionType, (ours.outcome as? Outcome.Uncaught)?.typeName)
        if (real.exceptionType != null && real.exceptionType != "NullPointerException" && real.exceptionType != "ClassCastException") {
            assertEquals(source, real.exceptionMessage, (ours.outcome as Outcome.Uncaught).message)
        }
    }

    private fun same(body: String, methods: String = "", classes: String = "", imports: String = "") = sameAsJava(program(body, methods, classes, imports))

    /** javac refuses the program, and the interpreter says why: each pair is a code and a text found on the line it is reported for. */
    private fun refused(source: String, vararg expected: Pair<String, String>) {
        val javac = try {
            DifferentialRunner.run(source)
            null
        } catch (e: IllegalStateException) {
            e.message
        }
        assertNotNull("javac accepted\n$source", javac)
        assertEquals(source, expected.map { (code, marker) -> "$code@${lineOf(source, marker)}" }, codes(source))
    }

    private fun accepted(source: String) {
        DifferentialRunner.run(source)
        assertEquals(source, emptyList<String>(), codes(source))
    }

    private fun Trace.kinds(): List<String?> = steps.map { it.event::class.simpleName }

    private fun Trace.stepsOf(type: Class<out Event>): List<Step> = steps.filter { type.isInstance(it.event) }

    // ---- Output and outcome, against the JDK ----

    @Test
    fun catchesAndFinallyAgreeWithJava() {
        same(
            """
        try {
            System.out.println("a");
            int x = 5 / 0;
            System.out.println("b");
        } catch (ArithmeticException e) {
            System.out.println("c " + e.getMessage());
        } finally {
            System.out.println("d");
        }
        System.out.println("e");""",
        )
        // The first catch that fits wins; a parent catches its children.
        same(
            """
        int[] a = new int[3];
        try {
            a[3] = 1;
        } catch (ArithmeticException e) {
            System.out.println("arith");
        } catch (IndexOutOfBoundsException e) {
            System.out.println("index " + e.getMessage());
        } catch (Exception e) {
            System.out.println("other");
        }""",
        )
        // A multi-catch.
        same(
            """
        String[] texts = {"7", "x", "", "-3"};
        int total = 0;
        for (String t : texts) {
            try {
                total += Integer.parseInt(t);
            } catch (NumberFormatException | NullPointerException e) {
                System.out.println("bad " + e.getMessage());
            }
        }
        System.out.println(total);""",
        )
    }

    @Test
    fun jumpsThroughFinallyAgreeWithJava() {
        // break and continue inside try: finally still runs, once per round.
        same(
            """
        for (int i = 0; i < 4; i++) {
            try {
                if (i == 1) continue;
                if (i == 3) break;
                System.out.println("body " + i);
            } finally {
                System.out.println("finally " + i);
            }
        }
        System.out.println("done");""",
        )
        // A return in finally replaces the one in try.
        same(
            "        System.out.println(f(1) + \" \" + f(2));",
            methods = """
    static int f(int n) {
        try {
            return n;
        } finally {
            if (n == 2) return 99;
        }
    }

""",
        )
        // A throw in finally replaces the pending return.
        same(
            """
        try {
            System.out.println(g());
        } catch (RuntimeException e) {
            System.out.println("caught " + e.getMessage());
        }""",
            methods = """
    @SuppressWarnings("finally")
    static int g() {
        try {
            return 1;
        } finally {
            throw new IllegalStateException("from finally");
        }
    }

""",
        )
        // A return in a catch; the finally runs after the value is picked.
        same(
            "        System.out.println(h(\"12\") + \" \" + h(\"x\") + \" \" + count);",
            methods = """
    static int count = 0;

    static int h(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            count++;
            return -count;
        } finally {
            count = count + 10;
        }
    }

""",
        )
    }

    @Test
    fun exceptionsThroughManyFramesAgreeWithJava() {
        same(
            """
        try {
            a(2);
        } catch (IllegalArgumentException e) {
            System.out.println("main caught " + e.getMessage());
        }
        System.out.println("end");""",
            methods = """
    static void a(int n) {
        try {
            b(n);
        } finally {
            System.out.println("a finally");
        }
    }

    static void b(int n) {
        if (n == 0) throw new IllegalArgumentException("zero");
        b(n - 1);
    }

""",
        )
        // Nested try; an exception thrown in a catch goes to the outer catch.
        same(
            """
        try {
            try {
                throw new RuntimeException("one");
            } catch (RuntimeException e) {
                System.out.println("inner " + e.getMessage());
                throw new IllegalStateException("two");
            } finally {
                System.out.println("inner finally");
            }
        } catch (IllegalStateException e) {
            System.out.println("outer " + e.getMessage());
        }""",
        )
    }

    @Test
    fun uncaughtExceptionsEndTheProgramLikeJava() {
        same(
            """
        System.out.println("start");
        try {
            throw new IllegalStateException("bad state");
        } finally {
            System.out.println("cleanup");
        }""",
        )
        same(
            """
        try {
            Object o = "text";
            Integer n = (Integer) o;
        } catch (IllegalStateException e) {
            System.out.println("no");
        }""",
        )
        same("        throw new UnsupportedOperationException();")
        same("        throw new RuntimeException(\"plain\");")
    }

    @Test
    fun messagesAreTheJdksAndNullPrints() {
        same(
            """
        int zero = 0;
        try { int[] a = new int[3]; a[3] = 1; } catch (Exception e) { System.out.println(e.getMessage()); }
        try { Integer.parseInt("abc"); } catch (Exception e) { System.out.println(e.getMessage()); }
        try { Integer.parseInt(""); } catch (Exception e) { System.out.println(e.getMessage()); }
        try { System.out.println(10 / zero); } catch (Exception e) { System.out.println(e.getMessage()); }
        try { "abc".charAt(5); } catch (Exception e) { System.out.println(e.getMessage()); }
        try { throw new IllegalArgumentException(); } catch (Exception e) { System.out.println(e.getMessage()); }
        try { throw new IllegalArgumentException("m"); } catch (Exception e) { System.out.println("x: " + e.getMessage()); }""",
        )
    }

    @Test
    fun exceptionObjectsPrintLikeJava() {
        same(
            """
        Exception e = new IllegalStateException("boom");
        System.out.println(e);
        System.out.println(new RuntimeException());
        System.out.println(new ArithmeticException("x") + "!");
        int zero = 0;
        try { int z = 1 / zero; } catch (Exception ex) { System.out.println(ex); }
        try { throw new Failure("custom"); } catch (Failure ex) { System.out.println(ex + " | " + ex.getMessage()); }
        Throwable t = new Failure(null);
        System.out.println(t.getMessage());""",
            classes = """
class Failure extends RuntimeException {
    Failure(String message) {
        super(message);
    }
}
""",
        )
    }

    @Test
    fun customExceptionsAgreeWithJava() {
        // A checked class, with a field of its own, thrown through a `throws`.
        same(
            """
        try {
            withdraw(50, 80);
        } catch (InsufficientFunds e) {
            System.out.println(e.getMessage() + " " + e.shortBy);
        }
        try {
            withdraw(50, 10);
            System.out.println("fine");
            withdraw(1, 2);
        } catch (Exception e) {
            System.out.println("any " + e.getMessage());
        }""",
            methods = """
    static void withdraw(int balance, int amount) throws InsufficientFunds {
        if (amount > balance) throw new InsufficientFunds("short", amount - balance);
    }

""",
            classes = """
class InsufficientFunds extends Exception {
    int shortBy;

    InsufficientFunds(String message, int shortBy) {
        super(message);
        this.shortBy = shortBy;
    }
}
""",
        )
        // No super call: the message is null. A class that overrides getMessage.
        same(
            """
        try { throw new Shortage(4); } catch (Shortage e) { System.out.println(e.getMessage() + " " + e.amount); }
        try { throw new Loud(); } catch (Exception e) { System.out.println(e.getMessage() + " / " + e); }""",
            classes = """
class Shortage extends Exception {
    int amount;

    Shortage(int amount) {
        this.amount = amount;
    }
}

class Loud extends RuntimeException {
    @Override
    public String getMessage() {
        return "LOUD";
    }
}
""",
        )
        // Inheritance among the program's own exceptions: a catch of the parent takes the child.
        same(
            """
        try { throw new Child("c"); } catch (Base e) { System.out.println("base " + e.getMessage() + " " + (e instanceof Child)); }""",
            classes = """
class Base extends Exception {
    Base(String m) {
        super(m);
    }
}

class Child extends Base {
    Child(String m) {
        super(m + "!");
    }
}
""",
        )
    }

    @Test
    fun checkedExceptionsFromTheLibraryNeedTheImport() {
        same(
            """
        try {
            check(-1);
        } catch (IOException e) {
            System.out.println("io " + e.getMessage());
        }""",
            methods = """
    static void check(int n) throws IOException {
        if (n < 0) throw new IOException("negative");
    }

""",
            imports = "import java.io.IOException;\n\n",
        )
        // `main` itself may declare it; then the exception leaves the program.
        sameAsJava(
            "import java.io.IOException;\n\npublic class Main {\n    public static void main(String[] args) throws IOException {\n        System.out.println(\"a\");\n        throw new IOException(\"disk\");\n    }\n}\n",
        )
    }

    @Test
    fun stackOverflowIsCatchable() {
        val trace = ran(
            program(
                "        try {\n            down(1);\n        } catch (StackOverflowError e) {\n            System.out.println(\"deep\");\n        }",
                methods = "    static int down(int n) {\n        return down(n + 1) + 1;\n    }\n\n",
            ),
        )
        assertEquals("deep\n", trace.stdout)
        assertEquals(Outcome.Normal, trace.outcome)
    }

    // ---- Steps (rule 4.7) ----

    @Test
    fun throwCatchFinallyStepsAndTheHandlersOfTheFrame() {
        val source = program(
            """
        try {
            int x = 10 / 0;
        } catch (ArithmeticException e) {
            System.out.println("c");
        } finally {
            System.out.println("f");
        }""",
        )
        val trace = ran(source)
        assertEquals(listOf("Start", "Throw", "Catch", "Print", "Finally", "Print", "End"), trace.kinds())
        val tryLine = lineOf(source, "try {")
        val throwStep = trace.steps[1]
        assertEquals(lineOf(source, "10 / 0"), throwStep.line)
        assertEquals(listOf(Handler(tryLine, listOf("ArithmeticException"), true)), throwStep.frames.last().handlers)
        val catchStep = trace.steps[2]
        assertEquals(lineOf(source, "} catch"), catchStep.line)
        assertEquals("ArithmeticException", (catchStep.event as Event.Catch).typeName)
        // The catch variable is in a CATCH scope; the catches no longer apply, the finally does.
        assertEquals(listOf(Handler(tryLine, emptyList(), true)), catchStep.frames.last().handlers)
        val scope = catchStep.frames.last().scopes.last()
        assertEquals("e", scope.variables.single().name)
        assertEquals(ScopeKind.CATCH, scope.kind)
        assertEquals(lineOf(source, "} finally"), trace.steps[4].line)
        assertEquals(listOf(Handler(tryLine, emptyList(), true)), trace.steps[4].frames.last().handlers)
        assertEquals(emptyList<Handler>(), trace.steps.last().frames.last().handlers)
        assertEquals("catch (ArithmeticException e) matches. Execution continues here.", catchStep.narration)
        assertEquals("finally always runs.", trace.steps[4].narration)
    }

    @Test
    fun framesAreUnwoundOneStepEachAndFinallyRunsBeforeTheFramesUnwind() {
        val source = program(
            "        try {\n            a();\n        } catch (RuntimeException e) {\n            System.out.println(\"caught\");\n        }",
            methods = """
    static void a() {
        try {
            b();
        } finally {
            System.out.println("a finally");
        }
    }

    static void b() {
        throw new IllegalStateException("boom");
    }

""",
        )
        val trace = ran(source)
        assertEquals(listOf("Start", "Call", "Call", "Throw", "Unwind", "Finally", "Print", "Unwind", "Catch", "Print", "End"), trace.kinds())
        val unwinds = trace.stepsOf(Event.Unwind::class.java)
        assertEquals(listOf("b", "a"), unwinds.map { (it.event as Event.Unwind).name })
        // The frame being thrown away is UNWINDING; the exception is thrown from where the frame was.
        assertTrue(unwinds.all { it.frames.last().state == FrameState.UNWINDING })
        assertEquals(listOf(lineOf(source, "throw new IllegalStateException"), lineOf(source, "b();")), unwinds.map { it.line })
        // `Finally` is on the finally line, with the frame running and the `finally` badge up, before that frame's own Unwind.
        val fin = trace.stepsOf(Event.Finally::class.java).single()
        assertEquals(lineOf(source, "} finally"), fin.line)
        assertEquals(FrameState.RUNNING, fin.frames.last().state)
        assertEquals(2, fin.frames.size)
        assertEquals("b has no matching catch. Its frame is thrown away.", unwinds[0].narration)
        // It lands in main's catch: one frame left.
        val caught = trace.stepsOf(Event.Catch::class.java).single()
        assertEquals(1, caught.frames.size)
        assertEquals("RuntimeException", (caught.event as Event.Catch).typeName)
    }

    @Test
    fun anUncaughtExceptionEndsAtTheUnwindOfMain() {
        val trace = ran(program("        System.out.println(\"a\");\n        throw new IllegalArgumentException(\"age must be >= 0\");"))
        assertEquals(listOf("Start", "Print", "Throw", "Unwind"), trace.kinds())
        val outcome = trace.outcome as Outcome.Uncaught
        assertEquals("IllegalArgumentException", outcome.typeName)
        assertEquals("age must be >= 0", outcome.message)
        assertEquals("Java throws IllegalArgumentException with the message \"age must be >= 0\".", trace.steps[2].narration)
        assertEquals("Nobody caught IllegalArgumentException. The program stops.", trace.steps.last().narration)
        assertEquals(FrameState.UNWINDING, trace.steps.last().frames.last().state)
    }

    @Test
    fun returnComesBeforeFinallyAndTheFrameRunsAgainInTheFinally() {
        val trace = ran(
            program(
                "        System.out.println(a());",
                methods = "    static int a() {\n        try {\n            return 1;\n        } finally {\n            System.out.println(\"fin\");\n        }\n    }\n\n",
            ),
        )
        assertEquals(listOf("Start", "Call", "Return", "Finally", "Print", "Print", "End"), trace.kinds())
        // The frame is RETURNING on the Return step, and runs again while the finally block does.
        assertEquals(FrameState.RETURNING, trace.steps[2].frames.last().state)
        assertEquals(FrameState.RUNNING, trace.steps[3].frames.last().state)
        assertEquals("fin\n1\n", trace.stdout)
    }

    @Test
    fun anExceptionObjectOfTheProgramHasNewCallAndReturnSteps() {
        val trace = ran(
            "public class Main {\n    public static void main(String[] args) {\n        try {\n            throw new Bad(\"x\", 3);\n        } catch (Bad e) {\n            System.out.println(e.getMessage() + e.n);\n        }\n    }\n}\n\nclass Bad extends Exception {\n    int n;\n\n    Bad(String message, int n) {\n        super(message);\n        this.n = n;\n    }\n}\n",
        )
        assertEquals(listOf("Start", "New", "Call", "Assign", "Return", "Throw", "Catch", "Print", "End"), trace.kinds())
        // The object's card: the message the parent keeps, then the field of its own.
        val obj = trace.steps[5].heap.values.filterIsInstance<RecordObj>().first { it.typeName == "Bad" }
        assertEquals(listOf("message", "n"), obj.fields.map { it.name })
        assertEquals("x3\n", trace.stdout)
    }

    @Test
    fun aLibraryExceptionMadeWithNewHasNoNewStep() {
        val trace = ran(program("        try {\n            throw new IllegalStateException(\"s\");\n        } catch (IllegalStateException e) {\n            System.out.println(e.getMessage());\n        }"))
        assertEquals(listOf("Start", "Throw", "Catch", "Print", "End"), trace.kinds())
    }

    @Test
    fun theCaughtExceptionIsTheSameObjectOnTheHeap() {
        val trace = ran(program("        try {\n            int[] a = new int[1];\n            a[1] = 2;\n        } catch (Exception e) {\n            System.out.println(e.getMessage());\n        }"))
        val thrown = trace.stepsOf(Event.Throw::class.java).single().event as Event.Throw
        val caught = trace.stepsOf(Event.Catch::class.java).single().event as Event.Catch
        assertEquals(thrown.error, caught.error)
        assertEquals("ArrayIndexOutOfBoundsException", thrown.typeName)
        assertEquals("Index 1 out of bounds for length 1", thrown.message)
        // `catch (Exception e)` names what the clause says.
        assertEquals("Exception", caught.typeName)
    }

    @Test
    fun theHandlersOfALoopBodyDoNotLeakIntoTheNextRound() {
        val trace = ran(
            program("        for (int i = 0; i < 3; i++) {\n            try {\n                if (i == 1) break;\n            } finally {\n                System.out.println(i);\n            }\n        }"),
        )
        assertEquals("0\n1\n", trace.stdout)
        assertEquals(emptyList<Handler>(), trace.steps.last().frames.last().handlers)
        assertTrue(trace.steps.all { it.frames.last().handlers.size <= 1 })
    }

    // ---- Compile errors (javac is the judge) ----

    @Test
    fun uncaughtCheckedExceptionsAreReported() {
        refused(
            program("        risky();", methods = "    static void risky() throws Exception {\n        throw new Exception(\"x\");\n    }\n\n"),
            "E022" to "risky();",
        )
        // A throw of a checked exception, not declared.
        refused(program("        throw new Exception(\"x\");"), "E022" to "throw new Exception")
        // Declared by the caller, or caught: fine.
        accepted(
            program(
                "        try {\n            ok();\n        } catch (Exception e) {\n            System.out.println(e.getMessage());\n        }",
                methods = "    static void risky() throws Exception {\n        throw new Exception(\"x\");\n    }\n\n    static void ok() throws Exception {\n        risky();\n    }\n\n",
            ),
        )
        // A checked exception of the program's own.
        refused(program("        throw new Mine();", classes = "\nclass Mine extends Exception {\n}\n"), "E022" to "throw new Mine")
        // A constructor that declares one.
        refused(
            program("        Thing t = new Thing();", classes = "\nclass Thing {\n    Thing() throws Exception {\n    }\n}\n"),
            "E022" to "new Thing()",
        )
    }

    @Test
    fun catchesInTheWrongOrderAreReported() {
        refused(
            program("        try {\n            int x = 1 / 0;\n        } catch (RuntimeException e) {\n            System.out.println(1);\n        } catch (ArithmeticException e) {\n            System.out.println(2);\n        }"),
            "E023" to "catch (ArithmeticException",
        )
        // The other way round is fine.
        accepted(
            program("        try {\n            int x = 1 / 0;\n        } catch (ArithmeticException e) {\n            System.out.println(2);\n        } catch (RuntimeException e) {\n            System.out.println(1);\n        }"),
        )
    }

    @Test
    fun aCatchOfACheckedExceptionNothingThrowsIsReported() {
        refused(
            program("        try {\n            System.out.println(1);\n        } catch (IOException e) {\n            System.out.println(2);\n        }", imports = "import java.io.IOException;\n\n"),
            "E048" to "catch (IOException",
        )
        // Exception catches anything; an unchecked type needs no thrower.
        accepted(program("        try {\n            System.out.println(1);\n        } catch (Exception e) {\n            System.out.println(2);\n        }"))
        accepted(program("        try {\n            System.out.println(1);\n        } catch (IllegalStateException e) {\n            System.out.println(2);\n        }"))
    }

    @Test
    fun relatedTypesInAMultiCatchAreReported() {
        refused(
            program("        try {\n            int x = Integer.parseInt(\"1\");\n        } catch (NumberFormatException | IllegalArgumentException e) {\n            System.out.println(2);\n        }"),
            "E049" to "catch (NumberFormatException",
        )
    }

    @Test
    fun ioExceptionNeedsItsImport() {
        refused("public class Main {\n    static void f() throws IOException {\n    }\n\n    public static void main(String[] args) {\n    }\n}\n", "E029" to "throws IOException")
        accepted("public class Main {\n    static void f() throws java.io.IOException {\n    }\n\n    public static void main(String[] args) {\n    }\n}\n")
        accepted("import java.io.*;\n\npublic class Main {\n    static void f() throws IOException {\n    }\n\n    public static void main(String[] args) {\n    }\n}\n")
    }

    @Test
    fun theTypeOfAThrowAndOfACatchMustBeThrowable() {
        refused(program("        throw \"oops\";"), "E003" to "throw \"oops\"")
        refused(program("        try {\n            int x = 1;\n        } catch (String s) {\n        }"), "E003" to "catch (String")
    }

    @Test
    fun reachabilityAndReturnsFollowTryStatements() {
        // Every path returns or throws: no E006.
        accepted(
            program(
                "        System.out.println(f(\"1\") + g(2) + h(3));",
                methods = "    static int f(String s) {\n        try {\n            return Integer.parseInt(s);\n        } catch (NumberFormatException e) {\n            return -1;\n        }\n    }\n\n    static int g(int n) {\n        try {\n            return n;\n        } finally {\n            System.out.println(n);\n        }\n    }\n\n    static int h(int n) {\n        if (n > 0) return 1;\n        throw new IllegalArgumentException();\n    }\n\n",
            ),
        )
        // The body returns, but a catch can finish: a return is missing.
        refused(
            program(
                "        System.out.println(f(\"1\"));",
                methods = "    static int f(String s) {\n        try {\n            return Integer.parseInt(s);\n        } catch (NumberFormatException e) {\n            System.out.println(\"bad\");\n        }\n    }\n\n",
            ),
            "E006" to "    }\n\n    public static void main",
        )
        // Nothing after a throw can run.
        refused(program("        throw new RuntimeException();\n        System.out.println(1);"), "E007" to "System.out.println(1)")
        // A finally that cannot finish makes what follows the whole statement unreachable.
        refused(
            program("        try {\n            System.out.println(0);\n        } finally {\n            throw new RuntimeException();\n        }\n        System.out.println(2);"),
            "E007" to "System.out.println(2)",
        )
    }

    @Test
    fun aVariableSetInTheTryBodyMayNotHaveAValueInTheCatch() {
        refused(
            program("        int n;\n        try {\n            n = Integer.parseInt(\"4\");\n        } catch (NumberFormatException e) {\n            System.out.println(\"bad\");\n        }\n        System.out.println(n);"),
            "E005" to "println(n)",
        )
        accepted(
            program("        int n;\n        try {\n            n = Integer.parseInt(\"4\");\n        } catch (NumberFormatException e) {\n            n = 0;\n        }\n        System.out.println(n);"),
        )
        accepted(
            program("        int n;\n        try {\n            System.out.println(1);\n        } finally {\n            n = 3;\n        }\n        System.out.println(n);"),
        )
    }

    @Test
    fun aRethrownCatchVariableThrowsWhatTheTryCould() {
        accepted(
            program(
                "        try {\n            f();\n        } catch (java.io.IOException e) {\n            System.out.println(\"io\");\n        }",
                methods = "    static void risky() throws java.io.IOException {\n        throw new java.io.IOException(\"x\");\n    }\n\n    static void f() throws java.io.IOException {\n        try {\n            risky();\n        } catch (Exception e) {\n            System.out.println(\"log\");\n            throw e;\n        }\n    }\n\n",
            ),
        )
        refused(
            program(
                "        f();",
                methods = "    static void risky() throws java.io.IOException {\n        throw new java.io.IOException(\"x\");\n    }\n\n    static void f() {\n        try {\n            risky();\n        } catch (Exception e) {\n            throw e;\n        }\n    }\n\n",
            ),
            "E022" to "throw e;",
        )
    }

    @Test
    fun anExceptionMadeWithACauseIsNotSupportedYet() {
        val diagnostics = runtime.check(program("        throw new RuntimeException(\"a\", new RuntimeException(\"b\"));"))
        assertEquals(listOf("U"), diagnostics.map { it.code })
        assertEquals("Not supported yet: an exception made with a cause.", diagnostics[0].message)
        val other = runtime.check(program("        try {\n        } catch (RuntimeException e) {\n            e.getCause();\n        }"))
        assertEquals("Not supported yet: Throwable.getCause().", other[0].message)
    }

    @Test
    fun theTryWithNoCatchOrFinallyIsASyntaxError() {
        val diagnostics = runtime.check(program("        try {\n            System.out.println(1);\n        }"))
        assertEquals(1, diagnostics.size)
        assertEquals("S003", diagnostics[0].code)
    }

    @Test
    fun aReturnBeforeAFinallyDoesNotSayTheFrameIsRemoved() {
        val told = ran(
            program(
                "        System.out.println(f() + g());",
                methods = "    static int f() {\n        try {\n            return 1;\n        } finally {\n            System.out.println(\"f\");\n        }\n    }\n\n" +
                    "    static int g() {\n        try {\n            System.out.println(\"g\");\n        } finally {\n            return 2;\n        }\n    }\n\n",
            ),
        ).steps.filter { it.event is Event.Return }.map { it.narration }
        assertEquals("f returns 1 to main. finally runs first.", told[0])
        // A `return` inside the `finally` itself has nothing left to run.
        assertEquals("g returns 2 to main. Its frame is removed.", told[1])
    }
}
