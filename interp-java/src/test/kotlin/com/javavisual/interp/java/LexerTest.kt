package com.javavisual.interp.java

import com.javavisual.interp.java.lex.JavaToken
import com.javavisual.interp.java.lex.LexError
import com.javavisual.interp.java.lex.Lexer
import com.javavisual.interp.java.lex.TokType
import com.javavisual.trace.TokenKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LexerTest {
    private fun lex(source: String): List<JavaToken> = Lexer(source).lex().dropLast(1)
    private fun texts(source: String): List<String> = lex(source).map { it.text }
    private fun types(source: String): List<TokType> = lex(source).map { it.type }

    @Test
    fun alwaysEndsWithEof() {
        assertEquals(listOf(TokType.EOF), Lexer("").lex().map { it.type })
        assertEquals(TokType.EOF, Lexer("int x;").lex().last().type)
    }

    @Test
    fun wordsAreKeywordsOrIdentifiers() {
        assertEquals(
            listOf(TokType.KEYWORD, TokType.KEYWORD, TokType.IDENT, TokType.KEYWORD, TokType.KEYWORD, TokType.KEYWORD, TokType.IDENT, TokType.IDENT),
            types("public class Main true null instanceof var record"),
        )
        assertEquals(listOf(TokType.IDENT, TokType.IDENT, TokType.IDENT), types("_x \$y naïve"))
    }

    @Test
    fun knowsKeywordsOfUnsupportedFeatures() {
        for (word in listOf("synchronized", "volatile", "enum", "assert", "throws", "try", "interface", "package", "goto")) {
            assertEquals(word, listOf(TokType.KEYWORD), types(word))
        }
    }

    @Test
    fun numbers() {
        assertEquals(listOf(TokType.INT, TokType.LONG, TokType.DOUBLE, TokType.DOUBLE, TokType.DOUBLE, TokType.FLOAT, TokType.DOUBLE),
            types("42 100000L 2.5 1e7 .5 1.5f 3d"))
        assertEquals(listOf("3000000000", "0.00001", "1234567.0", "5.", "1E-3"), texts("3000000000 0.00001 1234567.0 5. 1E-3"))
        assertEquals(listOf(TokType.INT, TokType.DOUBLE, TokType.LONG), types("0 0.5 0L"))
        assertTrue(lex("0 0.5 0L 10 1e7").none { it.nonDecimal })
    }

    @Test
    fun hexOctalBinaryAndUnderscoresAreFlagged() {
        for (literal in listOf("0x1F", "0XffL", "0b101", "017", "1_000", "00")) {
            val tokens = lex(literal)
            assertEquals(literal, 1, tokens.size)
            assertTrue(literal, tokens[0].nonDecimal)
            assertTrue(literal, tokens[0].type == TokType.INT || tokens[0].type == TokType.LONG)
        }
    }

    @Test
    fun aNumberGluedToLettersIsAnError() {
        val token = lex("12abc").single()
        assertEquals(TokType.ERROR, token.type)
        assertEquals(LexError.BAD_NUMBER, token.error)
        assertEquals("12abc", token.text)
    }

    @Test
    fun operatorsTakeTheLongestMatch() {
        assertEquals(listOf(">>>=", ">>>", ">>=", ">>", ">=", ">"), texts(">>>= >>> >>= >> >= >"))
        assertEquals(listOf("i", "++", "++", "+", "i"), texts("i+++++i"))
        assertEquals(listOf("a", "->", "b", "::", "c", "...", "@", "x"), texts("a->b::c...@x"))
        assertEquals(listOf("x", "<<=", "1", ";", "y", "!=", "~", "z"), texts("x<<=1;y!=~z"))
        assertTrue(lex("+ - * / % = == != < > <= >= && || ! & | ^ ~ ? : ( ) { } [ ] ; , .").all { it.type == TokType.OP })
    }

    @Test
    fun positionsAreOneBasedAndEndExclusive() {
        val tokens = lex("int x;\n  x = 10;")
        val ten = tokens.first { it.text == "10" }
        assertEquals(2, ten.line)
        assertEquals(7, ten.col)
        assertEquals(2, ten.endLine)
        assertEquals(9, ten.endCol)
        assertEquals(13, ten.start)
        assertEquals(15, ten.end)
        assertEquals(1, tokens[0].line)
        assertEquals(1, tokens[0].col)
    }

    @Test
    fun windowsLineEndingsCountAsOneLine() {
        val tokens = lex("a\r\nb\rc\n\nd")
        assertEquals(listOf(1, 2, 3, 5), tokens.map { it.line })
        assertEquals(listOf(1, 1, 1, 1), tokens.map { it.col })
    }

    @Test
    fun commentsAreTokens() {
        val tokens = lex("x // to the end\n/* two\nlines */ y")
        assertEquals(listOf(TokType.IDENT, TokType.COMMENT, TokType.COMMENT, TokType.IDENT), tokens.map { it.type })
        assertEquals("// to the end", tokens[1].text)
        assertEquals(3, tokens[3].line)
        assertEquals(10, tokens[3].col)
    }

    @Test
    fun aCommentThatNeverEndsIsAnError() {
        val token = lex("/* oops").single()
        assertEquals(LexError.UNCLOSED_COMMENT, token.error)
    }

    @Test
    fun stringsAreDecoded() {
        val token = lex("\"a\\n\\t\\\\\\\"b\\'\"").single()
        assertEquals(TokType.STRING, token.type)
        assertEquals("a\n\t\\\"b'", token.value)
        assertEquals("", lex("\"\"").single().value)
    }

    @Test
    fun anUnclosedStringStopsAtTheEndOfItsLine() {
        val tokens = lex("String s = \"abc;\n}")
        val bad = tokens[3]
        assertEquals(TokType.ERROR, bad.type)
        assertEquals(LexError.UNCLOSED_STRING, bad.error)
        assertEquals("\"abc;", bad.text)
        assertEquals("}", tokens[4].text)
        assertEquals(2, tokens[4].line)
    }

    @Test
    fun charLiterals() {
        assertEquals("a", lex("'a'").single().value)
        assertEquals("\n", lex("'\\n'").single().value)
        assertEquals("'", lex("'\\''").single().value)
        assertEquals("\"", lex("'\"'").single().value)
        assertEquals(TokType.CHAR, lex("'7'").single().type)
    }

    @Test
    fun aCharWithTwoCharactersIsOneErrorToken() {
        val tokens = lex("char c = 'ab';")
        assertEquals(listOf("char", "c", "=", "'ab'", ";"), tokens.map { it.text })
        assertEquals(LexError.BAD_CHAR, tokens[3].error)
        assertEquals(LexError.BAD_CHAR, lex("''").single().error)
        assertEquals(LexError.BAD_CHAR, lex("'a").single().error)
    }

    @Test
    fun textBlocksAreOneToken() {
        val tokens = lex("String s = \"\"\"\n    hello \"x\"\n    \"\"\";")
        assertEquals(listOf(TokType.IDENT, TokType.IDENT, TokType.OP, TokType.TEXT_BLOCK, TokType.OP), tokens.map { it.type })
        assertEquals(3, tokens[4].line)
    }

    @Test
    fun unicodeEscapesAreFlagged() {
        assertTrue(lex("\"\\u0041\"").single().unicodeEscape)
        assertTrue(lex("'\\u0041'").single().unicodeEscape)
        assertTrue(lex("int \\u0041 = 1;").any { it.unicodeEscape })
        assertFalse(lex("\"plain\"").single().unicodeEscape)
    }

    @Test
    fun unknownEscapesAndCharactersAreErrors() {
        assertEquals(LexError.BAD_ESCAPE, lex("\"a\\qb\"").single().error)
        assertEquals(LexError.ILLEGAL_CHAR, lex("#").single().error)
        assertEquals(listOf(TokType.IDENT, TokType.ERROR, TokType.IDENT), types("a # b"))
    }

    @Test
    fun neverThrows() {
        val nasty = listOf(
            "", "\"", "'", "\\", "/*", "/", "\"\"\"", "'\\", "\"\\", "0x", "1e", "1.", ".", "..", "@", "\u0000", "\uD83D\uDE00",
            "'\\u", "\"\\u00", "0b", "1__2", "9999999999999999999999", "\t\r\n ", "a\\",
        )
        for (source in nasty) {
            val tokens = Lexer(source).lex()
            assertEquals(source, TokType.EOF, tokens.last().type)
            assertTrue(source, JavaRuntime().tokenize(source).all { it.start < it.end && it.end <= source.length })
        }
    }

    // ---- JavaRuntime.tokenize ----

    @Test
    fun tokenizeMapsKindsForHighlighting() {
        val source = "int x = 5; // hi\nString s = \"a\" + 'b';\nif (x >= LIMIT) { }"
        val runtime = JavaRuntime()
        val kinds = runtime.tokenize(source).map { source.substring(it.start, it.end) to it.kind }
        assertEquals(
            listOf(
                "int" to TokenKind.TYPE, "x" to TokenKind.IDENTIFIER, "=" to TokenKind.OPERATOR, "5" to TokenKind.NUMBER,
                ";" to TokenKind.PUNCTUATION, "// hi" to TokenKind.COMMENT,
                "String" to TokenKind.TYPE, "s" to TokenKind.IDENTIFIER, "=" to TokenKind.OPERATOR, "\"a\"" to TokenKind.STRING,
                "+" to TokenKind.OPERATOR, "'b'" to TokenKind.CHAR, ";" to TokenKind.PUNCTUATION,
                "if" to TokenKind.KEYWORD, "(" to TokenKind.PUNCTUATION, "x" to TokenKind.IDENTIFIER, ">=" to TokenKind.OPERATOR,
                "LIMIT" to TokenKind.IDENTIFIER, ")" to TokenKind.PUNCTUATION, "{" to TokenKind.PUNCTUATION, "}" to TokenKind.PUNCTUATION,
            ),
            kinds,
        )
    }

    @Test
    fun tokenizeMarksUnreadableTextAsError() {
        val source = "String s = \"abc;"
        val last = JavaRuntime().tokenize(source).last()
        assertEquals(TokenKind.ERROR, last.kind)
        assertEquals("\"abc;", source.substring(last.start, last.end))
    }

    @Test
    fun tokensAreInOrderAndDoNotOverlap() {
        for (case in CatalogParser.all) {
            var end = 0
            for (token in JavaRuntime().tokenize(case.source)) {
                assertTrue("${case.id}: order", token.start >= end && token.end > token.start)
                end = token.end
            }
        }
    }

    // ---- The catalog as data ----

    @Test
    fun everyCatalogProgramThatCompilesHasNoErrorTokens() {
        for (case in CatalogParser.all.filter { it.kind != "compile-error" }) {
            val bad = lex(case.source).firstOrNull { it.type == TokType.ERROR }
            assertNull("${case.id}: unexpected error token $bad", bad)
        }
    }

    @Test
    fun aTwoHundredLineFileIsFastEnoughForEveryKeystroke() {
        val body = CatalogParser.byId("TC-C09").source
        val source = buildString { while (lines().size < 200) append(body) }
        val runtime = JavaRuntime()
        repeat(200) { runtime.tokenize(source) } // warm up
        val runs = 200
        val start = System.nanoTime()
        repeat(runs) { runtime.tokenize(source) }
        val millis = (System.nanoTime() - start) / 1_000_000.0 / runs
        // The budget is 2 ms on a phone; a desktop JVM must be far inside it.
        assertTrue("tokenize took $millis ms", millis < 2.0)
    }
}
