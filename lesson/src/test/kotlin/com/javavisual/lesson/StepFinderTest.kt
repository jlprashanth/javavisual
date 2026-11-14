package com.javavisual.lesson

import com.javavisual.lesson.engine.eventName
import com.javavisual.lesson.engine.find
import com.javavisual.lesson.engine.findAll
import com.javavisual.lesson.model.Hit
import com.javavisual.lesson.model.StepRef
import com.javavisual.trace.Event
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Uses the first watch segment of the example lesson: a 3 by 3 square, the outer `for` on line 4. */
class StepFinderTest {
    private val trace = TestLessons.trace(TestLessons.example.watch[0].program)

    @Test
    fun aLineAnEventAndAHitNameOneStep() {
        // The note "j is 4. 4 <= 3 is false, so the inner loop ends."
        val index = trace.find(StepRef(line = 5, event = "Condition", hit = Hit.Nth(4)))!!
        val event = trace.steps[index].event as Event.Condition
        assertEquals("4 <= 3", event.evaluated)
        assertEquals(false, event.result)
    }

    @Test
    fun withoutAnEventEveryStepOnTheLineCounts() {
        // Line 8 is println(); it runs once per row.
        val all = trace.findAll(StepRef(line = 8))
        assertEquals(3, all.size)
        assertTrue(all.all { trace.steps[it].event is Event.Print })
        assertEquals(all[2], trace.find(StepRef(line = 8, hit = Hit.Nth(3))))
        // Line 5 holds the declarations, the checks and the updates of j.
        assertEquals(3 + 12 + 9, trace.findAll(StepRef(line = 5)).size)
        assertEquals(3, trace.findAll(StepRef(line = 5, event = "Declare")).size)
    }

    @Test
    fun withoutAHitTheFirstMatchIsMeant() {
        val all = trace.findAll(StepRef(line = 6))
        assertEquals(9, all.size)
        assertEquals(all.first(), trace.find(StepRef(line = 6)))
        assertEquals(all.last(), trace.find(StepRef(line = 6, hit = Hit.Last)))
    }

    @Test
    fun findAllDoesNotLookAtTheHit() {
        assertEquals(trace.findAll(StepRef(line = 6)), trace.findAll(StepRef(line = 6, hit = Hit.Nth(2))))
    }

    @Test
    fun tooFewMatchesGiveNothing() {
        assertNull(trace.find(StepRef(line = 8, hit = Hit.Nth(4))))
        assertNull(trace.find(StepRef(line = 99)))
        assertNull(trace.find(StepRef(line = 8, event = "Assign")))
        assertEquals(emptyList<Int>(), trace.findAll(StepRef()))
    }

    @Test
    fun firstAndLastNameTheEndsOfTheRun() {
        assertEquals(0, trace.find(StepRef(step = "first")))
        assertEquals(trace.steps.lastIndex, trace.find(StepRef(step = "last")))
        assertEquals("Start", trace.steps.first().eventName)
        assertEquals("End", trace.steps.last().eventName)
    }

    @Test
    fun severalLinesMatchAStepOnAnyOfThem() {
        val both = trace.findAll(StepRef(lines = listOf(6, 8)))
        assertEquals(12, both.size)
        assertEquals(both.sorted(), both)
    }
}
