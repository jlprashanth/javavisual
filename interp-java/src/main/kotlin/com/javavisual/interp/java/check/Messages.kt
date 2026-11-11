package com.javavisual.interp.java.check

import com.javavisual.trace.Diagnostic
import com.javavisual.trace.DiagnosticKind
import com.javavisual.trace.Span

/** The message templates of INTERPRETER_SPEC section 8.2. Only the syntax codes exist so far. */
internal object Messages {
    fun missingSemicolon(span: Span) =
        syntax("S001", span, "Missing ';' at the end of this statement.")

    fun braceNeverClosed(span: Span) =
        syntax("S002", span, "A '{' is never closed.")

    fun braceWithoutOpen(span: Span) =
        syntax("S002", span, "This '}' has no matching '{'.")

    /** [found] and [expected] are already in display form, for example `'x'` and `'('`. */
    fun unexpected(span: Span, found: String, expected: String?) =
        syntax("S003", span, "Java did not expect $found here.", expected?.let { "Expected $it." })

    fun unclosedString(span: Span) =
        syntax("S004", span, "This text is missing its closing \".")

    fun badChar(span: Span) =
        syntax("S005", span, "A char holds exactly one character.", "Use double quotes for text.")

    /** The catch-all for an internal failure, so the app never crashes on input. */
    fun couldNotRead() =
        syntax("S003", Span(1, 1, 1, 2), "JavaVisual could not read this program.")

    fun unsupported(span: Span, feature: String) =
        Diagnostic(DiagnosticKind.UNSUPPORTED, "U", span, "Not supported yet: $feature.", feature = feature)

    private fun syntax(code: String, span: Span, message: String, hint: String? = null) =
        Diagnostic(DiagnosticKind.SYNTAX, code, span, message, hint = hint)
}
