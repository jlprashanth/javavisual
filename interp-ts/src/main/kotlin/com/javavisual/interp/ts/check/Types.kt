package com.javavisual.interp.ts.check

import com.javavisual.interp.ts.ast.TypeNode
import com.javavisual.interp.ts.ast.VarKind
import com.javavisual.interp.ts.eval.JsNumber
import com.javavisual.trace.Span

/** The types of the part of TypeScript that runs (strict mode): primitives, their literals, unions, `any`, `unknown`. */
internal sealed class Ty {
    data object Num : Ty()
    data object Str : Ty()
    data object Bool : Ty()
    data object Null : Ty()
    data object Undef : Ty()
    data object Void : Ty()
    data object Any : Ty()
    data object Unknown : Ty()
    data object Never : Ty()
    data class NumLit(val v: Double) : Ty()
    data class StrLit(val s: String) : Ty()
    data class BoolLit(val b: Boolean) : Ty()
    data class Union(val members: List<Ty>) : Ty()

    /** A built-in object such as `Math` or `console`: only member access and calls are allowed on it. */
    data class Ns(val name: String) : Ty()

    /** An object made by `new Error(...)`. */
    data class Err(val name: String) : Ty()

    /** How the type is written in a message: `number`, `"a"`, `5`, `number | string`. */
    fun describe(): String = when (this) {
        Num -> "number"
        Str -> "string"
        Bool -> "boolean"
        Null -> "null"
        Undef -> "undefined"
        Void -> "void"
        Any -> "any"
        Unknown -> "unknown"
        Never -> "never"
        is NumLit -> JsNumber.toString(v)
        is StrLit -> "\"" + s + "\""
        is BoolLit -> b.toString()
        is Union -> members.joinToString(" | ") { it.describe() }
        is Ns -> name
        is Err -> name
    }

    /** The name the variables panel shows for a variable of this type. */
    fun display(): String = widen().describe()

    /** `5` becomes `number`, `"a"` becomes `string`: what `let x = 5` gives `x`. */
    fun widen(): Ty = when (this) {
        is NumLit -> Num
        is StrLit -> Str
        is BoolLit -> Bool
        is Union -> union(members.map { it.widen() })
        else -> this
    }

    val isNumberLike: Boolean get() = this == Num || this is NumLit
    val isStringLike: Boolean get() = this == Str || this is StrLit
    val isBooleanLike: Boolean get() = this == Bool || this is BoolLit

    /** True when the compiler cannot say much about a value of this type, so the checker says nothing either. */
    val isLoose: Boolean get() = this == Any || this == Unknown || this is Union || this == Never

    /** `undefined` is one of the values: a variable of this type needs no value before it is read. */
    val allowsUndefined: Boolean
        get() = when (this) {
            Undef, Void, Any, Unknown -> true
            is Union -> members.any { it.allowsUndefined }
            else -> false
        }

    companion object {
        fun union(parts: List<Ty>): Ty {
            val flat = ArrayList<Ty>()
            for (p in parts) {
                val items = if (p is Union) p.members else listOf(p)
                for (m in items) if (m !in flat) flat.add(m)
            }
            if (flat.any { it == Any }) return Any
            // true | false is boolean
            if (BoolLit(true) in flat && BoolLit(false) in flat) {
                val at = flat.indexOf(BoolLit(true))
                flat.remove(BoolLit(true))
                flat.remove(BoolLit(false))
                flat.add(minOf(at, flat.size), Bool)
            }
            // A literal is absorbed by its own primitive.
            if (Num in flat) flat.removeAll { it is NumLit }
            if (Str in flat) flat.removeAll { it is StrLit }
            if (Bool in flat) flat.removeAll { it is BoolLit }
            return when (flat.size) {
                0 -> Never
                1 -> flat[0]
                else -> Union(flat)
            }
        }

        /** What `typeof x` is: a union of the eight words. */
        val TYPEOF: Ty = Union(listOf("string", "number", "bigint", "boolean", "symbol", "undefined", "object", "function").map { StrLit(it) })

        fun of(node: TypeNode): Ty = when (node) {
            is TypeNode.Keyword -> when (node.name) {
                "number" -> Num
                "string" -> Str
                "boolean" -> Bool
                "any" -> Any
                "unknown" -> Unknown
                "never" -> Never
                "null" -> Null
                "undefined" -> Undef
                "void" -> Void
                else -> Any
            }
            is TypeNode.StrLit -> StrLit(node.value)
            is TypeNode.NumLit -> NumLit(node.value)
            is TypeNode.BoolLit -> BoolLit(node.value)
            is TypeNode.Union -> union(node.members.map { of(it) })
        }

        /** Can a value of type [from] be stored where [to] is wanted (strict null checks on)? */
        fun assignable(from: Ty, to: Ty): Boolean {
            if (from == to) return true
            if (to == Any || to == Unknown) return true
            if (from == Any || from == Never) return true
            if (from is Union) return from.members.all { assignable(it, to) }
            if (to is Union) return to.members.any { assignable(from, it) }
            return when (from) {
                is NumLit -> to == Num
                is StrLit -> to == Str
                is BoolLit -> to == Bool
                Undef -> to == Void
                else -> false
            }
        }

        /** The relation `===`, `==` and `case` need: could two values of these types ever be equal? */
        fun comparable(a: Ty, b: Ty): Boolean {
            if (a == Any || b == Any || a == Unknown || b == Unknown) return true
            if (a == Never || b == Never) return true
            if (a == Null || a == Undef || b == Null || b == Undef) return true
            if (a is Union) return a.members.any { comparable(it, b) }
            if (b is Union) return b.members.any { comparable(a, it) }
            return when (a) {
                is NumLit -> b == Num || (b is NumLit && b.v == a.v)
                Num -> b.isNumberLike
                is StrLit -> b == Str || (b is StrLit && b.s == a.s)
                Str -> b.isStringLike
                is BoolLit -> b == Bool || (b is BoolLit && b.b == a.b)
                Bool -> b.isBooleanLike
                else -> a == b
            }
        }
    }
}

/** One variable of the program. */
internal class Sym(
    val name: String,
    val kind: VarKind,
    val declSpan: Span,
    /** Position of the declaration in the source, to tell a use before it from a use after it. */
    val declOffset: Int,
    val slot: Int,
) {
    /** The type of a read of this variable; null until the declaration is checked. */
    var type: Ty? = null

    /** The type written after the colon, or null. */
    var annotation: Ty? = null

    /** Set when the walk has passed the declaration, so a use before it is told from a use after it. */
    var declared = false

    /** The name of the type as shown beside the variable (`number`, `string | number`, `any`). */
    var display: String = "any"

    /** The declarator, so a `var` used above its line can still have its type worked out. */
    var declarator: com.javavisual.interp.ts.ast.Declarator? = null

    /** Declared as a union, `unknown` or `any`: tsc narrows these by assignment and `typeof`, which the checker does not follow. */
    var opaque = false

    val isConst: Boolean get() = kind == VarKind.CONST
    val line: Int get() = declSpan.startLine
}
