package com.javavisual.app.devicecheck

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.javavisual.app.lang.buildRegistry
import com.javavisual.trace.LanguageId
import com.javavisual.trace.Limits
import com.javavisual.trace.RunOptions
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The interpreter on this phone (ART) against the real JDK on the desktop (docs/MILESTONES.md, M14b); since TS3 the TypeScript programs are compared with real Node.js.
 *
 * `devicecheck.json` holds every program of the test catalog and of every lesson file (Watch, Predict,
 * Trace, Fix code and fixed code, Write solution and every mutant, each with every test) and what the
 * JDK printed for it, including how it ended and the exception message. Every program is run here and
 * compared. Mismatches are listed, all of them, never fixed by this test.
 *
 * Run it only against the check app: `.\gradlew.bat :app:connectedDebugAndroidTest -PdeviceCheck=true`.
 */
@RunWith(AndroidJUnit4::class)
class InterpreterOnDeviceTest {
    private val registry = buildRegistry()
    private fun runtime(language: String) = registry.get(LanguageId(language))

    @Test
    fun theTestRunsAgainstTheCheckAppOnly() {
        val target = InstrumentationRegistry.getInstrumentation().targetContext.packageName
        assertEquals("connected tests never run against the learner's app", CHECK_APP_ID, target)
    }

    @Test
    fun everyProgramGivesTheJdksOutputOnThisPhone() {
        val data = load()
        assertEquals("devicecheck.json has the schema this test reads", DeviceCheckData.SCHEMA, data.schema)
        // A test that checks nothing must not pass.
        assertTrue("the data has programs", data.programs.size >= 100)
        assertTrue("the data has TypeScript programs", data.programs.any { it.language == "typescript" })
        assertTrue("the data has the rejected catalog cases", data.rejected.isNotEmpty())

        // The app runs the interpreter on a thread with an 8 MB stack; so does the check.
        val problems = ArrayList<Problem>()
        val worker = Thread(null, {
            data.programs.forEach { check(it)?.let(problems::add) }
            data.rejected.forEach { check(it)?.let(problems::add) }
        }, "interpreter", 8L * 1024 * 1024)
        worker.start()
        worker.join()

        Log.i(TAG, "device ${android.os.Build.MODEL}, Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT}), JDK of the expectations: ${data.jdk}")
        Log.i(TAG, "checked ${data.programs.size} programs and ${data.rejected.size} rejected catalog cases: ${problems.size} differ")
        for (problem in problems) Log.w(TAG, problem.text)
        if (problems.isNotEmpty()) fail(report(data, problems))
    }

    private class Problem(val text: String, val onlyOnDevice: Boolean)

    private fun load(): DeviceCheckData {
        // The test APK's assets, not the app's: the data is packaged with the test.
        val context = InstrumentationRegistry.getInstrumentation().context
        val text = context.assets.open(DeviceCheckData.FILE).use { it.readBytes().toString(Charsets.UTF_8) }
        return Json.decodeFromString(DeviceCheckData.serializer(), text)
    }

    private fun check(program: CheckProgram): Problem? {
        val limits = program.limits
        val request = RunRequest(
            source = program.source,
            limits = Limits(limits.maxSteps, limits.maxCallDepth, limits.maxOutputChars, limits.maxHeapObjects, limits.maxTextChars),
            options = RunOptions(hashSteps = program.hashSteps),
            inputOverrides = program.overrides,
        )
        val actual = try {
            when (val result = runtime(program.language).run(request)) {
                is RunResult.Ran -> {
                    val (end, type, message) = endOf(result.trace.outcome)
                    Actual(result.trace.stdout, end, type, message)
                }
                is RunResult.Rejected -> return Problem("${label(program.where)}: rejected on the phone: ${result.diagnostics.map(::describeDiagnostic)}", program.desktopAgrees)
            }
        } catch (e: Throwable) {
            return Problem("${label(program.where)}: the interpreter threw ${e::class.java.name}: ${e.message}", true)
        }
        val difference = program.mismatch(actual) ?: return null
        return Problem("${label(program.where)} [${program.reference}${if (program.desktopAgrees) "" else ", the desktop interpreter differs too"}]: $difference", program.desktopAgrees)
    }

    private fun check(case: CheckRejected): Problem? {
        val actual = try {
            runtime(case.language).check(case.source).map(::describeDiagnostic)
        } catch (e: Throwable) {
            return Problem("${case.where}: check threw ${e::class.java.name}: ${e.message}", true)
        }
        if (actual == case.diagnostics) return null
        return Problem("${case.where}: diagnostics: expected ${case.diagnostics}, got $actual", true)
    }

    private fun label(where: List<String>) = if (where.size == 1) where[0] else "${where[0]} (and ${where.size - 1} more uses)"

    private fun report(data: DeviceCheckData, problems: List<Problem>): String {
        val onlyHere = problems.count { it.onlyOnDevice }
        val shown = problems.take(MAX_LISTED)
        return buildString {
            append("${problems.size} of ${data.programs.size + data.rejected.size} programs differ from the JDK on this phone ")
            append("($onlyHere only here, ${problems.size - onlyHere} on the desktop interpreter too):\n")
            shown.forEachIndexed { i, p -> append("${i + 1}. ${p.text}\n") }
            if (problems.size > shown.size) append("... and ${problems.size - shown.size} more; every one is in logcat under the tag $TAG\n")
        }
    }

    private companion object {
        const val TAG = "JavaVisualCheck"
        const val CHECK_APP_ID = "com.javavisual.app.check"
        const val MAX_LISTED = 200
    }
}
