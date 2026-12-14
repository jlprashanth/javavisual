package com.javavisual.interp.java

import com.javavisual.trace.Event
import com.javavisual.trace.Outcome
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.Trace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Level J9a: lists, queues, stacks, sets and basic maps (M43). The catalog's J9a cases are `CatalogTest`; this holds what they
 * do not pin down: the JDK as the judge for many programs (output, iteration order of the tables, the exceptions), the `Op`
 * steps (rule 4.6), and the compile errors javac gives for collections and generics.
 */
class J9aTest {
    private val runtime = JavaRuntime()

    private fun ran(source: String): Trace = when (val result = runtime.run(RunRequest(source))) {
        is RunResult.Ran -> result.trace
        is RunResult.Rejected -> throw AssertionError("rejected: ${result.diagnostics}\n$source")
    }

    private fun codes(source: String): List<String> = runtime.check(source).map { "${it.code}@${it.span.startLine}" }

    private fun main(body: String, extra: String = "") =
        "import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n$body\n    }\n$extra}\n"

    /** The same output and the same end as the JDK, and every step narrated on its own line. */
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
        // The message of a NullPointerException is ours, not the JDK's ("<local2>" instead of the name).
        if (real.exceptionType != null && real.exceptionType != "NullPointerException") assertEquals(source, real.exceptionMessage, (ours.outcome as Outcome.Uncaught).message)
    }

    private fun same(body: String, extra: String = "") = sameAsJava(main(body, extra))

    private fun refused(source: String, vararg expected: String) {
        val javac = try {
            DifferentialRunner.run(source)
            null
        } catch (e: IllegalStateException) {
            e.message
        }
        assertNotNull("javac accepted\n$source", javac)
        assertEquals(source, expected.toList(), codes(source))
    }

    private fun refusedBody(body: String, vararg expected: String) = refused(main(body), *expected)

    private fun ops(trace: Trace) = trace.steps.map { it.event }.filterIsInstance<Event.Op>()

    // ---- The JDK as the judge ----

    @Test
    fun listsAndTheirMethods() {
        same(
            """
        List<Integer> a = new ArrayList<>();
        for (int i = 0; i < 12; i++) a.add(i * 3 % 7);
        System.out.println(a + " " + a.size() + " " + a.isEmpty());
        a.add(2, 99); a.set(0, -1); a.remove(Integer.valueOf(99)); a.remove(1);
        System.out.println(a + " " + a.indexOf(6) + " " + a.lastIndexOf(6) + " " + a.contains(5) + " " + a.get(3));
        List<Integer> b = new ArrayList<>(List.of(5, 4, 3));
        a.addAll(b); a.addAll(0, b);
        Collections.sort(a); System.out.println(a);
        Collections.reverse(a); Collections.swap(a, 0, 1);
        System.out.println(a + " " + Collections.max(a) + " " + Collections.min(a));
        System.out.println(a.equals(new ArrayList<>(a)) + " " + a.hashCode() + " " + List.of(1, 2).equals(Arrays.asList(1, 2)));
        a.clear(); System.out.println(a + " " + a.isEmpty());
        List<String> s = new LinkedList<>(); s.add("x"); s.add(0, "y"); System.out.println(s + " " + s.indexOf("x"));
        List<Character> cs = new ArrayList<>(); cs.add('a'); cs.add((char) ('a' + 1)); System.out.println(cs + " " + cs.contains('b'));
        List<Double> d = new ArrayList<>(); d.add(1.5); d.add(2.0); System.out.println(d);
        """.trimIndent(),
        )
    }

    @Test
    fun removeByIndexAndByValue() {
        same(
            """
        List<Integer> l = new ArrayList<>(List.of(10, 20, 30, 1, 2));
        l.remove(1); l.remove(Integer.valueOf(1)); int i = 0; l.remove(i);
        System.out.println(l);
        List<Integer> m = new ArrayList<>(List.of(1, 2, 3));
        m.remove((Integer) 3); m.remove((Object) 7);
        System.out.println(m + " " + m.remove(0));
        """.trimIndent(),
        )
    }

    @Test
    fun exceptionsAndTheirMessages() {
        same("List<Integer> l = new ArrayList<>(List.of(1, 2, 3));\n        l.get(7);")
        same("List<Integer> l = new ArrayList<>();\n        l.add(5, 1);")
        same("List<Integer> l = new ArrayList<>(List.of(1));\n        l.set(-1, 1);")
        same("List<Integer> l = new LinkedList<>(List.of(1));\n        l.get(4);")
        same("List<Integer> l = List.of(1, 2);\n        l.add(3);")
        same("List<Integer> l = Arrays.asList(1, 2);\n        l.add(3);")
        same("Stack<Integer> s = new Stack<>();\n        s.pop();")
        same("Stack<Integer> s = new Stack<>();\n        s.peek();")
        same("Deque<Integer> q = new ArrayDeque<>();\n        q.pop();")
        same("Deque<Integer> q = new ArrayDeque<>();\n        q.removeFirst();")
        same("Queue<Integer> q = new ArrayDeque<>();\n        q.remove();")
        same("Queue<Integer> q = new ArrayDeque<>();\n        q.element();")
        same("Deque<Integer> q = new ArrayDeque<>();\n        q.addFirst(null);")
        same("List<Integer> l = new ArrayList<>(List.of(1, 2, 3));\n        for (int x : l) { if (x == 1) l.remove(0); }")
        same("List<Integer> l = new ArrayList<>(List.of(1, 2, 3));\n        for (int x : l) { if (x == 2) l.remove(0); }")
        same("List<String> l = new ArrayList<>();\n        l.add(null);\n        System.out.println(l);\n        String s = l.get(0);\n        System.out.println(s.length());")
        same("List<Integer> l = new ArrayList<>(List.of(1, 2));\n        List<Integer> n = null;\n        for (int x : n) { }")
        same("Iterator<Integer> it = new ArrayList<Integer>().iterator();\n        it.next();")
        same("Map<String, Integer> m = new HashMap<>();\n        int x = m.get(\"a\");")
        same("List<Integer> l = new ArrayList<>(List.of(1));\n        Iterator<Integer> it = l.iterator();\n        it.remove();")
    }

    @Test
    fun setsAndMapsPrintInTheJdksOrder() {
        same(
            """
        Set<Integer> s = new HashSet<>();
        for (int i = 0; i < 40; i++) s.add(i * 37 % 101);
        System.out.println(s + " " + s.size());
        Set<String> t = new HashSet<>();
        for (String w : "the quick brown fox jumps over the lazy dog Aa BB C# Ab".split(" ")) t.add(w);
        System.out.println(t);
        t.remove("fox"); t.remove("nope"); System.out.println(t + " " + t.contains("dog") + " " + t.add("dog") + " " + t.add("cat"));
        Map<String, Integer> m = new HashMap<>();
        for (String w : "one two three four five six seven eight nine ten eleven twelve thirteen".split(" ")) m.put(w, w.length());
        System.out.println(m);
        System.out.println(m.keySet() + " " + m.values());
        for (Map.Entry<String, Integer> e : m.entrySet()) System.out.print(e.getKey() + "=" + e.getValue() + ";");
        System.out.println();
        Map<Integer, String> n = new HashMap<>();
        for (int i = 0; i < 30; i++) n.put(i * 17, "v" + i);
        System.out.println(n);
        Map<Character, Integer> c = new HashMap<>();
        for (char ch : "hello world".toCharArray()) c.put(ch, c.getOrDefault(ch, 0) + 1);
        System.out.println(c);
        Set<Character> cs = new HashSet<>(); for (char ch : "zebra".toCharArray()) cs.add(ch);
        System.out.println(cs);
        Set<Long> ls = new HashSet<>(); ls.add(5000000000L); ls.add(7L); ls.add(-3L); System.out.println(ls);
        Set<Double> ds = new HashSet<>(); ds.add(1.5); ds.add(2.25); ds.add(-0.5); ds.add(100.0); System.out.println(ds);
        Set<Boolean> bs = new HashSet<>(); bs.add(true); bs.add(false); System.out.println(bs);
        Set<Integer> neg = new HashSet<>(); neg.add(-1); neg.add(-65536); neg.add(65536); neg.add(1 << 20); System.out.println(neg);
        """.trimIndent(),
        )
    }

    @Test
    fun theTableGrowsAsTheJdksDoes() {
        // Keys that crowd a few buckets (but never nine into one): the table doubles at 13, 25, 49 ... and splits its chains.
        same(
            """
        Map<Integer, Integer> m = new HashMap<>();
        for (int i = 0; i < 100; i++) { m.put(i * 3, i); if (i % 10 == 9) System.out.println(m.keySet()); }
        Set<Integer> s = new HashSet<>();
        for (int i = 0; i < 70; i++) s.add(i * 7);
        System.out.println(s);
        Map<String, Integer> w = new HashMap<>(); for (int i = 0; i < 20; i++) w.put("k" + i, i); System.out.println(w);
        Map<Integer, Integer> big = new HashMap<>(64); for (int i = 0; i < 20; i++) big.put(i * 5, i); System.out.println(big);
        Map<Integer, Integer> tiny = new HashMap<>(2); for (int i = 0; i < 9; i++) tiny.put(i * 16, i); System.out.println(tiny);
        Set<Integer> chain = new HashSet<>(); for (int i = 0; i < 9; i++) chain.add(i * 16); System.out.println(chain);
        Set<Integer> moved = new HashSet<>(); for (int i = 0; i < 12; i++) moved.add(i * 32); System.out.println(moved);
        """.trimIndent(),
        )
    }

    @Test
    fun mapMethods() {
        same(
            """
        Map<String, Integer> m = new HashMap<>();
        System.out.println(m.put("a", 1) + " " + m.put("a", 2) + " " + m.get("b") + " " + m.getOrDefault("b", -1));
        System.out.println(m.putIfAbsent("a", 9) + " " + m.putIfAbsent("z", 9) + " " + m);
        System.out.println(m.containsKey("a") + " " + m.containsValue(9) + " " + m.remove("a") + " " + m.remove("a") + " " + m.size() + " " + m.isEmpty());
        Map<String, Integer> other = new HashMap<>(m); other.put("q", 1); m.putAll(other);
        System.out.println(m + " " + other + " " + m.equals(other) + " " + m.hashCode());
        for (String k : m.keySet()) System.out.print(k + " ");
        for (int v : m.values()) System.out.print(v + " ");
        System.out.println();
        for (Map.Entry<String, Integer> e : m.entrySet()) e.setValue(e.getValue() * 2);
        System.out.println(m);
        Iterator<Map.Entry<String, Integer>> it = m.entrySet().iterator();
        while (it.hasNext()) { Map.Entry<String, Integer> e = it.next(); if (e.getValue() > 10) it.remove(); }
        System.out.println(m);
        m.keySet().remove("q"); System.out.println(m + " " + m.keySet().size());
        m.clear(); System.out.println(m);
        Map<String, List<Integer>> g = new HashMap<>();
        g.put("x", new ArrayList<>()); g.get("x").add(1); g.get("x").add(2);
        System.out.println(g);
        """.trimIndent(),
        )
    }

    @Test
    fun dequesQueuesAndStacks() {
        same(
            """
        Deque<Integer> d = new ArrayDeque<>();
        d.push(1); d.push(2); d.addLast(3); d.offerFirst(4); d.offer(5);
        System.out.println(d + " " + d.peek() + " " + d.peekLast() + " " + d.size());
        System.out.println(d.pop() + " " + d.pollLast() + " " + d.poll() + " " + d.removeFirst() + " " + d.removeLast() + " " + d.poll() + " " + d.peek());
        Queue<String> q = new LinkedList<>(); q.add("a"); q.offer("b"); System.out.println(q.peek() + q.poll() + q.remove() + q.poll());
        Stack<Integer> s = new Stack<>(); s.push(1); s.push(2); s.push(3);
        System.out.println(s + " " + s.peek() + " " + s.pop() + " " + s.size() + " " + s.empty() + " " + s.isEmpty() + " " + s.search(1) + " " + s.get(0));
        Deque<Character> br = new ArrayDeque<>();
        for (char c : "(()[]{)".toCharArray()) { if (c == '(' || c == '[' || c == '{') br.push(c); else if (!br.isEmpty() && br.peek() == '(' && c == ')') br.pop(); else System.out.print("bad" + c); }
        System.out.println(br);
        for (int x : new ArrayDeque<>(List.of(3, 4, 5))) System.out.print(x);
        System.out.println();
        """.trimIndent(),
        )
    }

    @Test
    fun iteratorsAndLoops() {
        same(
            """
        List<Integer> l = new ArrayList<>(List.of(1, 2, 3, 4, 5, 6));
        Iterator<Integer> it = l.iterator();
        while (it.hasNext()) { int x = it.next(); if (x % 2 == 0) it.remove(); }
        System.out.println(l);
        for (String s : List.of("a", "b")) for (int x : l) System.out.print(s + x + " ");
        System.out.println();
        int sum = 0; for (int x : l) { if (x == 3) continue; sum += x; } System.out.println(sum);
        outer: for (int x : l) for (int y : l) { if (y == 3) continue outer; if (x == 5) break outer; System.out.print(x + "" + y + " "); }
        System.out.println();
        l.add(7); l.add(8);
        for (int x : l) { if (x == 5) { l.remove(Integer.valueOf(7)); break; } }
        System.out.println(l);
        List<Integer> k = new ArrayList<>(List.of(1, 2, 3));
        for (int x : k) { if (x == 2) k.remove(Integer.valueOf(2)); }
        System.out.println(k);
        """.trimIndent(),
        )
    }

    @Test
    fun boxingAndEquality() {
        same(
            """
        List<Integer> l = new ArrayList<>();
        l.add(127); l.add(127); l.add(1000); l.add(1000);
        System.out.println((l.get(0) == l.get(1)) + " " + (l.get(2) == l.get(3)) + " " + l.get(2).equals(l.get(3)));
        int sum = 0; for (int x : l) sum += x; System.out.println(sum);
        Integer boxed = l.get(0); int back = l.get(1); double wide = l.get(2); long lg = l.get(3); System.out.println(boxed + back + wide + lg);
        List<Long> longs = new ArrayList<>(); longs.add(3L); System.out.println(longs.contains(3L) + " " + longs.indexOf(3L));
        List<Object> objs = new ArrayList<>(); objs.add(1); objs.add("s"); objs.add('c'); objs.add(2.5); objs.add(true); System.out.println(objs);
        Map<String, Integer> m = new HashMap<>(); m.put("a", 5); int t = m.get("a") + 1; m.put("a", m.get("a") + 1); System.out.println(t + " " + m);
        List<String> strs = new ArrayList<>(List.of("b", "a", "c")); Collections.sort(strs); System.out.println(strs + " " + strs.contains("a") + " " + strs.indexOf("c"));
        """.trimIndent(),
        )
    }

    @Test
    fun methodsTakingAndReturningCollections() {
        sameAsJava(
            """
import java.util.*;

public class Main {
    static int total(List<Integer> xs) { int t = 0; for (int x : xs) t += x; return t; }
    static List<Integer> evens(List<Integer> xs) { List<Integer> out = new ArrayList<>(); for (int x : xs) if (x % 2 == 0) out.add(x); return out; }
    static Map<Character, Integer> count(String s) { Map<Character, Integer> m = new HashMap<>(); for (char c : s.toCharArray()) { if (m.containsKey(c)) m.put(c, m.get(c) + 1); else m.put(c, 1); } return m; }
    static int sizeOf(List<Integer> xs) { return xs.size(); }
    List<Integer> items = new ArrayList<>();
    static List<Integer> shared = new ArrayList<>();
    public static void main(String[] args) {
        System.out.println(total(List.of(1, 2, 3)) + " " + evens(new ArrayList<>(List.of(1, 2, 3, 4))) + " " + sizeOf(List.of()) + " " + count("banana"));
        Main m = new Main(); m.items.add(4); shared.add(5); System.out.println(m.items + "" + shared);
        List<List<Integer>> grid = new ArrayList<>(); for (int i = 0; i < 3; i++) { grid.add(new ArrayList<>()); for (int j = 0; j <= i; j++) grid.get(i).add(j); }
        System.out.println(grid + " " + grid.get(2).get(1));
        Map<String, Map<String, Integer>> nested = new HashMap<>(); nested.put("a", new HashMap<>()); nested.get("a").put("b", 1); System.out.println(nested);
    }
}
""",
        )
    }

    // ---- The steps ----

    @Test
    fun aChangingCallIsOneOpStepAndAReadingCallNone() {
        val trace = ran(
            main(
                """
        List<Integer> list = new ArrayList<>();
        list.add(10);
        int n = list.size() + list.get(0);
        boolean added = list.add(5);
        System.out.println(list.remove(0));
        """.trimIndent(),
            ),
        )
        val perLine = trace.steps.filter { it.event is Event.Op }.map { it.line }
        assertEquals(listOf(6, 8, 9), perLine)
        assertEquals(3, ops(trace).size)
        assertEquals(listOf("add", "add", "remove"), ops(trace).map { it.name })
        assertTrue(trace.steps.none { it.event is Event.New })
    }

    @Test
    fun aHashPutRecordsWhatTheTableDid() {
        val trace = ran(main("Set<String> s = new HashSet<>();\n        s.add(\"Aa\");\n        s.add(\"BB\");\n        s.add(\"Aa\");"))
        val hashed = ops(trace).map { it.hash }
        assertTrue(hashed.all { it != null })
        val second = hashed[1]!!
        assertEquals(2112, second.hash)
        assertTrue(second.collided)
    }

    @Test
    fun counterPutsAreSixOps() {
        val trace = ran(main("Map<Character, Integer> m = new HashMap<>();\n        for (char c : \"hello\".toCharArray()) m.put(c, m.getOrDefault(c, 0) + 1);"))
        assertEquals(5, ops(trace).size)
    }

    @Test
    fun forEachOverACollectionChecksThenDeclares() {
        val trace = ran(main("List<Integer> l = new ArrayList<>(List.of(1, 2));\n        for (int x : l) { }"))
        val loop = trace.steps.map { it.event }.filter { it is Event.Condition || it is Event.Declare }
        assertEquals(listOf("Declare", "Condition", "Declare", "Condition", "Declare", "Condition"), loop.map { it::class.simpleName })
    }

    // ---- Errors ----

    @Test
    fun aMissingImportIsCannotFindSymbol() {
        refused("public class Main {\n    public static void main(String[] args) {\n        List<Integer> l = new ArrayList<>();\n    }\n}\n", "E029@3", "E029@3")
    }

    @Test
    fun typeArgumentErrors() {
        refusedBody("        List<int> l = new ArrayList<>();", "E044@5")
        refusedBody("        Map<String> m = new HashMap<>();", "E045@5")
        refusedBody("        List<Integer> l = new ArrayList<>();\n        l.add(\"x\");", "E009@6")
        refusedBody("        List<Integer> l = new ArrayList<>();\n        String s = l.get(0);", "E003@6")
        refusedBody("        List<String> l = new ArrayList<Integer>();", "E003@5")
        refusedBody("        List<Integer> l = new ArrayList<>();\n        l.foo();", "E018@6")
        refusedBody("        for (int x : 5) { }", "E032@5")
        refusedBody("        List<Integer> l = new ArrayList<>();\n        int n = l.size;", "E018@6")
    }

    @Test
    fun whatIsNotSupportedYetIsSaidSo() {
        val unsupported = listOf(
            "List l = new ArrayList();" to "raw",
            "List<Integer> l = new ArrayList<>();\n        Object o = l;\n        List<Integer> back = (List<Integer>) o;" to "cast",
            "List<?> l = new ArrayList<Integer>();" to "wildcard",
        )
        for ((body, why) in unsupported) {
            val result = runtime.check(main("        $body"))
            assertTrue("$why: $result", result.isNotEmpty() && result.all { it.feature != null })
        }
    }
}
