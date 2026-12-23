package com.javavisual.web.ts

import com.javavisual.interp.ts.TsRuntime
import com.javavisual.trace.RuntimeRegistry
import com.javavisual.web.Answer
import com.javavisual.web.gradeBugJson
import com.javavisual.web.inThread
import org.teavm.jso.JSExport

// The TypeScript engine's exported function: the page only grades a planted bug with it.

private val registry by lazy { RuntimeRegistry(listOf(TsRuntime())) }

fun main() {}

@JSExport
fun gradeBug(lesson: String, generic: String, answer: Answer) =
    inThread(answer) { gradeBugJson(registry, lesson, generic, stopAtFirstFailure = true) }
