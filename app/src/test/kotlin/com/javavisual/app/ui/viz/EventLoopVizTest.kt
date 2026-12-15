package com.javavisual.app.ui.viz

import com.javavisual.app.lang.buildRegistry
import com.javavisual.trace.AsyncKind
import com.javavisual.trace.Event
import com.javavisual.trace.LanguageId
import com.javavisual.trace.LoopPhase
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.TaskSource
import com.javavisual.trace.Trace
import com.javavisual.trace.viz.VizAutoSelect
import com.javavisual.trace.viz.VizSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The event loop view (VISUALIZERS section 15) on the milestone's program: two `await`s and a `setTimeout`. The model is
 * a pure function of the trace and the step, so stepping backward shows exactly what stepping forward showed.
 */
class EventLoopVizTest {
    private val source = """
        const wait = (ms: number): Promise<void> => new Promise<void>(resolve => setTimeout(resolve, ms));
        async function load(): Promise<void> {
          console.log("first");
          await wait(10);
          console.log("second");
          await null;
          console.log("third");
        }
        load();
        setTimeout(() => console.log("timer"), 0);
        console.log("sync");
    """.trimIndent() + "\n"

    private val trace: Trace = when (val r = buildRegistry().get(LanguageId.TYPESCRIPT).run(RunRequest(source))) {
        is RunResult.Ran -> r.trace
        is RunResult.Rejected -> throw AssertionError("rejected: ${r.diagnostics}")
    }

    private fun stepOf(kind: AsyncKind, nth: Int = 1): Int =
        trace.steps.filter { (it.event as? Event.Async)?.kind == kind }[nth - 1].index

    @Test
    fun anAsyncRunGetsTheLoopTab() {
        assertTrue(VizAutoSelect.select(trace).contains(VizSpec.EventLoop))
        assertTrue(hasView(VizSpec.EventLoop))
    }

    @Test
    fun anAwaitPutsTheFrameOnTheShelfWithTheAwaitItIsPausedOn() {
        val state = buildEventLoop(trace, stepOf(AsyncKind.AWAIT_SUSPEND))
        assertEquals(listOf("script"), state.stack.map { it.name })
        val item = state.shelf.single()
        assertEquals("load", item.name)
        assertEquals(4, item.line)
        assertEquals("await wait(10);", item.awaiting)
        assertEquals("pending", item.promiseState)
        assertTrue(item.entering)
        assertEquals(LoopPhase.RUN_SCRIPT, state.phase)
    }

    @Test
    fun theTimerWaitsInTheMacrotaskQueueAndTheNextOneIsFirst() {
        val state = buildEventLoop(trace, stepOf(AsyncKind.ENQUEUE_MACROTASK, 2))
        assertEquals(2, state.macrotasks.size)
        // The 0 ms timer, set on line 10, comes before the 10 ms one, set on line 1 by `wait`.
        assertEquals(listOf(10, 1), state.macrotasks.map { it.line })
        assertEquals("timer callback", state.macrotasks[0].label)
        assertTrue(state.macrotasks[0].entering)
        assertTrue(state.macrotasks.all { it.source == TaskSource.TIMER })
    }

    @Test
    fun aResumeTaskEntersTheMicrotaskQueueWhenThePromiseSettlesAndLeavesItBeforeTheFrameComesBack() {
        val enqueue = trace.steps.first { (it.event as? Event.Async)?.kind == AsyncKind.ENQUEUE_MICROTASK && it.async!!.microtasks.any { t -> t.source == TaskSource.AWAIT_RESUME } }
        val queued = buildEventLoop(trace, enqueue.index)
        val resume = queued.microtasks.single { it.source == TaskSource.AWAIT_RESUME }
        assertEquals("resume load", resume.label)
        assertTrue(resume.entering)
        assertEquals("the frame is still on the shelf", 1, queued.shelf.size)
        val dequeue = trace.steps.first { it.index > enqueue.index && (it.event as? Event.Async)?.kind == AsyncKind.DEQUEUE_MICROTASK && (it.event as Event.Async).taskId == resume.id }
        val taken = buildEventLoop(trace, dequeue.index)
        assertEquals(LoopPhase.DRAIN_MICROTASKS, taken.phase)
        assertEquals("resume load", taken.running?.label)
        assertTrue(taken.microtasks.none { it.id == resume.id })
        val back = buildEventLoop(trace, dequeue.index + 1)
        // The script's frame left the stack at its last line: the resumed function is the only frame.
        assertEquals(listOf("load"), back.stack.map { it.name })
        assertTrue(back.shelf.isEmpty())
    }

    @Test
    fun theTimerCallbackRunsOnlyWhenTheMicrotaskQueueIsEmpty() {
        val dequeue = trace.steps.first { (it.event as? Event.Async)?.kind == AsyncKind.DEQUEUE_MACROTASK }
        val state = buildEventLoop(trace, dequeue.index)
        assertEquals(LoopPhase.RUN_TASK, state.phase)
        assertTrue(state.microtasks.isEmpty())
        assertEquals("timer callback", state.running?.label)
        // Before it, while the script's end left the timer waiting, the microtasks were not empty.
        val ends = trace.steps.first { it.event is Event.End }
        val atEnd = buildEventLoop(trace, ends.index)
        assertFalse(atEnd.macrotasks.isEmpty())
    }

    @Test
    fun theLastStepIsIdleWithNothingQueued() {
        val state = buildEventLoop(trace, trace.steps.lastIndex)
        assertEquals(LoopPhase.IDLE, state.phase)
        assertTrue(state.microtasks.isEmpty() && state.macrotasks.isEmpty() && state.shelf.isEmpty())
        // "Nothing is left to run": the stack is empty too.
        assertTrue(state.stack.isEmpty())
    }

    @Test
    fun theScriptFrameIsOnTheStackUpToItsLastLineAndNotAfterIt() {
        val end = trace.steps.first { it.event is Event.End }
        assertTrue(buildEventLoop(trace, end.index - 1).stack.map { it.name } == listOf("script"))
        assertTrue(buildEventLoop(trace, end.index).stack.isEmpty())
        assertTrue(trace.steps.filter { it.index >= end.index }.all { s -> buildEventLoop(trace, s.index).stack.none { it.name == "script" } })
    }

    @Test
    fun theViewIsAPureFunctionOfTheStep() {
        // Going backward gives what going forward gave: the same call, any order.
        val forward = trace.steps.indices.map { buildEventLoop(trace, it) }
        val backward = trace.steps.indices.reversed().map { buildEventLoop(trace, it) }.reversed()
        assertEquals(forward, backward)
    }

    @Test
    fun aStepWithoutAsyncStateShowsTheStackAlone() {
        val plain = when (val r = buildRegistry().get(LanguageId.TYPESCRIPT).run(RunRequest("let x: number = 1;\nconsole.log(x);\n"))) {
            is RunResult.Ran -> r.trace
            is RunResult.Rejected -> throw AssertionError()
        }
        val state = buildEventLoop(plain, 1)
        assertEquals(listOf("script"), state.stack.map { it.name })
        assertTrue(state.shelf.isEmpty() && state.microtasks.isEmpty() && state.macrotasks.isEmpty())
        assertFalse(VizAutoSelect.select(plain).contains(VizSpec.EventLoop))
    }
}
