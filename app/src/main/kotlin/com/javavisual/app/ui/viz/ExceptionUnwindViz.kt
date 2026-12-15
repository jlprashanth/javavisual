package com.javavisual.app.ui.viz

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.app.ui.theme.CodeTextStyle
import com.javavisual.app.ui.theme.LocalCodeColors
import com.javavisual.trace.Event
import com.javavisual.trace.FrameState
import com.javavisual.trace.Handler
import com.javavisual.trace.Outcome
import com.javavisual.trace.Trace
import com.javavisual.trace.viz.VizSpec

// ---- Index ----

/** What one `try` of a frame guards: the exception types it catches, and whether a `finally` follows. */
internal data class UnwindBadge(
    val catches: List<String>,
    val hasFinally: Boolean,
    /** The exception has just landed in this badge, or its `finally` has just started. */
    val lit: Boolean,
    /** The exception token sits in this badge (the step is the `Catch`). */
    val holdsToken: Boolean,
)

/** The exception in flight. */
internal data class UnwindToken(val typeName: String, val message: String?)

/** One frame of the unwinding view: the stack card, and what the exception does to it. */
internal data class UnwindCard(
    val card: StackCard,
    val badges: List<UnwindBadge>,
    /** The exception has thrown this frame away (the step is its `Unwind`). */
    val crossedOut: Boolean,
    /** The token is on this card, outside any badge. */
    val token: UnwindToken?,
    /** The line of the `catch` the exception has landed on; null for a card that caught nothing at this step. */
    val caughtLine: Int?,
)

/** What the view shows at one step. */
internal data class UnwindState(
    /** Newest on top, as in the stack view. */
    val cards: List<UnwindCard>,
    /** The frame the exception has just thrown away, still on screen for a moment while it fades. */
    val leaving: UnwindCard?,
    /** The exception being carried at this step, or caught at this step; null when none is in flight. */
    val token: UnwindToken?,
    /** `Uncaught ArithmeticException: / by zero. The program stopped.` on the last step of a run that ended so. Null otherwise. */
    val banner: UnwindBanner?,
)

internal data class UnwindBanner(val typeName: String, val message: String?)

/**
 * The stack with the exception on it. Built once per trace; a state is read from the step and its neighbour
 * before it, as the stack view does, so nothing is remembered between steps.
 */
internal class ExceptionUnwindIndex(private val trace: Trace) {
    private val stack = StackFramesIndex(trace)

    /**
     * For each step, the index of the latest `Throw` or `Catch` at or before it (-1 before the first):
     * if that is a `Throw`, the exception is still in flight.
     */
    private val lastThrowOrCatch: IntArray = IntArray(trace.steps.size).also { last ->
        var latest = -1
        for (step in trace.steps) {
            if (step.event is Event.Throw || step.event is Event.Catch) latest = step.index
            last[step.index] = latest
        }
    }

    fun at(stepIndex: Int): UnwindState {
        val step = trace.steps[stepIndex]
        val before = trace.steps.getOrNull(stepIndex - 1)
        val base = stack.at(stepIndex)
        val event = step.event
        val source = lastThrowOrCatch[stepIndex].takeIf { it >= 0 }?.let { trace.steps[it].event }
        val token = when (source) {
            is Event.Throw -> UnwindToken(source.typeName, source.message)
            // The step that catches shows the token inside the badge; the step after it, nothing is in flight.
            is Event.Catch -> if (event is Event.Catch) UnwindToken(source.typeName, null) else null
            else -> null
        }
        val inFlight = source is Event.Throw
        val top = step.frames.lastOrNull()
        // In flight, the token sits on the frame being thrown away, else on the frame that threw.
        val carrier = if (inFlight) (step.frames.lastOrNull { it.state == FrameState.UNWINDING } ?: top)?.id else null
        val cards = base.cards.map { card ->
            val frame = step.frames.first { it.id == card.frameId }
            val catching = event is Event.Catch && frame === top
            val finishing = event is Event.Finally && frame === top
            // At a `Catch` the handler that matched is already gone from the frame, so it is read from the step before.
            val handlers = if (catching) before?.frames?.firstOrNull { it.id == frame.id }?.handlers ?: frame.handlers else frame.handlers
            val matched = if (catching) matchedHandler(handlers, (event as Event.Catch).typeName) else null
            val lastFinally = if (finishing) handlers.indexOfLast { it.hasFinally } else -1
            val badges = handlers.mapIndexed { i, handler ->
                UnwindBadge(
                    catches = handler.catches,
                    hasFinally = handler.hasFinally,
                    lit = i == matched || i == lastFinally,
                    holdsToken = i == matched,
                )
            }
            UnwindCard(
                card = card,
                badges = badges,
                crossedOut = frame.state == FrameState.UNWINDING,
                token = if (token != null && card.frameId == carrier) token else null,
                caughtLine = if (catching) frame.line else null,
            )
        }
        val leaving = base.leaving?.let { gone ->
            UnwindCard(gone, emptyList(), crossedOut = gone.state == FrameState.UNWINDING, token = null, caughtLine = null)
        }
        val outcome = trace.outcome
        val banner = if (stepIndex == trace.steps.lastIndex && outcome is Outcome.Uncaught) UnwindBanner(outcome.typeName, outcome.message) else null
        return UnwindState(cards, leaving, token, banner)
    }

    /** The handler a `Catch` of [typeName] came from: the innermost one that lists it, else the innermost that catches anything. */
    private fun matchedHandler(handlers: List<Handler>, typeName: String): Int? {
        val listed = handlers.indexOfLast { typeName in it.catches }
        if (listed >= 0) return listed
        return handlers.indexOfLast { it.catches.isNotEmpty() }.takeIf { it >= 0 }
    }
}

internal fun buildExceptionUnwind(trace: Trace): ExceptionUnwindIndex = ExceptionUnwindIndex(trace)

// ---- View ----

private val BADGE_SHAPE = RoundedCornerShape(6.dp)
private const val SLIDE_DP = 36

/**
 * The stack frames with the exception on them (VISUALIZERS section 13). A frame inside a `try` carries a badge
 * of what it catches. A throw puts a token, named by the exception's type, on the top frame; every unwind crosses
 * the top frame out and moves the token down; a matching badge takes the token in and its catch line lights up.
 * An uncaught exception ends in a banner. The motion happens between neighbouring steps only.
 */
@Composable
fun ExceptionUnwindViz(trace: Trace, stepIndex: Int, spec: VizSpec.ExceptionUnwind, modifier: Modifier = Modifier) {
    val index = remember(trace) { buildExceptionUnwind(trace) }
    val state = index.at(stepIndex)
    val pulse = rememberStepPulse(stepIndex)
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.banner?.let { banner ->
            val text = banner.message?.let { stringResource(R.string.viz_unwind_banner, banner.typeName, it.trimEnd('.')) }
                ?: stringResource(R.string.viz_unwind_banner_no_message, banner.typeName)
            Surface(color = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer, shape = BADGE_SHAPE, modifier = Modifier.fillMaxWidth()) {
                Text(text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp))
            }
        }
        // The frame that has just gone takes no room: it lies over the top card and fades out as it rises.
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
                FrameCard(gone.card, pulse, crossedOut = gone.crossedOut)
            }
        }
        for (unwind in state.cards) {
            key(unwind.card.frameId) {
                FrameCard(unwind.card, pulse, crossedOut = unwind.crossedOut) {
                    for (badge in unwind.badges) HandlerBadge(badge, state.token)
                    unwind.caughtLine?.let { line -> ExceptionChip(stringResource(R.string.viz_unwind_caught, line), landed = true) }
                    unwind.token?.let { token -> ExceptionToken(token, pulse.value) }
                }
            }
        }
    }
}

/** `catches ArithmeticException` and `finally` as one badge; the exception sits in it when it has landed. */
@Composable
private fun HandlerBadge(badge: UnwindBadge, token: UnwindToken?) {
    val colors = MaterialTheme.colorScheme
    val parts = buildList {
        if (badge.catches.isNotEmpty()) add(stringResource(R.string.viz_unwind_catches, badge.catches.joinToString(", ")))
        if (badge.hasFinally) add(stringResource(R.string.viz_unwind_finally))
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
            color = if (badge.lit) colors.tertiaryContainer else colors.surface,
            contentColor = if (badge.lit) colors.onTertiaryContainer else colors.onSurfaceVariant,
            shape = BADGE_SHAPE,
            modifier = Modifier.border(1.dp, if (badge.lit) colors.tertiary else colors.outlineVariant, BADGE_SHAPE),
        ) {
            Row(Modifier.padding(horizontal = 8.dp, vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(parts.joinToString(" · "), style = CodeTextStyle, fontWeight = if (badge.lit) FontWeight.Bold else FontWeight.Normal)
            }
        }
        if (badge.holdsToken && token != null) ExceptionChip(stringResource(R.string.viz_unwind_thrown, token.typeName), landed = true)
    }
}

/** The exception on its way: a chip named by the type that drops into place during the pulse. */
@Composable
private fun ExceptionToken(token: UnwindToken, pulse: Float) {
    Box(
        Modifier.graphicsLayer {
            translationY = -pulse * SLIDE_DP.dp.toPx()
            alpha = 1f - 0.6f * pulse
        },
    ) { ExceptionChip(stringResource(R.string.viz_unwind_thrown, token.typeName), landed = false) }
}

@Composable
private fun ExceptionChip(text: String, landed: Boolean) {
    val colors = MaterialTheme.colorScheme
    val code = LocalCodeColors.current
    if (landed) Chip(text, code.readValue, code.onReadValue)
    else Chip(text, colors.error, colors.onError)
}
