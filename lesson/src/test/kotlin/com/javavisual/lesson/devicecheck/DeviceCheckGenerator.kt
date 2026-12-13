package com.javavisual.lesson.devicecheck

import com.javavisual.app.devicecheck.Actual
import com.javavisual.app.devicecheck.CheckLimits
import com.javavisual.app.devicecheck.CheckProgram
import com.javavisual.app.devicecheck.CheckRejected
import com.javavisual.app.devicecheck.DeviceCheckData
import com.javavisual.app.devicecheck.End
import com.javavisual.app.devicecheck.Reference
import com.javavisual.app.devicecheck.describeDiagnostic
import com.javavisual.app.devicecheck.endOf
import com.javavisual.app.devicecheck.messageIsComparable
import com.javavisual.app.devicecheck.mismatch
import com.javavisual.interp.java.CatalogParser
import com.javavisual.interp.java.DifferentialRunner
import com.javavisual.interp.java.JavaRuntime
import com.javavisual.interp.ts.NodeOracle
import com.javavisual.interp.ts.TsRuntime
import com.javavisual.lesson.TsLessons
import com.javavisual.trace.LanguageRuntime
import com.javavisual.lesson.TestLessons
import com.javavisual.lesson.load.LessonJson
import com.javavisual.lesson.validate.LessonValidator
import com.javavisual.trace.Limits
import com.javavisual.trace.RunOptions
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import kotlinx.serialization.json.Json
import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.system.exitProcess

/**
 * Writes `devicecheck.json`: every program of the test catalog and of every lesson file
 * (Watch, Predict, Trace, Fix code and fixed code, Write solution and every mutant, each with
 * every test) with what the real JDK prints for it, for the on-device test to compare with
 * what the interpreter prints on the phone. Run by the Gradle task `:lesson:generateDeviceCheckData`.
 *
 * The files in `docs/catalog` and in `app/src/main/assets` are the data; nothing is retyped here.
 */
object DeviceCheckGenerator {
    private val runtime = JavaRuntime()
    private val tsRuntime = TsRuntime()
    private const val TS = "typescript"

    private fun runtimeOf(language: String): LanguageRuntime = if (language == TS) tsRuntime else runtime
    private val json = Json { encodeDefaults = true }

    @JvmStatic
    fun main(args: Array<String>) {
        require(args.size == 1) { "usage: DeviceCheckGenerator <output file>" }
        val output = File(args[0])
        try {
            val data = generate()
            output.parentFile.mkdirs()
            output.writeText(json.encodeToString(DeviceCheckData.serializer(), data), Charsets.UTF_8)
            println("devicecheck: ${data.programs.size} programs, ${data.rejected.size} rejected cases -> $output")
        } catch (e: Throwable) {
            e.printStackTrace()
            exitProcess(1)
        }
    }

    fun generate(): DeviceCheckData {
        val requests = LinkedHashMap<Request, Pending>()
        val rejected = ArrayList<CheckRejected>()
        collectCatalog(requests, rejected)
        collectLessons(requests)
        collectTypeScript(requests, rejected)
        askNode(requests)

        val pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors().coerceIn(1, 8))
        val programs = try {
            pool.invokeAll(requests.map { (request, pending) -> Callable { expectation(request, pending) } }).map { it.get() }
        } finally {
            pool.shutdown()
        }
        return DeviceCheckData(
            jdk = "${System.getProperty("java.vendor")} ${System.getProperty("java.version")}",
            programs = programs,
            rejected = rejected,
        )
    }

    /** What a program is run with, for telling two uses of the same program apart. */
    private data class Request(val source: String, val limits: Limits, val hashSteps: Boolean, val overrides: Map<String, String>, val language: String = "java")

    /** Where a program is used, and what to fall back on when the JDK cannot answer. */
    private class Pending(val where: MutableList<String>, val catalogStdout: String?, val limited: Boolean)

    private fun add(requests: MutableMap<Request, Pending>, request: Request, where: String, catalogStdout: String? = null, limited: Boolean = false) {
        val pending = requests.getOrPut(request) { Pending(ArrayList(), catalogStdout, limited) }
        pending.where.add(where)
    }

    // ---- What to run ----

    private fun collectCatalog(requests: MutableMap<Request, Pending>, rejected: MutableList<CheckRejected>) {
        val cases = CatalogParser.all.filter { it.level in CatalogParser.IMPLEMENTED_LEVELS || it.level == "ALL" }
        check(cases.isNotEmpty()) { "the catalog has no case of the implemented levels" }
        for (case in cases) {
            if (case.kind == "run") {
                val limits = CatalogParser.SPECIAL_LIMITS[case.id] ?: Limits()
                // A case the JDK is not asked about (differential: no) falls back on its recorded stdout.
                add(requests, Request(case.source, limits, false, emptyMap()), "catalog ${case.id}", catalogStdout = case.stdout.takeIf { !case.differential })
            } else {
                rejected.add(CheckRejected("catalog ${case.id}", case.source, runtime.check(case.source).map(::describeDiagnostic)))
            }
        }
    }

    private fun collectLessons(requests: MutableMap<Request, Pending>) {
        val course = LessonValidator(TestLessons.programs).validate(TestLessons.courseText, TestLessons::lessonText, TestLessons.genericText)
        val problems = course.problems
        check(problems.isEmpty()) { problems.joinToString("\n", prefix = "the lessons break validator rules:\n") }
        check(LessonJson.parseCourse(TestLessons.courseText).lessonIds.isNotEmpty()) { "the course lists no lesson" }

        // The development lessons (course-dev.json) are not in the course, but their programs run on the phone too:
        // the first lesson in `functions` mode is checked here.
        val development = File(TestLessons.assetsDir, "lessons/java/course-dev.json").readText()
        val developmentRun = LessonValidator(TestLessons.programs).validate(development, TestLessons::lessonText, TestLessons.genericText)
        check(developmentRun.problems.isEmpty()) { developmentRun.problems.joinToString("\n", prefix = "the development lessons break validator rules:\n") }

        for (run in listOf(course, developmentRun)) {
            for (program in run.programs + run.limited) {
                val request = program.request
                val limited = program in run.limited
                add(requests, Request(request.source, request.limits, request.options.hashSteps, request.inputOverrides), program.where, limited = limited)
            }
        }
    }

    /**
     * The TypeScript programs (TS3): every run case of `docs/catalog-ts` of the implemented levels, every rejected case,
     * and every program of the TypeScript lessons. Real Node.js gives the expectation (see [expectation]).
     */
    private fun collectTypeScript(requests: MutableMap<Request, Pending>, rejected: MutableList<CheckRejected>) {
        val cases = com.javavisual.interp.ts.CatalogParser.all.filter { it.level in com.javavisual.interp.ts.CatalogParser.IMPLEMENTED_LEVELS || it.level == "ALL" }
        check(cases.isNotEmpty()) { "the TypeScript catalog has no case of the implemented levels" }
        for (case in cases) {
            if (case.kind == "run") {
                val limits = com.javavisual.interp.ts.CatalogParser.SPECIAL_LIMITS[case.id] ?: Limits()
                add(requests, Request(case.source, limits, false, emptyMap(), TS), "catalog-ts ${case.id}")
            } else {
                rejected.add(CheckRejected("catalog-ts ${case.id}", case.source, tsRuntime.check(case.source).map(::describeDiagnostic), TS))
            }
        }
        val run = LessonValidator(TsLessons.programs).validate(TsLessons.courseText, TsLessons::lessonText, TsLessons.genericText)
        check(run.problems.isEmpty()) { run.problems.joinToString("\n", prefix = "the TypeScript lessons break validator rules:\n") }
        for (program in run.programs + run.limited) {
            val request = program.request
            add(requests, Request(request.source, request.limits, request.options.hashSteps, request.inputOverrides, TS), program.where, limited = program in run.limited)
        }
    }

    // ---- What they print ----

    private fun expectation(request: Request, pending: Pending): CheckProgram {
        val desktop = when (val ran = runtimeOf(request.language).run(RunRequest(request.source, request.limits, RunOptions(request.hashSteps), request.overrides))) {
            is RunResult.Ran -> ran.trace
            is RunResult.Rejected -> error("${pending.where.first()} is rejected on the desktop: ${ran.diagnostics}")
        }
        val (desktopEnd, desktopType, desktopMessage) = endOf(desktop.outcome)
        val desktopActual = Actual(desktop.stdout, desktopEnd, desktopType, desktopMessage)

        val reference: String
        val stdout: String
        val end: String
        val type: String?
        val message: String?
        if (desktopEnd == End.LIMIT || pending.limited) {
            // The JDK would never come back from an endless loop: only this runtime has an answer.
            reference = Reference.DESKTOP_INTERPRETER
            stdout = desktop.stdout
            end = desktopEnd
            type = desktopType
            message = desktopMessage
        } else if (request.language == TS) {
            // Real Node.js, with the assembled source (file-mode inputs already in place) as the compiler and Node see it.
            val node = nodeAnswers[desktop.source] ?: error("${pending.where.first()}: Node was not asked about this program")
            reference = Reference.NODE
            stdout = node.stdout
            end = if (node.errorName == null) End.NORMAL else End.UNCAUGHT
            type = node.errorName
            message = node.errorMessage
        } else if (pending.catalogStdout != null) {
            reference = Reference.CATALOG
            stdout = pending.catalogStdout
            end = desktopEnd
            type = desktopType
            message = desktopMessage
        } else {
            // The assembled source with the file-mode inputs in place is what the JDK compiles.
            val jdk = DifferentialRunner.run(desktop.source)
            reference = Reference.JDK
            stdout = jdk.stdout
            end = if (jdk.exceptionType == null) End.NORMAL else End.UNCAUGHT
            type = jdk.exceptionType
            message = jdk.exceptionMessage
        }
        val program = CheckProgram(
            where = pending.where,
            source = request.source,
            limits = CheckLimits(request.limits.maxSteps, request.limits.maxCallDepth, request.limits.maxOutputChars, request.limits.maxHeapObjects, request.limits.maxTextChars),
            hashSteps = request.hashSteps,
            overrides = request.overrides,
            reference = reference,
            stdout = stdout,
            end = end,
            exceptionType = type,
            exceptionMessage = message,
            messageChecked = end != End.UNCAUGHT || messageIsComparable(type),
            language = request.language,
        )
        // If the desktop interpreter already disagrees with the JDK, the difference is not ART's.
        val agrees = program.mismatch(desktopActual) == null
        return CheckProgram(
            where = program.where, source = program.source, limits = program.limits, hashSteps = program.hashSteps,
            overrides = program.overrides, reference = program.reference, stdout = program.stdout, end = program.end,
            exceptionType = program.exceptionType, exceptionMessage = program.exceptionMessage,
            messageChecked = program.messageChecked, desktopAgrees = agrees, language = program.language,
        )
    }

    /** What Node.js printed for each assembled TypeScript source, asked in one batch (starting Node and the compiler costs seconds). */
    private var nodeAnswers: Map<String, com.javavisual.interp.ts.OracleAnswer> = emptyMap()

    private fun askNode(requests: Map<Request, Pending>) {
        check(NodeOracle.available) { "Node.js and TypeScript are needed to write the TypeScript expectations (npm ci in scripts/ts-tools)" }
        val sources = LinkedHashSet<String>()
        for ((request, pending) in requests) {
            if (request.language != TS || pending.limited) continue
            val ran = tsRuntime.run(RunRequest(request.source, request.limits, RunOptions(request.hashSteps), request.overrides)) as? RunResult.Ran ?: continue
            // A run that ends at a limit is not asked: Node would not stop.
            if (ran.trace.outcome is com.javavisual.trace.Outcome.LimitHit) continue
            sources.add(ran.trace.source)
        }
        val indexed = sources.withIndex().associate { (i, source) -> "p$i" to source }
        val answers = NodeOracle.ask(indexed, maxMs = 8000)
        nodeAnswers = indexed.entries.associate { (id, source) -> source to answers.getValue(id) }
    }
}
