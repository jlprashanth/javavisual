package com.javavisual.app.ui.viz

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.app.ui.theme.CodeTextStyle
import com.javavisual.app.ui.theme.LocalCodeColors
import com.javavisual.trace.AsyncKind
import com.javavisual.trace.Event
import com.javavisual.trace.FrameState
import com.javavisual.trace.LoopPhase
import com.javavisual.trace.PromiseObj
import com.javavisual.trace.PromiseState
import com.javavisual.trace.TaskSource
import com.javavisual.trace.Trace
import com.javavisual.trace.show
import com.javavisual.trace.viz.VizSpec

// ---- Model ----

/** One frame of the call stack. */
internal data class LoopFrame(val frameId: Int, val name: String, val line: Int, val waiting: Boolean, val entering: Boolean)

/** One async function paused at an `await`. */
internal data class LoopShelfItem(
    val frameId: Int,
    val name: String,
    /** The line of the `await`. */
    val line: Int,
    /** The source of that line, as the learner wrote it: `await wait(10);`. */
    val awaiting: String,
    /** The promise it waits for: `Promise#5`. Empty when it cannot be told. */
    val promise: String,
    /** What the promise holds now: `pending`, `fulfilled 7`, `rejected Error#4`. */
    val promiseState: String,
    /** The step put it on the shelf. */
    val entering: Boolean,
)

/** One task of a queue. */
internal data class LoopTask(
    val id: Int,
    val label: String,
    val source: TaskSource,
    val line: Int,
    /** The step put it in the queue. */
    val entering: Boolean,
)

/** What the view shows at one step. */
internal data class LoopState(
    val phase: LoopPhase,
    /** Newest on top: the running frame is first. */
    val stack: List<LoopFrame>,
    val shelf: List<LoopShelfItem>,
    /** The task at index 0 runs next. */
    val microtasks: List<LoopTask>,
    val macrotasks: List<LoopTask>,
    /** The task the step took from its queue; it is running now. Null most of the time. */
    val running: LoopTask?,
)

/**
 * The event loop at one step (VISUALIZERS section 15): a pure function of the trace and the step. A step of a trace without async
 * state gives the stack alone, with the loop idle.
 */
internal fun buildEventLoop(trace: Trace, stepIndex: Int, @Suppress("UNUSED_PARAMETER") spec: VizSpec.EventLoop = VizSpec.EventLoop): LoopState {
    val step = trace.steps[stepIndex]
    val async = step.async
    val event = step.event as? Event.Async
    val stack = step.frames.map { f ->
        LoopFrame(f.id, f.name, f.line, f.state == FrameState.WAITING, (step.event as? Event.Call)?.frameId == f.id || (event?.kind == AsyncKind.AWAIT_RESUME && event.frameId == f.id))
    }.asReversed()
    if (async == null) return LoopState(LoopPhase.IDLE, stack, emptyList(), emptyList(), emptyList(), null)
    val lines = trace.source.lines()
    val shelf = async.suspended.map { frame ->
        val promise = awaitedPromise(trace, stepIndex, frame.id)
        val obj = promise?.let { step.heap[it] } as? PromiseObj
        LoopShelfItem(
            frameId = frame.id,
            name = frame.name,
            line = frame.line,
            awaiting = lines.getOrNull(frame.line - 1)?.trim().orEmpty(),
            promise = promise?.let { "Promise#${it.n}" }.orEmpty(),
            promiseState = obj?.let { promiseText(it, step) }.orEmpty(),
            entering = event?.kind == AsyncKind.AWAIT_SUSPEND && event.frameId == frame.id,
        )
    }
    fun tasks(queue: List<com.javavisual.trace.QueuedTask>, enqueue: AsyncKind) = queue.map {
        LoopTask(it.id, it.label, it.source, it.line, event?.kind == enqueue && event.taskId == it.id)
    }
    val micro = tasks(async.microtasks, AsyncKind.ENQUEUE_MICROTASK)
    val macro = tasks(async.macrotasks, AsyncKind.ENQUEUE_MACROTASK)
    // The task that has just left its queue is shown running, for as long as the step that took it.
    val running = if (event != null && (event.kind == AsyncKind.DEQUEUE_MICROTASK || event.kind == AsyncKind.DEQUEUE_MACROTASK)) {
        findTask(trace, stepIndex, event.taskId)
    } else {
        null
    }
    return LoopState(async.phase, stack, shelf, micro, macro, running)
}

/** The promise the frame last paused on: the one of its latest `AWAIT_SUSPEND` at or before [stepIndex]. */
private fun awaitedPromise(trace: Trace, stepIndex: Int, frameId: Int): com.javavisual.trace.HeapId? {
    for (i in stepIndex downTo 0) {
        val e = trace.steps[i].event as? Event.Async ?: continue
        if (e.kind == AsyncKind.AWAIT_SUSPEND && e.frameId == frameId) return e.promise
    }
    return null
}

private fun findTask(trace: Trace, stepIndex: Int, taskId: Int?): LoopTask? {
    if (taskId == null) return null
    for (i in stepIndex - 1 downTo 0) {
        val async = trace.steps[i].async ?: continue
        val found = (async.microtasks + async.macrotasks).firstOrNull { it.id == taskId } ?: continue
        return LoopTask(found.id, found.label, found.source, found.line, false)
    }
    return null
}

private fun promiseText(obj: PromiseObj, step: com.javavisual.trace.Step): String = when (obj.state) {
    PromiseState.PENDING -> "pending"
    PromiseState.FULFILLED -> "fulfilled " + (obj.result?.show(step.heap) ?: "undefined")
    PromiseState.REJECTED -> "rejected " + (obj.result?.show(step.heap) ?: "undefined")
}

// ---- View ----

private val CARD_SHAPE = RoundedCornerShape(10.dp)
private val CHIP_SHAPE = RoundedCornerShape(8.dp)

/**
 * The event loop (VISUALIZERS section 15): a banner that names the phase, the call stack, the shelf of async functions paused at
 * an `await`, and the two queues with the next task at the front. What the step changed is tinted; the motion between
 * neighbouring steps is a short fade of the new card.
 */
@Composable
fun EventLoopViz(trace: Trace, stepIndex: Int, spec: VizSpec.EventLoop, modifier: Modifier = Modifier) {
    val state = buildEventLoop(trace, stepIndex, spec)
    val pulse = rememberStepPulse(stepIndex)
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Banner(state)
        Section(stringResource(R.string.viz_loop_stack)) {
            if (state.stack.isEmpty()) Empty() else for (f in state.stack) FrameCard(f, pulse)
        }
        Section(stringResource(R.string.viz_loop_shelf)) {
            if (state.shelf.isEmpty()) Empty() else for (item in state.shelf) ShelfCard(item, pulse)
        }
        Section(stringResource(R.string.viz_loop_micro)) { Queue(state.microtasks, state.running?.takeIf { it.source != TaskSource.TIMER }, pulse) }
        Section(stringResource(R.string.viz_loop_macro)) { Queue(state.macrotasks, state.running?.takeIf { it.source == TaskSource.TIMER }, pulse) }
    }
}

@Composable
private fun Banner(state: LoopState) {
    val colors = MaterialTheme.colorScheme
    val text = when (state.phase) {
        LoopPhase.RUN_SCRIPT -> R.string.viz_loop_phase_script
        LoopPhase.DRAIN_MICROTASKS -> R.string.viz_loop_phase_micro
        LoopPhase.RUN_TASK -> R.string.viz_loop_phase_task
        LoopPhase.IDLE -> R.string.viz_loop_phase_idle
    }
    Surface(color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer, shape = CHIP_SHAPE, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(text), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}

@Composable
private fun Empty() {
    Text(stringResource(R.string.viz_loop_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun FrameCard(f: LoopFrame, pulse: State<Float>) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = if (f.waiting) colors.surface else colors.surfaceContainerHigh,
        shape = CARD_SHAPE,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (f.waiting) colors.outlineVariant else colors.primary, CARD_SHAPE)
            .alpha(if (f.waiting) 0.65f else 1f)
            .graphicsLayer { if (f.entering) alpha = 1f - 0.8f * pulse.value },
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(f.name, style = CodeTextStyle, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.viz_stack_line, f.line), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun ShelfCard(item: LoopShelfItem, pulse: State<Float>) {
    val colors = MaterialTheme.colorScheme
    val code = LocalCodeColors.current
    Surface(
        color = if (item.entering) code.changedValue else colors.surfaceContainer,
        contentColor = if (item.entering) code.onChangedValue else colors.onSurface,
        shape = CARD_SHAPE,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.outlineVariant, CARD_SHAPE)
            .graphicsLayer { if (item.entering) alpha = 1f - 0.8f * pulse.value },
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(item.name, style = CodeTextStyle, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.viz_stack_line, item.line), style = MaterialTheme.typography.labelMedium)
            }
            Text(item.awaiting, style = CodeTextStyle)
            if (item.promise.isNotEmpty()) {
                Text(stringResource(R.string.viz_loop_waiting_for, item.promise, item.promiseState), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Queue(tasks: List<LoopTask>, running: LoopTask?, pulse: State<Float>) {
    if (tasks.isEmpty() && running == null) {
        Empty()
        return
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        running?.let { TaskChip(it, next = false, running = true, pulse = pulse) }
        for ((i, task) in tasks.withIndex()) TaskChip(task, next = i == 0, running = false, pulse = pulse)
    }
}

@Composable
private fun TaskChip(task: LoopTask, next: Boolean, running: Boolean, pulse: State<Float>) {
    val colors = MaterialTheme.colorScheme
    val code = LocalCodeColors.current
    val fill = when {
        running -> code.readValue
        task.entering -> code.changedValue
        else -> colors.surfaceContainerHigh
    }
    val ink = when {
        running -> code.onReadValue
        task.entering -> code.onChangedValue
        else -> colors.onSurface
    }
    Surface(
        color = fill,
        contentColor = ink,
        shape = CHIP_SHAPE,
        modifier = Modifier
            .border(if (next) 2.dp else 1.dp, if (next) colors.primary else colors.outlineVariant, CHIP_SHAPE)
            .graphicsLayer { if (task.entering) alpha = 1f - 0.8f * pulse.value },
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(task.label, style = CodeTextStyle, fontWeight = FontWeight.Bold)
            Text(
                if (next && !running) stringResource(R.string.viz_loop_next) + " · " + stringResource(R.string.viz_stack_line, task.line) else stringResource(R.string.viz_stack_line, task.line),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}
