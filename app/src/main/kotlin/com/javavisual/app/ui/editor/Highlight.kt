package com.javavisual.app.ui.editor

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.javavisual.app.ui.theme.CodeColors
import com.javavisual.trace.Token

/**
 * Colors the code in the editor. Only colors are added, so every offset stays where it is.
 * Which language the tokens belong to is the business of [tokenize].
 */
internal class Highlight(
    private val tokenize: (String) -> List<Token>,
    private val colors: CodeColors,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText =
        TransformedText(colored(text, tokenize(text.text), colors), OffsetMapping.Identity)

    // The text field lays the text out again when it gets a different transformation.
    override fun equals(other: Any?): Boolean = other is Highlight && other.tokenize == tokenize && other.colors == colors

    override fun hashCode(): Int = 31 * tokenize.hashCode() + colors.hashCode()
}

/**
 * [text] with one color per token. Tokens in the plain code color get no span of their own:
 * the text is drawn in that color already.
 */
internal fun colored(text: AnnotatedString, tokens: List<Token>, colors: CodeColors): AnnotatedString {
    val builder = AnnotatedString.Builder(text)
    val length = text.length
    for (token in tokens) {
        val color = colors.of(token.kind)
        if (color == colors.identifier) continue
        val start = token.start.coerceIn(0, length)
        val end = token.end.coerceIn(start, length)
        if (start < end) builder.addStyle(SpanStyle(color = color), start, end)
    }
    return builder.toAnnotatedString()
}
