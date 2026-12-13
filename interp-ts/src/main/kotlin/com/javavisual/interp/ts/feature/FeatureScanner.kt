package com.javavisual.interp.ts.feature

import com.javavisual.interp.ts.check.Messages
import com.javavisual.interp.ts.lex.TokType
import com.javavisual.interp.ts.lex.TsToken
import com.javavisual.trace.Diagnostic

/**
 * Runs on the tokens before parsing and finds the features that can be told apart by their tokens alone. UNSUPPORTED wins over
 * everything (INTERPRETER_SPEC section 8.1): a program that uses one of these is never reported as having a mistake. One
 * diagnostic per distinct feature, at most five. The parser names the ones that need its structure (arrays, objects, ...).
 */
internal object FeatureScanner {
    private const val MAX = 5

    fun scan(all: List<TsToken>): List<Diagnostic> {
        val tokens = all.filter { it.type != TokType.COMMENT }
        val found = LinkedHashMap<String, Diagnostic>()
        fun note(feature: String, token: TsToken) {
            if (found.size < MAX && feature !in found) found[feature] = Messages.unsupported(feature, token.span)
        }
        for ((i, t) in tokens.withIndex()) {
            val prev = tokens.getOrNull(i - 1)
            val after = tokens.getOrNull(i + 1)
            when (t.type) {
                TokType.KEYWORD -> when (t.text) {
                    "enum" -> note(Features.ENUMS, t)
                    "import", "export" -> note(Features.MODULES, t)
                    "try", "catch", "finally" -> note(Features.TRY, t)
                    "delete" -> note(Features.DELETE, t)
                    "debugger" -> note(Features.DEBUGGER, t)
                    "with" -> note(Features.WITH, t)
                    "instanceof" -> note(Features.INSTANCEOF, t)
                    "in" -> note(
                        if (tokens.getOrNull(i - 4)?.isKeyword("for") == true && tokens.getOrNull(i - 3)?.isOp("(") == true) Features.FOR_IN else Features.IN_OPERATOR,
                        t,
                    )
                    "new" -> after?.takeIf { it.type == TokType.IDENT }?.let { name -> Features.UNMODELLED_GLOBALS[name.text]?.let { note(it, t) } }
                }
                TokType.IDENT -> when {
                    t.text == "async" && after != null && !after.nlBefore &&
                        (after.isKeyword("function") || after.type == TokType.IDENT || after.isOp("(")) -> note(Features.ASYNC, t)
                    t.text == "await" && after != null && !after.isOp("=") && !after.isOp(";") && !after.isOp(")") -> note(Features.ASYNC, t)
                    t.text == "yield" && after != null && !after.nlBefore && after.type != TokType.OP -> note(Features.GENERATORS, t)
                }
                TokType.OP -> when (t.text) {
                    "@" -> note(Features.DECORATORS, t)
                    "#" -> note(Features.PRIVATE_NAMES, t)
                }
                TokType.BIGINT -> note(Features.BIGINT, t)
                TokType.REGEX -> note(Features.REGEX, t)
                else -> {}
            }
            if (prev != null && prev.isOp(".") && t.type == TokType.IDENT && t.text == "then") note(Features.PROMISES, t)
        }
        return found.values.toList()
    }

}
