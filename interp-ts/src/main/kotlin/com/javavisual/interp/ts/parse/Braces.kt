package com.javavisual.interp.ts.parse

import com.javavisual.interp.ts.lex.TokType
import com.javavisual.interp.ts.lex.TsToken

/** Unbalanced braces explain a parse error better than the place where the parser gave up. */
internal object Braces {
    sealed class Problem {
        class Stray(val token: TsToken) : Problem()
        class Unclosed(val token: TsToken) : Problem()
    }

    fun check(tokens: List<TsToken>): Problem? {
        val open = ArrayList<TsToken>()
        for (t in tokens) {
            if (t.type != TokType.OP) continue
            if (t.text == "{") {
                open.add(t)
            } else if (t.text == "}") {
                if (open.isEmpty()) return Problem.Stray(t)
                open.removeAt(open.lastIndex)
            }
        }
        return open.lastOrNull()?.let { Problem.Unclosed(it) }
    }
}
