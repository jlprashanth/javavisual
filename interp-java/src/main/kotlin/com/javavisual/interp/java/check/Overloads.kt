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
        arg == param -> true
        arg == JType.NULL -> param == JType.OBJECT || param == JType.STRING || param.isBox
        param == JType.OBJECT -> arg == JType.STRING || arg.isBox || (loose && arg.boxed != null)
        Types.widens(arg, param) -> true
        // Boxing (`int` into an `Integer` parameter) and unboxing, with a widening after the unboxing.
        loose && param.isBox -> arg == param.unboxed
        loose && arg.isBox -> arg.unboxed == param || Types.widens(arg.unboxed!!, param)
        else -> false
    }

    private fun moreSpecific(a: Overloadable, b: Overloadable): Boolean =
        a.params.indices.all { fits(a.params[it], b.params[it], loose = false) }
}
