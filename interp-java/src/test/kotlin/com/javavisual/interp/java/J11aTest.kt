package com.javavisual.interp.java

import com.javavisual.trace.Event
import com.javavisual.trace.FrameState
import com.javavisual.trace.FuncObj
import com.javavisual.trace.Outcome
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.ScopeKind
import com.javavisual.trace.Trace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Level J11a: lambdas, functional interfaces, method references, anonymous classes (M50). The catalog's J11a cases are `CatalogTest`
 * and the programs of Days 139 to 141 are `J11aSpecTest`; this holds what they do not pin down. The JDK is the judge for what the
 * programs print and how they end; then the steps (rule 4.4) and the compile errors javac gives for lambdas.
 */
class J11aTest {
    private val runtime = JavaRuntime()

    private fun ran(source: String): Trace = when (val result = runtime.run(RunRequest(source))) {
        is RunResult.Ran -> result.trace
        is RunResult.Rejected -> throw AssertionError("rejected: ${result.diagnostics.map { it.code + " " + it.message + " @" + it.span.startLine }}\n$source")
    }

    private fun codes(source: String): List<String> = runtime.check(source).map { "${it.code}@${it.span.startLine}" }

    private fun lineOf(source: String, marker: String, nth: Int = 1): Int {
        var index = -1
        repeat(nth) {
            index = source.indexOf(marker, index + 1)
            assertTrue("'$marker' is not in\n$source", index >= 0)
        }
        return source.substring(0, index).count { it == '\n' } + 1
    }

    /** The interpreter and the JDK print the same and end the same way; every step has a narration and its frame is on its line. */
    private fun sameAsJava(source: String): Trace {
        val real = DifferentialRunner.run(source)
        val ours = ran(source)
        for ((i, step) in ours.steps.withIndex()) {
            assertEquals(i, step.index)
            assertTrue("step $i has no narration", step.narration.isNotBlank())
            assertEquals("step $i: the running frame is on the step's line\n$source", step.line, step.frames.last().line)
        }
        assertEquals(source, real.stdout, ours.stdout)
        assertEquals(source, real.exceptionType, (ours.outcome as? Outcome.Uncaught)?.typeName)
        if (real.exceptionType != null && real.exceptionType != "NullPointerException" && real.exceptionType != "ClassCastException") {
            assertEquals(source, real.exceptionMessage, (ours.outcome as Outcome.Uncaught).message)
        }
        return ours
    }

    private fun program(body: String, methods: String = "", classes: String = "", imports: String = "import java.util.*;\nimport java.util.function.*;\n\n") =
        "${imports}public class Main {\n$methods    public static void main(String[] args) {\n$body\n    }\n}\n$classes"

    private fun same(body: String, methods: String = "", classes: String = "", imports: String = "import java.util.*;\nimport java.util.function.*;\n\n") =
        sameAsJava(program(body, methods, classes, imports))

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

    // ---- What programs print ----

    @Test
    fun functionalInterfacesOfTheJdkRunTheirOneMethod() {
        same(
            """
        Predicate<String> empty = s -> s.isEmpty();
        Function<Integer, String> stars = n -> "*".repeat(n);
        BiFunction<Integer, Integer, Integer> add = (a, b) -> a + b;
        Supplier<String> hello = () -> "hello";
        Consumer<String> print = s -> System.out.println("got " + s);
        BiConsumer<String, Integer> two = (s, n) -> System.out.println(s + n);
        UnaryOperator<String> up = s -> s.toUpperCase();
        BinaryOperator<Integer> mul = (a, b) -> a * b;
        Runnable r = () -> System.out.println("run");
        System.out.println(empty.test("") + " " + empty.test("x"));
        System.out.println(stars.apply(4) + add.apply(2, 3) + hello.get());
        print.accept("it");
        two.accept("n=", 5);
        System.out.println(up.apply("abc") + mul.apply(6, 7));
        r.run();
        """,
        )
    }

    @Test
    fun aLambdaKeepsTheValuesItCapturedAndAMethodCanGiveOneBack() {
        same(
            """
        Function<Integer, Integer> f = times(3);
        Function<Integer, Integer> g = times(5);
        int base = 100;
        Supplier<Integer> s = () -> base + f.apply(2);
        System.out.println(f.apply(2) + " " + g.apply(2) + " " + s.get());
        Function<Integer, Function<Integer, Integer>> adder = a -> b -> a + b;
        System.out.println(adder.apply(3).apply(4));
        """,
            methods = "    static Function<Integer, Integer> times(int k) {\n        return n -> n * k;\n    }\n\n",
        )
    }

    @Test
    fun anAnonymousClassIsAnObjectThatImplementsTheInterface() {
        val source = program(
            """
        Greeter g = new Greeter() {
            private int count = 0;
            public String greet(String name) {
                count++;
                return "Hi " + name + " " + count;
            }
        };
        System.out.println(g.greet("a"));
        System.out.println(g.greet("b"));
        Comparator<String> byLength = new Comparator<String>() {
            public int compare(String a, String b) {
                return a.length() - b.length();
            }
        };
        List<String> words = new ArrayList<>(List.of("ccc", "a", "bb"));
        words.sort(byLength);
        System.out.println(words);
        """,
            classes = "interface Greeter {\n    String greet(String name);\n}\n",
        )
        val trace = sameAsJava(source)
        val news = trace.steps.filter { it.event is Event.New }
        assertEquals("two anonymous objects", 2, news.size)
        assertEquals("Main\$1", (news[0].event as Event.New).typeName)
        assertEquals("Main\$2", (news[1].event as Event.New).typeName)
        // The first class has a field with a starting value: an Assign right after New. The second has none: no step between New and the Declare.
        assertTrue(trace.steps[news[0].index + 1].event is Event.Assign)
        assertTrue(trace.steps[news[1].index + 1].event is Event.Declare)
    }

    @Test
    fun aClassOfTheProgramCanImplementAFunctionalInterface() {
        same(
            """
        Predicate<Integer> even = new Even();
        List<Integer> xs = new ArrayList<>(List.of(1, 2, 3, 4, 5, 6));
        xs.removeIf(even);
        System.out.println(xs);
        Runnable r = new Task();
        r.run();
        """,
            classes = "class Even implements Predicate<Integer> {\n    public boolean test(Integer n) {\n        return n % 2 == 0;\n    }\n}\n\n" +
                "class Task implements Runnable {\n    public void run() {\n        System.out.println(\"task\");\n    }\n}\n",
        )
    }

    @Test
    fun methodReferencesOfEveryKind() {
        same(
            """
        List<String> names = new ArrayList<>(List.of("bob", "al", "christine"));
        Function<String, Integer> len = String::length;
        BiFunction<Integer, Integer, Integer> big = Math::max;
        Function<Integer, Integer> sq = Main::square;
        Supplier<Pet> make = Pet::new;
        Function<String, Pet> named = Pet::new;
        Function<Pet, String> get = Pet::name;
        Main m = new Main();
        Function<Integer, Integer> viaObject = m::triple;
        names.forEach(System.out::println);
        System.out.println(len.apply("four") + " " + big.apply(3, 9) + " " + sq.apply(7) + " " + viaObject.apply(2));
        System.out.println(make.get().name() + named.apply("rex").name() + get.apply(new Pet("z")));
        Comparator<Integer> cmp = Integer::compare;
        System.out.println(cmp.compare(1, 2));
        BiFunction<String, String, Boolean> same = String::equals;
        System.out.println(same.apply("a", "a"));
        """,
            methods = "    static int square(int n) {\n        return n * n;\n    }\n\n    int triple(int n) {\n        return n * 3;\n    }\n\n",
            classes = "class Pet {\n    private String name;\n    Pet() {\n        name = \"none\";\n    }\n    Pet(String name) {\n        this.name = name;\n    }\n    String name() {\n        return name;\n    }\n}\n",
        )
    }

    @Test
    fun comparatorsAndTheirChains() {
        same(
            """
        List<Pet> pets = new ArrayList<>();
        pets.add(new Pet("bo", 3));
        pets.add(new Pet("al", 5));
        pets.add(new Pet("cy", 3));
        pets.add(new Pet("di", 5));
        pets.sort(Comparator.comparing(Pet::age));
        print(pets);
        pets.sort(Comparator.comparing(Pet::age).reversed());
        print(pets);
        pets.sort(Comparator.comparing(Pet::age).thenComparing(Pet::name));
        print(pets);
        pets.sort(Comparator.comparing(Pet::age).thenComparing(Pet::name, Comparator.reverseOrder()));
        print(pets);
        Collections.sort(pets, (a, b) -> a.name().compareTo(b.name()));
        print(pets);
        Collections.sort(pets, Collections.reverseOrder(Comparator.comparing(Pet::name)));
        print(pets);
        List<Integer> xs = new ArrayList<>(List.of(5, 1, 4));
        xs.sort(Comparator.naturalOrder());
        System.out.println(xs);
        xs.sort(Comparator.reverseOrder());
        System.out.println(xs);
        xs.sort(null);
        System.out.println(xs);
        Collections.sort(xs, Collections.reverseOrder());
        System.out.println(xs);
        """,
            methods = "    static void print(List<Pet> pets) {\n        for (Pet p : pets) {\n            System.out.print(p.name() + p.age() + \" \");\n        }\n        System.out.println();\n    }\n\n",
            classes = "class Pet {\n    private String name;\n    private int age;\n    Pet(String name, int age) {\n        this.name = name;\n        this.age = age;\n    }\n    String name() {\n        return name;\n    }\n    int age() {\n        return age;\n    }\n}\n",
        )
    }

    @Test
    fun collectionsTakeLambdas() {
        same(
            """
        List<Integer> xs = new ArrayList<>(List.of(1, 2, 3, 4, 5, 6));
        xs.removeIf(n -> n % 3 == 0);
        System.out.println(xs);
        xs.forEach(n -> System.out.print(n * 10 + ","));
        System.out.println();
        Map<String, Integer> ages = new HashMap<>();
        ages.put("a", 1);
        ages.put("b", 2);
        ages.forEach((k, v) -> System.out.println(k + "=" + v));
        Set<Integer> set = new HashSet<>(List.of(1, 2, 3));
        set.removeIf(n -> n > 1);
        System.out.println(set);
        int[] total = {0};
        xs.forEach(n -> total[0] += n);
        System.out.println(total[0]);
        TreeMap<String, Integer> byLength = new TreeMap<>((x, y) -> y.compareTo(x));
        byLength.put("a", 1);
        byLength.put("c", 3);
        byLength.put("b", 2);
        System.out.println(byLength);
        PriorityQueue<Integer> pq = new PriorityQueue<>((x, y) -> y - x);
        pq.add(1);
        pq.add(3);
        pq.add(2);
        System.out.println(pq.poll());
        """,
        )
    }

    @Test
    fun aLambdaCanUseFieldsAndThis() {
        same(
            """
        Counter c = new Counter();
        Runnable r = c.incrementer();
        r.run();
        r.run();
        System.out.println(c.count);
        System.out.println(LIMIT.test(3) + " " + LIMIT.test(30));
        """,
            methods = "    static Predicate<Integer> LIMIT = n -> n > 10;\n\n",
            classes = "class Counter {\n    int count = 0;\n    Runnable incrementer() {\n        return () -> count++;\n    }\n}\n",
        )
    }

    @Test
    fun aLambdaThatThrowsUnwindsItsFrame() {
        val source = program(
            """
        Function<Integer, Integer> half = n -> 10 / n;
        System.out.println(half.apply(5));
        System.out.println(half.apply(0));
        """,
        )
        val trace = sameAsJava(source)
        val last = trace.steps.last()
        assertTrue(last.event is Event.Unwind)
        val unwinds = trace.steps.filter { it.event is Event.Unwind }.map { (it.event as Event.Unwind).name }
        assertEquals(listOf("lambda", "main"), unwinds)
    }

    @Test
    fun aLambdaCanThrowAndTheCallerCanCatch() {
        same(
            """
        Supplier<Integer> bad = () -> { throw new IllegalStateException("boom"); };
        try {
            bad.get();
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
        Predicate<String> p = s -> s.length() > 2;
        try {
            p.test(null);
        } catch (NullPointerException e) {
            System.out.println("npe");
        }
        """,
        )
    }

    @Test
    fun lambdasWithBodiesAndLocalVariables() {
        same(
            """
        BinaryOperator<Integer> sumTo = (a, b) -> {
            int total = 0;
            for (int i = a; i <= b; i++) {
                total += i;
            }
            return total;
        };
        System.out.println(sumTo.apply(1, 10));
        Consumer<Integer> twice = n -> {
            for (int i = 0; i < 2; i++) {
                System.out.print(n);
            }
            System.out.println();
        };
        twice.accept(7);
        Function<String, String> shout = s -> {
            if (s.isEmpty()) {
                return "?";
            }
            return s.toUpperCase() + "!";
        };
        System.out.println(shout.apply("") + shout.apply("hey"));
        """,
        )
    }

    @Test
    fun anInterfaceOfTheProgramTakesLambdasAndAMethodUsesThem() {
        same(
            """
        Shape square = side -> side * side;
        Shape circle = side -> 3 * side * side;
        System.out.println(area(square, 4) + " " + area(circle, 2));
        Calc add = (a, b) -> a + b;
        System.out.println(add.apply(2, 3));
        Op nothing = () -> System.out.println("nothing");
        nothing.go();
        """,
            methods = "    static int area(Shape s, int side) {\n        return s.of(side);\n    }\n\n",
            classes = "interface Shape {\n    int of(int side);\n}\n\ninterface Calc {\n    int apply(int a, int b);\n}\n\ninterface Op {\n    void go();\n}\n",
        )
    }

    @Test
    fun aForEachVariableAndAnEffectivelyFinalLocalMayBeCaptured() {
        same(
            """
        List<Supplier<Integer>> list = new ArrayList<>();
        int[] xs = {1, 2, 3};
        for (int x : xs) {
            list.add(() -> x * 10);
        }
        int late;
        late = 7;
        Supplier<Integer> s = () -> late + 1;
        for (Supplier<Integer> f : list) {
            System.out.print(f.get() + " ");
        }
        System.out.println(s.get());
        """,
        )
    }

    // ---- Steps ----

    private fun callsNamed(trace: Trace, name: String) = trace.steps.filter { (it.event as? Event.Call)?.name == name }

    @Test
    fun aLambdaIsACallOfAFrameNamedLambdaOnItsOwnLine() {
        val source = program(
            """
        Predicate<Integer> big = n -> n > 10;
        System.out.println(big.test(15));
        """,
        )
        val trace = ran(source)
        val line = lineOf(source, "n -> n > 10")
        val call = callsNamed(trace, "lambda").single()
        assertEquals(line, call.line)
        assertEquals(listOf("main", "lambda"), call.frames.map { it.name })
        val ret = trace.steps.single { it.event is Event.Return && (it.event as Event.Return).name == "lambda" }
        assertEquals(line, ret.line)
        assertEquals(FrameState.RETURNING, ret.frames.last().state)
        // Making the lambda is part of the Declare: no step of its own.
        assertEquals(listOf("Start", "Declare", "Call", "Return", "Print", "End"), trace.steps.map { it.event::class.simpleName })
    }

    @Test
    fun aLambdaFrameHoldsItsCapturedVariablesAndTheHeapHoldsAFuncObj() {
        val source = program(
            """
        int limit = 10;
        Predicate<Integer> big = n -> n > limit;
        System.out.println(big.test(15));
        """,
        )
        val trace = ran(source)
        val call = callsNamed(trace, "lambda").single()
        val scopes = call.frames.last().scopes
        assertEquals(listOf(ScopeKind.PARAMETERS, ScopeKind.LAMBDA), scopes.map { it.kind })
        assertEquals(listOf("limit"), scopes[1].variables.map { it.name })
        val declare = trace.steps.first { (it.event as? Event.Declare)?.loc?.toString()?.contains("big") == true }
        val func = declare.heap.values.filterIsInstance<FuncObj>().single()
        assertEquals(listOf("limit"), func.captured.map { it.name })
    }

    @Test
    fun aMethodReferenceRunsTheMethodWithNoLambdaFrame() {
        val source = program(
            """
        Function<Integer, Integer> f = Main::square;
        System.out.println(f.apply(4));
        Function<String, Integer> len = String::length;
        System.out.println(len.apply("abc"));
        """,
            methods = "    static int square(int n) {\n        return n * n;\n    }\n\n",
        )
        val trace = sameAsJava(source)
        assertTrue(callsNamed(trace, "lambda").isEmpty())
        val call = callsNamed(trace, "square").single()
        assertEquals(listOf("main", "square"), call.frames.map { it.name })
        // Declare, Call, Return, Print for the first; Declare and Print for the second (a library method has no frame).
        assertEquals(
            listOf("Start", "Declare", "Call", "Return", "Print", "Declare", "Print", "End"),
            trace.steps.map { it.event::class.simpleName },
        )
    }

    @Test
    fun aSortCallsTheComparatorsLambdaInTheJdksOrder() {
        val source = program(
            """
        List<Integer> xs = new ArrayList<>(List.of(3, 1, 2));
        xs.sort((a, b) -> a - b);
        System.out.println(xs);
        """,
        )
        val trace = sameAsJava(source)
        // The JDK's TimSort on 3 values: compare(1, 3) finds a descending run of two, which is turned round; then the binary insertion
        // of 2 compares it with 3 and with 1 (compare(2, 1) was made once already, to end the run): four calls, then one Op.
        assertEquals(4, callsNamed(trace, "lambda").size)
        val sort = trace.steps.single { it.event is Event.Op }
        assertTrue(sort.index > callsNamed(trace, "lambda").last().index)
    }

    // ---- Compile errors ----

    @Test
    fun aLambdaCannotUseALocalThatChanges() {
        refused(
            program(
                """
        int count = 0;
        Runnable r = () -> System.out.println(count);
        count++;
        r.run();
        """,
            ),
            "E024" to "println(count)",
        )
        refused(
            program(
                """
        int total = 0;
        int[] xs = {1, 2};
        for (int x : xs) {
            Runnable r = () -> total += x;
        }
        """,
            ),
            "E024" to "total += x",
        )
        refused(
            program(
                """
        for (int i = 0; i < 3; i++) {
            Runnable r = () -> System.out.println(i);
        }
        """,
            ),
            "E024" to "println(i)",
        )
        val hint = runtime.check(
            program("        int n = 1;\n        Supplier<Integer> s = () -> n;\n        n = 2;\n"),
        ).single()
        assertEquals("n changes on line 8.", hint.hint)
    }

    /** M52: a local that a loop gives a value in every round is not effectively final, as javac says (each program checked with javac 21). */
    @Test
    fun aLambdaCannotUseALocalThatALoopGivesAValueAgain() {
        refused(
            program(
                """
        int x;
        for (int i = 0; i < 3; i++) {
            x = i;
            Supplier<Integer> s = () -> x;
        }
        """,
            ),
            "E024" to "() -> x",
        )
        // The lambda may stand after the loop: the variable was still given a value in each round.
        refused(
            program(
                """
        int x;
        do {
            x = 2;
        } while (x < 0);
        Supplier<Integer> s = () -> x;
        """,
            ),
            "E024" to "() -> x",
        )
        refused(
            program(
                """
        int x;
        for (int i = 0; i < 3; i++) {
            x = i;
            Supplier<Integer> s = () -> x;
            continue;
        }
        """,
            ),
            "E024" to "() -> x",
        )
        val hint = runtime.check(
            program("        int x;\n        while (true) {\n            x = 1;\n            Supplier<Integer> s = () -> x;\n            if (x > 5) break;\n        }\n"),
        ).single()
        assertEquals("x changes on line 8.", hint.hint)
    }

    @Test
    fun aLoopThatEndsRightAfterTheFirstValueOrKeepsItsOwnLocalIsFine() {
        accepted(
            program(
                """
        int x;
        while (true) {
            x = 1;
            Supplier<Integer> s = () -> x;
            break;
        }
        int[] xs = {1, 2};
        for (int v : xs) {
            int y;
            y = v;
            Supplier<Integer> t = () -> y;
            System.out.println(t.get());
        }
        int z;
        for (int i = 0; i < 3; i++) {
            if (i == 1) {
                z = i;
                Supplier<Integer> u = () -> z;
                System.out.println(u.get());
                break;
            }
        }
        """,
            ),
        )
    }

    @Test
    fun aVariableAssignedOnceOrNeverChangedMayBeCaptured() {
        accepted(
            program(
                """
        int a = 1;
        int b;
        b = 2;
        final int c = 3;
        int d;
        if (a > 0) {
            d = 4;
        } else {
            d = 5;
        }
        Supplier<Integer> s = () -> a + b + c + d;
        System.out.println(s.get());
        """,
            ),
        )
    }

    @Test
    fun aLambdaWithTheWrongNumberOfNamesIsTold() {
        refused(
            program("        Predicate<Integer> p = (a, b) -> a > b;\n"),
            "E050" to "(a, b)",
        )
        refused(
            program("        Runnable r = x -> System.out.println(x);\n"),
            "E050" to "x ->",
        )
    }

    @Test
    fun aLambdaNeedsAnInterfaceWithOneMethod() {
        refused(
            program("        Object o = () -> 5;\n"),
            "E052" to "() -> 5",
        )
        refused(
            program("        String s = n -> n;\n"),
            "E052" to "n -> n",
        )
    }

    @Test
    fun aChainThatStartsWithALambdaNeedsTheTypeOfItsValue() {
        refused(
            program(
                """
        List<Integer> xs = new ArrayList<>(List.of(3, 12, 21));
        xs.sort(Comparator.comparing(n -> n % 10).thenComparing(Comparator.naturalOrder()));
        """,
            ),
            "E051" to "n -> n % 10",
        )
        accepted(
            program(
                """
        List<Integer> xs = new ArrayList<>(List.of(3, 12, 21));
        xs.sort(Comparator.comparing((Integer n) -> n % 10).thenComparing(Comparator.naturalOrder()));
        Comparator<Integer> c = Comparator.comparing(n -> n % 10);
        xs.sort(Comparator.comparing(n -> n % 10));
        System.out.println(xs);
        """,
            ),
        )
    }

    @Test
    fun aLambdaThatGivesNothingBackMustBeAStatement() {
        refused(
            program("        Consumer<Integer> c = n -> n + 1;\n"),
            "E053" to "n + 1",
        )
        accepted(program("        Consumer<Integer> c = n -> System.out.println(n);\n        List<Integer> xs = new ArrayList<>();\n        Consumer<Integer> add = n -> xs.add(n);\n"))
    }

    @Test
    fun aLambdaBodyIsCheckedLikeAnyOtherCode() {
        refused(
            program("        Function<Integer, String> f = n -> n + 1;\n"),
            "E003" to "n + 1",
        )
        refused(
            program("        Predicate<String> p = s -> s.size() > 2;\n"),
            "E018" to "size()",
        )
        refused(
            program("        Function<Integer, Integer> f = n -> {\n            int k = n;\n        };\n"),
            "E006" to "};",
        )
    }

    @Test
    fun aMethodReferenceThatFitsNothingIsTold() {
        refused(
            program("        Function<String, Integer> f = String::size;\n"),
            "E054" to "String::size",
        )
    }

    @Test
    fun aLambdaCannotRedeclareALocalOfTheMethod() {
        refused(
            program("        int n = 1;\n        Function<Integer, Integer> f = n -> n + 1;\n"),
            "E004" to "n -> n + 1",
        )
    }

    @Test
    fun theFunctionalInterfacesNeedTheirImports() {
        val body = "        Function<Integer, Integer> f = n -> n + 1;\n"
        val source = "public class Main {\n    public static void main(String[] args) {\n$body    }\n}\n"
        val found = runtime.check(source)
        assertEquals(listOf("E029"), found.map { it.code })
        assertEquals("Add import java.util.function.Function; above the class.", found.single().hint)
        accepted("import java.util.function.Function;\n\n$source")
        accepted("import java.util.function.*;\n\n$source")
        accepted("public class Main {\n    public static void main(String[] args) {\n        Runnable r = () -> System.out.println(1);\n        r.run();\n    }\n}\n")
        accepted("public class Main {\n    public static void main(String[] args) {\n        java.util.function.Function<Integer, Integer> f = n -> n + 1;\n    }\n}\n")
    }

    @Test
    fun aLambdaForAnInterfaceWithADefaultMethodIsNotSupportedYet() {
        val diagnostics = runtime.check(
            "public class Main {\n    public static void main(String[] args) {\n        Rule r = n -> n > 2;\n    }\n}\n" +
                "interface Rule {\n    boolean ok(int n);\n    default String describe() {\n        return \"rule\";\n    }\n}\n",
        )
        assertEquals("Not supported yet: a lambda for an interface that has a default method.", diagnostics.single().message)
    }

    @Test
    fun theClassOfAnAnonymousObjectUsesTheStaticMembersAroundIt() {
        same(
            """
        Runnable r = new Runnable() {
            public void run() {
                System.out.println(total + twice(4));
            }
        };
        r.run();
        """,
            methods = "    static int total = 5;\n\n    static int twice(int x) {\n        return 2 * x;\n    }\n\n",
        )
        val diagnostics = runtime.check(
            program(
                """
        int local = 3;
        Runnable r = new Runnable() {
            public void run() {
                System.out.println(local);
            }
        };
        """,
            ),
        )
        assertEquals("Not supported yet: an anonymous class that uses a variable of the method around it, or a field of the object around it.", diagnostics.single().message)
    }

    @Test
    fun lambdasInTheBranchesOfAConditionalAndInInitializers() {
        same(
            """
        boolean flag = BY_LENGTH.compare("a", "bb") < 0;
        Runnable q = flag ? () -> System.out.println("yes") : () -> System.out.println("no");
        q.run();
        System.out.println(BY_LENGTH.compare("aa", "b") + " " + fact.apply(5));
        """,
            methods = "    static final Comparator<String> BY_LENGTH = (a, b) -> a.length() - b.length();\n\n" +
                "    static Function<Integer, Integer> fact = n -> n <= 1 ? 1 : n * Main.fact.apply(n - 1);\n\n",
        )
    }

    @Test
    fun generalProgramsAreStillAccepted() {
        accepted(program("        Function<Integer, Integer> f = n -> n + 1;\n        System.out.println(f.apply(1));\n"))
        assertEquals(Outcome.Normal, ran(program("        Runnable r = () -> {};\n        r.run();\n")).outcome)
    }
}
