package com.javavisual.app.ui.viz

import com.javavisual.trace.Event
import com.javavisual.trace.FrameState
import com.javavisual.trace.Trace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The unwinding view (VISUALIZERS section 13), on real runs of TC-X01, TC-X02 and TC-X04 of the catalog. */
class ExceptionUnwindVizTest {
    private fun Trace.step(hit: Int = 1, match: (Event) -> Boolean) = steps.filter { match(it.event) }[hit - 1].index

    // ---- TC-X04: the exception drops through level3 and level2 and lands in level1 ----

    private val deep = VizTestPrograms.runCatalog("TC-X04")
    private val deepIndex = buildExceptionUnwind(deep)

    @Test
    fun aFrameInsideATryCarriesABadgeOfWhatItCatches() {
        val inside = deepIndex.at(deep.step(2) { it is Event.Call }) // level2 called: level1 waits inside its try
        val level1 = inside.cards.first { it.card.name == "level1" }
        assertEquals(listOf(UnwindBadge(listOf("ArrayIndexOutOfBoundsException"), hasFinally = false, lit = false, holdsToken = false)), level1.badges)
        assertTrue(inside.cards.filter { it.card.name != "level1" }.all { it.badges.isEmpty() })
        assertNull(inside.token)
    }

    @Test
    fun theThrowPutsATokenOnTheTopFrame() {
        val state = deepIndex.at(deep.step { it is Event.Throw })
        assertEquals("level3", state.cards.first().card.name)
        assertEquals("ArrayIndexOutOfBoundsException", state.cards.first().token?.typeName)
        assertEquals("Index 2 out of bounds for length 1", state.cards.first().token?.message)
        assertTrue(state.cards.drop(1).all { it.token == null })
        assertFalse(state.cards.any { it.crossedOut })
    }

    @Test
    fun everyUnwindCrossesTheTopFrameOutAndTheTokenDropsToTheFrameBelow() {
        val first = deepIndex.at(deep.step(1) { it is Event.Unwind })
        assertEquals(listOf("level3"), first.cards.filter { it.crossedOut }.map { it.card.name })
        assertEquals("level3", first.cards.single { it.token != null }.card.name)

        val second = deepIndex.at(deep.step(2) { it is Event.Unwind })
        // level3 is gone from the stack and fades out, crossed out; level2 is crossed out and carries the token.
        assertNull(second.cards.firstOrNull { it.card.name == "level3" })
        assertEquals("level3", second.leaving?.card?.name)
        assertTrue(second.leaving!!.crossedOut)
        assertEquals(listOf("level2"), second.cards.filter { it.crossedOut }.map { it.card.name })
        assertEquals("level2", second.cards.single { it.token != null }.card.name)
        assertEquals(listOf("level2", "level1", "main"), second.cards.map { it.card.name })
    }

    @Test
    fun theCatchLandsTheTokenInTheMatchingBadgeAndLightsTheCatchLine() {
        val step = deep.step { it is Event.Catch }
        val state = deepIndex.at(step)
        val level1 = state.cards.first()
        assertEquals("level1", level1.card.name)
        assertEquals(FrameState.RUNNING, level1.card.state)
        val badge = level1.badges.single()
        assertTrue(badge.lit)
        assertTrue(badge.holdsToken)
        assertEquals(listOf("ArrayIndexOutOfBoundsException"), badge.catches)
        assertEquals(deep.steps[step].line, level1.caughtLine)
        assertEquals("ArrayIndexOutOfBoundsException", state.token?.typeName)
        // The token is in the badge, not loose on the card.
        assertNull(level1.token)
        assertEquals("level2", state.leaving?.card?.name)
        assertNull(state.banner)
    }

    @Test
    fun afterTheCatchNothingIsInFlight() {
        for (i in deep.step { it is Event.Catch } + 1 until deep.steps.size) {
            val state = deepIndex.at(i)
            assertNull("step $i", state.token)
            assertTrue("step $i", state.cards.all { it.token == null && !it.crossedOut && it.badges.none { b -> b.lit } })
        }
    }

    @Test
    fun beforeTheThrowNothingIsInFlight() {
        for (i in 0 until deep.step { it is Event.Throw }) assertNull("step $i", deepIndex.at(i).token)
    }

    // ---- TC-X01: nothing catches it ----

    private val uncaught = VizTestPrograms.runCatalog("TC-X01")
    private val uncaughtIndex = buildExceptionUnwind(uncaught)

    @Test
    fun theTokenFallsOutOfMainAndABannerSaysTheProgramStopped() {
        val last = uncaught.steps.lastIndex
        val state = uncaughtIndex.at(last)
        assertEquals(listOf("main"), state.cards.map { it.card.name })
        assertTrue(state.cards.single().crossedOut)
        assertEquals("ArithmeticException", state.cards.single().token?.typeName)
        assertEquals(UnwindBanner("ArithmeticException", "/ by zero"), state.banner)
        // The banner is for the last step only.
        assertTrue((0 until last).all { uncaughtIndex.at(it).banner == null })
    }

    @Test
    fun aRunThatEndsNormallyHasNoBanner() {
        assertNull(deepIndex.at(deep.steps.lastIndex).banner)
    }

    // ---- TC-X02: a catch and a finally in the one frame ----

    private val local = VizTestPrograms.runCatalog("TC-X02")
    private val localIndex = buildExceptionUnwind(local)

    @Test
    fun theBadgeNamesTheCatchAndTheFinally() {
        val state = localIndex.at(local.step { it is Event.Throw })
        val badge = state.cards.single().badges.single()
        assertEquals(listOf("ArithmeticException"), badge.catches)
        assertTrue(badge.hasFinally)
        assertFalse(badge.lit)
        assertEquals("ArithmeticException", state.cards.single().token?.typeName)
    }

    @Test
    fun theCatchLightsTheBadgeAndTheFinallyBadgeFlashesWhenItsBlockStarts() {
        val caught = localIndex.at(local.step { it is Event.Catch }).cards.single()
        assertTrue(caught.badges.single().lit)
        assertTrue(caught.badges.single().holdsToken)
        assertNotNull(caught.caughtLine)

        val flashing = localIndex.at(local.step { it is Event.Finally }).cards.single()
        val badge = flashing.badges.single()
        assertTrue(badge.lit)
        assertFalse(badge.holdsToken)
        assertEquals(emptyList<String>(), badge.catches)
        assertTrue(badge.hasFinally)
        assertNull(flashing.token)

        // After the whole try the badge is gone.
        assertTrue(localIndex.at(local.steps.lastIndex).cards.single().badges.isEmpty())
    }

    // ---- A finally with no catch, while the exception passes through ----

    @Test
    fun aFinallyThatRunsWhileTheExceptionPassesKeepsTheTokenInFlight() {
        val trace = VizTestPrograms.runFile(
            """
            public class Main {
                static void f() {
                    try {
                        int x = 1 / 0;
                    } finally {
                        System.out.println("cleanup");
                    }
                }

                public static void main(String[] args) {
                    f();
                }
            }
            """.trimIndent() + "\n",
        )
        val index = buildExceptionUnwind(trace)
        val finallyStep = trace.step { it is Event.Finally }
        val state = index.at(finallyStep)
        assertEquals("ArithmeticException", state.token?.typeName)
        assertEquals("f", state.cards.first().card.name)
        assertEquals("ArithmeticException", state.cards.first().token?.typeName)
        assertTrue(state.cards.first().badges.single().lit)
        assertEquals(UnwindBanner("ArithmeticException", "/ by zero"), index.at(trace.steps.lastIndex).banner)
    }
}
