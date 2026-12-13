package com.javavisual.interp.ts.lex

import com.javavisual.trace.Span

internal enum class TokType {
    IDENT,
    KEYWORD,

    /** `number` holds the value; `text` keeps the source form. */
    NUMBER,

    /** `10n`: read, then reported as unsupported. */
    BIGINT,

    /** `value` holds the decoded text. */
    STRING,

    /** One piece of a template literal; see [TemplatePart]. `value` holds the decoded text of the piece. */
    TEMPLATE,

    /** `/.../flags`: read, then reported as unsupported. */
    REGEX,

    /** Operators and punctuation; `text` says which. */
    OP,
    COMMENT,

    /** Something the scanner could not read; `error` says why. */
    ERROR,
    EOF,
}

/** A template literal is read as a head, middles and a tail around its `${ }` substitutions; one with none is FULL. */
internal enum class TemplatePart { FULL, HEAD, MIDDLE, TAIL }

internal enum class LexError { UNCLOSED_STRING, UNCLOSED_TEMPLATE, UNCLOSED_COMMENT, UNCLOSED_REGEX, BAD_ESCAPE, BAD_NUMBER, ILLEGAL_CHAR }

internal class TsToken(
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
    /** A line break lies between the previous token and this one (automatic semicolon insertion). */
    val nlBefore: Boolean,
    val value: String? = null,
    val number: Double = 0.0,
    val error: LexError? = null,
    val template: TemplatePart? = null,
) {
    val span: Span get() = Span(line, col, endLine, endCol)

    fun isOp(symbol: String): Boolean = type == TokType.OP && text == symbol

    fun isKeyword(word: String): Boolean = type == TokType.KEYWORD && text == word

    override fun toString(): String = "$type '$text' @$line:$col"
}

internal object TsWords {
    /** Reserved words of JavaScript and TypeScript, supported or not. `let`, `of`, `as`, `type` and the like are not reserved. */
    val KEYWORDS: Set<String> = setOf(
        "break", "case", "catch", "class", "const", "continue", "debugger", "default", "delete", "do", "else",
        "enum", "export", "extends", "false", "finally", "for", "function", "if", "import", "in", "instanceof",
        "new", "null", "return", "super", "switch", "this", "throw", "true", "try", "typeof", "var", "void",
        "while", "with",
    )

    /** Words that read as keywords in an editor but may still be names. */
    val CONTEXTUAL: Set<String> = setOf(
        "let", "of", "as", "type", "interface", "async", "await", "yield", "static", "readonly", "declare", "namespace",
        "abstract", "implements", "private", "protected", "public", "keyof", "satisfies", "is", "get", "set", "from",
    )

    /** Names of the primitive types, written in type positions. */
    val TYPE_NAMES: Set<String> = setOf("number", "string", "boolean", "any", "unknown", "never", "object", "bigint", "symbol")

    /** Longest first, so the scanner can take the first one that matches. */
    val OPERATORS: List<String> = listOf(
        ">>>=", "...", "===", "!==", "**=", "<<=", ">>=", ">>>", "&&=", "||=", "??=",
        "=>", "==", "!=", "<=", ">=", "&&", "||", "??", "?.", "++", "--", "**", "+=", "-=", "*=", "/=", "%=",
        "&=", "|=", "^=", "<<", ">>",
        "+", "-", "*", "/", "%", "=", "<", ">", "!", "~", "?", ":", "&", "|", "^",
        "(", ")", "{", "}", "[", "]", ";", ",", ".", "@", "#",
    )

    val PUNCTUATION: Set<String> = setOf("(", ")", "{", "}", "[", "]", ";", ",", ".", "...", "@", "#")
}
