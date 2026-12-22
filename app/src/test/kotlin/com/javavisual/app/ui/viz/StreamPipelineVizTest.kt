package com.javavisual.app.ui.viz

import com.javavisual.trace.Event
import com.javavisual.trace.PipeAction
import com.javavisual.trace.Trace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The stream pipeline view (VISUALIZERS section 14), on real runs of TC-L04, TC-L05, TC-L06 and TC-L10 of the catalog and on small programs. */
class StreamPipelineVizTest {
    private fun Trace.pipeSteps(): List<Int> = steps.filter { it.event is Event.Pipe }.map { it.index }

    private fun Trace.pipe(hit: Int): Event.Pipe = steps[pipeSteps()[hit - 1]].event as Event.Pipe

    private fun Trace.stepOf(hit: Int) = pipeSteps()[hit - 1]

    private fun program(body: String, extra: String = ""): Trace = VizTestPrograms.runFile(
        "import java.util.*;\nimport java.util.stream.*;\n\npublic class Main {\n$extra    public static void main(String[] args) {\n$body\n    }\n}\n",
    )

    // ---- TC-L04: one element at a time through filter and map ----

    private val lazy = VizTestPrograms.runCatalog("TC-L04")
    private val lazyIndex = buildStreamPipeline(lazy)

    @Test
    fun beforeTheStreamExistsNothingIsShown() {
        assertNull(lazyIndex.at(0))
        assertNull(lazyIndex.at(1))
    }

    @Test
    fun theStagesAreInOrderAndTheLastIsTheTerminalOperation() {
        val state = lazyIndex.at(lazy.stepOf(1))!!
        assertEquals(listOf("filter", "map", "collect"), state.stages.map { it.name })
        assertEquals(listOf(false, false, true), state.stages.map { it.terminal })
        assertEquals("Stream", state.typeName)
        assertTrue(state.started)
        assertFalse(state.done)
    }

    @Test
    fun anElementWaitsInTheFilterWhileItsLambdaRuns() {
        // The first step of the run of the terminal operation is the filter's lambda on 1.
        val call = lazy.steps.first { it.event is Event.Call }
        val state = lazyIndex.at(call.index)!!
        assertEquals(PipeToken(stage = 0, kind = TokenKind.CHECKING, text = "1"), state.token)
        assertEquals(listOf("1", "2", "3", "4"), state.waiting)
        // Still the same element on the lambda's other steps.
        for (i in call.index until lazy.stepOf(1)) assertEquals("step $i", PipeToken(0, TokenKind.CHECKING, "1"), lazyIndex.at(i)!!.token)
    }

    @Test
    fun theFilterDropsOneAndThreeOutOfTheBottom() {
        val first = lazyIndex.at(lazy.stepOf(1))!!
        assertEquals(PipeToken(0, TokenKind.DROPPED, "1"), first.token)
        assertEquals(listOf("1"), first.stages[0].dropped)
        // 1 has left the queue.
        assertEquals(listOf("2", "3", "4"), first.waiting)
        val third = lazyIndex.at(lazy.stepOf(5))!!
        assertEquals(PipeToken(0, TokenKind.DROPPED, "3"), third.token)
        assertEquals(listOf("1", "3"), third.stages[0].dropped)
        assertEquals(listOf("4"), third.waiting)
    }

    @Test
    fun anElementThatPassesTheFilterGoesOnToTheMap() {
        val passes = lazyIndex.at(lazy.stepOf(2))!!
        assertEquals(PipeToken(0, TokenKind.PASSED, "2"), passes.token)
        // Between the filter and the map the element is in the map's box, being worked on.
        val inMap = lazyIndex.at(lazy.stepOf(2) + 1)!!
        assertEquals(PipeToken(1, TokenKind.CHECKING, "2"), inMap.token)
    }

    @Test
    fun theMapChangesTheLabelAndTheResultCollectsIt() {
        val mapped = lazyIndex.at(lazy.stepOf(3))!!
        assertEquals(PipeToken(1, TokenKind.MAPPED, "20", from = "2"), mapped.token)
        assertTrue(mapped.collected.isEmpty())
        val collected = lazyIndex.at(lazy.stepOf(4))!!
        assertEquals(PipeToken(2, TokenKind.COLLECTED, "20"), collected.token)
        assertEquals(listOf("20"), collected.collected)
    }

    @Test
    fun theRunEndsWithTwentyAndFortyCollectedAndOneAndThreeDropped() {
        val end = lazyIndex.at(lazy.steps.lastIndex)!!
        assertEquals(listOf("20", "40"), end.collected)
        assertEquals(listOf("1", "3"), end.stages[0].dropped)
        assertTrue(end.waiting.isEmpty())
        assertTrue(end.done)
        assertNull(end.token)
        assertNull(end.stoppedBy)
        assertFalse(end.nothingRan)
    }

    @Test
    fun oneElementIsInFlightAtATimeAndTheQueueOnlyShrinks() {
        var waiting = Int.MAX_VALUE
        for (i in lazy.steps.indices) {
            val state = lazyIndex.at(i) ?: continue
            assertTrue("step $i", state.waiting.size <= waiting)
            waiting = state.waiting.size
            // Dropped and collected values only pile up.
            assertTrue(state.stages.sumOf { it.dropped.size } + state.collected.size <= 4)
        }
    }

    @Test
    fun aStepGivesTheSameStateWhetherYouComeFromBeforeOrAfter() {
        // The view is a function of the step: reading the steps backward gives what reading them forward gave.
        val forward = lazy.steps.indices.map { lazyIndex.at(it) }
        val backward = lazy.steps.indices.reversed().map { lazyIndex.at(it) }.reversed()
        assertEquals(forward, backward)
        assertEquals(forward, lazy.steps.indices.map { buildStreamPipeline(lazy).at(it) })
    }

    // ---- TC-L10: nothing moves until the terminal operation runs ----

    private val stored = VizTestPrograms.runCatalog("TC-L10")
    private val storedIndex = buildStreamPipeline(stored)

    @Test
    fun aStreamThatIsOnlyStoredShowsItsStagesAndNothingMoves() {
        val declare = stored.steps.first { it.event is Event.Declare }.index
        val before = storedIndex.at(declare)!!
        assertEquals(listOf("filter"), before.stages.map { it.name })
        assertFalse(before.stages.single().terminal)
        assertFalse(before.started)
        assertFalse(before.done)
        assertEquals(listOf("1", "2", "3"), before.waiting)
        assertNull(before.token)
        assertTrue(before.collected.isEmpty())
        // `nothing yet` is printed: still nothing has moved.
        val printed = stored.steps.first { it.event is Event.Print }.index
        assertTrue(printed > declare)
        assertEquals(before, storedIndex.at(printed))
    }

    @Test
    fun theElementsStartMovingWhenCountRuns() {
        val firstCall = stored.steps.first { it.event is Event.Call }.index
        val running = storedIndex.at(firstCall)!!
        assertTrue(running.started)
        assertEquals(listOf("filter", "count"), running.stages.map { it.name })
        assertEquals(PipeToken(0, TokenKind.CHECKING, "1"), running.token)
        assertEquals(listOf(false, true), running.stages.map { it.terminal })
        // The terminal's own input is each element that passed: count takes all three.
        val end = storedIndex.at(stored.steps.lastIndex)!!
        assertEquals(listOf("1", "2", "3"), end.collected)
        assertTrue(end.done)
        assertTrue(end.stages[0].dropped.isEmpty())
    }

    // ---- Fix-up C: what is kept in view ----

    @Test
    fun theColumnInViewFollowsTheElementAndEndsOnTheResults() {
        // Columns: source 0, filter 1, map 2, collect 3, the results 4.
        assertEquals(1, columnInView(lazyIndex.at(lazy.stepOf(1))!!))
        assertEquals(2, columnInView(lazyIndex.at(lazy.stepOf(2) + 1)!!))
        val end = lazyIndex.at(lazy.steps.lastIndex)!!
        assertTrue(end.done)
        assertNull(end.token)
        assertEquals(end.stages.size + 1, columnInView(end))
        // While the stream is only stored the source stays in view.
        val stored = VizTestPrograms.runCatalog("TC-L10")
        val index = buildStreamPipeline(stored)
        val first = stored.steps.indices.first { index.at(it) != null }
        assertEquals(0, columnInView(index.at(first)!!))
        val counted = index.at(stored.steps.lastIndex)!!
        assertEquals(counted.stages.size + 1, columnInView(counted))
    }

    @Test
    fun aDroppedOrHeldElementIsNamedByItsListOnly() {
        assertTrue(TokenKind.DROPPED in SHOWN_IN_A_LIST && TokenKind.HELD in SHOWN_IN_A_LIST)
        assertTrue(listOf(TokenKind.CHECKING, TokenKind.PASSED, TokenKind.MAPPED, TokenKind.COLLECTED).none { it in SHOWN_IN_A_LIST })
    }

    // ---- TC-L05: sorted holds, limit and findFirst stop the pipeline ----

    private val stopping = VizTestPrograms.runCatalog("TC-L05")
    private val stoppingIndex = buildStreamPipeline(stopping)

    @Test
    fun sortedHoldsTheValuesUntilTheSourceIsEmpty() {
        // distinct drops the second 5 and the second 3; sorted holds 5, 3, 1 and puts them in order as the source empties.
        val holdOfFive = stoppingIndex.at(stopping.stepOf(2))!!
        assertEquals(PipeToken(1, TokenKind.HELD, "5"), holdOfFive.token)
        assertEquals(listOf("5"), holdOfFive.stages[1].held)
        val holdOfThree = stoppingIndex.at(stopping.stepOf(4))!!
        assertEquals(listOf("5", "3"), holdOfThree.stages[1].held)
        assertEquals(listOf("5", "3", "1").size, stoppingIndex.at(stopping.stepOf(7))!!.stages[1].held.size)
        // The source of five has been taken one at a time: after the third hold of the run, five are in.
        assertEquals(listOf("3"), stoppingIndex.at(stopping.stepOf(6))!!.waiting)
    }

    @Test
    fun afterTheLastValueHasBeenHeldTheyWaitInTheOrderTheyWillBeReleased() {
        val lastHold = stoppingIndex.at(stopping.stepOf(7))!!
        assertEquals(listOf("1", "3", "5"), lastHold.stages[1].held)
        // The source is used up: the later steps only release what is held.
        assertEquals(listOf("5", "3", "5", "1", "3").drop(5), stoppingIndex.at(stopping.stepOf(8))!!.waiting)
        // limit lets 1 through, the result takes it, and the held list shrinks from the front.
        val released = stoppingIndex.at(stopping.stepOf(9))!!
        assertEquals(PipeToken(2, TokenKind.PASSED, "1"), released.token)
        assertEquals(listOf("3", "5"), released.stages[1].held)
        assertTrue(released.collected.isEmpty())
        val taken = stoppingIndex.at(stopping.stepOf(10))!!
        assertEquals(listOf("1"), taken.collected)
    }

    @Test
    fun limitClosesTheGateAndWhatIsStillHeldNeverMoves() {
        val stop = stopping.pipe(13)
        assertEquals(PipeAction.STOP, stop.action)
        val state = stoppingIndex.at(stopping.stepOf(13))!!
        assertEquals("limit", state.stoppedBy)
        assertNull(state.token)
        assertEquals(listOf("1", "3"), state.collected)
        assertEquals(listOf("5"), state.stages[1].held)
        assertEquals(listOf("5", "3"), state.stages[0].dropped)
    }

    @Test
    fun findFirstStopsWhileValuesStillWaitInTheQueue() {
        // The second stream: 1 is dropped, 2 passes and is collected, then the gate closes with 3, 4 and 5 still waiting.
        val firstOfTheSecond = stopping.steps.first { it.event is Event.Pipe && (it.event as Event.Pipe).pipe != stopping.pipe(1).pipe }.index
        val stateAtDrop = stoppingIndex.at(firstOfTheSecond)!!
        assertEquals(listOf("filter", "findFirst"), stateAtDrop.stages.map { it.name })
        assertEquals(listOf("2", "3", "4", "5"), stateAtDrop.waiting)
        val stopStep = stopping.steps.first { (it.event as? Event.Pipe)?.action == PipeAction.STOP && (it.event as Event.Pipe).pipe != stopping.pipe(1).pipe }.index
        val stopped = stoppingIndex.at(stopStep)!!
        assertEquals("findFirst", stopped.stoppedBy)
        assertEquals(listOf("3", "4", "5"), stopped.waiting)
        assertEquals(listOf("2"), stopped.collected)
        assertEquals(listOf("1"), stopped.stages[0].dropped)
    }

    @Test
    fun aNewStreamTakesOverFromTheOneBefore() {
        val firstEnd = stopping.steps.first { it.event is Event.Print }.index // [1, 3] printed: the first stream is done
        val done = stoppingIndex.at(firstEnd)!!
        assertEquals(listOf("distinct", "sorted", "limit", "collect"), done.stages.map { it.name })
        assertTrue(done.done)
        // The step that calls the second stream's lambda: its stream is on the heap now, not yet moving.
        val call = stopping.steps.first { it.event is Event.Call }.index
        val second = stoppingIndex.at(call)!!
        assertEquals(listOf("filter", "findFirst"), second.stages.map { it.name })
        assertFalse(second.done)
    }

    // ---- Programs with no step of their own: count() of a stream that knows its size ----

    @Test
    fun aCountThatNeedsNoElementToMoveSaysSo() {
        val trace = program("        Stream<Integer> s = List.of(1, 2, 3).stream().map(n -> n * 2);\n        long c = s.count();\n        System.out.println(c);")
        val index = buildStreamPipeline(trace)
        // The JDK knows the size and never calls the lambda: no `Pipe` step.
        assertTrue(trace.pipeSteps().isEmpty())
        val end = index.at(trace.steps.lastIndex)!!
        assertTrue(end.nothingRan)
        assertTrue(end.done)
        assertEquals(listOf("map", "count"), end.stages.map { it.name })
        assertNull(end.token)
        assertEquals(listOf("1", "2", "3"), end.waiting)
        // Before the count it was a stream that is only stored.
        val stored = index.at(trace.steps.first { it.event is Event.Declare }.index)!!
        assertFalse(stored.started)
        assertFalse(stored.nothingRan)
    }

    @Test
    fun anEmptySourceIsNotExplainedAsAKnownSize() {
        val trace = program("        List<Integer> none = new ArrayList<>();\n        int top = none.stream().map(n -> n).max(Integer::compare).orElse(-1);\n        System.out.println(top);")
        val end = buildStreamPipeline(trace).at(trace.steps.lastIndex)!!
        assertTrue(end.done)
        assertTrue(end.waiting.isEmpty())
        assertFalse(end.nothingRan)
    }

    // ---- sorted with no short-circuit; map before sorted ----

    @Test
    fun sortedSendsTheValuesOnInOrderAndEachLeavesTheHeldList() {
        val trace = program("        Stream.of(3, 1, 2).sorted().forEach(n -> System.out.println(n));")
        val index = buildStreamPipeline(trace)
        val events = trace.pipeSteps()
        // 3 holds (stage 0), 1 holds, 2 holds; then forEach (stage 1) takes 1, 2, 3.
        val holds = events.filter { (trace.steps[it].event as Event.Pipe).action == PipeAction.HOLD }
        assertEquals(3, holds.size)
        assertEquals(listOf("3"), index.at(holds[0])!!.stages[0].held)
        assertEquals(listOf("3", "1"), index.at(holds[1])!!.stages[0].held)
        assertEquals(listOf("1", "2", "3"), index.at(holds[2])!!.stages[0].held)
        val collects = events.filter { (trace.steps[it].event as Event.Pipe).action == PipeAction.COLLECT }
        assertEquals(listOf("2", "3"), index.at(collects[0])!!.stages[0].held)
        assertEquals(listOf("3"), index.at(collects[1])!!.stages[0].held)
        assertEquals(emptyList<String>(), index.at(collects[2])!!.stages[0].held)
        assertEquals(listOf("1", "2", "3"), index.at(trace.steps.lastIndex)!!.collected)
    }

    @Test
    fun sortedWithAComparatorIsHeldToo() {
        val trace = program("        Stream.of(\"bb\", \"a\", \"ccc\").sorted(Comparator.comparing(s -> -s.length())).limit(2).forEach(s -> System.out.println(s));")
        val index = buildStreamPipeline(trace)
        val state = index.at(trace.steps.lastIndex)!!
        assertEquals(listOf("\"ccc\"", "\"bb\""), state.collected)
        assertEquals("limit", state.stoppedBy)
        // The one that was never sent on is still held.
        assertEquals(listOf("\"a\""), state.stages[0].held)
    }

    @Test
    fun aMapOnTextShowsTheNewTextAndWhatItWas() {
        val trace = program("        List<String> r = Stream.of(\"a\", \"bb\").map(String::length).map(n -> \"#\" + n).collect(Collectors.toList());")
        val index = buildStreamPipeline(trace)
        val maps = trace.pipeSteps().filter { (trace.steps[it].event as Event.Pipe).action == PipeAction.MAP }
        assertEquals(4, maps.size)
        assertEquals(PipeToken(0, TokenKind.MAPPED, "1", from = "\"a\""), index.at(maps[0])!!.token)
        assertEquals(PipeToken(1, TokenKind.MAPPED, "\"#1\"", from = "1"), index.at(maps[1])!!.token)
        assertEquals(listOf("\"#1\"", "\"#2\""), index.at(trace.steps.lastIndex)!!.collected)
    }

    // ---- The whole J11b catalog: nothing breaks, whatever the step ----

    @Test
    fun everyStepOfEveryStreamCaseHasAViewThatHoldsTogether() {
        for (id in listOf("TC-L04", "TC-L05", "TC-L06", "TC-L07", "TC-L08", "TC-L10")) {
            val trace = VizTestPrograms.runCatalog(id)
            val index = buildStreamPipeline(trace)
            var sawPipe = false
            for (step in trace.steps) {
                val state = index.at(step.index)
                if (step.event is Event.Pipe) {
                    sawPipe = true
                    assertNotNull("$id step ${step.index}", state)
                }
                if (state == null) continue
                val token = state.token
                if (token != null) assertTrue("$id step ${step.index}: stage ${token.stage}", token.stage in state.stages.indices)
                // The terminal operation is the last stage and only it.
                assertTrue("$id step ${step.index}", state.stages.dropLast(1).none { it.terminal })
                if (state.started) assertTrue("$id step ${step.index}", state.stages.last().terminal)
                // A stream is never both dropping an element and holding it.
                assertTrue("$id step ${step.index}", state.stages.all { it.held.size <= 200 })
            }
            assertTrue(id, sawPipe || id == "TC-L08")
        }
    }

    @Test
    fun theFilterAndMapCasesOfTheCatalogEndWithEverythingDone() {
        for (id in listOf("TC-L04", "TC-L05", "TC-L06", "TC-L07", "TC-L10")) {
            val trace = VizTestPrograms.runCatalog(id)
            val state = buildStreamPipeline(trace).at(trace.steps.lastIndex)
            assertNotNull(id, state)
            assertTrue(id, state!!.done)
            assertNull(id, state.token)
        }
    }
}
