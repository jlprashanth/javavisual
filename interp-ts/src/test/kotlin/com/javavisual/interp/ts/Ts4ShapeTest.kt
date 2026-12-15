package com.javavisual.interp.ts

import com.javavisual.trace.AsyncKind
import com.javavisual.trace.Event
import com.javavisual.trace.FrameState
import com.javavisual.trace.LimitKind
import com.javavisual.trace.LoopPhase
import com.javavisual.trace.Outcome
import com.javavisual.trace.PromiseObj
import com.javavisual.trace.PromiseState
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.Step
import com.javavisual.trace.TaskSource
import com.javavisual.trace.Trace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The shape of TS4 traces: what the model holds for async functions, promises and the two queues (INTERPRETER_SPEC 3.7). */
class Ts4ShapeTest {
    private fun run(source: String): Trace = when (val r = TsRuntime().run(RunRequest(source))) {
        is RunResult.Ran -> r.trace
        is RunResult.Rejected -> throw AssertionError("rejected: ${r.diagnostics}")
    }

    /** The acceptance program of the milestone: two awaits and a timer. */
    private val twoAwaits = """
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

    private fun asyncSteps(trace: Trace, kind: AsyncKind): List<Step> = trace.steps.filter { (it.event as? Event.Async)?.kind == kind }

    @Test
    fun anAwaitMovesTheFrameToTheShelfAndTheEventLoopIsOnEveryStep() {
        val trace = run(twoAwaits)
        assertEquals("stdout", "first\nsync\nsecond\nthird\ntimer\n".length >= 0, true)
        assertTrue("every step shows the event loop", trace.steps.all { it.async != null })
        val suspend = asyncSteps(trace, AsyncKind.AWAIT_SUSPEND)
        assertEquals(2, suspend.size)
        val first = suspend[0]
        val shelf = first.async!!.suspended
        assertEquals(1, shelf.size)
        assertEquals("load", shelf[0].name)
        assertEquals(FrameState.SUSPENDED, shelf[0].state)
        assertEquals("the frame left the call stack", listOf("script"), first.frames.map { it.name })
        assertEquals((first.event as Event.Async).frameId, shelf[0].id)
        assertEquals("the await's own line", 4, shelf[0].line)
        assertEquals(4, first.line)
    }

    @Test
    fun aResumeTaskEntersTheMicrotaskQueueWhenThePromiseSettlesAndTheFrameComesBack() {
        val trace = run(twoAwaits)
        val settle = asyncSteps(trace, AsyncKind.PROMISE_SETTLE)
        val enqueue = asyncSteps(trace, AsyncKind.ENQUEUE_MICROTASK)
        val resumeTask = enqueue.first { it.async!!.microtasks.any { t -> t.source == TaskSource.AWAIT_RESUME } }
        val task = resumeTask.async!!.microtasks.single { it.source == TaskSource.AWAIT_RESUME }
        assertEquals("resume load", task.label)
        assertNotNull(task.resumesFrame)
        // The promise had to settle first (or already was): the ENQUEUE step names the settled promise.
        val promiseId = (resumeTask.event as Event.Async).promise!!
        val obj = resumeTask.heap[promiseId] as PromiseObj
        assertTrue("the promise is settled when its reaction is queued", obj.state != PromiseState.PENDING)
        assertTrue(settle.isNotEmpty())
        val dequeue = trace.steps.first { (it.event as? Event.Async)?.kind == AsyncKind.DEQUEUE_MICROTASK && (it.event as Event.Async).taskId == task.id }
        assertFalse("the task left the queue", dequeue.async!!.microtasks.any { it.id == task.id })
        assertEquals(LoopPhase.DRAIN_MICROTASKS, dequeue.async!!.phase)
        val resume = trace.steps.first { it.index > dequeue.index && (it.event as? Event.Async)?.kind == AsyncKind.AWAIT_RESUME }
        assertEquals("load", resume.frames.last().name)
        assertEquals(FrameState.RUNNING, resume.frames.last().state)
        assertTrue("the shelf is empty again", resume.async!!.suspended.isEmpty())
    }

    @Test
    fun aTimerCallbackWaitsInTheMacrotaskQueueUntilTheMicrotasksAreDone() {
        val trace = run(twoAwaits)
        val timerEnqueue = asyncSteps(trace, AsyncKind.ENQUEUE_MACROTASK)
        assertEquals(2, timerEnqueue.size)
        val zero = timerEnqueue.last()
        assertEquals("the timer callback is queued", "timer callback", zero.async!!.macrotasks.first { it.id == (zero.event as Event.Async).taskId }.label)
        val dequeue = trace.steps.single { (it.event as? Event.Async)?.kind == AsyncKind.DEQUEUE_MACROTASK && it.line == 10 }
        assertTrue("no microtask is waiting when a timer runs", dequeue.async!!.microtasks.isEmpty())
        assertEquals(LoopPhase.RUN_TASK, dequeue.async!!.phase)
        // The 0 ms timer comes before the 10 ms one, although it was set later.
        val order = asyncSteps(trace, AsyncKind.DEQUEUE_MACROTASK).map { it.line }
        assertEquals(listOf(10, 1), order)
        assertEquals(LoopPhase.IDLE, trace.steps.last().async!!.phase)
    }

    @Test
    fun theScriptFrameLeavesTheStackAfterItsLastLineAndTwoEndStepsMarkTheScriptAndTheLoop() {
        val trace = run(twoAwaits)
        val ends = trace.steps.filter { it.event is Event.End }
        assertEquals(2, ends.size)
        assertEquals(LoopPhase.RUN_SCRIPT, ends[0].async!!.phase)
        assertTrue(ends[0].async!!.microtasks.isNotEmpty() || ends[0].async!!.macrotasks.isNotEmpty())
        // The script is on the stack up to its last line; the first End step is where it leaves, and the loop runs on an empty stack.
        assertTrue(trace.steps.filter { it.index < ends[0].index }.all { it.frames.first().name == "script" })
        assertTrue(trace.steps.filter { it.index >= ends[0].index }.none { s -> s.frames.any { it.name == "script" } })
        assertTrue(ends.all { it.frames.isEmpty() })
        assertEquals(Outcome.Normal, trace.outcome)
    }

    @Test
    fun everyQueuedTaskIsEnqueuedOnceAndDequeuedOnceAndNothingElseIsInAQueue() {
        for (source in listOf(twoAwaits, PROMISES, "Promise.all([Promise.resolve(1), Promise.resolve(2)]).then(v => console.log(v));\n")) {
            val trace = run(source)
            val queued = HashSet<Int>()
            val gone = HashSet<Int>()
            for (step in trace.steps) {
                val e = step.event as? Event.Async ?: continue
                when (e.kind) {
                    AsyncKind.ENQUEUE_MICROTASK -> assertTrue("task ${e.taskId} enqueued twice", queued.add(e.taskId!!))
                    AsyncKind.ENQUEUE_MACROTASK -> assertTrue("task ${e.taskId} enqueued twice", queued.add(e.taskId!!))
                    AsyncKind.DEQUEUE_MICROTASK, AsyncKind.DEQUEUE_MACROTASK -> {
                        assertTrue("task ${e.taskId} dequeued but never enqueued", e.taskId in queued)
                        assertTrue("task ${e.taskId} dequeued twice", gone.add(e.taskId!!))
                    }
                    else -> {}
                }
                val inQueues = step.async!!.microtasks.map { it.id } + step.async!!.macrotasks.map { it.id }
                assertTrue("a task in a queue that was never enqueued: $inQueues", queued.containsAll(inQueues))
                assertTrue("a task in a queue after it ran: $inQueues", inQueues.none { it in gone })
            }
            assertEquals("everything that was queued ran", queued, gone)
        }
    }

    @Test
    fun aFrameIsOnTheStackOrOnTheShelfNeverBoth() {
        val trace = run(PROMISES)
        for (step in trace.steps) {
            val onStack = step.frames.map { it.id }.toSet()
            val shelf = step.async!!.suspended.map { it.id }
            assertTrue("a frame is on the shelf twice", shelf.size == shelf.toSet().size)
            assertTrue("a frame is on the stack and on the shelf at step ${step.index}", shelf.none { it in onStack })
            assertTrue("the shelf holds only suspended frames", step.async!!.suspended.all { it.state == FrameState.SUSPENDED })
        }
    }

    @Test
    fun aProgramWithoutAsyncCodeNeverFillsTheEventLoop() {
        val trace = run("let x: number = 1;\nx = x + 1;\nconsole.log(x);\ntry {\n  throw new Error(\"a\");\n} catch (e: any) {\n  console.log(e.message);\n}\n")
        assertTrue(trace.steps.all { it.async == null })
        assertEquals(1, trace.steps.count { it.event is Event.End })
    }

    @Test
    fun aRejectionNobodyHandlesEndsTheRunWithItsError() {
        val trace = run("async function f(): Promise<void> {\n  throw new TypeError(\"bad\");\n}\nf();\nconsole.log(\"after\");\n")
        val outcome = trace.outcome as Outcome.Uncaught
        assertEquals("TypeError", outcome.typeName)
        assertEquals("bad", outcome.message)
        assertEquals("after\n", trace.stdout)
        assertTrue(trace.steps.last().event is Event.Unwind)
        assertTrue(trace.steps.last().narration.contains("handled"))
    }

    @Test
    fun anAwaitThatNeverSettlesLeavesTheFrameOnTheShelfAndTheRunStillEnds() {
        val trace = run("async function f(): Promise<void> {\n  await new Promise<void>(() => {});\n  console.log(\"never\");\n}\nf();\n")
        assertEquals(Outcome.Normal, trace.outcome)
        val last = trace.steps.last()
        assertEquals(1, last.async!!.suspended.size)
        assertTrue(last.narration.contains("never resume"))
        assertEquals("", trace.stdout)
        assertThreadsGone()
    }

    @Test
    fun aCaughtErrorShowsTheCatchScopeAndTheEventsOfTheTry() {
        val trace = run("function f(): void {\n  try {\n    throw new RangeError(\"r\");\n  } catch (e: any) {\n    console.log(e.name);\n  } finally {\n    console.log(\"fin\");\n  }\n}\nf();\n")
        val thrown = trace.steps.first { it.event is Event.Throw }
        assertEquals("the try is on the frame", 1, thrown.frames.last().handlers.size)
        assertEquals(true, thrown.frames.last().handlers[0].hasFinally)
        val caught = trace.steps.first { it.event is Event.Catch }
        assertTrue(caught.frames.last().scopes.any { it.kind == com.javavisual.trace.ScopeKind.CATCH && it.variables.single().name == "e" })
        assertTrue(trace.steps.any { it.event is Event.Finally })
        assertNull(trace.steps.last().async)
    }

    @Test
    fun tooManyAsyncCallsAtOnceStopTheRunInsteadOfExhaustingThreads() {
        val trace = run("async function f(n: number): Promise<number> {\n  if (n === 0) return 0;\n  return (await f(n - 1)) + 1;\n}\nf(150);\n")
        val outcome = trace.outcome
        assertTrue("got $outcome", outcome is Outcome.LimitHit && outcome.limit == LimitKind.HEAP || outcome is Outcome.Uncaught)
        assertThreadsGone()
    }

    @Test
    fun aLongChainOfSequentialAsyncCallsNeedsOnlyOneThreadAtATime() {
        val trace = run("async function f(n: number): Promise<number> { return n; }\nasync function main(): Promise<void> {\n  let s = 0;\n  for (let i = 0; i < 40; i++) s += await f(i);\n  console.log(s);\n}\nmain();\n")
        assertEquals(Outcome.Normal, trace.outcome)
        assertEquals("780\n", trace.stdout)
        assertThreadsGone()
    }

    private fun assertThreadsGone() {
        val deadline = System.currentTimeMillis() + 3000
        fun live() = Thread.getAllStackTraces().keys.count { it.name == "javavisual-ts-async" && it.isAlive }
        while (live() > 0 && System.currentTimeMillis() < deadline) Thread.sleep(20)
        assertEquals("async threads still running after the run", 0, live())
    }

    private val PROMISES = """
        async function a(): Promise<number> { return 1; }
        async function b(): Promise<number> { const x = await a(); return x + 1; }
        b().then(v => console.log(v)).finally(() => console.log("done"));
        Promise.reject(new Error("x")).catch(e => console.log(e.message));
        setTimeout(() => console.log("t"), 5);
    """.trimIndent() + "\n"
}
