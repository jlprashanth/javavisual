package com.javavisual.app.ui.player

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** Holding back or forward repeats at 8 steps per second. */
private const val REPEAT_MILLIS = 125L
private const val HOLD_MILLIS = 400L

/**
 * First, back, play or pause, forward, last, a scrubber and the `current / total` counter.
 * [playSpeed] is in steps per second.
 */
@Composable
fun Transport(state: PlayerState, modifier: Modifier = Modifier, playSpeed: Float = 1f) {
    LaunchedEffect(state, state.playing, playSpeed) {
        while (state.playing) {
            delay((1000 / playSpeed).toLong())
            if (state.playing) state.forward()
        }
    }

    Column(modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Slider(
                value = state.stepIndex.toFloat(),
                onValueChange = {
                    state.playing = false
                    state.seek(it.roundToInt())
                },
                valueRange = 0f..state.lastIndex.coerceAtLeast(1).toFloat(),
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(R.string.player_counter, state.stepIndex + 1, state.trace.steps.size),
                style = MaterialTheme.typography.labelLarge,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(start = 12.dp, end = 4.dp),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            StepButton("|<", stringResource(R.string.player_first), enabled = !state.atStart) { state.manual { first() } }
            StepButton("<", stringResource(R.string.player_back), enabled = !state.atStart, repeats = true) { state.manual { back() } }
            FilledTonalButton(
                onClick = { state.playing = !state.playing },
                enabled = !state.atEnd,
                contentPadding = BUTTON_PADDING,
                modifier = Modifier.widthIn(min = 76.dp),
            ) {
                Text(stringResource(if (state.playing) R.string.player_pause else R.string.player_play))
            }
            StepButton(">", stringResource(R.string.player_forward), enabled = !state.atEnd, repeats = true) { state.manual { forward() } }
            StepButton(">|", stringResource(R.string.player_last), enabled = !state.atEnd) { state.manual { last() } }
        }
    }
}

private val BUTTON_PADDING = PaddingValues(horizontal = 12.dp, vertical = 8.dp)

/** A step taken by hand stops automatic playing. */
private inline fun PlayerState.manual(move: PlayerState.() -> Unit) {
    playing = false
    move()
}

@Composable
private fun StepButton(label: String, description: String, enabled: Boolean, repeats: Boolean = false, onStep: () -> Unit) {
    val step by rememberUpdatedState(onStep)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // True when the press in progress has already stepped by repeating; its release must not step again.
    var repeated by remember { mutableStateOf(false) }

    if (repeats) {
        LaunchedEffect(pressed, enabled) {
            if (!pressed) {
                // Runs after the release was handled; also covers a hold that ended on a disabled button.
                repeated = false
            } else if (enabled) {
                delay(HOLD_MILLIS)
                while (true) {
                    repeated = true
                    step()
                    delay(REPEAT_MILLIS)
                }
            }
        }
    }

    FilledTonalButton(
        onClick = {
            if (!repeated) step()
            repeated = false
        },
        enabled = enabled,
        interactionSource = interaction,
        contentPadding = BUTTON_PADDING,
        modifier = Modifier
            .widthIn(min = 56.dp)
            .semantics { contentDescription = description },
    ) {
        Text(label, fontFamily = FontFamily.Monospace)
    }
}
