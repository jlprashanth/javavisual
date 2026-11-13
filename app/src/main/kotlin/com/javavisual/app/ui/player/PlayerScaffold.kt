package com.javavisual.app.ui.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.trace.LimitKind
import com.javavisual.trace.Outcome
import com.javavisual.trace.viz.VizSpec
import java.util.Locale

/** Share of the height the code gets. */
private const val CODE_WEIGHT = 0.38f

/**
 * The one screen layout used wherever code is shown running (VISUALIZERS section 1):
 * code on top, the narration line, the views, and the transport at the bottom.
 *
 * [viz] lists the lesson's visualizers. None exists yet, so the tabs are Variables and Output.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScaffold(
    state: PlayerState,
    viz: List<VizSpec>,
    modifier: Modifier = Modifier,
    onReachedEnd: () -> Unit = {},
) {
    val step = state.step
    val reachedEnd by rememberUpdatedState(onReachedEnd)
    var endSeen by remember(state) { mutableStateOf(false) }
    LaunchedEffect(state, state.atEnd) {
        // Fires the first time the last step is shown.
        if (state.atEnd && !endSeen) {
            endSeen = true
            reachedEnd()
        }
    }
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier.fillMaxSize()) {
        CodePane(
            source = state.trace.source,
            line = step.line,
            span = step.span,
            modifier = Modifier
                .fillMaxWidth()
                .weight(CODE_WEIGHT),
        )
        NarrationBar(step.narration)
        if (state.atEnd) OutcomeBanner(state.trace.outcome, state.trace.steps.size)

        SecondaryTabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.player_tab_variables)) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.player_tab_output)) })
        }
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f - CODE_WEIGHT),
        ) {
            when (tab) {
                0 -> VariablesPanel(state.trace, state.stepIndex, Modifier.fillMaxSize())
                else -> OutputPane(state.trace, state.stepIndex, Modifier.fillMaxSize())
            }
        }
        HorizontalDivider()
        Transport(state, Modifier.padding(bottom = 4.dp))
    }
}

/**
 * Says how a run ended when it did not end normally: it crashed, or it was stopped at a limit.
 * Shown on the last step. [stepCount] is the number of steps the trace holds.
 */
@Composable
private fun OutcomeBanner(outcome: Outcome, stepCount: Int) {
    val title: String
    val detail: String?
    when (outcome) {
        is Outcome.Uncaught -> {
            title = stringResource(R.string.player_crashed)
            detail = outcome.typeName + (outcome.message?.let { ": $it" } ?: "")
        }
        is Outcome.LimitHit -> {
            title = when (outcome.limit) {
                LimitKind.STEPS -> stringResource(R.string.player_limit_steps, countText(stepCount))
                LimitKind.OUTPUT -> stringResource(R.string.player_limit_output)
                LimitKind.HEAP -> stringResource(R.string.player_limit_heap)
                LimitKind.TEXT -> stringResource(R.string.player_limit_text)
            }
            detail = null
        }
        else -> return
    }
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** A count as the banner writes it: `20,000`. */
internal fun countText(count: Int): String = String.format(Locale.US, "%,d", count)
