package com.javavisual.app.ui.lab

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.app.ui.theme.CodeTextStyle

/**
 * The saved snippets, the one changed last first. A tap opens a snippet in the editor.
 * Deleting asks first: the code cannot be brought back.
 */
@Composable
fun SnippetList(
    snippets: List<SnippetRow>,
    onOpen: (id: Long) -> Unit,
    onNew: () -> Unit,
    onDelete: (id: Long) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var asking by remember { mutableStateOf<SnippetRow?>(null) }

    Column(modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            TextButton(onClick = onClose) {
                Text(stringResource(R.string.lab_back_to_editor))
            }
            Box(Modifier.weight(1f))
            Button(onClick = onNew) {
                Text(stringResource(R.string.lab_snippet_new))
            }
        }
        HorizontalDivider()
        if (snippets.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.lab_snippets_empty), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(snippets, key = { it.id }) { snippet ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpen(snippet.id) }
                            .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    snippet.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (snippet.open) FontWeight.Bold else FontWeight.Normal,
                                )
                                if (snippet.open) {
                                    Text(
                                        stringResource(R.string.lab_snippet_open),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            if (snippet.preview.isNotEmpty()) {
                                Text(
                                    snippet.preview,
                                    style = CodeTextStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        TextButton(onClick = { asking = snippet }) {
                            Text(stringResource(R.string.lab_snippet_delete))
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    asking?.let { snippet ->
        AlertDialog(
            onDismissRequest = { asking = null },
            title = { Text(stringResource(R.string.lab_snippet_delete_ask, snippet.title)) },
            text = { Text(stringResource(R.string.lab_snippet_delete_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        asking = null
                        onDelete(snippet.id)
                    },
                ) {
                    Text(stringResource(R.string.lab_snippet_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { asking = null }) {
                    Text(stringResource(R.string.lab_snippet_cancel))
                }
            },
        )
    }
}
