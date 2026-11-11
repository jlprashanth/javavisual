package com.javavisual.app

import android.app.Application
import com.javavisual.app.lang.buildRegistry
import com.javavisual.trace.RuntimeRegistry

class JavaVisualApp : Application() {
    /** The language runtimes, built on first use. */
    val runtimes: RuntimeRegistry by lazy { buildRegistry() }
}
