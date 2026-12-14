package com.javavisual.interp.ts.eval

import com.javavisual.interp.ts.narrate.Narrator
import com.javavisual.trace.AsyncKind
import com.javavisual.trace.AsyncState
import com.javavisual.trace.Event
import com.javavisual.trace.LoopPhase
import com.javavisual.trace.PromiseState
import com.javavisual.trace.QueuedTask
import com.javavisual.trace.Span
import com.javavisual.trace.TaskSource
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList

/** One microtask: a promise job. [run] does the work when the job reaches the front of the queue. */
internal class Job(
    val id: Int,
    val label: String,
    val source: TaskSource,
    val promise: RV.Prom?,
    val resumesFrame: Int?,
    val span: Span,
    val run: () -> Unit,
) {
    val line: Int get() = span.startLine
}

/** One timer waiting in the macrotask queue. */
internal class TimerEntry(
    val id: Int,
    val timer: RV.Timer,
    /** The virtual time at which it is due. */
    val time: Long,
    val seq: Int,
    val delay: Long,
    val fn: RV,
    val args: List<RV>,
    val label: String,
    val span: Span,
)

/** What the event loop asks of the evaluator: steps, and calls of functions of the program. */
internal interface AsyncHost {
    /** A step about the loop: it is on `span`'s line but moves no frame's line. */
    fun emit(event: Event, span: Span, narration: String)

    /** Calls a function of the program from the event loop (nothing is waiting for the call). May throw [JsThrow]. */
    fun call(fn: RV, args: List<RV>, span: Span): RV

    fun show(v: RV): String
}

/**
 * The event loop of INTERPRETER_SPEC section 3.7 and the Promise machinery of ECMAScript, step by step: the microtask queue,
 * the macrotask queue on virtual time (a timer fires in the order of its due time, nothing really waits), and promises that
 * settle once and then run what waits for them as microtasks. The order in which jobs are queued follows the specification
 * exactly (an `await` takes one turn, a promise that is returned from a `then` callback takes three), because that order is
 * what the program prints.
 */
internal class AsyncRt(private val machine: Machine, private val host: AsyncHost) {
    var phase = LoopPhase.RUN_SCRIPT

    /** The id of the microtask or timer that is running, for the steps it makes. */
    var currentTask = 0
        private set

    private val micro = ArrayDeque<Job>()
    private var microView: PersistentList<QueuedTask> = persistentListOf()
    private val macro = ArrayList<TimerEntry>()
    private var macroView: PersistentList<QueuedTask> = persistentListOf()
    private val unhandled = ArrayList<RV.Prom>()
    private var nextTaskId = 1
    private var nextTimerSeq = 0
    private var nextTimerId = 1

    /** The virtual time: 0 while the script runs, the due time of a timer while its callback runs. */
    var now = 0L
        private set

    val hasWork: Boolean get() = micro.isNotEmpty() || macro.isNotEmpty() || unhandled.isNotEmpty()

    fun state(): AsyncState = AsyncState(phase, machine.suspended, microView, macroView)

    fun name(p: RV.Prom) = "Promise#${p.id.n}"

    // ---- Promises ----

    fun newPromise(): RV.Prom = machine.allocPromise()

    /** A promise for [v]: the value itself when it is one already (`Promise.resolve` and `await` do not wrap a promise). */
    fun promiseResolve(v: RV, span: Span, silent: Boolean = false): RV.Prom {
        if (v is RV.Prom) return v
        val p = newPromise()
        if (silent) {
            // A value that is awaited or combined is wrapped without a step of its own: the wrapper is not the program's.
            p.locked = true
            p.state = PromiseState.FULFILLED
            p.result = v
            machine.putPromise(p)
        } else {
            resolveWith(p, v, span)
        }
        return p
    }

    private fun settle(p: RV.Prom, state: PromiseState, value: RV, span: Span) {
        p.state = state
        p.result = value
        machine.putPromise(p)
        host.emit(Event.Async(AsyncKind.PROMISE_SETTLE, null, null, p.id), span, Narrator.settled(name(p), state == PromiseState.FULFILLED, host.show(value)))
        val waiting = ArrayList(p.reactions)
        p.reactions.clear()
        for (r in waiting) enqueueReaction(p, r, span)
        if (state == PromiseState.REJECTED && !p.handled) unhandled.add(p)
    }

    /** The `resolve` function of [p]: works once. A promise as the value is followed, which costs two more turns of the queue. */
    fun resolveWith(p: RV.Prom, v: RV, span: Span) {
        if (p.locked) return
        p.locked = true
        resolveInner(p, v, span)
    }

    /** The `reject` function of [p]. */
    fun rejectWith(p: RV.Prom, error: RV, span: Span) {
        if (p.locked) return
        p.locked = true
        settle(p, PromiseState.REJECTED, error, span)
    }

    private fun resolveInner(p: RV.Prom, v: RV, span: Span) {
        when {
            v === p -> settle(p, PromiseState.REJECTED, machine.allocErr("TypeError", "Chaining cycle detected for promise #<Promise>"), span)
            v is RV.Prom -> followLater(p, v, span)
            else -> settle(p, PromiseState.FULFILLED, v, span)
        }
    }

    /** NewPromiseResolveThenableJob: a microtask asks the other promise to tell [p] how it ends. */
    private fun followLater(p: RV.Prom, other: RV.Prom, span: Span) {
        val label = "follow ${name(other)}"
        val job = newJob(label, TaskSource.PROMISE_REACTION, p, null, span) {
            val reaction = Reaction(
                ReactionKind.NATIVE,
                Handler.Lib { v -> resolveInner(p, v, span).let { RV.Undef } },
                Handler.Lib { e -> settle(p, PromiseState.REJECTED, e, span).let { RV.Undef } },
                null,
                label,
                span.startLine,
                null,
            )
            performThen(other, reaction, span)
        }
        pushMicro(job, Narrator.enqueueFollow(label))
    }

    /** Attaches [r] to [p]: it runs as a microtask once [p] is settled (at once, when it already is). */
    fun performThen(p: RV.Prom, r: Reaction, span: Span) {
        p.handled = true
        if (p.state == PromiseState.PENDING) p.reactions.add(r) else enqueueReaction(p, r, span)
    }

    private fun enqueueReaction(p: RV.Prom, r: Reaction, span: Span) {
        val source = if (r.kind == ReactionKind.AWAIT) TaskSource.AWAIT_RESUME else TaskSource.PROMISE_REACTION
        val where = Span(r.line, 1, r.line, 1)
        val job = newJob(r.label, source, p, r.resumesFrame, where) { runReaction(p, r) }
        pushMicro(job, Narrator.enqueueMicro(r.label, name(p)), span)
    }

    private fun runReaction(p: RV.Prom, r: Reaction) {
        val fulfilled = p.state == PromiseState.FULFILLED
        val handler = if (fulfilled) r.onFulfilled else r.onRejected
        val span = Span(r.line, 1, r.line, 1)
        val derived = r.derived
        if (handler == null) {
            if (derived != null) if (fulfilled) resolveWith(derived, p.result, span) else rejectWith(derived, p.result, span)
            return
        }
        try {
            val value = when (handler) {
                is Handler.User -> host.call(handler.fn, listOf(p.result), span)
                is Handler.Lib -> handler.run(p.result)
            }
            if (derived != null) resolveWith(derived, value, span)
        } catch (thrown: JsThrow) {
            if (derived == null) throw thrown
            rejectWith(derived, thrown.value, span)
        }
    }

    // ---- then, catch, finally ----

    fun isCallable(v: RV) = v is RV.Fn || v is RV.Native

    fun then(p: RV.Prom, onFulfilled: RV, onRejected: RV, kind: ReactionKind, label: String, span: Span): RV.Prom {
        val derived = newPromise()
        val reaction = Reaction(
            kind,
            if (isCallable(onFulfilled)) Handler.User(onFulfilled) else null,
            if (isCallable(onRejected)) Handler.User(onRejected) else null,
            derived,
            label,
            span.startLine,
            null,
        )
        performThen(p, reaction, span)
        return derived
    }

    /** `p.finally(callback)`: the callback runs on either result, then the original result goes on (two more turns of the queue). */
    fun finallyOf(p: RV.Prom, callback: RV, label: String, span: Span): RV.Prom {
        if (!isCallable(callback)) return then(p, callback, callback, ReactionKind.FINALLY, label, span)
        val derived = newPromise()
        val onFulfilled = Handler.Lib { value ->
            val after = promiseResolve(host.call(callback, emptyList(), span), span)
            thenNative(after, span) { value }
        }
        val onRejected = Handler.Lib { reason ->
            val after = promiseResolve(host.call(callback, emptyList(), span), span)
            thenNative(after, span) { throw throwOf(reason, span) }
        }
        performThen(p, Reaction(ReactionKind.FINALLY, onFulfilled, onRejected, derived, label, span.startLine, null), span)
        return derived
    }

    private fun thenNative(p: RV.Prom, span: Span, run: (RV) -> RV): RV.Prom {
        val derived = newPromise()
        performThen(p, Reaction(ReactionKind.NATIVE, Handler.Lib(run), null, derived, "then", span.startLine, null), span)
        return derived
    }

    fun throwOf(reason: RV, span: Span): JsThrow {
        val e = reason as? RV.Err ?: throw UnsupportedAtRun(com.javavisual.interp.ts.feature.Features.THROW_OTHER, span)
        return JsThrow(e.name, e.message, e.id, span)
    }

    // ---- Promise.all, race, allSettled ----

    fun all(items: List<RV>, span: Span): RV.Prom {
        val result = newPromise()
        if (items.isEmpty()) {
            resolveWith(result, machine.allocArray(emptyList()), span)
            return result
        }
        val values = arrayOfNulls<RV>(items.size)
        var remaining = items.size
        for ((i, item) in items.withIndex()) {
            val p = promiseResolve(item, span, silent = true)
            val reaction = Reaction(
                ReactionKind.NATIVE,
                Handler.Lib { v ->
                    values[i] = v
                    if (--remaining == 0) resolveWith(result, machine.allocArray(values.map { it!! }), span)
                    RV.Undef
                },
                Handler.Lib { e -> rejectWith(result, e, span).let { RV.Undef } },
                null,
                "Promise.all",
                span.startLine,
                null,
            )
            performThen(p, reaction, span)
        }
        return result
    }

    fun race(items: List<RV>, span: Span): RV.Prom {
        val result = newPromise()
        for (item in items) {
            val p = promiseResolve(item, span, silent = true)
            val reaction = Reaction(
                ReactionKind.NATIVE,
                Handler.Lib { v -> resolveWith(result, v, span).let { RV.Undef } },
                Handler.Lib { e -> rejectWith(result, e, span).let { RV.Undef } },
                null,
                "Promise.race",
                span.startLine,
                null,
            )
            performThen(p, reaction, span)
        }
        return result
    }

    fun allSettled(items: List<RV>, span: Span): RV.Prom {
        val result = newPromise()
        if (items.isEmpty()) {
            resolveWith(result, machine.allocArray(emptyList()), span)
            return result
        }
        val values = arrayOfNulls<RV>(items.size)
        var remaining = items.size
        fun record(i: Int, status: String, key: String, v: RV) {
            val rec = machine.allocRec(null)
            rec.props["status"] = RV.Str(status)
            rec.props[key] = v
            machine.putRec(rec)
            values[i] = rec
            if (--remaining == 0) resolveWith(result, machine.allocArray(values.map { it!! }), span)
        }
        for ((i, item) in items.withIndex()) {
            val p = promiseResolve(item, span, silent = true)
            val reaction = Reaction(
                ReactionKind.NATIVE,
                Handler.Lib { v -> record(i, "fulfilled", "value", v).let { RV.Undef } },
                Handler.Lib { e -> record(i, "rejected", "reason", e).let { RV.Undef } },
                null,
                "Promise.allSettled",
                span.startLine,
                null,
            )
            performThen(p, reaction, span)
        }
        return result
    }

    // ---- The queues ----

    private fun newJob(label: String, source: TaskSource, promise: RV.Prom?, frame: Int?, span: Span, run: () -> Unit) =
        Job(nextTaskId++, label, source, promise, frame, span, run)

    private fun queued(job: Job) = QueuedTask(job.id, job.label, job.source, job.line, job.promise?.id, job.resumesFrame)

    private fun pushMicro(job: Job, narration: String, at: Span = job.span) {
        micro.addLast(job)
        microView = microView.add(queued(job))
        host.emit(Event.Async(AsyncKind.ENQUEUE_MICROTASK, job.id, job.resumesFrame, job.promise?.id), at, narration)
    }

    /** `queueMicrotask(callback)`. */
    fun queueMicrotask(fn: RV, label: String, span: Span) {
        val job = newJob(label, TaskSource.CALLBACK, null, null, span) { host.call(fn, emptyList(), span) }
        pushMicro(job, Narrator.enqueueMicroCallback(label))
    }

    /** `setTimeout(callback, delay, ...args)`. */
    fun addTimer(fn: RV, delayArg: RV?, args: List<RV>, label: String, span: Span): RV.Timer {
        var d = if (delayArg == null) Double.NaN else Ops.toNumber(delayArg)
        if (!(d >= 1.0 && d <= MAX_DELAY)) d = 1.0
        val delay = d.toLong()
        val timer = machine.allocTimer(nextTimerId++)
        val entry = TimerEntry(nextTaskId++, timer, now + delay, nextTimerSeq++, delay, fn, args, label, span)
        var at = macro.size
        while (at > 0 && (macro[at - 1].time > entry.time)) at--
        macro.add(at, entry)
        macroView = macroView.add(at, QueuedTask(entry.id, label, TaskSource.TIMER, span.startLine, null, null))
        host.emit(Event.Async(AsyncKind.ENQUEUE_MACROTASK, entry.id, null, null), span, Narrator.enqueueMacro(label, delay))
        return timer
    }

    /** `clearTimeout(timer)`. */
    fun clearTimer(timer: RV?, span: Span) {
        val at = macro.indexOfFirst { it.timer === timer }
        if (at < 0) {
            (timer as? RV.Timer)?.done = true
            host.emit(Event.Op(null, "clearTimeout", emptyList(), null), span, Narrator.clearTimer("", false))
            return
        }
        val entry = macro.removeAt(at)
        macroView = macroView.removeAt(at)
        entry.timer.done = true
        host.emit(Event.Op(null, "clearTimeout", emptyList(), null), span, Narrator.clearTimer(entry.label, true))
    }

    // ---- The loop ----

    /** After the script: microtasks, then one timer, then microtasks again, until nothing is queued. */
    fun runLoop() {
        while (true) {
            drainMicrotasks()
            checkUnhandled()
            if (!runNextTimer()) break
        }
        phase = LoopPhase.IDLE
    }

    private fun drainMicrotasks() {
        while (micro.isNotEmpty()) {
            val job = micro.removeFirst()
            microView = microView.removeAt(0)
            phase = LoopPhase.DRAIN_MICROTASKS
            currentTask = job.id
            host.emit(Event.Async(AsyncKind.DEQUEUE_MICROTASK, job.id, job.resumesFrame, job.promise?.id), job.span, Narrator.dequeueMicro(job.label))
            job.run()
        }
    }

    private fun checkUnhandled() {
        val bad = unhandled.firstOrNull { !it.handled && it.state == PromiseState.REJECTED }
        unhandled.clear()
        if (bad != null) {
            val e = bad.result as? RV.Err ?: throw UnsupportedAtRun(com.javavisual.interp.ts.feature.Features.THROW_OTHER, Span(1, 1, 1, 1))
            throw UnhandledRejection(bad, e.name, e.message, e.id, Span(1, 1, 1, 1))
        }
    }

    private fun runNextTimer(): Boolean {
        if (macro.isEmpty()) return false
        val entry = macro.removeAt(0)
        macroView = macroView.removeAt(0)
        entry.timer.done = true
        now = maxOf(now, entry.time)
        phase = LoopPhase.RUN_TASK
        currentTask = entry.id
        host.emit(Event.Async(AsyncKind.DEQUEUE_MACROTASK, entry.id, null, null), entry.span, Narrator.dequeueMacro(entry.label))
        host.call(entry.fn, entry.args, entry.span)
        return true
    }

    private companion object {
        const val MAX_DELAY = 2147483647.0
    }
}

@Suppress("unused")
private fun <T> List<T>.asPersistent() = toPersistentList()
