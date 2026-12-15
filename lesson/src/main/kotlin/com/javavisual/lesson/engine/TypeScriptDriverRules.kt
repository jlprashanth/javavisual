package com.javavisual.lesson.engine

import com.javavisual.trace.Assembled
import com.javavisual.trace.Diagnostic

/**
 * The driver-line rules of LESSON_FORMAT section 10 for TypeScript (milestone TS8). Java's rules are keyed on its own
 * diagnostic codes (`Misconceptions.DRIVER_RULES`); `:interp-ts` reports the TypeScript compiler's codes (`TS2304`, `TS2554`,
 * ...), so this is the same table for them. One tsc code can mean several things here, as one Java code does, and the text
 * round it (the driver line, the learner's declarations) tells which.
 *
 * Only the rule is chosen here. The wording is in `feedback/generic_typescript.json`.
 */
internal object TypeScriptDriverRules {
    /**
     * The rule for [diagnostic], or null when it is not about the learner's function, class or value. [own] is true when the
     * diagnostic is on one of the learner's own lines: then only a function that logs where it should return is recognised.
     */
    fun ruleFor(diagnostic: Diagnostic, assembled: Assembled, own: Boolean): String? {
        val source = Source(assembled, diagnostic)
        if (own) return if (diagnostic.code == "TS2355" && source.bodyLogs()) "prints-instead-of-returns" else null
        return when (diagnostic.code) {
            // Cannot find a name: a class made with `new` (or a type), or a function called by name.
            "TS2304", "TS2552" -> when {
                diagnostic.message.startsWith("There is no type named") || source.beforeSpan.contains(NEW_AT_END) -> "no-such-class"
                source.afterSpan.trimStart().startsWith("(") -> "no-such-function"
                else -> null
            }
            // No such property: a method when it is called, a field when it is read; or a property of a returned value.
            "TS2339", "TS2551" -> {
                val (on, name) = NO_PROPERTY.find(diagnostic.message)?.destructured ?: return null
                when {
                    on in source.classes -> if (source.afterSpan.trimStart().startsWith("(")) "no-such-method" else "no-such-field"
                    // A property read from a value that is not one of the learner's types: the driver's own values are right (the
                    // reference solution runs on them), so it is the value the learner's function gives back that is of another kind.
                    name.isNotEmpty() -> "wrong-return-type"
                    else -> null
                }
            }
            // An element read from a value that cannot be indexed: a function that gives back another kind of value.
            "TS7053" -> "wrong-return-type"
            "TS2341", "TS2445" -> "private-member"
            // A void value used as a value.
            "TS1345" -> "prints-instead-of-returns"
            "TS2554", "TS2555" -> {
                val callee = source.callee() ?: return null
                when {
                    callee.isNew -> if (callee.name in source.classes) "wrong-constructor" else null
                    callee.name.substringAfterLast('.') in source.declared -> "wrong-parameters"
                    else -> null
                }
            }
            "TS2345", "TS2769" -> typeMismatch(source, FITS_NOT.find(diagnostic.message)?.destructured, needs = needsOf(diagnostic.message))
            "TS2322" -> typeMismatch(source, WRONG_TYPE.find(diagnostic.message)?.destructured, assignment = true)
            // A value of the driver does not have the properties of the learner's type.
            "TS2741", "TS2739", "TS2740" -> typeMismatch(source, null, needs = needsOf(diagnostic.message))
            "TS2353" -> typeMismatch(source, null)
            else -> null
        }
    }

    /**
     * Something of one type where another is needed. A `void` value is a function that prints; two of the program's own types
     * are classes that need `extends` or `implements`; a value that goes into a call of the learner's function or class is
     * not the kind its parameter takes; anything else is a return value of the wrong kind.
     */
    private fun typeMismatch(source: Source, types: MatchResult.Destructured?, assignment: Boolean = false, needs: String? = null): String? {
        if (types != null) {
            val (from, to) = types
            if (from == "void") return "prints-instead-of-returns"
            if (from in source.classes && to in source.classes) return "not-a-kind-of"
        }
        if (assignment) return "wrong-return-type"
        val callee = source.enclosingCallee()
        // Members missing from a value that is kept in a variable, not given to a call: it is not a kind of the type that needs them.
        if (needs != null && callee == null) return if (needs in source.classes) "not-a-kind-of" else "wrong-return-type"
        // The span is itself a call of the learner's function: its result is what does not fit the library call around it.
        source.callOf(source.spanText)?.let { if (it.name.substringAfterLast('.') in source.declared) return "wrong-return-type" }
        if (callee == null) return "wrong-return-type"
        return when {
            callee.isNew -> if (callee.name in source.classes) "wrong-constructor" else "wrong-return-type"
            callee.name.substringAfterLast('.') in source.declared -> "wrong-parameters"
            else -> "wrong-return-type"
        }
    }

    private val NEW_AT_END = Regex("""\bnew\s*$""")
    private val NO_PROPERTY = Regex("""^(.+) has no property named (\w+)\.$""")
    private val FITS_NOT = Regex("""^(.+?) does not fit where (.+?) is needed\.$""")
    /** The type that needs the members: "a is missing, but Y needs it." and "X is missing a, b, which Y needs." */
    private val MISSING_FOR = Regex("""(?:but (.+?) needs (?:it|them)\.$|which (.+?) needs\.$)""")
    private fun needsOf(message: String): String? = MISSING_FOR.find(message)?.let { it.groupValues[1].ifEmpty { it.groupValues[2] } }

    private val WRONG_TYPE = Regex("""^A value of type (.+) cannot go where (.+) is expected\.$""")

    private class Callee(val name: String, val isNew: Boolean)

    /** The program and the place of one diagnostic in it. */
    private class Source(private val assembled: Assembled, diagnostic: Diagnostic) {
        private val text = assembled.source
        private val lineStarts: List<Int> = buildList {
            add(0)
            text.forEachIndexed { i, c -> if (c == '\n') add(i + 1) }
        }
        private val span = diagnostic.span
        private val ownEnd = assembled.editableFromLine + assembled.editableLineCount

        private fun offset(line: Int, col: Int): Int = ((lineStarts.getOrNull(line - 1) ?: text.length) + col - 1).coerceIn(0, text.length)

        val spanStart = offset(span.startLine, span.startCol)
        val spanEnd = maxOf(spanStart, offset(span.endLine, span.endCol))
        val spanText: String get() = text.substring(spanStart, spanEnd)
        val beforeSpan: String get() = text.substring(lineStarts.getOrElse(span.startLine - 1) { 0 }, spanStart)
        val afterSpan: String get() = text.substring(spanEnd, text.indexOf('\n', spanEnd).let { if (it < 0) text.length else it })

        val classes: Set<String> by lazy {
            Regex("""\b(?:class|interface)\s+(\w+)""").findAll(text).map { it.groupValues[1] }.toSet()
        }

        /** The names the learner's own lines declare that can be called: functions, constants and variables, methods. */
        val declared: Set<String> by lazy {
            val own = text.lines().drop(assembled.editableFromLine - 1).take(assembled.editableLineCount).joinToString("\n")
            val names = HashSet<String>()
            Regex("""\bfunction\s*\*?\s*(\w+)""").findAll(own).forEach { names.add(it.groupValues[1]) }
            Regex("""\b(?:const|let|var)\s+(\w+)""").findAll(own).forEach { names.add(it.groupValues[1]) }
            Regex("""(?m)^\s*(?:(?:public|private|protected|static|readonly|async|get|set)\s+)*(\w+)\s*(?:<[^>]*>)?\(""").findAll(own)
                .forEach { if (it.groupValues[1] !in KEYWORDS) names.add(it.groupValues[1]) }
            names
        }

        /** `new Name(` or `name(` at the start of [piece]. */
        fun callOf(piece: String): Callee? {
            val m = Regex("""^(new\s+)?([\w$.]+)\s*(?:<[^>]*>)?\(""").find(piece.trim()) ?: return null
            return Callee(m.groupValues[2], m.groupValues[1].isNotEmpty())
        }

        /** The call the diagnostic is about: the span itself when it is a call (a missing argument), else the call it is in. */
        fun callee(): Callee? = callOf(spanText) ?: enclosingCallee()

        /**
         * The call whose brackets the span is in: the nearest `(` still open at the span. The scan starts after the learner's
         * lines when the span is on the driver, and skips text literals and comments.
         */
        fun enclosingCallee(): Callee? {
            val from = if (span.startLine > ownEnd) offset(ownEnd, 1) else 0
            val open = ArrayList<Callee?>()
            var i = from
            while (i < spanStart && i < text.length) {
                val c = text[i]
                when {
                    c == '"' || c == '\'' || c == '`' -> {
                        i++
                        while (i < text.length && text[i] != c) {
                            if (text[i] == '\\') i++
                            i++
                        }
                    }
                    c == '/' && text.getOrNull(i + 1) == '/' -> while (i < text.length && text[i] != '\n') i++
                    c == '/' && text.getOrNull(i + 1) == '*' -> {
                        val end = text.indexOf("*/", i + 2)
                        i = if (end < 0) text.length else end + 1
                    }
                    c == '(' -> {
                        val m = Regex("""(new\s+)?([\w$.]+)\s*(?:<[^>]*>)?$""").find(text.substring(maxOf(from, i - 80), i))
                        open.add(m?.let { Callee(it.groupValues[2], it.groupValues[1].isNotEmpty()) })
                    }
                    c == '[' || c == '{' -> open.add(null)
                    c == ')' || c == ']' || c == '}' -> if (open.isNotEmpty()) open.removeAt(open.lastIndex)
                }
                i++
            }
            return open.lastOrNull { it != null }
        }

        /** True when the function whose return type the span is on has a `console.log` and no `return`. */
        fun bodyLogs(): Boolean {
            val open = text.indexOf('{', spanEnd).takeIf { it >= 0 } ?: return false
            var depth = 0
            var i = open
            while (i < text.length) {
                when (text[i]) {
                    '{' -> depth++
                    '}' -> if (--depth == 0) break
                }
                i++
            }
            val body = text.substring(open, minOf(i + 1, text.length))
            return Regex("""\bconsole\.log\b""").containsMatchIn(body) && !Regex("""\breturn\b""").containsMatchIn(body)
        }
    }

    private val KEYWORDS = setOf("if", "for", "while", "switch", "catch", "return", "function", "new", "typeof", "await", "else", "constructor", "super")
}
