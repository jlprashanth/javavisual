package com.javavisual.web

import com.javavisual.interp.java.JavaRuntime
import com.javavisual.trace.RuntimeRegistry
import org.teavm.jso.JSExport

// The Java engine's exported functions, called by the page's worker.

private val registry by lazy { RuntimeRegistry(listOf(JavaRuntime())) }

fun main() {}

@JSExport
fun watch(lesson: String, answer: Answer) = inThread(answer) { watchJson(registry, lesson) }

@JSExport
fun writeInfo(lesson: String, answer: Answer) = inThread(answer) { writeInfoJson(registry, lesson) }

@JSExport
fun gradeWrite(lesson: String, generic: String, code: String, answer: Answer) =
    inThread(answer) { gradeWriteJson(registry, lesson, generic, code) }

@JSExport
fun gradeBug(lesson: String, generic: String, answer: Answer) =
    inThread(answer) { gradeBugJson(registry, lesson, generic, stopAtFirstFailure = true) }
