package com.javavisual.interp.java.lex

import com.javavisual.trace.Span

internal enum class TokType {
    IDENT,
    KEYWORD,

    /** Number literals. `text` keeps the source form, suffix included. */
    INT,
    LONG,
    FLOAT,
    DOUBLE,

    /** `value` holds the decoded character or text. */
    CHAR,
    STRING,
    TEXT_BLOCK,

    /** Operators and punctuation; `text` says which. */
    OP,
    COMMENT,

    /** Something the scanner could not read; `error` says why. */
    ERROR,
    EOF,
}

internal enum class LexError { UNCLOSED_STRING, BAD_CHAR, UNCLOSED_COMMENT, BAD_ESCAPE, BAD_NUMBER, ILLEGAL_CHAR }

internal class JavaToken(
    val type: TokType,
    /** The exact source text. */
    val text: String,
    /** Offsets into the source; `end` is exclusive. */
    val start: Int,
    val end: Int,
    /** 1-based position of the first character. */
    val line: Int,
    val col: Int,
    /** 1-based position just after the last character. */
    val endLine: Int,
    val endCol: Int,
    val value: String? = null,
    val error: LexError? = null,
    /** A number written in hex, octal or binary, or with `_`. */
    val nonDecimal: Boolean = false,
    /** Contains a `\u....` escape. */
    val unicodeEscape: Boolean = false,
) {
    val span: Span get() = Span(line, col, endLine, endCol)

    fun isSym(symbol: String): Boolean = (type == TokType.OP || type == TokType.KEYWORD) && text == symbol

    override fun toString(): String = "$type '$text' @$line:$col"
}

internal object JavaWords {
    /** Every reserved word of Java, supported or not. */
    val KEYWORDS: Set<String> = setOf(
        "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class", "const",
        "continue", "default", "do", "double", "else", "enum", "extends", "final", "finally", "float",
        "for", "goto", "if", "implements", "import", "instanceof", "int", "interface", "long", "native",
        "new", "package", "private", "protected", "public", "return", "short", "static", "strictfp",
        "super", "switch", "synchronized", "this", "throw", "throws", "transient", "try", "void",
        "volatile", "while", "true", "false", "null",
    )

    val PRIMITIVE_TYPES: Set<String> = setOf("boolean", "byte", "char", "short", "int", "long", "float", "double")

    val MODIFIERS: Set<String> = setOf(
        "public", "private", "protected", "static", "final", "abstract", "native", "synchronized",
        "transient", "volatile", "strictfp", "default",
    )

    /** Longest first, so the scanner can take the first one that matches. */
    val OPERATORS: List<String> = listOf(
        ">>>=",
        "<<=", ">>=", ">>>", "...",
        "->", "::", "++", "--", "&&", "||", "==", "!=", "<=", ">=",
        "+=", "-=", "*=", "/=", "%=", "&=", "|=", "^=", "<<", ">>",
        "+", "-", "*", "/", "%", "=", "<", ">", "!", "~", "?", ":", "&", "|", "^",
        "(", ")", "{", "}", "[", "]", ";", ",", ".", "@",
    )

    val PUNCTUATION: Set<String> = setOf("(", ")", "{", "}", "[", "]", ";", ",", ".", "...", "@", "::")
}
