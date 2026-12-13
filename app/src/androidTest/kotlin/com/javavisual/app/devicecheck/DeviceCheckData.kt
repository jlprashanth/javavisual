package com.javavisual.app.devicecheck

import com.javavisual.trace.Diagnostic
import com.javavisual.trace.Outcome
import kotlinx.serialization.Serializable

/*
 * The file `devicecheck.json` that travels with the on-device test: every program of the
 * catalog and of the lessons, with what the real JDK printed for it on the desktop.
 *
 * This file has no Android imports. The desktop generator (`:lesson`, DeviceCheckGenerator)
 * compiles this same file, so the writer and the reader of the JSON can never drift apart.
 */

@Serializable
class DeviceCheckData(
    val schema: Int = SCHEMA,
    /** The JDK that produced every `jdk` expectation. */
    val jdk: String,
    /** Programs that run: catalog `run` cases and every program of every lesson. */
    val programs: List<CheckProgram>,
    /** Catalog cases that must be rejected, with the diagnostics the desktop gave. */
    val rejected: List<CheckRejected>,
) {
    companion object {
        const val SCHEMA = 1
        const val FILE = "devicecheck.json"
    }
}

/** Where an expectation came from. */
object Reference {
    /** The real JDK compiled and ran the program on the desktop. */
    const val JDK = "jdk"

    /** Real Node.js ran the program on the desktop (TypeScript programs; the compiler found them clean). */
    const val NODE = "node"

    /** The catalog's recorded `stdout` (which came from the JDK); the program is marked `differential: no`. */
    const val CATALOG = "catalog"

    /** The interpreter on the desktop: the program ends at a limit, so the JDK cannot run it. */
    const val DESKTOP_INTERPRETER = "desktop-interpreter"
}

/** How a run ended. */
object End {
    const val NORMAL = "normal"
    const val UNCAUGHT = "uncaught"
    const val LIMIT = "limit"
}

@Serializable
class CheckProgram(
    /** Every place that uses this exact program: `catalog TC-A01`, `java-s01-l03.json fix.code test t1`. */
    val where: List<String>,
    val source: String,
    val limits: CheckLimits,
    val hashSteps: Boolean = false,
    /** File-mode inputs: variable name to initializer text. */
    val overrides: Map<String, String> = emptyMap(),
    val reference: String,
    val stdout: String,
    val end: String,
    val exceptionType: String? = null,
    val exceptionMessage: String? = null,
    /** False when the message is the interpreter's own wording (NullPointerException, ClassCastException). */
    val messageChecked: Boolean = true,
    /** Whether the interpreter on the desktop agrees with this expectation; false means the difference is not ART's. */
    val desktopAgrees: Boolean = true,
    /** The language of the program: `java` (every program before TS3) or `typescript`. */
    val language: String = "java",
)

@Serializable
class CheckLimits(
    val maxSteps: Int,
    val maxCallDepth: Int,
    val maxOutputChars: Int,
    val maxHeapObjects: Int,
    val maxTextChars: Int,
)

@Serializable
class CheckRejected(
    val where: String,
    val source: String,
    /** One text per diagnostic, as [describeDiagnostic] writes it. */
    val diagnostics: List<String>,
    val language: String = "java",
)

/** What a run on the device ended with, in the terms of an expectation. */
class Actual(
    val stdout: String,
    val end: String,
    val exceptionType: String?,
    val exceptionMessage: String?,
)

/** Null when [actual] is what the program is expected to give; otherwise one line saying what differs. */
fun CheckProgram.mismatch(actual: Actual): String? {
    val parts = ArrayList<String>()
    // A run that overflows the stack in both: how deep each went is not compared, so what was printed before the
    // crash only has to agree as far as the shorter text goes (as V13 and CatalogTest do on the desktop).
    val bothOverflowed = end == End.UNCAUGHT && exceptionType == STACK_OVERFLOW && actual.end == End.UNCAUGHT && actual.exceptionType == STACK_OVERFLOW
    val sameOutput = if (bothOverflowed) stdout.startsWith(actual.stdout) || actual.stdout.startsWith(stdout) else actual.stdout == stdout
    if (!sameOutput) parts.add("output: expected ${quote(stdout)}, got ${quote(actual.stdout)}")
    if (actual.end != end || actual.exceptionType != exceptionType) {
        parts.add("ending: expected ${endText(end, exceptionType)}, got ${endText(actual.end, actual.exceptionType)}")
    } else if (messageChecked && actual.exceptionMessage != exceptionMessage) {
        parts.add("exception message: expected ${quote(exceptionMessage ?: "null")}, got ${quote(actual.exceptionMessage ?: "null")}")
    }
    return if (parts.isEmpty()) null else parts.joinToString("; ")
}

private fun endText(end: String, type: String?) = when (end) {
    End.UNCAUGHT -> "uncaught $type"
    End.LIMIT -> "the $type limit"
    else -> end
}

/** How a run ended, in the terms of an expectation: the end, the exception type or limit kind, and the message. */
fun endOf(outcome: Outcome): Triple<String, String?, String?> = when (outcome) {
    Outcome.Normal -> Triple(End.NORMAL, null, null)
    is Outcome.Uncaught -> Triple(End.UNCAUGHT, outcome.typeName, outcome.message)
    is Outcome.LimitHit -> Triple(End.LIMIT, outcome.limit.name, null)
}

/** The messages of these two are the interpreter's own wording; the JDK's depends on how the program was compiled. */
fun messageIsComparable(exceptionType: String?) =
    exceptionType != "NullPointerException" && exceptionType != "ClassCastException" && exceptionType != STACK_OVERFLOW

/** The JDK's StackOverflowError has no message and its depth is the JDK's own; see [mismatch]. */
const val STACK_OVERFLOW = "StackOverflowError"

fun describeDiagnostic(d: Diagnostic): String =
    "${d.kind} ${d.code} line ${d.span.startLine}${d.feature?.let { " [$it]" } ?: ""}: ${d.message}"

fun quote(text: String): String = "\"" + text.replace("\\", "\\\\").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t") + "\""
