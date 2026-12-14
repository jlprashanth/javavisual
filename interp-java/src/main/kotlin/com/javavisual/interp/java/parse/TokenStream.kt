package com.javavisual.interp.java.parse

import com.javavisual.interp.java.check.Messages
import com.javavisual.interp.java.lex.JavaToken
import com.javavisual.interp.java.lex.JavaWords
import com.javavisual.interp.java.lex.LexError
import com.javavisual.interp.java.lex.TokType
import com.javavisual.trace.Diagnostic
import com.javavisual.trace.Span

/** The one syntax error that stops parsing. Carries no stack trace: it is control flow. */
internal class SyntaxError(
    val diagnostic: Diagnostic,
    /** Source offset of the token the parser stopped at. */
    val offset: Int,
    /** True when the parser ran out of tokens. */
    val atEof: Boolean,
) : Exception() {
    override fun fillInStackTrace(): Throwable = this
}

/** A cursor over the tokens (comments removed) shared by the statement and expression parsers. */
internal class TokenStream(all: List<JavaToken>) {
    private val tokens: MutableList<JavaToken> = all.filter { it.type != TokType.COMMENT }.toMutableList()
    private var pos = 0

    fun peek(offset: Int = 0): JavaToken = tokens[minOf(pos + offset, tokens.lastIndex)]

    /** The token consumed last. */
    val previous: JavaToken get() = tokens[maxOf(pos - 1, 0)]

    val atEnd: Boolean get() = peek().type == TokType.EOF

    fun next(): JavaToken {
        val token = tokens[pos]
        if (token.type != TokType.EOF) pos++
        return token
    }

    fun at(symbol: String): Boolean = peek().isSym(symbol)

    /**
     * The `>` that closes type arguments. `List<List<Integer>>` is lexed with a `>>` at the end: one `>` is taken out of it
     * and the rest stays for the next closing bracket.
     */
    fun expectCloseAngle(): JavaToken {
        val token = peek()
        if (token.isSym(">")) return next()
        if (token.type == TokType.OP && (token.text == ">>" || token.text == ">>>")) {
            val first = JavaToken(TokType.OP, ">", token.start, token.start + 1, token.line, token.col, token.line, token.col + 1)
            val rest = JavaToken(
                TokType.OP, token.text.substring(1), token.start + 1, token.end, token.line, token.col + 1, token.endLine, token.endCol,
            )
            tokens[pos] = rest
            tokens.add(pos, first)
            return next()
        }
        fail("'>'")
    }

    /**
     * Where the type arguments that start at [from] (a `<`) end: the index just after the closing `>`, or null when what
     * follows is not a list of types (`a < b`). Only looks; nothing is consumed.
     */
    fun skipTypeArgs(from: Int): Int? {
        if (!peek(from).isSym("<")) return null
        var depth = 0
        var k = from
        while (true) {
            val t = peek(k)
            when {
                t.type == TokType.EOF -> return null
                t.isSym("<") -> depth++
                t.isSym(">") -> depth--
                t.type == TokType.OP && t.text == ">>" -> depth -= 2
                t.type == TokType.OP && t.text == ">>>" -> depth -= 3
                t.type == TokType.IDENT -> {}
                t.type == TokType.KEYWORD && t.text in JavaWords.PRIMITIVE_TYPES -> {}
                t.type == TokType.KEYWORD && (t.text == "extends" || t.text == "super") -> {}
                t.isSym(",") || t.isSym(".") || t.isSym("?") || t.isSym("[") || t.isSym("]") || t.isSym("&") -> {}
                else -> return null
            }
            k++
            // A `>>` may close this list and the one around it (`Map<String, List<Integer>>`): a depth below 0 is fine.
            if (depth <= 0) return k
        }
    }

    fun accept(symbol: String): Boolean {
        if (!at(symbol)) return false
        pos++
        return true
    }

    fun expect(symbol: String): JavaToken {
        if (at(symbol)) return next()
        val found = peek()
        if (symbol == ";" && found.type != TokType.ERROR && pos > 0) {
            // Point at the end of the statement, not at whatever comes after it.
            val last = previous
            val span = Span(last.endLine, last.endCol, last.endLine, last.endCol + 1)
            throw SyntaxError(Messages.missingSemicolon(span), found.start, atEof = false)
        }
        fail("'$symbol'")
    }

    fun expectIdent(what: String = "a name"): JavaToken {
        if (peek().type == TokType.IDENT) return next()
        fail(what)
    }

    /** The current token is not allowed here. [expected] is in display form, for example `'('`. */
    fun fail(expected: String?): Nothing {
        val token = peek()
        val diagnostic = when (token.type) {
            TokType.ERROR -> lexError(token)
            TokType.EOF -> Messages.unexpected(token.span.atLeastOneColumn(), "the end of the file", expected)
            else -> Messages.unexpected(token.span, display(token), expected)
        }
        throw SyntaxError(diagnostic, token.start, atEof = token.type == TokType.EOF)
    }

    private fun lexError(token: JavaToken): Diagnostic = when (token.error) {
        LexError.UNCLOSED_STRING -> Messages.unclosedString(token.span)
        LexError.BAD_CHAR -> Messages.badChar(token.span)
        LexError.UNCLOSED_COMMENT -> Messages.unexpected(token.span.firstLineOnly(), "a comment that never ends", "'*/'")
        else -> Messages.unexpected(token.span, display(token), null)
    }

    companion object {
        /** How a token is named in a message. */
        fun display(token: JavaToken): String {
            val text = if (token.text.length > 24) token.text.take(24) + "..." else token.text
            return when (token.type) {
                TokType.STRING, TokType.CHAR, TokType.TEXT_BLOCK -> text
                else -> "'$text'"
            }
        }
    }
}

private fun Span.atLeastOneColumn(): Span =
    if (startLine == endLine && startCol == endCol) copy(endCol = endCol + 1) else this

private fun Span.firstLineOnly(): Span =
    if (startLine == endLine) this else Span(startLine, startCol, startLine, startCol + 2)

internal fun spanOf(from: JavaToken, to: JavaToken): Span = Span(from.line, from.col, to.endLine, to.endCol)

internal fun spanOf(from: Span, to: Span): Span = Span(from.startLine, from.startCol, to.endLine, to.endCol)

internal fun spanOf(from: JavaToken, to: Span): Span = Span(from.line, from.col, to.endLine, to.endCol)

internal fun spanOf(from: Span, to: JavaToken): Span = Span(from.startLine, from.startCol, to.endLine, to.endCol)
