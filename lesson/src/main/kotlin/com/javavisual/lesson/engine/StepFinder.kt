package com.javavisual.lesson.engine

import com.javavisual.lesson.model.Hit
import com.javavisual.lesson.model.StepRef
import com.javavisual.trace.Event
import com.javavisual.trace.Step
import com.javavisual.trace.Trace

/*
 * From a lesson's StepRef to steps of a trace. Line numbers are those of the assembled
 * program, which is the trace's source.
 */

/**
 * The index of the one step [ref] names: its `hit`-th match, the last match for `"last"`,
 * the first when no hit is given. Null when there are fewer matches than that.
 */
fun Trace.find(ref: StepRef): Int? {
    val all = findAll(ref)
    return when (val hit = ref.hit) {
        null -> all.firstOrNull()
        Hit.Last -> all.lastOrNull()
        is Hit.Nth -> all.getOrNull(hit.n - 1)
    }
}

/** The indexes of every step [ref] matches, in execution order. A `hit` is not looked at. */
fun Trace.findAll(ref: StepRef): List<Int> {
    when (ref.step) {
        StepRef.FIRST -> return listOf(0)
        StepRef.LAST -> return listOf(steps.lastIndex)
    }
    val lines: Collection<Int> = ref.lines ?: listOfNotNull(ref.line)
    if (lines.isEmpty()) return emptyList()
    val matches = ArrayList<Int>()
    for (step in steps) {
        if (step.line in lines && (ref.event == null || step.eventName == ref.event)) matches.add(step.index)
    }
    return matches
}

/** The name a lesson file uses for this step's event: `Declare`, `Condition`, `Print`, ... */
val Step.eventName: String
    get() = when (event) {
        Event.Start -> "Start"
        Event.End -> "End"
        is Event.Declare -> "Declare"
        is Event.Assign -> "Assign"
        is Event.Condition -> "Condition"
        is Event.Switch -> "Switch"
        is Event.Jump -> "Jump"
        is Event.Print -> "Print"
        is Event.Call -> "Call"
        is Event.Return -> "Return"
        is Event.New -> "New"
        is Event.Op -> "Op"
        is Event.Hash -> "Hash"
        is Event.Pipe -> "Pipe"
        is Event.Throw -> "Throw"
        is Event.Unwind -> "Unwind"
        is Event.Catch -> "Catch"
        Event.Finally -> "Finally"
        is Event.Async -> "Async"
    }
