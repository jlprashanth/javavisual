package com.javavisual.app.ui.settings

import androidx.compose.ui.unit.sp
import com.javavisual.app.FakeSettingDao
import com.javavisual.app.data.db.SettingEntity
import com.javavisual.app.data.repo.AppSettings
import com.javavisual.app.data.repo.SettingsRepository
import com.javavisual.app.data.repo.ThemeSetting
import com.javavisual.app.testScope
import com.javavisual.app.ui.editor.editorTextStyle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Settings screen on an in-memory table: a choice is stored at once and every reader sees it. */
class SettingsViewModelTest {
    private val dao = FakeSettingDao()
    private val repository = SettingsRepository(dao)

    private fun open() = SettingsViewModel(repository, testScope())

    @Test
    fun withoutAChoiceEverySettingIsItsDefault() {
        val state = open().state.value
        assertTrue(state.loaded)
        assertEquals(AppSettings(ThemeSetting.SYSTEM, 14, false, 1f), state.settings)
        assertEquals(listOf(12, 14, 16, 18, 20), state.fontSizes)
        assertEquals(listOf(0.5f, 1f, 2f), state.playSpeeds)
    }

    @Test
    fun aChoiceIsStoredAtOnceAndSeenByEveryReader() = runBlocking {
        val screen = open()
        screen.setTheme(ThemeSetting.DARK)
        assertEquals(ThemeSetting.DARK, screen.state.value.settings.theme)
        screen.setEditorFontSp(18)
        screen.setDotsDefault(true)
        screen.setPlaySpeed(2f)
        val chosen = AppSettings(ThemeSetting.DARK, 18, true, 2f)
        assertEquals(chosen, screen.state.value.settings)
        // What the activity reads to theme the app and to hand the settings down.
        assertEquals(chosen, repository.all.first())
        assertEquals(mapOf("theme" to "dark", "editorFontSp" to "18", "dotsDefault" to "true", "playSpeed" to "2"), dao.rows.value)
        // The next start of the app.
        assertEquals(chosen, SettingsViewModel(SettingsRepository(dao), testScope()).state.value.settings)

        screen.setTheme(ThemeSetting.LIGHT)
        screen.setTheme(ThemeSetting.SYSTEM)
        assertEquals(ThemeSetting.SYSTEM, repository.all.first().theme)
    }

    @Test
    fun aValueThatIsNotOfferedIsNotStored() = runBlocking {
        val screen = open()
        screen.setEditorFontSp(15)
        screen.setPlaySpeed(3f)
        assertEquals(AppSettings(), screen.state.value.settings)
        assertTrue(dao.rows.value.isEmpty())
        assertThrows(IllegalArgumentException::class.java) { runBlocking { repository.setEditorFontSp(40) } }
        // A stored value that is not allowed reads as the default.
        dao.put(SettingEntity(SettingsRepository.EDITOR_FONT_SP, "400"))
        dao.put(SettingEntity(SettingsRepository.THEME, "sepia"))
        assertEquals(AppSettings(), repository.all.first())
    }

    @Test
    fun theEditorsLinesGrowWithItsFont() {
        assertEquals(14.sp, editorTextStyle(14).fontSize)
        assertEquals(20.sp, editorTextStyle(14).lineHeight)
        assertEquals(20.sp, editorTextStyle(20).fontSize)
        assertTrue(editorTextStyle(20).lineHeight.value > 28f && editorTextStyle(20).lineHeight.value < 29f)
    }
}
