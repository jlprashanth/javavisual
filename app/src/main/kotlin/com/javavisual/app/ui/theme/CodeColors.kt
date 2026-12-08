package com.javavisual.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.javavisual.trace.TokenKind

/**
 * The colors of code and of running code, one set per theme (ARCHITECTURE section 11):
 * a color for each kind of token, and the marks the player and the editor draw.
 */
@Immutable
data class CodeColors(
    val keyword: Color,
    val type: Color,
    /** Also the color of code that has no token color. */
    val identifier: Color,
    val number: Color,
    val string: Color,
    val char: Color,
    val comment: Color,
    val operator: Color,
    val punctuation: Color,
    val error: Color,
    /** Background of the line the current step is on. */
    val currentLine: Color,
    /** The exact part of the line the current step is about. */
    val currentSpan: Color,
    /** Background of a value the current step wrote, and the text on it. */
    val changedValue: Color,
    val onChangedValue: Color,
    /** The brief flash when a value changes. */
    val changedFlash: Color,
    /** Background of a value the current step read, and the text on it. */
    val readValue: Color,
    val onReadValue: Color,
    val errorUnderline: Color,
    /** The box around "Not supported yet" messages, and the text on it. */
    val unsupportedBanner: Color,
    val onUnsupportedBanner: Color,
    /** A right answer (M18): the check mark and the outline, and the fill of the answer with its text. */
    val correct: Color,
    val correctContainer: Color,
    val onCorrectContainer: Color,
) {
    fun of(kind: TokenKind): Color = when (kind) {
        TokenKind.KEYWORD -> keyword
        TokenKind.TYPE -> type
        TokenKind.IDENTIFIER -> identifier
        TokenKind.NUMBER -> number
        TokenKind.STRING -> string
        TokenKind.CHAR -> char
        TokenKind.COMMENT -> comment
        TokenKind.OPERATOR -> operator
        TokenKind.PUNCTUATION -> punctuation
        TokenKind.ERROR -> error
    }
}

val LightCodeColors = CodeColors(
    keyword = Color(0xFF8A1C9C),
    type = Color(0xFF00687A),
    identifier = Color(0xFF191C20),
    number = Color(0xFFA84300),
    string = Color(0xFF1B6E2D),
    char = Color(0xFF55650A),
    comment = Color(0xFF6F747C),
    operator = Color(0xFF43474E),
    punctuation = Color(0xFF43474E),
    error = Color(0xFFBA1A1A),
    currentLine = Color(0xFFD3E4FF),
    currentSpan = Color(0xFF1B5E9E),
    changedValue = Color(0xFFFFD8E4),
    onChangedValue = Color(0xFF31111D),
    changedFlash = Color(0xFF7D5260),
    readValue = Color(0xFFC9EBD0),
    onReadValue = Color(0xFF07210F),
    errorUnderline = Color(0xFFBA1A1A),
    unsupportedBanner = Color(0xFFE8DEF8),
    onUnsupportedBanner = Color(0xFF1D192B),
    correct = Color(0xFF1E7B34),
    correctContainer = Color(0xFFC4EFCB),
    onCorrectContainer = Color(0xFF00210B),
)

val DarkCodeColors = CodeColors(
    keyword = Color(0xFFE2A9F5),
    type = Color(0xFF7FD3E3),
    identifier = Color(0xFFE1E2E8),
    number = Color(0xFFFFB68A),
    string = Color(0xFF9AD6A0),
    char = Color(0xFFC6D68A),
    comment = Color(0xFF8D9199),
    operator = Color(0xFFC3C7CF),
    punctuation = Color(0xFFC3C7CF),
    error = Color(0xFFFFB4AB),
    currentLine = Color(0xFF00497F),
    currentSpan = Color(0xFFA2C9FF),
    changedValue = Color(0xFF633B48),
    onChangedValue = Color(0xFFFFD8E4),
    changedFlash = Color(0xFFEFB8C8),
    readValue = Color(0xFF1F4D2B),
    onReadValue = Color(0xFFC9EBD0),
    errorUnderline = Color(0xFFFFB4AB),
    unsupportedBanner = Color(0xFF4A4458),
    onUnsupportedBanner = Color(0xFFE8DEF8),
    correct = Color(0xFF7DDB8D),
    correctContainer = Color(0xFF145226),
    onCorrectContainer = Color(0xFFC4EFCB),
)

/** Set by [JavaVisualTheme]. */
val LocalCodeColors = staticCompositionLocalOf { LightCodeColors }
