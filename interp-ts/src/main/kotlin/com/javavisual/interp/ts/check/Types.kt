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

    /** Only ever passed as an expected type: "this place has no type to give the expression" (an unannotated `const f = x => x`). */
    data object NoCtx : Ty()

    /** `T[]`. */
    data class Arr(val elem: Ty) : Ty()

    /** `[A, B]`. */
    data class Tuple(val elems: List<Ty>) : Ty()

    /** `Promise<T>`: a value that will be a `T` later. */
    data class Prom(val elem: Ty) : Ty()

    /** An object type: an interface, a type literal, an object literal, or the instances of a class. Compared by its members. */
    class Obj(val info: ObjInfo, val fresh: Boolean = false) : Ty() {
        override fun equals(other: kotlin.Any?): Boolean = other is Obj && other.info === info
        override fun hashCode(): Int = System.identityHashCode(info)
    }

    /** A function type. [ret] can be set after the body has been checked. */
    class Fn(val params: List<FnParam>, var ret: Ty) : Ty() {
        override fun equals(other: kotlin.Any?): Boolean = this === other
        override fun hashCode(): Int = System.identityHashCode(this)
        val required: Int get() = params.indexOfLast { !it.optional && !it.rest } + 1
        val hasRest: Boolean get() = params.lastOrNull()?.rest == true
    }

    /** A class used as a value: `new` makes its instances; its static members are read on it. */
    class ClassRef(val cls: ClassInfo) : Ty() {
        override fun equals(other: kotlin.Any?): Boolean = other is ClassRef && other.cls === cls
        override fun hashCode(): Int = System.identityHashCode(cls)
    }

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
        NoCtx -> "any"
        is Arr -> (if (elem is Union || elem is Fn) "(" + elem.describe() + ")" else elem.describe()) + "[]"
        is Tuple -> elems.joinToString(", ", "[", "]") { it.describe() }
        is Prom -> "Promise<" + elem.describe() + ">"
        is Obj -> info.describe()
        is Fn -> "(" + params.joinToString(", ") { (if (it.rest) "..." else "") + it.name + (if (it.optional) "?" else "") + ": " + it.ty.describe() } + ") => " + ret.describe()
        is ClassRef -> "typeof " + cls.name
    }

    /** The name the variables panel shows for a variable of this type. */
    fun display(): String = when (val w = widen()) {
        is Obj -> w.info.name ?: "object"
        is Fn -> "function"
        is ClassRef -> "class"
        is Arr -> w.describe()
        is Prom -> w.describe()
        else -> w.describe()
    }

    /** What `const o = { a: 1 }` gives `o`: a fresh object literal loses its literal member types; a number stays `1` for a const. */
    fun widenObjects(): Ty = when (this) {
        is Obj -> if (fresh) Obj(info.widenedCopy()) else this
        is Arr -> if (elem is Obj && elem.fresh) Arr(elem.widenObjects()) else this
        else -> this
    }

    /** `5` becomes `number`, `"a"` becomes `string`: what `let x = 5` gives `x`. */
    fun widen(): Ty = when (this) {
        is NumLit -> Num
        is StrLit -> Str
        is BoolLit -> Bool
        is Union -> union(members.map { it.widen() })
        is Obj -> if (fresh) Obj(info.widenedCopy()) else this
        is Arr -> if (elem is Obj && elem.fresh) Arr(elem.widen()) else this
        is Prom -> Prom(elem.widen())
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

        fun keyword(name: String): Ty = when (name) {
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

        private val visiting = ThreadLocal.withInitial { HashSet<Pair<ObjInfo, ObjInfo>>() }

        /** Can a value of type [from] be stored where [to] is wanted (strict null checks on)? */
        fun assignable(from: Ty, to: Ty): Boolean {
            if (from == to) return true
            if (to == Any || to == Unknown) return true
            if (from == Any || from == Never || from == NoCtx || to == NoCtx) return true
            if (from is Union) return from.members.all { assignable(it, to) }
            if (to is Union) return to.members.any { assignable(from, it) }
            return when (from) {
                is NumLit -> to == Num
                is StrLit -> to == Str
                is BoolLit -> to == Bool
                Undef -> to == Void
                is Err -> to is Err || (to is Obj && to.info.props.isEmpty() && to.info.index == null)
                is Prom -> when (to) {
                    is Prom -> assignable(from.elem, to.elem)
                    is Obj -> to.info.props.isEmpty() && to.info.index == null
                    else -> false
                }
                is Arr -> when (to) {
                    is Arr -> assignable(from.elem, to.elem)
                    is Obj -> to.info.props.isEmpty() && to.info.index == null
                    else -> false
                }
                is Tuple -> when (to) {
                    is Arr -> from.elems.all { assignable(it, to.elem) }
                    is Tuple -> from.elems.size == to.elems.size && from.elems.indices.all { assignable(from.elems[it], to.elems[it]) }
                    is Obj -> to.info.props.isEmpty() && to.info.index == null
                    else -> false
                }
                is Obj -> when (to) {
                    is Obj -> objectAssignable(from, to)
                    else -> false
                }
                is Fn -> when (to) {
                    is Fn -> fnAssignable(from, to)
                    is Obj -> to.info.props.isEmpty() && to.info.index == null
                    else -> false
                }
                is ClassRef -> when (to) {
                    is ClassRef -> from.cls.isSubclassOf(to.cls)
                    is Fn -> true
                    is Obj -> to.info.props.isEmpty() && to.info.index == null
                    else -> false
                }
                Num, Str, Bool -> to is Obj && to.info.props.isEmpty() && to.info.index == null
                else -> false
            }
        }

        private fun objectAssignable(from: Obj, to: Obj): Boolean {
            if (from.info === to.info) return true
            val key = from.info to to.info
            val seen = visiting.get()
            if (!seen.add(key)) return true
            try {
                for ((name, want) in to.info.allProps()) {
                    val have = from.info.find(name)
                    if (have == null) {
                        val index = from.info.index
                        if (want.optional) continue
                        if (index != null && assignable(index, want.ty)) continue
                        return false
                    }
                    if (have.optional && !want.optional) return false
                    if (have.access != "public" || want.access != "public") {
                        if (have.owner !== want.owner) return false
                    }
                    if (!assignable(have.ty, if (want.optional) union(listOf(want.ty, Undef)) else want.ty)) return false
                }
                val wantIndex = to.info.index
                if (wantIndex != null) {
                    for ((_, have) in from.info.allProps()) if (!assignable(have.ty, wantIndex)) return false
                }
                return true
            } finally {
                seen.remove(key)
            }
        }

        /** Function types: the source may take fewer parameters; parameters match in either direction (the compiler is that loose for methods). */
        private fun fnAssignable(from: Fn, to: Fn): Boolean {
            if (from.required > to.params.size && !to.hasRest) return false
            for ((i, p) in from.params.withIndex()) {
                val q = to.params.getOrNull(i) ?: break
                if (p.rest || q.rest) continue
                if (!assignable(p.ty, q.ty) && !assignable(q.ty, p.ty)) return false
            }
            if (to.ret == Void) return true
            return assignable(from.ret, to.ret)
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
                is Arr, is Tuple, is Obj, is Fn, is ClassRef, is Prom, is Err -> !(b.isNumberLike || b.isStringLike || b.isBooleanLike)
                else -> a == b
            }
        }
    }
}

/** One member of an object type. */
internal class Prop(
    val name: String,
    var ty: Ty,
    val optional: Boolean = false,
    val readonly: Boolean = false,
    val access: String = "public",
    /** The class that declares it, for `private` and `protected`. */
    val owner: ClassInfo? = null,
    val isMethod: Boolean = false,
)

internal class FnParam(val name: String, val ty: Ty, val optional: Boolean = false, val rest: Boolean = false)

/** The members of an object type. Shared by every [Ty.Obj] that names the same interface or class, so recursive types work. */
internal class ObjInfo(val name: String?) {
    val props = LinkedHashMap<String, Prop>()
    var index: Ty? = null
    var parents: List<ObjInfo> = emptyList()

    /** True while the members are being worked out: a use inside them sees `any`. */
    var resolving = false

    /** The class this describes the instances of. */
    var cls: ClassInfo? = null

    fun find(name: String): Prop? = props[name] ?: parents.firstNotNullOfOrNull { it.find(name) }

    fun allProps(): Map<String, Prop> {
        if (parents.isEmpty()) return props
        val all = LinkedHashMap<String, Prop>()
        for (p in parents) all.putAll(p.allProps())
        all.putAll(props)
        return all
    }

    fun describe(): String {
        if (name != null) return name
        val all = allProps()
        if (all.isEmpty() && index == null) return "{}"
        val parts = ArrayList<String>()
        for ((n, p) in all) parts.add((if (p.readonly) "readonly " else "") + n + (if (p.optional) "?" else "") + ": " + p.ty.describe() + ";")
        index?.let { parts.add("[key: string]: ${it.describe()};") }
        return "{ " + parts.joinToString(" ") + " }"
    }

    fun widenedCopy(): ObjInfo {
        val copy = ObjInfo(name)
        for ((n, p) in props) copy.props[n] = Prop(n, p.ty.widen(), p.optional, p.readonly, p.access, p.owner, p.isMethod)
        copy.index = index
        copy.parents = parents
        return copy
    }
}

/** A class of the program as the checker knows it. */
internal class ClassInfo(val name: String, val decl: com.javavisual.interp.ts.ast.ClassDecl) {
    val instance = ObjInfo(name)
    val statics = ObjInfo(null)
    var ctorParams: List<FnParam> = emptyList()
    var parent: ClassInfo? = null

    fun isSubclassOf(other: ClassInfo): Boolean {
        var c: ClassInfo? = this
        while (c != null) {
            if (c === other) return true
            c = c.parent
        }
        return false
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

    /** A function declaration: it has its value from the start of its scope. */
    var isFunction = false

    /** A class declaration. */
    var isClass = false

    /** A parameter of a function. */
    var isParam = false

    /** The unannotated variable of a `catch`: `unknown`, and nothing in the handler narrows it. */
    var catchUnknown = false

    /** Declared in the top scope of the script: functions see it without capturing it. */
    var moduleLevel = false

    /** The function this variable belongs to; null for the script. */
    var owner: com.javavisual.interp.ts.ast.Func? = null

    val isConst: Boolean get() = kind == VarKind.CONST
    val line: Int get() = declSpan.startLine
}
