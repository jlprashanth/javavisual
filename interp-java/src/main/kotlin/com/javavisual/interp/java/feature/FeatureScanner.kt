package com.javavisual.interp.java.feature

import com.javavisual.interp.java.check.Messages
import com.javavisual.interp.java.lex.JavaToken
import com.javavisual.interp.java.lex.JavaWords
import com.javavisual.interp.java.lex.TokType
import com.javavisual.trace.Diagnostic

/**
 * Runs on the token stream before parsing. Finds Java that is outside the supported subset
 * and names it, so it is never reported as the learner's mistake.
 */
internal object FeatureScanner {
    const val MAX_DIAGNOSTICS = 5

    class Found(val feature: Feature, val token: JavaToken)

    /** Every unsupported feature in the source, each once, at its first use, in source order. */
    fun findAll(tokens: List<JavaToken>): List<Found> {
        val scan = Scan(tokens)
        val seen = HashSet<String>()
        val found = ArrayList<Found>()
        for (i in 0 until scan.size) {
            if (scan.isInImport(i)) continue // imports are accepted and ignored
            for (rule in Features.rules) {
                val feature = rule.detect(scan, i) ?: continue
                if (feature.isReported && seen.add(feature.name)) found.add(Found(feature, scan.tok(i)))
            }
        }
        return found
    }

    /** At most five diagnostics: features that will never be supported first, then the not-yet ones. */
    fun scan(tokens: List<JavaToken>): List<Diagnostic> {
        val found = findAll(tokens)
        val ordered = found.filter { it.feature.neverSupported } + found.filter { !it.feature.neverSupported }
        return ordered.take(MAX_DIAGNOSTICS).map { Messages.unsupported(it.token.span, it.feature.name) }
    }
}

internal enum class BraceKind(val hasMembers: Boolean, val isTypeBody: Boolean) {
    CLASS_BODY(true, true),
    INTERFACE_BODY(true, true),
    RECORD_BODY(true, true),
    ANON_BODY(true, true),
    ENUM_BODY(false, true),
    ANNOTATION_BODY(false, true),
    CODE(false, false),
    SWITCH(false, false),
    LOOP(false, false),
}

internal enum class MemberKind { METHOD, CONSTRUCTOR, FIELD, INITIALIZER }

internal class Member(
    val kind: MemberKind,
    val name: String,
    val isStatic: Boolean,
    val isPrivate: Boolean,
    /** The kind of type body the member sits in. */
    val owner: BraceKind,
)

/**
 * The tokens of one source file plus what a quick structural pass learned about them:
 * which brace opens what, where class members start, which `:` belongs to a `?`.
 * Detectors in [Features] ask it questions about one token at a time.
 * Every question is safe for any index, also outside the token list.
 */
internal class Scan(all: List<JavaToken>) {
    private val tokens: List<JavaToken> = all.filter { it.type != TokType.COMMENT && it.type != TokType.EOF }
    val size: Int = tokens.size
    private val none = JavaToken(TokType.EOF, "", 0, 0, 1, 1, 1, 1)

    private val match = IntArray(size) { -1 }
    private val braceKinds = arrayOfNulls<BraceKind>(size)
    private val typeKinds = arrayOfNulls<BraceKind>(size)
    private val depths = IntArray(size)
    private val inCode = BooleanArray(size)
    private val doWhileTail = BooleanArray(size)
    private val breakInSwitch = BooleanArray(size)
    private val ternaryColon = BooleanArray(size)
    private val inMainParams = BooleanArray(size)
    private val inMainBody = BooleanArray(size)
    private val methodTypeParams = BooleanArray(size)
    private val inImport = BooleanArray(size)
    private val classOrdinal = IntArray(size)
    private val members = HashMap<Int, Member>()
    private val declaredTypes = HashSet<String>()

    /**
     * False when `{` and `}` do not pair up. Then nobody can tell what is a class member and
     * what is nested in what, so nothing is reported from that; the brace error is reported instead.
     */
    private var bracesBalanced = true

    init {
        matchBrackets()
        for (i in 0 until size) {
            if (typeKeywordKind(i) != null) declaredTypes.add(text(i + 1))
        }
        analyze()
    }

    // ---- Token questions ----

    fun tok(i: Int): JavaToken = if (i in 0 until size) tokens[i] else none
    fun text(i: Int): String = tok(i).text
    fun kw(i: Int, word: String): Boolean = tok(i).let { it.type == TokType.KEYWORD && it.text == word }
    fun sym(i: Int, symbol: String): Boolean = tok(i).let { it.type == TokType.OP && it.text == symbol }
    fun ident(i: Int): Boolean = tok(i).type == TokType.IDENT
    fun identIs(i: Int, name: String): Boolean = tok(i).let { it.type == TokType.IDENT && it.text == name }

    /** A JDK class name, unless the file declares a type of its own with that name. */
    fun className(i: Int, name: String): Boolean = identIs(i, name) && name !in declaredTypes
    fun className(i: Int, names: Set<String>): Boolean = ident(i) && text(i) in names && text(i) !in declaredTypes

    fun isDeclaredType(name: String): Boolean = name in declaredTypes

    // ---- Structure questions ----

    /** Number of `{` blocks around token i. */
    fun depth(i: Int): Int = if (bracesBalanced && i in 0 until size) depths[i] else 0

    /** What the `{` at i opens. */
    fun braceKind(i: Int): BraceKind? = if (i in 0 until size) braceKinds[i] else null

    /** For `class`, `interface`, `enum`, `record` at i: the kind of body the declaration has. */
    fun typeKind(i: Int): BraceKind? = if (i in 0 until size) typeKinds[i] else null

    /** The class member whose name (or opening brace, for an initializer) is at i. */
    fun memberAt(i: Int): Member? = if (bracesBalanced) members[i] else null

    /** 1 for the first top-level `class`, 2 for the second, 0 for any other token. */
    fun topLevelClassOrdinal(i: Int): Int = if (i in 0 until size) classOrdinal[i] else 0

    fun isDoWhileTail(i: Int): Boolean = i in 0 until size && doWhileTail[i]
    fun isBreakInSwitch(i: Int): Boolean = i in 0 until size && breakInSwitch[i]
    fun isInMainParams(i: Int): Boolean = i in 0 until size && (inMainParams[i] || (!bracesBalanced && looksLikeMainParams(i)))

    /**
     * With braces that do not pair up (a helper method that lost its `}`) `main` is not found as a
     * class member, but `main(String[] args)` is still not the learner's use of arrays: the brace
     * error is the one to report.
     */
    private fun looksLikeMainParams(i: Int): Boolean {
        var j = i
        while (j > 0 && i - j < 6 && !sym(j, "(")) j--
        if (!sym(j, "(") || !identIs(j - 1, "main")) return false
        var k = i
        while (k < size && k - i < 6 && !sym(k, ")")) k++
        return sym(k, ")")
    }
    fun isInMainBody(i: Int): Boolean = i in 0 until size && inMainBody[i]
    fun isMethodTypeParams(i: Int): Boolean = i in 0 until size && methodTypeParams[i]

    /** Token i is part of an `import ...;` line. */
    fun isInImport(i: Int): Boolean = i in 0 until size && inImport[i]

    /** `for (Type x : values)`, at the `for`. */
    fun isForEach(i: Int): Boolean {
        if (!kw(i, "for") || !sym(i + 1, "(")) return false
        val close = if (match[i + 1] >= 0) match[i + 1] else size
        var k = i + 2
        while (k < close) {
            if (sym(k, "(") && match[k] >= 0) {
                k = match[k] + 1
                continue
            }
            if (sym(k, ";") || sym(k, "{")) return false
            if (sym(k, ":") && !ternaryColon[k]) return true
            k++
        }
        return false
    }

    /** `name:` in front of a statement, at the name. */
    fun isLabel(i: Int): Boolean {
        if (!ident(i) || !sym(i + 1, ":") || ternaryColon[i + 1] || !inCode[i]) return false
        val before = tok(i - 1)
        return when (before.type) {
            TokType.OP -> before.text in LABEL_PREDECESSORS && !(before.text == ":" && ternaryColon[i - 1])
            TokType.KEYWORD -> before.text == "else" || before.text == "do"
            else -> false
        }
    }

    /** `->` at i that belongs to a `case` or `default` label rather than to a lambda. */
    fun isSwitchArrow(i: Int): Boolean {
        var j = i - 1
        while (j >= 0 && isCaseLabelPart(j)) j--
        return kw(j, "case") || kw(j, "default")
    }

    private fun isCaseLabelPart(j: Int): Boolean {
        val t = tok(j)
        return when (t.type) {
            TokType.IDENT, TokType.INT, TokType.LONG, TokType.CHAR, TokType.STRING -> true
            TokType.KEYWORD -> t.text == "null" || t.text == "true" || t.text == "false"
            TokType.OP -> t.text == "," || t.text == "." || t.text == "-"
            else -> false
        }
    }

    /** `switch` at i used as a value. */
    fun isSwitchExpression(i: Int): Boolean {
        val before = tok(i - 1)
        return when (before.type) {
            TokType.KEYWORD -> before.text == "return"
            TokType.OP -> before.text !in STATEMENT_BOUNDARIES
            else -> false
        }
    }

    /** `<` at i that opens type arguments, as in `List<String>` or `new Box<>()`. */
    fun isGenericArgs(i: Int): Boolean {
        if (!sym(i, "<") || !ident(i - 1) || !looksLikeTypeName(text(i - 1))) return false
        if (typeKind(i - 2) != null || isMethodTypeParams(i)) return false // a declaration of type parameters
        var open = 1
        var k = i + 1
        while (k < size) {
            val t = tokens[k]
            when (t.type) {
                TokType.IDENT -> {}
                TokType.KEYWORD -> if (t.text !in JavaWords.PRIMITIVE_TYPES && t.text != "extends" && t.text != "super") return false
                TokType.OP -> when (t.text) {
                    "<" -> open++
                    ">" -> open--
                    ">>" -> open -= 2
                    ">>>" -> open -= 3
                    ".", ",", "?", "[", "]", "&" -> {}
                    else -> return false
                }
                else -> return false
            }
            if (open <= 0) break
            k++
        }
        if (open != 0) return false
        val after = tok(k + 1)
        return after.type == TokType.IDENT || (after.type == TokType.OP && after.text in AFTER_TYPE_ARGS)
    }

    /** Type names are written like `List` or `T`; `MAX` and `count` are values. */
    private fun looksLikeTypeName(name: String): Boolean =
        name[0].isUpperCase() && (name.length == 1 || name.any { it.isLowerCase() })

    /** `x instanceof Type name`, at the `instanceof`. */
    fun isPatternInstanceof(i: Int): Boolean {
        var j = i + 1
        if (kw(j, "final")) j++
        if (!ident(j)) return false
        j++
        while (sym(j, ".") && ident(j + 1)) j += 2
        if (sym(j, "<")) j = skipTypeArgs(j)
        return ident(j)
    }

    /**
     * `new` at i that makes an object of a user class. Arrays and JDK classes that have their
     * own feature name (`new Scanner`, `new StringBuilder`, `new ArrayList<>`) are not counted.
     */
    fun createsObject(i: Int): Boolean {
        var j = i + 1
        if (!ident(j)) return false // new int[3]
        while (sym(j + 1, ".") && ident(j + 2)) j += 2
        val name = text(j)
        var after = j + 1
        if (sym(after, "<")) after = skipTypeArgs(after)
        if (sym(after, "[")) return false
        if (name in declaredTypes) return true
        if (name == "Object" || name in Features.EXCEPTIONS) return true
        return name !in Features.MODELLED_CLASSES && name !in Features.NAMED_NEVER_CLASSES && name !in JdkNames.classes
    }

    /** `.split(...)` at the name, when the separator is a pattern rather than plain text. */
    fun isRegexSplit(i: Int): Boolean {
        if (!identIs(i, "split") || !sym(i - 1, ".") || !sym(i + 1, "(")) return false
        if (sym(i + 2, ")")) return false
        val arg = tok(i + 2)
        if (arg.type != TokType.STRING) return true
        if (!sym(i + 3, ")") && !sym(i + 3, ",")) return true
        val separator = arg.value ?: return true
        return separator != "\\s+" && separator.any { it in REGEX_META }
    }

    /** From the `<` at j to the token after its closing `>`. */
    private fun skipTypeArgs(j: Int): Int {
        var open = 0
        var k = j
        while (k < size) {
            when {
                sym(k, "<") -> open++
                sym(k, ">") -> open--
                sym(k, ">>") -> open -= 2
                sym(k, ">>>") -> open -= 3
            }
            k++
            if (open <= 0) break
        }
        return k
    }

    // ---- The structural pass ----

    private fun matchBrackets() {
        val round = ArrayList<Int>()
        val square = ArrayList<Int>()
        val curly = ArrayList<Int>()
        for (i in 0 until size) {
            val t = tokens[i]
            if (t.type != TokType.OP) continue
            when (t.text) {
                "(" -> round.add(i)
                "[" -> square.add(i)
                "{" -> curly.add(i)
                ")" -> close(round, i)
                "]" -> close(square, i)
                "}" -> if (!close(curly, i)) bracesBalanced = false
            }
        }
        if (curly.isNotEmpty()) bracesBalanced = false
    }

    private fun close(open: ArrayList<Int>, i: Int): Boolean {
        if (open.isEmpty()) return false
        val o = open.removeAt(open.lastIndex)
        match[o] = i
        match[i] = o
        return true
    }

    /** For a keyword that starts a type declaration at i: the kind of body it will have. */
    private fun typeKeywordKind(i: Int): BraceKind? = when {
        !ident(i + 1) -> null
        kw(i, "class") -> if (sym(i - 1, ".")) null else BraceKind.CLASS_BODY
        kw(i, "interface") -> if (sym(i - 1, "@")) BraceKind.ANNOTATION_BODY else BraceKind.INTERFACE_BODY
        kw(i, "enum") -> BraceKind.ENUM_BODY
        identIs(i, "record") -> if ((sym(i + 2, "(") || sym(i + 2, "<")) && !sym(i - 1, ".")) BraceKind.RECORD_BODY else null
        else -> null
    }

    private fun analyze() {
        val stack = ArrayList<BraceKind>()
        var pendingType: BraceKind? = null
        var atMemberStart = false
        var ternary = 0
        var topLevelClasses = 0
        var importOpen = false

        for (i in 0 until size) {
            val t = tokens[i]
            val top = stack.lastOrNull()
            depths[i] = stack.size
            inCode[i] = top != null && !top.isTypeBody

            if (top == null && kw(i, "import")) importOpen = true
            if (importOpen) {
                // An import ends at its `;`. A missing `;` must not swallow the class that follows.
                if (sym(i, ";") || (!kw(i, "import") && !kw(i, "static") && !ident(i) && !sym(i, ".") && !sym(i, "*"))) {
                    importOpen = false
                } else {
                    inImport[i] = true
                }
            }

            if (atMemberStart && top != null && top.hasMembers && !sym(i, ";") && !sym(i, "}")) {
                atMemberStart = false
                member(i, top)
            }

            val typeKind = typeKeywordKind(i)
            if (typeKind != null) {
                typeKinds[i] = typeKind
                pendingType = typeKind
                if (stack.isEmpty() && typeKind == BraceKind.CLASS_BODY) classOrdinal[i] = ++topLevelClasses
            }

            if (t.type == TokType.OP) {
                when (t.text) {
                    "{" -> {
                        val kind = pendingType ?: braceKinds[i] ?: classifyBrace(i)
                        pendingType = null
                        braceKinds[i] = kind
                        stack.add(kind)
                        ternary = 0
                        if (kind.hasMembers) atMemberStart = true
                    }
                    "}" -> {
                        if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
                        ternary = 0
                        if (stack.lastOrNull()?.hasMembers == true) atMemberStart = true
                    }
                    ";" -> {
                        ternary = 0
                        if (top != null && top.hasMembers) atMemberStart = true
                    }
                    "?" -> if (!isWildcard(i)) ternary++
                    ":" -> if (ternary > 0) {
                        ternary--
                        ternaryColon[i] = true
                    }
                }
            } else if (t.type == TokType.KEYWORD) {
                when (t.text) {
                    "break" -> breakInSwitch[i] = stack.lastOrNull { it != BraceKind.CODE } == BraceKind.SWITCH
                    "do" -> markDoWhileTail(i)
                }
            }
        }
    }

    /** `?` at i inside type arguments: `List<?>`, `Map<String, ? extends Number>`. */
    private fun isWildcard(i: Int): Boolean =
        (sym(i - 1, "<") || sym(i - 1, ",")) &&
            (sym(i + 1, ">") || sym(i + 1, ">>") || sym(i + 1, ">>>") || sym(i + 1, ",") || kw(i + 1, "extends") || kw(i + 1, "super"))

    /** What a `{` in code opens, judged by what stands in front of it. */
    private fun classifyBrace(i: Int): BraceKind {
        if (kw(i - 1, "do")) return BraceKind.LOOP
        if (!sym(i - 1, ")")) return BraceKind.CODE
        val open = match[i - 1]
        if (open < 1) return BraceKind.CODE
        return when {
            kw(open - 1, "switch") -> BraceKind.SWITCH
            kw(open - 1, "for") || kw(open - 1, "while") -> BraceKind.LOOP
            followsNew(open - 1) -> BraceKind.ANON_BODY
            else -> BraceKind.CODE
        }
    }

    /** Is the type name ending at j the operand of `new`? Then `new Type(...) {` is an anonymous class. */
    private fun followsNew(end: Int): Boolean {
        var j = end
        if (sym(j, ">") || sym(j, ">>") || sym(j, ">>>")) {
            var open = 0
            while (j >= 0) {
                when {
                    sym(j, ">") -> open++
                    sym(j, ">>") -> open += 2
                    sym(j, ">>>") -> open += 3
                    sym(j, "<") -> open--
                }
                j--
                if (open <= 0) break
            }
        }
        if (!ident(j)) return false
        while (ident(j) || sym(j, ".")) j--
        return kw(j, "new")
    }

    private fun markDoWhileTail(i: Int) {
        var end = -1
        if (sym(i + 1, "{")) {
            end = match[i + 1]
        } else {
            // A body without braces ends at its first `;` outside parentheses.
            var k = i + 1
            while (k < size) {
                if (sym(k, "(") && match[k] >= 0) {
                    k = match[k]
                } else if (sym(k, ";")) {
                    end = k
                    break
                } else if (sym(k, "{") || sym(k, "}")) {
                    break
                }
                k++
            }
        }
        if (end >= 0 && kw(end + 1, "while")) doWhileTail[end + 1] = true
    }

    /**
     * Looks at the class member that starts at i and records what it is. Nothing is consumed:
     * the main pass goes on from i and sees the same tokens again.
     */
    private fun member(start: Int, owner: BraceKind) {
        var j = start
        var isStatic = false
        var isPrivate = false
        while (j < size) {
            val t = tokens[j]
            if (sym(j, "@") && ident(j + 1)) {
                j += 2
                while (sym(j, ".") && ident(j + 1)) j += 2
                if (sym(j, "(") && match[j] >= 0) j = match[j] + 1
            } else if (t.type == TokType.KEYWORD && t.text in JavaWords.MODIFIERS) {
                if (t.text == "static") isStatic = true
                if (t.text == "private") isPrivate = true
                j++
            } else {
                break
            }
        }
        if (j >= size) return
        if (sym(j, "{")) {
            members[j] = Member(MemberKind.INITIALIZER, "", isStatic, isPrivate, owner)
            braceKinds[j] = BraceKind.CODE
            return
        }
        if (typeKeywordKind(j) != null || sym(j, "@")) return // a nested type; the main pass handles it
        if (sym(j, "<")) {
            methodTypeParams[j] = true
            j = skipTypeArgs(j)
        }
        var k = j
        while (k < size && !(sym(k, "(") || sym(k, "=") || sym(k, ";") || sym(k, "{") || sym(k, "}"))) k++
        if (k >= size || k == j) return

        if (sym(k, "(")) {
            val nameAt = k - 1
            // `a.b(` is a call that strayed into the class body, not a declaration.
            if (!ident(nameAt) || sym(nameAt - 1, ".")) return
            val name = text(nameAt)
            val kind = if (nameAt == j) MemberKind.CONSTRUCTOR else MemberKind.METHOD
            members[nameAt] = Member(kind, name, isStatic, isPrivate, owner)
            if (kind == MemberKind.METHOD && name == "main") markMain(k)
        } else if (sym(k, "=") || sym(k, ";")) {
            var nameAt = k - 1
            while (nameAt > j && (sym(nameAt, "[") || sym(nameAt, "]"))) nameAt--
            if (nameAt > j && ident(nameAt)) {
                members[nameAt] = Member(MemberKind.FIELD, text(nameAt), isStatic, isPrivate, owner)
            }
        }
    }

    /** Marks the parameter list and the body of `main`, given its `(`. */
    private fun markMain(openParen: Int) {
        val closeParen = match[openParen]
        if (closeParen < 0) return
        for (p in openParen..closeParen) inMainParams[p] = true
        var body = closeParen + 1
        while (body < size && !sym(body, "{") && !sym(body, ";")) body++
        if (sym(body, "{")) {
            val end = if (match[body] >= 0) match[body] else size - 1
            for (p in body..end) inMainBody[p] = true
        }
    }

    private companion object {
        val LABEL_PREDECESSORS = setOf(";", "{", "}", ":", ")")
        val STATEMENT_BOUNDARIES = setOf(";", "{", "}", ")", ":")
        val AFTER_TYPE_ARGS = setOf("(", ")", "[", ".", "::", ",", ">", "{", "&", "...")
        const val REGEX_META = "\\.[]{}()*+?^$|"
    }
}
