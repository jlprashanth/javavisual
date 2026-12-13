package com.javavisual.interp.java

import com.javavisual.trace.BoxObj
import com.javavisual.trace.DiagnosticKind
import com.javavisual.trace.Event
import com.javavisual.trace.Outcome
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.Trace
import com.javavisual.trace.Value
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Level J1b: byte, short, float, the wrapper classes, Math, and the four String methods. */
class J1bTest {
    private val runtime = JavaRuntime()

    private fun wrap(body: String): String =
        "public class Main {\n    public static void main(String[] args) {\n$body\n    }\n}\n"

    private fun run(body: String): Trace = when (val result = runtime.run(RunRequest(wrap(body)))) {
        is RunResult.Ran -> result.trace
        is RunResult.Rejected -> throw AssertionError("rejected: ${result.diagnostics}\n$body")
    }

    private fun check(body: String) = runtime.check(wrap(body))

    /** The program must give the same output, and end the same way, as the real JDK. */
    private fun sameAsJava(body: String) {
        val source = wrap(body.trimIndent())
        val real = DifferentialRunner.run(source)
        val ours = run(body.trimIndent())
        assertEquals(source, real.stdout, ours.stdout)
        assertEquals(source, real.exceptionType, (ours.outcome as? Outcome.Uncaught)?.typeName)
        assertEquals(source, real.exceptionMessage, (ours.outcome as? Outcome.Uncaught)?.message)
    }

    // ---- Same as the JDK ----

    @Test
    fun primitiveTypesAndPromotion() {
        sameAsJava(
            """
            byte a = 100;
            byte b = (byte) (a + a);
            short s = (short) 40000;
            float f = 0.1f + 0.2f;
            double d = 0.1f + 0.2f;
            long big = 1L << 40;
            float g = big;
            int back = (int) 3.9f;
            char c = (char) (b + 200);
            System.out.println(a + " " + b + " " + s + " " + f + " " + d + " " + g + " " + back + " " + (int) c);
            System.out.println(a / 3 + " " + a % 7 + " " + (s >> 2) + " " + (b >>> 1) + " " + (-a));
            System.out.println((byte) 'A' + " " + (short) 3e9 + " " + (byte) -129 + " " + (char) 65.7f);
            System.out.println(1 / 3f + " " + 2f / 0 + " " + -1f / 0 + " " + 0f / 0 + " " + 10 % 3.5f);
            System.out.println((long) 1e19f + " " + (int) Float.NaN);
            """.replace("Float.NaN", "(0f / 0)"),
        )
    }

    @Test
    fun compoundAndIncrementKeepTheType() {
        sameAsJava(
            """
            byte b = 120;
            b += 10;
            b++;
            short s = -32768;
            s--;
            s *= 2;
            float f = 1;
            f /= 3;
            f += 1.5;
            char c = 'a';
            c += 2;
            c++;
            System.out.println(b + " " + s + " " + f + " " + c);
            """,
        )
    }

    @Test
    fun wrapperBoxingIdentityAndEquals() {
        sameAsJava(
            """
            Integer a = 100;
            Integer b = 100;
            Integer c = 1000;
            Integer d = 1000;
            Long l1 = 127L;
            Long l2 = 127L;
            Long l3 = 128L;
            Long l4 = 128L;
            Double x = 1.0;
            Double y = 1.0;
            Character c1 = 'a';
            Character c2 = 'a';
            Boolean t1 = true;
            Boolean t2 = true;
            System.out.println((a == b) + " " + (c == d) + " " + c.equals(d) + " " + (c == 1000) + " " + (c <= d));
            System.out.println((l1 == l2) + " " + (l3 == l4) + " " + l3.equals(l4) + " " + l3.equals(128) + " " + l3.equals(128L));
            System.out.println((x == y) + " " + x.equals(y) + " " + (c1 == c2) + " " + (t1 == t2));
            Integer sum = a + c;
            sum++;
            sum += 5;
            Integer none = null;
            System.out.println(sum + " " + (none == null) + " " + (a != null) + " " + (a + 1) + " " + (a * 2.5));
            int unboxed = c;
            double widened = a;
            long total = c;
            System.out.println(unboxed + " " + widened + " " + total);
            """,
        )
    }

    @Test
    fun wrapperMethodsAndConstants() {
        sameAsJava(
            """
            System.out.println(Integer.MAX_VALUE + " " + Integer.MIN_VALUE + " " + (Integer.MAX_VALUE + 1));
            System.out.println(Long.MAX_VALUE + " " + Long.MIN_VALUE + " " + Double.MAX_VALUE + " " + Double.MIN_VALUE);
            System.out.println(Byte.MAX_VALUE + " " + Byte.MIN_VALUE + " " + Short.MAX_VALUE + " " + Short.MIN_VALUE);
            System.out.println((int) Character.MAX_VALUE + " " + (int) Character.MIN_VALUE);
            System.out.println(Integer.parseInt("-42") + Integer.parseInt("+7") + " " + Long.parseLong("9000000000") + " " + Double.parseDouble(" 2.5e1 "));
            System.out.println(Integer.valueOf(5) + " " + Integer.valueOf("12") + " " + Long.valueOf(3) + " " + Double.valueOf(2) + " " + Boolean.valueOf("TRUE") + " " + Boolean.valueOf("yes"));
            System.out.println(Integer.toString(255) + Long.toString(7) + Double.toString(1) + Boolean.toString(false) + Character.toString('z'));
            Integer boxed = 77;
            Double dd = 2.75;
            System.out.println(boxed.intValue() + " " + boxed.doubleValue() + " " + dd.intValue() + " " + dd.doubleValue() + " " + boxed.toString().length());
            System.out.println(Character.valueOf('q') + " " + Integer.valueOf(127).equals(127) + " " + Integer.valueOf(127).equals(127L));
            """,
        )
    }

    @Test
    fun mathMethodsAndTheirReturnTypes() {
        sameAsJava(
            """
            System.out.println(Math.max(3, 7L) + " " + Math.min(2.5f, 3) + " " + Math.max(-0.0, 0.0) + " " + Math.abs(-7) + " " + Math.abs(-7.5f) + " " + Math.abs(Integer.MIN_VALUE));
            System.out.println(Math.pow(2, 0.5) + " " + Math.pow(10, -2) + " " + Math.sqrt(2) + " " + Math.sqrt(-1) + " " + Math.sqrt(16));
            System.out.println(Math.round(2.5) + " " + Math.round(-2.5) + " " + Math.round(2.4f) + " " + Math.round(7) + " " + Math.round(1e30) + " " + Math.round(0.49999999999999994));
            System.out.println(Math.floor(-1.1) + " " + Math.ceil(-0.5) + " " + Math.floor(7) + " " + Math.ceil(3.0000001));
            int r = Math.round(3.6f);
            long q = Math.round(3.6);
            double h = Math.max(1, 2);
            System.out.println(r + " " + q + " " + h + " " + (Math.max(1, 2) / 2));
            Integer big = 9;
            System.out.println(Math.max(big, 4) + " " + Math.pow(big, 2));
            """,
        )
    }

    @Test
    fun stringMethods() {
        sameAsJava(
            """
            String s = "hello";
            String e = "";
            System.out.println(s.length() + " " + e.length() + " " + s.charAt(1) + " " + (int) s.charAt(4) + " " + s.isEmpty() + " " + e.isEmpty());
            System.out.println(s.equals("hello") + " " + s.equals("Hello") + " " + s.equals(null) + " " + s.equals(5) + " " + "a".equals("a" + ""));
            String made = new String("x").equals("x") ? "yes" : "no";
            System.out.println(String.valueOf(5) + String.valueOf(2.5) + String.valueOf('c') + String.valueOf(true) + String.valueOf(7L) + String.valueOf(1.5f) + String.valueOf(s));
            System.out.println(s.charAt(0) + s.charAt(1) + " " + (char) (s.charAt(0) + 1) + " " + "abc".length() * 2);
            String joined = String.valueOf(1) + 2;
            System.out.println(joined + (joined == "12") + joined.equals("12"));
            """.replace("new String(\"x\")", "\"x\""),
        )
    }

    @Test
    fun switchOnSmallTypesAndWrappers() {
        sameAsJava(
            """
            byte b = 2;
            Integer boxed = 3;
            Character ch = 'b';
            switch (b) { case 1: System.out.println("one"); break; case 2: System.out.println("two"); default: System.out.println("fall"); }
            switch (boxed) { case 3: System.out.println("three"); break; default: System.out.println("other"); }
            switch (ch) { case 'a': System.out.println("A"); break; case 'b': System.out.println("B"); break; }
            """,
        )
    }

    // ---- Exceptions ----

    @Test
    fun exceptionsMatchTheJdk() {
        for (body in listOf(
            "int n = Integer.parseInt(\"abc\");",
            "int n = Integer.parseInt(\"\");",
            "int n = Integer.parseInt(\" 5\");",
            "int n = Integer.parseInt(\"99999999999\");",
            "String s = null;\nint n = Integer.parseInt(s);",
            "long n = Long.parseLong(\"1.5\");",
            "double d = Double.parseDouble(\"abc\");",
            "double d = Double.parseDouble(\"\");",
            "char c = \"abc\".charAt(3);",
            "String s = \"abc\";\nchar c = s.charAt(-1);",
            "Integer boxed = null;\nint n = boxed;",
            "Integer boxed = null;\nint n = boxed + 1;",
            "Double boxed = null;\ndouble n = boxed * 2;",
            "Boolean flag = null;\nif (flag) { System.out.println(1); }",
            "Integer count = null;\ncount++;",
            "String s = null;\nint n = s.length();",
        )) {
            val source = wrap(body)
            val real = DifferentialRunner.run(source)
            val ours = run(body)
            val outcome = ours.outcome as? Outcome.Uncaught
            assertEquals(body, real.exceptionType, outcome?.typeName)
            // Messages of NullPointerException are the interpreter's own (INTERPRETER_SPEC section 7).
            if (real.exceptionType != "NullPointerException") assertEquals(body, real.exceptionMessage, outcome?.message)
        }
    }

    @Test
    fun aFailingCallEndsInAThrowStepOnItsOwnLine() {
        val trace = run("int n = Integer.parseInt(\"abc\");\nSystem.out.println(n);")
        val last = trace.steps.last()
        assertTrue(last.event is Event.Unwind)
        val thrown = trace.steps[trace.steps.size - 2]
        assertEquals(3, thrown.line)
        val event = thrown.event as Event.Throw
        assertEquals("NumberFormatException", event.typeName)
        assertEquals("For input string: \"abc\"", event.message)
        assertEquals("Integer.parseInt(\"abc\") is not allowed. Java throws NumberFormatException.", thrown.narration)
    }

    @Test
    fun unboxingNullNamesTheVariable() {
        val trace = run("Integer count = null;\nint n = count + 1;")
        val thrown = trace.steps[trace.steps.size - 2]
        assertEquals("count is null, so it has no int value. Java throws NullPointerException.", thrown.narration)
        assertEquals("NullPointerException", (trace.outcome as Outcome.Uncaught).typeName)
        assertEquals("Cannot call intValue() because count is null.", (trace.outcome as Outcome.Uncaught).message)
    }

    // ---- What the trace shows ----

    @Test
    fun aWrapperIsOneBoxOnTheHeapWithAPrimitiveInside() {
        val trace = run("Integer a = 127;\nInteger b = 127;\nInteger c = 128;\nInteger d = 128;")
        val end = trace.steps.last()
        val vars = end.frames.single().scopes.flatMap { it.variables }.associate { it.name to it }
        assertEquals("Integer", vars.getValue("a").typeName)
        // 127 is cached: a and b are the same object. 128 is not: c and d are two.
        assertEquals(vars.getValue("a").value, vars.getValue("b").value)
        assertNotEquals(vars.getValue("c").value, vars.getValue("d").value)
        val box = end.heap[(vars.getValue("c").value as Value.Ref).id] as BoxObj
        assertEquals("Integer", box.typeName)
        assertEquals(Value.Prim("int", "128"), box.value)
        assertEquals(3, end.heap.size)
    }

    @Test
    fun primitivesKeepTheirOwnTypeNames() {
        val trace = run("byte b = 5;\nshort s = 6;\nfloat f = 1.5f;\nchar c = 'x';")
        val vars = trace.steps.last().frames.single().scopes.flatMap { it.variables }.associate { it.name to it }
        assertEquals(Value.Prim("byte", "5"), vars.getValue("b").value)
        assertEquals(Value.Prim("short", "6"), vars.getValue("s").value)
        assertEquals(Value.Prim("float", "1.5"), vars.getValue("f").value)
        assertEquals("float", vars.getValue("f").typeName)
        assertTrue(trace.steps.last().heap.isEmpty())
    }

    @Test
    fun narrationFillsInLibraryCalls() {
        val trace = run("int a = 3;\nint b = 7;\nint m = Math.max(a, b);\nint len = \"hello\".length();\nSystem.out.println(Math.sqrt(16));")
        val narration = trace.steps.map { it.narration }
        assertEquals("Math.max(a, b) is 7. New variable m holds 7.", narration[3])
        assertEquals("\"hello\".length() is 5. New variable len holds 5.", narration[4])
        assertEquals("Math.sqrt(16) is 4.0. Print \"4.0\" and end the line.", narration[5])
    }

    @Test
    fun aCallThatOnlyReadsEmitsNoStepOfItsOwn() {
        val trace = run("String s = \"hey\";\nint n = s.length() + Math.abs(-3);")
        assertEquals(4, trace.steps.size)
    }

    // ---- Compile-time ----

    private fun one(body: String) = check(body).single()

    @Test
    fun conversionsThatLoseInformationAreErrors() {
        assertEquals("E002", one("int x = 5;\nbyte b = x;").code)
        assertEquals("E002", one("float f = 1.5;").code)
        assertEquals("E002", one("short s = 40000;").code)
        assertEquals("E002", one("long l = 5;\nint i = l;").code)
        assertEquals("E003", one("Long l = 5;").code)
        assertEquals("E003", one("Double d = 1;").code)
        assertEquals("E003", one("Integer i = 5L;").code)
        assertEquals("E003", one("Integer i = \"5\";").code)
        assertTrue(check("byte b = 100;\nshort s = 30000;\nchar c = 65;\nfloat f = 3;\nfloat g = 'a';\nDouble d = 1.0;\nCharacter ch = 'a';\nCharacter ch2 = 65;").isEmpty())
    }

    @Test
    fun methodErrorsNameTheProblem() {
        val noSuchVersion = one("int n = Math.max(1);")
        assertEquals("E009", noSuchVersion.code)
        assertTrue(noSuchVersion.message, noSuchVersion.message.contains("max"))
        assertEquals(DiagnosticKind.COMPILE, one("int n = Math.sqrt(\"x\");").kind)
        assertEquals(DiagnosticKind.COMPILE, one("int n = Integer.parseInt(5);").kind)
        val typo = one("int n = Math.maxx(1, 2);")
        assertEquals("E018", typo.code)
        assertEquals("Did you mean max?", typo.hint)
        assertEquals("E018", one("String s = \"a\";\nint n = s.lenght();").code)
        assertEquals("E018", one("int x = 5;\nint n = x.length();").code)
        // `int n = Math.sqrt(2);` is a lossy conversion: double to int.
        assertEquals("E002", one("int n = Math.sqrt(2);").code)
        assertEquals("E002", one("int n = Math.round(2.5);").code)
    }

    @Test
    fun realMembersTheInterpreterLacksAreUnsupportedNotMistakes() {
        for ((body, feature) in listOf(
            "double d = Math.cbrt(8);" to "Math.cbrt()",
            "double p = Math.PI;" to "Math.PI",
            "int n = Integer.bitCount(5);" to "Integer.bitCount()",
            "Integer i = 5;\nlong l = i.longValue();" to "Integer.longValue()",
            "String s = \"a\";\nString t = s.strip();" to "String.strip()",
            "float f = Float.parseFloat(\"1\");" to "class Float",
        )) {
            val d = one(body)
            assertEquals(body, DiagnosticKind.UNSUPPORTED, d.kind)
            assertEquals(body, feature, d.feature)
        }
    }

    @Test
    fun wrapperOperatorsFollowJava() {
        assertTrue(check("Integer a = 5;\nLong b = 5L;\nboolean same = a == b;").isNotEmpty())
        assertTrue(check("Integer a = 5;\nboolean ok = a == 5;\nboolean also = a < 6;\nBoolean t = true;\nboolean n = !t && t;").isEmpty())
        assertTrue(check("Integer a = 5;\na += 1.5;").isNotEmpty())
    }
}
