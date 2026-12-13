package com.javavisual.app.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.trace.LanguageId

/** The name on a language's chip. */
@Composable
fun languageName(language: LanguageId): String = when (language) {
    LanguageId.JAVA -> stringResource(R.string.language_java)
    LanguageId.TYPESCRIPT -> stringResource(R.string.language_typescript)
    else -> language.id
}

/** One chip per language; shown by the screens only when there is more than one. */
@Composable
fun LanguageSwitcher(languages: List<LanguageId>, selected: LanguageId, onSelect: (LanguageId) -> Unit, modifier: Modifier = Modifier) {
    if (languages.size < 2) return
    Row(modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
        for (language in languages) {
            FilterChip(selected = language == selected, onClick = { onSelect(language) }, label = { Text(languageName(language)) })
        }
    }
}
