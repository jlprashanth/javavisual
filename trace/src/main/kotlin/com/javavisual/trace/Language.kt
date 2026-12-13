package com.javavisual.trace

@JvmInline
value class LanguageId(val id: String) {
    companion object {
        val JAVA = LanguageId("java")

        /** Reserved, no runtime in v1. */
        val TYPESCRIPT = LanguageId("typescript")
    }
}

interface LanguageRuntime {
    val language: LanguageId
    val editorProfile: EditorProfile

    /** Never throws. Used for syntax highlighting on every keystroke; must be fast. */
    fun tokenize(source: String): List<Token>

    /** Builds a complete program from lesson pieces. */
    fun assemble(
        mode: WriteMode,
        code: List<String>,
        given: List<String> = emptyList(),
        driver: List<String> = emptyList(),
    ): Assembled

    /** Parse and static checks only. Empty list means the program can run. */
    fun check(source: String): List<Diagnostic>

    /** check() first; if clean, executes and returns the whole trace. Never throws. */
    fun run(request: RunRequest): RunResult
}

data class RunRequest(
    val source: String,
    val limits: Limits = Limits(),
    val options: RunOptions = RunOptions(),
    /** FILE-mode tests: variable name -> initializer source text. */
    val inputOverrides: Map<String, String> = emptyMap(),
)

data class Limits(
    val maxSteps: Int = 20_000,
    val maxCallDepth: Int = 200,
    val maxOutputChars: Int = 20_000,
    val maxHeapObjects: Int = 5_000,
    /** The longest text one String may hold. Added after M3 (additive). */
    val maxTextChars: Int = 10_000,
    /**
     * The most array elements a run may make in all (every `new int[n]` counts its `n`). A run that
     * asks for more stops with `LimitHit(HEAP)`: real Java would go on until it ran out of memory.
     * Added in M30 (additive).
     */
    val maxArrayElements: Int = 100_000,
)

data class RunOptions(
    /** true: every hash-table operation also emits Hash steps. */
    val hashSteps: Boolean = false,
)

sealed interface RunResult {
    /** Nothing ran. */
    data class Rejected(val diagnostics: List<Diagnostic>) : RunResult

    /** Includes runs that crashed. */
    data class Ran(val trace: Trace) : RunResult
}

enum class WriteMode { BODY, FUNCTIONS, TYPES, FILE }

data class Assembled(
    val source: String,
    /** 1-based line of the first line of `code`. */
    val editableFromLine: Int,
    val editableLineCount: Int,
    /** Spaces added in front of every non-empty `code` line. */
    val indent: Int,
)

data class EditorProfile(
    val symbolKeys: List<String>,
    val indentUnit: String,
    val blockOpen: Char,
    val blockClose: Char,
    /** What a new Lab snippet contains. */
    val starterFile: String,
    /** Keys of the symbol row that insert a longer piece of code (added in M18). */
    val snippetKeys: List<SnippetKey> = emptyList(),
)

/**
 * A symbol-row key that inserts [text], like `System.out.println();`, and leaves the cursor
 * [cursor] characters into it (between the brackets). [label] is what the key shows.
 */
data class SnippetKey(val label: String, val text: String, val cursor: Int) {
    init {
        require(cursor in 0..text.length) { "cursor $cursor is outside \"$text\"" }
    }
}

/** Offsets into the source; `end` is exclusive. */
data class Token(val kind: TokenKind, val start: Int, val end: Int)

enum class TokenKind { KEYWORD, TYPE, IDENTIFIER, NUMBER, STRING, CHAR, COMMENT, OPERATOR, PUNCTUATION, ERROR }
