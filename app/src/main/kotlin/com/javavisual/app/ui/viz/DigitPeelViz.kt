package com.javavisual.app.ui.viz

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.javavisual.app.R
import com.javavisual.app.ui.theme.CodeTextStyle
import com.javavisual.app.ui.theme.LocalCodeColors
import com.javavisual.trace.Step
import com.javavisual.trace.Trace
import com.javavisual.trace.Value
import com.javavisual.trace.show
import com.javavisual.trace.viz.VizSpec

// ---- Index ----

/** Which of the three variables of the spec a step wrote. */
internal enum class PeelRole { NUMBER, DIGIT, RESULT }

/** What the view shows at one step. A text is null while the variable has no value. */
internal data class DigitPeelState(
    val number: String?,
    val digit: String?,
    val result: String?,
    /** The variable the step wrote, when it is one of the three. */
    val wrote: PeelRole?,
    /** The step shortened the number: the digit that left its right end, and the place it left from. */
    val dropped: Char?,
    val droppedAt: Int,
)

/**
 * The text of the three variables at every step, and which one each step wrote. Built once per
 * trace; the state at a step is a lookup, and nothing is remembered between steps.
 */
internal class DigitPeelIndex(
    private val numbers: Array<String?>,
    private val digits: Array<String?>,
    private val results: Array<String?>,
    private val wrote: Array<PeelRole?>,
    /** The most characters any of the three has at any step: every row is as wide as that. */
    val width: Int,
) {
    fun at(stepIndex: Int): DigitPeelState {
        val role = wrote[stepIndex]
        val now = numbers[stepIndex]
        val before = if (stepIndex > 0) numbers[stepIndex - 1] else null
        var dropped: Char? = null
        if (role == PeelRole.NUMBER && now != null && before != null && before != now && now == before.dropLast(1).ifEmpty { "0" }) {
            dropped = before.last()
        }
        return DigitPeelState(now, digits[stepIndex], results[stepIndex], role, dropped, (before?.length ?: 1) - 1)
    }
}

/**
 * The value of a variable as the characters to draw, or null when it has none yet. A number is
 * written as it is (a minus sign gets a box of its own); anything else is one box.
 */
private fun textOf(step: Step, name: String?): String? {
    if (name == null) return null
    val value = valueOf(step, name) ?: return null
    if (value == Value.Unset || value == Value.Undefined) return null
    return value.show(step.heap)
}

internal fun buildDigitPeel(trace: Trace, spec: VizSpec.DigitPeel): DigitPeelIndex {
    val size = trace.steps.size
    val numbers = arrayOfNulls<String>(size)
    val digits = arrayOfNulls<String>(size)
    val results = arrayOfNulls<String>(size)
    val wrote = arrayOfNulls<PeelRole>(size)
    var width = 1
    for ((i, step) in trace.steps.withIndex()) {
        numbers[i] = textOf(step, spec.numberVar)
        digits[i] = textOf(step, spec.digitVar)
        results[i] = textOf(step, spec.resultVar)
        width = maxOf(width, numbers[i]?.length ?: 0, digits[i]?.length ?: 0, results[i]?.length ?: 0)
        wrote[i] = when (writtenName(step.event)) {
            null -> null
            spec.numberVar -> PeelRole.NUMBER
            spec.digitVar -> PeelRole.DIGIT
            spec.resultVar -> PeelRole.RESULT
            else -> null
        }
    }
    return DigitPeelIndex(numbers, digits, results, wrote, width)
}

// ---- View ----

private val BOX_WIDTH = 40.dp
private val BOX_HEIGHT = 48.dp
private val BOX_GAP = 6.dp
private val STRIDE = BOX_WIDTH + BOX_GAP
private val ROW_GAP = 22.dp
private val PITCH = BOX_HEIGHT + ROW_GAP
private val LABEL_WIDTH = 64.dp

/**
 * The number as a row of digit boxes (VISUALIZERS section 7). When a step takes the last digit,
 * that digit travels from the end of the number into the slot of the digit variable; when a step
 * shortens the number, the last box drops away; when a step adds to the result, its new last
 * box slides in from the digit's slot. Every move lasts one pulse and happens only between
 * neighbouring steps, so stepping back plays it again.
 */
@Composable
fun DigitPeelViz(trace: Trace, stepIndex: Int, spec: VizSpec.DigitPeel, modifier: Modifier = Modifier) {
    val index = remember(trace, spec) { buildDigitPeel(trace, spec) }
    val state = index.at(stepIndex)
    val pulse = rememberStepPulse(stepIndex)
    val density = LocalDensity.current.density
    val digitVar = spec.digitVar
    val resultVar = spec.resultVar

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .horizontalScroll(rememberScrollState())
            .padding(12.dp),
    ) {
        Text(
            stringResource(R.string.viz_digits_caption),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(Modifier.height(12.dp))
        run {
            Column {
                // The number, with the digit that has just left its right end falling away.
                PeelRow(spec.numberVar, index.width) {
                    val text = state.number
                    if (text == null) {
                        EmptyBox(0)
                    } else {
                        for ((i, c) in text.withIndex()) {
                            val taken = state.wrote == PeelRole.DIGIT && i == text.lastIndex
                            val role = when {
                                state.wrote == PeelRole.NUMBER -> BoxRole.CHANGED
                                taken -> BoxRole.READ
                                else -> BoxRole.PLAIN
                            }
                            DigitBox(c.toString(), i, role, pulse)
                        }
                    }
                    val gone = state.dropped
                    if (gone != null) FallingBox(gone.toString(), state.droppedAt, pulse)
                }
                if (digitVar != null) {
                    Box(Modifier.height(ROW_GAP))
                    // The slot: the digit arrives from the end of the number, one row above.
                    PeelRow(digitVar, index.width) {
                        val text = state.digit
                        if (text == null) {
                            EmptyBox(0)
                        } else {
                            val reach = ((state.number ?: text).length - 1).coerceAtLeast(0)
                            val arriving = if (state.wrote == PeelRole.DIGIT) Travel(reach * STRIDE.value * density, -PITCH.value * density) else null
                            DigitBox(text, 0, if (state.wrote == PeelRole.DIGIT) BoxRole.CHANGED else BoxRole.PLAIN, pulse, arriving)
                        }
                    }
                }
                if (resultVar != null) {
                    Box(Modifier.height(ROW_GAP))
                    PeelRow(resultVar, index.width) {
                        val text = state.result
                        if (text == null) {
                            EmptyBox(0)
                        } else {
                            for ((i, c) in text.withIndex()) {
                                val newest = state.wrote == PeelRole.RESULT && i == text.lastIndex
                                // The new last box comes in from the digit's slot, which is one row up and to the left.
                                val arriving = if (newest && digitVar != null) Travel(-i * STRIDE.value * density, -PITCH.value * density) else null
                                DigitBox(c.toString(), i, if (newest) BoxRole.CHANGED else BoxRole.PLAIN, pulse, arriving, fadeIn = newest && digitVar == null)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A box starts [dx] and [dy] pixels away from its place and moves there during the pulse. */
private class Travel(val dx: Float, val dy: Float)

private enum class BoxRole { PLAIN, CHANGED, READ }

/** One row: the variable's name, then a strip as wide as the longest text it ever holds. */
@Composable
private fun PeelRow(name: String, width: Int, boxes: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            name,
            style = CodeTextStyle,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(LABEL_WIDTH),
        )
        Box(Modifier.width(STRIDE * width).height(BOX_HEIGHT)) { boxes() }
    }
}

@Composable
private fun DigitBox(
    text: String,
    place: Int,
    role: BoxRole,
    pulse: State<Float>,
    arriving: Travel? = null,
    fadeIn: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val code = LocalCodeColors.current
    val fill: Color
    val ink: Color
    when (role) {
        BoxRole.CHANGED -> { fill = code.changedValue; ink = code.onChangedValue }
        BoxRole.READ -> { fill = code.readValue; ink = code.onReadValue }
        BoxRole.PLAIN -> { fill = colors.surfaceVariant; ink = colors.onSurfaceVariant }
    }
    Box(
        Modifier
            .offset(x = STRIDE * place)
            .size(BOX_WIDTH, BOX_HEIGHT)
            .graphicsLayer {
                // The pulse is 1 right after the move and falls to 0: the box starts away from its place.
                if (arriving != null) {
                    translationX = arriving.dx * pulse.value
                    translationY = arriving.dy * pulse.value
                }
                if (fadeIn) alpha = 1f - 0.8f * pulse.value
            }
            .drawBehind {
                val flash = if (role == BoxRole.CHANGED) lerp(fill, code.changedFlash, pulse.value * FLASH_STRENGTH) else fill
                drawRoundRect(flash, cornerRadius = CornerRadius(8.dp.toPx()))
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = CodeTextStyle.copy(fontSize = 22.sp), fontWeight = FontWeight.Bold, color = ink, maxLines = 1)
    }
}

/** The box that has just left the end of the number: it falls and fades out during the pulse. */
@Composable
private fun FallingBox(text: String, place: Int, pulse: State<Float>) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .offset(x = STRIDE * place)
            .size(BOX_WIDTH, BOX_HEIGHT)
            .graphicsLayer {
                alpha = pulse.value
                translationY = (1f - pulse.value) * BOX_HEIGHT.toPx() * 0.6f
            }
            .background(colors.surfaceVariant, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = CodeTextStyle.copy(fontSize = 22.sp), fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant, maxLines = 1)
    }
}

/** A variable with no value yet: an empty outlined box. */
@Composable
private fun EmptyBox(place: Int) {
    Box(
        Modifier
            .offset(x = STRIDE * place)
            .size(BOX_WIDTH, BOX_HEIGHT)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text("?", style = CodeTextStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** How far the flash goes toward the strong color; the text must stay readable all the way. */
private const val FLASH_STRENGTH = 0.35f
