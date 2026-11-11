package com.javavisual.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.javavisual.app.ui.nav.AppNavHost
import com.javavisual.app.ui.theme.JavaVisualTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // The app draws behind the system bars and handles the keyboard inset itself.
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            JavaVisualTheme {
                AppNavHost()
            }
        }
    }
}
