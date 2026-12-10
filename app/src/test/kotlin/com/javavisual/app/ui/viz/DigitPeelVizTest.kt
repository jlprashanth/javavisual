package com.javavisual.app.ui.viz

import com.javavisual.trace.viz.VizSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The index behind the digit-peeling view (VISUALIZERS section 7), on TC-C22's program. */
class DigitPeelVizTest {
    /**
     * Line 3 `n`, 4 `rev`, 5 `while`, 6 `d`, 7 `rev`, 8 `n`. Steps: Start, n, rev, then per round:
     * check, d, rev, n (steps 3 to 6, 7 to 10, 11 to 14, 15 to 18), then the last check, println, End.
     */
    private val reverse = "int n = 1234;\nint rev = 0;\nwhile (n > 0) {\n    int d = n % 10;\n    rev = rev * 10 + d;\n    n /= 10;\n}\nSystem.out.println(rev);"
    private val trace = VizTestPrograms.run(reverse)
    private val full = buildDigitPeel(trace, VizSpec.DigitPeel("n", "d", "rev"))

    @Test
    fun theTraceHasTheStepsTheOtherTestsCountOn() {
        assertEquals(22, trace.steps.size)
    }

    @Test
    fun theDigitIsTakenFirstThenJoinedToTheResultThenTheNumberLosesItsLastDigit() {
        // The number is declared: it appears, and nothing else exists yet.
        full.at(1).let {
            assertEquals("1234", it.number)
            assertNull(it.digit)
            assertEquals(PeelRole.NUMBER, it.wrote)
            assertNull(it.dropped)
        }
        // d = n % 10: the digit is taken, the number is still whole.
        full.at(4).let {
            assertEquals("1234", it.number)
            assertEquals("4", it.digit)
            assertEquals("0", it.result)
            assertEquals(PeelRole.DIGIT, it.wrote)
            assertNull(it.dropped)
        }
        // rev = rev * 10 + d: the result gains the digit.
        full.at(5).let {
            assertEquals("4", it.result)
            assertEquals(PeelRole.RESULT, it.wrote)
        }
        // n /= 10: the last box leaves the number, from the place it stood in.
        full.at(6).let {
            assertEquals("123", it.number)
            assertEquals(PeelRole.NUMBER, it.wrote)
            assertEquals('4', it.dropped)
            assertEquals(3, it.droppedAt)
        }
        assertEquals(listOf("4", "43", "432", "4321"), listOf(5, 9, 13, 17).map { full.at(it).result })
        assertEquals(listOf("123", "12", "1", "0"), listOf(6, 10, 14, 18).map { full.at(it).number })
    }

    @Test
    fun theLastDigitLeavingTheNumberLeavesZero() {
        // 1 / 10 is 0: the box with the 1 drops and a 0 stands where the number was.
        full.at(18).let {
            assertEquals("0", it.number)
            assertEquals('1', it.dropped)
            assertEquals(0, it.droppedAt)
        }
        // The check that ends the loop writes nothing.
        full.at(19).let {
            assertEquals("0", it.number)
            assertNull(it.wrote)
            assertNull(it.dropped)
        }
    }

    @Test
    fun aVariableOutOfScopeHasNoValue() {
        // d belongs to the loop body: after the loop it is gone, and the view shows an empty slot.
        assertNull(full.at(20).digit)
        assertEquals("4321", full.at(20).result)
    }

    @Test
    fun everyRowIsAsWideAsTheLongestNumberItEverHolds() {
        assertEquals(4, full.width)
    }

    @Test
    fun theStateOfAStepDoesNotDependOnHowTheLearnerGotThere() {
        // Forward, back and scrubbing all ask the same question: the answer is the same.
        val forward = (0 until trace.steps.size).map { full.at(it) }
        val backward = (trace.steps.size - 1 downTo 0).map { full.at(it) }.reversed()
        assertEquals(forward, backward)
        assertEquals(full.at(10), full.at(10))
    }

    @Test
    fun aSpecWithOnlyTheNumberShowsOnlyTheNumber() {
        val only = buildDigitPeel(trace, VizSpec.DigitPeel("n"))
        only.at(5).let {
            assertEquals("1234", it.number)
            assertNull(it.digit)
            assertNull(it.result)
            // Taking the digit is not something this view was asked about.
            assertNull(it.wrote)
        }
        assertEquals('4', only.at(6).dropped)
    }

    @Test
    fun aNameThatIsNotInTheProgramIsIgnored() {
        val none = buildDigitPeel(trace, VizSpec.DigitPeel("nothing", "d", "missing"))
        assertNull(none.at(6).number)
        assertNull(none.at(6).result)
        assertEquals("4", none.at(4).digit)
        assertNull(none.at(6).dropped)
    }

    @Test
    fun aNegativeNumberKeepsItsMinusSign() {
        val negative = VizTestPrograms.run("int n = -45;\nint d = n % 10;\nn = n / 10;")
        val index = buildDigitPeel(negative, VizSpec.DigitPeel("n", "d"))
        // Start, n, d, n.
        assertEquals("-45", index.at(1).number)
        assertEquals("-5", index.at(2).digit)
        index.at(3).let {
            assertEquals("-4", it.number)
            assertEquals('5', it.dropped)
        }
    }
}
