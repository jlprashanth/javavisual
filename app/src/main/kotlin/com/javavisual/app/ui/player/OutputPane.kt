package com.javavisual.app.ui.player

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.app.ui.theme.CodeTextStyle
import com.javavisual.app.ui.theme.LocalCodeColors
import com.javavisual.trace.Event
import com.javavisual.trace.Step
import com.javavisual.trace.Trace

/**
 * A plain console: everything printed up to the current step. What the current step itself
 * printed is drawn in the "changed" color. Drawn only from `(trace, stepIndex)`.
 */
@Composable
fun OutputPane(trace: Trace, stepIndex: Int, modifier: Modifier = Modifier) {
    val step = trace.steps[stepIndex]
    val soFar = trace.stdout.substring(0, step.outLen.coerceIn(0, trace.stdout.length))
    val vertical = rememberScrollState()
    // New output appears at the bottom; keep it in view.
    LaunchedEffect(step.outLen) { vertical.scrollTo(vertical.maxValue) }

    Box(
        modifier
            .fillMaxSize()
            .verticalScroll(vertical)
            .horizontalScroll(rememberScrollState())
            .padding(12.dp),
    ) {
        if (soFar.isEmpty()) {
            Text(stringResource(R.string.player_no_output), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            val fresh = SpanStyle(
                background = LocalCodeColors.current.changedValue,
                color = LocalCodeColors.current.onChangedValue,
                fontWeight = FontWeight.Bold,
            )
            val from = soFar.length - printedBy(step)
            val text = AnnotatedString.Builder(soFar).apply { if (from < soFar.length) addStyle(fresh, from, soFar.length) }.toAnnotatedString()
            Text(text, style = CodeTextStyle, color = MaterialTheme.colorScheme.onSurface, softWrap = false)
        }
    }
}

/** How many of the last characters of the output this step printed. */
internal fun printedBy(step: Step): Int = ((step.event as? Event.Print)?.text?.length ?: 0).coerceAtMost(step.outLen)
