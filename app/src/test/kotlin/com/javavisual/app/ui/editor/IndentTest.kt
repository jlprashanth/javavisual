package com.javavisual.app.ui.editor

import com.javavisual.app.lang.buildRegistry
import com.javavisual.trace.EditorProfile
import com.javavisual.trace.LanguageId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IndentTest {
    private val java = buildRegistry().get(LanguageId.JAVA).editorProfile

    /** Presses a key with the cursor at the end of [text]. */
    private fun atEnd(text: String, key: String, profile: EditorProfile = java) =
        Indent.typed(text, text.length, text.length, key, profile)

    @Test
    fun enterKeepsTheIndentationOfTheLine() {
        assertEquals(Replacement(18, 18, "\n        "), atEnd("        int x = 1;", "\n"))
        assertEquals(Replacement(10, 10, "\n"), atEnd("int x = 1;", "\n"))
    }

    @Test
    fun enterAfterABlockOpenerAddsOneLevel() {
        assertEquals("\n    ", atEnd("if (x > 1) {", "\n").text)
        assertEquals("\n            ", atEnd("        if (x > 1) {", "\n").text)
        // Blanks after the brace do not hide it.
        assertEquals("\n        ", atEnd("    while (true) {  ", "\n").text)
    }

    @Test
    fun enterLooksOnlyAtTheTextBeforeTheCursor() {
        val text = "        int x = 1;"
        // Cursor inside the leading blanks: only the four before it are copied.
        assertEquals(Replacement(4, 4, "\n    "), Indent.typed(text, 4, 4, "\n", java))
        // Cursor at the very start of the line: a bare line break, the line keeps its own blanks.
        assertEquals(Replacement(0, 0, "\n"), Indent.typed(text, 0, 0, "\n", java))
        // A brace after the cursor does not count.
        assertEquals("\n", Indent.typed("{", 0, 0, "\n", java).text)
    }

    @Test
    fun enterOnALaterLineUsesThatLine() {
        val text = "class A {\n    int x;\n        int y;"
        assertEquals("\n    ", Indent.typed(text, 20, 20, "\n", java).text)
        assertEquals("\n        ", atEnd(text, "\n").text)
    }

    @Test
    fun enterReplacesTheSelection() {
        assertEquals(Replacement(6, 9, "\n    "), Indent.typed("    a;xyz", 6, 9, "\n", java))
    }

    @Test
    fun aBlockCloserOnABlankLineMovesLeftOneLevel() {
        assertEquals(Replacement(4, 8, "}"), atEnd("        ", "}"))
        assertEquals(Replacement(17, 21, "}"), atEnd("    if (a) {\n        ", "}"))
        // No blanks at all: nothing to take away.
        assertEquals(Replacement(0, 0, "}"), atEnd("", "}"))
        // Fewer blanks than one level: all of them go.
        assertEquals(Replacement(0, 2, "}"), atEnd("  ", "}"))
        // A line indented with a tab loses the tab.
        assertEquals(Replacement(1, 2, "}"), atEnd("\t\t", "}"))
    }

    @Test
    fun aBlockCloserNextToCodeIsJustTyped() {
        assertEquals(Replacement(10, 10, "}"), atEnd("    x = 1;", "}"))
        // Code after the cursor on the same line.
        assertEquals(Replacement(4, 4, "}"), Indent.typed("    x = 1;", 4, 4, "}", java))
        // The other lines do not matter.
        assertEquals(Replacement(11, 15, "}"), Indent.typed("int a = 1;\n    \nint b;", 15, 15, "}", java))
    }

    @Test
    fun aBlockCloserOverASelectionLooksAtWhatIsLeft() {
        // Selecting "x" leaves only blanks on the line.
        assertEquals(Replacement(0, 5, "}"), Indent.typed("    x", 4, 5, "}", java))
        // Selecting "x" leaves ";" behind.
        assertEquals(Replacement(4, 5, "}"), Indent.typed("    x;", 4, 5, "}", java))
    }

    @Test
    fun tabIsOneIndentUnit() {
        assertEquals(Replacement(2, 2, "    "), atEnd("ab", "\t"))
        assertEquals(Replacement(0, 2, "    "), Indent.typed("ab", 0, 2, "\t", java))
    }

    @Test
    fun everythingElseIsInsertedAsItIs() {
        assertEquals(Replacement(4, 4, "{"), atEnd("    ", "{"))
        assertEquals(Replacement(4, 4, ";"), atEnd("    ", ";"))
        assertEquals(Replacement(1, 3, "pasted\ntext"), Indent.typed("abcd", 1, 3, "pasted\ntext", java))
        assertTrue(Indent.isSpecial("\n", java))
        assertTrue(Indent.isSpecial("\t", java))
        assertTrue(Indent.isSpecial("}", java))
        assertFalse(Indent.isSpecial("{", java))
        assertFalse(Indent.isSpecial("}\n", java))
    }

    @Test
    fun theRulesComeFromTheProfile() {
        val other = EditorProfile(symbolKeys = emptyList(), indentUnit = "  ", blockOpen = '(', blockClose = ')', starterFile = "")
        assertEquals("\n    ", atEnd("  call(", "\n", other).text)
        assertEquals("\n  ", atEnd("  block {", "\n", other).text)
        assertEquals(Replacement(2, 4, ")"), atEnd("    ", ")", other))
        assertEquals(Replacement(4, 4, "}"), atEnd("    ", "}", other))
        assertEquals("  ", atEnd("", "\t", other).text)
    }

    @Test
    fun linesAreFoundFromAnyOffset() {
        val text = "ab\ncd\n"
        assertEquals(0, Indent.lineStart(text, 0))
        assertEquals(0, Indent.lineStart(text, 2))
        assertEquals(3, Indent.lineStart(text, 3))
        assertEquals(3, Indent.lineStart(text, 5))
        assertEquals(6, Indent.lineStart(text, 6))
        assertEquals(2, Indent.lineEnd(text, 0))
        assertEquals(5, Indent.lineEnd(text, 3))
        assertEquals(6, Indent.lineEnd(text, 6))
    }
}
