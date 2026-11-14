package com.javavisual.app.ui.player

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.javavisual.trace.Assembled
import com.javavisual.trace.RuntimeRegistry
import com.javavisual.trace.Step
import com.javavisual.trace.Token
import com.javavisual.trace.Trace

/**
 * Where the learner is in one trace. Every step is a complete snapshot, so going backward
 * is nothing more than a smaller index.
 *
 * [tokens] and [editableLines] are what the code pane needs besides the trace: the colors of
 * the source, and which lines are not the fixed wrapper. They travel here so that the player
 * needs no runtime and no language. The app makes its players with [playerState].
 */
@Stable
class PlayerState(
    val trace: Trace,
    initialStep: Int = 0,
    /** Of `trace.source`. Empty: no colors. */
    val tokens: List<Token> = emptyList(),
    /** 1-based lines that are not wrapper. Null: nothing is dimmed. */
    val editableLines: IntRange? = null,
) {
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

/**
 * The player for [trace], with the colors of its language. [assembled] is the program the
 * trace is a run of, when the app put a wrapper around the code: its lines outside the code
 * are dimmed. Without it the whole file is the learner's and nothing is dimmed.
 *
 * The only place in the app that makes a [PlayerState].
 */
fun playerState(trace: Trace, registry: RuntimeRegistry, assembled: Assembled? = null, initialStep: Int = 0): PlayerState =
    PlayerState(
        trace = trace,
        initialStep = initialStep,
        tokens = registry.get(trace.language).tokenize(trace.source),
        editableLines = assembled?.let { it.editableFromLine until it.editableFromLine + it.editableLineCount },
    )
