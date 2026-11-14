package com.javavisual.app

import android.app.Application
import com.javavisual.app.di.AppContainer

class JavaVisualApp : Application() {
    /** Everything the screens share. Its parts are built on first use. */
    val container: AppContainer by lazy { AppContainer(this) }
}
