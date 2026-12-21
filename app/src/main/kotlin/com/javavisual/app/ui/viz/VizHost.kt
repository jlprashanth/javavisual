package com.javavisual.app.ui.viz

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.trace.Event
import com.javavisual.trace.Loc
import com.javavisual.trace.Step
import com.javavisual.trace.Trace
import com.javavisual.trace.Value
import com.javavisual.trace.viz.VizSpec
import kotlin.math.abs

/**
 * Maps a spec to its visualizer (VISUALIZERS section 1). One that is not built yet shows a
 * placeholder. [dotsDefault] is the setting the character grid's dots switch starts from.
 */
@Composable
fun VizHost(spec: VizSpec, trace: Trace, stepIndex: Int, modifier: Modifier = Modifier, dotsDefault: Boolean = false) {
    when (spec) {
        is VizSpec.IterationTable -> IterationTableViz(trace, stepIndex, spec, modifier)
        is VizSpec.CounterGrid -> CounterGridViz(trace, stepIndex, spec, modifier)
        is VizSpec.CharGrid -> CharGridViz(trace, stepIndex, spec, modifier, dotsDefault)
        is VizSpec.DigitPeel -> DigitPeelViz(trace, stepIndex, spec, modifier)
        is VizSpec.StackFrames -> StackFramesViz(trace, stepIndex, spec, modifier)
        is VizSpec.CallTree -> CallTreeViz(trace, stepIndex, spec, modifier)
        is VizSpec.IndexedBoxes -> IndexedBoxesViz(trace, stepIndex, spec, modifier)
        is VizSpec.HeapGraph -> HeapGraphViz(trace, stepIndex, spec, modifier)
        is VizSpec.HashBuckets -> HashBucketsViz(trace, stepIndex, spec, modifier)
        is VizSpec.ExceptionUnwind -> ExceptionUnwindViz(trace, stepIndex, spec, modifier)
        is VizSpec.StreamPipeline -> StreamPipelineViz(trace, stepIndex, spec, modifier)
        is VizSpec.EventLoop -> EventLoopViz(trace, stepIndex, spec, modifier)
        else -> Box(modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text(
                stringResource(R.string.viz_not_available),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** True when [VizHost] has a real view for the spec, not the placeholder. */
fun hasView(spec: VizSpec): Boolean = when (spec) {
    is VizSpec.IterationTable, is VizSpec.CounterGrid, is VizSpec.CharGrid, is VizSpec.DigitPeel,
    is VizSpec.StackFrames, is VizSpec.CallTree, is VizSpec.IndexedBoxes, is VizSpec.HeapGraph, is VizSpec.HashBuckets, is VizSpec.ExceptionUnwind, is VizSpec.StreamPipeline, is VizSpec.EventLoop -> true
    else -> false
}

/** The tab label of each spec type (VISUALIZERS section 2). */
@StringRes
fun tabLabel(spec: VizSpec): Int = when (spec) {
    is VizSpec.IterationTable -> R.string.viz_tab_table
    is VizSpec.CounterGrid -> R.string.viz_tab_grid
    is VizSpec.CharGrid -> R.string.player_tab_output
    is VizSpec.DigitPeel -> R.string.viz_tab_digits
    is VizSpec.StackFrames -> R.string.viz_tab_stack
    is VizSpec.CallTree -> R.string.viz_tab_calls
    is VizSpec.IndexedBoxes -> R.string.viz_tab_boxes
    is VizSpec.HeapGraph -> R.string.viz_tab_heap
    is VizSpec.HashBuckets -> R.string.viz_tab_buckets
    is VizSpec.ExceptionUnwind -> R.string.viz_tab_unwind
    is VizSpec.StreamPipeline -> R.string.viz_tab_pipeline
    is VizSpec.EventLoop -> R.string.viz_tab_loop
}

// ---- Shared by the visualizers ----

/** Animations between neighbouring steps last this long at most (rule 3). */
internal const val PULSE_MILLIS = 250

/**
 * 1 right after a move to a neighbouring step, falling to 0 within [PULSE_MILLIS].
 * A jump (scrubbing, first, last) gives 0 at once. Read it while drawing, not while composing.
 */
@Composable
internal fun rememberStepPulse(stepIndex: Int): State<Float> {
    val pulse = remember { Animatable(0f) }
    val previous = remember { intArrayOf(stepIndex) }
    LaunchedEffect(stepIndex) {
        val neighbour = abs(stepIndex - previous[0]) == 1
        previous[0] = stepIndex
        if (neighbour) {
            pulse.snapTo(1f)
            pulse.animateTo(0f, tween(PULSE_MILLIS))
        } else {
            pulse.snapTo(0f)
        }
    }
    return pulse.asState()
}

/** The value a name has in the executing frame of [step]: the innermost scope first, then the statics. */
internal fun valueOf(step: Step, name: String): Value? {
    val frame = step.frames.lastOrNull()
    if (frame != null) {
        for (scope in frame.scopes.asReversed()) {
            scope.variables.lastOrNull { it.name == name }?.let { return it.value }
        }
    }
    for (scope in step.statics) {
        scope.variables.lastOrNull { it.name == name }?.let { return it.value }
    }
    return null
}

/** The name of the variable the step wrote, if it wrote one. */
internal fun writtenName(event: Event): String? {
    val loc = when (event) {
        is Event.Declare -> event.loc
        is Event.Assign -> event.loc
        else -> null
    }
    return when (loc) {
        is Loc.Local -> loc.name
        is Loc.Static -> loc.name
        else -> null
    }
}

/** Position of the last element of ascending [sorted] that is at most [value], or -1. */
internal fun lastAtOrBefore(sorted: IntArray, value: Int): Int {
    var low = 0
    var high = sorted.size - 1
    var found = -1
    while (low <= high) {
        val mid = (low + high) ushr 1
        if (sorted[mid] <= value) {
            found = mid
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    return found
}

/**
 * How far a drawn grid is scrolled, in pixels. A grid is drawn by hand so that only the cells in
 * view cost anything, however large the grid is.
 */
@Stable
internal class PanState {
    var x by mutableFloatStateOf(0f)
        private set
    var y by mutableFloatStateOf(0f)
        private set
    private var maxX = 0f
    private var maxY = 0f
    private var viewWidth = 0f
    private var viewHeight = 0f

    /** Tells the size of the whole content and of the window it is seen through. */
    fun fit(contentWidth: Float, contentHeight: Float, viewWidth: Float, viewHeight: Float) {
        this.viewWidth = viewWidth
        this.viewHeight = viewHeight
        maxX = (contentWidth - viewWidth).coerceAtLeast(0f)
        maxY = (contentHeight - viewHeight).coerceAtLeast(0f)
        x = x.coerceIn(0f, maxX)
        y = y.coerceIn(0f, maxY)
    }

    /** A drag by [delta] pixels to the right. Gives back how much of it was used. */
    fun dragX(delta: Float): Float {
        val old = x
        x = (old - delta).coerceIn(0f, maxX)
        return old - x
    }

    /** A drag by [delta] pixels downward. Gives back how much of it was used. */
    fun dragY(delta: Float): Float {
        val old = y
        y = (old - delta).coerceIn(0f, maxY)
        return old - y
    }

    /** Scrolls as little as possible so that the given part of the content is in view. */
    fun reveal(part: Rect) {
        x = revealed(x, part.left, part.right, viewWidth, maxX)
        y = revealed(y, part.top, part.bottom, viewHeight, maxY)
    }

    private fun revealed(at: Float, from: Float, to: Float, view: Float, max: Float): Float = when {
        view <= 0f -> at
        from < at -> from
        // Something longer than the window shows its start.
        to > at + view -> minOf(from, to - view)
        else -> at
    }.coerceIn(0f, max)
}

/**
 * A canvas the learner can drag in both directions. [onDraw] draws in content coordinates and
 * gets the part that is in view, so it can leave out everything else. Whenever [focusKey]
 * changes the canvas scrolls to show [focus].
 */
@Composable
internal fun PanCanvas(
    contentWidth: Float,
    contentHeight: Float,
    focus: Rect?,
    focusKey: Any?,
    modifier: Modifier = Modifier,
    /** A tap, in content coordinates. Null: taps are not listened for. */
    onTap: ((Offset) -> Unit)? = null,
    onDraw: DrawScope.(visible: Rect) -> Unit,
) {
    val pan = remember { PanState() }
    val tapped by rememberUpdatedState(onTap)
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(contentWidth, contentHeight, viewport, focusKey) {
        pan.fit(contentWidth, contentHeight, viewport.width.toFloat(), viewport.height.toFloat())
        if (focus != null) pan.reveal(focus)
    }
    val horizontal = rememberScrollableState { pan.dragX(it) }
    val vertical = rememberScrollableState { pan.dragY(it) }
    Canvas(
        modifier
            .onSizeChanged { viewport = it }
            .clipToBounds()
            .then(
                if (onTap == null) Modifier
                else Modifier.pointerInput(pan) { detectTapGestures { at -> tapped?.invoke(Offset(at.x + pan.x, at.y + pan.y)) } },
            )
            .scrollable(horizontal, Orientation.Horizontal)
            .scrollable(vertical, Orientation.Vertical),
    ) {
        val x = pan.x
        val y = pan.y
        translate(-x, -y) { onDraw(Rect(x, y, x + size.width, y + size.height)) }
    }
}

/** Measured text, kept so that drawing a grid does not measure the same few strings again and again. */
internal class GlyphCache(private val measurer: TextMeasurer, private val style: TextStyle) {
    private val layouts = HashMap<String, TextLayoutResult>()

    operator fun get(text: String): TextLayoutResult {
        layouts[text]?.let { return it }
        if (layouts.size >= MAX_ENTRIES) layouts.clear()
        return measurer.measure(text, style, softWrap = false, maxLines = 1).also { layouts[text] = it }
    }

    private companion object {
        const val MAX_ENTRIES = 400
    }
}
