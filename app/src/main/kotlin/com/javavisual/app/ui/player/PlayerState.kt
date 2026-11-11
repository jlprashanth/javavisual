package com.javavisual.app.ui.player

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.javavisual.trace.Step
import com.javavisual.trace.Trace

/**
 * Where the learner is in one trace. Every step is a complete snapshot, so going backward
 * is nothing more than a smaller index.
 */
@Stable
class PlayerState(val trace: Trace, initialStep: Int = 0) {
    val lastIndex: Int = trace.steps.lastIndex

    /** 0 .. [lastIndex]. */
    var stepIndex by mutableIntStateOf(initialStep.coerceIn(0, lastIndex))
        private set

    var playing by mutableStateOf(false)

    val step: Step get() = trace.steps[stepIndex]
    val atStart: Boolean get() = stepIndex == 0
    val atEnd: Boolean get() = stepIndex == lastIndex

    fun forward() = seek(stepIndex + 1)

    fun back() = seek(stepIndex - 1)

    fun first() = seek(0)

    fun last() = seek(lastIndex)

    fun seek(index: Int) {
        stepIndex = index.coerceIn(0, lastIndex)
        // Playing pauses by itself at the last step.
        if (atEnd) playing = false
    }
}
