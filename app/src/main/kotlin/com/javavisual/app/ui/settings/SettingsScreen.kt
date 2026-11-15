package com.javavisual.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.javavisual.app.R
import com.javavisual.app.data.repo.SettingsRepository
import com.javavisual.app.data.repo.ThemeSetting
import com.javavisual.app.ui.editor.editorTextStyle

/**
 * Settings: the theme, the editor's font size, whether the character grid starts with dots
 * for spaces, and how fast Play steps. Every choice takes effect at once and is kept.
 */
@Composable
fun SettingsScreen(onBack: () -> Unit, viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(end = 12.dp)) {
            TextButton(onClick = onBack) {
                Text(stringResource(R.string.lesson_back))
            }
            Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        }
        HorizontalDivider()
        if (!state.loaded) return@Column
        val settings = state.settings
        Column(
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        ) {
            Setting(stringResource(R.string.settings_theme)) {
                Choices(
                    options = ThemeSetting.entries,
                    chosen = settings.theme,
                    label = { theme ->
                        stringResource(
                            when (theme) {
                                ThemeSetting.SYSTEM -> R.string.settings_theme_system
                                ThemeSetting.LIGHT -> R.string.settings_theme_light
                                ThemeSetting.DARK -> R.string.settings_theme_dark
                            },
                        )
                    },
                    onChoose = viewModel::setTheme,
                )
            }
            Setting(stringResource(R.string.settings_font)) {
                Choices(state.fontSizes, settings.editorFontSp, label = { it.toString() }, onChoose = viewModel::setEditorFontSp)
                // The same text style the editor uses, so the choice is seen before the editor is opened.
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        stringResource(R.string.settings_font_sample),
                        style = editorTextStyle(settings.editorFontSp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(value = settings.dotsDefault, role = Role.Switch, onValueChange = viewModel::setDotsDefault),
            ) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(stringResource(R.string.settings_dots), style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(R.string.settings_dots_text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // The row is the control; the switch only shows the state.
                Switch(checked = settings.dotsDefault, onCheckedChange = null)
            }
            Setting(stringResource(R.string.settings_speed)) {
                Choices(
                    options = state.playSpeeds,
                    chosen = settings.playSpeed,
                    label = { stringResource(R.string.settings_speed_value, SettingsRepository.speedText(it)) },
                    onChoose = viewModel::setPlaySpeed,
                )
            }
        }
    }
}

@Composable
private fun Setting(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        content()
    }
}

/** One of a few values, all in sight: the chosen one is filled. */
@Composable
private fun <T> Choices(options: List<T>, chosen: T, label: @Composable (T) -> String, onChoose: (T) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (option in options) {
            FilterChip(selected = option == chosen, onClick = { onChoose(option) }, label = { Text(label(option)) })
        }
    }
}
