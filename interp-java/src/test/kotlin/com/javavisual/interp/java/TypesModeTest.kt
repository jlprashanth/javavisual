package com.javavisual.interp.java

import com.javavisual.trace.Diagnostic
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.Trace
import com.javavisual.trace.WriteMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** `assemble` in `TYPES` mode (INTERPRETER_SPEC section 10.1): the learner's classes, then a generated `Main` whose `main` is the test's driver. */
class TypesModeTest {
    private val runtime = JavaRuntime()

    private val dog = listOf(
        "class Dog {",
        "    String name;",
        "",
        "    Dog(String name) {",
        "        this.name = name;",
        "    }",
        "",
        "    String speak() {",
        "        return name + \" says Woof\";",
        "    }",
        "}",
    )

    private fun assemble(code: List<String>, driver: List<String>) = runtime.assemble(WriteMode.TYPES, code, driver = driver)

    private fun trace(source: String): Trace = when (val result = runtime.run(RunRequest(source))) {
        is RunResult.Ran -> result.trace
        is RunResult.Rejected -> throw AssertionError("rejected: ${result.diagnostics}")
    }

    private fun rejected(source: String): List<Diagnostic> = when (val result = runtime.run(RunRequest(source))) {
        is RunResult.Rejected -> result.diagnostics
        is RunResult.Ran -> throw AssertionError("ran: ${result.trace.stdout}")
    }

    @Test
    fun theClassesComeFirstAndTheDriverIsTheBodyOfMain() {
        val assembled = assemble(dog, listOf("Dog d = new Dog(\"Rex\");", "System.out.println(d.speak());"))
        assertEquals(
            dog.joinToString("\n") + "\n" +
                "\n" +
                "public class Main {\n" +
                "    public static void main(String[] args) {\n" +
                "        Dog d = new Dog(\"Rex\");\n" +
                "        System.out.println(d.speak());\n" +
                "    }\n" +
                "}\n",
            assembled.source,
        )
        // Code line N is line N of the program, and nothing is moved.
        assertEquals(1, assembled.editableFromLine)
        assertEquals(11, assembled.editableLineCount)
        assertEquals(0, assembled.indent)
        assertEquals("Rex says Woof\n", trace(assembled.source).stdout)
    }

    @Test
    fun severalClassesAndBlankLinesAreKeptAsTheyAre() {
        val code = listOf("class A {", "    int x = 1;", "}", "", "", "class B {", "    int y = 2;", "}")
        val assembled = assemble(code, listOf("System.out.println(new A().x + new B().y);"))
        assertEquals(8, assembled.editableLineCount)
        assertEquals("class B {", assembled.source.split('\n')[5])
        assertEquals("3\n", trace(assembled.source).stdout)
    }

    @Test
    fun anEmptyEditorLeavesOneBlankLineAboveMainSoTheEditorFrameIsStable() {
        // The app finds the lines around the learner's code by assembling one empty line.
        val assembled = assemble(listOf(""), listOf("System.out.println(1);"))
        assertEquals(1, assembled.editableFromLine)
        assertEquals(1, assembled.editableLineCount)
        assertEquals("\n\npublic class Main {\n    public static void main(String[] args) {\n        System.out.println(1);\n    }\n}\n", assembled.source)
    }

    @Test
    fun givenLinesAreRefused() {
        assertThrows(IllegalArgumentException::class.java) {
            runtime.assemble(WriteMode.TYPES, dog, given = listOf("int n = 1;"), driver = listOf("System.out.println(1);"))
        }
    }

    @Test
    fun theLearnersClassesMayImportWhatTheyNeed() {
        // Unlike functions mode there is a place above the code, so `import` is allowed.
        val assembled = assemble(
            listOf("import java.util.Arrays;", "", "class Bag {", "    int[] items = {3, 1, 2};", "    String show() { return Arrays.toString(items); }", "}"),
            listOf("System.out.println(new Bag().show());"),
        )
        assertEquals("[3, 1, 2]\n", trace(assembled.source).stdout)
    }

    // ---- What goes wrong on a driver line is the learner's classes not fitting the test ----

    private fun errorOnDriver(code: List<String>, driver: List<String>): Diagnostic {
        val assembled = assemble(code, driver)
        val first = rejected(assembled.source).first()
        // The driver starts below the classes: after them, a blank line, `public class Main {` and `main`.
        assertTrue("line ${first.span.startLine} is a driver line", first.span.startLine > code.size + 3)
        return first
    }

    @Test
    fun aMissingMethodIsE018WithTheClassAndMethodNamed() {
        val d = errorOnDriver(dog, listOf("Dog d = new Dog(\"Rex\");", "System.out.println(d.bark());"))
        assertEquals("E018", d.code)
        assertEquals("Dog has no method named bark.", d.message)
        assertEquals(dog.size + 5, d.span.startLine)
    }

    @Test
    fun aMissingFieldIsE018WithTheHintOfASimilarName() {
        val d = errorOnDriver(dog, listOf("Dog d = new Dog(\"Rex\");", "System.out.println(d.age);"))
        assertEquals("E018", d.code)
        assertEquals("Dog has no field named age.", d.message)
        assertEquals("Did you mean name?", d.hint)
    }

    @Test
    fun aMissingClassIsE026() {
        val d = errorOnDriver(listOf("class Cat {", "}"), listOf("Dog d = new Dog(\"Rex\");", "System.out.println(d.speak());"))
        assertEquals("E026", d.code)
        assertEquals("There is no type named Dog.", d.message)
    }

    @Test
    fun aConstructorThatTakesOtherValuesIsE009() {
        val d = errorOnDriver(dog, listOf("Dog d = new Dog();", "System.out.println(d.speak());"))
        assertEquals("E009", d.code)
        assertEquals("No version of Dog takes ().", d.message)
        assertEquals("Available: Dog(String).", d.hint)
    }

    @Test
    fun aMethodThatTakesOtherValuesIsE009() {
        val d = errorOnDriver(dog, listOf("Dog d = new Dog(\"Rex\");", "System.out.println(d.speak(1));"))
        assertEquals("E009", d.code)
        assertEquals("No version of speak takes (int).", d.message)
    }

    @Test
    fun aVoidMethodUsedAsAValueIsE008() {
        val d = errorOnDriver(listOf("class Dog {", "    void speak() {", "        System.out.println(\"Woof\");", "    }", "}"), listOf("Dog d = new Dog();", "System.out.println(d.speak());"))
        assertEquals("E008", d.code)
    }

    @Test
    fun aPrivateMemberIsE019BecauseMainIsAnotherClass() {
        val method = errorOnDriver(listOf("class Dog {", "    private String speak() {", "        return \"Woof\";", "    }", "}"), listOf("System.out.println(new Dog().speak());"))
        assertEquals("E019", method.code)
        assertEquals("speak() is private in Dog.", method.message)
        val field = errorOnDriver(listOf("class Dog {", "    private int age;", "}"), listOf("System.out.println(new Dog().age);"))
        assertEquals("E019", field.code)
        assertEquals("age is private in Dog.", field.message)
    }

    @Test
    fun anInstanceMethodCalledOnTheClassIsE011() {
        val d = errorOnDriver(listOf("class Util {", "    int twice(int x) {", "        return x * 2;", "    }", "}"), listOf("System.out.println(Util.twice(3));"))
        assertEquals("E011", d.code)
    }

    @Test
    fun aValueOfAnotherKindKeptInATypedVariableIsE003() {
        val d = errorOnDriver(listOf("class Dog {", "    String age() {", "        return \"3\";", "    }", "}"), listOf("Dog d = new Dog();", "int a = d.age();", "System.out.println(a);"))
        assertEquals("E003", d.code)
        assertEquals("String cannot be used where int is needed.", d.message)
    }

    @Test
    fun aClassThatIsNotAKindOfTheOtherIsE003BetweenTwoClasses() {
        val d = errorOnDriver(listOf("class Animal {", "}", "", "class Dog {", "}"), listOf("Animal a = new Dog();", "System.out.println(a != null);"))
        assertEquals("E003", d.code)
        assertEquals("Dog cannot be used where Animal is needed.", d.message)
    }

    @Test
    fun aParentWhereAChildIsWantedIsE027() {
        val d = errorOnDriver(
            listOf("class Animal {", "}", "", "class Dog extends Animal {", "    Animal self() {", "        return this;", "    }", "}"),
            listOf("Dog d = new Dog();", "Dog e = d.self();"),
        )
        assertEquals("E027", d.code)
    }

    @Test
    fun anErrorInTheLearnersClassesIsOnTheirOwnLine() {
        val code = listOf("class Dog {", "    int age = \"old\";", "}")
        val d = rejected(assemble(code, listOf("System.out.println(new Dog().age);")).source).first()
        assertEquals("E003", d.code)
        assertEquals(2, d.span.startLine)
    }

    @Test
    fun aFileWithTheEntryClassAlreadyInTheLearnersCodeIsNotTheGeneratedMain() {
        // The learner's classes never include `Main`; if one does, two classes named Main is a compile error, not a crash.
        val d = rejected(assemble(listOf("public class Main {", "}"), listOf("System.out.println(1);")).source)
        assertTrue(d.isNotEmpty())
    }
}
