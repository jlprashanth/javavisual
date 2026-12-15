package com.javavisual.trace.viz

/**
 * Which variables a piece of source uses as an index, and of which array, list or text (VISUALIZERS section 10).
 *
 * A name is an index of `a` when it stands in the subscript of `a[...]`, or in the index argument of `a.get(...)`,
 * `a.set(...)`, `a.charAt(...)`, `a.substring(...)` and the like. Only the name itself counts: in `count[s.charAt(i) - 'a']`
 * the name `i` indexes `s`, not `count`; in `a[b[i]]` it indexes `b`, not `a`. Read from the source text alone, so it is
 * the same for every step of a trace.
 */
object IndexUse {
    /**
     * [rows]: for each array variable, the names in its first subscript (or its only index argument). [columns]: the names in
     * its second subscript (`g[r][c]`: `r` is a row of `g`, `c` a column). [used]: every name that is an index of anything.
     */
    class Uses(val rows: Map<String, Set<String>>, val columns: Map<String, Set<String>>, val used: Set<String>) {
        /** True when [name] is an index of the array variable [array], in either place. */
        fun indexes(array: String, name: String): Boolean = name in rows[array].orEmpty() || name in columns[array].orEmpty()
    }

    private val EMPTY = Uses(emptyMap(), emptyMap(), emptySet())

    private val cache = object : LinkedHashMap<String, Uses>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Uses>?): Boolean = size > 16
    }

    /** The uses in [source], remembered for the last few sources. */
    fun of(source: String): Uses {
        if ('[' !in source && '(' !in source) return EMPTY
        synchronized(cache) { cache[source]?.let { return it } }
        val made = scan(source)
        synchronized(cache) { cache[source] = made }
        return made
    }

    /** Which argument positions of a call are indexes. `add` is one only when it has two arguments. */
    private val INDEX_ARGS = mapOf(
        "get" to listOf(0), "set" to listOf(0), "remove" to listOf(0), "add" to listOf(0),
        "charAt" to listOf(0), "setCharAt" to listOf(0), "deleteCharAt" to listOf(0), "insert" to listOf(0),
        "substring" to listOf(0, 1), "subList" to listOf(0, 1),
    )

    private val NOT_ARRAYS = setOf(
        "int", "long", "short", "byte", "char", "double", "float", "boolean", "String", "Integer", "Object", "var", "let", "const",
        "number", "return", "new",
    )

    /** The uses in [raw], worked out afresh: for a short piece of source such as one step's statement. */
    fun scan(raw: String): Uses {
        val s = blank(raw)
        val rows = LinkedHashMap<String, LinkedHashSet<String>>()
        val columns = LinkedHashMap<String, LinkedHashSet<String>>()
        val used = LinkedHashSet<String>()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (!(c.isLetter() || c == '_' || c == '$')) {
                // A number such as 10L or 0x1F is not a name.
                i = if (c.isDigit()) skipWord(s, i) else i + 1
                continue
            }
            val end = skipWord(s, i)
            val word = s.substring(i, end)
            val after = skipSpaces(s, end)
            val precededByNew = isNewBefore(s, i)
            if (after < s.length && s[after] == '[' && word !in NOT_ARRAYS && !precededByNew) {
                var at = after
                var k = 0
                while (at < s.length && s[at] == '[') {
                    val close = matching(s, at, '[', ']') ?: break
                    val names = namesIn(s.substring(at + 1, close))
                    if (names.isNotEmpty()) {
                        used.addAll(names)
                        (if (k == 0) rows else columns).getOrPut(word) { LinkedHashSet() }.addAll(names)
                    }
                    k++
                    at = skipSpaces(s, close + 1)
                }
            } else if (after < s.length && s[after] == '.') {
                // `word.method(args)`: the receiver is indexed by some of the arguments.
                val m = skipSpaces(s, after + 1)
                if (m < s.length && (s[m].isLetter() || s[m] == '_')) {
                    val methodEnd = skipWord(s, m)
                    val positions = INDEX_ARGS[s.substring(m, methodEnd)]
                    val open = skipSpaces(s, methodEnd)
                    if (positions != null && open < s.length && s[open] == '(') {
                        val close = matching(s, open, '(', ')')
                        if (close != null) {
                            val args = splitArguments(s.substring(open + 1, close))
                            val method = s.substring(m, methodEnd)
                            if (method != "add" || args.size == 2) {
                                for (p in positions) {
                                    val names = args.getOrNull(p)?.let(::namesIn).orEmpty()
                                    if (names.isEmpty()) continue
                                    used.addAll(names)
                                    rows.getOrPut(word) { LinkedHashSet() }.addAll(names)
                                }
                            }
                        }
                    }
                }
            }
            i = end
        }
        return Uses(rows, columns, used)
    }

    /**
     * The names that stand in the index expression [expr] itself: not the members of an object (`a.length`), not the arguments
     * of a call or the subscripts of another array (`Math.min(i, 3)`, `b[i]`), which are somebody else's.
     */
    fun namesIn(expr: String): Set<String> {
        val out = LinkedHashSet<String>()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            if (!(c.isLetter() || c == '_' || c == '$')) {
                i = if (c.isDigit()) skipWord(expr, i) else i + 1
                continue
            }
            val end = skipWord(expr, i)
            val word = expr.substring(i, end)
            val before = previousNonSpace(expr, i)?.let { expr[it] }
            val after = skipSpaces(expr, end)
            val next = expr.getOrNull(after)
            when {
                next == '(' -> i = (matching(expr, after, '(', ')') ?: expr.lastIndex) + 1
                next == '[' -> {
                    var at = after
                    while (at < expr.length && expr[at] == '[') {
                        at = skipSpaces(expr, (matching(expr, at, '[', ']') ?: expr.lastIndex) + 1)
                    }
                    i = at
                }
                before == '.' || next == '.' -> i = end
                else -> {
                    out.add(word)
                    i = end
                }
            }
        }
        return out
    }

    /** The text with string and character literals and comments turned into blanks, so that nothing inside them is read. */
    private fun blank(text: String): String {
        val out = StringBuilder(text.length)
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                c == '/' && text.getOrNull(i + 1) == '/' -> {
                    while (i < text.length && text[i] != '\n') {
                        out.append(' ')
                        i++
                    }
                }
                c == '/' && text.getOrNull(i + 1) == '*' -> {
                    val close = text.indexOf("*/", i + 2).let { if (it < 0) text.length else it + 2 }
                    while (i < close) {
                        out.append(if (text[i] == '\n') '\n' else ' ')
                        i++
                    }
                }
                c == '"' || c == '\'' || c == '`' -> {
                    out.append(' ')
                    i++
                    while (i < text.length && text[i] != c && text[i] != '\n') {
                        if (text[i] == '\\' && i + 1 < text.length) {
                            out.append(' ')
                            i++
                        }
                        out.append(' ')
                        i++
                    }
                    if (i < text.length) {
                        out.append(if (text[i] == '\n') '\n' else ' ')
                        i++
                    }
                }
                else -> {
                    out.append(c)
                    i++
                }
            }
        }
        return out.toString()
    }

    private fun skipWord(s: String, from: Int): Int {
        var i = from
        while (i < s.length && (s[i].isLetterOrDigit() || s[i] == '_' || s[i] == '$')) i++
        return i
    }

    private fun skipSpaces(s: String, from: Int): Int {
        var i = from
        while (i < s.length && s[i].isWhitespace()) i++
        return i
    }

    private fun previousNonSpace(s: String, before: Int): Int? {
        var i = before - 1
        while (i >= 0 && s[i].isWhitespace()) i--
        return if (i >= 0) i else null
    }

    private fun isNewBefore(s: String, wordStart: Int): Boolean {
        val last = previousNonSpace(s, wordStart) ?: return false
        return last >= 2 && s.substring(last - 2, last + 1) == "new" && (last - 3 < 0 || !(s[last - 3].isLetterOrDigit() || s[last - 3] == '_'))
    }

    /** The index of the bracket that closes the one at [open], or null when the text ends first. */
    private fun matching(s: String, open: Int, opening: Char, closing: Char): Int? {
        var depth = 0
        for (i in open until s.length) {
            if (s[i] == opening) depth++
            if (s[i] == closing) {
                depth--
                if (depth == 0) return i
            }
        }
        return null
    }

    /** The arguments of a call, cut at the commas that are not inside a bracket. */
    private fun splitArguments(args: String): List<String> {
        val out = ArrayList<String>()
        var depth = 0
        var start = 0
        for (i in args.indices) {
            when (args[i]) {
                '(', '[', '{' -> depth++
                ')', ']', '}' -> depth--
                ',' -> if (depth == 0) {
                    out.add(args.substring(start, i))
                    start = i + 1
                }
            }
        }
        if (args.isNotBlank()) out.add(args.substring(start))
        return out
    }
}
