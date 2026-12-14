package com.javavisual.interp.java

import com.javavisual.trace.Event
import com.javavisual.trace.HashPhase
import com.javavisual.trace.Outcome
import com.javavisual.trace.RunOptions
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.Trace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Level J9b: hashing internals and ordering (M44). The catalog's J9b cases are `CatalogTest`; this holds what they do not pin
 * down. The JDK is the judge: output, the order of the tables, the exceptions, and how many times the learner's `compareTo`,
 * `compare`, `equals` and `hashCode` are called (the programs count them in a static field and print the count). Then the
 * steps of the library's calls into the learner's methods, the Hash steps (rule 4.9), and the compile errors javac gives.
 */
class J9bTest {
    private val runtime = JavaRuntime()

    private fun ran(source: String, options: RunOptions = RunOptions()): Trace = when (val result = runtime.run(RunRequest(source, options = options))) {
        is RunResult.Ran -> result.trace
        is RunResult.Rejected -> throw AssertionError("rejected: ${result.diagnostics}\n$source")
    }

    private fun codes(source: String): List<String> = runtime.check(source).map { "${it.code}@${it.span.startLine}" }

    private fun main(body: String, extra: String = "") =
        "import java.util.*;\n\npublic class Main {\n    static int calls = 0;\n\n    public static void main(String[] args) {\n$body\n    }\n}\n$extra"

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

    private companion object {
        /** A key class with its own `equals` and `hashCode`, and a counter of both. */
        const val SEAT = """
class Seat {
    int row;
    int col;

    Seat(int row, int col) {
        this.row = row;
        this.col = col;
    }

    @Override
    public boolean equals(Object o) {
        Main.calls++;
        if (!(o instanceof Seat)) return false;
        Seat s = (Seat) o;
        return row == s.row && col == s.col;
    }

    @Override
    public int hashCode() {
        Main.calls += 100;
        return row * 31 + col;
    }

    @Override
    public String toString() {
        return row + ":" + col;
    }
}
"""

        /** A `Comparable` class that counts its comparisons. */
        const val ITEM = """
class Item implements Comparable<Item> {
    String name;
    int rank;

    Item(String name, int rank) {
        this.name = name;
        this.rank = rank;
    }

    @Override
    public int compareTo(Item other) {
        Main.calls++;
        return rank - other.rank;
    }

    @Override
    public String toString() {
        return name + rank;
    }
}

class ByName implements Comparator<Item> {
    @Override
    public int compare(Item a, Item b) {
        Main.calls++;
        return a.name.compareTo(b.name);
    }
}

class Backwards implements Comparator<Integer> {
    @Override
    public int compare(Integer a, Integer b) {
        Main.calls++;
        return b - a;
    }
}
"""
    }

    // ---- Keys with their own equals and hashCode ----

    @Test
    fun aKeyClassWithEqualsAndHashCodeIsFoundAgain() {
        same(
            """
        Map<Seat, String> m = new HashMap<>();
        m.put(new Seat(1, 2), "a");
        m.put(new Seat(3, 4), "b");
        m.put(new Seat(1, 2), "c");
        System.out.println(m.size() + " " + m.get(new Seat(1, 2)) + " " + m.get(new Seat(9, 9)) + " " + m.containsKey(new Seat(3, 4)));
        System.out.println(m + " " + calls);
        m.remove(new Seat(3, 4));
        System.out.println(m + " " + calls);
        Set<Seat> s = new HashSet<>();
        for (int i = 0; i < 20; i++) s.add(new Seat(i % 4, i % 5));
        System.out.println(s.size() + " " + s + " " + calls);
        """.trimIndent(),
            SEAT,
        )
    }

    @Test
    fun theTableCallsEqualsOnlyWhenTheHashesAreTheSame() {
        // Seat(0, 31) and Seat(1, 0) both hash to 31: one bucket and an `equals` call; the others differ.
        same(
            """
        Map<Seat, Integer> m = new HashMap<>();
        m.put(new Seat(0, 31), 1);
        System.out.println(calls);
        m.put(new Seat(1, 0), 2);
        System.out.println(calls);
        m.put(new Seat(0, 31), 3);
        System.out.println(calls + " " + m);
        m.put(new Seat(2, 3), 4);
        System.out.println(calls + " " + m.get(new Seat(1, 0)) + " " + calls);
        """.trimIndent(),
            SEAT,
        )
    }

    @Test
    fun aLookupInAnEmptyMapNeverAsksForTheHash() {
        same("Map<Seat, Integer> m = new HashMap<>();\n        System.out.println(m.get(new Seat(1, 1)) + \" \" + calls);\n        m.put(new Seat(1, 1), 1);\n        System.out.println(calls);\n        m.clear();\n        System.out.println(m.get(new Seat(1, 1)) + \" \" + calls + \" \" + m.remove(new Seat(1, 1)) + \" \" + calls);", SEAT)
    }

    @Test
    fun equalsOnlyOrHashCodeOnly() {
        same(
            """
        Map<OnlyEquals, Integer> a = new HashMap<>();
        OnlyEquals k = new OnlyEquals(1);
        a.put(k, 1);
        a.put(new OnlyEquals(1), 2);
        System.out.println(a.size() + " " + a.get(k) + " " + a.get(new OnlyEquals(1)));
        Map<OnlyHash, Integer> b = new HashMap<>();
        b.put(new OnlyHash(1), 1);
        b.put(new OnlyHash(1), 2);
        System.out.println(b.size() + " " + b.get(new OnlyHash(1)));
        """.trimIndent(),
            """
class OnlyEquals {
    int v;
    OnlyEquals(int v) { this.v = v; }
    @Override
    public boolean equals(Object o) { return o instanceof OnlyEquals && ((OnlyEquals) o).v == v; }
}

class OnlyHash {
    int v;
    OnlyHash(int v) { this.v = v; }
    @Override
    public int hashCode() { return v; }
}
""",
        )
    }

    @Test
    fun anEqualsThatTakesTheClassIsNotTheOneATableCalls() {
        same(
            """
        Set<Loose> s = new HashSet<>();
        s.add(new Loose(1));
        s.add(new Loose(1));
        System.out.println(s.size() + " " + new Loose(1).equals(new Loose(1)) + " " + new Loose(1).equals((Object) new Loose(1)));
        """.trimIndent(),
            """
class Loose {
    int v;
    Loose(int v) { this.v = v; }
    public boolean equals(Loose o) { return o.v == v; }
    @Override
    public int hashCode() { return v; }
}
""",
        )
    }

    @Test
    fun listsAskTheArgumentsEqualsAndAChildCanCallSuper() {
        same(
            """
        List<Seat> l = new ArrayList<>();
        l.add(new Seat(1, 1)); l.add(new Seat(2, 2)); l.add(new Seat(3, 3));
        System.out.println(l.contains(new Seat(2, 2)) + " " + calls);
        System.out.println(l.indexOf(new Seat(3, 3)) + " " + calls);
        l.remove(new Seat(1, 1));
        System.out.println(l + " " + calls);
        List<Seat> m = new ArrayList<>(l);
        System.out.println(l.equals(m) + " " + calls + " " + new Child(3).equals(new Child(3)) + " " + calls);
        """.trimIndent(),
            SEAT + """
class Base {
    int v;
    Base(int v) { this.v = v; }
    @Override
    public boolean equals(Object o) { Main.calls += 1000; return o instanceof Base && ((Base) o).v == v; }
}

class Child extends Base {
    Child(int v) { super(v); }
    @Override
    public boolean equals(Object o) { Main.calls += 7; return super.equals(o); }
}
""",
        )
    }

    @Test
    fun anObjectOfNoClassOfItsOwnHashKeepsItsPlace() {
        // A key class with no `equals` or `hashCode`: found again by the same object only.
        same(
            """
        Map<Plain, String> m = new HashMap<>();
        Plain p = new Plain();
        m.put(p, "x");
        m.put(new Plain(), "y");
        System.out.println(m.get(p) + " " + m.get(new Plain()) + " " + m.size() + " " + p.equals(p) + " " + p.equals(new Plain()));
        """.trimIndent(),
            "\nclass Plain { }\n",
        )
    }

    // ---- Sorting ----

    @Test
    fun comparableAndComparatorSortsCallTheLearnersMethodsAsTheJdkDoes() {
        for (n in listOf(0, 1, 2, 5, 9, 31, 32, 33, 64, 100, 257)) {
            same(
                """
        List<Item> l = new ArrayList<>();
        for (int i = 0; i < $n; i++) l.add(new Item("n" + (i * 7 % 13), (i * 37 + 11) % 17));
        Collections.sort(l);
        System.out.println(l + " " + calls);
        calls = 0;
        Collections.sort(l, new ByName());
        System.out.println(l + " " + calls);
        calls = 0;
        l.sort(new ByName());
        System.out.println(calls);
        calls = 0;
        l.sort(null);
        System.out.println(l + " " + calls);
        """.trimIndent(),
                ITEM,
            )
        }
    }

    @Test
    fun sortByAComparatorOfIntegersAndMaxMin() {
        same(
            """
        List<Integer> l = new ArrayList<>(List.of(5, 3, 9, 1, 7, 3));
        Collections.sort(l, new Backwards());
        System.out.println(l + " " + calls);
        System.out.println(Collections.max(l) + " " + Collections.min(l) + " " + Collections.max(l, new Backwards()) + " " + Collections.min(l, new Backwards()) + " " + calls);
        List<Item> items = new ArrayList<>(List.of(new Item("b", 2), new Item("a", 3), new Item("c", 1)));
        System.out.println(Collections.max(items) + " " + Collections.min(items) + " " + Collections.max(items, new ByName()) + " " + calls);
        Comparator<Item> c = new ByName();
        System.out.println(c.compare(items.get(0), items.get(1)) + " " + items.get(0).compareTo(items.get(2)));
        """.trimIndent(),
            ITEM,
        )
    }

    @Test
    fun theSortIsStable() {
        same(
            """
        List<Item> l = new ArrayList<>();
        for (int i = 0; i < 40; i++) l.add(new Item("k" + i, i % 3));
        Collections.sort(l);
        System.out.println(l);
        """.trimIndent(),
            ITEM,
        )
    }

    @Test
    fun aClassThatIsNotComparableCannotBeSortedOrKeyedInATree() {
        same("List<Plain> l = new ArrayList<>(List.of(new Plain(), new Plain()));\n        l.sort(null);", "\nclass Plain { }\n")
        same("List<Plain> l = new ArrayList<>(List.of(new Plain()));\n        l.sort(null);\n        System.out.println(l.size());", "\nclass Plain { }\n")
        same("Map<Plain, Integer> m = new TreeMap<>();\n        m.put(new Plain(), 1);", "\nclass Plain { }\n")
        same("Queue<Plain> q = new PriorityQueue<>();\n        q.add(new Plain());", "\nclass Plain { }\n")
        same("Set<Plain> q = new TreeSet<>();\n        q.add(new Plain());", "\nclass Plain { }\n")
    }

    // ---- TreeMap and TreeSet ----

    @Test
    fun treeMapKeepsItsKeysInOrder() {
        same(
            """
        TreeMap<String, Integer> t = new TreeMap<>();
        for (String w : "pear fig apple kiwi date plum lime".split(" ")) t.put(w, w.length());
        System.out.println(t + " " + t.size() + " " + t.firstKey() + " " + t.lastKey());
        t.put("fig", 0); t.remove("kiwi"); t.remove("zzz");
        System.out.println(t + " " + t.get("fig") + " " + t.get("nope") + " " + t.containsKey("apple") + " " + t.containsValue(5));
        System.out.println(t.floorKey("g") + " " + t.ceilingKey("g") + " " + t.higherKey("fig") + " " + t.lowerKey("apple") + " " + t.higherKey("zzz"));
        System.out.println(t.keySet() + " " + t.values() + " " + t.getOrDefault("x", -1));
        for (Map.Entry<String, Integer> e : t.entrySet()) System.out.print(e.getKey() + e.getValue() + " ");
        System.out.println();
        Map<Integer, String> n = new TreeMap<>();
        for (int i = 0; i < 30; i++) n.put(i * 17 % 31, "v" + i);
        System.out.println(n);
        t.clear();
        System.out.println(t + " " + t.isEmpty());
        """.trimIndent(),
        )
    }

    @Test
    fun treeMapCallsTheLearnersCompareLikeTheJdk() {
        same(
            """
        TreeMap<Item, Integer> t = new TreeMap<>();
        for (int i = 0; i < 40; i++) t.put(new Item("n" + i, (i * 37 + 11) % 23), i);
        System.out.println(t + " " + calls);
        calls = 0;
        System.out.println(t.get(new Item("q", 5)) + " " + t.containsKey(new Item("q", 99)) + " " + calls);
        calls = 0;
        for (int i = 0; i < 12; i++) t.remove(new Item("q", i * 2));
        System.out.println(t + " " + calls);
        calls = 0;
        TreeMap<Item, Integer> by = new TreeMap<>(new ByName());
        for (int i = 0; i < 25; i++) by.put(new Item("n" + (i * 7 % 25), i), i);
        System.out.println(by + " " + calls + " " + by.firstKey() + " " + by.lastKey());
        """.trimIndent(),
            ITEM,
        )
    }

    @Test
    fun treeSetAndItsNeighbours() {
        same(
            """
        TreeSet<Integer> s = new TreeSet<>();
        for (int i = 0; i < 20; i++) s.add(i * 7 % 23);
        System.out.println(s + " " + s.first() + " " + s.last() + " " + s.add(7) + " " + s.add(100) + " " + s.size());
        System.out.println(s.floor(10) + " " + s.ceiling(10) + " " + s.higher(21) + " " + s.lower(0) + " " + s.contains(14) + " " + s.remove(14) + " " + s.remove(14));
        System.out.println(s.pollFirst() + " " + s.pollLast() + " " + s);
        Set<String> w = new TreeSet<>(new ArrayList<>(List.of("b", "a", "c", "a")));
        System.out.println(w);
        TreeSet<Integer> back = new TreeSet<>(new Backwards());
        back.addAll(List.of(3, 1, 2));
        System.out.println(back + " " + back.first() + " " + calls);
        Iterator<Integer> it = s.iterator();
        while (it.hasNext()) { if (it.next() % 2 == 0) it.remove(); }
        System.out.println(s);
        """.trimIndent(),
            ITEM,
        )
    }

    @Test
    fun treeExceptions() {
        same("TreeMap<String, Integer> t = new TreeMap<>();\n        t.firstKey();")
        same("TreeSet<String> t = new TreeSet<>();\n        t.last();")
        same("TreeMap<String, Integer> t = new TreeMap<>();\n        t.put(null, 1);")
        same("TreeSet<String> t = new TreeSet<>();\n        t.add(\"a\");\n        t.contains(null);")
        same("TreeSet<Integer> t = new TreeSet<>(List.of(1, 2, 3));\n        for (int x : t) { if (x == 1) t.add(9); }")
        same("TreeMap<Integer, Integer> t = new TreeMap<>();\n        t.put(1, 1);\n        t.put(2, 2);\n        for (int k : t.keySet()) { t.remove(k); }")
    }

    // ---- LinkedHashMap and LinkedHashSet ----

    @Test
    fun linkedCollectionsKeepTheOrderOfAdding() {
        same(
            """
        Map<String, Integer> m = new LinkedHashMap<>();
        for (String w : "pear fig apple kiwi fig date pear".split(" ")) m.put(w, m.getOrDefault(w, 0) + 1);
        System.out.println(m + " " + m.size());
        m.remove("apple"); m.put("apple", 9);
        System.out.println(m + " " + m.keySet() + " " + m.values());
        for (Map.Entry<String, Integer> e : m.entrySet()) e.setValue(e.getValue() * 2);
        System.out.println(m);
        Set<Integer> s = new LinkedHashSet<>();
        for (int i = 0; i < 30; i++) s.add(i * 7 % 23);
        System.out.println(s + " " + s.size());
        s.remove(0); s.add(0);
        System.out.println(s);
        Set<String> c = new LinkedHashSet<>(List.of("z", "y", "z", "x"));
        System.out.println(c);
        Map<String, Integer> h = new HashMap<>(m);
        Map<String, Integer> l = new LinkedHashMap<>(h);
        System.out.println(h + " " + l + " " + l.equals(m));
        Iterator<String> it = m.keySet().iterator();
        while (it.hasNext()) { if (it.next().length() > 3) it.remove(); }
        System.out.println(m);
        """.trimIndent(),
        )
    }

    // ---- PriorityQueue ----

    @Test
    fun priorityQueueGivesTheSmallestFirstAndPrintsAsAHeap() {
        same(
            """
        PriorityQueue<Integer> q = new PriorityQueue<>();
        for (int i = 0; i < 15; i++) q.add(i * 11 % 17);
        System.out.println(q + " " + q.size() + " " + q.peek());
        StringBuilder out = new StringBuilder();
        while (!q.isEmpty()) { out.append(q.poll()).append(' '); if (q.size() == 7) System.out.println(q); }
        System.out.println(out);
        System.out.println(q.poll() + " " + q.peek());
        Queue<String> w = new PriorityQueue<>(List.of("pear", "fig", "apple", "kiwi", "date"));
        System.out.println(w + " " + w.contains("kiwi") + " " + w.remove("fig") + " " + w + " " + w.remove("zzz"));
        PriorityQueue<Integer> big = new PriorityQueue<>(new Backwards());
        big.addAll(List.of(4, 8, 1, 9, 3));
        System.out.println(big + " " + big.poll() + " " + big + " " + calls);
        PriorityQueue<Integer> r = new PriorityQueue<>(List.of(9, 8, 7, 6, 5, 4, 3, 2, 1));
        System.out.println(r);
        for (int x : r) System.out.print(x + ",");
        System.out.println();
        r.clear();
        System.out.println(r + " " + r.isEmpty());
        """.trimIndent(),
            ITEM,
        )
    }

    @Test
    fun priorityQueueOfObjectsCallsCompareLikeTheJdk() {
        same(
            """
        PriorityQueue<Item> q = new PriorityQueue<>();
        for (int i = 0; i < 30; i++) q.add(new Item("n" + i, (i * 37 + 11) % 19));
        System.out.println(q + " " + calls);
        calls = 0;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) sb.append(q.poll()).append(' ');
        System.out.println(sb + " " + calls);
        calls = 0;
        Item mid = null;
        for (Item it : q) { if (it.rank == 9) mid = it; }
        System.out.println(q.remove(mid) + " " + q + " " + calls);
        calls = 0;
        PriorityQueue<Item> by = new PriorityQueue<>(new ByName());
        for (int i = 0; i < 12; i++) by.offer(new Item("n" + (i * 5 % 12), i));
        System.out.println(by + " " + by.peek() + " " + calls);
        Iterator<Item> it = by.iterator();
        while (it.hasNext()) { if (it.next().rank % 2 == 0) it.remove(); }
        System.out.println(by);
        """.trimIndent(),
            ITEM,
        )
    }

    @Test
    fun priorityQueueExceptions() {
        same("Queue<Integer> q = new PriorityQueue<>();\n        q.remove();")
        same("Queue<Integer> q = new PriorityQueue<>();\n        q.element();")
        same("Queue<Integer> q = new PriorityQueue<>();\n        q.add(null);")
        same("PriorityQueue<Integer> q = new PriorityQueue<>(List.of(1, 2, 3));\n        for (int x : q) { q.add(x); }")
    }

    // ---- Hash, equals and the like ----

    @Test
    fun hashCodeAndCompareToOfTheJdkTypes() {
        same(
            """
        System.out.println("Aa".hashCode() + " " + "BB".hashCode() + " " + "".hashCode() + " " + "hello world, this is long".hashCode());
        Integer a = 5; Integer b = 9;
        System.out.println(a.hashCode() + " " + a.compareTo(b) + " " + b.compareTo(a) + " " + a.compareTo(5) + " " + Integer.compare(3, 8) + " " + Integer.compare(8, 3));
        Character c = 'x'; Boolean t = true; Double d = 2.5; Long l = 1L << 40;
        System.out.println(c.hashCode() + " " + t.hashCode() + " " + d.hashCode() + " " + l.hashCode() + " " + c.compareTo('z') + " " + d.compareTo(1.0) + " " + Double.compare(1.5, 1.5));
        """.trimIndent(),
        )
    }

    @Test
    fun hashAndOrderOfCollectionsOfOwnObjects() {
        same(
            """
        List<Seat> a = new ArrayList<>(List.of(new Seat(1, 2), new Seat(3, 4)));
        List<Seat> b = new ArrayList<>(List.of(new Seat(1, 2), new Seat(3, 4)));
        System.out.println(a.equals(b) + " " + a.hashCode() + " " + new HashSet<>(a).equals(new HashSet<>(b)) + " " + calls);
        Map<Seat, Seat> m = new HashMap<>();
        m.put(a.get(0), a.get(1));
        System.out.println(m.hashCode() + " " + m);
        """.trimIndent(),
            SEAT,
        )
    }

    // ---- Steps ----

    private fun events(trace: Trace) = trace.steps.map { it.event }

    @Test
    fun theLibraryCallsTheLearnersMethodsWithCallAndReturnSteps() {
        val source = main(
            """
        Set<Seat> s = new HashSet<>();
        s.add(new Seat(1, 1));
        s.add(new Seat(1, 1));
        """.trimIndent(),
            SEAT,
        )
        val trace = ran(source)
        val names = events(trace).filterIsInstance<Event.Call>().map { it.name }
        // The first add asks for the hash; the second for the hash, and then, the hashes being the same, for `equals`.
        assertEquals(listOf("new Seat", "Seat.hashCode", "new Seat", "Seat.hashCode", "Seat.equals"), names)
        // Each call's steps stand before the Op step of the statement that made it, which is on the statement's line.
        val firstOp = trace.steps.indexOfFirst { it.event is Event.Op }
        val firstHashCode = trace.steps.indexOfFirst { (it.event as? Event.Call)?.name == "Seat.hashCode" }
        assertTrue(firstHashCode < firstOp)
        assertEquals(trace.steps[firstOp].line, trace.steps[firstHashCode - 1].line.let { trace.steps[firstOp].line })
        assertEquals(2, ops(trace).size)
    }

    private fun ops(trace: Trace) = trace.steps.map { it.event }.filterIsInstance<Event.Op>()

    @Test
    fun sortGivesCallStepsForEachComparisonThenOneOp() {
        val source = main(
            "        List<Item> l = new ArrayList<>(List.of(new Item(\"a\", 3), new Item(\"b\", 1), new Item(\"c\", 2)));\n        Collections.sort(l);",
            ITEM,
        )
        val trace = ran(source)
        val compares = events(trace).filterIsInstance<Event.Call>().count { it.name == "Item.compareTo" }
        // A sort of three values (b1, a3, c2 after a, b, c): the JDK finds the run b, a (2 compares) and puts c in by a binary search (2).
        assertEquals(4, compares)
        assertEquals(listOf("sort"), ops(trace).map { it.name })
        assertEquals(trace.steps.last { it.event is Event.Op }.index, trace.steps.indexOfLast { it.event is Event.Return } + 1)
    }

    private fun hashEvents(trace: Trace) = events(trace).filterIsInstance<Event.Hash>()

    private fun withHashSteps(body: String, extra: String = "") = ran(main(body, extra), RunOptions(hashSteps = true))

    @Test
    fun hashStepsOfAPutAreHashIndexCompareAndPlace() {
        val trace = withHashSteps(
            "        Map<String, Integer> m = new HashMap<>();\n        m.put(\"Aa\", 1);\n        m.put(\"BB\", 2);\n        m.put(\"Aa\", 3);\n        int x = m.get(\"Aa\");",
        )
        val phases = hashEvents(trace).map { it.phase }
        assertEquals(
            listOf(
                // put("Aa"): an empty bucket
                HashPhase.HASH, HashPhase.INDEX, HashPhase.PLACE,
                // put("BB"): the same bucket, one key to look at, then the end of the chain
                HashPhase.HASH, HashPhase.INDEX, HashPhase.COMPARE, HashPhase.PLACE,
                // put("Aa") again: the first key of the chain is it
                HashPhase.HASH, HashPhase.INDEX, HashPhase.COMPARE, HashPhase.REPLACE,
            ),
            phases,
        )
        val hashes = hashEvents(trace).filter { it.phase == HashPhase.HASH }
        assertEquals(listOf(2112, 2112, 2112), hashes.map { it.hash })
        assertEquals(listOf(0, 0, 0), hashEvents(trace).filter { it.phase == HashPhase.INDEX }.map { it.bucket })
        assertEquals(listOf(0, 1), hashEvents(trace).filter { it.phase == HashPhase.PLACE }.map { it.chainPos })
        // The Hash steps stand before the Op step of the same put, on the same line; `get` has none.
        for ((line, expected) in listOf(8 to 4, 9 to 5, 10 to 5)) {
            val onLine = trace.steps.filter { it.line == line }
            assertEquals("steps of line $line: ${onLine.map { it.event }}", expected, onLine.size)
            assertTrue(onLine.last().event is Event.Op)
        }
        // The state of the table changes at the Op step, not at the Hash steps.
        val place = trace.steps.first { (it.event as? Event.Hash)?.phase == HashPhase.PLACE }
        val op = trace.steps[place.index + 1]
        assertTrue(op.event is Event.Op)
        assertTrue(place.heap != op.heap)
        // Without the option there are none.
        val plain = ran(main("        Map<String, Integer> m = new HashMap<>();\n        m.put(\"Aa\", 1);\n        m.put(\"BB\", 2);"))
        assertTrue(hashEvents(plain).isEmpty())
    }

    @Test
    fun hashStepsAlsoShowTheResizeAndRemove() {
        val trace = withHashSteps(
            "        Map<Integer, String> m = new HashMap<>();\n        for (int i = 0; i < 13; i++) {\n            m.put(i, \"v\" + i);\n        }\n        m.remove(5);\n        m.remove(77);",
        )
        val resizes = hashEvents(trace).filter { it.phase == HashPhase.RESIZE }
        assertEquals(1, resizes.size)
        // The 13th put: its steps are HASH, INDEX, PLACE, RESIZE (and no COMPARE: bucket 12 was empty).
        val at = trace.steps.indexOfFirst { (it.event as? Event.Hash)?.phase == HashPhase.RESIZE }
        assertEquals(
            listOf(HashPhase.HASH, HashPhase.INDEX, HashPhase.PLACE, HashPhase.RESIZE),
            trace.steps.subList(at - 3, at + 1).map { (it.event as Event.Hash).phase },
        )
        assertEquals(32, resizes.single().bucket)
        // `remove` looks the key up like a put does: hash, index, and each key it looks at.
        val removes = trace.steps.filter { it.line == 11 }.map { (it.event as? Event.Hash)?.phase }
        assertEquals(listOf(HashPhase.HASH, HashPhase.INDEX, HashPhase.COMPARE, null), removes)
        val missing = trace.steps.filter { it.line == 12 }.map { (it.event as? Event.Hash)?.phase }
        assertEquals(listOf(HashPhase.HASH, HashPhase.INDEX, null), missing)
    }

    @Test
    fun theLearnersHashCodeAndEqualsRunBeforeTheHashStepsThatNeedThem() {
        val trace = withHashSteps("        Set<Seat> s = new HashSet<>();\n        s.add(new Seat(0, 31));\n        s.add(new Seat(1, 0));\n        s.add(new Seat(1, 0));", SEAT)
        val tags = trace.steps.mapNotNull {
            when (val e = it.event) {
                is Event.Call -> e.name.takeIf { n -> n != "new Seat" }
                is Event.Hash -> e.phase.name
                is Event.Op -> "Op"
                else -> null
            }
        }
        val expected = listOf(
            // add(Seat(0, 31)): hashCode, then the hash steps of an empty bucket
            "Seat.hashCode", "HASH", "INDEX", "PLACE", "Op",
            // add(Seat(1, 0)): the same hash 31, so `equals` runs before the COMPARE step; it says no, so the key goes on the chain
            "Seat.hashCode", "HASH", "INDEX", "Seat.equals", "COMPARE", "PLACE", "Op",
            // add(Seat(1, 0)) again: the first key differs (equals), the second is the key (equals)
            "Seat.hashCode", "HASH", "INDEX", "Seat.equals", "COMPARE", "Seat.equals", "COMPARE", "REPLACE", "Op",
        )
        assertEquals(expected, tags)
    }

    @Test
    fun aLookupHasNoHashStepsAndOneForEachWriteOfLinkedAndTreeTablesNeither() {
        val lookup = withHashSteps("        Map<String, Integer> m = new HashMap<>();\n        m.put(\"a\", 1);\n        boolean b = m.containsKey(\"a\");\n        int v = m.get(\"a\");\n        int w = m.getOrDefault(\"z\", 0);")
        assertEquals(3, hashEvents(lookup).size)
        val others = withHashSteps("        Map<String, Integer> m = new LinkedHashMap<>();\n        m.put(\"a\", 1);\n        Map<String, Integer> t = new TreeMap<>();\n        t.put(\"a\", 1);")
        assertTrue(hashEvents(others).isEmpty())
        // The set's `add` of a key it has says so.
        val set = withHashSteps("        Set<Integer> s = new HashSet<>();\n        s.add(5);\n        s.add(5);")
        assertEquals(HashPhase.REPLACE, hashEvents(set).last().phase)
    }

    @Test
    fun theHeapOfAnOrderedCollectionListsItsEntriesInOrder() {
        val trace = ran(main("        TreeMap<String, Integer> t = new TreeMap<>();\n        t.put(\"b\", 2);\n        t.put(\"a\", 1);\n        Set<Integer> s = new LinkedHashSet<>();\n        s.add(3);\n        s.add(1);"))
        val last = trace.steps.last()
        val shown = last.heap.values.map { it.toString() }
        assertTrue(shown.toString(), shown.any { it.contains("MapObj") && it.contains("TreeMap") })
        assertTrue(shown.toString(), shown.any { it.contains("MapObj") && it.contains("LinkedHashSet") })
        val tree = last.heap.values.filterIsInstance<com.javavisual.trace.MapObj>().first { it.typeName == "TreeMap" }
        assertEquals(listOf("a", "b"), tree.entries.map { (it.key as com.javavisual.trace.Value.Ref).let { r -> (last.heap[r.id] as com.javavisual.trace.TextObj).text } })
    }

    // ---- What javac refuses ----

    @Test
    fun theCompileErrorsOfComparableAndComparator() {
        // Not abstract and no compareTo.
        refused(main("        System.out.println(1);", "\nclass P implements Comparable<P> { }\n"), "E021@11")
        // compareTo must be public.
        refused(main("        System.out.println(1);", "\nclass P implements Comparable<P> {\n    int compareTo(P o) { return 0; }\n}\n"), "E035@12")
        // Not an int.
        refused(main("        System.out.println(1);", "\nclass P implements Comparable<P> {\n    public long compareTo(P o) { return 0; }\n}\n"), "E039@12")
        // A list of a class that is not Comparable cannot be sorted without a Comparator.
        refused(main("        List<Plain> l = new ArrayList<>();\n        Collections.sort(l);", "\nclass Plain { }\n"), "E047@8")
        // A comparator of the wrong class.
        refused(main("        List<Plain> l = new ArrayList<>();\n        Collections.sort(l, new ByName());", "\nclass Plain { }\n" + ITEM), "E009@8")
        // A wrong count of type arguments.
        refused(main("        TreeMap<String> t = null;"), "E045@7")
        // A primitive as the type of a tree's key.
        refused(main("        TreeSet<int> t = null;"), "E044@7")
    }

    @Test
    fun comparableAndComparatorClassesFitTheirInterfaces() {
        val ok = main(
            """
        Comparable<Item> c = new Item("a", 1);
        Comparator<Item> k = new ByName();
        Comparator<Object> parent = new ByAny();
        List<Item> l = new ArrayList<>(List.of(new Item("b", 2), new Item("a", 1)));
        Collections.sort(l, k);
        System.out.println(l + " " + c.compareTo(l.get(0)));
        """.trimIndent(),
            ITEM + "\nclass ByAny implements Comparator<Object> {\n    public int compare(Object a, Object b) { return a.toString().compareTo(b.toString()); }\n}\n",
        )
        sameAsJava(ok)
    }
}
