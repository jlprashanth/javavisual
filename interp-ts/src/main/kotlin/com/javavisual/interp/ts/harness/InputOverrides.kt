package com.javavisual.interp.ts.harness

import com.javavisual.interp.ts.ast.Program
import com.javavisual.interp.ts.ast.Stmt
import com.javavisual.interp.ts.eval.SourceText
import com.javavisual.trace.Diagnostic
import com.javavisual.trace.DiagnosticKind
import com.javavisual.trace.Span

/**
 * `RunRequest.inputOverrides` (FILE-mode tests): for each entry `name -> text`, the initializer of the first top-level
 * declaration named `name` is replaced by the expression `text`. A name with no such declaration is `H001`.
 */
internal object InputOverrides {
    sealed class Result {
        class Replaced(val source: String) : Result()
        class Missing(val diagnostic: Diagnostic) : Result()
    }

    fun apply(source: String, program: Program, overrides: Map<String, String>): Result {
        val text = SourceText(source)
        val edits = ArrayList<Triple<Int, Int, String>>()
        for ((name, replacement) in overrides) {
            val declarator = program.stmts.filterIsInstance<Stmt.VarDecl>().flatMap { it.decls }.firstOrNull { it.name == name && it.init != null }
            if (declarator == null) {
                return Result.Missing(
                    Diagnostic(
                        DiagnosticKind.HARNESS,
                        "H001",
                        Span(1, 1, 1, 1),
                        "The tests need a variable named $name declared at the top of the program.",
                    ),
                )
            }
            val span = declarator.init!!.span
            edits.add(Triple(text.offset(span.startLine, span.startCol), text.offset(span.endLine, span.endCol), replacement))
        }
        var result = source
        for ((from, to, replacement) in edits.sortedByDescending { it.first }) {
            result = result.substring(0, from) + replacement + result.substring(to)
        }
        return Result.Replaced(result)
    }
}
