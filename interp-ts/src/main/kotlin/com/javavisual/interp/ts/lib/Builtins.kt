package com.javavisual.interp.ts.lib

import com.javavisual.interp.ts.check.Ty

/** The type of a call of a built-in: [params] are required up to [required], then optional, then any number of [rest]. */
internal class Sig(val params: List<Ty>, val ret: Ty, val required: Int = params.size, val rest: Ty? = null)

/** A member of a built-in: a function or a constant. */
internal sealed class Member {
    class Fn(val sig: Sig) : Member()
    class Const(val ty: Ty) : Member()
}

/**
 * What the checker knows about the library: the globals, `Math`, `Number`, `String`, `console`, and the methods of numbers,
 * strings and booleans. Their behaviour is in `Lib.kt`; this file is the part the compiler's types describe.
 */
internal object Builtins {
    private val N = Ty.Num
    private val S = Ty.Str
    private val B = Ty.Bool
    private val V = Ty.Void
    private val U = Ty.Unknown
    private val A = Ty.Any

    private fun fn(ret: Ty, vararg params: Ty, required: Int = params.size) = Member.Fn(Sig(params.toList(), ret, required))

    /** Names of the global objects and functions. */
    val GLOBAL_NAMES: Set<String> = setOf(
        "Math", "Number", "String", "Boolean", "console", "NaN", "Infinity", "undefined",
        "parseInt", "parseFloat", "isNaN", "isFinite",
        "Error", "TypeError", "RangeError", "ReferenceError", "SyntaxError", "EvalError", "URIError",
    )

    val ERROR_NAMES: Set<String> = setOf("Error", "TypeError", "RangeError", "ReferenceError", "SyntaxError", "EvalError", "URIError")

    /** The global functions that can be called by their plain name. */
    private val GLOBAL_FUNCTIONS: Map<String, Sig> = mapOf(
        "Number" to Sig(listOf(A), N, required = 0),
        "String" to Sig(listOf(A), S, required = 0),
        "Boolean" to Sig(listOf(U), B, required = 0),
        "parseInt" to Sig(listOf(S, N), N, required = 1),
        "parseFloat" to Sig(listOf(S), N),
        "isNaN" to Sig(listOf(N), B),
        "isFinite" to Sig(listOf(N), B),
    )

    fun globalFunction(name: String): Sig? = GLOBAL_FUNCTIONS[name]

    private val unaryMath = listOf(
        "abs", "acos", "acosh", "asin", "asinh", "atan", "atanh", "cbrt", "ceil", "clz32", "cos", "cosh", "exp", "expm1", "floor",
        "fround", "log", "log10", "log1p", "log2", "round", "sign", "sin", "sinh", "sqrt", "tan", "tanh", "trunc",
    )

    private val math: Map<String, Member> = buildMap {
        for (name in unaryMath) put(name, fn(N, N))
        put("atan2", fn(N, N, N))
        put("pow", fn(N, N, N))
        put("imul", fn(N, N, N))
        put("max", Member.Fn(Sig(emptyList(), N, required = 0, rest = N)))
        put("min", Member.Fn(Sig(emptyList(), N, required = 0, rest = N)))
        put("hypot", Member.Fn(Sig(emptyList(), N, required = 0, rest = N)))
        for (name in listOf("E", "LN10", "LN2", "LOG10E", "LOG2E", "PI", "SQRT1_2", "SQRT2")) put(name, Member.Const(N))
    }

    private val number: Map<String, Member> = mapOf(
        "isInteger" to fn(B, U), "isSafeInteger" to fn(B, U), "isFinite" to fn(B, U), "isNaN" to fn(B, U),
        "parseFloat" to fn(N, S), "parseInt" to fn(N, S, N, required = 1),
        "EPSILON" to Member.Const(N), "MAX_SAFE_INTEGER" to Member.Const(N), "MIN_SAFE_INTEGER" to Member.Const(N),
        "MAX_VALUE" to Member.Const(N), "MIN_VALUE" to Member.Const(N), "POSITIVE_INFINITY" to Member.Const(N),
        "NEGATIVE_INFINITY" to Member.Const(N), "NaN" to Member.Const(N),
    )

    private val stringNs: Map<String, Member> = mapOf(
        "fromCharCode" to Member.Fn(Sig(emptyList(), S, required = 0, rest = N)),
        "fromCodePoint" to Member.Fn(Sig(emptyList(), S, required = 0, rest = N)),
    )

    private val consoleNs: Map<String, Member> = mapOf(
        "log" to Member.Fn(Sig(emptyList(), V, required = 0, rest = A)),
        "info" to Member.Fn(Sig(emptyList(), V, required = 0, rest = A)),
        "debug" to Member.Fn(Sig(emptyList(), V, required = 0, rest = A)),
    )

    private val stringMembers: Map<String, Member> = mapOf(
        "length" to Member.Const(N),
        "charAt" to fn(S, N, required = 0), "charCodeAt" to fn(N, N, required = 0),
        "codePointAt" to fn(Ty.union(listOf(N, Ty.Undef)), N, required = 0),
        "at" to fn(Ty.union(listOf(S, Ty.Undef)), N),
        "indexOf" to fn(N, S, N, required = 1), "lastIndexOf" to fn(N, S, N, required = 1),
        "includes" to fn(B, S, N, required = 1), "startsWith" to fn(B, S, N, required = 1), "endsWith" to fn(B, S, N, required = 1),
        "slice" to fn(S, N, N, required = 0), "substring" to fn(S, N, N, required = 1),
        "toUpperCase" to fn(S), "toLowerCase" to fn(S), "trim" to fn(S), "trimStart" to fn(S), "trimEnd" to fn(S),
        "padStart" to fn(S, N, S, required = 1), "padEnd" to fn(S, N, S, required = 1),
        "repeat" to fn(S, N),
        "concat" to Member.Fn(Sig(emptyList(), S, required = 0, rest = S)),
        "replace" to fn(S, S, S), "replaceAll" to fn(S, S, S),
        "toString" to fn(S), "valueOf" to fn(S),
    )

    private val numberMembers: Map<String, Member> = mapOf(
        "toFixed" to fn(S, N, required = 0), "toString" to fn(S, N, required = 0), "valueOf" to fn(N),
    )

    private val booleanMembers: Map<String, Member> = mapOf("toString" to fn(S), "valueOf" to fn(B))

    /** `Math.max`, `console.log`, `Number.MAX_SAFE_INTEGER`, ...; null when the namespace has no such member. */
    fun namespaceMember(ns: String, name: String): Member? = when (ns) {
        "Math" -> math[name]
        "Number" -> number[name]
        "String" -> stringNs[name]
        "console" -> consoleNs[name]
        else -> null
    }

    /** A method or property of a value of the primitive type [ty]; null when its type has no such member. */
    fun primitiveMember(ty: Ty, name: String): Member? = when {
        ty.isStringLike -> stringMembers[name]
        ty.isNumberLike -> numberMembers[name]
        ty.isBooleanLike -> booleanMembers[name]
        else -> null
    }

    fun memberNames(ty: Ty): Set<String> = when {
        ty.isStringLike -> stringMembers.keys
        ty.isNumberLike -> numberMembers.keys
        ty.isBooleanLike -> booleanMembers.keys
        ty is Ty.Ns -> when (ty.name) {
            "Math" -> math.keys
            "Number" -> number.keys
            "String" -> stringNs.keys
            "console" -> consoleNs.keys
            else -> emptySet()
        }
        else -> emptySet()
    }

    /** Names of the real members of the library types (generated from Node.js), so a real one that is not built is not called a typo. */
    private val realMembers: Set<String> by lazy {
        val stream = Builtins::class.java.getResourceAsStream("/ts-members.txt") ?: return@lazy emptySet()
        stream.bufferedReader().useLines { lines -> lines.filter { it.isNotBlank() && !it.startsWith("#") }.toSet() }
    }

    /** The key of the real-members list for a receiver type: `string`, `number`, `boolean`, `Math`, ... */
    fun typeKey(ty: Ty): String? = when {
        ty.isStringLike -> "string"
        ty.isNumberLike -> "number"
        ty.isBooleanLike -> "boolean"
        ty is Ty.Ns -> ty.name
        else -> null
    }

    fun isRealMember(ty: Ty, name: String): Boolean {
        val key = typeKey(ty) ?: return false
        return "$key.$name" in realMembers
    }
}
