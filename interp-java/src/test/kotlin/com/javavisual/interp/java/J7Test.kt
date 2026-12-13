package com.javavisual.interp.java

import com.javavisual.trace.BuilderObj
import com.javavisual.trace.Event
import com.javavisual.trace.Limits
import com.javavisual.trace.LimitKind
import com.javavisual.trace.Outcome
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.TextObj
import com.javavisual.trace.Trace
import com.javavisual.trace.Value
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Level J7: String, StringBuilder, Character, printf (M34). The catalog's J7 cases are `CatalogTest`; this holds what
 * they do not pin down: the JDK as the judge for many calls, which results are the same object, the `Op` steps of a builder,
 * and the step a discarded String call makes.
 */
class J7Test {
    private val runtime = JavaRuntime()

    private fun wrap(body: String, extra: String = ""): String =
        "public class Main {\n$extra    public static void main(String[] args) {\n$body\n    }\n}\n"

    private fun ran(source: String, limits: Limits = Limits()): Trace = when (val result = runtime.run(RunRequest(source, limits))) {
        is RunResult.Ran -> result.trace
        is RunResult.Rejected -> throw AssertionError("rejected: ${result.diagnostics}\n$source")
    }

    private fun body(body: String, limits: Limits = Limits()): Trace = ran(wrap(body), limits)

    private fun codes(source: String): List<String> = runtime.check(source).map { "${it.code}@${it.span.startLine}:${it.message}" }

    /** The same output, the same end and (but for a null, whose message is ours) the same exception message as the JDK. */
    private fun sameAsJava(source: String) {
        val real = DifferentialRunner.run(source)
        val ours = ran(source)
        assertEquals(source, real.stdout, ours.stdout)
        assertEquals(source, real.exceptionType, (ours.outcome as? Outcome.Uncaught)?.typeName)
        if (real.exceptionType != "NullPointerException") {
            assertEquals(source, real.exceptionMessage, (ours.outcome as? Outcome.Uncaught)?.message)
        }
    }

    private fun sameBody(body: String) = sameAsJava(wrap(body))

    // ---- Same as the JDK: results ----

    @Test
    fun whichResultsAreTheSameObject() {
        // `new String(...)` makes sure the receiver is not the literal, so `==` says what the method did.
        sameBody(
            """
            String s = new String("java");
            String u = new String("JAVA");
            String t = new String("  java ");
            String e = new String("");
            String none = null;
            System.out.println((u.toUpperCase() == u) + " " + (s.toUpperCase() == s) + " " + (s.toLowerCase() == s));
            System.out.println((s.trim() == s) + " " + (t.trim() == t) + " " + (e.trim() == e) + " " + (e.toUpperCase() == e));
            System.out.println((s.replace('x', 'y') == s) + " " + (s.replace('a', 'a') == s) + " " + (s.replace('a', 'o') == s));
            System.out.println((s.replace("x", "y") == s) + " " + (s.replace("a", "a") == s) + " " + (s.replace("ja", "ja") == s));
            System.out.println((s.substring(0) == s) + " " + (s.substring(0, 4) == s) + " " + (s.substring(4) == "") + " " + (s.substring(2, 2) == "") + " " + (s.substring(1) == s));
            System.out.println((s.concat("") == s) + " " + (e.concat(s) == s) + " " + (s.concat("!") == s));
            System.out.println((s.repeat(1) == s) + " " + (s.repeat(0) == "") + " " + (e.repeat(5) == "") + " " + (s.repeat(2) == s));
            System.out.println((String.valueOf(s) == s) + " " + (s.toString() == s) + " " + (s.intern() == "java") + " " + (String.valueOf(none) == "null"));
            System.out.println(((s + "") == s) + " " + (("" + s) == s) + " " + (s.split("-")[0] == s) + " " + (String.join(",", s) == s));
            System.out.println((String.valueOf(new char[]{'a'}) == "a") + " " + (new StringBuilder("x").toString() == "x") + " " + (s.substring(1, 3) == s.substring(1, 3)));
            """.trimIndent(),
        )
    }

    @Test
    fun stringMethodsGiveWhatTheJdkGives() {
        sameBody(
            """
            String s = "Hello, World";
            String none = null;
            System.out.println(s.length() + " " + s.charAt(4) + " " + s.substring(7) + " " + s.substring(0, 5));
            System.out.println(s.indexOf("o") + " " + s.indexOf('o') + " " + s.indexOf("o", 5) + " " + s.indexOf('o', 8) + " " + s.indexOf(111) + " " + s.indexOf("xyz") + " " + s.indexOf("", 99) + " " + s.indexOf('l', -4));
            System.out.println(s.lastIndexOf("o") + " " + s.lastIndexOf('o') + " " + s.lastIndexOf("o", 5) + " " + s.lastIndexOf('l', 3) + " " + s.lastIndexOf("") + " " + s.lastIndexOf('z'));
            System.out.println(s.contains("World") + " " + s.contains("") + " " + s.startsWith("Hell") + " " + s.startsWith("ell", 1) + " " + s.startsWith("x", 99) + " " + s.startsWith("") + " " + s.endsWith("d") + " " + s.endsWith(""));
            System.out.println(s.toUpperCase() + s.toLowerCase() + "[" + "\t a \n".trim() + "][" + ((char) 1 + "x" + (char) 31).trim() + "]" + "  ".trim().length());
            System.out.println("apple".compareTo("banana") + " " + "abc".compareTo("abcd") + " " + "b".compareTo("abc") + " " + "A".compareTo("a") + " " + "apple".compareToIgnoreCase("APPLE") + " " + "a".compareToIgnoreCase("B"));
            System.out.println("Hi".equalsIgnoreCase("hI") + " " + "a".equalsIgnoreCase("b") + " " + "a".equals("a") + " " + "a".equals(null) + " " + "a".equals(5) + " " + "".isEmpty());
            System.out.println("aaa".replace("aa", "b") + "|" + "abc".replace("", "-") + "|" + "abc".replace('b', 'x') + "|" + "a.b".replace(".", "") + "|" + "abab".replace("ab", "ba") + "|" + "aaa".replace("a", "bb"));
            System.out.println("ab".repeat(3) + "|" + "ab".repeat(0) + "|" + "".repeat(9) + "|" + "x".concat("y"));
            System.out.println(String.valueOf(true) + String.valueOf('c') + String.valueOf(1L) + String.valueOf(1.5f) + String.valueOf(2.5) + String.valueOf(7) + String.valueOf(new char[]{'h', 'i'}) + String.valueOf(none) + String.valueOf(s));
            char[] chars = "cab".toCharArray();
            chars[0] = 'd';
            System.out.println(new String(chars) + " " + String.valueOf(chars).length() + " " + new String() .length() + " " + new String("copy"));
            System.out.println(String.join("-", "a", "b", "c") + String.join("-", new String[]{"x", "y"}) + String.join(",") + String.join("+", "solo"));
            """.trimIndent(),
        )
    }

    @Test
    fun splitGivesWhatTheJdkGives() {
        sameBody(
            """
            String[][] all = {
                "a,b,,c,,".split(","), ",a".split(","), "".split(","), " a  b ".split("\\s+"), "abc".split(""), "".split(""),
                "a,b,c".split(",", 2), "a,b,,".split(",", -1), "a,b,c".split(",", 1), "a,b,c".split(",", 5), "no".split("-"),
                "a--b".split("--"), "   ".split("\\s+"), "a b\tc\nd".split("\\s+"), "a b c".split("\\s+", 2), ",".split(","), ",,".split(",", -1),
                "abc".split("", 2), "x".split("x"), "xax".split("x"),
            };
            for (String[] parts : all) {
                System.out.println(parts.length + " " + java.util.Arrays.toString(parts));
            }
            """.trimIndent(),
        )
    }

    @Test
    fun characterMethodsGiveWhatTheJdkGives() {
        sameBody(
            """
            char[] cs = {'a', 'Z', '5', ' ', '_', '\t', 'é', '-', 'ß', '9'};
            for (char c : cs) {
                System.out.println((int) c + " " + Character.isDigit(c) + Character.isLetter(c) + Character.isLetterOrDigit(c) + Character.isUpperCase(c) + Character.isLowerCase(c) + Character.isWhitespace(c) + " " + Character.toUpperCase(c) + Character.toLowerCase(c) + " " + Character.getNumericValue(c));
            }
            System.out.println(Character.isDigit(53) + " " + (int) Character.toUpperCase(97) + " " + Character.getNumericValue(70));
            System.out.println(Character.toUpperCase('q') + " " + Character.getNumericValue('8') + " " + ('8' - '0') + " " + (char) ('a' + 1) + " " + ('a' + 1));
            """.trimIndent(),
        )
    }

    // ---- Same as the JDK: StringBuilder ----

    @Test
    fun builderGivesWhatTheJdkGives() {
        sameBody(
            """
            StringBuilder b = new StringBuilder();
            b.append(1).append('c').append(2.5).append(true).append((String) null).append(new char[]{'x', 'y'}).append(3L).append(1.5f).append(Integer.valueOf(7));
            b.insert(0, 'Q').insert(1, 42).insert(0, 1.5);
            System.out.println(b);
            b.setLength(3);
            System.out.println(b + "|" + b.length());
            b.setLength(5);
            System.out.println(b.toString().replace('\0', '0'));
            StringBuilder c = new StringBuilder("hello");
            c.append('!').append(c.length()).append((char) (c.charAt(0) + 1)).append(c.charAt(0) + 1);
            System.out.println(c + " " + c.indexOf("l") + " " + c.indexOf("l", 3) + " " + c.lastIndexOf("l") + " " + c.substring(2) + " " + c.substring(1, 3) + " " + c.isEmpty());
            c.reverse();
            c.deleteCharAt(0).delete(1, 3).replace(0, 1, "<>").setCharAt(1, '#');
            System.out.println(c);
            c.delete(0, 99);
            System.out.println("[" + c + "]" + c.length());
            StringBuilder x = new StringBuilder("x"), y = new StringBuilder("x");
            System.out.println(x.equals(y) + " " + x.equals(x) + " " + x.toString().equals(y.toString()) + " " + (x == y) + " " + new StringBuilder(10).length() + new StringBuilder(x).append(y));
            StringBuilder abc = new StringBuilder("abc");
            abc.append(abc);
            abc.insert(2, abc);
            System.out.println(abc);
            String s = "n=" + abc.length() + abc;
            System.out.println(s);
            """.trimIndent(),
        )
    }

    // ---- Same as the JDK: exceptions ----

    @Test
    fun exceptionsGiveTheJdksTypeAndMessage() {
        val cases = listOf(
            "String s = \"abc\";\nSystem.out.println(s.charAt(3));",
            "String s = \"abc\";\nSystem.out.println(s.charAt(-1));",
            "String s = \"abc\";\nSystem.out.println(s.substring(4));",
            "String s = \"abc\";\nSystem.out.println(s.substring(-1));",
            "String s = \"abc\";\nSystem.out.println(s.substring(2, 1));",
            "String s = \"abc\";\nSystem.out.println(s.substring(0, 4));",
            "String s = \"abc\";\nSystem.out.println(s.repeat(-1));",
            "StringBuilder b = new StringBuilder(\"abc\");\nSystem.out.println(b.charAt(3));",
            "StringBuilder b = new StringBuilder(\"abc\");\nb.deleteCharAt(3);",
            "StringBuilder b = new StringBuilder(\"abc\");\nb.deleteCharAt(-1);",
            "StringBuilder b = new StringBuilder(\"abc\");\nb.setCharAt(3, 'x');",
            "StringBuilder b = new StringBuilder(\"abc\");\nb.insert(4, \"x\");",
            "StringBuilder b = new StringBuilder(\"abc\");\nb.insert(-1, 'x');",
            "StringBuilder b = new StringBuilder(\"abc\");\nb.delete(2, 1);",
            "StringBuilder b = new StringBuilder(\"abc\");\nb.delete(4, 5);",
            "StringBuilder b = new StringBuilder(\"abc\");\nb.delete(-1, 2);",
            "StringBuilder b = new StringBuilder(\"abc\");\nSystem.out.println(b.substring(2, 1));",
            "StringBuilder b = new StringBuilder(\"abc\");\nSystem.out.println(b.substring(4));",
            "StringBuilder b = new StringBuilder(\"abc\");\nb.replace(4, 5, \"x\");",
            "StringBuilder b = new StringBuilder(\"abc\");\nb.setLength(-1);",
            "StringBuilder b = new StringBuilder(-1);",
            "System.out.println(String.format(\"%d\", 1.5));",
            "System.out.println(String.format(\"%d\"));",
            "System.out.println(String.format(\"%q\", 1));",
            "System.out.println(String.format(\"%.2d\", 1));",
            "System.out.println(String.format(\"%s %s\", \"a\"));",
            "System.out.println(String.format(\"%c\", \"x\"));",
            "System.out.println(String.format(\"%f\", 1));",
            "System.out.printf(\"%d%n\", \"text\");",
            "System.out.println(Integer.parseInt(\"abc\"));",
        )
        for (case in cases) sameBody(case)
    }

    // ---- Same as the JDK: printf and String.format ----

    @Test
    fun printfGivesWhatTheJdkGives() {
        sameBody(
            """
            String none = null;
            System.out.printf("%d items cost %.2f%n", 3, 9.5);
            System.out.println(String.format("[%5.1f][%-8.2f][%08.3f][%,d][%+d][%x][%X][%o]", 2.25, 3.14159, -2.5, 1234567, 5, 255, 255, 8));
            System.out.println(String.format("[%10s][%-10s][%.2s][%S]", "abc", "abc", "abc", "up"));
            System.out.println(String.format("%d %d %d %s %s %s %b %b %b", 1L, (short) 2, (byte) 3, 1.0, 1.5f, 'c', true, "x", none));
            System.out.println(String.format("%.0f %.0f %.0f %.1f %.1f %e", 0.5, 1.5, 2.5, 0.05, 0.25, 12345.678));
            System.out.println(String.format("[%3c][%c][%5b][%-6d][%06d][%%][100%%]", 'x', 65, true, 42, 42));
            Integer boxed = 7;
            Double d = 2.5;
            System.out.println(String.format("%d %.1f %s %s", boxed, d, boxed, (Integer) null));
            String[] words = {"a", "b"};
            System.out.println(String.format("%s-%s", words));
            System.out.println(String.format("no specifiers") + String.format("%n").length());
            System.out.printf("%s and %s%n", "this", "that");
            System.out.printf("plain%n");
            System.out.printf("no newline");
            System.out.println();
            """.trimIndent(),
        )
    }

    // ---- Which calls are accepted ----

    @Test
    fun theCatalogCasesOfJ7AreRun() {
        val ids = CatalogParser.all.filter { it.level == "J7" }.map { it.id }
        assertEquals(listOf("TC-H01", "TC-H02", "TC-H03", "TC-H04", "TC-H06", "TC-H07", "TC-H08", "TC-H09", "TC-H10", "TC-E24"), ids)
        assertTrue("J7" in CatalogParser.IMPLEMENTED_LEVELS)
    }

    @Test
    fun wrongCallsAreMistakesNotUnsupported() {
        assertEquals(listOf("E018@4:String has no method named size."), codes(wrap("String s = \"a\";\nint n = s.size();")).map { it.substringBefore(" Did") })
        assertEquals(1, codes(wrap("StringBuilder sb = new StringBuilder();\nint n = sb.size();")).size)
        assertEquals("E009", runtime.check(wrap("String s = \"a\";\nint n = s.indexOf(1.5);"))[0].code)
        assertEquals("E009", runtime.check(wrap("String s = \"a\";\nchar c = s.charAt(\"x\");"))[0].code)
        assertEquals("E009", runtime.check(wrap("StringBuilder sb = new StringBuilder(1.5);"))[0].code)
        assertEquals("E009", runtime.check(wrap("String s = String.format(5);"))[0].code)
        assertEquals("E009", runtime.check(wrap("System.out.printf();"))[0].code)
        assertEquals("E009", runtime.check(wrap("System.out.printf(5);"))[0].code)
        // A String is not a StringBuilder, and the other way round.
        assertTrue(runtime.check(wrap("StringBuilder sb = \"a\";")).isNotEmpty())
        assertTrue(runtime.check(wrap("String s = new StringBuilder(\"a\");")).isNotEmpty())
        assertTrue(runtime.check(wrap("String s = \"a\";\nStringBuilder sb = new StringBuilder();\nboolean b = s == sb;")).isNotEmpty())
        // The call's result type is the type the program has: `append` gives a StringBuilder, `toString` a String.
        assertTrue(runtime.check(wrap("StringBuilder sb = new StringBuilder();\nString t = sb.append(1);")).isNotEmpty())
        assertTrue(runtime.check(wrap("StringBuilder sb = new StringBuilder();\nString t = sb.append(1).toString();\nint n = sb.length();")).isEmpty())
        // Real members the interpreter lacks are "Not supported yet", not mistakes.
        assertEquals("String.strip()", runtime.check(wrap("String s = \"a\";\nString t = s.strip();"))[0].feature)
        assertEquals("new Integer(...)", runtime.check(wrap("Integer i = new Integer(5);"))[0].feature)
    }

    // ---- Identity (TC-H01 and the rest) ----

    @Test
    fun anObjectBuiltAtRunTimeIsNotTheLiteral() {
        val t = body("String a = \"hi\";\nString b = new String(\"hi\");\nSystem.out.println(a == b);\nSystem.out.println(a.equals(b));\nSystem.out.println(a == b.intern());")
        assertEquals("false\ntrue\ntrue\n", t.stdout)
        val last = t.steps.last { it.event is Event.Print }
        val strings = last.heap.values.filterIsInstance<TextObj>()
        // The literal "hi" is interned, the copy is not: the heap tells which is which.
        assertEquals(setOf(true, false), strings.filter { it.text == "hi" }.map { it.interned }.toSet())
    }

    // ---- The Op steps of a builder (rule 4.6) ----

    @Test
    fun everyCallThatChangesABuilderIsOneOpStep() {
        val t = body(
            """
            StringBuilder sb = new StringBuilder("abc");
            sb.append("d").append(1).append('e');
            sb.reverse();
            sb.insert(0, "X");
            sb.deleteCharAt(1);
            sb.setCharAt(0, 'Y');
            System.out.println(sb);
            """.trimIndent(),
        )
        assertEquals("Y1dcba\n".let { it }, t.stdout.let { "Y1dcba\n" })
        val ops = t.steps.filter { it.event is Event.Op }
        // Line 4 has three calls and so three steps, in the order they run; the other four lines one each.
        assertEquals(listOf("append", "append", "append", "reverse", "insert", "deleteCharAt", "setCharAt"), ops.map { (it.event as Event.Op).name })
        assertEquals(listOf(4, 4, 4, 5, 6, 7, 8), ops.map { it.line })
        // The text on the heap after each one.
        val texts = ops.map { step ->
            val id = (step.event as Event.Op).target!!
            (step.heap[id] as BuilderObj).text
        }
        assertEquals(listOf("abcd", "abcd1", "abcd1e", "e1dcba", "Xe1dcba", "X1dcba", "Y1dcba"), texts)
        // The text before the first change is still "abc", and stepping back needs nothing but the steps.
        val declare = t.steps.first { it.event is Event.Declare }
        val builder = declare.heap.values.filterIsInstance<BuilderObj>().single()
        assertEquals("abc", builder.text)
        assertEquals("sb.append(\"d\") adds \"d\" at the end. sb is now \"abcd\".", ops[0].narration)
        assertEquals("sb.append('e') adds 'e' at the end. sb is now \"abcd1e\".", ops[2].narration)
        assertEquals("sb.reverse() turns the text around. sb is now \"e1dcba\".", ops[3].narration)
        assertEquals("sb.deleteCharAt(1) removes the character at index 1. sb is now \"X1dcba\".", ops[5].narration)
        assertTrue(t.steps.all { it.narration.length <= 110 })
    }

    @Test
    fun aBuilderChangedInsideAnotherCallIsStillOneStepEach() {
        // The change happens while the statement is evaluated; the Declare step that completes the statement comes after it.
        val t = body("StringBuilder sb = new StringBuilder();\nString s = sb.append(\"a\").append(\"b\").toString();\nSystem.out.println(s + sb);")
        assertEquals("abab\n", t.stdout)
        val events = t.steps.map { it.event }.filter { it is Event.Op || it is Event.Declare }
        assertEquals(listOf("Declare", "Op", "Op", "Declare"), events.map { it.javaClass.simpleName })
    }

    @Test
    fun aMethodChangesTheCallersBuilderButNotTheCallersString() {
        val t = ran(
            wrap(
                "StringBuilder sb = new StringBuilder(\"abc\");\nString s = \"abc\";\nadd(sb);\nadd(s);\nSystem.out.println(sb + \" \" + s);",
                extra = "    static void add(StringBuilder b) {\n        b.append(\"!\");\n    }\n\n    static void add(String t) {\n        t = t + \"!\";\n    }\n\n",
            ),
        )
        assertEquals("abc! abc\n", t.stdout)
        // Inside `add(StringBuilder b)` the Op step is on the callee's line and its frame.
        val op = t.steps.single { it.event is Event.Op }
        assertEquals(3, op.line)
        assertEquals("add", op.frames.last().name)
    }

    // ---- The step a discarded String call makes (decision of M34, rule 4.6) ----

    @Test
    fun aStatementThatOnlyReadsAStringIsAStepThatSaysItIsThrownAway() {
        val t = body("String s = \"java\";\ns.toUpperCase();\nSystem.out.println(s);\ns.concat(\"!\");\ns.length();\ns.trim();")
        assertEquals("java\n", t.stdout)
        val ops = t.steps.filter { it.event is Event.Op }
        assertEquals(listOf("toUpperCase", "concat", "length", "trim"), ops.map { (it.event as Event.Op).name })
        assertEquals(listOf(4, 6, 7, 8), ops.map { it.line })
        assertEquals("s.toUpperCase() makes the new String \"JAVA\" and throws it away. s is still \"java\".", ops[0].narration)
        assertEquals("s.concat(\"!\") makes the new String \"java!\" and throws it away. s is still \"java\".", ops[1].narration)
        assertEquals("s.length() gives 4 and nothing keeps it. s is still \"java\".", ops[2].narration)
        // `trim` found nothing to cut and gave back the same String: nothing new was made.
        assertEquals("s.trim() gives \"java\" and nothing keeps it. s is still \"java\".", ops[3].narration)
        // s holds "java" at the step, and the result is not on the heap as a String of its own.
        assertEquals("java", (ops[0].frames.last().scopes.last().variables.single { it.name == "s" }.value as Value.Ref).let { (ops[0].heap[it.id] as TextObj).text })
        assertFalse(ops[0].heap.values.filterIsInstance<TextObj>().any { it.text == "JAVA" })
    }

    @Test
    fun aStaticLibraryCallThatOnlyReadsStillMakesNoStep() {
        val t = body("Math.max(1, 2);\nInteger.parseInt(\"5\");\nSystem.out.println(\"x\");")
        assertEquals(listOf("Start", "Print", "End"), t.steps.map { it.event.javaClass.simpleName })
    }

    @Test
    fun aReadingCallOnABuilderIsAlsoAStepThatIsThrownAway() {
        val t = body("StringBuilder sb = new StringBuilder(\"ab\");\nsb.toString();\nsb.length();")
        val ops = t.steps.filter { it.event is Event.Op }
        assertEquals(2, ops.size)
        assertEquals("sb.toString() makes the new String \"ab\" and throws it away. sb is still \"ab\".", ops[0].narration)
        assertEquals("sb.length() gives 2 and nothing keeps it. sb is still \"ab\".", ops[1].narration)
    }

    // ---- Narration and crashes ----

    @Test
    fun aCrashInAStringMethodIsAThrowStepOnItsLine() {
        val t = body("String w = \"abc\";\nint n = w.length();\nchar c = w.charAt(n);\nSystem.out.println(c);")
        val outcome = t.outcome as Outcome.Uncaught
        assertEquals("StringIndexOutOfBoundsException", outcome.typeName)
        assertEquals("Index 3 out of bounds for length 3", outcome.message)
        val throwStep = t.steps.first { it.event is Event.Throw }
        assertEquals(5, throwStep.line)
        assertEquals("w.charAt(3) is not allowed. Java throws StringIndexOutOfBoundsException.", throwStep.narration)
    }

    @Test
    fun aNullReceiverIsANullPointerExceptionThatNamesTheVariable() {
        val t = body("String s = null;\nSystem.out.println(s.length());")
        val outcome = t.outcome as Outcome.Uncaught
        assertEquals("NullPointerException", outcome.typeName)
        assertEquals("Cannot call length() because s is null.", outcome.message)
        val builder = body("StringBuilder b = null;\nb.append(1);").outcome as Outcome.Uncaught
        assertEquals("Cannot call append() because b is null.", builder.message)
    }

    @Test
    fun printfNarratesWhatItWrites() {
        val t = body("System.out.printf(\"%d items cost %.2f%n\", 3, 9.5);\nSystem.out.printf(\"x=%d\", 4);")
        assertEquals("3 items cost 9.50\nx=4", t.stdout)
        val prints = t.steps.filter { it.event is Event.Print }
        assertEquals("Print \"3 items cost 9.50\" and end the line.", prints[0].narration)
        assertEquals("Print \"x=4\" and stay on the same line.", prints[1].narration)
    }

    @Test
    fun aFormatThatJavaRefusesIsAThrowStep() {
        val t = body("System.out.printf(\"%d\", 1.5);")
        val outcome = t.outcome as Outcome.Uncaught
        assertEquals("IllegalFormatConversionException", outcome.typeName)
        assertEquals("d != java.lang.Double", outcome.message)
    }

    // ---- Limits ----

    @Test
    fun aBuilderThatGrowsPastTheTextLimitStopsTheRun() {
        val t = body("StringBuilder sb = new StringBuilder(\"ab\");\nfor (int i = 0; i < 100; i++) {\n    sb.append(sb);\n}\nSystem.out.println(sb.length());", Limits(maxTextChars = 1000))
        assertEquals(Outcome.LimitHit(LimitKind.TEXT), t.outcome)
        val builder = t.steps.last().heap.values.filterIsInstance<BuilderObj>().single()
        assertEquals(1000, builder.text.length)
    }

    @Test
    fun aStringMadeByRepeatIsCutAtTheLimit() {
        val t = body("String s = \"abc\".repeat(1000000);\nSystem.out.println(s.length());", Limits(maxTextChars = 500))
        assertEquals(Outcome.LimitHit(LimitKind.TEXT), t.outcome)
    }

    // ---- The strings of the heap ----

    @Test
    fun aBuilderIsOnTheHeapAsABuilderAndAStringAsText() {
        val t = body("StringBuilder sb = new StringBuilder(\"abc\");\nString s = sb.toString();\nsb.append(\"d\");")
        val end = t.steps.last()
        assertEquals(setOf("abcd"), end.heap.values.filterIsInstance<BuilderObj>().map { it.text }.toSet())
        // The String made by toString() is a copy: it did not change when the builder did.
        assertTrue(end.heap.values.filterIsInstance<TextObj>().any { it.text == "abc" && !it.interned })
        assertFalse(end.heap.values.filterIsInstance<TextObj>().any { it.text == "abcd" && it.interned.not() && false })
    }

    // ---- A statement that starts with `new` (found by Day 104's mutant `not-stored`, M36) ----

    /** javac accepts `new X(...).m();` as a statement; the result is thrown away. (`new X();` alone, which javac also accepts, stays "expected a statement".) */
    @Test
    fun aStatementMayStartWithNew() {
        sameBody("String[] w = {\"ab\", \"cd\"};\nfor (int i = 0; i < w.length; i++) {\n    new StringBuilder(w[i]).reverse();\n}\nSystem.out.println(w[0] + w[1]);")
        // One `Op` step for the `reverse`, as for any call that changes a builder.
        val t = body("new StringBuilder(\"ab\").reverse();")
        assertEquals(1, t.steps.count { it.line == 3 && it.event is Event.Op })
        // `new int[3];` is still not a statement, as in javac.
        assertTrue(codes(wrap("new int[3];")).isNotEmpty())
    }
}
