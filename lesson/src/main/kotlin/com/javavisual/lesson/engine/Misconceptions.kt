package com.javavisual.lesson.engine

import com.javavisual.lesson.model.Mutant
import com.javavisual.lesson.model.TestCase
import com.javavisual.trace.Assembled
import com.javavisual.trace.Diagnostic
import com.javavisual.trace.Event
import com.javavisual.trace.LanguageId
import com.javavisual.trace.LoopPart
import com.javavisual.trace.LoopPos
import com.javavisual.trace.Outcome
import com.javavisual.trace.Trace
import kotlinx.serialization.Serializable

/** `feedback/generic_<language>.json`: the wording for mistakes that are not specific to one lesson. */
@Serializable
data class GenericFeedback(val schema: Int, val language: String, val rules: List<GenericRule>) {
    /** The text of the rule [found] names, with its placeholders filled in. Null when the file has no such rule. */
    fun text(found: Misconception): String? {
        val rule = rules.firstOrNull { it.id == found.id } ?: return null
        var text = rule.loopText?.takeIf { found.loop } ?: rule.text
        for ((name, value) in found.values) text = text.replace("{$name}", value)
        return text
    }
}

@Serializable
data class GenericRule(
    val id: String,
    val text: String,
    /** The text for a learner whose program has a `for`, `while` or `do`, where the rule's wording depends on that. */
    val loopText: String? = null,
)

/** A generic mistake that was recognised: the rule's id and the values for its placeholders. */
data class Misconception(
    val id: String,
    val values: Map<String, String> = emptyMap(),
    /** The learner's program has a loop: a rule with a [GenericRule.loopText] says so. */
    val loop: Boolean = false,
)

/** A loop that was still going round when a run was stopped. */
data class EndlessLoop(val frameId: Int, val loop: LoopPos)

/**
 * Recognises mistakes: a lesson's mutants, and the generic rules of LESSON_FORMAT section 10.
 * Only the detection is here. The wording is in the lesson file and in `generic_<language>.json`.
 */
object Misconceptions {
    /** One generic rule: its id and the placeholders its text may use. */
    class RuleSpec(val id: String, val placeholders: Set<String>)

    /** Every rule of section 10, in the order of the table there. */
    val RULES: List<RuleSpec> = listOf(
        RuleSpec("crash-arithmetic", emptySet()),
        RuleSpec("crash-index", setOf("index", "last")),
        RuleSpec("crash-null", setOf("name")),
        RuleSpec("crash-stack", setOf("function")),
        RuleSpec("crash-other", setOf("exception")),
        RuleSpec("infinite-loop", setOf("condition")),
        RuleSpec("nothing-printed", emptySet()),
        RuleSpec("output-stops-early", emptySet()),
        RuleSpec("output-too-long", emptySet()),
        RuleSpec("extra-line-breaks", emptySet()),
        RuleSpec("missing-line-breaks", emptySet()),
        RuleSpec("spacing-only", emptySet()),
        RuleSpec("case-only", emptySet()),
        RuleSpec("integer-division", emptySet()),
        RuleSpec("prints-instead-of-returns", setOf("call")),
        RuleSpec("no-such-function", setOf("call")),
        RuleSpec("wrong-parameters", setOf("call")),
        RuleSpec("not-static", setOf("call")),
        RuleSpec("wrong-return-type", setOf("call")),
        RuleSpec("input-variable-missing", setOf("name")),
        RuleSpec("no-such-method", setOf("call")),
        RuleSpec("no-such-field", setOf("call")),
        RuleSpec("no-such-class", setOf("call")),
        RuleSpec("wrong-constructor", setOf("call")),
        RuleSpec("private-member", setOf("call")),
        RuleSpec("not-a-kind-of", setOf("call")),
    )

    // ---- Mutants ----

    /**
     * The reference solution with [mutant]'s one mistake in it. A two-line mutant has both of
     * its edits made on the unchanged solution. Null when the mutant does not fit: no such
     * line, `find` does not occur exactly once on it, or the second edit names the line of
     * the first (rule V34).
     */
    fun mutate(reference: List<String>, mutant: Mutant): List<String>? {
        val code = reference.toMutableList()
        code[mutant.line - 1] = edited(reference, mutant.line, mutant.find, mutant.replace) ?: return null
        val also = mutant.also ?: return code
        if (also.line == mutant.line) return null
        code[also.line - 1] = edited(reference, also.line, also.find, also.replace) ?: return null
        return code
    }

    /** True when [find] occurs exactly once on line [line] (from 1) of [reference]. */
    fun occursOnce(reference: List<String>, line: Int, find: String): Boolean = edited(reference, line, find, "") != null

    /** Line [line] of [reference] with its one [find] replaced. Null when there is no such line or not exactly one [find] on it. */
    private fun edited(reference: List<String>, line: Int, find: String, replace: String): String? {
        val text = reference.getOrNull(line - 1) ?: return null
        if (find.isEmpty()) return null
        val at = text.indexOf(find)
        if (at < 0 || text.indexOf(find, at + 1) >= 0) return null
        return text.substring(0, at) + replace + text.substring(at + find.length)
    }

    // ---- Crashes ----

    private val INDEX_MESSAGE = Regex("""Index (-?\d+) out of bounds for length (\d+)""")
    private val NULL_MESSAGE = Regex("""because "([^"<>]+)" is null""")

    /** The rule for the exception that ended the run. Null when the run did not crash. */
    fun crash(trace: Trace): Misconception? {
        val outcome = trace.outcome as? Outcome.Uncaught ?: return null
        val type = outcome.typeName
        val message = outcome.message.orEmpty()
        val specific = when {
            type == "ArithmeticException" -> Misconception("crash-arithmetic")
            type.endsWith("IndexOutOfBoundsException") -> INDEX_MESSAGE.find(message)?.let {
                val length = it.groupValues[2].toIntOrNull() ?: return@let null
                // An empty array has no last index to name.
                if (length == 0) null else Misconception("crash-index", mapOf("index" to it.groupValues[1], "last" to (length - 1).toString()))
            }
            type == "NullPointerException" -> NULL_MESSAGE.find(message)?.let { Misconception("crash-null", mapOf("name" to it.groupValues[1])) }
            type == "StackOverflowError" -> trace.steps.lastOrNull { it.event is Event.Throw }?.frames?.lastOrNull()?.let {
                Misconception("crash-stack", mapOf("function" to it.name))
            }
            else -> null
        }
        return specific ?: Misconception("crash-other", mapOf("exception" to type))
    }

    // ---- Loops that never end ----

    /**
     * The loop that was going round when the run was stopped at a limit: of the loops still
     * open at the last step, the one with the most rounds (the innermost of those, if several
     * have as many). Null when the run was not stopped, or was stopped outside every loop.
     */
    fun endlessLoop(trace: Trace): EndlessLoop? {
        if (trace.outcome !is Outcome.LimitHit) return null
        var found: EndlessLoop? = null
        for (frame in trace.steps.last().frames) {
            for (loop in frame.loops) {
                if (found == null || loop.iteration >= found.loop.iteration) found = EndlessLoop(frame.id, loop)
            }
        }
        return found
    }

    /** The `infinite-loop` rule for [endless], filled with the loop's condition as it is written. */
    fun infiniteLoop(trace: Trace, endless: EndlessLoop): Misconception =
        Misconception("infinite-loop", mapOf("condition" to conditionText(trace, endless)))

    /** The first step of the third round of [endless]: far enough in to see that nothing changes. */
    fun thirdRound(trace: Trace, endless: EndlessLoop): Int {
        val at = trace.steps.indexOfFirst { step ->
            step.frames.any { frame -> frame.id == endless.frameId && frame.loops.any { it.sameRun(endless.loop) && it.iteration >= 3 } }
        }
        return if (at >= 0) at else trace.steps.lastIndex
    }

    private fun LoopPos.sameRun(other: LoopPos) = loopLine == other.loopLine && run == other.run

    private fun conditionText(trace: Trace, endless: EndlessLoop): String {
        for (step in trace.steps.asReversed()) {
            val event = step.event as? Event.Condition ?: continue
            val frame = step.frames.lastOrNull() ?: continue
            val innermost = frame.loops.lastOrNull() ?: continue
            if (frame.id == endless.frameId && innermost.sameRun(endless.loop) && innermost.part == LoopPart.CONDITION) return event.text
        }
        // A loop without a condition, like for (;;): its first line stands for it.
        val line = trace.source.split('\n').getOrNull(endless.loop.loopLine - 1).orEmpty()
        return line.trim().removeSuffix("{").trim()
    }

    // ---- The shape of a wrong output ----

    private val FRACTION = Regex("""(\d+)\.\d+""")

    /**
     * The first output-shape rule that fits two outputs that are not equal. Both are compared
     * as [Normalize] leaves them.
     *
     * The order is that of section 10 with one exception: `integer-division` is tried before
     * `output-stops-early`. An output that ends in a cut-off fraction (`3` where `3.5` was
     * expected) is also a start of the expected output, and "stops too soon" would point the
     * learner at a loop instead of at the division.
     */
    fun outputShape(expected: String, actual: String): Misconception? {
        val want = Normalize.output(expected)
        val got = Normalize.output(actual)
        if (want == got) return null
        // The same characters with the line breaks in other places. The raw outputs are looked
        // at too: println(j + " ") for print(j + " ") leaves blanks at the ends of its lines,
        // and Normalize takes those away.
        val sameWithoutBreaks = want.replace("\n", "") == got.replace("\n", "") || expected.replace("\n", "") == actual.replace("\n", "")
        val breaksWanted = want.count { it == '\n' }
        val breaksGot = got.count { it == '\n' }
        // 7 / 2 printed as 3, or as 3.0 when the whole-number result went into a double.
        val fractionsCut = FRACTION.containsMatchIn(want) && (FRACTION.replace(want, "$1") == got || FRACTION.replace(want, "$1.0") == got)
        val id = when {
            actual.isEmpty() && want.isNotEmpty() -> "nothing-printed"
            fractionsCut -> "integer-division"
            got.isNotEmpty() && want.startsWith(got) -> "output-stops-early"
            got.startsWith(want) -> "output-too-long"
            sameWithoutBreaks && breaksGot > breaksWanted -> "extra-line-breaks"
            sameWithoutBreaks && breaksGot < breaksWanted -> "missing-line-breaks"
            want.replace(" ", "") == got.replace(" ", "") -> "spacing-only"
            want.equals(got, ignoreCase = true) -> "case-only"
            else -> null
        }
        return id?.let { Misconception(it) }
    }

    // ---- Programs that were rejected ----

    private val DRIVER_RULES = mapOf(
        "E008" to "prints-instead-of-returns",
        "E010" to "no-such-function",
        "E026" to "no-such-class",
        "E009" to "wrong-parameters",
        "E011" to "not-static",
        "E002" to "wrong-return-type",
        "E003" to "wrong-return-type",
        "E027" to "wrong-return-type",
        "E018" to "no-such-method",
        "E019" to "private-member",
    )

    private val NO_FIELD = Regex("""\bhas no field named\b""")
    private val NO_VERSION_OF = Regex("""^No version of (\w+) takes""")
    private val CANNOT_BE_USED = Regex("""^(\w+) cannot be used where (\w+) is needed""")

    /**
     * The rule for [diagnostic] on a driver line. `types` mode makes the driver call the
     * learner's classes, so the same code can mean a missing method or field (E018), a
     * constructor that takes other values (E009 naming a class), or a class that is not a kind
     * of another (E003 between two classes of the program).
     */
    private fun ruleFor(diagnostic: Diagnostic, assembled: Assembled): String? {
        val base = DRIVER_RULES[diagnostic.code] ?: return null
        val classes by lazy { classesOf(assembled.source) }
        return when (diagnostic.code) {
            "E018" -> if (NO_FIELD.containsMatchIn(diagnostic.message)) "no-such-field" else base
            "E009" -> NO_VERSION_OF.find(diagnostic.message)?.groupValues?.get(1)?.takeIf { it in classes }?.let { "wrong-constructor" } ?: base
            "E003" -> CANNOT_BE_USED.find(diagnostic.message)?.let { if (it.groupValues[1] in classes && it.groupValues[2] in classes) "not-a-kind-of" else null } ?: base
            else -> base
        }
    }

    private val DOES_NOT_FIT = Regex("""^(\w+) does not fit into (\w+) without a cast\.$""")

    /**
     * The diagnostics of a rejected run as the learner reads them in the editor. E002 on a line of the test's `driver` says
     * "Write (int) in front", advice for a line the learner cannot change, when what is wrong is the return type of their own
     * method: that one says so plainly. Every other diagnostic is as the runtime made it.
     *
     * A test that calls a thing three times gives the same sentence three times. On the lines the learner cannot change the
     * same message and hint are told once, on the first of them; on the learner's own lines every one stays, since each is a
     * place to fix.
     */
    fun forLearner(diagnostics: List<Diagnostic>, assembled: Assembled?): List<Diagnostic> {
        if (assembled == null) return diagnostics
        val own = assembled.editableFromLine until assembled.editableFromLine + assembled.editableLineCount
        val told = HashSet<Pair<String, String?>>()
        return diagnostics.map { diagnostic ->
            val fit = DOES_NOT_FIT.find(diagnostic.message)
            if (diagnostic.code != "E002" || diagnostic.span.startLine in own || fit == null) return@map diagnostic
            val (from, to) = fit.destructured
            diagnostic.copy(
                message = "Your method gives back ${article(from)} $from, but the test keeps the result in ${article(to)} $to.",
                hint = "Change the return type of your method. The test line cannot change.",
            )
        }.filter { it.span.startLine in own || told.add(it.message to it.hint) }
    }

    private fun article(type: String) = if (type.first() in "aeiou") "an" else "a"

    /** The names of the classes and interfaces the program declares. */
    private fun classesOf(source: String): Set<String> =
        Regex("""\b(?:class|interface)\s+(\w+)""").findAll(source).map { it.groupValues[1] }.toSet()

    /**
     * The rule for a program the runtime rejected because the learner's code does not fit
     * the test around it: an error on a line of the test's `driver` (a line outside the
     * learner's own lines), or `H001` for an input variable that `main` does not declare.
     * Null when the diagnostics are about the learner's own lines.
     *
     * [language] is the lesson's: it chooses the table of diagnostic codes (Java's E-codes, or the TypeScript compiler's,
     * see [TypeScriptDriverRules]). Java is the default, so every Java caller is as before.
     */
    fun rejected(diagnostics: List<Diagnostic>, assembled: Assembled, test: TestCase, language: LanguageId = LanguageId.JAVA): Misconception? =
        rejectedBy(diagnostics, assembled, test, language)?.second

    /** The same, with the diagnostic the rule was found for. */
    fun rejectedBy(
        diagnostics: List<Diagnostic>,
        assembled: Assembled,
        test: TestCase,
        language: LanguageId = LanguageId.JAVA,
    ): Pair<Diagnostic, Misconception>? {
        val own = assembled.editableFromLine until assembled.editableFromLine + assembled.editableLineCount
        for (diagnostic in diagnostics) {
            if (diagnostic.code == "H001") {
                val name = test.inputs.keys.firstOrNull { Regex("\\b${Regex.escape(it)}\\b").containsMatchIn(diagnostic.message) } ?: continue
                return diagnostic to Misconception("input-variable-missing", mapOf("name" to name))
            }
            val line = diagnostic.span.startLine
            if (language == LanguageId.TYPESCRIPT) {
                val rule = TypeScriptDriverRules.ruleFor(diagnostic, assembled, own = line in own) ?: continue
                // A line of the learner's own (a function that logs) has no call on it: the test's name for its call stands in.
                val call = test.show ?: (if (line in own) test.driver.firstOrNull() else assembled.source.split('\n').getOrNull(line - 1)).orEmpty().trim()
                return diagnostic to Misconception(rule, mapOf("call" to call))
            }
            val rule = ruleFor(diagnostic, assembled) ?: continue
            if (line in own) continue
            val call = test.show ?: assembled.source.split('\n').getOrNull(line - 1).orEmpty().trim()
            return diagnostic to Misconception(rule, mapOf("call" to call))
        }
        return null
    }
}
