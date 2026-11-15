package com.javavisual.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.javavisual.app.JavaVisualApp
import com.javavisual.app.data.repo.AppSettings
import com.javavisual.app.data.repo.SettingsRepository
import com.javavisual.app.data.repo.ThemeSetting
import com.javavisual.app.ui.screenScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SettingsUiState(
    /** False until the stored settings have been read. */
    val loaded: Boolean = false,
    val settings: AppSettings = AppSettings(),
    /** What the learner can choose from. */
    val fontSizes: List<Int> = SettingsRepository.EDITOR_FONT_SIZES,
    val playSpeeds: List<Float> = SettingsRepository.PLAY_SPEEDS,
)

/** The Settings screen: theme, editor font size, dots by default, play speed. A choice is stored at once. */
class SettingsViewModel(
    private val settings: SettingsRepository,
    scope: CoroutineScope = screenScope(),
) : ViewModel(scope) {
    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            settings.all.collect { stored -> _state.value = SettingsUiState(loaded = true, settings = stored) }
        }
    }

    fun setTheme(theme: ThemeSetting) = store { settings.setTheme(theme) }

    fun setEditorFontSp(sp: Int) {
        if (sp in SettingsRepository.EDITOR_FONT_SIZES) store { settings.setEditorFontSp(sp) }
    }

    fun setDotsDefault(dots: Boolean) = store { settings.setDotsDefault(dots) }

    fun setPlaySpeed(stepsPerSecond: Float) {
        if (stepsPerSecond in SettingsRepository.PLAY_SPEEDS) store { settings.setPlaySpeed(stepsPerSecond) }
    }

    private fun store(write: suspend () -> Unit) {
        viewModelScope.launch { write() }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as JavaVisualApp).container
                SettingsViewModel(container.settings)
            }
        }
    }
}
