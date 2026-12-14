package com.javavisual.interp.ts.eval

import java.util.concurrent.Semaphore

/**
 * The body of an async function, run on a thread of its own so that it can stop at an `await` and go on later with all of its
 * Java stack intact. Only one thread ever runs: [resume] hands control to the body and waits until it pauses ([pause]) or ends;
 * [pause] hands control back to whoever resumed it. The evaluator is a tree walk that keeps its place in the Java stack, and
 * this is the cheapest way to freeze a tree walk in the middle.
 */
internal class Coroutine(private val body: () -> Unit) {
    private val toBody = Semaphore(0)
    private val toDriver = Semaphore(0)
    private var started = false
    private var aborted = false
    private var failure: Throwable? = null
    private var thread: Thread? = null

    /** True from the first resume until the body has ended. */
    @Volatile
    var alive = false
        private set

    /** The code before the first `await` runs while the caller waits for it; later parts run from the event loop. */
    var firstSegment = true

    /** Runs the body until it pauses or ends. Anything the body threw that is not its own business comes out here. */
    fun resume() {
        if (!started) {
            started = true
            alive = true
            val t = Thread(null, { run() }, "javavisual-ts-async", STACK_BYTES)
            t.isDaemon = true
            thread = t
            t.start()
        } else {
            toBody.release()
        }
        toDriver.acquireUninterruptibly()
        val f = failure
        if (f != null) {
            failure = null
            throw f
        }
    }

    /** Called on the body's thread: stop here until the next [resume]. */
    fun pause() {
        toDriver.release()
        toBody.acquireUninterruptibly()
        if (aborted) throw CoroutineAbort()
    }

    private fun run() {
        try {
            body()
        } catch (e: CoroutineAbort) {
            // the run ended while the body was paused: it just goes away
        } catch (e: Throwable) {
            failure = e
        } finally {
            alive = false
            toDriver.release()
        }
    }

    /** The run is over: a body that is paused at an `await` is let go. */
    fun abort() {
        if (!started || !alive) return
        aborted = true
        toBody.release()
        thread?.join(500)
    }

    private companion object {
        const val STACK_BYTES = 16L * 1024 * 1024
    }
}

/** Thrown inside a paused body to make it end; it is an Error so that nothing in the evaluator catches it by accident. */
internal class CoroutineAbort : Error(null, null, false, false)
