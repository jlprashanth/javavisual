package com.javavisual.app.ui.editor

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.javavisual.app.lang.buildRegistry
import com.javavisual.app.ui.lab.startCursor
import com.javavisual.trace.LanguageId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorStateTest {
    private val java = buildRegistry().get(LanguageId.JAVA).editorProfile
    private var time = 0L

    private fun editor(text: String = "", cursor: Int = text.length) = EditorState(text, java, cursor, now = { time })

    /** What the keyboard does: one character after the other, each replacing the selection. */
    private fun EditorState.type(text: String) {
        for (c in text) {
            val old = value
            val changed = old.text.replaceRange(old.selection.min, old.selection.max, c.toString())
            onValueChange(TextFieldValue(changed, TextRange(old.selection.min + 1)))
        }
    }

    private fun EditorState.select(start: Int, end: Int = start) = onValueChange(value.copy(selection = TextRange(start, end)))

    private val EditorState.cursor: Int get() = value.selection.start

    @Test
    fun insertPutsTextAtTheCursor() {
        val state = editor("ab", cursor = 1)
        state.insert("(")
        assertEquals("a(b", state.text)
        assertEquals(2, state.cursor)
        assertTrue(state.value.selection.collapsed)
    }

    @Test
    fun insertReplacesTheSelection() {
        val state = editor("int x = 1;")
        state.select(4, 5)
        state.insert("total")
        assertEquals("int total = 1;", state.text)
        assertEquals(9, state.cursor)
    }

    /** Acceptance check 2 of M5, typed on the keyboard. */
    @Test
    fun typingABlockIndentsAndTheCloserMovesBack() {
        val state = editor()
        state.type("if (x > 1) {")
        state.type("\n")
        assertEquals("if (x > 1) {\n    ", state.text)
        assertEquals(state.text.length, state.cursor)
        state.type("x--;\n")
        assertEquals("if (x > 1) {\n    x--;\n    ", state.text)
        state.type("}")
        assertEquals("if (x > 1) {\n    x--;\n}", state.text)
        assertEquals(state.text.length, state.cursor)
    }

    /** The same through the symbol row. */
    @Test
    fun theSymbolKeysFollowTheSameRules() {
        val state = editor("        ")
        state.insert("}")
        assertEquals("    }", state.text)
        state.insert("\n")
        assertEquals("    }\n    ", state.text)
        state.tab()
        assertEquals("    }\n        ", state.text)
        state.insert("{")
        assertEquals("    }\n        {", state.text)
    }

    @Test
    fun aTypedTabBecomesTheIndentUnit() {
        val state = editor("x")
        state.type("\t")
        assertEquals("x    ", state.text)
        assertEquals(5, state.cursor)
    }

    @Test
    fun pastedTextIsLeftAsItIs() {
        val state = editor("    {")
        val pasted = "    {\nint a;\n}"
        state.onValueChange(TextFieldValue(pasted, TextRange(pasted.length)))
        assertEquals(pasted, state.text)
    }

    @Test
    fun deletingIsLeftAsItIs() {
        val state = editor("ab\n    cd")
        state.onValueChange(TextFieldValue("ab\n   cd", TextRange(6)))
        assertEquals("ab\n   cd", state.text)
        assertEquals(6, state.cursor)
        // Deleting a line break is not "typing a line break".
        state.onValueChange(TextFieldValue("ab   cd", TextRange(2)))
        assertEquals("ab   cd", state.text)
    }

    @Test
    fun whatWasTypedIsRecognised() {
        fun typed(old: TextFieldValue, new: TextFieldValue) = EditorState.typedText(old, new)
        assertEquals("x", typed(TextFieldValue("ab", TextRange(1)), TextFieldValue("axb", TextRange(2))))
        assertEquals("\n", typed(TextFieldValue("a\n\nb", TextRange(2)), TextFieldValue("a\n\n\nb", TextRange(3))))
        assertEquals("}", typed(TextFieldValue("abc", TextRange(1, 2)), TextFieldValue("a}c", TextRange(2))))
        assertEquals("xy", typed(TextFieldValue("", TextRange(0)), TextFieldValue("xy", TextRange(2))))
        // A deletion, a change somewhere else, a cursor in the wrong place, a selection.
        assertNull(typed(TextFieldValue("abc", TextRange(3)), TextFieldValue("ab", TextRange(2))))
        assertNull(typed(TextFieldValue("abc", TextRange(3)), TextFieldValue("xabc", TextRange(4))))
        assertNull(typed(TextFieldValue("abc", TextRange(1)), TextFieldValue("axbc", TextRange(4))))
        assertNull(typed(TextFieldValue("abc", TextRange(1)), TextFieldValue("axbc", TextRange(1, 2))))
    }

    // ---- M18 (e): the println and print keys ----

    private fun snippet(label: String) = java.snippetKeys.single { it.label == label }

    @Test
    fun javaHasAPrintlnAndAPrintKey() {
        assertEquals(listOf("println", "print"), java.snippetKeys.map { it.label })
        assertEquals("System.out.println();", snippet("println").text)
        assertEquals("System.out.print();", snippet("print").text)
        // The cursor goes between the brackets.
        for (key in java.snippetKeys) assertEquals("()", key.text.substring(key.cursor - 1, key.cursor + 1))
    }

    @Test
    fun aSnippetKeyPutsTheCursorBetweenTheBrackets() {
        val state = editor("    \n}", cursor = 4)
        val key = snippet("println")
        state.insertSnippet(key.text, key.cursor)
        assertEquals("    System.out.println();\n}", state.text)
        assertEquals("    System.out.println(".length, state.cursor)
        assertTrue(state.value.selection.collapsed)
        state.type("x + 1")
        assertEquals("    System.out.println(x + 1);\n}", state.text)

        val print = snippet("print")
        val other = editor("int a = 1;\n", cursor = 11)
        other.insertSnippet(print.text, print.cursor)
        assertEquals("int a = 1;\nSystem.out.print();", other.text)
        assertEquals("int a = 1;\nSystem.out.print(".length, other.cursor)
    }

    @Test
    fun aSnippetKeyReplacesTheSelection() {
        val state = editor("say(x);")
        state.select(0, 7)
        val key = snippet("println")
        state.insertSnippet(key.text, key.cursor)
        assertEquals("System.out.println();", state.text)
        assertEquals(key.cursor, state.cursor)
    }

    @Test
    fun aSnippetKeyIsUndoneInOneStepEvenInTheMiddleOfTyping() {
        val state = editor("int a = 1;\n")
        state.type("in")
        time += 100
        val key = snippet("println")
        // Within the same burst of typing: the snippet is still a step of its own.
        state.insertSnippet(key.text, key.cursor)
        time += 100
        state.type("a")
        assertEquals("int a = 1;\ninSystem.out.println(a);", state.text)

        state.undo()
        assertEquals("int a = 1;\ninSystem.out.println();", state.text)
        state.undo()
        assertEquals("one undo takes the whole snippet away", "int a = 1;\nin", state.text)
        assertEquals("int a = 1;\nin".length, state.cursor)
        state.undo()
        assertEquals("int a = 1;\n", state.text)

        state.redo()
        state.redo()
        assertEquals("int a = 1;\ninSystem.out.println();", state.text)
        assertEquals("int a = 1;\ninSystem.out.println(".length, state.cursor)
    }

    @Test
    fun aMovedCursorIsNotAnEdit() {
        val state = editor("abc")
        state.select(1)
        assertEquals(1, state.cursor)
        state.select(0, 2)
        assertEquals(TextRange(0, 2), state.value.selection)
        assertFalse(state.canUndo)
    }

    @Test
    fun aBurstOfTypingIsOneUndoStep() {
        val state = editor("a")
        state.type("b")
        time += 100
        state.type("c")
        time += 400
        state.insert(";")
        assertEquals("abc;", state.text)
        assertTrue(state.canUndo)
        assertFalse(state.canRedo)

        state.undo()
        assertEquals("a", state.text)
        assertEquals(1, state.cursor)
        assertFalse(state.canUndo)
        assertTrue(state.canRedo)

        state.redo()
        assertEquals("abc;", state.text)
        assertEquals(4, state.cursor)
        assertTrue(state.canUndo)
        assertFalse(state.canRedo)
    }

    @Test
    fun aPauseStartsANewUndoStep() {
        val state = editor()
        state.type("int")
        time += EditorState.BURST_PAUSE_MS
        state.type(" x")
        time += EditorState.BURST_PAUSE_MS + 1
        state.type(" = 1;")
        assertEquals("int x = 1;", state.text)

        // Exactly 500 ms is not yet a pause; one more is.
        state.undo()
        assertEquals("int x", state.text)
        state.undo()
        assertEquals("", state.text)
        assertFalse(state.canUndo)
        state.undo()
        assertEquals("", state.text)

        state.redo()
        assertEquals("int x", state.text)
        state.redo()
        assertEquals("int x = 1;", state.text)
        state.redo()
        assertEquals("int x = 1;", state.text)
    }

    @Test
    fun typingAfterUndoStartsANewStepAndForgetsRedo() {
        val state = editor()
        state.type("ab")
        time += 1000
        state.type("cd")
        state.undo()
        assertEquals("ab", state.text)
        // At once, without a pause: still a step of its own.
        state.type("x")
        assertEquals("abx", state.text)
        assertFalse(state.canRedo)
        state.undo()
        assertEquals("ab", state.text)
        state.undo()
        assertEquals("", state.text)
    }

    @Test
    fun undoGoesBackAtMostAHundredSteps() {
        val state = editor()
        repeat(150) {
            time += 1000
            state.type("x")
        }
        assertEquals(150, state.text.length)
        var steps = 0
        while (state.canUndo) {
            state.undo()
            steps++
        }
        assertEquals(EditorState.MAX_SNAPSHOTS, steps)
        assertEquals(50, state.text.length)
        repeat(200) { state.redo() }
        assertEquals(150, state.text.length)
    }

    @Test
    fun undoPutsTheCursorBack() {
        val state = editor("abcdef", cursor = 2)
        state.insert("(")
        assertEquals(3, state.cursor)
        state.undo()
        assertEquals("abcdef", state.text)
        assertEquals(2, state.cursor)
    }

    @Test
    fun theCursorKeysMoveOneCharacter() {
        val state = editor("ab", cursor = 1)
        state.moveCursor(1)
        assertEquals(2, state.cursor)
        state.moveCursor(1)
        assertEquals(2, state.cursor)
        state.moveCursor(-1)
        state.moveCursor(-1)
        assertEquals(0, state.cursor)
        state.moveCursor(-1)
        assertEquals(0, state.cursor)
        assertFalse(state.canUndo)
    }

    @Test
    fun aCursorKeyCollapsesTheSelectionToItsSide() {
        val state = editor("abcdef")
        state.select(4, 1)
        state.moveCursor(-1)
        assertEquals(TextRange(1), state.value.selection)
        state.select(1, 4)
        state.moveCursor(1)
        assertEquals(TextRange(4), state.value.selection)
    }

    @Test
    fun aCursorKeyStepsOverACharacterOfTwoPlaces() {
        val state = editor("a😀b", cursor = 1)
        state.moveCursor(1)
        assertEquals(3, state.cursor)
        state.moveCursor(-1)
        assertEquals(1, state.cursor)
    }

    @Test
    fun moveToFindsLineAndColumn() {
        val state = editor("int a;\n    int b\nint c;")
        state.moveTo(2, 5)
        assertEquals(11, state.cursor)
        state.moveTo(3)
        assertEquals(17, state.cursor)
        state.moveTo(1, 7)
        assertEquals(6, state.cursor)
        // Outside the text: the nearest place inside it.
        state.moveTo(2, 99)
        assertEquals(16, state.cursor)
        state.moveTo(2, -3)
        assertEquals(7, state.cursor)
        state.moveTo(0)
        assertEquals(0, state.cursor)
        state.moveTo(9)
        assertEquals(17, state.cursor)
        state.moveToEnd()
        assertEquals(23, state.cursor)
        assertFalse(state.canUndo)
    }

    @Test
    fun textAndCursorSurviveARestart() {
        val state = editor("int a = 1;")
        state.select(4, 5)
        val saver = EditorState.saver(java)
        val saved = with(saver) { SaverScope { true }.save(state) }!!
        val restored = saver.restore(saved)!!
        assertEquals("int a = 1;", restored.text)
        assertEquals(TextRange(4, 5), restored.value.selection)
        assertFalse(restored.canUndo)
    }

    @Test
    fun aNewSnippetStartsInsideMain() {
        val starter = java.starterFile
        val cursor = startCursor(starter)
        val state = EditorState(starter, java, cursor)
        state.type("int x = 1;")
        assertEquals(
            "public class Main {\n    public static void main(String[] args) {\n        int x = 1;\n    }\n}\n",
            state.text,
        )
        assertEquals(4, startCursor("a\n  \nb"))
        assertEquals(2, startCursor("\n \n"))
        assertEquals(3, startCursor("abc"))
    }
}
