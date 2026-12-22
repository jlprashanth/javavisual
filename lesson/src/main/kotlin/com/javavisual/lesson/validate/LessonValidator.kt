package com.javavisual.lesson.validate

import com.javavisual.lesson.engine.GenericFeedback
import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.Normalize
import com.javavisual.lesson.engine.Programs
import com.javavisual.lesson.engine.find
import com.javavisual.lesson.engine.findAll
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.shown
import com.javavisual.lesson.load.LessonFormatException
import com.javavisual.lesson.load.LessonJson
import com.javavisual.lesson.model.AskKind
import com.javavisual.lesson.model.Column
import com.javavisual.lesson.model.Course
import com.javavisual.lesson.model.FixFeedback
import com.javavisual.lesson.model.Hit
import com.javavisual.lesson.model.InputKind
import com.javavisual.lesson.model.Lesson
import com.javavisual.lesson.model.PredictItem
import com.javavisual.lesson.model.Program
import com.javavisual.lesson.model.ProgramFrame
import com.javavisual.lesson.model.StageInfo
import com.javavisual.lesson.model.StepRef
import com.javavisual.lesson.model.TestCase
import com.javavisual.lesson.model.TraceItem
import com.javavisual.lesson.model.WatchSegment
import com.javavisual.trace.LanguageId
import com.javavisual.trace.LimitKind
import com.javavisual.trace.Limits
import com.javavisual.trace.Outcome
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.Trace
import com.javavisual.trace.WriteMode
import com.javavisual.trace.viz.VizSpec

/**
 * Every rule of LESSON_FORMAT section 11 except V13, the comparison with the real JDK, which
 * needs a compiler and is done by `LessonAssetsTest` on the programs listed in
 * [Result.programs].
 *
 * The validator reads the files as text, because "the file parses strictly" is its first rule.
 */
class LessonValidator(private val programs: Programs) {
    /** One broken rule. [where] is the file, and the item inside it when there is one. */
    data class Problem(val rule: String, val where: String, val message: String) {
        override fun toString() = "$rule $where: $message"
    }

    /** A program that ran here and must print the same under the real JDK (rule V13). */
    class CheckedProgram(val where: String, val source: String, val trace: Trace, val request: RunRequest)

    /** [programs] end by themselves and are compared with the JDK; [limited] were stopped by a step limit, so only this runtime has an answer for them. */
    class Result(val problems: List<Problem>, val programs: List<CheckedProgram>, val limited: List<CheckedProgram> = emptyList())

    /**
     * Checks a whole course. [lessonText] gives the text of the lesson file with that id, or
     * null when there is no such file; [genericText] is `generic_<language>.json`, or null
     * when it is missing.
     */
    fun validate(courseText: String, lessonText: (lessonId: String) -> String?, genericText: String?): Result {
        val problems = ArrayList<Problem>()
        val checked = ArrayList<CheckedProgram>()
        val limited = ArrayList<CheckedProgram>()
        val course = try {
            LessonJson.parseCourse(courseText)
        } catch (e: LessonFormatException) {
            problems.add(Problem("V01", COURSE_FILE, e.message.orEmpty()))
            return Result(problems, checked, limited)
        }
        if (course.schema != 1) problems.add(Problem("V01", COURSE_FILE, "schema is ${course.schema}, not 1"))
        checkGeneric(course, genericText, problems)

        val earlier = LinkedHashMap<String, Lesson>()
        var previousDay: Int? = null
        for (stage in course.stages) {
            for (id in stage.lessons) {
                val file = "$id.json"
                val text = lessonText(id)
                if (text == null) {
                    problems.add(Problem("V01", file, "the course lists this lesson, but the file does not exist"))
                    continue
                }
                val lesson = try {
                    LessonJson.parseLesson(text)
                } catch (e: LessonFormatException) {
                    problems.add(Problem("V01", file, e.message.orEmpty()))
                    continue
                }
                LessonCheck(lesson, id, course, stage, earlier, previousDay, problems, checked, limited).run()
                previousDay = lesson.day
                earlier[id] = lesson
            }
        }
        return Result(problems, checked, limited)
    }

    // ---- V40 ----

    private fun checkGeneric(course: Course, text: String?, problems: MutableList<Problem>) {
        val file = "generic_${course.language}.json"
        fun problem(message: String) = problems.add(Problem("V40", file, message))
        if (text == null) {
            problem("the file does not exist")
            return
        }
        val generic: GenericFeedback = try {
            LessonJson.parseGenericFeedback(text)
        } catch (e: LessonFormatException) {
            problem(e.message.orEmpty())
            return
        }
        if (generic.schema != 1) problem("schema is ${generic.schema}, not 1")
        if (generic.language != course.language) problem("language is ${generic.language}, the course is ${course.language}")
        val known = Misconceptions.RULES.associateBy { it.id }
        val seen = HashSet<String>()
        for (rule in generic.rules) {
            val spec = known[rule.id]
            when {
                spec == null -> problem("${rule.id} is not an id of section 10")
                !seen.add(rule.id) -> problem("${rule.id} is listed twice")
                else -> {
                    for (text in listOfNotNull(rule.text, rule.loopText)) {
                        if (text.length > 160) problem("${rule.id}: the text is ${text.length} characters long; the limit is 160")
                        if (text.isBlank()) problem("${rule.id}: the text is empty")
                        for (used in PLACEHOLDER.findAll(text).map { it.groupValues[1] }) {
                            if (used !in spec.placeholders) problem("${rule.id}: {$used} is not a placeholder of this rule")
                        }
                    }
                }
            }
        }
        for (spec in Misconceptions.RULES) if (spec.id !in seen) problem("${spec.id} is missing")
    }

    // ---- One lesson ----

    private inner class LessonCheck(
        private val lesson: Lesson,
        private val expectedId: String,
        private val course: Course,
        private val stage: StageInfo,
        private val earlier: Map<String, Lesson>,
        private val previousDay: Int?,
        private val problems: MutableList<Problem>,
        private val checked: MutableList<CheckedProgram>,
        private val limited: MutableList<CheckedProgram>,
    ) {
        private val file = "$expectedId.json"
        private val language = LanguageId(lesson.language)

        private fun problem(rule: String, item: String?, message: String) {
            problems.add(Problem(rule, if (item == null) file else "$file $item", message))
        }

        fun run() {
            structure()
            // Without a runtime for the language nothing can be run; V01 has said so.
            if (lesson.language != course.language) return
            for (segment in lesson.watch) watch(segment)
            for (item in lesson.predict) predict(item)
            for (item in lesson.trace) trace(item)
            fix()
            write()
        }

        // ---- V01 to V06 ----

        private fun structure() {
            if (lesson.schema != 1) problem("V01", null, "schema is ${lesson.schema}, not 1")
            if (lesson.id != expectedId) problem("V01", null, "id is ${lesson.id}; it must match the file name")
            if (lesson.language != course.language) problem("V01", null, "language is ${lesson.language}, the course is ${course.language}")
            if (lesson.stage != stage.number) problem("V01", null, "stage is ${lesson.stage}, the course lists the lesson in stage ${stage.number}")
            val idParts = LESSON_ID.matchEntire(expectedId)
            if (idParts == null || idParts.groupValues[1] != course.language || idParts.groupValues[2] != stage.id) {
                problem("V01", null, "the id must look like ${course.language}-${stage.id}-l01")
            }
            if (previousDay != null && lesson.day <= previousDay) {
                problem("V02", null, "day ${lesson.day} is not greater than the previous lesson's day $previousDay")
            }

            length(null, "title", lesson.title, 60)
            length(null, "goal", lesson.goal, 90)
            count(null, "minutes", lesson.minutes, 20..30)
            count(null, "watch segments", lesson.watch.size, 2..4)
            count(null, "takeaways", lesson.takeaways.size, 2..3)
            lesson.takeaways.forEachIndexed { i, text -> length(null, "takeaway ${i + 1}", text, 120) }
            count(null, "predict items", lesson.predict.size, 2..4)
            count(null, "trace items", lesson.trace.size, 1..2)

            unique("watch", lesson.watch.map { it.id })
            unique("predict", lesson.predict.map { it.id })
            unique("trace", lesson.trace.map { it.id })
            unique("fix.tests", lesson.fix.tests.map { it.id })
            unique("write.tests", lesson.write.tests.map { it.id })
            unique("write.mutants", lesson.write.mutants.map { it.id })

            val first = earlier.isEmpty() && previousDay == null
            val warmup = lesson.warmup
            when {
                warmup == null -> if (!first) problem("V05", null, "every lesson except the first of the course needs a warmup")
                else -> {
                    val source = earlier[warmup.lesson]
                    val item = source?.predict?.firstOrNull { it.id == warmup.item }
                    when {
                        source == null -> problem("V05", null, "warmup names ${warmup.lesson}, which is not an earlier lesson of the course")
                        item == null -> problem("V05", null, "warmup names ${warmup.item}, which is not a predict item of ${warmup.lesson}")
                        !item.warmupOk -> problem("V05", null, "warmup names ${warmup.lesson} ${warmup.item}, which does not have warmupOk: true")
                    }
                }
            }
            val segments = lesson.watch.map { it.id }.toSet()
            for (item in lesson.predict) {
                if (item.review !in segments) problem("V06", item.id, "review names ${item.review}, which is not a watch segment of this lesson")
            }
        }

        private fun count(item: String?, what: String, n: Int, range: IntRange) {
            if (n !in range) {
                val allowed = if (range.first == range.last) "exactly ${range.first}" else "${range.first} to ${range.last}"
                problem("V03", item, "$what: $n; allowed: $allowed")
            }
        }

        private fun length(item: String?, what: String, text: String, max: Int) {
            if (text.isBlank()) problem("V03", item, "$what is empty")
            if (text.length > max) problem("V03", item, "$what is ${text.length} characters long; the limit is $max")
        }

        private fun unique(list: String, ids: List<String>) {
            val seen = HashSet<String>()
            for (id in ids) if (!seen.add(id)) problem("V04", null, "$list has the id $id twice")
        }

        private fun program(item: String, program: Program) {
            val max = if (program.frame == ProgramFrame.BODY) MAX_BODY_LINES else MAX_FILE_LINES
            count(item, "program lines", program.code.size, 1..max)
            val ends = program.ends
            val crash = ends.removePrefix(Program.ENDS_CRASH)
            val valid = ends == Program.ENDS_NORMAL || ends == Program.ENDS_LIMIT ||
                (ends.startsWith(Program.ENDS_CRASH) && crash.isNotEmpty() && crash.all { it.isLetterOrDigit() })
            if (!valid) problem("V03", item, "ends is \"$ends\"; allowed: normal, limit, crash:<ExceptionType>")
        }

        private fun viz(item: String, viz: List<VizSpec>) = count(item, "viz specs", viz.size, 1..3)

        /** [rows]: the StepRef of `trace.rows`, which matches many steps. Every other one names one step. */
        private fun stepRef(item: String, what: String, ref: StepRef, rows: Boolean = false) {
            val forms = listOf(ref.line != null, ref.lines != null, ref.step != null).count { it }
            if (forms != 1) problem("V03", item, "$what needs exactly one of line, lines and step")
            if (ref.lines != null && !rows) problem("V03", item, "$what: lines is allowed in trace.rows only")
            if (ref.lines != null && ref.lines.isEmpty()) problem("V03", item, "$what: lines is empty")
            if (ref.step != null) {
                if (ref.step != StepRef.FIRST && ref.step != StepRef.LAST) problem("V03", item, "$what: step is \"${ref.step}\"; allowed: first, last")
                if (ref.event != null || ref.hit != null) problem("V03", item, "$what: step takes no event and no hit")
                if (rows) problem("V03", item, "$what: rows needs line or lines")
            }
            if (ref.event != null && ref.event !in StepRef.EVENTS) problem("V03", item, "$what: ${ref.event} is not an event name")
            val hit = ref.hit
            if (rows && hit != null) problem("V03", item, "$what: rows takes no hit")
            if (hit is Hit.Nth && hit.n < 1) problem("V03", item, "$what: hit counts from 1")
        }

        private fun tests(phase: String, mode: WriteMode, tests: List<TestCase>) {
            for (test in tests) {
                val item = "$phase test ${test.id}"
                test.edge?.let { length(item, "edge", it, 40) }
                when (mode) {
                    WriteMode.BODY ->
                        if (test.driver.isNotEmpty() || test.inputs.isNotEmpty()) problem("V03", item, "a body test takes given lines only")
                    WriteMode.FUNCTIONS, WriteMode.TYPES -> {
                        if (test.given.isNotEmpty() || test.inputs.isNotEmpty()) problem("V03", item, "a ${mode.name.lowercase()} test takes a driver only")
                        if (test.driver.isEmpty()) problem("V03", item, "a ${mode.name.lowercase()} test needs a driver")
                        if (test.show == null) problem("V03", item, "a ${mode.name.lowercase()} test needs show")
                    }
                    WriteMode.FILE ->
                        if (test.given.isNotEmpty() || test.driver.isNotEmpty()) problem("V03", item, "a file test takes inputs only")
                }
            }
        }

        // ---- Running ----

        /** Runs a watch, predict or trace program and checks how it ends (V10, V11, V12). Null when it did not run. */
        private fun runShown(item: String, program: Program, detail: List<String> = emptyList()): Trace? {
            val result = try {
                programs.run(language, program, detail)
            } catch (e: RuntimeException) {
                problem("V10", item, "the program cannot be assembled: ${e.message}")
                return null
            }
            val trace = accepted(item, result) ?: return null
            val outcome = trace.outcome
            val ends = program.ends
            val asSaid = when {
                ends == Program.ENDS_LIMIT -> outcome == Outcome.LimitHit(LimitKind.STEPS)
                ends.startsWith(Program.ENDS_CRASH) -> outcome is Outcome.Uncaught && outcome.typeName == ends.removePrefix(Program.ENDS_CRASH)
                else -> outcome == Outcome.Normal
            }
            if (!asSaid) {
                if (outcome == Outcome.LimitHit(LimitKind.STEPS)) {
                    problem("V12", item, "the program takes more than ${Programs.LESSON_LIMITS.maxSteps} steps")
                } else {
                    problem("V11", item, "ends is \"$ends\", but the run ended with ${describe(outcome)}")
                }
            }
            val shown = CheckedProgram("$file $item", trace.source, trace, RunRequest(trace.source, Programs.LESSON_LIMITS, Programs.optionsFor(detail)))
            if (ends != Program.ENDS_LIMIT) checked.add(shown) else limited.add(shown)
            return trace
        }

        /** Runs fix or write code with one test (V10). Null when it did not run. */
        private fun runWithTest(item: String, mode: WriteMode, code: List<String>, test: TestCase, limits: Limits): Trace? {
            val assembled = try {
                programs.assemble(language, mode, code, test).source
            } catch (e: RuntimeException) {
                problem("V10", item, "the program cannot be assembled: ${e.message}")
                return null
            }
            val result = try {
                programs.run(language, assembled, limits, overrides = test.inputs)
            } catch (e: RuntimeException) {
                problem("V10", item, "the program cannot be assembled: ${e.message}")
                return null
            }
            val trace = accepted(item, result) ?: return null
            // The trace holds the program with the test's inputs in place, so the JDK gets the same one.
            // It would never come back from an endless loop.
            val ran = CheckedProgram("$file $item", trace.source, trace, RunRequest(assembled, limits, inputOverrides = test.inputs))
            if (trace.outcome !is Outcome.LimitHit) checked.add(ran) else limited.add(ran)
            return trace
        }

        private fun accepted(item: String, result: RunResult): Trace? = when (result) {
            is RunResult.Ran -> result.trace
            is RunResult.Rejected -> {
                val first = result.diagnostics.firstOrNull()
                problem("V10", item, "the runtime rejects the program: line ${first?.span?.startLine}: ${first?.message}")
                null
            }
        }

        private fun describe(outcome: Outcome): String = when (outcome) {
            Outcome.Normal -> "a normal end"
            is Outcome.Uncaught -> "an uncaught ${outcome.typeName}"
            is Outcome.LimitHit -> "the ${outcome.limit.name.lowercase()} limit"
        }

        // ---- V20, V21 ----

        private fun oneStep(item: String, what: String, ref: StepRef, trace: Trace) {
            if (trace.find(ref) != null) return
            val found = trace.findAll(ref).size
            problem("V20", item, "$what matches $found steps, not enough for its hit")
        }

        private fun vizFits(item: String, viz: List<VizSpec>, trace: Trace) {
            val loops = HashSet<Int>()
            val names = HashSet<String>()
            for (step in trace.steps) {
                for (frame in step.frames) {
                    for (loop in frame.loops) loops.add(loop.loopLine)
                    for (scope in frame.scopes) for (variable in scope.variables) names.add(variable.name)
                }
                for (scope in step.statics) for (variable in scope.variables) names.add(variable.name)
            }
            fun loop(what: String, line: Int) {
                if (line !in loops) problem("V21", item, "viz $what: line $line is not the line of a loop that runs")
            }
            fun variable(what: String, name: String?) {
                if (name != null && name !in names) problem("V21", item, "viz $what: the program has no variable named $name")
            }
            for (spec in viz) {
                when (spec) {
                    is VizSpec.IterationTable -> {
                        loop("loopLine", spec.loopLine)
                        spec.columns.forEach { variable("columns", it) }
                    }
                    is VizSpec.CounterGrid -> {
                        loop("outerLine", spec.outerLine)
                        loop("innerLine", spec.innerLine)
                        variable("outerVar", spec.outerVar)
                        variable("innerVar", spec.innerVar)
                    }
                    is VizSpec.DigitPeel -> {
                        variable("numberVar", spec.numberVar)
                        variable("digitVar", spec.digitVar)
                        variable("resultVar", spec.resultVar)
                    }
                    is VizSpec.IndexedBoxes -> {
                        spec.vars.forEach { variable("vars", it) }
                        spec.pointers.forEach { variable("pointers", it) }
                    }
                    is VizSpec.HashBuckets -> variable("variable", spec.variable)
                    else -> Unit
                }
            }
        }

        // ---- Watch, predict, trace ----

        private fun watch(segment: WatchSegment) {
            val item = segment.id
            length(item, "title", segment.title, 60)
            program(item, segment.program)
            viz(item, segment.viz)
            count(item, "notes", segment.notes.size, 1..4)
            segment.notes.forEachIndexed { i, note ->
                length(item, "note ${i + 1}", note.text, 120)
                stepRef(item, "note ${i + 1}", note.at)
            }
            for (detail in segment.detail) {
                if (detail != WatchSegment.DETAIL_HASH) problem("V03", item, "detail \"$detail\"; the only value is \"hash\"")
            }
            val trace = runShown(item, segment.program, segment.detail) ?: return
            segment.notes.forEachIndexed { i, note -> oneStep(item, "note ${i + 1}", note.at, trace) }
            vizFits(item, segment.viz, trace)
        }

        private fun predict(item: PredictItem) {
            val id = item.id
            length(id, "prompt", item.prompt, 120)
            program(id, item.program)
            viz(id, item.viz)
            count(id, "wrong answers", item.wrong.size, if (item.input == InputKind.CHOICE) 2..3 else 1..3)
            item.wrong.forEachIndexed { i, wrong ->
                length(id, "wrong ${i + 1} why", wrong.why, 160)
                stepRef(id, "wrong ${i + 1} replay", wrong.replay)
            }
            if (item.warmupOk && item.input == InputKind.GRID) problem("V03", id, "warmupOk is for choice and text items only")
            val ask = item.ask
            when (ask.kind) {
                AskKind.OUTPUT -> if (ask.name != null || ask.at != null || ask.line != null || ask.event != null) problem("V03", id, "ask.kind output takes no other field")
                AskKind.VARIABLE -> {
                    if (ask.name == null) problem("V03", id, "ask.kind variable needs name")
                    if (ask.line != null || ask.event != null) problem("V03", id, "ask.kind variable takes name and at only")
                    ask.at?.let { stepRef(id, "ask.at", it) }
                }
                AskKind.COUNT -> {
                    if (ask.line == null) problem("V03", id, "ask.kind count needs line")
                    if (ask.name != null || ask.at != null) problem("V03", id, "ask.kind count takes line and event only")
                    if (ask.event != null && ask.event !in StepRef.EVENTS) problem("V03", id, "ask.event: ${ask.event} is not an event name")
                }
            }

            val trace = runShown(id, item.program) ?: return
            item.wrong.forEachIndexed { i, wrong -> oneStep(id, "wrong ${i + 1} replay", wrong.replay, trace) }
            ask.at?.let { oneStep(id, "ask.at", it, trace) }
            vizFits(id, item.viz, trace)

            val answer = try {
                predictAnswer(item, trace)
            } catch (e: IllegalArgumentException) {
                // A missing field or step is reported above; a variable that cannot be seen is not.
                if (ask.kind == AskKind.VARIABLE && ask.name != null && (ask.at == null || trace.find(ask.at) != null)) {
                    problem("V21", id, "ask: no variable named ${ask.name} can be seen at that step")
                }
                return
            }
            val output = ask.kind == AskKind.OUTPUT
            item.wrong.forEachIndexed { i, wrong ->
                val same = if (output) Normalize.same(answer, wrong.answer) else Normalize.sameValue(answer, wrong.answer)
                if (same) problem("V30", id, "wrong answer ${i + 1} is the correct answer")
            }
            if (ask.kind == AskKind.COUNT && answer == "0") problem("V31", id, "the counted line never runs; the answer must be at least 1")
            // The field of a `text` item holds one line: an answer of more lines could never be typed.
            if (item.input == InputKind.TEXT && '\n' in Normalize.output(answer)) problem("V31", id, "the answer has more than one line; use input grid")
        }

        private fun trace(item: TraceItem) {
            val id = item.id
            length(id, "prompt", item.prompt, 120)
            program(id, item.program)
            viz(id, item.viz)
            stepRef(id, "rows", item.rows, rows = true)
            count(id, "columns", item.columns.size, 2..4)
            for (column in item.columns) {
                if ((column.`var` == null) == (column.out == null)) problem("V03", id, "a column has either var or out")
                if (column.out != null && column.out != Column.OUT_LINE && column.out != Column.OUT_ALL) {
                    problem("V03", id, "column out is \"${column.out}\"; allowed: line, all")
                }
            }
            val keys = item.columns.map { it.key }.toSet()
            for ((key, why) in item.columnWhy) {
                length(id, "columnWhy $key", why, 120)
                if (key !in keys) problem("V03", id, "columnWhy names $key, which is not a column")
            }

            val trace = runShown(id, item.program) ?: return
            vizFits(id, item.viz, trace)
            val rows = trace.findAll(item.rows)
            if (rows.size !in 3..12) problem("V22", id, "rows matches ${rows.size} steps; a table has 3 to 12 rows")
            for (column in item.columns) {
                val name = column.`var` ?: continue
                val missing = rows.firstOrNull { trace.steps[it].shown(name) == null } ?: continue
                problem("V22", id, "column $name: no such variable can be seen at row ${rows.indexOf(missing) + 1}")
            }
            val given = HashSet<Pair<Int, Int>>()
            for (cell in item.given) {
                if (cell.size != 2 || cell[0] !in rows.indices || cell[1] !in item.columns.indices) {
                    problem("V22", id, "given cell $cell is not inside the table")
                } else {
                    given.add(cell[0] to cell[1])
                }
            }
            if (given.size * 2 > rows.size * item.columns.size) problem("V22", id, "more than half of the cells are given")
        }

        // ---- Fix ----

        private fun fix() {
            val fix = lesson.fix
            val item = "fix"
            length(item, "story", fix.story, 160)
            length(item, "bugWhy", fix.bugWhy, 160)
            count(item, "tests", fix.tests.size, 2..4)
            viz(item, fix.viz)
            tests(item, fix.mode, fix.tests)

            val changed = changedLines(fix.code, fix.fixed)
            if (changed !in 1..2) problem("V32", item, "code and fixed differ by $changed lines; allowed: 1 or 2")

            var fails = false
            var complete = true
            // The generic rule each failing test of the buggy code gives, and the buggy runs: for fix.feedback (V37).
            val given = HashSet<String>()
            val buggyRuns = ArrayList<Trace>()
            fix.tests.forEachIndexed { index, test ->
                val fixed = runWithTest("fix.fixed test ${test.id}", fix.mode, fix.fixed, test, Programs.REFERENCE_LIMITS)
                val buggy = runWithTest("fix.code test ${test.id}", fix.mode, fix.code, test, Programs.LEARNER_LIMITS)
                if (fixed != null) referenceEnded("fix.fixed test ${test.id}", "V32", fixed)
                if (fixed == null || buggy == null) {
                    complete = false
                    return@forEachIndexed
                }
                if (buggy.outcome != Outcome.Normal || !Normalize.same(fixed.stdout, buggy.stdout, fix.strictWhitespace)) {
                    fails = true
                    buggyRuns.add(buggy)
                    ruleOf(fixed, buggy)?.let { given.add(it) }
                }
                // The views are for the first run of the buggy code.
                if (index == 0) vizFits(item, fix.viz, buggy)
            }
            if (complete && !fails) problem("V32", item, "the buggy code passes every test")
            fixFeedback(item, fix.feedback, given, buggyRuns)
        }

        /** The generic rule the planted bug's failed run is told by: the one `fix.feedback` may replace. */
        private fun ruleOf(expected: Trace, buggy: Trace): String? = when {
            buggy.outcome is Outcome.Uncaught -> Misconceptions.crash(buggy)?.id
            Misconceptions.endlessLoop(buggy) != null -> "infinite-loop"
            else -> Misconceptions.outputShape(expected.stdout, buggy.stdout)?.id
        }

        /** V37: each entry names a rule the planted bug gives, once, in at most 160 characters, and its replay line runs in the buggy code. */
        private fun fixFeedback(item: String, entries: List<FixFeedback>, given: Set<String>, buggyRuns: List<Trace>) {
            val ids = Misconceptions.RULES.map { it.id }
            val seen = HashSet<String>()
            entries.forEachIndexed { i, entry ->
                val what = "feedback ${i + 1}"
                if (entry.rule !in ids) problem("V37", item, "$what: ${entry.rule} is not a rule of the generic feedback file")
                else if (entry.rule !in given) problem("V37", item, "$what: the planted bug never gives ${entry.rule}, so this text is never shown (it gives ${given.sorted()})")
                if (!seen.add(entry.rule)) problem("V37", item, "$what: ${entry.rule} is written twice")
                length(item, "$what why", entry.why, 160)
                entry.replay?.let { ref ->
                    stepRef(item, "$what replay", ref)
                    if (buggyRuns.isNotEmpty() && buggyRuns.none { it.find(ref) != null }) problem("V37", item, "$what replay matches no step of the buggy code's failed runs")
                }
            }
        }

        /** A reference run must end normally, within its step limit (V12, and V32 for `fixed`). */
        private fun referenceEnded(item: String, rule: String, trace: Trace) {
            when (val outcome = trace.outcome) {
                Outcome.Normal -> Unit
                Outcome.LimitHit(LimitKind.STEPS) -> problem("V12", item, "the reference run takes more than ${Programs.REFERENCE_LIMITS.maxSteps} steps")
                else -> problem(rule, item, "the reference run ended with ${describe(outcome)}")
            }
        }

        // ---- Write ----

        private fun write() {
            val write = lesson.write
            val item = "write"
            count(item, "prompt lines", write.prompt.size, 1..4)
            write.prompt.forEachIndexed { i, line -> length(item, "prompt line ${i + 1}", line, 100) }
            count(item, "tests", write.tests.size, 4..8)
            count(item, "mutants", write.mutants.size, 3..6)
            count(item, "hints", write.hints.size, 2..2)
            write.hints.forEachIndexed { i, hint -> length(item, "hint ${i + 1}", hint, 240) }
            for (mutant in write.mutants) length("write mutant ${mutant.id}", "why", mutant.why, 160)
            viz(item, write.viz)
            tests(item, write.mode, write.tests)

            val examples = write.tests.count { it.example }
            if (examples != 1) problem("V33", item, "$examples tests have example: true; exactly one must")
            val edges = write.tests.count { it.edge != null }
            if (edges < 2) problem("V33", item, "$edges tests have an edge label; at least two must")

            // What the reference prints for each test, or null when it did not run.
            val expected = write.tests.map { test ->
                val trace = runWithTest("write.solution test ${test.id}", write.mode, write.solution, test, Programs.REFERENCE_LIMITS)
                if (trace != null) referenceEnded("write.solution test ${test.id}", "V12", trace)
                trace
            }
            // The views are for hint 3, a run of the solution; the example is the test every learner sees.
            val shown = write.tests.indexOfFirst { it.example }.coerceAtLeast(0)
            expected.getOrNull(shown)?.let { vizFits(item, write.viz, it) }
            val outputs = expected.map { it?.stdout }
            if (outputs.none { it == null }) {
                val distinct = outputs.map { if (write.strictWhitespace) it!! else Normalize.output(it!!) }.toSet()
                if (outputs.size > 1 && distinct.size == 1) problem("V33", item, "every test has the same expected output")
            }

            val mutantOutputs = LinkedHashMap<String, List<String>>()
            for (mutant in write.mutants) {
                val where = "write mutant ${mutant.id}"
                if (!Misconceptions.occursOnce(write.solution, mutant.line, mutant.find)) {
                    problem("V34", where, "find must occur exactly once on line ${mutant.line} of solution")
                }
                val also = mutant.also
                if (also != null) {
                    if (also.line == mutant.line) {
                        problem("V34", where, "also.line is ${also.line}, the line of the first edit; the second edit changes another line")
                    } else if (!Misconceptions.occursOnce(write.solution, also.line, also.find)) {
                        problem("V34", where, "also: find must occur exactly once on line ${also.line} of solution")
                    }
                }
                val code = Misconceptions.mutate(write.solution, mutant) ?: continue
                val runs = write.tests.map { test -> runWithTest("$where test ${test.id}", write.mode, code, test, Programs.LEARNER_LIMITS) }
                if (runs.any { it == null } || expected.any { it == null }) continue
                val fails = runs.indices.any { i ->
                    runs[i]!!.outcome != Outcome.Normal || !Normalize.same(expected[i]!!.stdout, runs[i]!!.stdout, write.strictWhitespace)
                }
                if (!fails) problem("V34", where, "the mutant passes every test")
                val printed = runs.map { if (write.strictWhitespace) it!!.stdout else Normalize.output(it!!.stdout) }
                val twin = mutantOutputs.entries.firstOrNull { it.value == printed }
                if (twin != null) problem("V34", where, "prints the same as mutant ${twin.key} on every test")
                mutantOutputs[mutant.id] = printed
            }

            if (write.mode == WriteMode.FUNCTIONS || write.mode == WriteMode.TYPES) {
                for (header in methodHeaders(write.solution)) {
                    if (write.prompt.any { header in it }) problem("V35", item, "the prompt gives away the header \"$header\"")
                }
            }
            if (write.mode == WriteMode.FILE) {
                // Per language (TS7, T17): a Java file keeps its inputs in main; a TypeScript file has no main, and its inputs
                // are the top-level const or let declarations that the runtime's input overrides replace.
                val typescript = lesson.language == LanguageId.TYPESCRIPT.id
                val declared = if (typescript) declaredAtTopLevel(write.solution) else declaredInMain(write.solution)
                val where = if (typescript) "a top-level const or let with a value in solution" else "directly in main of solution"
                for (test in write.tests) {
                    for (name in test.inputs.keys) {
                        if (name !in declared) problem("V36", "write test ${test.id}", "input $name is not declared with a value $where")
                    }
                }
            }
        }
    }

    companion object {
        private const val COURSE_FILE = "course.json"
        /** Program lines allowed (LESSON_FORMAT section 3). Raised from 15 to 30 for `body` in M20 (Stage 3 diamonds). */
        internal const val MAX_BODY_LINES = 30
        internal const val MAX_FILE_LINES = 40
        private val LESSON_ID = Regex("""([a-z]+)-(s\d{2})-l\d{2}""")
        private val PLACEHOLDER = Regex("""\{(\w+)\}""")
        private val CONTROL_WORDS = setOf("if", "else", "for", "while", "do", "switch", "try", "catch", "finally", "synchronized")
        private val DECLARATION = Regex("""^\s*(?:final\s+)?[A-Za-z_][\w<>\[\], ]*?\s+([A-Za-z_]\w*)\s*=[^=]""")

        /**
         * How many lines differ between [code] and [fixed]: a changed line counts once, and
         * so does an added or a removed one.
         */
        internal fun changedLines(code: List<String>, fixed: List<String>): Int {
            val common = Array(code.size + 1) { IntArray(fixed.size + 1) }
            for (i in code.indices.reversed()) {
                for (j in fixed.indices.reversed()) {
                    common[i][j] = if (code[i] == fixed[j]) common[i + 1][j + 1] + 1 else maxOf(common[i + 1][j], common[i][j + 1])
                }
            }
            val kept = common[0][0]
            return maxOf(code.size - kept, fixed.size - kept)
        }

        /** The text before the `{` of every method in [solution]: what a prompt must not contain. */
        internal fun methodHeaders(solution: List<String>): List<String> = solution.mapNotNull { line ->
            val text = line.trim()
            if (!text.endsWith("{") || '(' !in text) return@mapNotNull null
            val header = text.removeSuffix("{").trim()
            val firstWord = header.removePrefix("}").trim().takeWhile { it.isLetter() }
            if (firstWord in CONTROL_WORDS || header.isEmpty()) null else header
        }

        private val TOP_LEVEL_DECLARATION = Regex("""^(?:const|let)\s+([A-Za-z_${'$'}][\w${'$'}]*)\s*(?::[^=]+)?=[^=>]""")

        private val TEXT_LITERAL = Regex(""""(?:[^"\\]|\\.)*"|'(?:[^'\\]|\\.)*'""")

        /** The names that a TypeScript [solution] declares with `const` or `let` and an initializer outside every block. */
        internal fun declaredAtTopLevel(solution: List<String>): Set<String> {
            val names = HashSet<String>()
            var depth = 0
            for (line in solution) {
                if (depth == 0) TOP_LEVEL_DECLARATION.find(line)?.let { names.add(it.groupValues[1]) }
                for (c in line.replace(TEXT_LITERAL, "")) {
                    if (c == '{' || c == '[' || c == '(') depth++
                    if (c == '}' || c == ']' || c == ')') depth--
                }
            }
            return names
        }

        /** The variables that [solution] (a whole file) declares with a value directly in the body of `main`. */
        internal fun declaredInMain(solution: List<String>): Set<String> {
            val names = HashSet<String>()
            var depth = 0
            var mainDepth = -1
            for (line in solution) {
                if (mainDepth >= 0 && depth == mainDepth) DECLARATION.find(line)?.let { names.add(it.groupValues[1]) }
                if (mainDepth < 0 && Regex("""\bmain\s*\(""").containsMatchIn(line)) mainDepth = depth + 1
                for (c in line) {
                    if (c == '{') depth++
                    if (c == '}') depth--
                }
                if (mainDepth >= 0 && depth < mainDepth && !Regex("""\bmain\s*\(""").containsMatchIn(line)) mainDepth = -2
            }
            return names
        }
    }
}
