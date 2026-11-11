package com.javavisual.interp.java.parse

import com.javavisual.interp.java.lex.JavaToken
import com.javavisual.interp.java.lex.TokType

/**
 * Finds the brace to blame when `{` and `}` do not pair up.
 *
 * Counting alone always blames the wrong end of the file, so indentation is used as a clue:
 * a `}` that starts its line is expected to sit at the indentation of the line that opened it.
 */
internal object Braces {
    sealed interface Problem {
        val token: JavaToken

        /** A `{` that is never closed. */
        class Unclosed(override val token: JavaToken) : Problem

        /** A `}` with no matching `{`. */
        class Stray(override val token: JavaToken) : Problem
    }

    private class Pair(val open: JavaToken, val close: JavaToken, val depth: Int)

    fun check(tokens: List<JavaToken>): Problem? {
        val lineIndent = HashMap<Int, Int>() // line -> column of its first token
        val open = ArrayList<JavaToken>()
        val pairs = ArrayList<Pair>() // in closing order
        var firstStray: JavaToken? = null
        for (token in tokens) {
            if (token.type == TokType.COMMENT || token.type == TokType.EOF) continue
            if (token.line !in lineIndent) lineIndent[token.line] = token.col
            if (token.type != TokType.OP) continue
            if (token.text == "{") {
                open.add(token)
            } else if (token.text == "}") {
                if (open.isEmpty()) {
                    if (firstStray == null) firstStray = token
                } else {
                    pairs.add(Pair(open.removeAt(open.lastIndex), token, open.size))
                }
            }
        }
        if (firstStray == null && open.isEmpty()) return null

        val misaligned = pairs.filter { pair ->
            lineIndent[pair.close.line] == pair.close.col && lineIndent[pair.open.line] != pair.close.col
        }
        return if (firstStray != null) {
            // The earliest `}` that closes the wrong block is the extra one.
            Problem.Stray(misaligned.firstOrNull()?.close ?: firstStray)
        } else {
            // The innermost block that was closed by somebody else's `}` is the one left open.
            Problem.Unclosed(misaligned.maxByOrNull { it.depth }?.open ?: open.last())
        }
    }
}
