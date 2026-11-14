package com.javavisual.lesson.engine

import com.javavisual.lesson.model.AskKind
import com.javavisual.lesson.model.Column
import com.javavisual.lesson.model.PredictItem
import com.javavisual.lesson.model.StepRef
import com.javavisual.lesson.model.TraceItem
import com.javavisual.trace.Step
import com.javavisual.trace.Trace
import com.javavisual.trace.show

/*
 * The answers a lesson file does not contain: they are read off the trace of the item's
 * program. Both functions are pure.
 */

/** The cells of a trace table, and the step each row stands for. */
data class TraceKey(
    /** One step index per row, in execution order. */
    val rowSteps: List<Int>,
    /** `cells[row][column]`, each as the text the learner is expected to type. */
    val cells: List<List<String>>,
)

/**
 * The correct answer of a predict item: the whole output, a variable's displayed value, or
 * a count of steps, as text.
 *
 * @throws IllegalArgumentException when the item asks for something the trace does not have
 * (the validator's rules V20 and V21 keep such items out of the app).
 */
fun predictAnswer(item: PredictItem, trace: Trace): String {
    val ask = item.ask
    return when (ask.kind) {
        AskKind.OUTPUT -> trace.stdout
        AskKind.VARIABLE -> {
            val name = requireNotNull(ask.name) { "${item.id}: ask.kind variable needs a name" }
            val index = askedStep(item, trace)
            requireNotNull(trace.steps[index].shown(name)) { "${item.id}: no variable named $name at step $index" }
        }
        AskKind.COUNT -> {
            val line = requireNotNull(ask.line) { "${item.id}: ask.kind count needs a line" }
            trace.findAll(StepRef(line = line, event = ask.event)).size.toString()
        }
    }
}

/**
 * What a `choice` item offers: its wrong answers and the derived answer, in an order that is
 * always the same for the same item of the same lesson. An output is shown without the blanks
 * at its end, so the right answer does not stand out by its last line break.
 */
fun predictOptions(lessonId: String, item: PredictItem, trace: Trace): List<String> {
    val output = item.ask.kind == AskKind.OUTPUT
    fun shown(text: String) = if (output) Normalize.output(text) else text.trim()
    val options = (item.wrong.map { shown(it.answer) } + shown(predictAnswer(item, trace))).distinct()
    return options.shuffled(kotlin.random.Random("$lessonId/${item.id}".hashCode()))
}

/** The step a `variable` question is about: its `at`, or the last step of the run. */
internal fun askedStep(item: PredictItem, trace: Trace): Int {
    val at = item.ask.at ?: return trace.steps.lastIndex
    return requireNotNull(trace.find(at)) { "${item.id}: ask.at matches no step" }
}

/**
 * The rows and expected cells of a trace table. Every step that `rows` matches is one row;
 * a cell holds what its column shows right after that step.
 *
 * @throws IllegalArgumentException when a `var` column names a variable that cannot be seen
 * at a row's step (rule V22).
 */
fun traceTable(item: TraceItem, trace: Trace): TraceKey {
    val rowSteps = trace.findAll(item.rows)
    val cells = rowSteps.map { index ->
        val step = trace.steps[index]
        item.columns.map { column -> cell(item, column, trace, step) }
    }
    return TraceKey(rowSteps, cells)
}

private fun cell(item: TraceItem, column: Column, trace: Trace, step: Step): String {
    val name = column.`var`
    if (name != null) {
        return requireNotNull(step.shown(name)) { "${item.id}: no variable named $name at step ${step.index}" }
    }
    val soFar = trace.stdout.substring(0, step.outLen)
    return if (column.out == Column.OUT_ALL) soFar else soFar.substringAfterLast('\n')
}

/**
 * How the variable [name] is displayed right after this step, or null when no such variable
 * can be seen. The executing method's variables are searched from the innermost block
 * outward, then the static fields.
 */
internal fun Step.shown(name: String): String? {
    val frame = frames.lastOrNull()
    if (frame != null) {
        for (scope in frame.scopes.asReversed()) {
            scope.variables.lastOrNull { it.name == name }?.let { return it.value.show(heap) }
        }
    }
    for (scope in statics) {
        scope.variables.firstOrNull { it.name == name }?.let { return it.value.show(heap) }
    }
    return null
}
