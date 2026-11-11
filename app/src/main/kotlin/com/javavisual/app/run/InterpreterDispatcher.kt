package com.javavisual.app.run

import kotlinx.coroutines.CoroutineDispatcher
import java.util.concurrent.Executors
import kotlin.coroutines.CoroutineContext

/**
 * The one thread every `LanguageRuntime.check` and `run` call of the app goes through.
 * Its stack is 8 MB, so 200 interpreted frames never overflow the real one, and a slow run
 * never blocks the screen.
 */
class InterpreterDispatcher : CoroutineDispatcher() {
    private val executor = Executors.newSingleThreadExecutor { task ->
        Thread(null, task, "interpreter", STACK_BYTES).apply { isDaemon = true }
    }

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        executor.execute(block)
    }

    private companion object {
        const val STACK_BYTES = 8L * 1024 * 1024
    }
}
