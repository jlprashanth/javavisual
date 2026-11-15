package com.javavisual.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.javavisual.app.data.repo.AppSettings
import com.javavisual.app.data.repo.ThemeSetting
import com.javavisual.app.ui.nav.AppNavHost
import com.javavisual.app.ui.settings.LocalAppSettings
import com.javavisual.app.ui.theme.JavaVisualTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // The app draws behind the system bars and handles the keyboard inset itself.
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val stored = (application as JavaVisualApp).container.settings.all
        setContent {
            // Nothing is drawn until the settings are read, so the app never starts in the wrong theme.
            val settings by stored.collectAsStateWithLifecycle(initialValue = null as AppSettings?)
            val current = settings ?: return@setContent
            val dark = when (current.theme) {
                ThemeSetting.SYSTEM -> isSystemInDarkTheme()
                ThemeSetting.LIGHT -> false
                ThemeSetting.DARK -> true
            }
            // The icons of the system bars must be readable on the theme the learner chose,
            // which need not be the phone's.
            LaunchedEffect(dark) {
                val bars = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            CompositionLocalProvider(LocalAppSettings provides current) {
                JavaVisualTheme(darkTheme = dark) {
                    AppNavHost()
                }
            }
        }
    }
}
