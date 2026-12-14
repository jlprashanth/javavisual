package com.javavisual.interp.ts.eval

import com.javavisual.interp.ts.narrate.Narrator
import com.javavisual.trace.AsyncState
import com.javavisual.trace.Event
import com.javavisual.trace.LimitKind
import com.javavisual.trace.Limits
import com.javavisual.trace.Loc
import com.javavisual.trace.Span
import com.javavisual.trace.Step

/** Collects the steps of one run and stops the run when it reaches a limit (INTERPRETER_SPEC rule 4.8). */
internal class TraceBuilder(private val machine: Machine, private val limits: Limits) {
    private val collected = ArrayList<Step>()

    val steps: List<Step> get() = collected

    /** Set when execution falls from one switch label into the next (N17). The next step starts its narration with it. */
    var fellInto: String? = null

    /** Set when joining text would have made a string longer than `maxTextChars`: the text was cut and the next step is the last. */
    var textCut = false

    /** The elements and fields read since the last step; the next step shows them (`Step.reads`). */
    val reads = ArrayList<Loc>()

    /** Works out the state of the event loop for every step of a program that uses async code; null for the others. */
    var asyncState: (() -> AsyncState?)? = null

    /**
     * [moveLine] is false for a step about something that is not the running frame (an await that pauses it, a promise that
     * settles): the step is on [line], but the frame on top of the stack keeps the line it had.
     */
    fun emit(event: Event, span: Span, narration: String, line: Int = span.startLine, last: Boolean = false, moveLine: Boolean = true) {
        if (moveLine) machine.setLine(line)
        val told = Narrator.withPrefix(fellInto?.let { Narrator.fallthrough(it) }, narration)
        fellInto = null
        collected.add(
            Step(
                index = collected.size,
                line = line,
                span = span,
                event = event,
                frames = machine.frames,
                statics = machine.statics,
                heap = machine.heap,
                outLen = machine.out.length,
                narration = told,
                reads = if (reads.isEmpty()) emptyList() else reads.distinct(),
                async = asyncState?.invoke(),
            ),
        )
        reads.clear()
        if (last) return
        when {
            collected.size >= limits.maxSteps -> throw LimitSignal(LimitKind.STEPS)
            machine.out.length >= limits.maxOutputChars -> throw LimitSignal(LimitKind.OUTPUT)
            machine.heap.size >= limits.maxHeapObjects -> throw LimitSignal(LimitKind.HEAP)
            textCut -> throw LimitSignal(LimitKind.TEXT)
        }
    }

    private var idleRounds = 0L

    /**
     * Called at the start of every loop round. A round that makes no step at all (`for (;;) {}`) would never meet the step
     * limit, so rounds count against it too: far more of them are allowed than steps, since a round with steps is counted twice.
     */
    fun round() {
        if (++idleRounds > limits.maxSteps.toLong() * 50) throw LimitSignal(LimitKind.STEPS)
    }
}

/** Finds the text of a piece of source from its span. */
internal class SourceText(private val source: String) {
    private val lineStarts: IntArray

    init {
        val starts = ArrayList<Int>()
        starts.add(0)
        var i = 0
        while (i < source.length) {
            val c = source[i]
            // The same line rule as the lexer: \n, \r\n, a lone \r and the two Unicode separators each end a line.
            if (c == '\n' || c == ' ' || c == ' ' || (c == '\r' && !(i + 1 < source.length && source[i + 1] == '\n'))) starts.add(i + 1)
            i++
        }
        lineStarts = starts.toIntArray()
    }

    /** The text under [span] as it is written. */
    fun raw(span: Span): String {
        val from = offset(span.startLine, span.startCol)
        val to = offset(span.endLine, span.endCol)
        return if (from >= to) "" else source.substring(from, to)
    }

    /** The column just after the last character of [line]. */
    fun lineEndCol(line: Int): Int {
        val i = (line - 1).coerceIn(0, lineStarts.lastIndex)
        val end = if (i + 1 < lineStarts.size) lineStarts[i + 1] else source.length
        var e = end
        while (e > lineStarts[i] && (source[e - 1] == '\n' || source[e - 1] == '\r')) e--
        return e - lineStarts[i] + 1
    }

    /** The text under [span], on one line: every run of blanks and line breaks becomes one space. */
    fun text(span: Span): String {
        val from = offset(span.startLine, span.startCol)
        val to = offset(span.endLine, span.endCol)
        if (from >= to) return ""
        return source.substring(from, to).replace(BLANKS, " ").trim()
    }

    /** Where [line] and [col] (both from 1) lie in the source. */
    fun offset(line: Int, col: Int): Int {
        val start = lineStarts[(line - 1).coerceIn(0, lineStarts.lastIndex)]
        return (start + col - 1).coerceIn(0, source.length)
    }

    private companion object {
        val BLANKS = Regex("\\s+")
    }
}
