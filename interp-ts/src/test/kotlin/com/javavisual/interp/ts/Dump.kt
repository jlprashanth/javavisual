package com.javavisual.interp.ts

import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.Trace
import com.javavisual.trace.brief
import com.javavisual.trace.show

/** A readable form of a trace for failure messages and for looking at what the interpreter did. */
object Dump {
    fun trace(t: Trace): String = buildString {
        for (s in t.steps) {
            append(s.index).append(" L").append(s.line).append(" ").append(s.event.brief(s.heap)).append(" | ").append(s.narration)
            val vars = s.frames.last().scopes.flatMap { it.variables }
            append("   {").append(vars.joinToString(", ") { it.name + "=" + it.value.show(s.heap) }).append("}\n")
        }
        append("stdout=").append(t.stdout.replace("\n", "\\n")).append(" outcome=").append(t.outcome).append("\n")
    }

    fun run(source: String, request: RunRequest = RunRequest(source)): String = when (val r = TsRuntime().run(request)) {
        is RunResult.Ran -> trace(r.trace)
        is RunResult.Rejected -> "REJECTED " + r.diagnostics.joinToString { "${it.kind} ${it.code} L${it.span.startLine}:${it.span.startCol} ${it.message} ${it.hint ?: ""}" }
    }
}
