package com.javavisual.app.ui.viz

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.app.ui.theme.CodeTextStyle
import com.javavisual.app.ui.theme.LocalCodeColors
import com.javavisual.trace.Event
import com.javavisual.trace.HeapId
import com.javavisual.trace.PipeAction
import com.javavisual.trace.PipeObj
import com.javavisual.trace.Trace
import com.javavisual.trace.show
import com.javavisual.trace.viz.VizSpec

// ---- Index ----

/** What the element in flight is doing at the step: checked by a stage's lambda, or just handled by it. */
internal enum class TokenKind { CHECKING, PASSED, MAPPED, DROPPED, HELD, COLLECTED }

/** The one element in flight. [from] is what a `map` has just turned it from. */
internal data class PipeToken(val stage: Int, val kind: TokenKind, val text: String, val from: String? = null)

/** A stage of the stream: a box of the conveyor with what it holds back and what it has thrown out. */
internal data class PipeStageView(
    val index: Int,
    val name: String,
    /** The operation that ends the pipeline (`collect`, `count`, `forEach`, ...). Not yet known while the stream is only stored. */
    val terminal: Boolean,
    /** `sorted` holds its values back until the source is empty; after that they are in the order it will release them. */
    val held: List<String>,
    /** What this stage has dropped so far. */
    val dropped: List<String>,
)

/** The pipeline at one step. */
internal data class PipelineState(
    val typeName: String,
    val stages: List<PipeStageView>,
    /** The source elements that have not entered the first stage yet, in order. */
    val waiting: List<String>,
    /** What the last stage has taken in so far (the values `collect` gathers, the one `findFirst` found, the values `count` counted). */
    val collected: List<String>,
    /** The element in flight; null when none is. */
    val token: PipeToken?,
    /** The last stage (the terminal operation) has been called. Before that nothing moves. */
    val started: Boolean,
    val done: Boolean,
    /** A short-circuit has closed the gate: the name of the stage that asked for it. */
    val stoppedBy: String?,
    /** The run is over and no element moved although there were some (`count()` of a stream that knows its size). */
    val nothingRan: Boolean,
)

/**
 * The column the conveyor keeps in view: the source (0), the stage of the element in flight (1 for the first stage), or the
 * result, which is the column after the last stage. When the stream has ended it is the result, so it shows without a drag.
 */
internal fun columnInView(state: PipelineState): Int {
    val token = state.token
    return when {
        state.done || token?.kind == TokenKind.COLLECTED -> state.stages.size + 1
        token == null -> 0
        else -> token.stage + 1
    }
}

/** The element of these kinds is shown, marked, in the stage's list under that heading, so the slot above does not say it again. */
internal val SHOWN_IN_A_LIST = setOf(TokenKind.DROPPED, TokenKind.HELD)

/** The names of the operations that end a pipeline (INTERPRETER_SPEC section 6, "Built in M51"). */
internal val PIPE_TERMINALS: Set<String> = setOf(
    "forEach", "collect", "toList", "reduce", "count", "sum", "min", "max", "average",
    "anyMatch", "allMatch", "noneMatch", "findFirst", "findAny", "toArray",
)

/**
 * What the stream pipeline view shows, for every step of a trace. Built once; [at] reads a state in O(log n) of the events
 * of one stream.
 *
 * Which stream is shown: the one whose last activity is the latest, an activity being a `Pipe` step of it or the step where it
 * first appears on the heap. So a stream that is only stored shows from the step that makes it, and a second stream takes over from
 * the first when it appears.
 *
 * How the events are read (`Event.Pipe`, rule 4.10 of INTERPRETER_SPEC): every source element makes a trip through the stages. A trip
 * starts at the first stage that gives steps (the `stage` of the stream's first event), goes on while the actions are `PASS` or `MAP`,
 * and ends with `DROP`, `HOLD` or `COLLECT`. A trip that starts later than that one releases a value that `sorted` held. `STOP` is
 * not part of a trip.
 */
internal class StreamPipelineIndex(private val trace: Trace) {
    /** What has happened to the stream after some number of its events. */
    private class Snap(
        val taken: Int,
        val dropped: Map<Int, List<String>>,
        val held: Map<Int, List<String>>,
        val collected: List<String>,
        val stoppedAt: Int?,
    )

    private class Track(val id: HeapId) {
        val steps = ArrayList<Int>()
        val events = ArrayList<Event.Pipe>()
        val inputs = ArrayList<String>()
        val outputs = ArrayList<String?>()
        /** `snaps[i]` is the state after the first `i` events. */
        val snaps = ArrayList<Snap>()
        lateinit var stepsArray: IntArray
    }

    private val tracks = ArrayList<Track>()
    private val byId = HashMap<HeapId, Track>()

    /** For each step, the index in [tracks] of the stream shown, or -1. */
    private val current = IntArray(trace.steps.size)

    init {
        fun trackOf(id: HeapId): Track = byId.getOrPut(id) { Track(id).also { tracks.add(it) } }
        var best = -1
        for (step in trace.steps) {
            for (obj in step.heap.values) {
                if (obj is PipeObj && obj.id !in byId) best = tracks.indexOf(trackOf(obj.id))
            }
            val event = step.event
            if (event is Event.Pipe) {
                val track = trackOf(event.pipe)
                track.steps.add(step.index)
                track.events.add(event)
                track.inputs.add(event.input.show(step.heap))
                track.outputs.add(event.output?.show(step.heap))
                best = tracks.indexOf(track)
            }
            current[step.index] = best
        }
        for (track in tracks) {
            track.stepsArray = track.steps.toIntArray()
            replay(track)
        }
    }

    private fun replay(track: Track) {
        val events = track.events
        // The stage where a source element enters: the first stage that gives steps.
        val entry = events.firstOrNull { it.action != PipeAction.STOP }?.stage ?: -1
        val release = releaseOrder(track, entry)
        val lastHold = HashMap<Int, Int>()
        events.forEachIndexed { i, e -> if (e.action == PipeAction.HOLD) lastHold[e.stage] = i }

        var taken = 0
        var inTrip = false
        var stoppedAt: Int? = null
        var dropped = emptyMap<Int, List<String>>()
        var held = emptyMap<Int, List<String>>()
        var collected = emptyList<String>()
        track.snaps.add(Snap(0, dropped, held, collected, null))
        for ((i, e) in events.withIndex()) {
            val text = track.inputs[i]
            if (e.action == PipeAction.STOP) {
                stoppedAt = e.stage
            } else {
                if (!inTrip) {
                    if (e.stage == entry) taken++ else held = released(held, e.stage, text)
                }
                when (e.action) {
                    PipeAction.DROP -> dropped = dropped + (e.stage to (dropped[e.stage].orEmpty() + text))
                    PipeAction.HOLD -> {
                        var list = held[e.stage].orEmpty() + text
                        // The source is empty: from here the held values wait in the order they will be sent on.
                        if (lastHold[e.stage] == i) list = inReleaseOrder(list, release[e.stage].orEmpty())
                        held = held + (e.stage to list)
                    }
                    PipeAction.COLLECT -> collected = collected + text
                    else -> Unit
                }
                inTrip = e.action == PipeAction.PASS || e.action == PipeAction.MAP
            }
            track.snaps.add(Snap(taken, dropped, held, collected, stoppedAt))
        }
    }

    /** The held stage a value leaves when a trip that is not from the source starts at [stage]: the nearest one before it that holds the value. */
    private fun released(held: Map<Int, List<String>>, stage: Int, text: String): Map<Int, List<String>> {
        val from = held.keys.filter { it < stage && text in held[it].orEmpty() }.maxOrNull() ?: return held
        val list = held[from].orEmpty().toMutableList().also { it.remove(text) }
        return held + (from to list)
    }

    /** For each stage that holds values back, the values in the order the later trips take them out. */
    private fun releaseOrder(track: Track, entry: Int): Map<Int, List<String>> {
        val order = HashMap<Int, MutableList<String>>()
        val held = HashMap<Int, MutableList<String>>()
        var inTrip = false
        for ((i, e) in track.events.withIndex()) {
            if (e.action == PipeAction.STOP) continue
            val text = track.inputs[i]
            if (!inTrip) {
                if (e.stage != entry) {
                    val from = held.keys.filter { it < e.stage && text in held[it].orEmpty() }.maxOrNull()
                    if (from != null) {
                        held[from]!!.remove(text)
                        order.getOrPut(from) { ArrayList() }.add(text)
                    }
                }
            }
            if (e.action == PipeAction.HOLD) held.getOrPut(e.stage) { ArrayList() }.add(text)
            inTrip = e.action == PipeAction.PASS || e.action == PipeAction.MAP
        }
        return order
    }

    /** [held] with the values of [order] first, in that order, then the rest as they came. */
    private fun inReleaseOrder(held: List<String>, order: List<String>): List<String> {
        val rest = held.toMutableList()
        val first = ArrayList<String>()
        for (text in order) if (rest.remove(text)) first.add(text)
        return first + rest
    }

    /** The view at [stepIndex]; null when the run has made no stream by then. */
    fun at(stepIndex: Int): PipelineState? {
        val ti = current[stepIndex]
        if (ti < 0) return null
        val track = tracks[ti]
        val step = trace.steps[stepIndex]
        val obj = step.heap[track.id] as? PipeObj ?: return null
        val seen = lastAtOrBefore(track.stepsArray, stepIndex) + 1
        val snap = track.snaps[seen]
        // Known once the last stage is a terminal operation's name, or an event up to this step has been at the last stage.
        val terminalKnown = obj.stages.lastOrNull() in PIPE_TERMINALS || (0 until seen).any { track.events[it].stage == obj.stages.lastIndex }
        val stages = obj.stages.mapIndexed { i, name ->
            PipeStageView(i, name, terminal = terminalKnown && i == obj.stages.lastIndex, held = snap.held[i].orEmpty(), dropped = snap.dropped[i].orEmpty())
        }
        val here = step.event as? Event.Pipe
        val token = when {
            here != null && here.pipe == track.id -> {
                val kind = when (here.action) {
                    PipeAction.PASS -> TokenKind.PASSED
                    PipeAction.MAP -> TokenKind.MAPPED
                    PipeAction.DROP -> TokenKind.DROPPED
                    PipeAction.HOLD -> TokenKind.HELD
                    PipeAction.COLLECT -> TokenKind.COLLECTED
                    PipeAction.STOP -> null
                }
                if (kind == null) null
                else if (kind == TokenKind.MAPPED) PipeToken(here.stage, kind, track.outputs[seen - 1] ?: track.inputs[seen - 1], from = track.inputs[seen - 1])
                else PipeToken(here.stage, kind, track.inputs[seen - 1])
            }
            // Between two `Pipe` steps a stage's lambda is running on the next element: it waits in that stage.
            terminalKnown && !obj.done && seen < track.events.size && track.events[seen].action != PipeAction.STOP ->
                PipeToken(track.events[seen].stage, TokenKind.CHECKING, track.inputs[seen])
            else -> null
        }
        return PipelineState(
            typeName = obj.typeName,
            stages = stages,
            waiting = obj.source.drop(snap.taken).map { it.show(step.heap) },
            collected = snap.collected,
            token = token,
            started = terminalKnown,
            done = obj.done,
            stoppedBy = snap.stoppedAt?.let { obj.stages.getOrNull(it) },
            // With an empty source there was nothing to move, so there is nothing to explain.
            nothingRan = obj.done && track.events.isEmpty() && obj.source.isNotEmpty(),
        )
    }
}

internal fun buildStreamPipeline(trace: Trace): StreamPipelineIndex = StreamPipelineIndex(trace)

// ---- View ----

private val BOX_SHAPE = RoundedCornerShape(10.dp)
// Wide enough for a chip that names an object (`Book#12`).
private val SOURCE_WIDTH = 88.dp
private val STAGE_WIDTH = 96.dp
private val ARROW_WIDTH = 22.dp
private const val SHOWN_CHIPS = 8
private const val SLIDE_DP = 36

/**
 * The conveyor of VISUALIZERS section 14: the source queue, one box per stage, and the result. The element in flight is a chip: it waits
 * in a stage while that stage's lambda runs, then passes, changes (`map`), drops out of the bottom (`filter`), is held (`sorted`) or is
 * collected. A short-circuit closes the gate and the elements left in the queue stay there. The motion happens between neighbouring steps only.
 */
@Composable
fun StreamPipelineViz(trace: Trace, stepIndex: Int, spec: VizSpec.StreamPipeline, modifier: Modifier = Modifier) {
    val index = remember(trace) { buildStreamPipeline(trace) }
    val state = remember(index, stepIndex) { index.at(stepIndex) }
    val pulse = rememberStepPulse(stepIndex)
    if (state == null) {
        Box(modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.viz_pipe_empty), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val caption = when {
            state.nothingRan -> R.string.viz_pipe_nothing_ran
            !state.started -> R.string.viz_pipe_lazy
            else -> null
        }
        if (caption != null) {
            Text(stringResource(caption), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Conveyor(state, pulse)
        state.stoppedBy?.let { name ->
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer, shape = RoundedCornerShape(6.dp), modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.viz_pipe_stopped, name), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(10.dp))
            }
        }
    }
}

@Composable
private fun Conveyor(state: PipelineState, pulse: State<Float>) {
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    // The columns, left to right: source, the stages, the terminal slot when the stream has none yet, the result.
    val active = columnInView(state)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val viewport = with(density) { maxWidth.toPx() }
        val stride = with(density) { (STAGE_WIDTH + ARROW_WIDTH).toPx() }
        val firstStage = with(density) { (SOURCE_WIDTH + ARROW_WIDTH).toPx() }
        val columnStart = if (active == 0) 0f else firstStage + (active - 1) * stride
        LaunchedEffect(active, state.done, state.typeName) {
            val width = with(density) { (if (active == 0) SOURCE_WIDTH else STAGE_WIDTH).toPx() }
            val target = columnStart + width / 2 - viewport / 2
            scroll.animateScrollTo(target.toInt().coerceIn(0, scroll.maxValue))
        }
        Row(
            Modifier.horizontalScroll(scroll),
            verticalAlignment = Alignment.Top,
        ) {
            SourceBox(state, pulse)
            for (stage in state.stages) {
                Arrow()
                StageBox(stage, state, pulse)
            }
            if (state.stages.none { it.terminal }) {
                Arrow()
                EndSlot()
            }
            Arrow()
            ResultBox(state, pulse)
        }
    }
}

@Composable
private fun Arrow() {
    Box(Modifier.width(ARROW_WIDTH).padding(top = 12.dp), contentAlignment = Alignment.TopCenter) {
        Text("→", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BoxFrame(width: androidx.compose.ui.unit.Dp, lit: Boolean, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .width(width)
            .border(BorderStroke(if (lit) 2.dp else 1.dp, if (lit) colors.primary else colors.outlineVariant), BOX_SHAPE)
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { content() }
}

@Composable
private fun Title(text: String, bold: Boolean = true) {
    Text(
        text,
        style = CodeTextStyle,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun SmallLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun SourceBox(state: PipelineState, pulse: State<Float>) {
    BoxFrame(SOURCE_WIDTH, lit = false) {
        Title(stringResource(R.string.viz_pipe_source))
        if (state.waiting.isEmpty()) SmallLabel(stringResource(R.string.viz_pipe_source_empty))
        ChipList(state.waiting, highlightLast = false, tint = ChipTint.PLAIN, pulse = pulse)
    }
}

@Composable
private fun EndSlot() {
    Surface(color = Color.Transparent, shape = BOX_SHAPE, modifier = Modifier.width(STAGE_WIDTH).border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), BOX_SHAPE)) {
        Column(Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // Longer than the slot is wide, so it wraps; a one-line label lost its end.
            Text(
                stringResource(R.string.viz_pipe_end_missing),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun StageBox(stage: PipeStageView, state: PipelineState, pulse: State<Float>) {
    val token = state.token?.takeIf { it.stage == stage.index }
    BoxFrame(STAGE_WIDTH, lit = token != null) {
        Title(stage.name)
        // The slot of the element: it waits here while the stage's lambda runs, then passes or changes.
        Box(Modifier.heightIn(min = 30.dp), contentAlignment = Alignment.Center) {
            if (token != null && token.kind in IN_THE_BOX) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TokenChip(token, pulse)
                    token.from?.let { SmallLabel(stringResource(R.string.viz_pipe_was, it)) }
                }
            } else if (token != null && token.kind !in SHOWN_IN_A_LIST) {
                SmallLabel(stringResource(tokenCaption(token.kind)))
            }
        }
        if (stage.held.isNotEmpty()) {
            SmallLabel(stringResource(R.string.viz_pipe_held))
            // The last value held sorts the list, so the one just held is not always at the end.
            val justHeld = token?.takeIf { it.kind == TokenKind.HELD }?.let { stage.held.lastIndexOf(it.text) }
            ChipList(stage.held, highlightLast = false, tint = ChipTint.PLAIN, pulse = pulse, highlightIndex = justHeld)
        }
        if (stage.dropped.isNotEmpty()) {
            SmallLabel(stringResource(R.string.viz_pipe_dropped))
            ChipList(stage.dropped, highlightLast = token?.kind == TokenKind.DROPPED, tint = ChipTint.DROPPED, pulse = pulse)
        }
    }
}

@Composable
private fun ResultBox(state: PipelineState, pulse: State<Float>) {
    val token = state.token
    BoxFrame(STAGE_WIDTH, lit = token?.kind == TokenKind.COLLECTED) {
        Title(stringResource(R.string.viz_pipe_result))
        if (token?.kind == TokenKind.COLLECTED) SmallLabel(stringResource(tokenCaption(TokenKind.COLLECTED)))
        if (state.collected.isEmpty()) SmallLabel(stringResource(R.string.viz_pipe_result_empty))
        ChipList(state.collected, highlightLast = token?.kind == TokenKind.COLLECTED, tint = ChipTint.COLLECTED, pulse = pulse)
    }
}

private val IN_THE_BOX = setOf(TokenKind.CHECKING, TokenKind.PASSED, TokenKind.MAPPED)

private enum class ChipTint { PLAIN, DROPPED, COLLECTED }

@Composable
private fun tokenCaption(kind: TokenKind): Int = when (kind) {
    TokenKind.CHECKING -> R.string.viz_pipe_checking
    TokenKind.PASSED -> R.string.viz_pipe_pass
    TokenKind.MAPPED -> R.string.viz_pipe_map
    TokenKind.DROPPED -> R.string.viz_pipe_drop
    TokenKind.HELD -> R.string.viz_pipe_hold
    TokenKind.COLLECTED -> R.string.viz_pipe_collect
}

/** The element in flight, in a stage: it slides in from the left during the step's pulse. */
@Composable
private fun TokenChip(token: PipeToken, pulse: State<Float>) {
    val code = LocalCodeColors.current
    val checking = token.kind == TokenKind.CHECKING
    val fill = if (checking) code.readValue else code.changedValue
    val ink = if (checking) code.onReadValue else code.onChangedValue
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.graphicsLayer {
            translationX = -pulse.value * SLIDE_DP.dp.toPx()
            alpha = 1f - 0.5f * pulse.value
        },
    ) {
        Box(Modifier.widthIn(max = STAGE_WIDTH - 20.dp)) { ChipText(token.text, fill, ink) }
        SmallLabel(stringResource(tokenCaption(token.kind)))
    }
}

/** At most [SHOWN_CHIPS] elements, then how many more there are. The newest handled one can be marked. */
@Composable
private fun ChipList(values: List<String>, highlightLast: Boolean, tint: ChipTint, pulse: State<Float>, highlightIndex: Int? = null) {
    val code = LocalCodeColors.current
    val colors = MaterialTheme.colorScheme
    val marked = highlightIndex ?: if (highlightLast) values.lastIndex else null
    Column(verticalArrangement = Arrangement.spacedBy(3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        values.take(SHOWN_CHIPS).forEachIndexed { i, text ->
            val (fill, ink) = when {
                i == marked -> code.changedValue to code.onChangedValue
                tint == ChipTint.DROPPED -> colors.errorContainer to colors.onErrorContainer
                tint == ChipTint.COLLECTED -> code.correctContainer to code.onCorrectContainer
                else -> colors.surfaceVariant to colors.onSurfaceVariant
            }
            Box(
                Modifier
                    .widthIn(max = STAGE_WIDTH - 20.dp)
                    .graphicsLayer { if (i == marked) alpha = 1f - 0.4f * pulse.value },
            ) { ChipText(text, fill, ink) }
        }
        if (values.size > SHOWN_CHIPS) SmallLabel(stringResource(R.string.viz_pipe_more, values.size - SHOWN_CHIPS))
    }
}

@Composable
private fun ChipText(text: String, fill: Color, ink: Color) {
    Surface(color = fill, contentColor = ink, shape = RoundedCornerShape(6.dp)) {
        Text(text, style = CodeTextStyle, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
    }
}
