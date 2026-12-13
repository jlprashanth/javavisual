package com.javavisual.interp.java.harness

import com.javavisual.interp.java.ast.CompilationUnit
import com.javavisual.interp.java.ast.Stmt
import com.javavisual.interp.java.check.Messages
import com.javavisual.interp.java.eval.SourceText
import com.javavisual.trace.Diagnostic

/**
 * The inputs of a FILE-mode test (INTERPRETER_SPEC section 10.1): for each entry
 * `name -> text`, the initializer of the first local variable named `name` that is declared
 * directly in the body of `main` becomes the expression `text`.
 *
 * The parsed program says where each initializer is; the new text is put in its place and the
 * result is read again from the start. So a trace of the run shows the value the test gave,
 * and every position in it is a position of the program that really ran.
 */
internal object InputOverrides {
    sealed interface Result {
        /** The program with every input in place. */
        class Replaced(val source: String) : Result

        /** `main` does not declare one of the inputs with a value. */
        class Missing(val diagnostic: Diagnostic) : Result
    }

    private class Edit(val from: Int, val to: Int, val replacement: String)

    fun apply(source: String, unit: CompilationUnit, overrides: Map<String, String>): Result {
        if (overrides.isEmpty()) return Result.Replaced(source)
        // A program without main is rejected by the checker, which says so.
        val entry = unit.entry
            ?: unit.classes.firstOrNull { it.name == "Main" && it.methods.any { m -> m.name == "main" } }
            ?: unit.classes.firstOrNull { it.methods.any { m -> m.name == "main" } }
        val main = entry?.methods?.firstOrNull { it.name == "main" } ?: return Result.Replaced(source)
        val declared = main.body.statements.filterIsInstance<Stmt.LocalVar>().flatMap { it.declarators }
        val text = SourceText(source)

        val edits = ArrayList<Edit>()
        for ((name, replacement) in overrides) {
            val init = declared.firstOrNull { it.name == name }?.init ?: return Result.Missing(Messages.inputMissing(main.nameSpan, name))
            val span = init.span
            edits.add(Edit(text.offset(span.startLine, span.startCol), text.offset(span.endLine, span.endCol), replacement))
        }
        // From the end of the file to its start, so an edit never moves one that is still to come.
        val out = StringBuilder(source)
        for (edit in edits.sortedByDescending { it.from }) out.replace(edit.from, edit.to, edit.replacement)
        return Result.Replaced(out.toString())
    }
}
