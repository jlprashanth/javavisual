package com.javavisual.interp.java

import com.javavisual.interp.java.feature.FeatureScanner
import com.javavisual.interp.java.feature.Features
import com.javavisual.interp.java.feature.JdkNames
import com.javavisual.interp.java.feature.Level
import com.javavisual.interp.java.lex.Lexer
import com.javavisual.trace.DiagnosticKind
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FeatureScannerTest {
    private val runtime = JavaRuntime()

    /** Names of every unsupported feature found in [source], in source order, without the cap of five. */
    private fun features(source: String): List<String> = FeatureScanner.findAll(Lexer(source).lex()).map { it.feature.name }

    private fun inMain(body: String): String =
        "public class Main {\n    public static void main(String[] args) {\n$body\n    }\n}\n"

    private fun assertFeatures(expected: Set<String>, source: String) = assertEquals(source, expected, features(source).toSet())

    // ---- The catalog ----

    @Test
    fun catalogUnsupportedCasesNameTheirFeature() {
        // TC-U13 needs the type of a variable: the checker names that one, the scan all others.
        val cases = CatalogParser.ofFile("UNSUPPORTED")
        assertEquals(15, cases.size)
        for (case in cases) {
            val diagnostics = runtime.check(case.source)
            assertTrue("${case.id}: at most five", diagnostics.size in 1..FeatureScanner.MAX_DIAGNOSTICS)
            for (d in diagnostics) {
                assertEquals("${case.id}: UNSUPPORTED wins over everything", DiagnosticKind.UNSUPPORTED, d.kind)
                assertEquals("U", d.code)
                assertEquals("Not supported yet: ${d.feature}.", d.message)
            }
            for (check in case.checks) {
                assertEquals("${case.id}: only diag checks", "diag", check.name)
                val match = Regex("""UNSUPPORTED "(.+)"""").matchEntire(check.expectation)
                assertNotNull("${case.id}: unreadable check ${check.raw}", match)
                val feature = match!!.groupValues[1]
                assertTrue("${case.id}: expected \"$feature\" in ${diagnostics.map { it.feature }}", diagnostics.any { it.feature == feature })
                // Each of these cases is about a feature that is never supported; those are listed first.
                assertEquals("${case.id}: listed first", feature, diagnostics[0].feature)
            }
        }
    }

    @Test
    fun programsOfTheImplementedLevelsUseNoUnsupportedFeature() {
        for (case in CatalogParser.ofFile("J1a") + CatalogParser.ofFile("J2") + CatalogParser.ofFile("J5") + CatalogParser.ofFile("J6")) {
            assertEquals("${case.id}", emptyList<String>(), features(case.source))
        }
    }

    /**
     * A program of a later level is rejected today only for features that arrive at or before
     * its own level. Otherwise the case could never pass once its level is built. One that is
     * not rejected at all must already run and print what the catalog recorded.
     */
    @Test
    fun laterLevelProgramsAreRejectedOnlyForFeaturesOfTheirLevelOrEarlier() {
        val later = CatalogParser.all.filter { it.level != "ALL" && Level.valueOf(it.level) !in Features.implementedLevels }
        // Every level of the catalog is implemented since M51, so nothing is left to check here (the loop stays for a level added later).
        assertEquals(emptyList<String>(), later.map { it.id })
        val ranAlready = ArrayList<String>()
        for (case in later) {
            val caseLevel = Level.valueOf(case.level)
            val found = FeatureScanner.findAll(Lexer(case.source).lex()).map { it.feature }
            for (feature in found) {
                val level = feature.level
                assertNotNull("${case.id}: \"${feature.name}\" is never supported, but this program is valid ${case.level}", level)
                assertTrue("${case.id}: \"${feature.name}\" arrives at $level, after ${case.level}", level!! <= caseLevel)
            }
            if (case.kind == "run" && found.isEmpty()) {
                // A case of a later level that needs nothing beyond today's levels (TC-X01) simply runs.
                val result = runtime.run(RunRequest(case.source))
                assertTrue("${case.id}: nothing reported for a ${case.level} program, and it does not run: $result", result is RunResult.Ran)
                assertEquals("${case.id}", case.stdout, (result as RunResult.Ran).trace.stdout)
                ranAlready.add(case.id)
            }
        }
        // J11b is implemented (M51): every level of the catalog is.
        assertEquals(emptyList<String>(), ranAlready)
    }

    // ---- The registry against the document ----

    @Test
    fun registryHasEveryNameOfTheSpecWithItsLevel() {
        val spec = File(System.getProperty("javavisual.interpreterSpec") ?: error("javavisual.interpreterSpec is not set")).readLines()
        val start = spec.indexOfFirst { it.startsWith("### 8.3") }
        val end = spec.withIndex().first { it.index > start && it.value.startsWith("## ") }.index
        val section = spec.subList(start, end)
        val byName = Features.rules.associateBy { it.name }
        var checked = 0

        // First table: | `name`, `name` | level |
        for (row in section.filter { Regex("""^\| .* \| J\d+[ab]? \|$""").matches(it) }) {
            val cells = row.trim('|').split("|").map { it.trim() }
            val level = Level.valueOf(cells[1])
            val names = Regex("`([^`]+)`").findAll(cells[0].replace(Regex("""\(named as .*\)"""), "")).map { it.groupValues[1] }
            for (name in names) {
                val rule = byName[name]
                assertNotNull("not-yet feature \"$name\" is missing from Features", rule)
                assertEquals("level of \"$name\"", level, rule!!.level)
                checked++
            }
        }
        // Second table: | `name` | detected by |
        val neverStart = section.indexOfFirst { it.startsWith("| Feature name | Detected by |") }
        for (row in section.drop(neverStart + 2).takeWhile { it.startsWith("|") }) {
            val name = Regex("^\\| `([^`]+)`").find(row)!!.groupValues[1]
            val rule = byName[name]
            assertNotNull("never-supported feature \"$name\" is missing from Features", rule)
            assertEquals("\"$name\" must have no level", null, rule!!.level)
            checked++
        }
        assertTrue("read both tables ($checked names)", checked > 60)

        // Names the document does not have. Each is recorded in docs/PROGRESS.md.
        val documented = section.joinToString("\n")
        val extra = Features.rules.map { it.name }.filter { "`$it`" !in documented }
        assertEquals(listOf("return", "TreeSet", "LinkedHashSet"), extra)
    }

    @Test
    fun everyFeatureAboveJ1bIsOnTheNotYetList() {
        assertEquals(setOf(Level.J1a, Level.J2, Level.J1b, Level.J5, Level.J6, Level.J7, Level.J8a, Level.J8b, Level.J9a, Level.J9b, Level.J10, Level.J11a, Level.J11b), Features.implementedLevels)
        val loopNames = listOf("while loop", "do-while loop", "for loop", "break", "continue", "labels")
        assertEquals(loopNames, Features.rules.filter { it.level == Level.J2 }.map { it.name })
        assertEquals(listOf("methods other than main", "static fields", "return"), Features.rules.filter { it.level == Level.J5 }.map { it.name })
        val doneNames = Features.rules.filter { it.level == Level.J2 || it.level == Level.J1b || it.level == Level.J5 || it.level == Level.J6 || it.level == Level.J7 || it.level == Level.J8a || it.level == Level.J8b || it.level == Level.J9a || it.level == Level.J9b || it.level == Level.J10 || it.level == Level.J11a || it.level == Level.J11b }.map { it.name }.toSet()
        assertEquals(
            Features.rules.filter { it.level != null && it.name !in doneNames }.map { it.name },
            Features.notYet.map { it.name },
        )
        assertTrue(Features.never.size >= 26)
        assertEquals(Features.rules.size, Features.rules.map { it.name }.toSet().size)
    }

    @Test
    fun jdkNameFilesAreBundled() {
        assertTrue("LocalDate" in JdkNames.classes)
        assertTrue("Scanner" in JdkNames.classes)
        assertFalse("Strng" in JdkNames.classes)
        assertTrue("String.codePointAt" in JdkNames.members)
        assertTrue("Map.Entry.getKey" in JdkNames.members)
        assertFalse("String.lenght" in JdkNames.members)
        // Every modelled class is a real JDK class with members.
        for (name in Features.MODELLED_CLASSES) {
            assertTrue(name, name in JdkNames.classes)
            assertTrue(name, JdkNames.members.any { it.startsWith("$name.") })
        }
    }

    // ---- Ordering and limits ----

    @Test
    fun neverSupportedComesFirstAndTheListStopsAtFive() {
        val source = inMain(
            """
            for (int i = 0; i < 3; i++) { }
            while (true) { break; }
            long t = System.currentTimeMillis();
            Object o = null;
            int[] a = new int[2];
            var x = 5;
            Scanner sc = new Scanner(System.in);
            System.exit(0);
            """.trimIndent(),
        )
        val diagnostics = runtime.check(source)
        assertEquals(
            listOf("the clock (System.currentTimeMillis, nanoTime)", "var (type inference for locals)", "Scanner (keyboard input)", "System.exit"),
            diagnostics.map { it.feature },
        )
        assertEquals(listOf(5, 8, 9, 10), diagnostics.map { it.span.startLine })
    }

    @Test
    fun eachFeatureIsReportedOnceAtItsFirstUse() {
        val source = inMain("Random a = null;\nRandom b = null;\nRandom c = null;")
        val diagnostics = runtime.check(source)
        assertEquals(listOf("random numbers (Math.random, Random)"), diagnostics.map { it.feature })
        assertEquals(3, diagnostics[0].span.startLine)
        assertEquals(1, diagnostics[0].span.startCol)
        assertEquals(7, diagnostics[0].span.endCol)
    }

    @Test
    fun unsupportedWinsOverASyntaxError() {
        val diagnostics = runtime.check(inMain("int x = 5\nRandom b = null;"))
        assertEquals(listOf("random numbers (Math.random, Random)"), diagnostics.map { it.feature })
    }

    // ---- Features of a later level ----

    /** Level J2 is built: its six names are off the list. The for-each loop and arrays (J6, M30) are off it too. */
    @Test
    fun loopsOfJ2AreNoLongerReported() {
        assertFeatures(emptySet(), inMain("while (x) { }"))
        assertFeatures(emptySet(), inMain("do { x++; } while (x < 3);"))
        assertFeatures(emptySet(), inMain("do x++; while (x < 3);"))
        assertFeatures(emptySet(), inMain("do { while (a) { } } while (x < 3);"))
        assertFeatures(emptySet(), inMain("for (int i = 0; i < 3; i++) { }"))
        assertFeatures(emptySet(), inMain("for (;;) { if (a) continue; break; }"))
        assertFeatures(emptySet(), inMain("outer:\nfor (;;) { break outer; }"))
        assertFeatures(emptySet(), inMain("for (int i = a ? 1 : 2; i < 3; i++) { }"))
        assertFeatures(emptySet(), inMain("while (a) { switch (n) { case 1: break; } break; }"))
        assertFeatures(emptySet(), inMain("switch (n) { case 1: p(); break; default: for (;;) { break; } }"))
        assertFeatures(emptySet(), inMain("for (int n : nums) { }\nint[] nums;"))
        assertFeatures(emptySet(), inMain("for (int n : a ? xs : ys) { }"))
    }

    @Test
    fun ternariesAndCaseLabelsAreNotLabels() {
        assertFeatures(emptySet(), inMain("int v = a ? b : c;\nint w = a ? b ? c : d : e;\nint z = a ? b : c ? d : e;"))
        assertFeatures(emptySet(), inMain("final int LIMIT = 1;\nswitch (n) { case LIMIT: x = a ? b : c; default: y = 1; }"))
    }

    @Test
    fun namesOfJ1bAreNoLongerReported() {
        assertFeatures(emptySet(), inMain("byte b = (byte) 200;"))
        assertFeatures(emptySet(), inMain("short s = 1;"))
        assertFeatures(emptySet(), inMain("float f = 1;"))
        assertFeatures(emptySet(), inMain("double d = 1.5f;"))
        assertFeatures(emptySet(), inMain("Integer a = 5;"))
        assertFeatures(emptySet(), inMain("int n = Integer.parseInt(\"5\");"))
        assertFeatures(emptySet(), inMain("int m = Math.max(1, 2);"))
        assertFeatures(emptySet(), inMain("int n = s.length() + s.charAt(0);"))
        assertFeatures(emptySet(), inMain("boolean b = \"a\".equals(s) || s.isEmpty();"))
        assertFeatures(emptySet(), inMain("String s = String.valueOf(5);"))
    }

    @Test
    fun methodsAndStaticFields() {
        // Level J5 (M24) runs them: the scanner no longer reports any of the three.
        val twoMethods = "public class Main {\n    static int square(int x) { return x * x; }\n    public static void main(String[] args) { }\n}\n"
        assertEquals(emptyList<String>(), features(twoMethods))
        assertEquals(emptyList<String>(), runtime.check(twoMethods).map { it.message })

        assertFeatures(emptySet(), "public class Main {\n    static int count = 0;\n    public static void main(String[] args) { }\n}\n")
        assertFeatures(emptySet(), inMain("return;"))
        assertFeatures(emptySet(), "public class Main {\n    public static void main(String args[]) { }\n}\n")
    }

    @Test
    fun arraysAndStrings() {
        assertFeatures(emptySet(), inMain("int[] a = {1, 2};"))
        assertFeatures(emptySet(), inMain("int[] a = new int[3];"))
        assertFeatures(emptySet(), inMain("System.out.println(Arrays.toString(a));"))
        assertFeatures(emptySet(), inMain("System.out.println(args[0]);"))
        // J7 (M34) is built: strings, StringBuilder, printf and Character are accepted.
        assertFeatures(emptySet(), inMain("StringBuilder sb = new StringBuilder();"))
        assertFeatures(emptySet(), inMain("System.out.printf(\"%d\", 1);"))
        assertFeatures(emptySet(), inMain("String s = String.format(\"%d\", 1);"))
        assertFeatures(emptySet(), inMain("String t = s.substring(1).toUpperCase();"))
        assertFeatures(emptySet(), inMain("boolean d = Character.isDigit(c);"))
        assertFeatures(emptySet(), inMain("String s = String.join(\",\", a, b);"))
    }

    @Test
    fun classesAndObjects() {
        // J8a (M37) is built: classes, objects, fields, constructors, `this`, `Object` and `instanceof` are accepted.
        assertFeatures(emptySet(), inMain("Counter c = new Counter();"))
        assertFeatures(emptySet(), inMain("") + "class Counter {\n}\n")
        assertFeatures(emptySet(), "public class Main {\n    int count;\n    public static void main(String[] args) { }\n}\n")
        assertFeatures(emptySet(), "public class Main {\n    Main() { }\n    public static void main(String[] args) { }\n}\n")
        assertFeatures(emptySet(), inMain("Object o = null;"))
        assertFeatures(emptySet(), inMain("boolean b = o instanceof Counter;") + "class Counter { }\n")
        assertFeatures(emptySet(), inMain("") + "class Counter {\n    void add() { this.n++; }\n}\n")
    }

    @Test
    fun inheritanceAndInterfaces() {
        val base = inMain("")
        // J8b (M38) accepts all of these: the features are found, and no longer reported.
        assertFeatures(emptySet(), base + "class A { }\nclass B extends A { }\n")
        assertFeatures(emptySet(), base + "abstract class A { }\n")
        assertFeatures(emptySet(), base + "interface Shape { }\n")
        assertFeatures(emptySet(), base + "class A implements Runner { }\n")
        assertFeatures(emptySet(), base + "class B extends A {\n    void go() { super.go(); }\n}\n")
    }

    @Test
    fun collectionsAndGenerics() {
        // J9a (M43) accepts lists, queues, sets and maps with their type arguments: found, and no longer reported.
        assertFeatures(emptySet(), inMain("List<Integer> list = new ArrayList<>();").replace("Integer", "String"))
        assertFeatures(emptySet(), inMain("Map<String, List<Integer>> m = new HashMap<>();"))
        // J9b (M44) accepts the ordered collections, `PriorityQueue`, `Comparable` and `Comparator`.
        assertFeatures(emptySet(), inMain("TreeMap<String, String> m = new TreeMap<>();"))
        assertFeatures(emptySet(), inMain("LinkedHashMap m;"))
        assertFeatures(emptySet(), inMain("PriorityQueue q;"))
        assertFeatures(emptySet(), inMain("TreeSet s;"))
        assertFeatures(emptySet(), inMain("LinkedHashSet s;"))
        assertFeatures(emptySet(), inMain("Comparator c;"))
        // J11b (M51) accepts `Optional`, and streams below.
        assertFeatures(emptySet(), inMain("Optional<String> o;"))
    }

    @Test
    fun comparisonsAreNotGenerics() {
        assertFeatures(emptySet(), inMain("boolean b = i < n && n > 3;\nboolean c = a < b == c > d;\nint s = x < y >> 1 ? 1 : 2;"))
        assertFeatures(emptySet(), inMain("check(MIN < x, y > MAX);\ncheck(a < b, c > d);\nboolean e = A < B;"))
    }

    @Test
    fun exceptions() {
        // J10 is implemented (M48): try, catch, finally, throw and throws are no longer reported.
        assertFeatures(emptySet(), inMain("try { } catch (Exception e) { } finally { }"))
        assertFeatures(emptySet(), inMain("throw new IllegalStateException(\"x\");"))
        assertFeatures(
            emptySet(),
            "public class Main {\n    public static void main(String[] args) throws Exception { }\n}\n",
        )
        // try-with-resources is never supported.
        assertFeatures(setOf("try-with-resources", "var (type inference for locals)"), inMain("try (var r = 5) { } catch (Exception e) { }"))
    }

    @Test
    fun lambdasAndStreams() {
        // Lambdas, method references and anonymous classes run since M50 (J11a).
        assertFeatures(emptySet(), inMain("Runnable r = () -> p();"))
        assertFeatures(emptySet(), inMain("go(x -> x + 1);"))
        assertFeatures(emptySet(), inMain("go(Main::p);"))
        assertFeatures(emptySet(), inMain("Runnable r = new Runnable() {\n    public void run() { }\n};"))
        // Streams and `Optional` run since M51 (J11b).
        assertFeatures(emptySet(), inMain("long n = list.stream().count();"))
        assertFeatures(emptySet(), inMain("IntStream s;"))
        assertFeatures(emptySet(), inMain("Optional o;"))
    }

    // ---- Features that are never supported ----

    @Test
    fun neverSupportedFeatures() {
        val cases = mapOf(
            inMain("int n = System.in.read();") to "Scanner (keyboard input)",
            inMain("int n = switch (d) { default -> 1; };") to "switch with arrows (->)",
            inMain("") + "interface Shape { static int one() { return 1; } }\n" to "static or private methods in interfaces",
            "public class Main {\n    static <T> void show(T t) { }\n    public static void main(String[] args) { }\n}\n" to
                "declaring your own generic class or method (<T>)",
            inMain("synchronized (this) { }") to "threads",
            inMain("lock.wait();") to "threads",
            inMain("Random r = new Random();") to "random numbers (Math.random, Random)",
            inMain("long t = System.currentTimeMillis();") to "the clock (System.currentTimeMillis, nanoTime)",
            inMain("long t = System.nanoTime();") to "the clock (System.currentTimeMillis, nanoTime)",
            inMain("System.exit(0);") to "System.exit",
            "package demo;\n" + inMain("") to "package declarations",
            "@Deprecated\n" + inMain("") to "annotations",
            "public class Main {\n    static { }\n    public static void main(String[] args) { }\n}\n" to "initializer blocks",
            "public class Main {\n    { }\n    public static void main(String[] args) { }\n}\n" to "initializer blocks",
            inMain("int x = 0x1F;") to "hex, octal and binary number literals",
            inMain("int x = 1_000;") to "hex, octal and binary number literals",
            inMain("int x = 017;") to "hex, octal and binary number literals",
            inMain("char c = '\\u0041';") to "unicode escapes (\\u....)",
            inMain("assert x > 0;") to "assert",
            inMain("e.printStackTrace();") to "printStackTrace",
            inMain("boolean m = s.matches(\"a+\");") to "regular expressions",
            inMain("String t = s.replaceAll(\"a\", \"b\");") to "regular expressions",
            inMain("String t = s.split(\"[,;]\");") to "regular expressions",
            inMain("String t = s.split(sep);") to "regular expressions",
            inMain("BigDecimal d = null;") to "class BigDecimal",
            inMain("double c = Math.cbrt(8);") to "Math.cbrt()",
            inMain("double p = Math.PI;") to "Math.PI",
            inMain("System.err.println(1);") to "System.err",
            inMain("int n = Integer.bitCount(5);") to "Integer.bitCount()",
        )
        for ((source, feature) in cases) {
            assertTrue("expected \"$feature\" in ${features(source)} for:\n$source", feature in features(source))
            assertEquals("\"$feature\" is listed first", feature, runtime.check(source)[0].feature)
        }
    }

    @Test
    fun acceptedFormsAreNotReported() {
        // Imports are accepted and ignored, whatever they name.
        assertFeatures(emptySet(), "import java.util.*;\nimport java.util.Scanner;\nimport java.time.LocalDate;\n" + inMain(""))
        // The three annotations that are ignored.
        assertFeatures(emptySet(), "public class Main {\n    @Override\n    @SuppressWarnings(\"all\")\n    public String toString() { }\n}\n")
        // A plain-text split separator, and the one allowed pattern.
        assertFeatures(emptySet(), inMain("String[] p = s.split(\",\");\nString[] q = s.split(\"\\\\s+\");"))
        // A misspelled class or method is a mistake, not an unsupported feature.
        assertFeatures(emptySet(), inMain("Strng s = \"a\";\nint n = Sytem.out.printn(1);\nSystem.out.printn(2);"))
        assertFeatures(emptySet(), inMain("int m = Math.maxx(1, 2);"))
        // A class of your own may share a name with a JDK class.
        assertFeatures(emptySet(), inMain("Timer t = null;") + "class Timer { }\n")
        // Words that are only special in some places.
        assertFeatures(emptySet(), inMain("int var = 1;\nint record = 2;\nvar = record + 1;"))
    }
}
