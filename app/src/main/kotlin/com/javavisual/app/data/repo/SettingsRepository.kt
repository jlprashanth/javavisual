package com.javavisual.app.data.repo

import com.javavisual.app.data.db.AppDatabase
import com.javavisual.app.data.db.SettingDao
import com.javavisual.app.data.db.SettingEntity
import com.javavisual.trace.LanguageId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

enum class ThemeSetting(val stored: String) { SYSTEM("system"), LIGHT("light"), DARK("dark") }

/** What the learner has chosen on the Settings screen. Without a choice every value is its default. */
data class AppSettings(
    val theme: ThemeSetting = ThemeSetting.SYSTEM,
    val editorFontSp: Int = SettingsRepository.DEFAULT_EDITOR_FONT_SP,
    /** The character grid starts with spaces shown as dots. */
    val dotsDefault: Boolean = false,
    /** Steps per second of the player's Play button. */
    val playSpeed: Float = SettingsRepository.DEFAULT_PLAY_SPEED,
)

/** The settings of ARCHITECTURE section 8. A key without a row, or with a value that is not allowed, reads as its default. */
class SettingsRepository internal constructor(private val settings: SettingDao) {
    constructor(db: AppDatabase) : this(db.settingDao())

    val theme: Flow<ThemeSetting> =
        settings.watch(THEME).map { stored -> ThemeSetting.entries.firstOrNull { it.stored == stored } ?: ThemeSetting.SYSTEM }

    val editorFontSp: Flow<Int> =
        settings.watch(EDITOR_FONT_SP).map { stored -> stored?.toIntOrNull()?.takeIf { it in EDITOR_FONT_SIZES } ?: DEFAULT_EDITOR_FONT_SP }

    val dotsDefault: Flow<Boolean> = settings.watch(DOTS_DEFAULT).map { it == "true" }

    /** Steps per second: 0.5, 1 or 2. */
    val playSpeed: Flow<Float> =
        settings.watch(PLAY_SPEED).map { stored -> PLAY_SPEEDS.firstOrNull { speedText(it) == stored } ?: DEFAULT_PLAY_SPEED }

    val lastLanguage: Flow<LanguageId> = settings.watch(LAST_LANGUAGE).map { LanguageId(it ?: LanguageId.JAVA.id) }

    /** The settings the screens read, together. */
    val all: Flow<AppSettings> = combine(theme, editorFontSp, dotsDefault, playSpeed, ::AppSettings)

    suspend fun setTheme(theme: ThemeSetting) = put(THEME, theme.stored)

    suspend fun setEditorFontSp(sp: Int) {
        require(sp in EDITOR_FONT_SIZES) { "the editor font is one of $EDITOR_FONT_SIZES" }
        put(EDITOR_FONT_SP, sp.toString())
    }

    suspend fun setDotsDefault(dots: Boolean) = put(DOTS_DEFAULT, dots.toString())

    suspend fun setPlaySpeed(stepsPerSecond: Float) {
        require(stepsPerSecond in PLAY_SPEEDS) { "play speed is 0.5, 1 or 2" }
        put(PLAY_SPEED, speedText(stepsPerSecond))
    }

    suspend fun setLastLanguage(language: LanguageId) = put(LAST_LANGUAGE, language.id)

    private suspend fun put(key: String, value: String) = settings.put(SettingEntity(key, value))

    companion object {
        const val THEME = "theme"
        const val EDITOR_FONT_SP = "editorFontSp"
        const val DOTS_DEFAULT = "dotsDefault"
        const val PLAY_SPEED = "playSpeed"
        const val LAST_LANGUAGE = "lastLanguage"

        const val DEFAULT_EDITOR_FONT_SP = 14
        val EDITOR_FONT_SIZES = listOf(12, 14, 16, 18, 20)
        const val DEFAULT_PLAY_SPEED = 1f
        val PLAY_SPEEDS = listOf(0.5f, 1f, 2f)

        /** `0.5`, `1`, `2`: the stored form. */
        internal fun speedText(speed: Float): String = if (speed == speed.toInt().toFloat()) speed.toInt().toString() else speed.toString()
    }
}
