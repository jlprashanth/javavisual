package com.javavisual.trace

/*
 * Reserved for TypeScript. These types exist from M1 so the TypeScript track never changes
 * the trace model. The Java runtime never creates them.
 */

data class AsyncState(
    val phase: LoopPhase,
    /** Async frames paused at an await, oldest first; their state is SUSPENDED. */
    val suspended: List<Frame>,
    /** Promise jobs; index 0 runs next. */
    val microtasks: List<QueuedTask>,
    /** Timers and callbacks; index 0 runs next. */
    val macrotasks: List<QueuedTask>,
)

enum class LoopPhase { RUN_SCRIPT, DRAIN_MICROTASKS, RUN_TASK, IDLE }

data class QueuedTask(
    val id: Int,
    /** Short text shown in the queue, e.g. "resume loadUser" or "then(...)". */
    val label: String,
    val source: TaskSource,
    /** Where it was scheduled. */
    val line: Int,
    /** The promise it is tied to. */
    val promise: HeapId?,
    /** Frame.id of the suspended frame it will resume. */
    val resumesFrame: Int?,
)

enum class TaskSource { AWAIT_RESUME, PROMISE_REACTION, TIMER, CALLBACK }

enum class AsyncKind {
    AWAIT_SUSPEND,
    AWAIT_RESUME,
    ENQUEUE_MICROTASK,
    ENQUEUE_MACROTASK,
    DEQUEUE_MICROTASK,
    DEQUEUE_MACROTASK,
    PROMISE_SETTLE,
}
