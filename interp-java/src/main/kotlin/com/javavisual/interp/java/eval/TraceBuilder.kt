package com.javavisual.interp.java.eval

import com.javavisual.interp.java.narrate.Narrator
import com.javavisual.trace.Event
import com.javavisual.trace.Loc
import com.javavisual.trace.LimitKind
import com.javavisual.trace.Limits
import com.javavisual.trace.Span
import com.javavisual.trace.Step

/** Collects the steps of one run and stops the run when it reaches a limit (rule 4.8). */
internal class TraceBuilder(private val machine: Machine, private val limits: Limits) {
    private val collected = ArrayList<Step>()

    val steps: List<Step> get() = collected

    /**
     * Set when execution falls from one switch label into the next (N17). The next step,
     * whichever it is, starts its narration with it.
     */
    var fellInto: String? = null

    /** Array elements read since the last step: they go with the next step (`Step.reads`). */
    private val pendingReads = ArrayList<Loc>()

    fun noteRead(loc: Loc) {
        if (loc !in pendingReads) pendingReads.add(loc)
    }

    /** A new statement starts: what was read before it is not part of its steps. */
    fun clearReads() {
        pendingReads.clear()
    }

    /**
     * Set when joining text would have made a String longer than `maxTextChars`. The text was
     * cut at the limit, and the step that shows it is the last one of the run.
     */
    var textCut = false

    /**
     * Records one finished action. The snapshot is the machine's current persistent state,
     * so this costs the same however large the program's data is.
     *
     * When this step reaches a limit the run stops here: [LimitSignal] goes up to the evaluator
     * and the step stays the last one. [last] marks the step that ends the run anyway.
     */
    fun emit(event: Event, span: Span, narration: String, line: Int = span.startLine, last: Boolean = false) {
        machine.setLine(line)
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
                reads = if (pendingReads.isEmpty()) emptyList() else pendingReads.toList(),
            ),
        )
        pendingReads.clear()
        if (last) return
        when {
            collected.size >= limits.maxSteps -> throw LimitSignal(LimitKind.STEPS)
            machine.out.length >= limits.maxOutputChars -> throw LimitSignal(LimitKind.OUTPUT)
            machine.heap.size >= limits.maxHeapObjects -> throw LimitSignal(LimitKind.HEAP)
            textCut -> throw LimitSignal(LimitKind.TEXT)
        }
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
            // The same line rule as the lexer: \n, \r\n and a lone \r each end a line.
            if (c == '\n' || (c == '\r' && !(i + 1 < source.length && source[i + 1] == '\n'))) starts.add(i + 1)
            i++
        }
        lineStarts = starts.toIntArray()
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
