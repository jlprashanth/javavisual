package com.javavisual.app.ui.lesson.feedback

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.trace.Diagnostic
import com.javavisual.trace.DiagnosticKind

/**
 * The problems found in a program. Unsupported features are drawn apart from real errors,
 * with a line saying they are not the learner's mistake.
 */
@Composable
fun DiagnosticsList(diagnostics: List<Diagnostic>, modifier: Modifier = Modifier) {
    val unsupported = diagnostics.filter { it.kind == DiagnosticKind.UNSUPPORTED }
    val errors = diagnostics.filter { it.kind != DiagnosticKind.UNSUPPORTED }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (unsupported.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    unsupported.forEach { DiagnosticRow(it, lineColor = MaterialTheme.colorScheme.onSecondaryContainer) }
                    Text(
                        stringResource(R.string.diag_not_your_mistake),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
        errors.forEach { DiagnosticRow(it, lineColor = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun DiagnosticRow(diagnostic: Diagnostic, lineColor: Color) {
    Row(Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.diag_line, diagnostic.span.startLine),
            style = MaterialTheme.typography.labelLarge,
            color = lineColor,
            modifier = Modifier.width(64.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(diagnostic.message, style = MaterialTheme.typography.bodyMedium)
            diagnostic.hint?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
