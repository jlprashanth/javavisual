package com.javavisual.interp.java.check

import com.javavisual.interp.java.ast.Expr
import com.javavisual.interp.java.ast.MethodDecl
import com.javavisual.interp.java.ast.Stmt
import com.javavisual.interp.java.eval.RValue
import com.javavisual.trace.Diagnostic
import com.javavisual.trace.Span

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

/** Can the code reach this point? [RECOVERY] is reachable again after an error was reported, so one slip says nothing more. */
private enum class Live {
    DEAD, RECOVERY, ALIVE;

    infix fun or(other: Live): Live = if (ordinal >= other.ordinal) this else other

    fun and(condition: Boolean): Live = if (condition) this else DEAD

    companion object {
        fun from(condition: Boolean): Live = if (condition) ALIVE else DEAD
    }
}

/**
 * Which statements can run, as javac decides it (JLS 14.22): finds a statement that can never
 * run (E007) and a method with a result that can end without one (E006).
 *
 * A condition counts as `true` or `false` only when it is a constant (the checker has set
 * `constant`); `if` is never judged by its condition. The update part of a `for` is not a
 * statement of its own, so a `return` as the last statement of a loop body is fine.
 */
internal class Reachability(private val errors: MutableList<Diagnostic>) {
    /** A statement `break` or `continue` can leave or restart. */
    private class Target(val isLoop: Boolean, val label: String?) {
        var broken = false
        var continued = false
    }

    private val targets = ArrayList<Target>()
    private var alive = Live.ALIVE

    fun method(method: MethodDecl) {
        alive = Live.ALIVE
        targets.clear()
        statement(method.body)
        if (alive == Live.ALIVE && method.returns != JType.VOID && method.returns != JType.ERROR) {
            val close = method.body.span
            errors.add(Messages.missingReturn(Span(close.endLine, maxOf(close.endCol - 1, 1), close.endLine, close.endCol), method.returns.display))
        }
    }

    /** A statement of a block or a body: one that cannot be reached is reported, and the code after it is read as reachable. */
    private fun scan(s: Stmt) {
        if (alive == Live.DEAD) {
            errors.add(Messages.neverRuns(s.span))
            if (s !is Stmt.Empty) alive = Live.RECOVERY
        }
        statement(s)
    }

    private fun statement(s: Stmt) {
        when (s) {
            is Stmt.Block -> s.statements.forEach { scan(it) }
            is Stmt.LocalVar, is Stmt.ExprStmt, is Stmt.Empty, is Stmt.CtorCall -> {}
            is Stmt.If -> {
                scan(s.thenBranch)
                val afterThen = alive
                if (s.elseBranch == null) {
                    alive = Live.ALIVE
                } else {
                    alive = Live.ALIVE
                    scan(s.elseBranch)
                    alive = alive or afterThen
                }
            }
            is Stmt.While -> loop(null, s.condition, s.body, label = null, bodyFirst = true)
            is Stmt.DoWhile -> loop(null, s.condition, s.body, label = null, bodyFirst = false)
            is Stmt.For -> loop(s.init, s.condition, s.body, label = null, bodyFirst = true, hasCondition = s.condition != null)
            // Nothing says how many elements there are, so the body may run and may not.
            is Stmt.ForEach -> loop(null, null, s.body, label = null, bodyFirst = true)
            is Stmt.Labeled -> labeled(s)
            is Stmt.Switch -> switch(s)
            is Stmt.Break -> {
                val target = if (s.label == null) targets.lastOrNull() else targets.lastOrNull { it.label == s.label }
                target?.broken = true
                alive = Live.DEAD
            }
            is Stmt.Continue -> {
                val target = if (s.label == null) targets.lastOrNull { it.isLoop } else targets.lastOrNull { it.label == s.label }
                target?.continued = true
                alive = Live.DEAD
            }
            is Stmt.Return -> alive = Live.DEAD
            is Stmt.Throw -> alive = Live.DEAD
            is Stmt.Try -> tryStatement(s)
        }
    }

    /**
     * JLS 14.22: a `try` can complete normally when its body or any `catch` can, and its `finally`, if it has one, can. A `catch`
     * is reachable as soon as the `try` is (the checker has already refused one that is not).
     */
    private fun tryStatement(s: Stmt.Try) {
        scan(s.block)
        var end = alive
        for (c in s.catches) {
            alive = Live.ALIVE
            scan(c.body)
            end = end or alive
        }
        val finallyBlock = s.finallyBlock
        if (finallyBlock != null) {
            alive = Live.ALIVE
            scan(finallyBlock)
            alive = if (alive == Live.DEAD) Live.DEAD else end
        } else {
            alive = end
        }
    }

    private fun labeled(s: Stmt.Labeled) {
        when (val body = s.body) {
            is Stmt.While -> loop(null, body.condition, body.body, s.label, bodyFirst = true)
            is Stmt.DoWhile -> loop(null, body.condition, body.body, s.label, bodyFirst = false)
            is Stmt.For -> loop(body.init, body.condition, body.body, s.label, bodyFirst = true, hasCondition = body.condition != null)
            is Stmt.ForEach -> loop(null, null, body.body, s.label, bodyFirst = true)
            else -> scan(body)
        }
    }

    /**
     * `while`, `do-while` and `for`. [bodyFirst] is false for `do-while`, whose body runs before
     * its condition is looked at.
     */
    private fun loop(init: List<Stmt>?, condition: Expr?, body: Stmt, label: String?, bodyFirst: Boolean, hasCondition: Boolean = true) {
        val constant = (condition?.constant as? RValue.BoolV)?.v
        val isTrue = !hasCondition || constant == true
        val isFalse = hasCondition && constant == false
        init?.forEach { scan(it) }
        val target = Target(isLoop = true, label = label)
        targets.add(target)
        if (bodyFirst) {
            alive = Live.from(!isFalse)
            scan(body)
            // Whether the loop goes round again does not matter here: only where it can end.
            targets.removeAt(targets.lastIndex)
            alive = Live.from(target.broken) or Live.from(!isTrue)
        } else {
            alive = Live.ALIVE
            scan(body)
            targets.removeAt(targets.lastIndex)
            alive = (alive or Live.from(target.continued)).and(!isTrue) or Live.from(target.broken)
        }
    }

    private fun switch(s: Stmt.Switch) {
        val target = Target(isLoop = false, label = null)
        targets.add(target)
        var hasDefault = false
        for (group in s.groups) {
            if (group.labels.any { it.value == null }) hasDefault = true
            alive = Live.ALIVE
            group.body.forEach { scan(it) }
        }
        targets.removeAt(targets.lastIndex)
        // Without `default` no case may match, and the code after the switch runs.
        if (!hasDefault) alive = Live.ALIVE
        alive = alive or Live.from(target.broken)
    }
}
