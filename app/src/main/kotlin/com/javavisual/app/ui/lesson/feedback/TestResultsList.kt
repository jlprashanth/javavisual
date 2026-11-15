package com.javavisual.app.ui.lesson.feedback

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.app.ui.lesson.TestRow
import com.javavisual.app.ui.theme.CodeTextStyle

/**
 * The tests of a run, each with a mark for passed or failed. A test goes by its input
 * (`n = 3`). An edge test goes by its label alone; once it has failed, its input is shown too.
 */
@Composable
fun TestResultsList(tests: List<TestRow>, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (test in tests) TestLine(test)
    }
}

@Composable
private fun TestLine(test: TestRow) {
    val scheme = MaterialTheme.colorScheme
    val state = stringResource(if (test.passed) R.string.tests_passed else R.string.tests_failed)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(if (test.passed) R.string.tests_mark_passed else R.string.tests_mark_failed),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (test.passed) scheme.primary else scheme.error,
            modifier = Modifier.width(28.dp).clearAndSetSemantics { contentDescription = state },
        )
        val label = test.label
        val input = test.input
        when {
            // An edge test that has not failed: its label, in the app's own font.
            input == null -> Text(label.orEmpty(), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            label == null -> Text(input, style = CodeTextStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            else -> Text(
                stringResource(R.string.tests_edge_with_input, label, input),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
