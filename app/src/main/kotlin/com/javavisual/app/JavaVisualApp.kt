package com.javavisual.app

import android.app.Application
import com.javavisual.app.lang.buildRegistry
import com.javavisual.app.run.InterpreterDispatcher
import com.javavisual.trace.RuntimeRegistry

class JavaVisualApp : Application() {
    /** The language runtimes, built on first use. */
    val runtimes: RuntimeRegistry by lazy { buildRegistry() }

    /** Where programs are checked and run. */
    val interpreterDispatcher: InterpreterDispatcher by lazy { InterpreterDispatcher() }
}
