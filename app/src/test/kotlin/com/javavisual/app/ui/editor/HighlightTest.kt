package com.javavisual.app.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import com.javavisual.app.lang.buildRegistry
import com.javavisual.app.ui.theme.CodeColors
import com.javavisual.app.ui.theme.DarkCodeColors
import com.javavisual.app.ui.theme.LightCodeColors
import com.javavisual.trace.DiagnosticKind
import com.javavisual.trace.LanguageId
import com.javavisual.trace.Span
import com.javavisual.trace.Token
import com.javavisual.trace.TokenKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HighlightTest {
    private val runtime = buildRegistry().get(LanguageId.JAVA)

    /** The color the editor draws the first occurrence of [part] in. */
    private fun colorOf(source: String, part: String, colors: CodeColors): Color {
        val colored = colored(AnnotatedString(source), runtime.tokenize(source), colors)
        val at = source.indexOf(part)
        assertTrue("$part is in the source", at >= 0)
        val spans = colored.spanStyles.filter { it.start <= at && at + part.length <= it.end }
        assertTrue("at most one color for $part", spans.size <= 1)
        return spans.firstOrNull()?.item?.color ?: colors.identifier
    }

    /** Acceptance check 3 of M5: keywords, numbers, strings and comments differ, in both themes. */
    @Test
    fun keywordsNumbersStringsAndCommentsHaveTheirOwnColors() {
        val source = "int count = 42; // how many\nString s = \"hi\";\nchar c = 'x';\nwhile (count > 1) { }"
        for (colors in listOf(LightCodeColors, DarkCodeColors)) {
            assertEquals(colors.keyword, colorOf(source, "while", colors))
            assertEquals(colors.type, colorOf(source, "int", colors))
            assertEquals(colors.number, colorOf(source, "42", colors))
            assertEquals(colors.comment, colorOf(source, "// how many", colors))
            assertEquals(colors.string, colorOf(source, "\"hi\"", colors))
            assertEquals(colors.char, colorOf(source, "'x'", colors))
            assertEquals(colors.type, colorOf(source, "String", colors))
            assertEquals(colors.identifier, colorOf(source, "count", colors))

            val four = listOf(colors.keyword, colors.number, colors.string, colors.comment, colors.identifier)
            assertEquals("all different", four.size, four.toSet().size)
        }
    }

    @Test
    fun everyKindOfTokenHasAColorInBothThemes() {
        for (colors in listOf(LightCodeColors, DarkCodeColors)) {
            for (kind in TokenKind.entries) assertTrue("$kind", colors.of(kind) != Color.Unspecified)
        }
        assertTrue(LightCodeColors != DarkCodeColors)
    }

    @Test
    fun theTextAndItsOffsetsStayTheSame() {
        val source = "while (i < 10) { i++; }"
        val shown = Highlight(runtime::tokenize, LightCodeColors).filter(AnnotatedString(source))
        assertEquals(source, shown.text.text)
        for (offset in 0..source.length) {
            assertEquals(offset, shown.offsetMapping.originalToTransformed(offset))
            assertEquals(offset, shown.offsetMapping.transformedToOriginal(offset))
        }
    }

    @Test
    fun tokensOutsideTheTextDoNoHarm() {
        val tokens = listOf(Token(TokenKind.KEYWORD, -2, 2), Token(TokenKind.NUMBER, 3, 99), Token(TokenKind.STRING, 50, 60))
        val colored = colored(AnnotatedString("abcde"), tokens, LightCodeColors)
        assertEquals(listOf(0 to 2, 3 to 5), colored.spanStyles.map { it.start to it.end })
    }

    @Test
    fun halfTypedCodeIsStillColored() {
        val source = "int x = \"never closed\nfor (int i = 0;"
        for (length in 0..source.length) {
            val part = source.substring(0, length)
            colored(AnnotatedString(part), runtime.tokenize(part), DarkCodeColors)
        }
        assertEquals(LightCodeColors.keyword, colorOf(source, "for", LightCodeColors))
    }

    @Test
    fun aSpanOfTheLabFileIsFoundAsItIs() {
        val text = "int a = 1;\nint b = a +;\n"
        assertEquals(15 to 16, fieldRange(Span(2, 5, 2, 6), text, firstLineNumber = 1, indent = 0))
        // No width: the place itself.
        assertEquals(22 to 22, fieldRange(Span(2, 12, 2, 12), text, firstLineNumber = 1, indent = 0))
        // Over two lines.
        assertEquals(4 to 14, fieldRange(Span(1, 5, 2, 4), text, firstLineNumber = 1, indent = 0))
    }

    @Test
    fun aSpanOfALessonProgramIsMovedIntoTheEditableText() {
        // The learner's two lines are lines 3 and 4 of the program, 8 characters to the right.
        val text = "int a = 1;\nint b = a +;"
        assertEquals(15 to 16, fieldRange(Span(4, 13, 4, 14), text, firstLineNumber = 3, indent = 8))
        // In the fixed lines above or below: nothing to mark.
        assertNull(fieldRange(Span(2, 5, 2, 9), text, firstLineNumber = 3, indent = 8))
        assertNull(fieldRange(Span(5, 5, 5, 6), text, firstLineNumber = 3, indent = 8))
        // A column left or right of the line stays on the line.
        assertEquals(11 to 23, fieldRange(Span(4, 2, 4, 80), text, firstLineNumber = 3, indent = 8))
        // An end below the editable lines stops at the end of the text.
        assertEquals(0 to 23, fieldRange(Span(3, 9, 6, 1), text, firstLineNumber = 3, indent = 8))
    }

    /** Acceptance check 4 of M5: the place of a missing semicolon lies on its own line. */
    @Test
    fun aMissingSemicolonIsMarkedOnItsLine() {
        val source = "public class Main {\n    public static void main(String[] args) {\n        int x = 1\n        int y = 2;\n    }\n}\n"
        val diagnostic = runtime.check(source).single()
        assertEquals(DiagnosticKind.SYNTAX, diagnostic.kind)
        val (from, to) = fieldRange(diagnostic.span, source, firstLineNumber = 1, indent = 0)!!
        val line = source.substring(0, from).count { it == '\n' } + 1
        assertEquals(diagnostic.span.startLine, line)
        assertTrue(to >= from)

        val state = EditorState(source, runtime.editorProfile, cursor = 0)
        state.moveTo(diagnostic.span.startLine, diagnostic.span.startCol)
        assertEquals(from, state.value.selection.start)
    }
}
