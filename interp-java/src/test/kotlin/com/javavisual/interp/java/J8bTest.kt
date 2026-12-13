package com.javavisual.interp.java

import com.javavisual.trace.Event
import com.javavisual.trace.Loc
import com.javavisual.trace.Outcome
import com.javavisual.trace.RecordObj
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.Trace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Level J8b: inheritance and interfaces (M38). The catalog's J8b cases are `CatalogTest`; this holds what they do not pin down:
 * the steps of constructing a child (rule 4.5), the JDK as the judge for many programs, and every compile error javac gives
 * for classes that extend, implement and override.
 */
class J8bTest {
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
        for ((i, step) in ours.steps.withIndex()) {
            assertEquals(i, step.index)
            assertTrue("step $i has no narration", step.narration.isNotBlank())
            assertEquals("step $i: the running frame is on the step's line", step.line, step.frames.last().line)
        }
        assertEquals(source, real.stdout, ours.stdout)
        val type = (ours.outcome as? Outcome.Uncaught)?.typeName
        assertEquals(source, real.exceptionType, type)
    }

    /** Both javac and the app refuse [source], and the app says [expected]. */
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

    /**
     * [refused] for classes after a `main` with the given [body]: the lines of [expected] (`E021@5`) count from the first line of
     * [classes], which is the line the reader of the test sees.
     */
    private fun refusedIn(body: String, classes: String, vararg expected: String) {
        val offset = 2 + body.lines().size + 2
        refused(main(body, classes), *expected.map { e -> e.substringBefore('@') + "@" + (e.substringAfter('@').toInt() + offset) }.toTypedArray())
    }

    private fun main(body: String, classes: String = "") =
        "public class Main {\n    public static void main(String[] args) {\n$body\n    }\n}\n$classes"

    private fun steps(trace: Trace) = trace.steps.map { "${it.line}:" + describe(it.event) }.filter { !it.endsWith("Start") && !it.endsWith("End") }

    private fun describe(e: Event): String = when (e) {
        is Event.New -> "New(${e.typeName})"
        is Event.Call -> "Call(${e.name})"
        is Event.Return -> "Return(${e.name})"
        is Event.Assign -> "Assign(" + (e.loc as? Loc.Field)?.name + ")"
        is Event.Declare -> "Declare"
        is Event.Print -> "Print"
        else -> e::class.simpleName!!
    }

    // ---- Steps (rule 4.5, J8b) ----

    @Test
    fun aChildConstructorCallsTheParentFirstThenSetsItsOwnFields() {
        val trace = ran(
            main(
                "        Child c = new Child();",
                """
                class Base {
                    int x = 1;

                    Base() {
                    }
                }

                class Child extends Base {
                    int y = 2;

                    Child() {
                        super();
                    }
                }
                """.trimIndent() + "\n",
            ),
        )
        assertEquals(
            listOf(
                "3:New(Child)", "16:Call(new Child)", "9:Call(new Base)", "7:Assign(x)", "10:Return(new Base)",
                "14:Assign(y)", "18:Return(new Child)", "3:Declare",
            ),
            steps(trace),
        )
    }

    @Test
    fun theConstructorJavaAddsToAChildStillRunsTheParentsFirst() {
        // Child writes no constructor: no frame of its own, but Base's runs, then Child's starting values come in the creator's frame.
        val trace = ran(
            main(
                "        Child c = new Child();",
                "class Base {\n    int x = 1;\n    Base() {\n    }\n}\n\nclass Child extends Base {\n    int y = 2;\n}\n",
            ),
        )
        assertEquals(
            listOf("3:New(Child)", "8:Call(new Base)", "7:Assign(x)", "9:Return(new Base)", "13:Assign(y)", "3:Declare"),
            steps(trace),
        )
    }

    @Test
    fun aConstructorWithNoSuperCallHasTheOneJavaAdds() {
        val trace = ran(
            main(
                "        Child c = new Child();",
                "class Base {\n    Base() {\n    }\n}\n\nclass Child extends Base {\n    Child() {\n    }\n}\n",
            ),
        )
        assertEquals(listOf("3:New(Child)", "12:Call(new Child)", "7:Call(new Base)", "8:Return(new Base)", "13:Return(new Child)", "3:Declare"), steps(trace))
    }

    @Test
    fun aParentWithNoConstructorButStartingValuesStillSetsThemInTheChildsFrame() {
        val trace = ran(
            main(
                "        Child c = new Child(5);",
                "class Base {\n    int x = 1;\n}\n\nclass Child extends Base {\n    int y;\n    Child(int y) {\n        this.y = y;\n    }\n}\n",
            ),
        )
        assertEquals(listOf("3:New(Child)", "12:Call(new Child)", "7:Assign(x)", "13:Assign(y)", "14:Return(new Child)", "3:Declare"), steps(trace))
    }

    @Test
    fun superCallsRunTheParentsVersionOfAMethod() {
        val trace = ran(
            main(
                "        Puppy p = new Puppy();\n        System.out.println(p.sound());",
                "class Dog {\n    String sound() {\n        return \"Woof\";\n    }\n}\n\nclass Puppy extends Dog {\n    String sound() {\n        return super.sound() + \"!\";\n    }\n}\n",
            ),
        )
        assertEquals("Woof!\n", trace.stdout)
        val calls = steps(trace).filter { it.contains("Call(") }.map { it.substringAfter(":") }
        assertEquals(listOf("Call(Puppy.sound)", "Call(Dog.sound)"), calls)
    }

    @Test
    fun aHiddenFieldIsShownWithItsClassNameSoTheTwoAreTold() {
        val trace = ran(
            main(
                "        Child c = new Child();\n        System.out.println(c.name);",
                "class Parent {\n    String name = \"parent\";\n}\n\nclass Child extends Parent {\n    String name = \"child\";\n}\n",
            ),
        )
        val obj = trace.steps.last().heap.values.filterIsInstance<RecordObj>().single()
        assertEquals(listOf("Parent.name", "name"), obj.fields.map { it.name })
        val assigns = trace.steps.map { it.event }.filterIsInstance<Event.Assign>().map { (it.loc as Loc.Field).name }
        assertEquals(listOf("Parent.name", "name"), assigns)
    }

    // ---- The JDK as the judge ----

    @Test
    fun dispatchAndSuperMatchTheJdk() {
        sameAsJava(
            """
            public class Main {
                public static void main(String[] args) {
                    Animal[] zoo = {new Animal("a"), new Dog("d"), new Puppy("p"), new Cat("c")};
                    for (Animal a : zoo) {
                        System.out.println(a.describe() + " | " + a.sound() + " | " + a);
                    }
                    Animal x = zoo[2];
                    System.out.println(x instanceof Dog);
                    System.out.println(x instanceof Puppy);
                    System.out.println(zoo[3] instanceof Dog);
                    System.out.println(zoo[1] instanceof Animal);
                    Dog d = (Dog) x;
                    System.out.println(d.fetch());
                    System.out.println(Animal.count + " " + Dog.count);
                }
            }

            class Animal {
                static int count = 0;
                protected String name;

                Animal(String name) {
                    this.name = name;
                    count++;
                }

                String sound() {
                    return "...";
                }

                String describe() {
                    return name + " says " + sound();
                }

                public String toString() {
                    return "Animal(" + name + ")";
                }
            }

            class Dog extends Animal {
                Dog(String name) {
                    super(name + "!");
                }

                @Override
                String sound() {
                    return "Woof";
                }

                String fetch() {
                    return name + " fetches";
                }
            }

            class Puppy extends Dog {
                Puppy(String name) {
                    super(name);
                }

                @Override
                String sound() {
                    return super.sound() + " (squeaky)";
                }

                @Override
                public String toString() {
                    return "Puppy/" + super.toString();
                }
            }

            class Cat extends Animal {
                Cat(String n) {
                    super(n);
                }

                @Override
                String sound() {
                    return "Meow";
                }
            }
            """.trimIndent() + "\n",
        )
    }

    @Test
    fun abstractClassesAndInterfacesMatchTheJdk() {
        sameAsJava(
            """
            public class Main {
                public static void main(String[] args) {
                    Shape[] shapes = {new Circle(2), new Rect(2, 3), new Square(4)};
                    double total = 0;
                    for (Shape s : shapes) {
                        System.out.println(s.name() + " " + s.area() + " " + s.describe());
                        total += s.area();
                    }
                    System.out.println(total);
                    Printable p = new Square(1);
                    p.print();
                    System.out.println(Printable.PREFIX + "x");
                    System.out.println(((Shape) p).name());
                    Object o = p;
                    System.out.println(o instanceof Shape);
                    System.out.println(o instanceof Printable);
                    System.out.println(o instanceof Circle);
                }
            }

            interface Printable {
                String PREFIX = ">> ";

                void print();

                default String twice() {
                    return "twice";
                }
            }

            interface Named {
                String name();
            }

            abstract class Shape implements Named {
                abstract double area();

                String describe() {
                    return name() + " with area " + area();
                }
            }

            class Circle extends Shape {
                double r;

                Circle(double r) {
                    this.r = r;
                }

                double area() {
                    return 3 * r * r;
                }

                public String name() {
                    return "circle";
                }
            }

            class Rect extends Shape {
                double w;
                double h;

                Rect(double w, double h) {
                    this.w = w;
                    this.h = h;
                }

                double area() {
                    return w * h;
                }

                public String name() {
                    return "rect";
                }
            }

            class Square extends Rect implements Printable {
                Square(double s) {
                    super(s, s);
                }

                public String name() {
                    return "square";
                }

                public void print() {
                    System.out.println(PREFIX + name() + " " + twice());
                }
            }
            """.trimIndent() + "\n",
        )
    }

    @Test
    fun constructorOrderAndOverriddenCallsMatchTheJdk() {
        sameAsJava(
            """
            public class Main {
                public static void main(String[] args) {
                    Leaf l = new Leaf();
                    System.out.println(l.a + " " + l.b + " " + l.c);
                    new Leaf(3);
                    Mid m = new Mid();
                    System.out.println(m.show());
                }
            }

            class Root {
                int a = 1;

                Root() {
                    System.out.println("Root " + describe());
                }

                String describe() {
                    return "root a=" + a;
                }
            }

            class Mid extends Root {
                int b = 2;

                Mid() {
                    System.out.println("Mid " + b);
                }

                String describe() {
                    return "mid b=" + b;
                }

                String show() {
                    return describe() + "/" + super.describe();
                }
            }

            class Leaf extends Mid {
                int c = 3;

                Leaf() {
                    this(0);
                    System.out.println("Leaf() c=" + c);
                }

                Leaf(int n) {
                    super();
                    System.out.println("Leaf(int) c=" + c + " n=" + n);
                    c = c + n;
                }

                String describe() {
                    return "leaf c=" + c;
                }
            }
            """.trimIndent() + "\n",
        )
    }

    @Test
    fun hidingPrivateMethodsStaticsAndOverloadsMatchTheJdk() {
        sameAsJava(
            """
            public class Main {
                public static void main(String[] args) {
                    Parent p = new Child();
                    Child c = new Child();
                    System.out.println(p.v + " " + c.v + " " + ((Parent) c).v + " " + c.both());
                    System.out.println(p.run() + " " + c.run());
                    System.out.println(Parent.shared + " " + Child.shared);
                    Child.shared = 9;
                    System.out.println(Parent.shared);
                    System.out.println(Util.pick(p) + " " + Util.pick(c) + " " + Util.pick((Parent) c));
                    System.out.println(p.hello() + c.hello("x"));
                }
            }

            class Util {
                static String pick(Parent p) {
                    return "parent";
                }

                static String pick(Child c) {
                    return "child";
                }
            }

            class Parent {
                static int shared = 1;
                int v = 1;

                private String secret() {
                    return "parent-secret";
                }

                String run() {
                    return secret();
                }

                String hello() {
                    return "hi";
                }
            }

            class Child extends Parent {
                int v = 2;

                private String secret() {
                    return "child-secret";
                }

                String both() {
                    return v + "/" + super.v + "/" + this.v;
                }

                String hello(String s) {
                    return "hello " + s;
                }
            }
            """.trimIndent() + "\n",
        )
    }

    @Test
    fun interfacesWithDefaultMethodsAndTwoParentsMatchTheJdk() {
        sameAsJava(
            """
            public class Main {
                public static void main(String[] args) {
                    Both b = new Both();
                    System.out.println(b.hello());
                    System.out.println(b.bye());
                    Walker w = b;
                    Swimmer s = b;
                    System.out.println(w.move() + " " + s.move());
                    Mover m = new Plain();
                    System.out.println(m.move() + " " + m.twice());
                    Mover[] all = {b, new Plain()};
                    System.out.println(all.length);
                }
            }

            interface Mover {
                String move();

                default String twice() {
                    return move() + move();
                }
            }

            interface Walker extends Mover {
                default String move() {
                    return "walk";
                }
            }

            interface Swimmer extends Mover {
                default String move() {
                    return "swim";
                }
            }

            class Plain implements Mover {
                public String move() {
                    return "roll";
                }
            }

            class Both implements Walker, Swimmer {
                public String move() {
                    return Walker.super.move() + "+" + Swimmer.super.move();
                }

                String hello() {
                    return "both " + move();
                }

                String bye() {
                    return twice();
                }
            }
            """.trimIndent() + "\n",
        )
    }

    @Test
    fun exceptionsAndNullThroughHierarchiesMatchTheJdk() {
        sameAsJava(
            """
            public class Main {
                public static void main(String[] args) {
                    Animal a = new Cat();
                    Animal n = null;
                    System.out.println(n instanceof Animal);
                    System.out.println(a instanceof Cat);
                    Cat c = (Cat) a;
                    System.out.println("ok");
                    Dog d = (Dog) a;
                    System.out.println("never");
                }
            }

            class Animal {
            }

            class Cat extends Animal {
            }

            class Dog extends Animal {
            }
            """.trimIndent() + "\n",
        )
        sameAsJava(
            """
            public class Main {
                public static void main(String[] args) {
                    Shape s = null;
                    System.out.println(s.area());
                }
            }

            interface Shape {
                double area();
            }
            """.trimIndent() + "\n",
        )
        sameAsJava(
            """
            public class Main {
                public static void main(String[] args) {
                    Object o = new Sq();
                    Flat f = (Flat) o;
                    System.out.println(f.sides());
                    Round r = (Round) o;
                }
            }

            interface Flat {
                int sides();
            }

            interface Round {
            }

            class Sq implements Flat {
                public int sides() {
                    return 4;
                }
            }
            """.trimIndent() + "\n",
        )
    }

    @Test
    fun equalsHashCodeAndToStringAreInheritedAndOverridden() {
        sameAsJava(
            """
            public class Main {
                public static void main(String[] args) {
                    Pt a = new Pt(1, 2);
                    Pt b = new Pt(1, 2);
                    Pt3 c = new Pt3(1, 2, 3);
                    System.out.println(a.equals(b) + " " + a.equals(c) + " " + c.equals(a) + " " + (a == b));
                    System.out.println(a + " " + c + " " + a.hashCode() + " " + c.hashCode());
                    Object o = c;
                    System.out.println(o.equals(c) + " " + o.toString());
                    Plain p = new Plain();
                    System.out.println(p.equals(p) + " " + p.equals(new Plain()) + " " + (p.hashCode() == p.hashCode()));
                    System.out.println(p.toString().startsWith("Plain@"));
                    Sub s = new Sub();
                    System.out.println(s.toString().startsWith("Sub@") + " " + s.fromSuper().startsWith("Sub@"));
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
                public boolean equals(Object o) {
                    if (!(o instanceof Pt)) {
                        return false;
                    }
                    Pt p = (Pt) o;
                    return x == p.x && y == p.y;
                }

                @Override
                public int hashCode() {
                    return 31 * x + y;
                }

                @Override
                public String toString() {
                    return "(" + x + "," + y + ")";
                }
            }

            class Pt3 extends Pt {
                int z;

                Pt3(int x, int y, int z) {
                    super(x, y);
                    this.z = z;
                }

                @Override
                public String toString() {
                    return "(" + x + "," + y + "," + z + ")";
                }
            }

            class Plain {
            }

            class Sub extends Plain {
                String fromSuper() {
                    return super.toString();
                }
            }
            """.trimIndent() + "\n",
        )
    }

    @Test
    fun covariantReturnsProtectedAndInheritedStaticMethodsMatchTheJdk() {
        sameAsJava(
            """
            public class Main {
                public static void main(String[] args) {
                    Maker m = new BigMaker();
                    Thing t = m.make();
                    System.out.println(t.label());
                    BigMaker b = new BigMaker();
                    BigThing bt = b.make();
                    System.out.println(bt.label() + " " + bt.big());
                    System.out.println(Maker.twice(3) + " " + BigMaker.twice(4));
                    b.bump();
                    b.bump();
                    System.out.println(b.level);
                }
            }

            class Thing {
                String label() {
                    return "thing";
                }
            }

            class BigThing extends Thing {
                String label() {
                    return "big thing";
                }

                int big() {
                    return 100;
                }
            }

            class Maker {
                protected int level = 0;

                Thing make() {
                    return new Thing();
                }

                static int twice(int n) {
                    return n * 2;
                }

                protected void bump() {
                    level++;
                }
            }

            class BigMaker extends Maker {
                @Override
                BigThing make() {
                    return new BigThing();
                }

                @Override
                public void bump() {
                    level += 10;
                    super.bump();
                }
            }
            """.trimIndent() + "\n",
        )
    }

    @Test
    fun fieldsAndStaticsOfParentsAreUsedByBareNameAndWritten() {
        sameAsJava(
            """
            public class Main {
                public static void main(String[] args) {
                    Kid k = new Kid();
                    k.grow();
                    k.grow();
                    System.out.println(k.size + " " + k.count + " " + Kid.total() + " " + Dad.made);
                    Dad d = k;
                    System.out.println(d.size);
                    Kid[] kids = {k, new Kid()};
                    int sum = 0;
                    for (Dad x : kids) {
                        sum += x.size;
                    }
                    System.out.println(sum + " " + (d == k) + " " + (kids[1] == d));
                }
            }

            class Dad {
                static int made = 0;
                int size = 10;
                protected int count;

                Dad() {
                    made++;
                }

                static int total() {
                    return made * 100;
                }
            }

            class Kid extends Dad {
                int size = 1;

                void grow() {
                    size++;
                    super.size += 5;
                    this.count = count + 2;
                    ((Dad) this).size++;
                    made += 0;
                }
            }
            """.trimIndent() + "\n",
        )
    }

    @Test
    fun aTreeOfAbstractNodesMatchesTheJdk() {
        sameAsJava(
            """
            public class Main {
                public static void main(String[] args) {
                    Node e = new Add(new Num(2), new Mul(new Num(3), new Num(4)));
                    System.out.println(e.eval() + " " + e);
                    Node[] parts = {new Num(1), e, null};
                    for (Node n : parts) {
                        System.out.println(n == null ? "none" : n.show());
                    }
                    System.out.println(pick(new Num(9)) + pick(e));
                }

                static String pick(Node n) {
                    return "node ";
                }

                static String pick(Num n) {
                    return "num ";
                }
            }

            abstract class Node {
                abstract int eval();

                String show() {
                    return getClass2() + "=" + eval();
                }

                String getClass2() {
                    return "node";
                }
            }

            class Num extends Node {
                int v;

                Num(int v) {
                    this.v = v;
                }

                int eval() {
                    return v;
                }

                public String toString() {
                    return "" + v;
                }

                String getClass2() {
                    return "num";
                }
            }

            abstract class Bin extends Node {
                Node l;
                Node r;

                Bin(Node l, Node r) {
                    this.l = l;
                    this.r = r;
                }
            }

            class Add extends Bin {
                Add(Node l, Node r) {
                    super(l, r);
                }

                int eval() {
                    return l.eval() + r.eval();
                }

                public String toString() {
                    return "(" + l + " + " + r + ")";
                }
            }

            class Mul extends Bin {
                Mul(Node l, Node r) {
                    super(l, r);
                }

                int eval() {
                    return l.eval() * r.eval();
                }

                public String toString() {
                    return l + " * " + r;
                }
            }
            """.trimIndent() + "\n",
        )
    }

    @Test
    fun interfaceConstantsAndGenericTreatmentOfNullAndEquality() {
        sameAsJava(
            """
            public class Main {
                public static void main(String[] args) {
                    Gauge g = new Meter();
                    Probe p = new Meter();
                    Object o = g;
                    System.out.println(Gauge.LIMIT + " " + g.limit() + " " + (g == o) + " " + (p == o) + " " + (g != null));
                    System.out.println(o instanceof Probe);
                    Gauge n = null;
                    System.out.println(n == null);
                    Gauge pick = n == null ? g : null;
                    System.out.println(pick.limit());
                    Meter m = new Meter();
                    Gauge ga = m;
                    Probe pr = m;
                    System.out.println(ga.limit() + pr.name());
                }
            }

            interface Gauge {
                int LIMIT = 40 + 2;

                default int limit() {
                    return LIMIT;
                }
            }

            interface Probe {
                String name();
            }

            class Meter implements Gauge, Probe {
                public String name() {
                    return "meter";
                }
            }
            """.trimIndent() + "\n",
        )
    }

    // ---- What javac refuses ----

    private val animals = "abstract class Animal {\n    abstract String sound();\n}\n\nclass Dog extends Animal {\n    String sound() {\n        return \"Woof\";\n    }\n}\n"

    @Test
    fun anAbstractClassOrInterfaceCannotBeCreated() {
        refused(main("        Animal a = new Animal();", animals), "E020@3")
        refused(main("        Flyer f = new Flyer();", "interface Flyer {\n    void fly();\n}\n"), "E020@3")
    }

    @Test
    fun aClassThatIsNotAbstractMustImplementWhatItInherits() {
        refusedIn("", "interface Flyer {\n    void fly();\n}\n\nclass Bird implements Flyer {\n}\n", "E021@5")
        refusedIn("", "abstract class A {\n    abstract void f();\n}\n\nclass B extends A {\n}\n", "E021@5")
        refusedIn("", "class A {\n    abstract void f();\n}\n", "E021@1")
        // Written with a different parameter list does not count.
        refusedIn("", "interface Flyer {\n    void fly(int n);\n}\n\nclass Bird implements Flyer {\n    public void fly() { }\n}\n", "E021@5")
        // An abstract class need not, and a class that does is fine.
        sameAsJava(main("        System.out.println(\"ok\");", "interface Flyer {\n    void fly();\n}\n\nabstract class A implements Flyer {\n}\n\nclass B extends A {\n    public void fly() { }\n}\n"))
    }

    @Test
    fun aParentsValueNeedsACastToGoIntoAChild() {
        refused(main("        Animal a = new Dog();\n        Dog d = a;", animals), "E027@4")
        refused(main("        Object o = new Dog();\n        Dog d = o;", animals), "E027@4")
        refused(main("        Animal a = new Dog();\n        Dog d = a;\n        String s = d;", animals), "E027@4", "E003@5")
    }

    @Test
    fun inheritanceMustMakeSense() {
        refusedIn("", "class A extends B {\n}\nclass B extends A {\n}\n", "E036@1")
        refusedIn("", "final class A {\n}\nclass B extends A {\n}\n", "E037@3")
        refusedIn("", "interface I {\n}\nclass B extends I {\n}\n", "E038@3")
        refusedIn("", "class A {\n}\nclass B implements A {\n}\n", "E038@3")
        refusedIn("", "class A {\n}\ninterface I extends A {\n}\n", "E038@3")
        refusedIn("", "class B extends Nothing {\n}\n", "E026@1")
    }

    @Test
    fun aMethodThatReplacesAnotherKeepsItsAccessAndItsReturnType() {
        refusedIn("", "class A {\n    public void f() { }\n}\n\nclass B extends A {\n    void f() { }\n}\n", "E035@6")
        refusedIn("", "interface I {\n    void f();\n}\n\nclass B implements I {\n    void f() { }\n}\n", "E035@6")
        refusedIn("", "class A {\n    protected void f() { }\n}\n\nclass B extends A {\n    void f() { }\n}\n", "E035@6")
        refusedIn("", "class A {\n    String f() {\n        return \"\";\n    }\n}\n\nclass B extends A {\n    int f() {\n        return 1;\n    }\n}\n", "E039@8")
        refusedIn("", "class A {\n    final void f() { }\n}\n\nclass B extends A {\n    void f() { }\n}\n", "E040@6")
        refusedIn("", "class A {\n}\n\nclass B extends A {\n    @Override\n    void f() { }\n}\n", "E041@5")
        refusedIn("", "class A {\n    void f(int n) { }\n}\n\nclass B extends A {\n    @Override\n    void f(String s) { }\n}\n", "E041@6")
        // @Override on a method of Object is fine; a wider access is fine; a narrower return type is fine.
        sameAsJava(
            main(
                "        System.out.println(new B().f());",
                "class A {\n    protected Object f() {\n        return \"a\";\n    }\n}\n\nclass B extends A {\n    @Override\n    public String f() {\n        return \"b\";\n    }\n\n    @Override\n    public String toString() {\n        return \"B\";\n    }\n}\n",
            ),
        )
    }

    @Test
    fun aMethodNeedsABodyOnlyIfItIsNotAbstract() {
        refusedIn("", "class A {\n    void f();\n}\n", "E042@2")
        refusedIn("", "abstract class A {\n    abstract void f() { }\n}\n", "E042@2")
        refusedIn("", "interface I {\n    void f() { }\n}\n", "E042@2")
        refusedIn("", "interface I {\n    default void f();\n}\n", "E042@2")
    }

    @Test
    fun theParentsConstructorMustBeFound() {
        refusedIn("", "class A {\n    A(int n) { }\n}\n\nclass B extends A {\n    B() { }\n}\n", "E009@6")
        refusedIn("", "class A {\n    A(int n) { }\n}\n\nclass B extends A {\n}\n", "E009@5")
        refusedIn("", "class A {\n    A(int n) { }\n}\n\nclass B extends A {\n    B() {\n        super();\n    }\n}\n", "E009@7")
        refusedIn("", "class A {\n    A(int n) { }\n}\n\nclass B extends A {\n    B() {\n        super(\"x\");\n    }\n}\n", "E009@7")
        refusedIn("", "class A {\n    private A() { }\n}\n\nclass B extends A {\n}\n", "E019@5")
        refusedIn("", "class A {\n}\n\nclass B extends A {\n    B() {\n        int x = 1;\n        super();\n    }\n}\n", "E033@7")
        refusedIn("", "class A {\n}\n\nclass B extends A {\n    B() {\n        super(5);\n    }\n}\n", "E009@6")
        // Both exist: fine.
        sameAsJava(main("        new B();", "class A {\n    A() {\n        System.out.println(\"A\");\n    }\n\n    A(int n) { }\n}\n\nclass B extends A {\n}\n"))
    }

    @Test
    fun membersOfParentsAreFoundOrRefused() {
        refused(main("        B b = new B();\n        System.out.println(b.secret);", "class A {\n    private int secret = 1;\n}\n\nclass B extends A {\n}\n"), "E019@4")
        refusedIn("", "class A {\n    private int secret = 1;\n}\n\nclass B extends A {\n    int get() {\n        return secret;\n    }\n}\n", "E019@7")
        refused(main("        B b = new B();\n        b.hidden();", "class A {\n    private void hidden() { }\n}\n\nclass B extends A {\n}\n"), "E019@4")
        refusedIn("", "class A {\n    void f() { }\n}\n\nclass B extends A {\n    static void g() {\n        super.f();\n    }\n}\n", "E011@7")
        refusedIn("", "abstract class A {\n    abstract void f();\n}\n\nclass B extends A {\n    void f() {\n        super.f();\n    }\n}\n", "E043@7")
        refused(main("        B b = new B();\n        b.nothing();", "class A {\n}\n\nclass B extends A {\n}\n"), "E018@4")
        sameAsJava(main("        B b = new B();\n        System.out.println(b.get() + b.shout());", "class A {\n    protected int v = 4;\n\n    String shout() {\n        return \"A\";\n    }\n}\n\nclass B extends A {\n    int get() {\n        return v + this.v + super.v;\n    }\n}\n"))
    }

    @Test
    fun javaClassesAndArrayCovarianceAreNotSupportedYet() {
        val d = runtime.check(main("", "class E extends Number {\n}\n"))
        assertEquals(listOf("class Number"), d.map { it.feature })
        val e = runtime.check(main("        Dog[] dogs = new Dog[2];\n        Animal[] zoo = dogs;", animals))
        assertEquals(listOf("an array of Dog used as an Animal[]"), e.map { it.feature })
    }

    @Test
    fun theMessagesOfTheNewErrorsAreShortAndPlain() {
        fun said(source: String) = runtime.check(source).single().let { Triple(it.code, it.message, it.hint) }
        assertEquals(
            Triple("E020", "Animal is abstract. It cannot be created with new.", "Make an object of a class that extends or implements it."),
            said(main("        Animal a = new Animal();", animals)),
        )
        assertEquals(
            Triple("E021", "Bird must implement fly() from Flyer.", "Write fly() in Bird, or declare Bird abstract."),
            said(main("", "interface Flyer {\n    void fly();\n}\n\nclass Bird implements Flyer {\n}\n")),
        )
        assertEquals(
            Triple("E027", "Animal is not always a Dog.", "Add a cast: (Dog)."),
            said(main("        Animal a = new Dog();\n        Dog d = a;", animals)),
        )
        assertEquals(
            Triple("E035", "f() replaces a public method of A, so it must be public.", "Write public in front of it."),
            said(main("", "class A {\n    public void f() { }\n}\n\nclass B extends A {\n    void f() { }\n}\n")),
        )
        assertEquals(
            Triple("E041", "f(String) has @Override, but no parent class or interface has a method like it.", "Check the name and the parameter types against the parent's method."),
            said(main("", "class A {\n}\n\nclass B extends A {\n    @Override\n    void f(String s) { }\n}\n")),
        )
        assertEquals(
            Triple("E033", "super(...) can only be the first statement of a constructor.", null),
            said(main("", "class A {\n}\n\nclass B extends A {\n    B() {\n        int x = 1;\n        super();\n    }\n}\n")),
        )
        assertEquals(
            Triple("E009", "No version of A takes ().", "Available: A(int)."),
            said(main("", "class A {\n    A(int n) { }\n}\n\nclass B extends A {\n    B() { }\n}\n")),
        )
    }
}
