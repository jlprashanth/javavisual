package com.javavisual.interp.java.lex

/**
 * Hand-written scanner. Knows every Java keyword and operator, including unsupported ones,
 * so the feature scanner can name them. Never throws: text it cannot read becomes an ERROR token.
 */
internal class Lexer(private val src: String) {
    private var pos = 0
    private var line = 1
    private var col = 1
    private val out = ArrayList<JavaToken>(src.length / 4 + 8)

    /** All tokens in source order, comments included, ending with one EOF token. */
    fun lex(): List<JavaToken> {
        while (true) {
            skipWhitespace()
            if (pos >= src.length) break
            scanToken()
        }
        out.add(JavaToken(TokType.EOF, "", pos, pos, line, col, line, col))
        return out
    }

    private fun skipWhitespace() {
        while (pos < src.length) {
            val c = src[pos]
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == '\u000C') advance() else break
        }
    }

    /** Moves one character forward, keeping line and column right for \n, \r\n and \r. */
    private fun advance() {
        val c = src[pos++]
        if (c == '\n' || (c == '\r' && !(pos < src.length && src[pos] == '\n'))) {
            line++
            col = 1
        } else if (c != '\r') {
            col++
        }
    }

    private fun peek(offset: Int = 0): Char = if (pos + offset < src.length) src[pos + offset] else '\u0000'

    private fun scanToken() {
        val start = pos
        val startLine = line
        val startCol = col
        val c = src[pos]

        fun emit(
            type: TokType,
            value: String? = null,
            error: LexError? = null,
            nonDecimal: Boolean = false,
            unicodeEscape: Boolean = false,
            text: String? = null,
        ) {
            out.add(
                JavaToken(
                    type, text ?: src.substring(start, pos), start, pos, startLine, startCol, line, col,
                    value, error, nonDecimal, unicodeEscape,
                ),
            )
        }

        when {
            c == '/' && peek(1) == '/' -> {
                while (pos < src.length && src[pos] != '\n' && src[pos] != '\r') advance()
                emit(TokType.COMMENT)
            }
            c == '/' && peek(1) == '*' -> {
                advance()
                advance()
                var closed = false
                while (pos < src.length) {
                    if (src[pos] == '*' && peek(1) == '/') {
                        advance()
                        advance()
                        closed = true
                        break
                    }
                    advance()
                }
                if (closed) emit(TokType.COMMENT) else emit(TokType.ERROR, error = LexError.UNCLOSED_COMMENT)
            }
            Character.isJavaIdentifierStart(c) -> {
                while (pos < src.length && Character.isJavaIdentifierPart(src[pos])) advance()
                val word = src.substring(start, pos)
                emit(if (word in JavaWords.KEYWORDS) TokType.KEYWORD else TokType.IDENT, text = word)
            }
            c in '0'..'9' || (c == '.' && peek(1) in '0'..'9') -> scanNumber(::emit)
            c == '"' -> if (peek(1) == '"' && peek(2) == '"') scanTextBlock(::emit) else scanString(::emit)
            c == '\'' -> scanChar(::emit)
            else -> {
                val op = JavaWords.OPERATORS.firstOrNull { src.startsWith(it, pos) }
                if (op != null) {
                    repeat(op.length) { advance() }
                    emit(TokType.OP, text = op)
                } else {
                    advance()
                    // A backslash outside a literal can only be the start of a unicode escape.
                    val unicode = c == '\\' && peek() == 'u'
                    emit(TokType.ERROR, error = LexError.ILLEGAL_CHAR, unicodeEscape = unicode)
                }
            }
        }
    }

    private fun scanNumber(emit: Emit) {
        var nonDecimal = false
        var isFloating = false
        val first = src[pos]
        val radixChar = peek(1)
        if (first == '0' && (radixChar == 'x' || radixChar == 'X' || radixChar == 'b' || radixChar == 'B')) {
            nonDecimal = true
            advance()
            advance()
            while (pos < src.length && (Character.isLetterOrDigit(src[pos]) || src[pos] == '_')) {
                // The type suffix is consumed below.
                if ((src[pos] == 'L' || src[pos] == 'l') && !Character.isLetterOrDigit(peek(1))) break
                advance()
            }
        } else {
            val digitsStart = pos
            while (pos < src.length && (src[pos] in '0'..'9' || src[pos] == '_')) {
                if (src[pos] == '_') nonDecimal = true
                advance()
            }
            val intDigits = pos - digitsStart
            if (peek() == '.' && peek(1) != '.' && !Character.isJavaIdentifierStart(peek(1))) {
                isFloating = true
                advance()
                while (pos < src.length && (src[pos] in '0'..'9' || src[pos] == '_')) advance()
            }
            if (peek() == 'e' || peek() == 'E') {
                val sign = if (peek(1) == '+' || peek(1) == '-') 1 else 0
                if (peek(1 + sign) in '0'..'9') {
                    isFloating = true
                    repeat(1 + sign) { advance() }
                    while (pos < src.length && src[pos] in '0'..'9') advance()
                }
            }
            val suffix = peek()
            val willBeFloating = isFloating || suffix == 'f' || suffix == 'F' || suffix == 'd' || suffix == 'D'
            // A whole number that starts with 0 and has more digits is octal.
            if (!willBeFloating && first == '0' && intDigits > 1) nonDecimal = true
        }

        var type = if (isFloating) TokType.DOUBLE else TokType.INT
        when (peek()) {
            'L', 'l' -> if (!isFloating) {
                advance()
                type = TokType.LONG
            }
            'f', 'F' -> if (!nonDecimal || isFloating) {
                advance()
                type = TokType.FLOAT
            }
            'd', 'D' -> if (!nonDecimal || isFloating) {
                advance()
                type = TokType.DOUBLE
            }
        }
        if (pos < src.length && Character.isJavaIdentifierPart(src[pos])) {
            while (pos < src.length && Character.isJavaIdentifierPart(src[pos])) advance()
            emit(TokType.ERROR, null, LexError.BAD_NUMBER, nonDecimal, false, null)
        } else {
            emit(type, null, null, nonDecimal, false, null)
        }
    }

    private fun scanString(emit: Emit) {
        advance() // opening quote
        val value = StringBuilder()
        var badEscape = false
        var unicode = false
        while (true) {
            if (pos >= src.length || src[pos] == '\n' || src[pos] == '\r') {
                emit(TokType.ERROR, null, LexError.UNCLOSED_STRING, false, unicode, null)
                return
            }
            val c = src[pos]
            if (c == '"') {
                advance()
                break
            }
            if (c == '\\') {
                when (readEscape(value)) {
                    Escape.BAD -> badEscape = true
                    Escape.UNICODE -> unicode = true
                    Escape.OK -> {}
                }
            } else {
                value.append(c)
                advance()
            }
        }
        if (badEscape && !unicode) {
            emit(TokType.ERROR, null, LexError.BAD_ESCAPE, false, false, null)
        } else {
            emit(TokType.STRING, value.toString(), null, false, unicode, null)
        }
    }

    private fun scanTextBlock(emit: Emit) {
        repeat(3) { advance() }
        while (pos < src.length && !src.startsWith("\"\"\"", pos)) {
            if (src[pos] == '\\' && pos + 1 < src.length) advance()
            advance()
        }
        if (pos < src.length) repeat(3) { advance() }
        emit(TokType.TEXT_BLOCK, null, null, false, false, null)
    }

    private fun scanChar(emit: Emit) {
        advance() // opening quote
        val value = StringBuilder()
        var escape = Escape.OK
        val c = peek()
        val hasOne = when {
            pos >= src.length || c == '\n' || c == '\r' || c == '\'' -> false
            c == '\\' -> {
                escape = readEscape(value)
                true
            }
            else -> {
                value.append(c)
                advance()
                true
            }
        }
        if (hasOne && peek() == '\'') {
            advance()
            when (escape) {
                Escape.OK -> emit(TokType.CHAR, value.toString(), null, false, false, null)
                Escape.UNICODE -> emit(TokType.CHAR, value.toString(), null, false, true, null)
                Escape.BAD -> emit(TokType.ERROR, null, LexError.BAD_ESCAPE, false, false, null)
            }
            return
        }
        // Not exactly one character. Take everything up to the closing quote on this line, if any.
        var close = pos
        while (close < src.length && src[close] != '\n' && src[close] != '\r' && src[close] != '\'') close++
        if (close < src.length && src[close] == '\'') {
            while (pos <= close) advance()
        } else {
            while (pos < src.length && Character.isJavaIdentifierPart(src[pos])) advance()
        }
        emit(TokType.ERROR, null, LexError.BAD_CHAR, false, escape == Escape.UNICODE, null)
    }

    private enum class Escape { OK, BAD, UNICODE }

    /** Reads one backslash escape at the current position and appends what it stands for. */
    private fun readEscape(into: StringBuilder): Escape {
        advance() // the backslash
        if (pos >= src.length || src[pos] == '\n' || src[pos] == '\r') return Escape.BAD
        val c = src[pos]
        when (c) {
            'n' -> into.append('\n')
            't' -> into.append('\t')
            'b' -> into.append('\b')
            'r' -> into.append('\r')
            'f' -> into.append('\u000C')
            's' -> into.append(' ')
            '\\' -> into.append('\\')
            '\'' -> into.append('\'')
            '"' -> into.append('"')
            'u' -> {
                advance()
                while (peek() == 'u') advance()
                var digits = 0
                while (digits < 4 && Character.digit(peek(), 16) >= 0) {
                    advance()
                    digits++
                }
                into.append('?')
                return Escape.UNICODE
            }
            in '0'..'7' -> {
                var code = 0
                var digits = 0
                val max = if (c <= '3') 3 else 2
                while (digits < max && peek() in '0'..'7') {
                    code = code * 8 + (peek() - '0')
                    advance()
                    digits++
                }
                into.append(code.toChar())
                return Escape.OK
            }
            else -> {
                advance()
                return Escape.BAD
            }
        }
        advance()
        return Escape.OK
    }
}

private typealias Emit = (TokType, String?, LexError?, Boolean, Boolean, String?) -> Unit
