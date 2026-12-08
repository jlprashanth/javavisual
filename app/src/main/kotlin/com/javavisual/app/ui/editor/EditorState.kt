package com.javavisual.app.ui.editor

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.javavisual.trace.EditorProfile

/**
 * The text of one code editor, its cursor, and its undo history.
 *
 * Every change goes through here: what the keyboard types ([onValueChange]), the keys of the
 * symbol row ([insert], [tab], [moveCursor]) and [undo] / [redo]. The indentation rules are
 * applied on the way in, so they hold whichever key was used.
 *
 * [now] gives the time in milliseconds; tests pass their own clock.
 */
@Stable
class EditorState(
    text: String,
    private val profile: EditorProfile,
    cursor: Int = text.length,
    private val now: () -> Long = { System.nanoTime() / 1_000_000 },
) {
    /** What the text field shows. Holds the keyboard's composing range too, so it is never rebuilt without need. */
    var value by mutableStateOf(TextFieldValue(text, TextRange(cursor.coerceIn(0, text.length))))
        private set

    val text: String get() = value.text

    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set

    private class Snapshot(val text: String, val selection: TextRange)

    private val undoStack = ArrayDeque<Snapshot>()
    private val redoStack = ArrayDeque<Snapshot>()

    /** True while edits still join the newest snapshot. */
    private var burstOpen = false
    private var lastEditAt = 0L

    /** The text field reports a change: typing, deleting, pasting, or only a moved cursor. */
    fun onValueChange(new: TextFieldValue) {
        val old = value
        if (new.text == old.text) {
            value = new
            return
        }
        val typed = typedText(old, new)
        if (typed != null && new.composition == null && Indent.isSpecial(typed, profile)) {
            insert(typed)
        } else {
            edit(new)
        }
    }

    /** Puts [typed] at the cursor, in place of the selection if there is one. Used by the symbol keys. */
    fun insert(typed: String) {
        val old = value
        val change = Indent.typed(old.text, old.selection.min, old.selection.max, typed, profile)
        val text = old.text.replaceRange(change.from, change.to, change.text)
        edit(TextFieldValue(text, TextRange(change.from + change.text.length)))
    }

    /**
     * A snippet key: puts [text] at the cursor, in place of the selection, with the cursor
     * [cursor] characters into it. It is always one step of its own for undo, never joined to
     * the typing before or after it.
     */
    fun insertSnippet(text: String, cursor: Int) {
        val old = value
        val from = old.selection.min
        burstOpen = false
        edit(TextFieldValue(old.text.replaceRange(from, old.selection.max, text), TextRange(from + cursor.coerceIn(0, text.length))))
        burstOpen = false
    }

    /** The Tab key: one indent unit. */
    fun tab() = insert(Indent.TAB)

    /** Moves the cursor one character left ([by] = -1) or right (+1). A selection collapses to that side. */
    fun moveCursor(by: Int) {
        val selection = value.selection
        val text = value.text
        val target = when {
            !selection.collapsed -> if (by < 0) selection.min else selection.max
            by < 0 -> {
                val to = (selection.start - 1).coerceAtLeast(0)
                // Never stop inside a character that takes two places.
                if (to > 0 && text[to].isLowSurrogate() && text[to - 1].isHighSurrogate()) to - 1 else to
            }
            else -> {
                val to = (selection.start + 1).coerceAtMost(text.length)
                if (to < text.length && text[to].isLowSurrogate() && text[to - 1].isHighSurrogate()) to + 1 else to
            }
        }
        value = TextFieldValue(text, TextRange(target))
    }

    /**
     * Puts the cursor on [line] at [col] (both 1-based, in this editor's own text). A place
     * outside the text is moved to the nearest place inside it.
     */
    fun moveTo(line: Int, col: Int = 1) {
        val text = value.text
        var start = 0
        var current = 1
        while (current < line) {
            val next = text.indexOf('\n', start)
            if (next < 0) break
            start = next + 1
            current++
        }
        val end = Indent.lineEnd(text, start)
        value = TextFieldValue(text, TextRange((start + col - 1).coerceIn(start, end)))
    }

    /** Puts the cursor after the last character. */
    fun moveToEnd() {
        value = TextFieldValue(value.text, TextRange(value.text.length))
    }

    fun undo() {
        val snapshot = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(Snapshot(value.text, value.selection))
        restore(snapshot)
    }

    fun redo() {
        val snapshot = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(Snapshot(value.text, value.selection))
        restore(snapshot)
    }

    private fun restore(snapshot: Snapshot) {
        value = TextFieldValue(snapshot.text, snapshot.selection)
        burstOpen = false
        refresh()
    }

    /**
     * Takes a new text. The text before the first edit of a burst is kept as one snapshot;
     * a pause of [BURST_PAUSE_MS] ends the burst, and so do undo and redo.
     */
    private fun edit(new: TextFieldValue) {
        val time = now()
        if (!burstOpen || time - lastEditAt > BURST_PAUSE_MS) {
            undoStack.addLast(Snapshot(value.text, value.selection))
            if (undoStack.size > MAX_SNAPSHOTS) undoStack.removeFirst()
            burstOpen = true
        }
        lastEditAt = time
        redoStack.clear()
        value = new
        refresh()
    }

    private fun refresh() {
        canUndo = undoStack.isNotEmpty()
        canRedo = redoStack.isNotEmpty()
    }

    companion object {
        const val MAX_SNAPSHOTS = 100
        const val BURST_PAUSE_MS = 500L

        /**
         * What was typed, when [new] is [old] with its selection replaced by some text and the
         * cursor left right after it. Null for every other change (deleting, a paste elsewhere).
         */
        internal fun typedText(old: TextFieldValue, new: TextFieldValue): String? {
            if (!new.selection.collapsed) return null
            val start = old.selection.min
            val end = old.selection.max
            val cursor = new.selection.start
            val tail = old.text.length - end
            if (cursor <= start || new.text.length - cursor != tail) return null
            if (!new.text.regionMatches(0, old.text, 0, start)) return null
            if (!new.text.regionMatches(cursor, old.text, end, tail)) return null
            return new.text.substring(start, cursor)
        }

        /** Keeps the text and the cursor across a restart of the screen. The undo history is not kept. */
        fun saver(profile: EditorProfile): Saver<EditorState, Any> = listSaver(
            save = { listOf(it.text, it.value.selection.start, it.value.selection.end) },
            restore = { saved ->
                EditorState(saved[0] as String, profile).also {
                    it.value = TextFieldValue(it.text, TextRange(saved[1] as Int, saved[2] as Int))
                }
            },
        )
    }
}
