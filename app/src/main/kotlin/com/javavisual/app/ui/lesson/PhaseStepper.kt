package com.javavisual.app.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.lesson.model.Phase

/**
 * The phases of a lesson in order: Watch, Predict, Trace, Fix, Write. A phase that is not open
 * yet is greyed and does nothing when tapped; a finished one shows a check. There is no way
 * to skip ahead.
 */
@Composable
fun PhaseStepper(phases: List<PhaseTab>, shown: Phase, onSelect: (Phase) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        for ((index, tab) in phases.withIndex()) {
            PhaseCell(index + 1, tab, selected = tab.phase == shown, onSelect = { onSelect(tab.phase) }, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun PhaseCell(number: Int, tab: PhaseTab, selected: Boolean, onSelect: () -> Unit, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val label = stringResource(phaseLabel(tab.phase))
    val state = stringResource(
        when {
            tab.complete -> R.string.lesson_phase_complete
            tab.enabled -> R.string.lesson_phase_open
            else -> R.string.lesson_phase_closed
        },
    )
    val content = when {
        selected -> scheme.primary
        tab.enabled -> scheme.onSurface
        else -> scheme.onSurface.copy(alpha = 0.38f)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .then(if (tab.enabled) Modifier.clickable(role = Role.Tab, onClick = onSelect) else Modifier)
            .semantics { contentDescription = "$label, $state" }
            .padding(vertical = 8.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(26.dp)
                .background(if (selected) scheme.primary else Color.Transparent, CircleShape)
                .border(1.5.dp, content, CircleShape),
        ) {
            Text(
                if (tab.complete) stringResource(R.string.lesson_phase_check) else number.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) scheme.onPrimary else content,
            )
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = content,
            maxLines = 1,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

internal fun phaseLabel(phase: Phase): Int = when (phase) {
    Phase.WARMUP -> R.string.phase_warmup
    Phase.WATCH -> R.string.phase_watch
    Phase.PREDICT -> R.string.phase_predict
    Phase.TRACE -> R.string.phase_trace
    Phase.FIX -> R.string.phase_fix
    Phase.WRITE -> R.string.phase_write
    Phase.DONE -> R.string.phase_done
}
