package com.javavisual.interp.java

import com.javavisual.trace.Event
import com.javavisual.trace.Loc
import com.javavisual.trace.Outcome
import com.javavisual.trace.RecordObj
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.Trace
import com.javavisual.trace.Value
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Level J8a: classes and objects (M37). The catalog's J8a cases are `CatalogTest`; this holds what they do not pin down: the
 * steps of making an object (rule 4.5), the JDK as the judge for many programs, and the compile errors javac gives.
 */
class J8aTest {
    private val runtime = JavaRuntime()

    private fun ran(source: String): Trace = when (val result = runtime.run(RunRequest(source))) {
        is RunResult.Ran -> result.trace
        is RunResult.Rejected -> throw AssertionError("rejected: ${result.diagnostics}\n$source")
    }

    private fun codes(source: String): List<String> = runtime.check(source).map { "${it.code}@${it.span.startLine}" }

    /** The same output and the same end as the JDK (the messages of a NullPointerException and a ClassCastException are ours). */
    private fun sameAsJava(source: String) {
        val real = DifferentialRunner.run(source)
        val ours = ran(source)
        assertWellFormed(ours)
        assertEquals(source, real.stdout, ours.stdout)
        val type = (ours.outcome as? Outcome.Uncaught)?.typeName
        assertEquals(source, real.exceptionType, type)
        if (type != "NullPointerException" && type != "ClassCastException") {
            assertEquals(source, real.exceptionMessage, (ours.outcome as? Outcome.Uncaught)?.message)
        }
    }

    /** What section 9.2 asks of every trace: one short line of narration per step, and the running frame is on the step's line. */
    private fun assertWellFormed(trace: Trace) {
        for ((i, step) in trace.steps.withIndex()) {
            assertEquals(i, step.index)
            assertTrue("step $i has no narration", step.narration.isNotBlank())
            assertTrue("step $i: ${step.narration}", step.narration.length <= 110 && step.narration.none { it == '\n' || it == '\r' })
            assertEquals("step $i: the running frame is on the step's line", step.line, step.frames.last().line)
        }
    }

    /** Both javac and the app refuse [source], and the app says [code]@line. */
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

    private fun main(body: String, classes: String = "") =
        "public class Main {\n    public static void main(String[] args) {\n$body\n    }\n}\n$classes"

    // ---- Steps (rule 4.5) ----

    private fun events(trace: Trace) = trace.steps.map { "${it.line}:" + describe(it.event) }

    /** The steps of the program, without its start and its end. */
    private fun steps(trace: Trace) = events(trace).filter { !it.endsWith("Start") && !it.endsWith("End") }

    private fun describe(e: Event): String = when (e) {
        is Event.New -> "New(${e.typeName})"
        is Event.Call -> "Call(${e.name})"
        is Event.Return -> "Return(${e.name})"
        is Event.Assign -> "Assign(" + (e.loc as? Loc.Field)?.name + ")"
        is Event.Declare -> "Declare"
        is Event.Print -> "Print"
        else -> e::class.simpleName!!
    }

    @Test
    fun aConstructorRunsInsideItsOwnFrameAfterTheNewStep() {
        val source = main(
            "        Box b = new Box(5);",
            """
            class Box {
                int value = 1;
                int extra;

                Box(int v) {
                    extra = v;
                }
            }
            """.trimIndent() + "\n",
        )
        assertEquals(
            listOf("3:New(Box)", "10:Call(new Box)", "7:Assign(value)", "11:Assign(extra)", "12:Return(new Box)", "3:Declare"),
            steps(ran(source)),
        )
    }

    @Test
    fun aClassWithNoConstructorHasNoCallOrReturn() {
        val trace = ran(
            main(
                "        Box b = new Box();",
                "class Box {\n    int value = 7;\n    String name = \"x\";\n}\n",
            ),
        )
        val seen = steps(trace)
        assertEquals(listOf("3:New(Box)", "7:Assign(value)", "8:Assign(name)", "3:Declare"), seen)
        val last = trace.steps.last { it.event is Event.Declare }
        val box = last.heap.values.filterIsInstance<RecordObj>().single()
        assertEquals(Value.Prim("int", "7"), box.fields[0].value)
    }

    @Test
    fun thisDelegatesToAnotherConstructorBeforeTheFieldsGetTheirValues() {
        val trace = ran(
            main(
                "        P p = new P();",
                """
                class P {
                    int x = 1;
                    int y;

                    P() {
                        this(9);
                    }

                    P(int y) {
                        this.y = y;
                    }
                }
                """.trimIndent() + "\n",
            ),
        )
        val seen = steps(trace)
        assertEquals(
            listOf("3:New(P)", "10:Call(new P)", "14:Call(new P)", "7:Assign(x)", "15:Assign(y)", "16:Return(new P)", "12:Return(new P)", "3:Declare"),
            seen,
        )
        sameAsJava(
            main(
                "        P p = new P();\n        System.out.println(p.x + \" \" + p.y);",
                "class P {\n    int x = 1;\n    int y;\n    P() { this(9); }\n    P(int y) { this.y = y; }\n}\n",
            ),
        )
    }

    // ---- The JDK as the judge ----

    @Test
    fun objectsMatchTheJdk() {
        sameAsJava(
            """
            public class Main {
                public static void main(String[] args) {
                    Node a = new Node(1);
                    Node b = new Node(2);
                    Node c = new Node(3);
                    a.next = b;
                    b.next = c;
                    int sum = 0;
                    for (Node n = a; n != null; n = n.next) {
                        sum += n.value;
                    }
                    System.out.println(sum);
                    Node[] nodes = {a, b, c, null};
                    for (Node n : nodes) {
                        System.out.println(n == null ? "none" : "node " + n.value);
                    }
                    a.value += 10;
                    a.value++;
                    --b.value;
                    System.out.println(a.value + " " + b.value + " " + c.next);
                    c.label = "end";
                    c.label += "!";
                    System.out.println(c.label);
                }
            }

            class Node {
                int value;
                Node next;
                String label;

                Node(int value) {
                    this.value = value;
                }
            }
            """.trimIndent() + "\n",
        )
    }

    @Test
    fun textOfObjects() {
        sameAsJava(
            """
            public class Main {
                public static void main(String[] args) {
                    Money m = new Money(1250);
                    Object o = m;
                    System.out.println(m);
                    System.out.println("cost: " + m);
                    System.out.println(m + " and " + o);
                    String s = String.valueOf(m);
                    System.out.println(s + s.length());
                    StringBuilder sb = new StringBuilder();
                    sb.append(m).append('|').append(o);
                    System.out.println(sb);
                    System.out.printf("%s %s%n", m, o);
                    Money[] list = {m, new Money(5)};
                    System.out.println(java.util.Arrays.toString(list));
                    String t = "x";
                    t += m;
                    System.out.println(t);
                    System.out.println(o.toString() + m.toString());
                    Money none = null;
                    System.out.println(none);
                    System.out.println("n=" + none);
                }
            }

            class Money {
                int cents;

                Money(int cents) {
                    this.cents = cents;
                }

                @Override
                public String toString() {
                    return cents / 100 + "." + (cents % 100 < 10 ? "0" : "") + cents % 100;
                }
            }
            """.trimIndent() + "\n",
        )
    }

    @Test
    fun equalsHashCodeAndObjectVariables() {
        sameAsJava(
            """
            public class Main {
                public static void main(String[] args) {
                    Pt a = new Pt(1, 2);
                    Pt b = new Pt(1, 2);
                    Object o = b;
                    System.out.println(a.equals(b) + " " + a.equals(o) + " " + o.equals(a) + " " + a.equals(null) + " " + a.equals("x"));
                    System.out.println(a.hashCode() + " " + o.hashCode() + " " + (a.hashCode() == b.hashCode()));
                    Object s = "text";
                    Object i = 42;
                    Object d = 2.5;
                    Object c = 'c';
                    Object z = true;
                    System.out.println(s + " " + i + " " + d + " " + c + " " + z);
                    System.out.println(s.equals("text") + " " + i.equals(42) + " " + i.equals(43) + " " + s.hashCode() + " " + i.hashCode());
                    System.out.println(s.toString() + i.toString());
                    Object[] things = {1, "two", 3.0, 'x', false, a, null};
                    for (Object t : things) {
                        System.out.println(t instanceof Integer ? "int" : t instanceof String ? "string" : t instanceof Pt ? "pt" : t == null ? "null" : "other");
                    }
                    Integer n = (Integer) i;
                    int k = (int) i;
                    String str = (String) s;
                    System.out.println(n + k + str);
                    Pt back = (Pt) o;
                    System.out.println(back.x);
                    Object same = a;
                    System.out.println((same == a) + " " + (same == b) + " " + (o == b));
                }
            }

            class Pt {
                int x;
                int y;

                Pt(int x, int y) {
                    this.x = x;
                    this.y = y;
                }

                @Override
                public boolean equals(Object other) {
                    if (this == other) return true;
                    if (other == null || !(other instanceof Pt)) return false;
                    Pt p = (Pt) other;
                    return x == p.x && y == p.y;
                }

                @Override
                public int hashCode() {
                    return 31 * x + y;
                }
            }
            """.trimIndent() + "\n",
        )
    }

    @Test
    fun badCastsEndTheSameWayAsTheJdk() {
        for (body in listOf(
            "Object o = new A();\n        B b = (B) o;",
            "Object o = \"s\";\n        Integer i = (Integer) o;",
            "Object o = 5;\n        String s = (String) o;",
            "Object o = 5;\n        long l = (long) o;",
            "Object o = null;\n        int i = (int) o;",
        )) {
            sameAsJava(main("        " + body, "class A { }\nclass B { }\n"))
        }
    }

    @Test
    fun nullFieldAndMethodAccessEndWithAnException() {
        val classes = "class Dog {\n    String name;\n    void speak() { System.out.println(\"Woof\"); }\n}\n"
        for (body in listOf(
            "Dog d = null;\n        System.out.println(d.name);",
            "Dog d = null;\n        d.name = \"x\";",
            "Dog d = null;\n        d.name += \"x\";",
            "Dog d = new Dog();\n        System.out.println(d.name.length());",
            "Dog d = null;\n        d.speak();",
            "Dog[] ds = new Dog[2];\n        ds[1].speak();",
        )) {
            sameAsJava(main("        " + body, classes))
        }
        val trace = ran(main("        Dog d = null;\n        System.out.println(d.name);", classes))
        val outcome = trace.outcome as Outcome.Uncaught
        assertEquals("NullPointerException", outcome.typeName)
        assertEquals("Cannot read field name because d is null.", outcome.message)
    }

    @Test
    fun staticAndInstanceMembersMix() {
        sameAsJava(
            """
            public class Main {
                static int made = 0;

                static int twice(int x) {
                    return x * 2;
                }

                public static void main(String[] args) {
                    Counter a = new Counter("a");
                    Counter b = new Counter("b");
                    a.add(3).add(4);
                    b.add(Main.twice(a.total()));
                    System.out.println(a + " " + b + " " + Counter.created + " " + Main.made);
                    System.out.println(Counter.describe(a));
                    Counter.created = 10;
                    System.out.println(new Counter("c").total() + " " + Counter.created);
                }
            }

            class Counter {
                static int created = 0;
                private int total;
                private final String name;

                Counter(String name) {
                    this.name = name;
                    created++;
                    Main.made++;
                }

                int total() {
                    return total;
                }

                Counter add(int n) {
                    total += n;
                    return this;
                }

                static String describe(Counter c) {
                    return c.name + ":" + c.total;
                }

                @Override
                public String toString() {
                    return name + "=" + total + helper();
                }

                private String helper() {
                    return "!";
                }
            }
            """.trimIndent() + "\n",
        )
    }

    @Test
    fun overloadsAndConstructorsFollowTheDeclaredTypes() {
        sameAsJava(
            """
            public class Main {
                static String f(Object o) { return "Object"; }
                static String f(String s) { return "String"; }
                static String f(Integer i) { return "Integer"; }
                static String f(int i) { return "int"; }
                static String f(Shape s) { return "Shape"; }

                public static void main(String[] args) {
                    Object o = "x";
                    Shape s = new Shape(2);
                    Object so = s;
                    System.out.println(f(o) + f("x") + f(1) + f(Integer.valueOf(1)) + f(s) + f(so) + f(null == null ? s : s));
                    Shape a = new Shape();
                    Shape b = new Shape(3, 4);
                    System.out.println(a.w + " " + a.h + " " + b.w + " " + b.h + " " + new Shape(5).h);
                }
            }

            class Shape {
                int w;
                int h;

                Shape() {
                    this(1);
                }

                Shape(int side) {
                    this(side, side * 2);
                }

                Shape(int w, int h) {
                    this.w = w;
                    this.h = h;
                }
            }
            """.trimIndent() + "\n",
        )
    }

    @Test
    fun fieldsStartAtTheirDefaultsAndInitializersRunInOrder() {
        sameAsJava(
            """
            public class Main {
                public static void main(String[] args) {
                    D d = new D();
                    System.out.println(d.i + " " + d.l + " " + d.dd + " " + d.f + " " + d.b + " " + d.by + " " + d.sh + " " + (int) d.c + " " + d.s + " " + d.o + " " + d.arr);
                    E e = new E();
                    System.out.println(e.a + " " + e.b + " " + e.c);
                    E e2 = new E(7);
                    System.out.println(e2.a + " " + e2.b + " " + e2.c);
                    Object[] objs = new Object[2];
                    D[] ds = new D[2];
                    int[] ints = new int[2];
                    System.out.println(objs[0] + " " + ds[1] + " " + ints[0]);
                }
            }

            class D {
                int i;
                long l;
                double dd;
                float f;
                boolean b;
                byte by;
                short sh;
                char c;
                String s;
                Object o;
                int[] arr;
            }

            class E {
                int a = 5;
                int b = a * 2;
                int c = twice(b);

                E() { }

                E(int x) {
                    a = x;
                    c = a + b;
                }

                int twice(int n) {
                    return n * 2;
                }
            }
            """.trimIndent() + "\n",
        )
    }

    @Test
    fun staticFieldsOfOtherClassesAreSetBeforeTheyAreRead() {
        sameAsJava(
            """
            public class Main {
                static int total = Config.base + 1;

                public static void main(String[] args) {
                    System.out.println(total + " " + Config.base + " " + Config.name);
                }
            }

            class Config {
                static int base = Config2.value * 2;
                static String name = "cfg";
            }

            class Config2 {
                static int value = 21;
            }
            """.trimIndent() + "\n",
        )
    }

    @Test
    fun anExceptionInsideAMethodOfAnObjectUnwindsEveryFrame() {
        val source = main(
            "        Acct a = new Acct(5);\n        a.take(9);",
            "class Acct {\n    int left;\n    Acct(int left) { this.left = left; }\n    void take(int n) {\n        System.out.println(10 / (left - n + 4));\n    }\n}\n",
        )
        sameAsJava(source)
        val trace = ran(source)
        assertEquals(listOf("Acct.take"), trace.steps.map { it.event }.filterIsInstance<Event.Unwind>().map { it.name }.dropLast(1))
    }

    @Test
    fun makingObjectsForeverEndsAtALimit() {
        val trace = ran(main("        while (true) {\n            new Cell();\n        }", "class Cell { }\n"))
        assertTrue(trace.outcome.toString(), trace.outcome is Outcome.LimitHit)
    }

    // ---- Compile errors, as javac gives them ----

    private val classes = "class Acct {\n    private int secret = 1;\n    int open = 2;\n    private void hidden() { }\n    private Acct(int x) { }\n    Acct() { }\n    static void make() { }\n    void inst() { }\n}\n"

    @Test
    fun privateMembersBelongToTheirClass() {
        refused(main("        Acct a = new Acct();\n        System.out.println(a.secret);", classes), "E019@4")
        refused(main("        Acct a = new Acct();\n        a.hidden();", classes), "E019@4")
        refused(main("        Acct a = new Acct(3);", classes), "E019@3")
    }

    @Test
    fun staticCodeHasNoObject() {
        refused("public class Main {\n    void inst() { }\n    public static void main(String[] args) {\n        inst();\n    }\n}\n", "E011@4")
        refused(main("        Acct.inst();", classes), "E011@3")
        refused(main("        System.out.println(this);"), "E011@3")
        refused("public class Main {\n    int n;\n    public static void main(String[] args) {\n        n = 1;\n    }\n}\n", "E011@4")
    }

    @Test
    fun constructorsAndNew() {
        refused(main("        Acct a = new Acct(1, 2);", classes), "E009@3")
        refused(main("        Thing t = new Thing();"), "E026@3")
        refused(main("        Acct a = new Acct();\n        int x = a.nothing;", classes), "E018@4")
        refused(main("        Acct a = new Acct();\n        a.nothing();", classes), "E018@4")
        refused(main("        Acct a = new Acct();\n        String s = a;", classes), "E003@4")
        // A parent's value (an Object) where a child is wanted needs a cast: E027 (J8b, TC-E27).
        refused(main("        Acct a = new Acct();\n        Object o = a;\n        Acct b = o;", classes), "E027@5")
    }

    @Test
    fun thisCallsAreChecked() {
        refused(main("", "class A {\n    A() {\n        int x = 1;\n        this(2);\n    }\n    A(int n) { }\n}\n"), "E033@9")
        refused(main("", "class A {\n    A() {\n        this();\n    }\n}\n"), "E034@8")
        refused(main("", "class A {\n    A() { this(1); }\n    A(int n) { this(); }\n}\n"), "E034@7")
        refused(main("", "class A {\n    A() {\n        return 1;\n    }\n}\n"), "E012@8")
    }

    @Test
    fun replacingAMethodOfObjectNeedsPublic() {
        refused(main("", "class A {\n    String toString() { return \"a\"; }\n}\n"), "E035@7")
        refused(main("", "class A {\n    boolean equals(Object o) { return true; }\n}\n"), "E035@7")
        refused(main("", "class A {\n    int hashCode() { return 1; }\n}\n"), "E035@7")
        assertEquals(
            Triple("E035", "toString() replaces a method of Object, so it must be public.", "Write public in front of it."),
            said(main("", "class A {\n    String toString() { return \"a\"; }\n}\n")),
        )
        // `equals(A)` is another method, not a replacement: javac takes it without `public`.
        sameAsJava(main("        System.out.println(new A().equals(new A()));", "class A {\n    boolean equals(A other) { return true; }\n}\n"))
    }

    @Test
    fun aFinalFieldMustBeSet() {
        refused(main("", "class A {\n    final int n;\n    A() { }\n}\n"), "E005@8")
        refused(main("", "class A {\n    final int n = 1;\n    A() {\n        n = 2;\n    }\n}\n"), "E013@9")
    }

    @Test
    fun incomparableClassesCannotBeTested() {
        refused(main("        Acct a = new Acct();\n        boolean b = a instanceof String;", classes), "E003@4")
        refused(main("        Acct a = new Acct();\n        Dog d = new Dog();\n        boolean b = a == d;", classes + "class Dog { }\n"), "E014@5")
        refused(main("        Acct a = new Acct();\n        Dog d = (Dog) a;", classes + "class Dog { }\n"), "E003@4")
    }

    /** The one diagnostic for [source]: its code, message and hint. */
    private fun said(source: String): Triple<String, String, String?> {
        val d = runtime.check(source).single()
        return Triple(d.code, d.message, d.hint)
    }

    @Test
    fun theMessagesOfTheNewErrorsAreShortAndPlain() {
        assertEquals(
            Triple("E019", "secret is private in Acct.", null),
            said(main("        Acct a = new Acct();\n        System.out.println(a.secret);", classes)),
        )
        assertEquals(
            Triple("E019", "hidden() is private in Acct.", null),
            said(main("        Acct a = new Acct();\n        a.hidden();", classes)),
        )
        assertEquals(
            Triple("E019", "Acct(int) is private in Acct.", null),
            said(main("        Acct a = new Acct(3);", classes)),
        )
        assertEquals(
            Triple("E033", "this(...) can only be the first statement of a constructor.", null),
            said(main("", "class A {\n    A() {\n        int x = 1;\n        this(2);\n    }\n    A(int n) { }\n}\n")),
        )
        assertEquals(
            Triple(
                "E034", "A constructor cannot call itself.",
                "Follow the this(...) calls: they must end at a constructor that does not call another.",
            ),
            said(main("", "class A {\n    A() {\n        this();\n    }\n}\n")),
        )
        assertEquals(
            Triple("E012", "A constructor cannot return a value.", null),
            said(main("", "class A {\n    A() {\n        return 1;\n    }\n}\n")),
        )
        assertEquals(
            Triple("E005", "n is final and might not have a value when the object is made.", "Give it a value in every constructor, or where it is declared."),
            said(main("", "class A {\n    final int n;\n    A() { }\n}\n")),
        )
        assertEquals(
            Triple("E003", "Acct cannot be used where String is needed.", "Acct and String can never be the same object."),
            said(main("        Acct a = new Acct();\n        boolean b = a instanceof String;", classes)),
        )
        assertEquals(
            Triple("E026", "There is no type named Thing.", null),
            said(main("        Thing t = new Thing();")),
        )
    }

    @Test
    fun aFeatureThatIsNotBuiltIsNotSupportedYetNotAMistake() {
        val diagnostics = runtime.check(main("        Random r = new Random();"))
        assertEquals(listOf("random numbers (Math.random, Random)"), diagnostics.map { it.feature })
        assertTrue(diagnostics.single().message.startsWith("Not supported yet"))
    }
}
