package com.javavisual.interp.java.check

import com.javavisual.interp.java.lib.LibMethod

/**
 * Picks the method a call runs, at compile time, from the types of the arguments (rule 7.15).
 * Phase 1 allows identity and widening only; phase 2 also allows boxing and unboxing.
 * Among the methods that fit, the most specific one wins.
 */
internal object Overloads {
    fun resolve(candidates: List<LibMethod>, args: List<JType>): LibMethod? {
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
        loose && arg.isBox -> arg.unboxed == param || Types.widens(arg.unboxed!!, param)
        else -> false
    }

    private fun moreSpecific(a: LibMethod, b: LibMethod): Boolean =
        a.params.indices.all { fits(a.params[it], b.params[it], loose = false) }
}
