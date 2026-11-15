package com.javavisual.app.ui.settings

import androidx.compose.runtime.staticCompositionLocalOf
import com.javavisual.app.data.repo.AppSettings

/**
 * The learner's settings, for every screen under `MainActivity`. The editor reads its font
 * size here, the player its play speed, and whoever shows a character grid the state its dots
 * switch starts in. A preview or a test without a provider gets the defaults.
 */
val LocalAppSettings = staticCompositionLocalOf { AppSettings() }
