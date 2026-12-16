package com.javavisual.interp.java.feature

import com.javavisual.interp.java.feature.Level.J10
import com.javavisual.interp.java.feature.Level.J11a
import com.javavisual.interp.java.feature.Level.J11b
import com.javavisual.interp.java.feature.Level.J1a
import com.javavisual.interp.java.feature.Level.J1b
import com.javavisual.interp.java.feature.Level.J2
import com.javavisual.interp.java.feature.Level.J5
import com.javavisual.interp.java.feature.Level.J6
import com.javavisual.interp.java.feature.Level.J7
import com.javavisual.interp.java.feature.Level.J8a
import com.javavisual.interp.java.feature.Level.J8b
import com.javavisual.interp.java.feature.Level.J9a
import com.javavisual.interp.java.feature.Level.J9b
import com.javavisual.interp.java.lex.TokType

/** Interpreter levels in the order they are delivered. Levels are cumulative. */
internal enum class Level { J1a, J2, J1b, J5, J6, J7, J8a, J8b, J9a, J9b, J10, J11a, J11b }

/** Something Java allows that JavaVisual may not run. `level == null`: never supported. */
internal class Feature(val name: String, val level: Level?) {
    val neverSupported: Boolean get() = level == null

    /** False once the feature's level is implemented. */
    val isReported: Boolean get() = level == null || level !in Features.implementedLevels
}

/**
 * One row of the registry: a display name (or a name pattern for a family such as
 * `class {Name}`), its level, and the detector that spots it at one token.
 */
internal class Rule(val name: String, val level: Level?, val detect: Scan.(Int) -> Feature?)

/** The registry of INTERPRETER_SPEC section 8.3. */
internal object Features {
    /**
     * Levels the interpreter runs today. A milestone that implements a level adds it here;
     * that takes the level's features off the not-yet list.
     */
    val implementedLevels: Set<Level> = setOf(J1a, J2, J1b, J5, J6, J7, J8a, J8b, J9a, J9b, J10, J11a, J11b)

    private val registered = ArrayList<Rule>()

    val rules: List<Rule> get() = registered

    /** Rules for features of a level that is not implemented yet. */
    val notYet: List<Rule> get() = registered.filter { it.level != null && it.level !in implementedLevels }

    val never: List<Rule> get() = registered.filter { it.level == null }

    private fun feature(name: String, level: Level?, matches: Scan.(Int) -> Boolean): Feature {
        val feature = Feature(name, level)
        registered.add(Rule(name, level) { i -> if (matches(this, i)) feature else null })
        return feature
    }

    private fun family(pattern: String, level: Level?, detect: Scan.(Int) -> Feature?) {
        registered.add(Rule(pattern, level, detect))
    }

    // ---- Names of JDK classes ----

    val WRAPPERS = setOf("Integer", "Long", "Double", "Character", "Boolean", "Byte", "Short")
    val COLLECTIONS = setOf(
        "ArrayList", "LinkedList", "List", "ArrayDeque", "Deque", "Queue", "Stack", "HashSet", "Set",
        "HashMap", "Map", "Iterator", "Collections", "Collection", "Iterable",
    )
    val ORDERING = setOf("Comparable", "Comparator", "TreeMap", "TreeSet", "LinkedHashMap", "LinkedHashSet", "PriorityQueue")
    val FUNCTIONAL = setOf(
        "Runnable", "Predicate", "Function", "BiFunction", "Consumer", "BiConsumer", "Supplier",
        "UnaryOperator", "BinaryOperator",
    )
    val STREAMS = setOf("Stream", "IntStream", "Collectors")
    val OPTIONALS = setOf("Optional", "OptionalInt", "OptionalDouble")
    val EXCEPTIONS = setOf(
        "Throwable", "Exception", "RuntimeException", "Error", "ArithmeticException",
        "ArrayIndexOutOfBoundsException", "StringIndexOutOfBoundsException", "IndexOutOfBoundsException",
        "NegativeArraySizeException", "NullPointerException", "ClassCastException", "NumberFormatException",
        "IllegalArgumentException", "IllegalStateException", "UnsupportedOperationException",
        "ConcurrentModificationException", "NoSuchElementException", "StackOverflowError", "IOException",
    )
    val IGNORED_ANNOTATIONS = setOf("Override", "FunctionalInterface", "SuppressWarnings")

    /** Every JDK class the interpreter models at some level. `jdk-members.txt` lists their members. */
    val MODELLED_CLASSES: Set<String> =
        setOf("String", "System", "PrintStream", "Object", "Math", "StringBuilder", "Arrays") +
            WRAPPERS + COLLECTIONS + ORDERING + FUNCTIONAL + STREAMS + OPTIONALS + EXCEPTIONS + IGNORED_ANNOTATIONS

    /** JDK classes that are never supported and have their own feature name instead of `class {Name}`. */
    val NAMED_NEVER_CLASSES = setOf("Scanner", "Thread", "ExecutorService", "Executors", "Random", "Pattern")

    /** The level at which a modelled class can first be mentioned. */
    private val CLASS_LEVEL: Map<String, Level> = buildMap {
        put("String", J1a)
        put("System", J1a)
        put("Math", J1b)
        WRAPPERS.forEach { put(it, J1b) }
        put("Arrays", J6)
        put("StringBuilder", J7)
        COLLECTIONS.forEach { put(it, J9a) }
        ORDERING.forEach { put(it, J9b) }
        FUNCTIONAL.forEach { put(it, J11a) }
        STREAMS.forEach { put(it, J11b) }
        OPTIONALS.forEach { put(it, J11b) }
    }

    /** Static members the interpreter will have, and the level each arrives at. */
    private val STATIC_MEMBERS: Map<String, Map<String, Level>> = mapOf(
        "System" to members(J1a, "out"),
        "Math" to members(J1b, "abs", "max", "min", "pow", "sqrt", "round", "floor", "ceil"),
        "Integer" to members(J1b, "parseInt", "valueOf", "toString", "MAX_VALUE", "MIN_VALUE") + members(J9b, "compare"),
        "Long" to members(J1b, "parseLong", "valueOf", "toString", "MAX_VALUE", "MIN_VALUE") + members(J9b, "compare"),
        "Double" to members(J1b, "parseDouble", "valueOf", "toString", "MAX_VALUE", "MIN_VALUE") + members(J9b, "compare"),
        "Boolean" to members(J1b, "valueOf", "toString") + members(J9b, "compare"),
        "Byte" to members(J1b, "MAX_VALUE", "MIN_VALUE"),
        "Short" to members(J1b, "MAX_VALUE", "MIN_VALUE"),
        "Character" to members(J1b, "valueOf", "toString", "MAX_VALUE", "MIN_VALUE") + members(
            J7, "isDigit", "isLetter", "isLetterOrDigit", "isUpperCase", "isLowerCase", "isWhitespace",
            "toUpperCase", "toLowerCase", "getNumericValue",
        ) + members(J9b, "compare"),
        "String" to members(J1b, "valueOf") + members(J7, "join", "format"),
        "Arrays" to members(J6, "toString", "deepToString", "sort", "equals", "fill", "copyOf") +
            members(J9a, "asList") + members(J11b, "stream"),
        "List" to members(J9a, "of"),
        "Collections" to members(J9a, "sort", "reverse", "max", "min", "swap") + members(J11a, "reverseOrder"),
        "Comparator" to members(J11a, "comparing", "naturalOrder", "reverseOrder"),
        "Stream" to members(J11b, "of"),
        "IntStream" to members(J11b, "range", "rangeClosed"),
        "Collectors" to members(J11b, "toList", "toSet", "joining", "groupingBy", "counting", "toMap"),
        "Optional" to members(J11b, "of", "empty", "ofNullable"),
    )

    /** `Type.member` pairs that have a feature name of their own. */
    private val NAMED_STATIC = setOf(
        "System.in", "System.exit", "System.currentTimeMillis", "System.nanoTime", "Math.random", "String.format",
    )

    /** Methods called on a String value, and the level each arrives at. */
    private val STRING_METHODS: Map<String, Level> =
        members(J1b, "length", "charAt", "equals", "isEmpty") + members(
            J7, "substring", "indexOf", "lastIndexOf", "contains", "startsWith", "endsWith", "equalsIgnoreCase",
            "compareTo", "toUpperCase", "toLowerCase", "trim", "concat", "replace", "repeat", "split",
            "toCharArray", "intern",
        )

    private fun members(level: Level, vararg names: String): Map<String, Level> = names.associateWith { level }

    // ---- Features of a later level ----

    val WHILE_LOOP = feature("while loop", J2) { kw(it, "while") && !isDoWhileTail(it) }
    val DO_WHILE_LOOP = feature("do-while loop", J2) { kw(it, "do") }
    val FOR_LOOP = feature("for loop", J2) { kw(it, "for") && !isForEach(it) }
    val BREAK = feature("break", J2) { kw(it, "break") && !isBreakInSwitch(it) }
    val CONTINUE = feature("continue", J2) { kw(it, "continue") }
    val LABELS = feature("labels", J2) { isLabel(it) }

    val BYTE = feature("byte", J1b) { kw(it, "byte") }
    val SHORT = feature("short", J1b) { kw(it, "short") }
    val FLOAT = feature("float", J1b) { kw(it, "float") || tok(it).type == TokType.FLOAT }
    val WRAPPER_TYPES = feature("wrapper types (Integer, Double, ...)", J1b) { className(it, WRAPPERS) }
    val MATH_METHODS = feature("Math methods", J1b) {
        className(it, "Math") && sym(it + 1, ".") && !identIs(it + 2, "random")
    }

    val OTHER_METHODS = feature("methods other than main", J5) {
        memberAt(it)?.let { m -> m.kind == MemberKind.METHOD && m.name != "main" } == true
    }
    val STATIC_FIELDS = feature("static fields", J5) {
        memberAt(it)?.let { m -> m.kind == MemberKind.FIELD && m.isStatic && m.owner != BraceKind.INTERFACE_BODY } == true
    }

    /**
     * Not in the table of section 8.3: `return` is not listed for J1a and arrives with methods
     * (J5, M24, which is when this rule stops reporting it).
     */
    val RETURN = feature("return", J5) { kw(it, "return") && isInMainBody(it) }

    val ARRAYS = feature("arrays", J6) {
        ((sym(it, "[") || sym(it, "]")) && !isInMainParams(it)) || className(it, "Arrays")
    }
    val FOR_EACH = feature("for-each loop", J6) { kw(it, "for") && isForEach(it) }

    val STRING_BUILDER = feature("StringBuilder", J7) { className(it, "StringBuilder") }
    val PRINTF = feature("printf / String.format", J7) {
        sym(it - 1, ".") && sym(it + 1, "(") &&
            (identIs(it, "printf") || (identIs(it, "format") && (identIs(it - 2, "String") || identIs(it - 2, "out"))))
    }

    val CLASSES = feature("classes and objects (new)", J8a) {
        (kw(it, "new") && createsObject(it)) ||
            topLevelClassOrdinal(it) > 1 ||
            kw(it, "this") ||
            className(it, "Object") ||
            memberAt(it)?.let { m ->
                m.kind == MemberKind.CONSTRUCTOR ||
                    (m.kind == MemberKind.FIELD && !m.isStatic && m.owner != BraceKind.INTERFACE_BODY)
            } == true
    }
    val INSTANCEOF = feature("instanceof", J8a) { kw(it, "instanceof") && !isPatternInstanceof(it) }

    val INHERITANCE = feature("inheritance (extends)", J8b) {
        (kw(it, "extends") && (kw(it - 2, "class") || kw(it - 2, "interface") || sym(it - 1, ">"))) ||
            (kw(it, "super") && !sym(it - 1, "?")) ||
            kw(it, "protected")
    }
    val ABSTRACT = feature("abstract classes", J8b) { kw(it, "abstract") }
    val INTERFACES = feature("interfaces", J8b) {
        (kw(it, "interface") && !sym(it - 1, "@")) || kw(it, "implements")
    }

    val COLLECTION_TYPES = feature("collections (List, Set, Map, Queue)", J9a) { className(it, COLLECTIONS) }
    val GENERIC_ARGS = feature("generic type arguments (<...>)", J9a) { isGenericArgs(it) }

    val COMPARABLE = feature("Comparable / Comparator", J9b) { className(it, "Comparable") || className(it, "Comparator") }
    val TREE_MAP = feature("TreeMap", J9b) { className(it, "TreeMap") }
    val LINKED_HASH_MAP = feature("LinkedHashMap", J9b) { className(it, "LinkedHashMap") }
    val PRIORITY_QUEUE = feature("PriorityQueue", J9b) { className(it, "PriorityQueue") }

    /** Not in the table of section 8.3, though both types arrive with J9b. */
    val TREE_SET = feature("TreeSet", J9b) { className(it, "TreeSet") }
    val LINKED_HASH_SET = feature("LinkedHashSet", J9b) { className(it, "LinkedHashSet") }

    val TRY = feature("try / catch / finally", J10) {
        (kw(it, "try") && !sym(it + 1, "(")) || kw(it, "catch") || kw(it, "finally")
    }
    val THROW = feature("throw", J10) { kw(it, "throw") }
    val THROWS = feature("throws", J10) { kw(it, "throws") }

    val LAMBDAS = feature("lambda expressions", J11a) {
        (sym(it, "->") && !isSwitchArrow(it)) || className(it, FUNCTIONAL)
    }
    val METHOD_REFS = feature("method references (::)", J11a) { sym(it, "::") }
    val ANONYMOUS = feature("anonymous classes", J11a) { braceKind(it) == BraceKind.ANON_BODY }

    val STREAM_API = feature("streams", J11b) {
        className(it, STREAMS) || (identIs(it, "stream") && sym(it - 1, ".") && sym(it + 1, "("))
    }
    val OPTIONAL = feature("Optional", J11b) { className(it, OPTIONALS) }

    init {
        // `String methods`: named as `String.length()` and so on. Without types the receiver is
        // not known, so any call of one of these names on a value is taken to be a String method.
        family("String methods", J1b) { i ->
            val level = if (ident(i) && sym(i - 1, ".") && sym(i + 1, "(")) STRING_METHODS[text(i)] else null
            if (level == null || (ident(i - 2) && isClassName(text(i - 2)))) null else Feature("String.${text(i)}()", level)
        }
    }

    // ---- Features that are never supported ----

    val SCANNER = feature("Scanner (keyboard input)", null) {
        className(it, "Scanner") || (identIs(it, "in") && sym(it - 1, ".") && identIs(it - 2, "System"))
    }
    val VAR = feature("var (type inference for locals)", null) { identIs(it, "var") && ident(it + 1) }
    val SWITCH_ARROWS = feature("switch with arrows (->)", null) {
        (sym(it, "->") && isSwitchArrow(it)) || (kw(it, "switch") && isSwitchExpression(it))
    }
    val TEXT_BLOCKS = feature("text blocks (triple quotes)", null) { tok(it).type == TokType.TEXT_BLOCK }
    val RECORDS = feature("records", null) { typeKind(it) == BraceKind.RECORD_BODY }
    val ENUMS = feature("enum types", null) { kw(it, "enum") }
    val NESTED_CLASSES = feature("classes declared inside another class", null) {
        typeKind(it) != null && depth(it) > 0
    }
    val OWN_GENERICS = feature("declaring your own generic class or method (<T>)", null) {
        sym(it, "<") && ((ident(it - 1) && typeKind(it - 2) != null) || isMethodTypeParams(it))
    }
    val VARARGS = feature("varargs (...)", null) { sym(it, "...") }
    val INSTANCEOF_PATTERN = feature("instanceof with a pattern variable", null) {
        kw(it, "instanceof") && isPatternInstanceof(it)
    }
    val THREADS = feature("threads", null) {
        className(it, "Thread") || className(it, "ExecutorService") || className(it, "Executors") ||
            kw(it, "synchronized") || kw(it, "volatile") ||
            (ident(it) && text(it) in THREAD_CALLS && sym(it + 1, "("))
    }
    val TRY_WITH_RESOURCES = feature("try-with-resources", null) { kw(it, "try") && sym(it + 1, "(") }
    val RANDOM = feature("random numbers (Math.random, Random)", null) {
        className(it, "Random") || (identIs(it, "random") && sym(it - 1, ".") && identIs(it - 2, "Math"))
    }
    val CLOCK = feature("the clock (System.currentTimeMillis, nanoTime)", null) {
        (identIs(it, "currentTimeMillis") || identIs(it, "nanoTime")) && sym(it - 1, ".") && identIs(it - 2, "System")
    }
    val SYSTEM_EXIT = feature("System.exit", null) { identIs(it, "exit") && sym(it - 1, ".") && identIs(it - 2, "System") }
    val PACKAGE = feature("package declarations", null) { kw(it, "package") }
    val ANNOTATIONS = feature("annotations", null) {
        sym(it, "@") && (kw(it + 1, "interface") || (ident(it + 1) && text(it + 1) !in IGNORED_ANNOTATIONS))
    }
    val INITIALIZER_BLOCKS = feature("initializer blocks", null) { memberAt(it)?.kind == MemberKind.INITIALIZER }
    val INTERFACE_STATIC_METHODS = feature("static or private methods in interfaces", null) {
        memberAt(it)?.let { m ->
            m.kind == MemberKind.METHOD && m.owner == BraceKind.INTERFACE_BODY && (m.isStatic || m.isPrivate)
        } == true
    }
    val NUMBER_FORMS = feature("hex, octal and binary number literals", null) { tok(it).nonDecimal }
    val UNICODE_ESCAPES = feature("unicode escapes (\\u....)", null) { tok(it).unicodeEscape }
    val ASSERT = feature("assert", null) { kw(it, "assert") }
    val PRINT_STACK_TRACE = feature("printStackTrace", null) { identIs(it, "printStackTrace") && sym(it - 1, ".") }
    val REGEX = feature("regular expressions", null) {
        className(it, "Pattern") || isRegexSplit(it) ||
            (ident(it) && text(it) in REGEX_CALLS && sym(it - 1, ".") && sym(it + 1, "("))
    }

    init {
        family("class {Name}", null) { i ->
            val name = text(i)
            val isJdkClass = ident(i) && name[0].isUpperCase() && name in JdkNames.classes &&
                name !in MODELLED_CLASSES && name !in NAMED_NEVER_CLASSES && !isDeclaredType(name) &&
                !sym(i - 1, "@") &&
                // `Outer.Inner`: the outer name is the one that gets reported.
                !(sym(i - 1, ".") && ident(i - 2) && text(i - 2)[0].isUpperCase())
            if (isJdkClass) Feature("class $name", null) else null
        }

        // A real member of a modelled class that the interpreter does not have. Only static
        // access can be seen in the tokens; calls on values need types and belong to the checker.
        family("{Type}.{method}()", null) { i ->
            staticMember(i)?.let { (type, member) ->
                val level = STATIC_MEMBERS.getValue(type)[member]
                when {
                    // Arrives after the class itself, like Character.isDigit() (J7) after wrappers (J1b).
                    level != null -> if (level > CLASS_LEVEL.getValue(type)) Feature(memberName(i), level) else null
                    "$type.$member" in JdkNames.members -> Feature(memberName(i), null)
                    // Not a JDK member at all: a typo, which is the checker's business.
                    else -> null
                }
            }
        }
    }

    private val THREAD_CALLS = setOf("wait", "notify", "notifyAll")
    private val REGEX_CALLS = setOf("matches", "replaceAll", "replaceFirst")

    /** At token i: `Type.member` where Type is a modelled class with static members. */
    private fun Scan.staticMember(i: Int): Pair<String, String>? {
        if (!ident(i) || !sym(i + 1, ".") || !ident(i + 2) || sym(i - 1, ".")) return null
        val type = text(i)
        val member = text(i + 2)
        if (type !in STATIC_MEMBERS || isDeclaredType(type) || "$type.$member" in NAMED_STATIC) return null
        return type to member
    }

    /** `Type.method()` for a call, `Type.FIELD` for anything else. */
    private fun Scan.memberName(i: Int): String =
        "${text(i)}.${text(i + 2)}" + if (sym(i + 3, "(")) "()" else ""

    private fun Scan.isClassName(name: String): Boolean = name in MODELLED_CLASSES || isDeclaredType(name)
}
