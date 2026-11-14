package com.javavisual.app.ui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * The scope a ViewModel works in on the phone. Every ViewModel takes its scope as a
 * parameter with this as the default, so a JVM test, which has no main thread, passes its own.
 */
internal fun screenScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
