package com.javavisual.lesson.engine

import com.javavisual.lesson.model.AskKind
import com.javavisual.lesson.model.FixFeedback
import com.javavisual.lesson.model.Lesson
import com.javavisual.lesson.model.Mutant
import com.javavisual.lesson.model.PredictItem
import com.javavisual.lesson.model.Program
import com.javavisual.lesson.model.StepRef
import com.javavisual.lesson.model.TestCase
import com.javavisual.lesson.model.TraceItem
import com.javavisual.trace.Event
import com.javavisual.trace.LanguageId
import com.javavisual.trace.Outcome
import com.javavisual.trace.RunResult
import com.javavisual.trace.Trace
import com.javavisual.trace.WriteMode
import com.javavisual.trace.viz.VizAutoSelect
import com.javavisual.trace.viz.VizSpec

/**
 * Decides whether an answer or a program is right and, when it is not, what to tell the
 * learner and which step to replay (ARCHITECTURE sections 6.3 to 6.5).
 *
 * Nothing here knows an answer: every expected value comes from a run of the lesson's own
 * programs.
 */
class Grader(private val programs: Programs, private val generic: GenericFeedback) {

    /** Null when [answer] is correct. */
    fun gradePredict(lesson: Lesson, item: PredictItem, answer: String): Feedback? {
        val trace = traceOf(lesson, item.program, item.id)
        val correct = predictAnswer(item, trace)
        val output = item.ask.kind == AskKind.OUTPUT
        fun same(a: String, b: String) = if (output) Normalize.same(a, b) else Normalize.sameValue(a, b)
        if (same(correct, answer)) return null

        val headline = Headlines.predict(item.ask)
        val known = item.wrong.indexOfFirst { same(it.answer, answer) }
        if (known >= 0) {
            val wrong = item.wrong[known]
            val step = trace.find(wrong.replay) ?: trace.steps.lastIndex
            return Feedback(headline, wrong.why, Replay(trace, step, item.viz), null, "${item.id}.wrong${known + 1}")
        }
        // Not an answer the lesson foresaw: show the step the answer first disagrees with.
        val step = when (item.ask.kind) {
            AskKind.OUTPUT ->
                Divergence.firstDifference(expected = answer, actual = correct)?.let { Divergence.step(trace, it) } ?: trace.steps.lastIndex
            AskKind.VARIABLE -> askedStep(item, trace)
            AskKind.COUNT -> trace.find(StepRef(line = item.ask.line, event = item.ask.event)) ?: trace.steps.lastIndex
        }
        return Feedback(headline, null, Replay(trace, step, item.viz), null, null)
    }

    /**
     * Null when every cell is right. [cells] is the whole table as the learner sees it,
     * `cells[row][column]`, the given cells included. The first wrong cell in reading order
     * decides the feedback; the correct value is never part of it.
     */
    fun gradeTrace(lesson: Lesson, item: TraceItem, cells: List<List<String>>): Feedback? {
        val trace = traceOf(lesson, item.program, item.id)
        val key = traceTable(item, trace)
        for (row in key.cells.indices) {
            for ((col, column) in item.columns.withIndex()) {
                val typed = cells.getOrNull(row)?.getOrNull(col).orEmpty()
                if (Normalize.sameValue(key.cells[row][col], typed)) continue
                return Feedback(
                    headline = Headlines.traceCell(row + 1, column.label),
                    why = item.columnWhy[column.key],
                    replay = Replay(trace, key.rowSteps[row], item.viz),
                    diff = null,
                    misconceptionId = null,
                )
            }
        }
        return null
    }

    /**
     * Runs [code] on every test and compares its output with what [reference] prints for
     * the same test. A program the runtime rejects gives a report with the diagnostics and
     * no results, and with the program and the test it was rejected with.
     * [strictWhitespace] is the phase's own setting.
     */
    fun runTests(
        lesson: Lesson,
        mode: WriteMode,
        code: List<String>,
        tests: List<TestCase>,
        reference: List<String>,
        strictWhitespace: Boolean = false,
    ): TestReport {
        val language = LanguageId(lesson.language)
        val results = ArrayList<TestResult>(tests.size)
        for (test in tests) {
            val expected = referenceTrace(language, mode, reference, test, lesson.id).stdout
            val assembled = programs.assemble(language, mode, code, test)
            when (val ran = programs.run(language, assembled.source, Programs.LEARNER_LIMITS, overrides = test.inputs)) {
                is RunResult.Rejected -> return TestReport(ran.diagnostics, emptyList(), assembled, test, code)
                is RunResult.Ran -> {
                    val trace = ran.trace
                    val passed = trace.outcome == Outcome.Normal && Normalize.same(expected, trace.stdout, strictWhitespace)
                    results.add(TestResult(test.id, passed, expected, trace.stdout, trace))
                }
            }
        }
        return TestReport(emptyList(), results, code = code)
    }

    /**
     * The feedback for the first failing test of [report]: a crash, a loop that never ends,
     * or the first place where the output is wrong, and the misconception behind it when one
     * is recognised. [mutants] are the write phase's (none for Fix); [reference] and [tests]
     * are the ones [report] was made with. [named] are the views the phase names for the replay of the learner's code
     * (the Write's `viz`; none for Fix): see [learnerReplay]. [own] is the Fix's own wording (`fix.feedback`; none for Write): for a
     * failed run of the kind a rule names, its text replaces the shared one and its replay step, when it has one, is where the replay opens.
     *
     * For a rejected report: what the runtime said, and the rule behind it when the learner's
     * code does not fit the test around it (an input variable that is missing, an error on a
     * driver line). There is nothing to replay.
     */
    fun explain(
        lesson: Lesson,
        report: TestReport,
        mutants: List<Mutant>,
        reference: List<String>,
        tests: List<TestCase>,
        strictWhitespace: Boolean = false,
        named: List<VizSpec> = emptyList(),
        own: List<FixFeedback> = emptyList(),
    ): Feedback {
        report.rejected.firstOrNull()?.let { first ->
            val language = LanguageId(lesson.language)
            val assembled = report.rejectedIn
            val test = report.rejectedTest
            val found = if (assembled != null && test != null) Misconceptions.rejectedBy(report.rejected, assembled, test, language) else null
            val why = found?.second?.let(generic::text) ?: return Feedback(first.message, null, null, null, null)
            return Feedback(found.first.message, why, null, null, found.second.id)
        }
        val failed = requireNotNull(report.results.firstOrNull { !it.passed }) { "explain needs a report with a failing test" }
        val trace = requireNotNull(failed.trace) { "the failing test ${failed.testId} has no run" }

        if (trace.outcome is Outcome.Uncaught) {
            val thrown = trace.steps.indexOfLast { it.event is Event.Throw }
            val at = if (thrown >= 0) thrown else trace.steps.lastIndex
            val found = Misconceptions.crash(trace)
            val told = own.firstOrNull { it.rule == found?.id }
            val step = told?.replay?.let(trace::find) ?: at
            return Feedback(Headlines.crashed(trace.steps[at].line), told?.why ?: found?.let(generic::text), learnerReplay(trace, step, named), null, found?.id)
        }
        Misconceptions.endlessLoop(trace)?.let { endless ->
            val found = Misconceptions.infiniteLoop(trace, endless)
            val told = own.firstOrNull { it.rule == found.id }
            val step = told?.replay?.let(trace::find) ?: Misconceptions.thirdRound(trace, endless)
            return Feedback(Headlines.neverEnds(), told?.why ?: generic.text(found), learnerReplay(trace, step, named), null, found.id)
        }

        val difference = Divergence.firstDifference(failed.expected, failed.actual, strictWhitespace)
        val headline = difference?.let(Headlines::difference) ?: Headlines.stopped()
        val at = difference?.let { Divergence.step(trace, it) } ?: trace.steps.lastIndex
        val diff = difference?.let { OutputDiff(failed.expected, failed.actual, it.line, it.column) }

        val mutant = matchingMutant(lesson, report, mutants, reference, tests, strictWhitespace)
        if (mutant != null) return Feedback(headline, mutant.why, learnerReplay(trace, at, named), diff, mutant.id)
        val shape = Misconceptions.outputShape(failed.expected, failed.actual)
            ?.let { if (it.id == "output-too-long" && programs.hasLoop(LanguageId(lesson.language), report.code)) it.copy(loop = true) else it }
        val told = own.firstOrNull { it.rule == shape?.id }
        val shown = told?.replay?.let(trace::find) ?: at
        return Feedback(headline, told?.why ?: shape?.let(generic::text), learnerReplay(trace, shown, named), diff, shape?.id)
    }

    /** The first mutant that prints, on every test, what the learner's code printed. */
    private fun matchingMutant(
        lesson: Lesson,
        report: TestReport,
        mutants: List<Mutant>,
        reference: List<String>,
        tests: List<TestCase>,
        strict: Boolean,
    ): Mutant? {
        if (mutants.isEmpty()) return null
        val language = LanguageId(lesson.language)
        val learner = report.results.associate { it.testId to it.actual }
        if (tests.any { it.id !in learner }) return null
        return mutants.firstOrNull { mutant ->
            val code = Misconceptions.mutate(reference, mutant) ?: return@firstOrNull false
            tests.all { test ->
                val source = programs.assemble(language, lesson.write.mode, code, test).source
                val ran = programs.run(language, source, Programs.LEARNER_LIMITS, overrides = test.inputs) as? RunResult.Ran
                ran != null && Normalize.same(ran.trace.stdout, learner.getValue(test.id), strict)
            }
        }
    }

    /**
     * The views of a replay of the learner's own code. When the phase names views of its own ([named]: the Write's `viz`), those
     * are shown, so a lesson about digits replays with the Digits tab. Without any, the views are picked from the run.
     * The lesson's line numbers do not fit the learner's code, so a loop table or counter grid the lesson names is the one picked
     * from the run, and is left out when the run has none.
     */
    private fun learnerReplay(trace: Trace, step: Int, named: List<VizSpec>): Replay {
        val picked = VizAutoSelect.select(trace)
        if (named.isEmpty()) return Replay(trace, step, picked)
        val shown = named.mapNotNull { spec ->
            when (spec) {
                is VizSpec.IterationTable -> picked.firstOrNull { it is VizSpec.IterationTable }
                is VizSpec.CounterGrid -> picked.firstOrNull { it is VizSpec.CounterGrid }
                else -> spec
            }
        }.distinct()
        return Replay(trace, step, shown.ifEmpty { picked })
    }

    private fun traceOf(lesson: Lesson, program: Program, itemId: String): Trace =
        when (val ran = programs.run(LanguageId(lesson.language), program)) {
            is RunResult.Ran -> ran.trace
            is RunResult.Rejected -> error("${lesson.id} $itemId: the lesson's program does not run: ${ran.diagnostics}")
        }

    private fun referenceTrace(language: LanguageId, mode: WriteMode, reference: List<String>, test: TestCase, lessonId: String): Trace {
        val source = programs.assemble(language, mode, reference, test).source
        return when (val ran = programs.run(language, source, Programs.REFERENCE_LIMITS, overrides = test.inputs)) {
            is RunResult.Ran -> ran.trace
            is RunResult.Rejected -> error("$lessonId test ${test.id}: the reference code does not run: ${ran.diagnostics}")
        }
    }
}
