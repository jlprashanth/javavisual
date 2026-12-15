package com.javavisual.lesson.engine

import com.javavisual.lesson.model.AskKind
import com.javavisual.lesson.model.Column
import com.javavisual.lesson.model.PredictItem
import com.javavisual.lesson.model.StepRef
import com.javavisual.lesson.model.TestCase
import com.javavisual.lesson.model.TraceItem
import com.javavisual.trace.Step
import com.javavisual.trace.Trace
import com.javavisual.trace.show

/*
 * What a lesson file does not contain: the answers, read off the trace of the item's
 * program, and the name a test goes by. Every function is pure.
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

/**
 * How a test is named in the list of tests (LESSON_FORMAT section 9.2): its `show`, or else
 * its inputs as `n = 3`. Several inputs are separated by a comma.
 */
fun testName(test: TestCase): String {
    test.show?.let { return it }
    if (test.inputs.isNotEmpty()) return test.inputs.entries.joinToString(", ") { "${it.key} = ${it.value}" }
    if (test.given.isNotEmpty()) {
        // A TypeScript `interface` or `type` line names a shape, not an input: leave it out of the name.
        val inputs = test.given.filterNot { it.trimStart().startsWith("interface ") || it.trimStart().startsWith("type ") }
        return (inputs.ifEmpty { test.given }).joinToString(", ", transform = ::inputOf)
    }
    return test.id
}

/** `int n = 3;` as `n = 3`: the declared name and its value, without the type. A line that declares nothing stays as it is. */
private fun inputOf(declaration: String): String {
    val text = declaration.trim().removeSuffix(";").trim()
    // The first `=` that is not the `=>` of a function type.
    val equals = text.indices.firstOrNull { text[it] == '=' && text.getOrNull(it + 1) != '>' } ?: -1
    if (equals <= 0) return text
    // TypeScript: `const marks: (number | null)[] = ...` names `marks`; the type after `:` may hold spaces.
    val name = text.substring(0, equals).trim().substringBefore(':').trim().substringAfterLast(' ')
    return "$name = ${text.substring(equals + 1).trim()}"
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
