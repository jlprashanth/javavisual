package com.javavisual.interp.java

import com.javavisual.interp.java.narrate.Calc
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
 * checked on real runs.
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
        // Nothing to fill in: the middle part is left out.
        assertEquals("2 + 3 * 4 is 14. New variable a holds 14.", last("int a = 2 + 3 * 4;"))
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
            Narrator.loopCondition(Narrator.test(Calc("i <= 4", "3 <= 4", "true")), result = true, round = 3),
        )
        assertEquals(
            "i <= 4 is 5 <= 4: false. The loop ends.",
            Narrator.loopCondition(Narrator.test(Calc("i <= 4", "5 <= 4", "false")), result = false, round = 5),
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
                "int theSumOfBothNumbers = firstNumberInTheList * secondNumberInTheList + firstNumberInTheList;",
        )
        assertEquals("New variable theSumOfBothNumbers holds 15.", long)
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
