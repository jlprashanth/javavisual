package com.javavisual.app.ui.viz

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.app.ui.theme.CodeTextStyle
import com.javavisual.app.ui.theme.LocalCodeColors
import com.javavisual.trace.Event
import com.javavisual.trace.Frame
import com.javavisual.trace.FrameState
import com.javavisual.trace.Step
import com.javavisual.trace.ScopeKind
import com.javavisual.trace.Trace
import com.javavisual.trace.Value
import com.javavisual.trace.show
import com.javavisual.trace.viz.VizSpec

// ---- Index ----

/** One variable of a card: `int n = 5`. */
internal data class StackRow(
    val type: String,
    val name: String,
    val value: String,
    /** The step wrote this variable, or bound it as a parameter. */
    val changed: Boolean,
)

/** One frame of the stack, as a card. */
internal data class StackCard(
    val frameId: Int,
    val name: String,
    /** The line the frame is at; for a waiting frame, the line of the call it waits on. */
    val line: Int,
    val state: FrameState,
    /** Outermost scope first; scopes with no variable are left out. */
    val scopes: List<List<StackRow>>,
    /** The step is this frame's `Return`. */
    val returning: Boolean,
    /** What the frame gives back, as text. Null for a frame that is not returning, or returns nothing. */
    val returns: String?,
    /** The step is this frame's `Call`: the card has just come in. */
    val entering: Boolean,
    /** The value of the call that has just finished, now handed to this frame. */
    val landed: String?,
    /** What each of [scopes] is: a closure's or a lambda's captured variables get a labelled box of their own. */
    val kinds: List<ScopeKind> = emptyList(),
) {
    val waiting: Boolean get() = state == FrameState.WAITING
}

/** What the view shows at one step. */
internal data class StackState(
    /** Newest on top: the executing frame is first. */
    val cards: List<StackCard>,
    /** The card the previous step ended with, now gone: it slides out while the step changes. Null most of the time. */
    val leaving: StackCard?,
    /** The arguments of the call this step made, as text, in order. Empty when the step is not a call. */
    val arguments: List<String>,
)

/** One `Return` of the run. */
internal data class StackReturn(val step: Int, val frame: String, val value: String?)

/**
 * The stack at any step, and what the run did to it. Built once per trace; a state is a lookup
 * of the step and its neighbour before it, so nothing is remembered between steps.
 */
internal class StackFramesIndex(private val trace: Trace) {
    /** The most frames the stack ever holds, `main` included. */
    val maxDepth: Int = trace.steps.maxOf { it.frames.size }

    /** The step of each frame's last `Return`, by frame id. */
    private val returnSteps: Map<Int, Int> = trace.steps.mapNotNull { step -> (step.event as? Event.Return)?.let { it.frameId to step.index } }.toMap()

    /** The value of every `Return`, in the order the frames were popped. */
    val returns: List<StackReturn> = trace.steps.mapNotNull { step ->
        val event = step.event as? Event.Return ?: return@mapNotNull null
        StackReturn(step.index, event.name, event.value?.show(step.heap))
    }

    fun at(stepIndex: Int): StackState {
        val step = trace.steps[stepIndex]
        val before = trace.steps.getOrNull(stepIndex - 1)
        val event = step.event
        val written = writtenName(event)
        val top = step.frames.lastOrNull()
        // The value of a call that has ended lands in the frame that made the call, on the first step without the
        // called frame. A `finally` can keep that frame for some steps after its `Return`, and the same step can
        // already be the next call, so the caller is not always the frame on top.
        val ended = before?.frames?.lastOrNull()?.takeIf { gone -> gone.state != FrameState.UNWINDING && step.frames.none { it.id == gone.id } }
        val handed = ended?.let { returnSteps[it.id] }
            ?.takeIf { it < stepIndex }
            ?.let { (trace.steps[it].event as Event.Return).value?.show(trace.steps[it].heap) }
        val caller = ended?.let { before.frames.getOrNull(before.frames.size - 2)?.id }
        val cards = step.frames.map { frame ->
            val executing = frame === top
            card(
                frame, step,
                written = if (executing) written else null,
                entering = event is Event.Call && event.frameId == frame.id,
                returning = event is Event.Return && event.frameId == frame.id,
                landed = if (frame.id == caller) handed else null,
            )
        }.asReversed()
        val gone = before?.frames?.lastOrNull()
        val leaving = gone?.takeIf { (it.state == FrameState.RETURNING || it.state == FrameState.UNWINDING) && step.frames.none { f -> f.id == it.id } }
            ?.let { card(it, before, written = null, entering = false, returning = true, landed = null) }
        val arguments = (event as? Event.Call)?.args?.map { it.show(step.heap) }.orEmpty()
        return StackState(cards, leaving, arguments)
    }

    private fun card(frame: Frame, step: Step, written: String?, entering: Boolean, returning: Boolean, landed: String?): StackCard {
        val shown = frame.scopes.mapIndexed { level, scope ->
            scope.kind to scope.variables.map { variable ->
                StackRow(
                    type = variable.typeName,
                    name = variable.name,
                    value = variable.value.show(step.heap),
                    changed = variable.name == written || (entering && level == 0),
                )
            }
        }.filter { it.second.isNotEmpty() }
        return StackCard(
            frameId = frame.id,
            name = frame.name,
            line = frame.line,
            state = frame.state,
            scopes = shown.map { it.second },
            kinds = shown.map { it.first },
            returning = returning,
            returns = if (returning) frame.returnValue?.takeIf { it != Value.Unset }?.show(step.heap) else null,
            entering = entering,
            landed = landed,
        )
    }
}

internal fun buildStackFrames(trace: Trace): StackFramesIndex = StackFramesIndex(trace)

/** The name on the box of a scope of captured variables: a TypeScript closure's or a Java lambda's. Null for any other scope. */
internal fun scopeLabel(kind: ScopeKind): Int? = when (kind) {
    ScopeKind.CLOSURE -> R.string.viz_scope_closure
    ScopeKind.LAMBDA -> R.string.viz_scope_captured
    else -> null
}

// ---- View ----

private val CARD_SHAPE = RoundedCornerShape(10.dp)

/** How far the entering card starts above its place, and how far the leaving one rises. */
private const val SLIDE_DP = 36

/**
 * The call stack as cards, the executing frame on top (VISUALIZERS section 8). A call brings a
 * new card in with its parameters filled; a return puts `returns 9` on the card, and on the next
 * step the card slides out and the value is shown on the frame that called. Waiting frames are
 * dimmed and say which line they wait on. The motion happens between neighbouring steps only.
 */
@Composable
fun StackFramesViz(trace: Trace, stepIndex: Int, spec: VizSpec.StackFrames, modifier: Modifier = Modifier) {
    val index = remember(trace) { buildStackFrames(trace) }
    val state = index.at(stepIndex)
    val pulse = rememberStepPulse(stepIndex)
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.cards.isEmpty()) {
            Text(
                stringResource(R.string.viz_stack_done),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // The card that has just gone takes no room: it lies over the top card and fades out as it rises.
        state.leaving?.let { gone ->
            Box(
                Modifier
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        layout(placeable.width, 0) { placeable.placeRelative(0, 0) }
                    }
                    .graphicsLayer {
                        alpha = pulse.value
                        translationY = -(1f - pulse.value) * SLIDE_DP.dp.toPx()
                    },
            ) {
                FrameCard(gone, pulse)
            }
        }
        for (card in state.cards) {
            key(card.frameId) { FrameCard(card, pulse) }
        }
    }
}

/**
 * One frame as a card. [extras] is drawn under the variables (the unwinding view puts its badges and the token
 * there); [crossedOut] draws a cross over the card for a frame the exception has just thrown away.
 */
@Composable
internal fun FrameCard(
    card: StackCard,
    pulse: State<Float>,
    crossedOut: Boolean = false,
    extras: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val code = LocalCodeColors.current
    Surface(
        color = if (card.waiting) colors.surface else colors.surfaceContainerHigh,
        contentColor = colors.onSurface,
        shape = CARD_SHAPE,
        tonalElevation = if (card.waiting) 0.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (card.waiting) colors.outlineVariant else colors.primary, CARD_SHAPE)
            // A waiting frame is dimmed: it is not the one running.
            .alpha(if (card.waiting) 0.65f else 1f)
            .then(if (crossedOut) Modifier.crossedOut(colors.error) else Modifier)
            .graphicsLayer {
                // The new card comes down into its place during the pulse.
                if (card.entering) {
                    translationY = -pulse.value * SLIDE_DP.dp.toPx()
                    alpha = 1f - 0.8f * pulse.value
                }
            },
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(card.name, style = CodeTextStyle, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                    if (card.waiting) stringResource(R.string.viz_stack_waiting, card.line) else stringResource(R.string.viz_stack_line, card.line),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            extras?.invoke(this)
            ScopeBoxes(card.scopes, card.kinds, 0)
            card.landed?.let { value ->
                Chip(stringResource(R.string.viz_stack_landed, value), code.readValue, code.onReadValue)
            }
            if (card.returning) {
                val text = card.returns?.let { stringResource(R.string.viz_stack_returns, it) } ?: stringResource(R.string.viz_stack_returns_nothing)
                Chip(text, code.changedValue, code.onChangedValue)
            }
        }
    }
}

/**
 * The scopes as boxes inside each other, outermost first, as the variables panel shows them. A scope of captured
 * variables is a box of its own with its name on it, and what follows it stands after it, not inside.
 */
@Composable
private fun ScopeBoxes(scopes: List<List<StackRow>>, kinds: List<ScopeKind>, level: Int) {
    if (level >= scopes.size) return
    val label = kinds.getOrNull(level)?.let(::scopeLabel)
    if (label != null) {
        Column(
            Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(stringResource(label), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            for (row in scopes[level]) VariableRow(row)
        }
        ScopeBoxes(scopes, kinds, level + 1)
        return
    }
    val nested = level > 0
    Column(
        Modifier
            .fillMaxWidth()
            .then(
                if (nested) Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp)).padding(6.dp)
                else Modifier,
            ),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (row in scopes[level]) VariableRow(row)
        ScopeBoxes(scopes, kinds, level + 1)
    }
}

@Composable
private fun VariableRow(row: StackRow) {
    val code = LocalCodeColors.current
    Row(Modifier.fillMaxWidth()) {
        Surface(
            color = if (row.changed) code.changedValue else Color.Transparent,
            contentColor = if (row.changed) code.onChangedValue else MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(4.dp),
        ) {
            Text(
                "${row.type} ${row.name} = ${row.value}",
                style = CodeTextStyle,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
    }
}

/** A cross over the whole card: the frame is thrown away. */
private fun Modifier.crossedOut(color: Color): Modifier = drawWithContent {
    drawContent()
    val stroke = 3.dp.toPx()
    drawLine(color, Offset(0f, 0f), Offset(size.width, size.height), stroke)
    drawLine(color, Offset(0f, size.height), Offset(size.width, 0f), stroke)
}

@Composable
internal fun Chip(text: String, fill: Color, ink: Color) {
    Surface(color = fill, contentColor = ink, shape = RoundedCornerShape(6.dp)) {
        Text(text, style = CodeTextStyle, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
    }
}
