package com.javavisual.interp.java

import com.javavisual.interp.java.narrate.Calc
import com.javavisual.interp.java.narrate.Explain
import com.javavisual.interp.java.narrate.Narrator
import com.javavisual.trace.Event
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The exact narration lines of INTERPRETER_SPEC section 5, rows N01 to N20, N26, N27 and N31,
 * and N33 and N34 (`==` between objects, the working of a calculation), checked on real runs.
 */
class NarratorTest {
    private val runtime = JavaRuntime()

    private fun steps(body: String): List<Step> {
        val source = "public class Main {\n    public static void main(String[] args) {\n$body\n    }\n}\n"
        return when (val result = runtime.run(RunRequest(source))) {
            is RunResult.Ran -> result.trace.steps
            is RunResult.Rejected -> throw AssertionError("rejected: ${result.diagnostics}")
        }
    }

    /** The narration of every step of [body], without Start and End. */
    private fun narrations(body: String): List<String> = steps(body).drop(1).dropLast(1).map { it.narration }

    private fun last(body: String): String = narrations(body).last()

    @Test
    fun n01AndN31StartAndEnd() {
        val steps = steps("int a = 5;")
        assertEquals("The program starts in main.", steps.first().narration)
        assertEquals("main is finished. The program ends.", steps.last().narration)
    }

    @Test
    fun n02DeclarationWithAPlainValue() {
        assertEquals("New variable a holds 5.", last("int a = 5;"))
        assertEquals("New variable b holds 5.", last("int a = 5; int b = a;"))
        assertEquals("New variable s holds \"hi\".", last("String s = \"hi\";"))
        assertEquals("New variable c holds 'x'.", last("char c = 'x';"))
    }

    @Test
    fun n03DeclarationWithACalculation() {
        assertEquals("a + b is 3 + 4 = 7. New variable c holds 7.", last("int a = 3; int b = 4; int c = a + b;"))
        // Nothing to fill in: one operator gives the result at once.
        assertEquals("2 * 4 is 8. New variable a holds 8.", last("int a = 2 * 4;"))
    }

    /** N34: two or more operators are worked out one at a time, in Java's order, with Java's result at each step. */
    @Test
    fun workingOfACalculationOneOperatorAtATime() {
        // Day 12, Watch part 2, line 10 (FEEDBACK.md).
        assertEquals(
            "25 + (kg - 10) * 4 is 25 + (12 - 10) * 4 = 25 + 2 * 4 = 25 + 8 = 33. cost changes from 0 to 33.",
            last("int kg = 12;\nint cost = 0;\ncost = 25 + (kg - 10) * 4;"),
        )
        // Nothing to fill in: the source is the first step.
        assertEquals("2 + 3 * 4 = 2 + 12 = 14. New variable a holds 14.", last("int a = 2 + 3 * 4;"))
        // Left side first, then the right side, then the operator between them.
        assertEquals(
            "a * b + c * d is 2 * 3 + 4 * 5 = 6 + 4 * 5 = 6 + 20 = 26. New variable r holds 26.",
            last("int a = 2, b = 3, c = 4, d = 5;\nint r = a * b + c * d;"),
        )
        assertEquals("a - b - c is 10 - 3 - 2 = 7 - 2 = 5. New variable r holds 5.", last("int a = 10, b = 3, c = 2;\nint r = a - b - c;"))
        // Java's result at each step: integer division, overflow, char arithmetic.
        assertEquals("a / b * b is 7 / 2 * 2 = 3 * 2 = 6. New variable r holds 6.", last("int a = 7, b = 2;\nint r = a / b * b;"))
        assertEquals(
            "big + 1 - 1 is 2147483647 + 1 - 1 = -2147483648 - 1 = 2147483647. New variable r holds 2147483647.",
            last("int big = 2147483647;\nint r = big + 1 - 1;"),
        )
        assertEquals("c - 'a' + k is 'y' - 'a' + 3 = 24 + 3 = 27. New variable r holds 27.", last("char c = 'y';\nint k = 3;\nint r = c - 'a' + k;"))
        assertEquals("a / 2.0 + b is 7 / 2.0 + 1 = 3.5 + 1 = 4.5. New variable r holds 4.5.", last("int a = 7, b = 1;\ndouble r = a / 2.0 + b;"))
        // A minus sign in front of a name changes nothing in the text, so it is no step of its own.
        assertEquals("-x * 2 + 1 is -3 * 2 + 1 = -6 + 1 = -5. New variable r holds -5.", last("int x = 3;\nint r = -x * 2 + 1;"))
        assertEquals("-(a + b) * 2 is -(3 + 4) * 2 = -7 * 2 = -14. New variable r holds -14.", last("int a = 3, b = 4;\nint r = -(a + b) * 2;"))
        // A cast shows the value it gave.
        assertEquals("(double) a / b + 1 is 7.0 / 2 + 1 = 3.5 + 1 = 4.5. New variable r holds 4.5.", last("int a = 7, b = 2;\ndouble r = (double) a / b + 1;"))
        // Assignment, print, condition and loop check all show it; a test ends with its result after a colon.
        assertEquals("a + b * 2 is 1 + 2 * 2 = 1 + 4 = 5. Print \"5\" and end the line.", last("int a = 1, b = 2;\nSystem.out.println(a + b * 2);"))
        assertEquals(
            "a + b > c * 2 is 3 + 4 > 5 * 2 = 7 > 5 * 2 = 7 > 10: false. Skip the if block.",
            last("int a = 3, b = 4, c = 5;\nif (a + b > c * 2) { }"),
        )
        assertEquals(
            "i * i <= n is 3 * 3 <= 10 = 9 <= 10: true. Run the loop body (round 1).",
            narrations("int n = 10;\nint i = 3;\nwhile (i * i <= n) {\n    i++;\n}")[2],
        )
        assertEquals("n % 2 == 0 is 7 % 2 == 0 = 1 == 0: false. Go to the else part.", last("int n = 7;\nif (n % 2 == 0) { } else { }"))
        // A wrapper against a number compares values, so it is worked out like numbers.
        assertEquals("x + 1 == 129 is 128 + 1 == 129 = 129 == 129: true. Go into the if block.", last("Integer x = 128;\nif (x + 1 == 129) { }"))
    }

    /** N34: one operator, or anything the working does not show, keeps the one-line form. */
    @Test
    fun otherCalculationsKeepTheOneLineForm() {
        assertEquals("a + b is 3 + 4 = 7. New variable c holds 7.", last("int a = 3; int b = 4; int c = a + b;"))
        assertEquals("i == 0 && i < 1 is 0 == 0 && 0 < 1: true. Go into the if block.", last("int i = 0; if (i == 0 && i < 1) { }"))
        assertEquals("i == 1 || i + 1 > 2 is 0 == 1 || 0 + 1 > 2: false. Skip the if block.", last("int i = 0; if (i == 1 || i + 1 > 2) { }"))
        assertEquals("!(a + b > 2 * a) is !(3 + 4 > 2 * 3) = false. New variable r holds false.", last("int a = 3, b = 4;\nboolean r = !(a + b > 2 * a);"))
        assertEquals(
            "n % 2 == 0 ? n / 2 : n * 3 + 1 is 22. New variable r holds 22.",
            last("int n = 7;\nint r = n % 2 == 0 ? n / 2 : n * 3 + 1;"),
        )
        assertEquals("i++ * 2 + 1 is 5 * 2 + 1 = 11. New variable r holds 11.", last("int i = 5;\nint r = i++ * 2 + 1;"))
        assertEquals("Math.max(a, b) * 2 + 1 is 7 * 2 + 1 = 15. New variable r holds 15.", last("int a = 3, b = 7;\nint r = Math.max(a, b) * 2 + 1;"))
        // Text joined with + is not arithmetic: one line, as before.
        assertEquals(
            "\"n: \" + a + b is \"n: \" + 3 + 4 = \"n: 34\". New variable s holds \"n: 34\".",
            last("int a = 3, b = 4;\nString s = \"n: \" + a + b;"),
        )
    }

    /** N34: working that would make the line longer than [Narrator.WORKING_MAX] is shortened, then left out. */
    @Test
    fun workingThatDoesNotFitIsShortenedThenLeftOut() {
        // With the source text in front the line would be 124 characters; without it, it is 95.
        assertEquals(
            "1250 * 17 + 1250 * 3 = 21250 + 1250 * 3 = 21250 + 3750 = 25000. total changes from 0 to 25000.",
            last("int price = 1250;\nint count = 17;\nint total = 0;\ntotal = price * count + price * 3;"),
        )
        // No form of the working fits (the shorter one would be 125): the one-line form, as before.
        assertEquals(
            "a * b + c * d - e is 12345 * 6 + 23456 * 7 - 9 = 238253. New variable r holds 238253.",
            last("int a = 12345, b = 6, c = 23456, d = 7, e = 9;\nint r = a * b + c * d - e;"),
        )
    }

    /** Every line that shows working stays within its limit, whatever the names and values. */
    @Test
    fun linesWithWorkingStayWithinTheirLimit() {
        val names = listOf("a", "total", "numberOfApples")
        val values = listOf("7", "-12", "123456789")
        for (name in names) {
            for (value in values) {
                val body = "int $name = $value;\nint r = $name * 3 + $name % 4 - 2 * $name;\nif ($name + 1 > $name * 2 - 5) { }\nSystem.out.println($name / 2 + $name * $name);"
                for (line in narrations(body)) {
                    val explained = line.substringBefore(". ")
                    // The working has at least two `=` between its steps.
                    if (Regex(" = ").findAll(explained).count() >= 2) assertTrue("${line.length}: $line", line.length <= Narrator.WORKING_MAX)
                    assertTrue("${line.length}: $line", line.length <= Narrator.MAX_LENGTH)
                }
            }
        }
    }

    /** N33: `==` and `!=` between two objects say whether both sides are the same object. */
    @Test
    fun equalsBetweenTwoObjectsTellsWhetherTheyAreTheSameObject() {
        // Day 11, Watch part 2 (FEEDBACK.md).
        val day11 = narrations(
            "Integer x = 127;\nInteger y = 127;\nSystem.out.println(x == y);\nInteger p = 128;\nInteger q = 128;\nSystem.out.println(p == q);",
        )
        assertEquals("x == y is true: x and y are the same Integer object. Print \"true\" and end the line.", day11[2])
        assertEquals("p == q is false: p and q are two different Integer objects. Print \"false\" and end the line.", day11[5])
        assertEquals(
            "p != q is true: p and q are two different Integer objects. New variable d holds true.",
            last("Integer p = 128;\nInteger q = 128;\nboolean d = p != q;"),
        )
        assertEquals(
            "x != y is false: x and y are the same Integer object. Skip the if block.",
            last("Integer x = 5;\nInteger y = x;\nif (x != y) { }"),
        )
        assertEquals(
            "a == b is true: a and b are the same String object. New variable same holds true.",
            last("String a = \"hi\";\nString b = \"hi\";\nboolean same = a == b;"),
        )
        assertEquals(
            "a == c is false: a and c are two different String objects. Go to the else part.",
            last("String a = \"hi\";\nString c = a + \"\";\nif (a == c) { } else { }"),
        )
        // Sides that are not plain names.
        assertEquals(
            "(x) == Integer.valueOf(1000) is false: the two sides are two different Integer objects. Skip the if block.",
            last("Integer x = 1000;\nif ((x) == Integer.valueOf(1000)) { }"),
        )
        // An object against a number compares values, as before.
        assertEquals("x == k is 128 == 128 = true. New variable b holds true.", last("Integer x = 128;\nint k = 128;\nboolean b = x == k;"))
        // A side that is null is not an object: the line is as before.
        assertEquals("n == null is null == null = true. New variable b holds true.", last("Integer n = null;\nboolean b = n == null;"))
    }

    @Test
    fun n04DeclarationWithoutAValue() {
        assertEquals("New variable x has no value yet.", last("int x;"))
        assertEquals("x gets its first value, 5.", last("int x; x = 5;"))
    }

    @Test
    fun n05Assignment() {
        assertEquals("sum + i is 3 + 3 = 6. sum changes from 3 to 6.", last("int sum = 3; int i = 3; sum = sum + i;"))
        assertEquals("x changes from 1 to 9.", last("int x = 1; x = 9;"))
    }

    @Test
    fun n06CompoundAssignment() {
        assertEquals("sum += i adds 3. sum changes from 3 to 6.", last("int sum = 3; int i = 3; sum += i;"))
        assertEquals("x -= 4 subtracts 4. x changes from 10 to 6.", last("int x = 10; x -= 4;"))
        assertEquals("x *= 2 + 3 multiplies by 5. x changes from 2 to 10.", last("int x = 2; x *= 2 + 3;"))
        assertEquals("x /= 2 divides by 2. x changes from 9 to 4.", last("int x = 9; x /= 2;"))
        // No plain word for a shift: only the effect is told.
        assertEquals("x changes from 1 to 4.", last("int x = 1; x <<= 2;"))
    }

    @Test
    fun n07IncrementAsAStatement() {
        assertEquals("i++ adds 1. i changes from 2 to 3.", last("int i = 2; i++;"))
        assertEquals("i-- subtracts 1. i changes from 2 to 1.", last("int i = 2; i--;"))
        assertEquals("++i adds 1. i changes from 2 to 3.", last("int i = 2; ++i;"))
    }

    @Test
    fun n08AndN09IncrementInsideAnExpression() {
        val post = narrations("int i = 5; int a = i++;")
        assertEquals("i++ gives the old value 5, then i becomes 6.", post[1])
        assertEquals("New variable a holds 5.", post[2])
        val pre = narrations("int i = 6; int b = ++i;")
        assertEquals("++i makes i 7 first, then gives 7.", pre[1])
        assertEquals("New variable b holds 7.", pre[2])
        assertEquals("i = 5 stores 5 in i, then gives 5.", narrations("int i = 1; int r = i + (i = 5) * i;")[1])
    }

    @Test
    fun n10ToN12IfConditions() {
        assertEquals("marks >= 50 is 75 >= 50: true. Go into the if block.", last("int marks = 75; if (marks >= 50) { }"))
        assertEquals("marks >= 90 is 75 >= 90: false. Go to the else part.", last("int marks = 75; if (marks >= 90) { } else { }"))
        assertEquals("x > 5 is 1 > 5: false. Skip the if block.", last("int x = 1; if (x > 5) { }"))
        assertEquals("done is true. Go into the if block.", last("boolean done = true; if (done) { }"))
    }

    @Test
    fun n13AndN14LoopConditions() {
        assertEquals(
            "i <= 4 is 3 <= 4: true. Run the loop body (round 3).",
            Narrator.loopCondition(Explain(Narrator.test(Calc("i <= 4", "3 <= 4", "true"))), result = true, round = 3),
        )
        assertEquals(
            "i <= 4 is 5 <= 4: false. The loop ends.",
            Narrator.loopCondition(Explain(Narrator.test(Calc("i <= 4", "5 <= 4", "false"))), result = false, round = 5),
        )
        // Declare, then check and update in turn: the third check is at index 5, the fifth at 9.
        val counted = narrations("for (int i = 1; i <= 4; i++) { }")
        assertEquals("i <= 4 is 3 <= 4: true. Run the loop body (round 3).", counted[5])
        assertEquals("i++ adds 1. i changes from 4 to 5.", counted[8])
        assertEquals("i <= 4 is 5 <= 4: false. The loop ends.", counted[9])

        val whileLoop = narrations("int i = 3;\nwhile (i <= 4) {\n    i++;\n}")
        assertEquals("i <= 4 is 3 <= 4: true. Run the loop body (round 1).", whileLoop[1])
        assertEquals("i <= 4 is 5 <= 4: false. The loop ends.", whileLoop.last())
    }

    @Test
    fun aConditionThatIsJustTrueOrFalseIsToldAsAlways() {
        val endless = narrations("int n = 0;\nwhile (true) {\n    n++;\n    if (n == 2) break;\n}")
        assertEquals("The condition is always true. Run the loop body (round 1).", endless[1])
        assertEquals("The condition is always true. Run the loop body (round 2).", endless[4])
        // Brackets change nothing.
        assertEquals("The condition is always true. Run the loop body (round 2).", narrations("int n = 0;\ndo {\n    n++;\n    if (n == 2) break;\n} while ((true));")[3])
        assertEquals("The condition is always false. The loop ends.", last("do { } while (false);"))
        assertEquals("The condition is always true. Go into the if block.", last("if (true) { }"))
        assertEquals("The condition is always false. Go to the else part.", last("if (false) { } else { }"))
        // A calculation is still shown as one.
        assertEquals("!false is true. Go into the if block.", last("if (!false) { }"))
    }

    @Test
    fun aDoWhileCheckNamesTheRoundThatComesNext() {
        val lines = narrations("int n = 0;\ndo {\n    n++;\n} while (n < 2);")
        assertEquals("n < 2 is 1 < 2: true. Run the loop body (round 2).", lines[2])
        assertEquals("n < 2 is 2 < 2: false. The loop ends.", lines[4])
    }

    @Test
    fun n15ShortCircuit() {
        val expected = "i != 0 is false, so the right side of && is skipped. The result is false."
        assertEquals("$expected New variable a holds false.", last("int i = 0; boolean a = i != 0 && 10 / i > 1;"))
        assertEquals("$expected Skip the if block.", last("int i = 0; if (i != 0 && 10 / i > 1) { }"))
        assertEquals(
            "i == 0 is true, so the right side of || is skipped. The result is true. New variable b holds true.",
            last("int i = 0; boolean b = i == 0 || 10 / i > 1;"),
        )
        // When the right side does run, the whole test is shown.
        assertEquals("i == 0 && i < 1 is 0 == 0 && 0 < 1: true. Go into the if block.", last("int i = 0; if (i == 0 && i < 1) { }"))
    }

    @Test
    fun n16Switch() {
        val body = "switch (day) { case 1: break; case 2: break; %s }"
        assertEquals("day is 2. Jump to case 2.", narrations("int day = 2; " + body.format(""))[1])
        assertEquals("No case matches 9. Jump to default.", narrations("int day = 9; " + body.format("default: break;"))[1])
        assertEquals("No case matches 7. Skip the switch.", narrations("int day = 7; " + body.format(""))[1])
    }

    @Test
    fun n17Fallthrough() {
        val lines = narrations(
            """
            int day = 2;
            switch (day) {
                case 2:
                    System.out.println("two");
                case 3:
                    System.out.println("three");
                    break;
                default:
                    System.out.println("other");
            }
            """.trimIndent(),
        )
        assertEquals("Print \"two\" and end the line.", lines[2])
        assertEquals("No break, so execution falls into case 3. Print \"three\" and end the line.", lines[3])
        assertEquals("break leaves the switch.", lines[4])
    }

    @Test
    fun n17IsToldOnTheVeryFirstStepAfterFallingThrough() {
        val lines = narrations("int i = 1;\nswitch (i) {\n    case 1:\n    case 2:\n        i = 5;\n    case 3:\n        int a = i++;\n}")
        assertEquals("i changes from 1 to 5.", lines[2])
        // The step inside the expression comes first, so it carries the sentence.
        assertEquals("No break, so execution falls into case 3. i++ gives the old value 5, then i becomes 6.", lines[3])
        assertEquals("New variable a holds 5.", lines[4])
    }

    @Test
    fun n18BreakAndContinue() {
        assertEquals("break leaves the loop.", Narrator.breakJump(null, inSwitch = false))
        assertEquals("continue skips to the next round.", Narrator.continueJump(null))
        assertEquals("break outer leaves both loops.", Narrator.breakJump("outer", inSwitch = false, loops = 2))

        val jumps = steps(
            """
            outer:
            for (int i = 1; i <= 2; i++) {
                for (int j = 1; j <= 2; j++) {
                    if (j == 2) continue;
                    if (i == 2) break outer;
                }
            }
            while (true) {
                break;
            }
            next:
            for (int k = 0; k < 2; k++) {
                while (true) {
                    switch (k) {
                        case 0:
                            continue next;
                        default:
                            break;
                    }
                    break next;
                }
            }
            """.trimIndent(),
        ).filter { it.event is Event.Jump }.map { it.narration }
        assertEquals(
            listOf(
                "continue skips to the next round.",
                "break outer leaves both loops.",
                "break leaves the loop.",
                "continue next skips to the next round of the next loop.",
                "break leaves the switch.",
                "break next leaves both loops.",
            ),
            jumps,
        )
    }

    @Test
    fun n19AndN20Printing() {
        assertEquals("Print \"11 \" and stay on the same line.", last("System.out.print(\"11 \");"))
        assertEquals("Print \"6\" and end the line.", last("System.out.println(6);"))
        assertEquals("End the line.", last("System.out.println();"))
        assertEquals("7 / 2 is 3. Print \"3\" and end the line.", last("System.out.println(7 / 2);"))
    }

    @Test
    fun n26AndN27AnExceptionNobodyCatches() {
        val steps = steps("int a = 10;\nint b = 0;\nint c = a / b;")
        assertTrue(steps[steps.size - 2].event is Event.Throw)
        assertEquals("10 / 0 is not allowed. Java throws ArithmeticException.", steps[steps.size - 2].narration)
        assertEquals("Nobody caught ArithmeticException. The program stops.", steps.last().narration)
        assertEquals("divide has no matching catch. Its frame is thrown away.", Narrator.unwind("divide"))
    }

    @Test
    fun aLineThatWouldBeTooLongKeepsTheEffect() {
        val long = last(
            "int firstNumberInTheList = 3; int secondNumberInTheList = 4;\n" +
                "int theLargerOfBothNumbers = firstNumberInTheList > secondNumberInTheList ? firstNumberInTheList : secondNumberInTheList;",
        )
        assertEquals("New variable theLargerOfBothNumbers holds 4.", long)
        // With two operators the working without the source text still fits (N34).
        val worked = last(
            "int firstNumberInTheList = 3; int secondNumberInTheList = 4;\n" +
                "int theSumOfBothNumbers = firstNumberInTheList * secondNumberInTheList + firstNumberInTheList;",
        )
        assertEquals("3 * 4 + 3 = 12 + 3 = 15. New variable theSumOfBothNumbers holds 15.", worked)
    }

    @Test
    fun noLineIsEverLongerThanTheLimit() {
        val text = "x".repeat(300)
        val lines = narrations("String s = \"$text\";\ns += \"$text\";\nSystem.out.println(s);\nSystem.out.print(s + s);")
        assertEquals(4, lines.size)
        for (line in lines) assertTrue("${line.length}: $line", line.length <= Narrator.MAX_LENGTH)
        assertTrue(lines[0], lines[0].startsWith("New variable s holds \"xxx") && lines[0].endsWith("...\"."))
    }
}
