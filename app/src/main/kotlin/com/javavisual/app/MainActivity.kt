package com.javavisual.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.javavisual.app.ui.nav.AppNavHost
import com.javavisual.app.ui.theme.JavaVisualTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            JavaVisualTheme {
                AppNavHost()
            }
        }
    }
}
