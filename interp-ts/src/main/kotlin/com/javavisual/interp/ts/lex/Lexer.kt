package com.javavisual.interp.ts.lex

import java.math.BigInteger

/**
 * Hand-written scanner for TypeScript. It reads every token the language has, including the ones the interpreter does not run
 * yet (the feature scanner names those). It never throws: what it cannot read becomes an ERROR token. Also backs `tokenize()`.
 */
internal class Lexer(private val src: String) {
    private val tokens = ArrayList<TsToken>()
    private var pos = 0
    private var line = 1
    private var col = 1
    private var sawNewline = false

    /** One entry per open `${`: the number of `{` opened inside it that are not closed yet. */
    private val substitutions = ArrayList<Int>()

    fun lex(): List<TsToken> {
        while (true) {
            skipBlanks()
            if (pos >= src.length) {
                tokens.add(token(TokType.EOF, pos, line, col, "", null))
                return tokens
            }
            scanToken()
        }
    }

    private fun isLineBreak(c: Char) = c == '\n' || c == '\r' || c == ' ' || c == ' '

    private fun peek(offset: Int = 0): Char = if (pos + offset < src.length) src[pos + offset] else '\u0000'

    private fun advance(): Char {
        val c = src[pos++]
        if (c == '\n' || c == ' ' || c == ' ') {
            line++
            col = 1
        } else if (c == '\r') {
            if (pos < src.length && src[pos] == '\n') {
                pos++
            }
            line++
            col = 1
        } else {
            col++
        }
        return c
    }

    private fun skipBlanks() {
        while (pos < src.length) {
            val c = src[pos]
            if (isLineBreak(c)) {
                sawNewline = true
                advance()
            } else if (c == ' ' || c == '\t' || c == '\u000B' || c == '\u000C' || c == ' ' || c == '﻿' || Character.isSpaceChar(c)) {
                advance()
            } else {
                return
            }
        }
    }

    private fun token(
        type: TokType,
        start: Int,
        startLine: Int,
        startCol: Int,
        text: String,
        value: String?,
        number: Double = 0.0,
        error: LexError? = null,
        template: TemplatePart? = null,
    ): TsToken {
        val t = TsToken(type, text, start, pos, startLine, startCol, line, col, sawNewline, value, number, error, template)
        sawNewline = false
        return t
    }

    private fun add(type: TokType, start: Int, startLine: Int, startCol: Int, value: String? = null, number: Double = 0.0, error: LexError? = null, template: TemplatePart? = null) {
        tokens.add(token(type, start, startLine, startCol, src.substring(start, pos), value, number, error, template))
    }

    private fun scanToken() {
        val start = pos
        val startLine = line
        val startCol = col
        val c = src[pos]
        when {
            c == '/' && peek(1) == '/' -> {
                while (pos < src.length && !isLineBreak(src[pos])) advance()
                addComment(start, startLine, startCol)
            }
            c == '/' && peek(1) == '*' -> {
                advance()
                advance()
                var closed = false
                var sawBreak = false
                while (pos < src.length) {
                    if (src[pos] == '*' && peek(1) == '/') {
                        advance()
                        advance()
                        closed = true
                        break
                    }
                    if (isLineBreak(src[pos])) sawBreak = true
                    advance()
                }
                addComment(start, startLine, startCol, if (closed) null else LexError.UNCLOSED_COMMENT)
                // A comment that spans lines counts as a line break for automatic semicolon insertion.
                if (sawBreak) sawNewline = true
            }
            isIdentStart(c) -> {
                while (pos < src.length && isIdentPart(src[pos])) advance()
                val word = src.substring(start, pos)
                add(if (word in TsWords.KEYWORDS) TokType.KEYWORD else TokType.IDENT, start, startLine, startCol, word)
            }
            c.isDigit() || (c == '.' && peek(1).isDigit()) -> number(start, startLine, startCol)
            c == '"' || c == '\'' -> string(c, start, startLine, startCol)
            c == '`' -> {
                advance()
                template(start, startLine, startCol, opening = true)
            }
            c == '}' && substitutions.isNotEmpty() && substitutions.last() == 0 -> {
                substitutions.removeAt(substitutions.lastIndex)
                advance()
                template(start, startLine, startCol, opening = false)
            }
            c == '/' && regexAllowed() -> regex(start, startLine, startCol)
            else -> operator(start, startLine, startCol)
        }
    }

    private fun addComment(start: Int, startLine: Int, startCol: Int, error: LexError? = null) {
        // A comment is a token for the editor; the parser filters them out. It must not clear the pending line break.
        val before = sawNewline
        tokens.add(token(TokType.COMMENT, start, startLine, startCol, src.substring(start, pos), null, error = error))
        sawNewline = before
    }

    private fun isIdentStart(c: Char) = c == '$' || c == '_' || Character.isLetter(c) || (c.code > 127 && Character.isUnicodeIdentifierStart(c))

    private fun isIdentPart(c: Char) =
        c == '$' || c == '_' || Character.isLetterOrDigit(c) || (c.code > 127 && Character.isUnicodeIdentifierPart(c)) || c == '‌' || c == '‍'

    /** A `/` starts a regular expression unless the token before it ends an operand. */
    private fun regexAllowed(): Boolean {
        val prev = tokens.lastOrNull { it.type != TokType.COMMENT } ?: return true
        return when (prev.type) {
            TokType.NUMBER, TokType.BIGINT, TokType.STRING, TokType.IDENT, TokType.REGEX -> false
            TokType.TEMPLATE -> prev.template == TemplatePart.HEAD || prev.template == TemplatePart.MIDDLE
            TokType.KEYWORD -> prev.text !in setOf("this", "super", "null", "true", "false")
            TokType.OP -> prev.text !in setOf(")", "]", "}", "++", "--")
            else -> true
        }
    }

    private fun regex(start: Int, startLine: Int, startCol: Int) {
        advance()
        var inClass = false
        var closed = false
        while (pos < src.length && !isLineBreak(src[pos])) {
            val c = advance()
            if (c == '\\' && pos < src.length && !isLineBreak(src[pos])) {
                advance()
            } else if (c == '[') {
                inClass = true
            } else if (c == ']') {
                inClass = false
            } else if (c == '/' && !inClass) {
                closed = true
                break
            }
        }
        if (!closed) {
            add(TokType.ERROR, start, startLine, startCol, error = LexError.UNCLOSED_REGEX)
            return
        }
        while (pos < src.length && isIdentPart(src[pos])) advance()
        add(TokType.REGEX, start, startLine, startCol)
    }

    private fun operator(start: Int, startLine: Int, startCol: Int) {
        for (op in TsWords.OPERATORS) {
            if (src.startsWith(op, pos)) {
                // `?.` followed by a digit is `?` and a number: `a?.5:1`.
                if (op == "?." && peek(2).isDigit()) continue
                repeat(op.length) { advance() }
                when (op) {
                    "{" -> if (substitutions.isNotEmpty()) substitutions[substitutions.lastIndex] = substitutions.last() + 1
                    "}" -> if (substitutions.isNotEmpty()) substitutions[substitutions.lastIndex] = substitutions.last() - 1
                }
                add(TokType.OP, start, startLine, startCol, op)
                return
            }
        }
        advance()
        add(TokType.ERROR, start, startLine, startCol, error = LexError.ILLEGAL_CHAR)
    }

    // ---- Numbers ----

    private fun number(start: Int, startLine: Int, startCol: Int) {
        fun fail(error: LexError = LexError.BAD_NUMBER) {
            while (pos < src.length && (isIdentPart(src[pos]) || src[pos] == '.')) advance()
            add(TokType.ERROR, start, startLine, startCol, error = error)
        }

        fun digits(radix: Int): String {
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos]
                if (ch == '_' && sb.isNotEmpty() && Character.digit(peek(1), radix) >= 0) {
                    advance()
                } else if (Character.digit(ch, radix) >= 0) {
                    sb.append(advance())
                } else {
                    break
                }
            }
            return sb.toString()
        }

        if (src[pos] == '0' && peek(1).lowercaseChar() in "xob") {
            val radix = when (peek(1).lowercaseChar()) {
                'x' -> 16
                'o' -> 8
                else -> 2
            }
            advance()
            advance()
            val body = digits(radix)
            if (body.isEmpty()) return fail()
            if (peek() == 'n') {
                advance()
                add(TokType.BIGINT, start, startLine, startCol, body)
                return
            }
            if (pos < src.length && isIdentPart(src[pos])) return fail()
            add(TokType.NUMBER, start, startLine, startCol, number = BigInteger(body, radix).toDouble())
            return
        }
        // A leading zero followed by digits is a legacy octal number, which strict mode (and TypeScript) refuses.
        if (src[pos] == '0' && peek(1).isDigit()) return fail()

        val text = StringBuilder()
        text.append(digits(10))
        if (peek() == 'n' && text.isNotEmpty()) {
            advance()
            add(TokType.BIGINT, start, startLine, startCol, text.toString())
            return
        }
        if (peek() == '.') {
            advance()
            text.append('.')
            text.append(digits(10))
        }
        if (peek() == 'e' || peek() == 'E') {
            val sign = peek(1)
            val hasDigits = peek(1).isDigit() || ((sign == '+' || sign == '-') && peek(2).isDigit())
            if (!hasDigits) return fail()
            advance()
            text.append('e')
            if (sign == '+' || sign == '-') text.append(advance())
            text.append(digits(10))
        }
        if (pos < src.length && isIdentPart(src[pos])) return fail()
        val literal = text.toString()
        add(TokType.NUMBER, start, startLine, startCol, number = literal.toDouble())
    }

    // ---- Strings and templates ----

    private fun string(quote: Char, start: Int, startLine: Int, startCol: Int) {
        advance()
        val sb = StringBuilder()
        while (true) {
            if (pos >= src.length || (isLineBreak(src[pos]) && src[pos] != ' ' && src[pos] != ' ')) {
                add(TokType.ERROR, start, startLine, startCol, error = LexError.UNCLOSED_STRING)
                return
            }
            val c = advance()
            if (c == quote) break
            if (c == '\\') {
                if (!escape(sb, inTemplate = false)) {
                    // Skip to the end of the string so one bad escape is one error.
                    while (pos < src.length && !isLineBreak(src[pos]) && src[pos] != quote) advance()
                    if (pos < src.length && src[pos] == quote) advance()
                    add(TokType.ERROR, start, startLine, startCol, error = LexError.BAD_ESCAPE)
                    return
                }
            } else {
                sb.append(c)
            }
        }
        add(TokType.STRING, start, startLine, startCol, sb.toString())
    }

    /** Reads what follows a backslash. False when it is not a valid escape. */
    private fun escape(sb: StringBuilder, inTemplate: Boolean): Boolean {
        if (pos >= src.length) return false
        val c = advance()
        when (c) {
            'n' -> sb.append('\n')
            't' -> sb.append('\t')
            'r' -> sb.append('\r')
            'b' -> sb.append('\b')
            'f' -> sb.append('\u000C')
            'v' -> sb.append('\u000B')
            '0' -> if (peek().isDigit()) return false else sb.append('\u0000')
            '1', '2', '3', '4', '5', '6', '7', '8', '9' -> return false
            'x' -> {
                val hex = hexDigits(2) ?: return false
                sb.append(hex.toInt(16).toChar())
            }
            'u' -> {
                if (peek() == '{') {
                    advance()
                    val body = StringBuilder()
                    while (pos < src.length && src[pos] != '}' && Character.digit(src[pos], 16) >= 0) body.append(advance())
                    if (peek() != '}' || body.isEmpty()) return false
                    advance()
                    val cp = body.toString().toLongOrNull(16) ?: return false
                    if (cp > 0x10FFFF) return false
                    sb.appendCodePoint(cp.toInt())
                } else {
                    val hex = hexDigits(4) ?: return false
                    sb.append(hex.toInt(16).toChar())
                }
            }
            '\r', '\n', ' ', ' ' -> {} // a line continuation: nothing is added
            else -> sb.append(c)
        }
        return true
    }

    private fun hexDigits(n: Int): String? {
        val sb = StringBuilder()
        repeat(n) {
            if (pos >= src.length || Character.digit(src[pos], 16) < 0) return null
            sb.append(advance())
        }
        return sb.toString()
    }

    /** Reads template text up to the next `${` or the closing backtick; the opening backtick or `}` is already consumed. */
    private fun template(start: Int, startLine: Int, startCol: Int, opening: Boolean) {
        val sb = StringBuilder()
        while (true) {
            if (pos >= src.length) {
                add(TokType.ERROR, start, startLine, startCol, error = LexError.UNCLOSED_TEMPLATE)
                return
            }
            val c = advance()
            when {
                c == '`' -> {
                    add(TokType.TEMPLATE, start, startLine, startCol, sb.toString(), template = if (opening) TemplatePart.FULL else TemplatePart.TAIL)
                    return
                }
                c == '$' && peek() == '{' -> {
                    advance()
                    substitutions.add(0)
                    add(TokType.TEMPLATE, start, startLine, startCol, sb.toString(), template = if (opening) TemplatePart.HEAD else TemplatePart.MIDDLE)
                    return
                }
                c == '\\' -> {
                    if (!escape(sb, inTemplate = true)) {
                        add(TokType.ERROR, start, startLine, startCol, error = LexError.BAD_ESCAPE)
                        return
                    }
                }
                c == '\r' -> {
                    // A template normalizes \r\n and \r to \n.
                    sb.append('\n')
                }
                else -> sb.append(c)
            }
        }
    }
}
