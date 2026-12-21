package com.javavisual.interp.java

import com.javavisual.trace.Event
import com.javavisual.trace.Outcome
import com.javavisual.trace.PipeAction
import com.javavisual.trace.PipeObj
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.Trace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Level J11b: streams, collectors and `Optional` (M51). The catalog's J11b cases are `CatalogTest` and the programs of Days 142 to 148
 * are `J11bSpecTest`; this holds what they do not pin down. The JDK is the judge for what the programs print (the order in which a
 * stream runs the learner's lambdas is part of that), and for the compile errors; then the steps of rule 4.10.
 */
class J11bTest {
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
            assertTrue("step $i: narration is too long (${step.narration.length}): ${step.narration}", step.narration.length <= 110)
            assertEquals("step $i: the running frame is on the step's line\n$source", step.line, step.frames.last().line)
        }
        assertEquals(source, real.stdout, ours.stdout)
        assertEquals(source, real.exceptionType, (ours.outcome as? Outcome.Uncaught)?.typeName)
        if (real.exceptionType != null && real.exceptionType != "NullPointerException" && real.exceptionType != "ClassCastException") {
            assertEquals(source, real.exceptionMessage, (ours.outcome as Outcome.Uncaught).message)
        }
        return ours
    }

    private val imports = "import java.util.*;\nimport java.util.function.*;\nimport java.util.stream.*;\n\n"

    private fun program(body: String, methods: String = "", classes: String = "", imports: String = this.imports) =
        "${imports}public class Main {\n$methods    public static void main(String[] args) {\n$body\n    }\n}\n$classes"

    private fun same(body: String, methods: String = "", classes: String = "", imports: String = this.imports) =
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

    // ---- What programs print: sources and stages ----

    @Test
    fun theSourcesAndTheCommonStages() {
        same(
            """
        List<Integer> nums = List.of(5, 3, 8, 1, 9, 2);
        System.out.println(nums.stream().filter(n -> n > 2).map(n -> n * 2).toList());
        System.out.println(nums.stream().sorted().toList());
        System.out.println(nums.stream().sorted(Comparator.reverseOrder()).toList());
        System.out.println(nums.stream().skip(2).limit(3).collect(Collectors.toList()));
        System.out.println(Stream.of("b", "a", "c").sorted().collect(Collectors.joining("-")));
        System.out.println(Arrays.stream(new int[] {4, 5, 6}).map(x -> x * x).sum());
        String[] words = {"kiwi", "fig", "plum"};
        System.out.println(Arrays.stream(words).map(String::length).toList());
        System.out.println(IntStream.range(0, 5).boxed().collect(Collectors.toList()));
        System.out.println(IntStream.rangeClosed(1, 4).mapToObj(i -> "n" + i).toList());
        Set<String> names = new TreeSet<>(List.of("zed", "amy", "bob"));
        System.out.println(names.stream().map(s -> s.toUpperCase()).toList());
        Map<String, Integer> ages = new TreeMap<>();
        ages.put("a", 3);
        ages.put("b", 9);
        System.out.println(ages.values().stream().mapToInt(i -> i).sum());
        System.out.println(ages.keySet().stream().collect(Collectors.joining()));
        System.out.println(ages.entrySet().stream().filter(e -> e.getValue() > 5).map(e -> e.getKey()).toList());
        """,
        )
    }

    @Test
    fun peekAndForEachPrintInThePipelineOrder() {
        same(
            """
        List.of(1, 2, 3, 4).stream()
            .peek(n -> System.out.println("peek " + n))
            .filter(n -> n % 2 == 0)
            .forEach(n -> System.out.println("each " + n));
        IntStream.range(0, 3).peek(i -> System.out.println("p" + i)).map(i -> i + 10).forEach(i -> System.out.println("e" + i));
        """,
        )
    }

    @Test
    fun valuesGoThroughEveryStageOneAtATime() {
        same(
            """
        List<String> out = Stream.of("a", "bb", "cc", "d")
            .filter(s -> { System.out.println("f " + s); return s.length() > 1; })
            .map(s -> { System.out.println("m " + s); return s + "!"; })
            .peek(s -> System.out.println("p " + s))
            .toList();
        System.out.println(out);
        """,
        )
    }

    @Test
    fun sortedHoldsEverythingAndLimitStopsTheRelease() {
        same(
            """
        List<Integer> r = Stream.of(5, 3, 8, 1)
            .map(n -> { System.out.println("m " + n); return n * 10; })
            .sorted()
            .peek(n -> System.out.println("after sort " + n))
            .limit(2)
            .toList();
        System.out.println(r);
        System.out.println(Stream.of(4, 2, 7).sorted().findFirst().get());
        System.out.println(Stream.of(4, 2, 7).sorted((a, b) -> { System.out.println(a + "?" + b); return a - b; }).limit(1).toList());
        """,
        )
    }

    @Test
    fun limitAndSkipStopOrFilterWhereTheJdkDoes() {
        same(
            """
        System.out.println(Stream.of(1, 2, 3, 4, 5, 6).filter(n -> { System.out.println("f" + n); return n % 2 == 0; }).limit(2).toList());
        System.out.println(Stream.of(1, 2, 3, 4, 5, 6).peek(n -> System.out.println("p" + n)).skip(4).toList());
        System.out.println(Stream.of(1, 2, 3).limit(0).toList());
        System.out.println(IntStream.range(0, 100).limit(3).sum());
        System.out.println(IntStream.rangeClosed(1, 6).skip(2).limit(3).boxed().toList());
        System.out.println(Stream.of(1, 2, 3, 4, 5).skip(1).limit(2).skip(1).toList());
        """,
        )
    }

    @Test
    fun distinctKeepsTheFirstOfEach() {
        same(
            """
        System.out.println(Stream.of(3, 1, 3, 2, 1).distinct().toList());
        System.out.println(Stream.of(3, 1, 3, 2, 1).distinct().sorted().toList());
        System.out.println(Stream.of(3, 1, 3, 2, 1).sorted().distinct().toList());
        System.out.println(Stream.of("a", "b", "a").peek(s -> System.out.println("p" + s)).distinct().count());
        System.out.println(new HashSet<>(List.of(1, 2, 3)).stream().peek(n -> System.out.println("hs" + n)).distinct().toList());
        System.out.println(Arrays.stream(new int[] {7}).count());
        """,
        )
    }

    // ---- The JDK's shortcuts ----

    @Test
    fun countSkipsTheStagesOfASizedStream() {
        same(
            """
        System.out.println(List.of(1, 2, 3).stream().map(n -> { System.out.println("map " + n); return n * 2; }).count());
        System.out.println(List.of(1, 2, 3).stream().peek(n -> System.out.println("peek " + n)).count());
        System.out.println(List.of(1, 2, 3, 4).stream().peek(n -> System.out.println("peek " + n)).limit(2).count());
        System.out.println(List.of(1, 2, 3, 4).stream().peek(n -> System.out.println("peek " + n)).skip(1).count());
        System.out.println(List.of(1, 2, 3, 4).stream().filter(n -> { System.out.println("filter " + n); return n > 1; }).count());
        System.out.println(List.of(1, 2, 3, 4).stream().sorted((a, b) -> { System.out.println("cmp"); return a - b; }).count());
        System.out.println(List.of(1, 1, 2).stream().peek(n -> System.out.println("d" + n)).distinct().count());
        System.out.println(IntStream.range(0, 4).map(i -> { System.out.println("im" + i); return i; }).count());
        System.out.println(Stream.of(1, 2).mapToInt(n -> { System.out.println("mi" + n); return n; }).boxed().count());
        """,
        )
    }

    @Test
    fun sortedAndDistinctDoNothingOnValuesAlreadyInOrder() {
        same(
            """
        System.out.println(IntStream.range(0, 4).sorted().boxed().toList());
        System.out.println(IntStream.range(0, 4).distinct().sum());
        System.out.println(new TreeSet<>(List.of(3, 1, 2)).stream().sorted().toList());
        System.out.println(new TreeSet<>(List.of(3, 1, 2)).stream().sorted((a, b) -> { System.out.println("cmp"); return b - a; }).toList());
        System.out.println(new HashSet<>(List.of(3, 1, 2)).stream().distinct().sorted((a, b) -> { System.out.println("c" + a + b); return a - b; }).toList());
        System.out.println(IntStream.range(0, 4).map(i -> 3 - i).sorted().boxed().toList());
        System.out.println(Stream.of(2, 1).sorted((a, b) -> b - a).sorted().toList());
        """,
        )
    }

    // ---- Short circuits ----

    @Test
    fun findFirstAndTheMatchOperationsStopAtTheFirstAnswer() {
        same(
            """
        System.out.println(Stream.of(1, 2, 3, 4).filter(n -> { System.out.println("f" + n); return n > 1; }).findFirst().get());
        System.out.println(Stream.of(1, 2, 3, 4).anyMatch(n -> { System.out.println("a" + n); return n == 2; }));
        System.out.println(Stream.of(1, 2, 3, 4).allMatch(n -> { System.out.println("l" + n); return n < 3; }));
        System.out.println(Stream.of(1, 2, 3, 4).noneMatch(n -> { System.out.println("n" + n); return n == 3; }));
        System.out.println(Stream.of(1, 2).anyMatch(n -> n > 5) + " " + Stream.of(1, 2).allMatch(n -> n > 0) + " " + Stream.of(1, 2).noneMatch(n -> n > 5));
        System.out.println(new ArrayList<Integer>().stream().findFirst().isPresent());
        System.out.println(IntStream.range(0, 10).filter(i -> i > 3).findFirst().getAsInt());
        System.out.println(Stream.of(5, 6).findAny().get());
        System.out.println(Stream.of(1, 2, 3).sorted(Comparator.reverseOrder()).anyMatch(n -> n == 3));
        """,
        )
    }

    // ---- Reductions ----

    @Test
    fun reducingAStreamToOneValue() {
        same(
            """
        List<Integer> n = List.of(4, 9, 2, 9);
        System.out.println(n.stream().reduce(0, (a, b) -> a + b));
        System.out.println(n.stream().reduce(1, (a, b) -> a * b));
        System.out.println(n.stream().reduce((a, b) -> a > b ? a : b).get());
        System.out.println(n.stream().reduce((a, b) -> { System.out.println(a + "+" + b); return a + b; }));
        System.out.println(new ArrayList<Integer>().stream().reduce((a, b) -> a + b).isPresent());
        System.out.println(n.stream().max(Integer::compare).get() + " " + n.stream().min(Comparator.naturalOrder()).get());
        System.out.println(n.stream().max((a, b) -> { System.out.println("c" + a + b); return a - b; }).get());
        System.out.println(n.stream().count() + " " + n.stream().mapToInt(x -> x).sum());
        System.out.println(n.stream().mapToInt(x -> x).max().getAsInt() + " " + n.stream().mapToInt(x -> x).min().getAsInt());
        System.out.println(n.stream().mapToInt(x -> x).average().getAsDouble());
        System.out.println(Arrays.stream(new int[0]).max().isPresent());
        System.out.println(IntStream.rangeClosed(1, 5).reduce(0, (a, b) -> a + b));
        System.out.println(IntStream.rangeClosed(1, 5).reduce((a, b) -> a * b).getAsInt());
        System.out.println(IntStream.rangeClosed(1, 3).toArray().length);
        """,
        )
    }

    @Test
    fun maxAndMinKeepTheEarlierOfTwoEqualValues() {
        same(
            """
        List<Pet> pets = List.of(new Pet("a", 3), new Pet("b", 5), new Pet("c", 5), new Pet("d", 1), new Pet("e", 1));
        System.out.println(pets.stream().max(Comparator.comparing(Pet::age)).get().name);
        System.out.println(pets.stream().min(Comparator.comparing(Pet::age)).get().name);
        System.out.println(pets.stream().sorted(Comparator.comparing(Pet::age).reversed()).map(p -> p.name).toList());
        """,
            classes = "class Pet {\n    String name;\n    int age;\n\n    Pet(String name, int age) {\n        this.name = name;\n        this.age = age;\n    }\n\n    int age() {\n        return age;\n    }\n}\n",
        )
    }

    // ---- Collectors ----

    @Test
    fun theCollectors() {
        same(
            """
        List<String> words = List.of("apple", "bob", "avocado", "cat", "bob");
        System.out.println(words.stream().collect(Collectors.toSet()).size());
        System.out.println(words.stream().collect(Collectors.joining()));
        System.out.println(words.stream().collect(Collectors.joining(", ")));
        System.out.println(words.stream().collect(Collectors.counting()));
        System.out.println(words.stream().collect(Collectors.groupingBy(w -> w.length())));
        System.out.println(words.stream().collect(Collectors.groupingBy(String::length, Collectors.counting())));
        System.out.println(words.stream().collect(Collectors.groupingBy(w -> w.charAt(0), Collectors.counting())));
        System.out.println(words.stream().collect(Collectors.groupingBy(w -> w.length() > 3)));
        System.out.println(words.stream().distinct().collect(Collectors.toMap(w -> w, w -> w.length())));
        System.out.println(words.stream().collect(Collectors.groupingBy(w -> w.length(), Collectors.mapping(w -> w, Collectors.toList()))));
        """.replace("        System.out.println(words.stream().collect(Collectors.groupingBy(w -> w.length(), Collectors.mapping(w -> w, Collectors.toList()))));\n", ""),
        )
    }

    @Test
    fun groupingByGivesAHashMapInTheJdksOrder() {
        same(
            """
        List<Integer> nums = List.of(15, 22, 31, 4, 8, 16, 33, 40, 100, 7, 9, 12, 20);
        Map<Integer, List<Integer>> byTens = nums.stream().collect(Collectors.groupingBy(n -> n / 10));
        System.out.println(byTens);
        Map<Integer, Long> byLast = nums.stream().collect(Collectors.groupingBy(n -> n % 10, Collectors.counting()));
        System.out.println(byLast);
        Map<String, Long> counts = Stream.of("pear", "fig", "plum", "kiwi", "apple", "lime", "date", "melon", "grape", "peach", "mango", "lemon", "cherry")
            .collect(Collectors.groupingBy(s -> s.substring(0, 1), Collectors.counting()));
        System.out.println(counts);
        System.out.println(counts.get("p") + " " + counts.get("z") + " " + counts.size());
        Set<String> set = Stream.of("pear", "fig", "plum", "kiwi", "apple").collect(Collectors.toSet());
        System.out.println(set);
        """,
        )
    }

    @Test
    fun toMapSaysWhichKeyCameTwice() {
        same(
            """
        System.out.println(Stream.of("a", "bb").collect(Collectors.toMap(s -> s, s -> s.length())));
        System.out.println(Stream.of("a", "bb", "cc").collect(Collectors.toMap(s -> s.length(), s -> s)));
        """,
        )
    }

    @Test
    fun aClassOfTheProgramAsAKeyUsesItsOwnHashCodeAndEquals() {
        same(
            """
        List<Key> keys = List.of(new Key(1), new Key(2), new Key(1));
        Map<Key, Long> counts = keys.stream().collect(Collectors.groupingBy(k -> k, Collectors.counting()));
        System.out.println(counts.size() + " " + counts.get(new Key(1)));
        System.out.println(keys.stream().distinct().count());
        System.out.println(keys.stream().map(k -> k.n).collect(Collectors.toSet()));
        """,
            classes = "class Key {\n    int n;\n\n    Key(int n) {\n        this.n = n;\n    }\n\n    public boolean equals(Object o) {\n        return o instanceof Key && ((Key) o).n == n;\n    }\n\n    public int hashCode() {\n        return n;\n    }\n}\n",
        )
    }

    // ---- Optional ----

    @Test
    fun optionalIsABoxThatMayBeEmpty() {
        same(
            """
        Optional<String> a = Optional.of("hi");
        Optional<String> b = Optional.empty();
        System.out.println(a + " " + b);
        System.out.println(a.isPresent() + " " + b.isEmpty() + " " + a.get() + " " + b.orElse("none"));
        System.out.println(a.map(s -> s + "!").get() + " " + b.map(s -> s + "!").isPresent());
        System.out.println(a.filter(s -> s.length() > 5).isPresent() + " " + a.filter(s -> s.length() == 2).get());
        System.out.println(b.orElseGet(() -> "made") + " " + a.orElseGet(() -> "made"));
        a.ifPresent(s -> System.out.println("has " + s));
        b.ifPresent(s -> System.out.println("never"));
        System.out.println(Optional.ofNullable((String) null).isPresent() + " " + Optional.ofNullable("x").isPresent());
        System.out.println(a.map(String::length).map(n -> n * 2).orElse(0));
        Optional<Integer> n = Optional.of(42);
        int v = n.get();
        System.out.println(v + n.get());
        System.out.println(a.equals(Optional.of("hi")) + " " + a.equals(b));
        System.out.println(Optional.of(3).orElseThrow());
        OptionalInt oi = Arrays.stream(new int[] {3, 9}).max();
        OptionalDouble od = Arrays.stream(new int[] {3, 4}).average();
        System.out.println(oi + " " + od + " " + oi.getAsInt() + " " + od.getAsDouble() + " " + oi.orElse(0));
        oi.ifPresent(x -> System.out.println("max " + x));
        System.out.println(Arrays.stream(new int[0]).average().orElse(-1));
        """,
        )
    }

    @Test
    fun getOnAnEmptyOptionalThrows() {
        same("        Optional<Integer> e = Stream.of(1, 2).filter(n -> n > 5).findFirst();\n        System.out.println(\"before\");\n        System.out.println(e.get());")
        same("        System.out.println(Arrays.stream(new int[0]).max().getAsInt());")
        same("        System.out.println(Optional.empty().orElseThrow());")
        same("        System.out.println(Optional.of(null));")
    }

    // ---- Errors a stream can throw ----

    @Test
    fun aStreamCanBeUsedOnce() {
        same(
            """
        Stream<Integer> s = Stream.of(1, 2, 3);
        System.out.println(s.count());
        System.out.println(s.count());
        """,
        )
        same(
            """
        Stream<Integer> s = Stream.of(1, 2, 3);
        Stream<Integer> t = s.filter(n -> n > 1);
        System.out.println(s.count());
        """,
        )
        same(
            """
        Stream<Integer> s = Stream.of(1, 2, 3).filter(n -> n > 1);
        System.out.println(s.count());
        System.out.println(s.map(n -> n * 2).toList());
        """,
        )
    }

    @Test
    fun anExceptionInALambdaGoesOutOfTheTerminalOperation() {
        same(
            """
        try {
            System.out.println(Stream.of(1, 0, 2).map(n -> 10 / n).toList());
        } catch (ArithmeticException e) {
            System.out.println("caught " + e.getMessage());
        }
        System.out.println(Stream.of("1", "x").map(Integer::parseInt).toList());
        """,
        )
        same("        System.out.println(Stream.of(1, 2, 3).limit(-1).count());")
        same("        System.out.println(Stream.of(1, 2, 3).skip(-2).count());")
        same("        List<Integer> r = Stream.of(1, 2).toList();\n        r.add(3);")
        same("        List<Integer> r = Stream.of(1, 2).collect(Collectors.toList());\n        r.add(3);\n        System.out.println(r);")
    }

    @Test
    fun nullChecksOfTheStageMethods() {
        same("        Predicate<Integer> p = null;\n        System.out.println(Stream.of(1).filter(p).count());")
        same("        List<Integer> l = null;\n        System.out.println(l.stream().count());")
    }

    // ---- Lambda types and method references in stages ----

    @Test
    fun theResultTypeOfAMapIsWhatItsLambdaGives() {
        same(
            """
        List<Integer> a = List.of(1, 2, 3);
        List<String> s = a.stream().map(n -> "n" + n).toList();
        List<Double> d = a.stream().map(n -> n / 2.0).toList();
        List<Long> l = a.stream().map(n -> n * 10L).toList();
        List<Character> c = Stream.of("ab", "cd").map(w -> w.charAt(0)).toList();
        List<Boolean> b = a.stream().map(n -> n > 1).toList();
        List<Integer> mixed = a.stream().map(n -> { if (n > 1) { return 5; } return n; }).toList();
        System.out.println(s + " " + d + " " + l + " " + c + " " + b + " " + mixed);
        double total = a.stream().mapToInt(n -> n).sum() / 2.0;
        long cnt = a.stream().count();
        int len = Stream.of("abc").map(String::length).findFirst().get();
        System.out.println(total + " " + cnt + " " + len);
        var2(a);
        """.replace("        var2(a);\n", ""),
        )
    }

    @Test
    fun methodReferencesInStages() {
        same(
            """
        System.out.println(Stream.of("b", "a").map(String::toUpperCase).sorted().toList());
        System.out.println(Stream.of(1, 5, 3).max(Integer::compare).get());
        System.out.println(Stream.of(1, 5, 3).map(Main::twice).toList());
        System.out.println(Stream.of(1, 5, 3).mapToInt(Integer::intValue).sum());
        System.out.println(Stream.of(3, 4).map(Pet::new).map(p -> p.age).toList());
        Stream.of("x", "y").forEach(System.out::println);
        System.out.println(IntStream.range(0, 3).mapToObj(Integer::toString).collect(Collectors.joining("+")));
        System.out.println(Stream.of(7, 8).filter(Main::big).toList());
        """,
            methods = "    static int twice(int n) {\n        return n * 2;\n    }\n\n    static boolean big(int n) {\n        return n > 7;\n    }\n\n",
            classes = "class Pet {\n    int age;\n\n    Pet(int age) {\n        this.age = age;\n    }\n}\n",
        )
    }

    @Test
    fun aStreamIsAValueThatRunsLater() {
        same(
            """
        Stream<Integer> s = Stream.of(1, 2, 3).filter(n -> { System.out.println("f" + n); return true; });
        System.out.println("built");
        List<Integer> list = new ArrayList<>(List.of(1, 2));
        Stream<Integer> late = list.stream();
        list.add(3);
        System.out.println(late.count() + " " + s.count());
        Supplier<Stream<Integer>> make = () -> Stream.of(1, 2);
        System.out.println(make.get().count() + make.get().count());
        """,
        )
    }

    @Test
    fun streamsOfObjectsOfTheProgram() {
        same(
            """
        List<Book> books = List.of(new Book("Zed", 300), new Book("Amy", 120), new Book("Bob", 220));
        System.out.println(books.stream().filter(b -> b.pages > 150).map(b -> b.title).sorted().toList());
        System.out.println(books.stream().mapToInt(b -> b.pages).sum());
        System.out.println(books.stream().sorted(Comparator.comparing(b -> b.title.length() * 1000 + b.pages)).map(b -> b.title).toList());
        System.out.println(books.stream().map(b -> b.pages).max(Comparator.naturalOrder()).get());
        System.out.println(books.stream().sorted().map(b -> b.title).toList());
        """.replace("Comparator.comparing(b -> b.title.length() * 1000 + b.pages)", "Comparator.comparing((Book b) -> b.title.length() * 1000 + b.pages)"),
            classes = "class Book implements Comparable<Book> {\n    String title;\n    int pages;\n\n    Book(String title, int pages) {\n        this.title = title;\n        this.pages = pages;\n    }\n\n    public int compareTo(Book o) {\n        return title.compareTo(o.title);\n    }\n}\n",
        )
    }

    // ---- The steps (rule 4.10) ----

    private fun pipes(trace: Trace): List<Event.Pipe> = trace.steps.mapNotNull { it.event as? Event.Pipe }

    @Test
    fun everyValueGivesOnePipeStepAtEachStageItReaches() {
        val source = program(
            """
        List<Integer> out = Stream.of(1, 2, 3, 4)
            .filter(n -> n % 2 == 0)
            .map(n -> n * 10)
            .toList();
        System.out.println(out);
        """,
        )
        val trace = ran(source)
        val steps = trace.steps.filter { it.event is Event.Pipe }
        assertEquals(listOf(PipeAction.DROP, PipeAction.PASS, PipeAction.MAP, PipeAction.COLLECT, PipeAction.DROP, PipeAction.PASS, PipeAction.MAP, PipeAction.COLLECT), pipes(trace).map { it.action })
        assertEquals(listOf(0, 0, 1, 2, 0, 0, 1, 2), pipes(trace).map { it.stage })
        val filterLine = lineOf(source, ".filter")
        assertEquals(listOf(filterLine, filterLine, filterLine + 1, filterLine + 2, filterLine, filterLine, filterLine + 1, filterLine + 2), steps.map { it.line })
        // The lambda's own steps come before its Pipe step.
        val kinds = trace.steps.map { it.event::class.simpleName }
        val firstPipe = kinds.indexOf("Pipe")
        assertEquals(listOf("Call", "Return", "Pipe"), kinds.subList(firstPipe - 2, firstPipe + 1))
        // The terminal stage's card lists every stage, and is done at the end.
        val card = trace.steps.last().heap.values.filterIsInstance<PipeObj>().single()
        assertEquals(listOf("filter", "map", "toList"), card.stages)
        assertTrue(card.done)
        assertEquals(4, card.source.size)
    }

    @Test
    fun nothingRunsUntilATerminalOperation() {
        val trace = ran(program("        Stream<Integer> s = Stream.of(1, 2).map(n -> n + 1).filter(n -> n > 0);\n        System.out.println(\"later\");"))
        assertEquals(0, pipes(trace).size)
        assertEquals(0, trace.steps.count { it.event is Event.Call })
        val card = trace.steps.last().heap.values.filterIsInstance<PipeObj>().single()
        assertEquals(listOf("map", "filter"), card.stages)
        assertTrue(!card.done)
    }

    @Test
    fun aStoredStreamWhoseCountNeedsNoStepEndsDoneWithCountLast() {
        // M52: count() of a stream that knows its size gives no step, but the card of a stream already on the heap still ends done.
        val trace = ran(program("        Stream<Integer> s = Stream.of(1, 2, 3).map(n -> n + 1);\n        long c = s.count();\n        System.out.println(c);"))
        assertEquals(0, pipes(trace).size)
        val card = trace.steps.last().heap.values.filterIsInstance<PipeObj>().single()
        assertEquals(listOf("map", "count"), card.stages)
        assertTrue(card.done)
        assertEquals(3, card.source.size)
        // A stream never shown before count() is not put on the heap by it: nothing else in the run changes.
        val unseen = ran(program("        long c = Stream.of(1, 2, 3).count();\n        System.out.println(c);"))
        assertTrue(unseen.steps.last().heap.values.filterIsInstance<PipeObj>().isEmpty())
    }

    @Test
    fun theStopStepComesWhenValuesAreStillWaiting() {
        fun stops(body: String): List<PipeAction> = pipes(ran(program(body))).map { it.action }.filter { it == PipeAction.STOP }
        assertEquals(1, stops("        System.out.println(Stream.of(1, 2, 3, 4).limit(2).toList());").size)
        assertEquals(0, stops("        System.out.println(Stream.of(1, 2).limit(2).toList());").size)
        assertEquals(1, stops("        System.out.println(Stream.of(1, 2, 3).anyMatch(n -> n == 1));").size)
        assertEquals(0, stops("        System.out.println(Stream.of(1, 2, 3).anyMatch(n -> n == 3));").size)
        assertEquals(1, stops("        System.out.println(Stream.of(3, 1, 2).sorted().limit(1).toList());").size)
        assertEquals(0, stops("        System.out.println(Stream.of(3, 1, 2).toList());").size)
    }

    @Test
    fun sortedShowsOneHoldPerValueAndThenTheValuesInOrder() {
        val trace = ran(program("        System.out.println(Stream.of(3, 1, 2).sorted().toList());"))
        val actions = pipes(trace).map { it.action }
        assertEquals(listOf(PipeAction.HOLD, PipeAction.HOLD, PipeAction.HOLD, PipeAction.COLLECT, PipeAction.COLLECT, PipeAction.COLLECT), actions)
        assertEquals(listOf("3", "1", "2", "1", "2", "3"), pipes(trace).map { (it.input as com.javavisual.trace.Value.Ref).let { r -> (trace.steps.last().heap[r.id] as com.javavisual.trace.BoxObj).value.let { v -> (v as com.javavisual.trace.Value.Prim).text } } })
    }

    @Test
    fun anOptionalIsABoxOnTheHeap() {
        val trace = ran(program("        Optional<String> a = Optional.of(\"hi\");\n        Optional<String> b = Optional.empty();\n        System.out.println(a);"))
        val boxes = trace.steps.last().heap.values.filterIsInstance<com.javavisual.trace.BoxObj>().filter { it.typeName.startsWith("Optional") }
        assertEquals(2, boxes.size)
        assertEquals(1, boxes.count { it.value == null })
        assertEquals("Optional[hi]\n", trace.stdout)
    }

    @Test
    fun n30TellsWhatHappensToTheValueAtTheStage() {
        val trace = ran(program("        List<Integer> out = Stream.of(1, 2).filter(n -> n > 1).map(n -> n * 10).toList();\n        System.out.println(out);"))
        val told = trace.steps.filter { it.event is Event.Pipe }.map { it.narration }
        assertEquals(listOf("1 is dropped by filter.", "2 passes filter.", "map turns 2 into 20.", "20 is collected."), told)
        val stops = ran(program("        System.out.println(Stream.of(3, 1, 2).limit(1).toList());")).steps.filter { it.event is Event.Pipe }.map { it.narration }
        assertEquals(listOf("3 passes limit.", "3 is collected.", "limit stops the stream. 1 and the values after it never start."), stops)
    }

    // ---- Compile errors ----

    @Test
    fun classNamesNeedTheirImports() {
        refused(
            "import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        System.out.println(Stream.of(1).count());\n    }\n}\n",
            "E029" to "Stream.of",
        )
        refused(
            "import java.util.*;\nimport java.util.stream.Stream;\n\npublic class Main {\n    public static void main(String[] args) {\n        System.out.println(Stream.of(1).collect(Collectors.toList()));\n    }\n}\n",
            "E029" to "Collectors.toList",
        )
        refused(
            "public class Main {\n    public static void main(String[] args) {\n        Optional<String> o = null;\n    }\n}\n",
            "E029" to "Optional<String>",
        )
    }

    /** [body] is refused by javac; each line ending in `// E003` is where ours says that code (and no other line has one). */
    private fun refusedBy(body: String) {
        val source = program(body)
        val expected = source.lines().withIndex().mapNotNull { (i, line) -> Regex("// ([A-Z]\\d{3}|U)$").find(line)?.let { "${it.groupValues[1]}@${i + 1}" } }
        assertTrue("no expected code in\n$source", expected.isNotEmpty())
        val javac = try {
            DifferentialRunner.run(source)
            null
        } catch (e: IllegalStateException) {
            e.message
        }
        assertNotNull("javac accepted\n$source", javac)
        assertEquals(source, expected, codes(source))
        for (d in runtime.check(source)) assertTrue("'?' in the message: ${d.message}", !d.message.contains("?"))
    }

    @Test
    fun theTypesOfAStreamAreChecked() {
        accepted(program("        List<Integer> a = Stream.of(1, 2).map(n -> n + 1).toList();\n        System.out.println(a);"))
        accepted(program("        Optional<String> o = Optional.empty();\n        System.out.println(o.map(s -> s.length()).get());"))
        accepted(program("        System.out.println(Stream.of(\"b\", \"a\").sorted(Comparator.comparing(s -> s.length())).toList());"))
        accepted(program("        System.out.println(Stream.of(\"b\", \"a\").sorted(Comparator.comparing(String::length).reversed()).toList());"))
        accepted(program("        System.out.println(Stream.of(\"b\", \"a\").sorted(Comparator.reverseOrder()).toList());"))
        accepted(program("        List<Integer> r = Stream.of(1, 2).map(n -> n > 1 ? n : 0).toList();\n        Optional<Integer> q = Stream.of(1).findFirst().map(n -> n > 1 ? n : 0);"))
        accepted(program("        Stream<Integer> s = true ? Stream.of(1) : Stream.of(2);"))
        accepted(program("        Predicate<Integer> p = n -> n > 1;\n        Function<Integer, String> f = n -> \"x\" + n;\n        System.out.println(Stream.of(1, 2).filter(p).map(f).toList());"))
    }

    @Test
    fun aWrongTypeInAStreamIsToldLikeJavacDoes() {
        refusedBy("        List<String> s = List.of(1, 2).stream().map(n -> n * 2).toList(); // E003")
        refusedBy("        int x = List.of(1, 2).stream().count(); // E002")
        refusedBy("        String s = Stream.of(1).map(n -> n).findFirst().get(); // E003")
        refusedBy("        System.out.println(List.of(1, 2).stream().filter(n -> n + 1).count()); // E003")
        refusedBy("        System.out.println(List.of(1, 2).stream().foo()); // E018")
        refusedBy("        Optional<Integer> o = Optional.of(\"x\"); // E003")
        refusedBy("        System.out.println(List.of(1, 2).stream().mapToInt(n -> \"a\").sum()); // E003")
        refusedBy("        System.out.println(IntStream.range(0, 5).map(i -> i * 1.5).sum()); // E002")
        refusedBy("        Stream<int> s = null; // E044")
        refusedBy("        System.out.println(List.of(1, 2).stream().sorted(5).count()); // E009")
        refusedBy("        Optional<Integer> o = Optional.of(3);\n        String s = o.get(); // E003")
        refusedBy("        System.out.println(List.of(1, 2).stream().map(n -> { System.out.println(n); }).count()); // E006")
        refusedBy("        System.out.println(List.of(1, 2).stream().map(n -> System.out.println(n)).count()); // E008")
        refusedBy("        List<Integer> r = List.of(1, 2).stream().filter(n -> n > 1); // E003")
        refusedBy("        int d = IntStream.range(0, 3).count(); // E002")
        refusedBy("        System.out.println(List.of(\"a\").stream().collect(Collectors.joining(1))); // E009")
        refusedBy("        System.out.println(List.of(1).stream().collect(Collectors.joining())); // E009")
        refusedBy("        System.out.println(List.of(1).stream().collect(Collectors.sum())); // E018")
        refusedBy("        IntStream s = List.of(1, 2).stream(); // E003")
        refusedBy("        Stream<String> s = List.of(1, 2).stream(); // E003")
        refusedBy("        System.out.println(List.of(1, 2).stream().reduce(0, (a, b) -> a + \"x\")); // E003")
        refusedBy("        System.out.println(List.of(1, 2).stream().map(n -> n + 1).max().get()); // E009")
        refusedBy("        System.out.println(IntStream.range(0, 3).max(Integer::compare)); // E009")
        refusedBy("        System.out.println(Optional.of(1).map(n -> n + 1).get().length()); // E018")
        refusedBy("        System.out.println(Stream.of(1, 2).map(n -> n * 2).map(n -> n.length()).toList()); // E018")
        refusedBy("        List<Integer> t = Stream.of(\"a\").collect(Collectors.toList()); // E003")
        refusedBy("        Map<String, List<String>> n = Stream.of(\"a\").collect(Collectors.groupingBy(x -> x.length())); // E003")
        refusedBy("        Map<Integer, Integer> n = Stream.of(\"a\").collect(Collectors.groupingBy(x -> x.length(), Collectors.counting())); // E003")
        refusedBy("        int d = Stream.of(\"a\").collect(Collectors.counting()); // E003")
        refusedBy("        int x = Stream.of(1, 2).mapToInt(n -> n).max(); // E003")
        refusedBy("        IntStream.range(0, 3).forEach(i -> System.out.println(i.length())); // E018")
        refusedBy("        Stream.of(\"a\", \"b\").forEach(s -> { return 1; }); // E012")
        refusedBy("        Function<String, Integer> g = n -> 1;\n        System.out.println(Stream.of(1, 2).map(g).toList()); // E009")
        refusedBy("        Comparator<String> c = Comparator.naturalOrder();\n        System.out.println(Stream.of(1, 2).sorted(c).toList()); // E009")
    }

    @Test
    fun aLambdaInAStreamMayNotChangeTheVariablesAroundIt() {
        refusedBy("        int sum = 0;\n        List.of(1, 2).stream().forEach(n -> sum += n); // E024")
        refusedBy("        int k = 0;\n        k++;\n        System.out.println(Stream.of(1).map(n -> n + k).toList()); // E024")
        refusedBy("        for (int i = 0; i < 2; i++) {\n            System.out.println(Stream.of(1).map(n -> n + i).toList()); // E024\n        }")
    }

    @Test
    fun whatIsNotBuiltIsToldAsNotSupportedYet() {
        for ((body, feature) in listOf(
            "        System.out.println(Stream.of(1, 2).flatMap(n -> Stream.of(n)).count());" to "Stream.flatMap()",
            "        System.out.println(IntStream.iterate(1, i -> i + 1).limit(3).sum());" to "IntStream.iterate()",
            "        System.out.println(Arrays.stream(new double[] {1.5}).count());" to "Arrays.stream() of double[]",
            "        Object c = Collectors.toList();" to "a collector used anywhere but inside collect(...)",
        )) {
            val found = runtime.check(program(body))
            assertEquals(body, listOf("U"), found.map { it.code })
            assertTrue(found.single().message, found.single().message.startsWith("Not supported yet: $feature"))
        }
    }

    @Test
    fun theNamesOfTheStageMethodsAreSuggested() {
        val found = runtime.check(program("        System.out.println(List.of(1).stream().fliter(n -> n > 0).count());"))
        assertEquals(listOf("E018"), found.map { it.code })
        assertTrue(found.single().toString(), found.single().hint?.contains("filter") == true)
    }

    // ---- Random pipelines against the JDK ----

    /** One random pipeline over a random source, ending in one random terminal operation: its text prints what it gives and everything its lambdas print. */
    private fun randomPipeline(r: kotlin.random.Random, id: Int): String {
        val sb = StringBuilder()
        fun pick(vararg options: String): String = options[r.nextInt(options.size)]
        val values = List(r.nextInt(1, 7)) { r.nextInt(0, 9) }
        var ints = false
        var source = when (r.nextInt(7)) {
            0 -> "List.of(${values.joinToString(", ")}).stream()"
            1 -> "new ArrayList<Integer>().stream()"
            2 -> "new TreeSet<>(List.of(${values.joinToString(", ")})).stream()"
            3 -> "new HashSet<>(List.of(${values.toSet().joinToString(", ")})).stream()"
            4 -> "Stream.of(${values.joinToString(", ")})"
            5 -> { ints = true; "IntStream.range(${r.nextInt(0, 3)}, ${r.nextInt(2, 7)})" }
            else -> { ints = true; "Arrays.stream(new int[] {${values.joinToString(", ")}})" }
        }
        val chain = StringBuilder(source)
        var tag = 0
        repeat(r.nextInt(0, 5)) {
            val t = "$id.${tag++}"
            val k = r.nextInt(1, 4)
            val c = r.nextInt(0, 4)
            if (ints) {
                chain.append(
                    when (r.nextInt(8)) {
                        0 -> ".filter(i -> { System.out.println(\"f$t \" + i); return i % $k == ${c % k}; })"
                        1 -> ".map(i -> { System.out.println(\"m$t \" + i); return i + $c; })"
                        2 -> ".sorted()"
                        3 -> ".distinct()"
                        4 -> ".limit(${r.nextInt(0, 5)})"
                        5 -> ".skip(${r.nextInt(0, 4)})"
                        6 -> ".peek(i -> System.out.println(\"p$t \" + i))"
                        else -> { ints = false; ".boxed()" }
                    },
                )
            } else {
                chain.append(
                    when (r.nextInt(11)) {
                        0 -> ".filter(n -> { System.out.println(\"f$t \" + n); return n % $k == ${c % k}; })"
                        1 -> ".map(n -> { System.out.println(\"m$t \" + n); return n + $c; })"
                        2 -> ".sorted()"
                        3 -> ".sorted(Comparator.reverseOrder())"
                        4 -> ".sorted((a, b) -> { System.out.println(\"c$t \" + a + \" \" + b); return b - a; })"
                        5 -> ".distinct()"
                        6 -> ".limit(${r.nextInt(0, 5)})"
                        7 -> ".skip(${r.nextInt(0, 4)})"
                        8 -> ".peek(n -> System.out.println(\"p$t \" + n))"
                        9 -> { ints = true; ".mapToInt(n -> { System.out.println(\"mi$t \" + n); return n * 2; })" }
                        else -> ".map(n -> n / 2)"
                    },
                )
            }
        }
        val t = "$id.t"
        val terminal = if (ints) {
            when (r.nextInt(9)) {
                0 -> ".sum()"
                1 -> ".count()"
                2 -> ".max()"
                3 -> ".min()"
                4 -> ".average()"
                5 -> ".findFirst()"
                6 -> ".anyMatch(i -> { System.out.println(\"a$t \" + i); return i > 2; })"
                7 -> ".reduce(0, (a, b) -> { System.out.println(\"r$t \" + a + b); return a + b; })"
                else -> ".boxed().toList()"
            }
        } else {
            when (r.nextInt(12)) {
                0 -> ".toList()"
                1 -> ".count()"
                2 -> ".findFirst()"
                3 -> ".anyMatch(n -> { System.out.println(\"a$t \" + n); return n > 3; })"
                4 -> ".allMatch(n -> { System.out.println(\"l$t \" + n); return n < 5; })"
                5 -> ".noneMatch(n -> { System.out.println(\"n$t \" + n); return n == 4; })"
                6 -> ".reduce(0, (a, b) -> { System.out.println(\"r$t \" + a + b); return a + b; })"
                7 -> ".max((a, b) -> { System.out.println(\"x$t \" + a + b); return a - b; })"
                8 -> ".min(Comparator.naturalOrder())"
                9 -> ".collect(Collectors.toList())"
                10 -> ".collect(Collectors.groupingBy(n -> n % 3, Collectors.counting()))"
                else -> ".collect(Collectors.toSet())"
            }
        }
        sb.append("        System.out.println(\"#$id \" + $chain$terminal);\n")
        return sb.toString()
    }

    @Test
    fun randomPipelinesPrintWhatTheJdkPrints() {
        for (seed in 1..6) {
            val r = kotlin.random.Random(seed)
            val body = (1..40).joinToString("") { randomPipeline(r, it) }
            same(body)
        }
    }
}
