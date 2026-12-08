package com.javavisual.app.ui.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.javavisual.app.R
import com.javavisual.app.ui.theme.CodeTextStyle
import com.javavisual.trace.SnippetKey

private val KEY_HEIGHT = 46.dp
private val KEY_MIN_WIDTH = 40.dp
private val SymbolStyle = CodeTextStyle.copy(fontSize = 18.sp)

/**
 * The keys a phone keyboard hides: Tab, the language's snippet keys (for Java `println` and
 * `print`), its symbols, cursor left and right, undo and redo, in one row that scrolls
 * sideways. It sits directly above the keyboard.
 *
 * A key does not take the focus, so the keyboard stays open and the cursor stays in the code.
 */
@Composable
fun SymbolRow(state: EditorState, keys: List<String>, modifier: Modifier = Modifier, snippets: List<SnippetKey> = emptyList()) {
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp)) {
            Key(stringResource(R.string.editor_key_tab), MaterialTheme.typography.labelLarge, onClick = state::tab)
            for (snippet in snippets) {
                Key(
                    snippet.label,
                    MaterialTheme.typography.labelLarge,
                    description = stringResource(R.string.editor_snippet, snippet.text),
                    onClick = { state.insertSnippet(snippet.text, snippet.cursor) },
                )
            }
            for (key in keys) {
                Key(key, SymbolStyle, onClick = { state.insert(key) })
            }
            Key(
                stringResource(R.string.editor_key_left),
                SymbolStyle,
                description = stringResource(R.string.editor_cursor_left),
                onClick = { state.moveCursor(-1) },
            )
            Key(
                stringResource(R.string.editor_key_right),
                SymbolStyle,
                description = stringResource(R.string.editor_cursor_right),
                onClick = { state.moveCursor(1) },
            )
            Key(stringResource(R.string.editor_undo), MaterialTheme.typography.labelLarge, enabled = state.canUndo, onClick = state::undo)
            Key(stringResource(R.string.editor_redo), MaterialTheme.typography.labelLarge, enabled = state.canRedo, onClick = state::redo)
        }
    }
}

@Composable
private fun Key(
    label: String,
    style: TextStyle,
    enabled: Boolean = true,
    description: String? = null,
    onClick: () -> Unit,
) {
    val ink = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = KEY_MIN_WIDTH, minHeight = KEY_HEIGHT)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = style, color = if (enabled) ink else ink.copy(alpha = 0.38f))
    }
}
