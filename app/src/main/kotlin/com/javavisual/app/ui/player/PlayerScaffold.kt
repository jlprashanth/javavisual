package com.javavisual.app.ui.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryScrollableTabRow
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
import com.javavisual.app.ui.settings.LocalAppSettings
import com.javavisual.app.ui.viz.VizHost
import com.javavisual.app.ui.viz.hasView
import com.javavisual.app.ui.viz.tabLabel
import com.javavisual.trace.LimitKind
import com.javavisual.trace.Outcome
import com.javavisual.trace.viz.VizSpec
import java.util.Locale

/** Share of the height the code gets. */
private const val CODE_WEIGHT = 0.38f

/** More tabs than this do not fit side by side; the row scrolls instead. */
private const val MAX_FIXED_TABS = 4

/** One tab of the player. */
internal sealed interface PlayerTab {
    data object Variables : PlayerTab

    data class Viz(val spec: VizSpec) : PlayerTab

    /** The plain console, shown as Output when no character grid is listed. */
    data object Console : PlayerTab
}

/**
 * Variables first, then one tab per spec in the order given. Output is always there: it is the
 * character grid when one is listed, otherwise the plain console at the end.
 */
internal fun playerTabs(viz: List<VizSpec>): List<PlayerTab> {
    val tabs = ArrayList<PlayerTab>()
    tabs.add(PlayerTab.Variables)
    for (spec in viz) tabs.add(PlayerTab.Viz(spec))
    if (viz.none { it is VizSpec.CharGrid }) tabs.add(PlayerTab.Console)
    return tabs
}

/** The tab shown first: the first visualizer that is built, or Variables when there is none. */
internal fun initialTab(tabs: List<PlayerTab>): Int =
    tabs.indexOfFirst { it is PlayerTab.Viz && hasView(it.spec) }.coerceAtLeast(0)

/** A lesson's note, with the step it belongs to already found in the trace. */
data class ResolvedNote(val stepIndex: Int, val text: String)

/**
 * The one screen layout used wherever code is shown running (VISUALIZERS section 1):
 * code on top, the narration line, the views, and the transport at the bottom.
 *
 * [viz] lists the visualizers to offer: a lesson's own, or the ones picked for the trace.
 * A note of [notes] is shown as a card while its step is the current one, and automatic
 * playing pauses there. With [hideSource] one card takes the place of the code and the
 * narration; the views, the variables, the output and the transport work as always.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScaffold(
    state: PlayerState,
    viz: List<VizSpec>,
    modifier: Modifier = Modifier,
    notes: List<ResolvedNote> = emptyList(),
    hideSource: Boolean = false,
    onReachedEnd: () -> Unit = {},
) {
    val step = state.step
    val settings = LocalAppSettings.current
    val reachedEnd by rememberUpdatedState(onReachedEnd)
    var endSeen by remember(state) { mutableStateOf(false) }
    LaunchedEffect(state, state.atEnd) {
        // Fires the first time the last step is shown.
        if (state.atEnd && !endSeen) {
            endSeen = true
            reachedEnd()
        }
    }
    val note = remember(notes, state.stepIndex) { noteAt(notes, state.stepIndex) }
    LaunchedEffect(state, state.stepIndex) {
        // Arriving at a note stops the playing. Play pressed on the note itself goes on.
        if (note != null) state.playing = false
    }
    val tabs = remember(viz) { playerTabs(viz) }
    var selected by rememberSaveable(state) { mutableIntStateOf(initialTab(tabs)) }
    val tab = selected.coerceIn(0, tabs.lastIndex)

    Column(modifier.fillMaxSize()) {
        if (hideSource) {
            SourceHiddenCard()
        } else {
            CodePane(
                source = state.trace.source,
                line = step.line,
                span = step.span,
                tokens = state.tokens,
                editableLines = state.editableLines,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(CODE_WEIGHT),
            )
            NarrationBar(step.narration)
        }
        if (state.atEnd) OutcomeBanner(state.trace.outcome, state.trace.steps.size)
        if (note != null) NoteCard(note)

        val tabRow: @Composable () -> Unit = {
            for ((i, entry) in tabs.withIndex()) {
                val label = when (entry) {
                    PlayerTab.Variables -> R.string.player_tab_variables
                    is PlayerTab.Viz -> tabLabel(entry.spec)
                    PlayerTab.Console -> R.string.player_tab_output
                }
                Tab(selected = tab == i, onClick = { selected = i }, text = { Text(stringResource(label), maxLines = 1) })
            }
        }
        if (tabs.size > MAX_FIXED_TABS) {
            SecondaryScrollableTabRow(selectedTabIndex = tab, edgePadding = 0.dp, tabs = tabRow)
        } else {
            SecondaryTabRow(selectedTabIndex = tab, tabs = tabRow)
        }
        Box(
            Modifier
                .fillMaxWidth()
                // Without the code the views have its room too.
                .weight(if (hideSource) 1f else 1f - CODE_WEIGHT),
        ) {
            when (val entry = tabs[tab]) {
                PlayerTab.Variables -> VariablesPanel(state.trace, state.stepIndex, Modifier.fillMaxSize())
                is PlayerTab.Viz -> VizHost(entry.spec, state.trace, state.stepIndex, Modifier.fillMaxSize(), dotsDefault = settings.dotsDefault)
                PlayerTab.Console -> OutputPane(state.trace, state.stepIndex, Modifier.fillMaxSize())
            }
        }
        HorizontalDivider()
        Transport(state, Modifier.padding(bottom = 4.dp), playSpeed = settings.playSpeed)
    }
}

/** The texts of the notes that belong to step [stepIndex], one per line. Null when there is none. */
internal fun noteAt(notes: List<ResolvedNote>, stepIndex: Int): String? =
    notes.filter { it.stepIndex == stepIndex }.takeIf { it.isNotEmpty() }?.joinToString("\n") { it.text }

/** Stands where the code and the narration would be: hint 3 shows a correct run without its source. */
@Composable
private fun SourceHiddenCard() {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Text(
            stringResource(R.string.player_source_hidden),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
        )
    }
}

/** What the lesson says about the current step. */
@Composable
private fun NoteCard(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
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
