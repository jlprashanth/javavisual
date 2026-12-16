package com.javavisual.interp.java.check

/** Anything a call can pick between: a library method or a method of the program. */
internal interface Overloadable {
    val params: List<JType>
}

/**
 * Picks the method a call runs, at compile time, from the types of the arguments (rule 7.15).
 * Phase 1 allows identity and widening only; phase 2 also allows boxing and unboxing.
 * Among the methods that fit, the most specific one wins. Built in M11 for the library,
 * used for the methods of the program since M24.
 */
internal object Overloads {
    fun <T : Overloadable> resolve(candidates: List<T>, args: List<JType>): T? {
        val sameCount = candidates.filter { it.params.size == args.size }
        for (loose in listOf(false, true)) {
            val fitting = sameCount.filter { m -> m.params.indices.all { fits(args[it], m.params[it], loose) } }
            if (fitting.isEmpty()) continue
            return fitting.firstOrNull { m -> fitting.all { other -> other === m || moreSpecific(m, other) } } ?: fitting.first()
        }
        return null
    }

    /** Can a value of type [arg] go where [param] is expected? */
    fun fits(arg: JType, param: JType, loose: Boolean): Boolean = when {
        arg == JType.ERROR || param == JType.ERROR -> true
        // A lambda or a method reference goes where an interface with one method is wanted, whose method takes as many values.
        arg is JType.PolyFn -> Functional.accepts(param, arg.arities)
        arg == param -> true
        arg == JType.NULL -> param == JType.OBJECT || param == JType.CHAR_SEQUENCE || param == JType.STRING || param == JType.STRING_BUILDER || param.isBox || param is JType.Arr || param is JType.Obj || param is JType.Coll
        // `Object[]` takes any array of objects, as in `Arrays.toString(Object[])`: not an array of a primitive type.
        param is JType.Arr && arg is JType.Arr && param.element == JType.OBJECT ->
            arg.element == JType.STRING || arg.element == JType.STRING_BUILDER || arg.element.isBox || arg.element is JType.Arr || arg.element == JType.OBJECT || arg.element is JType.Obj || arg.element is JType.Coll
        param == JType.OBJECT -> arg == JType.STRING || arg == JType.STRING_BUILDER || arg.isBox || arg is JType.Arr || arg is JType.Obj || arg is JType.Coll || (loose && (arg.isNumeric || arg == JType.BOOLEAN))
        // A collection goes where a collection of the same kind (or one it is a kind of) with the same arguments is wanted (J9a).
        param is JType.Coll -> (arg is JType.Coll && Colls.assignable(arg, param)) || (arg is JType.Obj && Types.implementsJdk(arg, param))
        // An object goes where its own class (or, from J8b, a parent) is wanted.
        param is JType.Obj -> arg is JType.Obj && arg.info.isSubclassOf(param.info)
        param == JType.CHAR_SEQUENCE -> arg == JType.STRING || arg == JType.STRING_BUILDER
        Types.widens(arg, param) -> true
        // Boxing (`int` into an `Integer` parameter) and unboxing, with a widening after the unboxing.
        loose && param.isBox -> arg == param.unboxed
        loose && arg.isBox -> arg.unboxed == param || Types.widens(arg.unboxed!!, param)
        else -> false
    }

    private fun moreSpecific(a: Overloadable, b: Overloadable): Boolean =
        a.params.indices.all { fits(a.params[it], b.params[it], loose = false) }
}
