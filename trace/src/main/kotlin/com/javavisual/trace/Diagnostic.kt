package com.javavisual.trace

enum class DiagnosticKind { SYNTAX, COMPILE, UNSUPPORTED, HARNESS }

data class Diagnostic(
    val kind: DiagnosticKind,
    /** "S001", "E004", "U", "H001". */
    val code: String,
    val span: Span,
    /** Plain English, one sentence, shown as is. */
    val message: String,
    /** UNSUPPORTED only: the registry display name. */
    val feature: String? = null,
    /** Optional second short sentence. */
    val hint: String? = null,
)
