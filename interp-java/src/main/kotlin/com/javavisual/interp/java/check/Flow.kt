package com.javavisual.interp.java.check

/**
 * What is known about local variables at one point of the program, for definite assignment.
 *
 * [assigned]: variables that have a value on every path that reaches this point.
 * [maybe]: variables that have a value on at least one path (a `final` in here cannot be assigned again).
 * [dead]: no path reaches this point, for example right after `break`.
 */
internal class FlowState(
    val assigned: MutableSet<VarSymbol> = HashSet(),
    val maybe: MutableSet<VarSymbol> = HashSet(),
    var dead: Boolean = false,
) {
    fun copy(): FlowState = FlowState(HashSet(assigned), HashSet(maybe), dead)

    fun has(symbol: VarSymbol): Boolean = dead || symbol in assigned

    fun assign(symbol: VarSymbol) {
        assigned.add(symbol)
        maybe.add(symbol)
    }

    companion object {
        fun dead(): FlowState = FlowState(dead = true)

        /** The state where two paths meet. A dead path adds nothing. */
        fun join(a: FlowState, b: FlowState): FlowState = when {
            a.dead && b.dead -> dead()
            a.dead -> b.copy()
            b.dead -> a.copy()
            else -> FlowState(
                assigned = a.assigned.filterTo(HashSet()) { it in b.assigned },
                maybe = HashSet(a.maybe).apply { addAll(b.maybe) },
            )
        }
    }
}
