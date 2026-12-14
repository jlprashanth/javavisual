package com.javavisual.interp.ts.lib

import com.javavisual.interp.ts.check.FnParam
import com.javavisual.interp.ts.check.ObjInfo
import com.javavisual.interp.ts.check.Ty

/** The type of a call of a built-in: [params] are required up to [required], then optional, then any number of [rest]. */
internal class Sig(
    val params: List<Ty>,
    val ret: Ty,
    val required: Int = params.size,
    val rest: Ty? = null,
    /** Works out the type of the result from the types of the arguments (`map` gives an array of what the callback gives). */
    val retFn: ((List<Ty>) -> Ty)? = null,
)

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
        "Array", "Object", "JSON", "Promise", "setTimeout", "clearTimeout", "queueMicrotask",
    )

    /** What `setTimeout` gives back: an object, only good for `clearTimeout`. */
    val TIMEOUT: Ty = Ty.Obj(ObjInfo("Timeout"))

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
        "setTimeout" to Sig(listOf(Ty.Fn(listOf(FnParam("args", Ty.Arr(A), rest = true)), A), N), TIMEOUT, required = 1, rest = A),
        "clearTimeout" to Sig(listOf(A), V, required = 0),
        "queueMicrotask" to Sig(listOf(Ty.Fn(emptyList(), A)), V),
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
        "split" to fn(Ty.Arr(S), S, N, required = 1),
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
        "Array" -> arrayNs[name]
        "Object" -> objectNs[name]
        "JSON" -> jsonNs[name]
        "Promise" -> promiseNs[name]
        else -> null
    }

    /** The functions of `Promise`. The checker types a call by its own rules (it needs the types of the elements), these say what exists. */
    private val promiseNs: Map<String, Member> = listOf("resolve", "reject", "all", "allSettled", "race").associateWith {
        Member.Fn(Sig(listOf(A), Ty.Prom(A), required = 0))
    }

    /** `Awaited<T>`: what `await` gives for a value of type [t]. */
    fun awaited(t: Ty): Ty = when (t) {
        is Ty.Prom -> awaited(t.elem)
        is Ty.Union -> Ty.union(t.members.map { awaited(it) })
        else -> t
    }

    /** A method of an Error: `message`, `name` and `toString`. */
    fun errorMember(name: String): Member? = when (name) {
        "message", "name" -> Member.Const(S)
        "toString" -> fn(S)
        else -> null
    }

    /** `then`, `catch` and `finally` of a `Promise<elem>`. */
    fun promiseMember(elem: Ty, name: String): Member? {
        fun cb(param: Ty, optional: Boolean = false) = Ty.Fn(listOf(FnParam("value", param, optional)), A)
        fun result(t: Ty?): Ty = when (t) {
            is Ty.Fn -> awaited(t.ret.widen()).let { if (it == Ty.Void) Ty.Undef else it }
            else -> elem
        }
        return when (name) {
            "then" -> Member.Fn(
                Sig(
                    listOf(Ty.union(listOf(cb(elem), Ty.Undef, Ty.Null)), Ty.union(listOf(cb(A), Ty.Undef, Ty.Null))),
                    Ty.Prom(A),
                    required = 0,
                    retFn = { args ->
                        val onFulfilled = args.getOrNull(0)
                        val onRejected = args.getOrNull(1)
                        val parts = ArrayList<Ty>()
                        parts.add(if (onFulfilled is Ty.Fn) result(onFulfilled) else elem)
                        if (onRejected is Ty.Fn) parts.add(result(onRejected))
                        Ty.Prom(Ty.union(parts))
                    },
                ),
            )
            "catch" -> Member.Fn(
                Sig(
                    listOf(Ty.union(listOf(cb(A), Ty.Undef, Ty.Null))),
                    Ty.Prom(A),
                    required = 0,
                    retFn = { args -> Ty.Prom(Ty.union(listOf(elem, if (args.getOrNull(0) is Ty.Fn) result(args[0]) else elem))) },
                ),
            )
            "finally" -> Member.Fn(Sig(listOf(Ty.union(listOf(Ty.Fn(emptyList(), A), Ty.Undef, Ty.Null))), Ty.Prom(elem), required = 0))
            else -> null
        }
    }

    private val arrayNs: Map<String, Member> = mapOf(
        "isArray" to fn(B, U),
        "from" to Member.Fn(Sig(listOf(A, Ty.Fn(listOf(FnParam("value", A), FnParam("index", N)), A)), Ty.Arr(A), required = 1)),
    )

    private val objectNs: Map<String, Member> = mapOf(
        "keys" to fn(Ty.Arr(S), A),
        "values" to fn(Ty.Arr(A), A),
        "entries" to fn(Ty.Arr(Ty.Tuple(listOf(S, A))), A),
        "assign" to Member.Fn(Sig(listOf(A), A, required = 1, rest = A)),
        "fromEntries" to fn(Ty.Obj(ObjInfo(null).also { it.index = A }), A),
    )

    private val jsonNs: Map<String, Member> = mapOf(
        "stringify" to Member.Fn(Sig(listOf(A, A, A), S, required = 1)),
    )

    private val arrayMemberNames: Set<String> = setOf(
        "length", "push", "pop", "shift", "unshift", "slice", "splice", "concat", "join", "reverse", "sort", "indexOf", "lastIndexOf",
        "includes", "find", "findIndex", "filter", "map", "forEach", "some", "every", "reduce", "flat", "flatMap", "fill", "at", "toString",
    )

    /** A method or property of an array or tuple whose elements have type [elem]. */
    fun arrayMember(elem: Ty, name: String): Member? {
        val t = elem
        val callback = Ty.Fn(listOf(FnParam("value", t), FnParam("index", N), FnParam("array", Ty.Arr(t))), A)
        val optional = Ty.union(listOf(t, Ty.Undef))
        return when (name) {
            "length" -> Member.Const(N)
            "push", "unshift" -> Member.Fn(Sig(emptyList(), N, required = 0, rest = t))
            "pop", "shift" -> Member.Fn(Sig(emptyList(), optional))
            "slice" -> Member.Fn(Sig(listOf(N, N), Ty.Arr(t), required = 0))
            "splice" -> Member.Fn(Sig(listOf(N, N), Ty.Arr(t), required = 1, rest = t))
            "concat" -> Member.Fn(Sig(emptyList(), Ty.Arr(t), required = 0, rest = A))
            "join" -> Member.Fn(Sig(listOf(S), S, required = 0))
            "reverse" -> Member.Fn(Sig(emptyList(), Ty.Arr(t)))
            "sort" -> Member.Fn(Sig(listOf(Ty.Fn(listOf(FnParam("a", t), FnParam("b", t)), A)), Ty.Arr(t), required = 0))
            "indexOf", "lastIndexOf" -> Member.Fn(Sig(listOf(t, N), N, required = 1))
            "includes" -> Member.Fn(Sig(listOf(t, N), B, required = 1))
            "find" -> Member.Fn(Sig(listOf(callback), optional))
            "findIndex" -> Member.Fn(Sig(listOf(callback), N))
            "filter" -> Member.Fn(Sig(listOf(callback), Ty.Arr(t)))
            "map" -> Member.Fn(Sig(listOf(callback), Ty.Arr(A), retFn = { args -> Ty.Arr(callbackResult(args.firstOrNull())) }))
            "forEach" -> Member.Fn(Sig(listOf(callback), V))
            "some", "every" -> Member.Fn(Sig(listOf(callback), B))
            "reduce" -> Member.Fn(
                Sig(
                    listOf(Ty.Fn(listOf(FnParam("accumulator", A), FnParam("value", t), FnParam("index", N), FnParam("array", Ty.Arr(t))), A), A),
                    A,
                    required = 1,
                    retFn = { args -> if (args.size >= 2) args[1].widen() else t },
                ),
            )
            "flat" -> Member.Fn(Sig(listOf(N), Ty.Arr(A), required = 0))
            "flatMap" -> Member.Fn(Sig(listOf(callback), Ty.Arr(A)))
            "fill" -> Member.Fn(Sig(listOf(t, N, N), Ty.Arr(t), required = 1))
            "at" -> Member.Fn(Sig(listOf(N), optional))
            "toString" -> Member.Fn(Sig(emptyList(), S))
            else -> null
        }
    }

    private fun callbackResult(t: Ty?): Ty = when (t) {
        is Ty.Fn -> t.ret.widen().let { if (it == Ty.Void) Ty.Undef else it }
        else -> A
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
            "Array" -> arrayNs.keys
            "Object" -> objectNs.keys
            "JSON" -> jsonNs.keys
            "Promise" -> promiseNs.keys
            else -> emptySet()
        }
        ty is Ty.Prom -> setOf("then", "catch", "finally")
        ty is Ty.Err -> setOf("message", "name", "toString")
        ty is Ty.Arr || ty is Ty.Tuple -> arrayMemberNames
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
        ty is Ty.Prom -> "promise"
        ty is Ty.Err -> "error"
        else -> null
    }

    fun isRealMember(ty: Ty, name: String): Boolean {
        if (ty is Ty.Arr || ty is Ty.Tuple) return "array.$name" in realMembers
        if (ty is Ty.Fn || ty is Ty.ClassRef) return "function.$name" in realMembers
        val key = typeKey(ty) ?: return false
        return "$key.$name" in realMembers
    }
}
