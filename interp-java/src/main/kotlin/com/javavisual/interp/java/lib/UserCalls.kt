package com.javavisual.interp.java.lib

import com.javavisual.interp.java.eval.RValue

/**
 * What the library asks the program's own classes (J9b): a table asks a key for its `hashCode` and `equals`, a sort or a tree
 * asks for `compareTo` or a `Comparator`'s `compare`. Each is a call of the learner's method, with `Call` and `Return` steps of
 * its own, made at the point and in the order the JDK makes it (the evaluator's side, `ExprEval`).
 */
internal interface UserCalls {
    /** The learner's `hashCode()` of [v], or null when its class (and its parents) write none. */
    fun hashCode(v: RValue.ObjV): Int?

    /** The learner's `a.equals(b)`, or null when the class writes no `equals(Object)`. */
    fun equals(a: RValue.ObjV, b: RValue): Boolean?

    /** The learner's `a.compareTo(b)`, or null when the class does not implement `Comparable`. */
    fun compareTo(a: RValue.ObjV, b: RValue): Int?

    /** The learner's `comparator.compare(a, b)`: [comparator] is an object of the program, or a lambda or other function value. */
    fun compare(comparator: RValue, a: RValue, b: RValue): Int

    /**
     * Calls the one method of a functional interface on [fn] (J11a): a lambda or method reference runs in its frame; an object of the
     * program (a class that implements the interface, or an anonymous one) runs its method called [method]. Gives `null` for a `void` method.
     */
    fun call(fn: RValue, method: String, args: List<RValue>): RValue?
}

/** The [UserCalls] of the run that is going on, set by the evaluator for the length of the run. */
internal object Users {
    private val hook = ThreadLocal<UserCalls?>()

    val current: UserCalls? get() = hook.get()

    fun <T> with(calls: UserCalls, block: () -> T): T {
        val before = hook.get()
        hook.set(calls)
        try {
            return block()
        } finally {
            hook.set(before)
        }
    }
}

/** The order of values the JDK gives without a `Comparator` (`Comparable`): what a `TreeMap`, a sort and a `PriorityQueue` use. */
internal object Natural {
    fun compare(a: RValue, b: RValue): Int {
        if (a === RValue.NullV || b === RValue.NullV) throw LibError("NullPointerException", null)
        return when {
            a is RValue.StrV && b is RValue.StrV -> a.text.compareTo(b.text)
            a is RValue.BoxV && b is RValue.BoxV && a.jtype == b.jtype -> when (val x = a.prim) {
                is RValue.IntV -> x.v.compareTo((b.prim as RValue.IntV).v)
                is RValue.LongV -> x.v.compareTo((b.prim as RValue.LongV).v)
                is RValue.DoubleV -> java.lang.Double.compare(x.v, (b.prim as RValue.DoubleV).v)
                is RValue.CharV -> x.v.code - (b.prim as RValue.CharV).v.code
                is RValue.BoolV -> x.v.compareTo((b.prim as RValue.BoolV).v)
                else -> 0
            }
            a is RValue.ObjV -> Users.current?.compareTo(a, b) ?: throw notComparable(a)
            else -> throw notComparable(a)
        }
    }

    /** The JDK's `ClassCastException` for a value that has no natural order. */
    fun notComparable(v: RValue): LibError {
        val name = if (v is RValue.ObjV) v.cls.name else v.jtype.display
        return LibError(
            "ClassCastException",
            "class $name cannot be cast to class java.lang.Comparable ($name is in unnamed module of loader 'app'; java.lang.Comparable is in module java.base of loader 'bootstrap')",
        )
    }

    /** Compares by [comparator] (an object of the program) or, with none, by the natural order. */
    fun by(comparator: RValue?): (RValue, RValue) -> Int =
        if (comparator is RValue.ObjV || comparator is RValue.FuncV) { a, b -> Users.current!!.compare(comparator, a, b) } else ::compare
}
