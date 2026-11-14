package com.javavisual.lesson

import com.javavisual.lesson.engine.Difference
import com.javavisual.lesson.engine.Divergence
import com.javavisual.lesson.engine.Normalize
import com.javavisual.trace.Event
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DivergenceTest {
    private fun diff(expected: String, actual: String) = Divergence.firstDifference(expected, actual)

    @Test
    fun equalOutputsHaveNoDifference() {
        assertNull(diff("1\n1 2\n", "1\n1 2\n"))
        assertNull(diff("", ""))
    }

    @Test
    fun whatNormalizeIgnoresIsNoDifference() {
        assertNull(diff("1 \n1 2 \n", "1\n1 2\n\n"))
        assertNull(diff("*\n**", "*\t\n** \n  \n"))
        // Whatever Normalize calls equal has no difference, and the other way round.
        val pairs = listOf("a \nb" to "a\nb\n", "a\n\nb" to "a\nb", " a" to "a", "a\t" to "a ", "a b" to "a  b", "" to " \n", "x" to "")
        for ((expected, actual) in pairs) {
            assertEquals("$expected | $actual", Normalize.same(expected, actual), diff(expected, actual) == null)
        }
    }

    @Test
    fun aWrongCharacterIsFoundWithItsLineAndPosition() {
        assertEquals(Difference(2, 3, expected = '2', actual = '3', actualOffset = 4), diff("1\n1 2\n", "1\n1 3\n"))
        assertEquals(Difference(1, 1, expected = '*', actual = ' ', actualOffset = 0), diff("*\n", " *\n"))
    }

    @Test
    fun aLineThatEndsTooEarlyOrTooLate() {
        // Expected "1 2", the code ended the line after "1".
        assertEquals(Difference(2, 2, expected = ' ', actual = '\n', actualOffset = 3), diff("1\n1 2\n", "1\n1\n"))
        // Expected the line to end after "1", the code went on.
        assertEquals(Difference(1, 3, expected = '\n', actual = '2', actualOffset = 2), diff("1 \n1 2 \n", "1 2 3 \n1 2 3 \n"))
        // Blanks at the end are skipped over to the real difference.
        assertEquals(Difference(1, 3, expected = '2', actual = '\n', actualOffset = 2), diff("1 2\n", "1 \n"))
    }

    @Test
    fun anOutputThatStopsEarlyOrGoesOn() {
        assertEquals(Difference(2, 1, expected = '*', actual = null, actualOffset = 2), diff("*\n**\n", "*\n"))
        assertEquals(Difference(1, 1, expected = '*', actual = null, actualOffset = 0), diff("*\n", ""))
        assertEquals(Difference(1, 2, expected = '2', actual = null, actualOffset = 1), diff("12", "1"))
        assertEquals(Difference(2, 1, expected = null, actual = '*', actualOffset = 2), diff("*\n", "*\n**\n"))
        // An extra empty line before more output is an extra line break.
        assertEquals(Difference(2, 1, expected = null, actual = '\n', actualOffset = 2), diff("*\n", "*\n\n*\n"))
    }

    @Test
    fun strictFindsEveryDifference() {
        assertEquals(Difference(1, 4, expected = '\n', actual = ' ', actualOffset = 3), Divergence.firstDifference("1 2\n", "1 2 \n", strict = true))
        assertEquals(Difference(2, 1, expected = null, actual = '\n', actualOffset = 2), Divergence.firstDifference("1\n", "1\n\n", strict = true))
        assertEquals(Difference(1, 2, expected = '\n', actual = null, actualOffset = 1), Divergence.firstDifference("1\n", "1", strict = true))
        assertNull(Divergence.firstDifference("1 2\n", "1 2\n", strict = true))
    }

    @Test
    fun theStepIsTheOneThatPrintedTheWrongCharacter() {
        // Prints "1 2 3 " in each row; row 1 should have been "1 ".
        val trace = TestLessons.body(
            "int n = 3;",
            "for (int i = 1; i <= n; i++) {",
            "    for (int j = 1; j <= n; j++) {",
            "        System.out.print(j + \" \");",
            "    }",
            "    System.out.println();",
            "}",
        )
        val difference = diff("1 \n1 2 \n1 2 3 \n", trace.stdout)!!
        val step = trace.steps[Divergence.step(trace, difference)]
        assertEquals(Event.Print("2 "), step.event)
        assertEquals(6, step.line)
        // It is the first step after which the output holds that character.
        assertTrue(step.outLen > difference.actualOffset)
        assertTrue(trace.steps[step.index - 1].outLen <= difference.actualOffset)
    }

    @Test
    fun whenTheOutputStopsEarlyTheStepIsTheLastCheckThatWasFalse() {
        // One row short: i < n.
        val trace = TestLessons.body(
            "int n = 3;",
            "for (int i = 1; i < n; i++) {",
            "    System.out.println(i);",
            "}",
        )
        val difference = diff("1\n2\n3\n", trace.stdout)!!
        assertNull(difference.actual)
        val step = trace.steps[Divergence.step(trace, difference)]
        val event = step.event as Event.Condition
        assertEquals("i < n", event.text)
        assertEquals(false, event.result)
    }

    @Test
    fun withoutAFalseCheckItIsTheLastStep() {
        val trace = TestLessons.body("System.out.println(1);")
        val difference = diff("1\n2\n", trace.stdout)!!
        assertEquals(trace.steps.lastIndex, Divergence.step(trace, difference))
    }
}
