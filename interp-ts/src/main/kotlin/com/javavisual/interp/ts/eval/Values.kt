package com.javavisual.interp.ts.eval

import com.javavisual.interp.ts.ast.ClassDecl
import com.javavisual.interp.ts.ast.Func
import com.javavisual.interp.ts.check.Sym
import com.javavisual.trace.HeapId
import com.javavisual.trace.LimitKind
import com.javavisual.trace.PromiseState
import com.javavisual.trace.Span
import com.javavisual.trace.Value
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf

/**
 * A value as the evaluator holds it. JavaScript's own primitive types, in Kotlin's: a number is always a double.
 * Converted to a trace [Value] only when a step needs a snapshot. Objects, arrays and functions are [Ref]s: they live on the heap
 * and are compared by identity.
 */
internal sealed class RV {
    class Num(val v: Double) : RV()
    class Str(val s: String) : RV()
    class Bool(val b: Boolean) : RV()
    data object Null : RV()
    data object Undef : RV()

    /** The dead zone: a `let` or `const` whose declaration has not run. Never a value a program can hold. */
    data object Unset : RV()

    /** What an optional chain (`a?.b.c`) gives while it is cut short; the chain's end turns it into `undefined`. */
    data object Short : RV()

    /** A value that lives on the heap. */
    sealed class Ref(val id: HeapId) : RV()

    /** An object made by `new Error(...)`: lives on the heap. */
    class Err(id: HeapId, val name: String, val message: String) : Ref(id)

    /** An array. [items] and [shown] always have the same size; [shown] is what the trace holds. */
    class Arr(id: HeapId) : Ref(id) {
        var items: PersistentList<RV> = persistentListOf()
        var shown: PersistentList<Value> = persistentListOf()
    }

    /** A plain object or an instance of a class of the program. */
    class Rec(id: HeapId, val cls: ClassRt?) : Ref(id) {
        val props = LinkedHashMap<String, RV>()
        val typeName: String get() = cls?.name ?: "Object"

        /** The keys in the order JavaScript lists them: whole-number keys first, ascending, then the others as they were added. */
        fun keys(): List<String> {
            var numeric: ArrayList<String>? = null
            for (k in props.keys) if (isIndexKey(k)) (numeric ?: ArrayList<String>().also { numeric = it }).add(k)
            val n = numeric ?: return props.keys.toList()
            n.sortBy { it.toLong() }
            val out = ArrayList<String>(props.size)
            out.addAll(n)
            for (k in props.keys) if (!isIndexKey(k)) out.add(k)
            return out
        }
    }

    /** A function value: a closure over the variables it uses. */
    class Fn(id: HeapId, val callable: Callable, val name: String, val text: String) : Ref(id)

    /** A class used as a value: `new` makes its instances; its static members live on it. */
    class Cls(id: HeapId, val rt: ClassRt) : Ref(id)

    /** A function the library makes: the `resolve` and `reject` a Promise's executor gets. */
    class Native(id: HeapId, val name: String, val call: (List<RV>) -> RV) : Ref(id)

    /** What `setTimeout` gives back. */
    class Timer(id: HeapId, val timerId: Int) : Ref(id) {
        var done = false
    }

    /** A Promise: pending until it is settled once. [handled] is set when anything has been attached to wait for it. */
    class Prom(id: HeapId) : Ref(id) {
        var state = PromiseState.PENDING
        var result: RV = Undef
        val reactions = ArrayList<Reaction>()
        var handled = false

        /** Its resolving functions have been used: it is settled, or locked in to follow another promise. */
        var locked = false
    }

    companion object {
        val TRUE = Bool(true)
        val FALSE = Bool(false)
        fun of(b: Boolean) = if (b) TRUE else FALSE
        fun of(d: Double) = Num(d)
        fun of(i: Int) = Num(i.toDouble())

        fun isIndexKey(k: String): Boolean {
            if (k.isEmpty() || k.length > 10) return false
            if (k.length > 1 && k[0] == '0') return false
            for (c in k) if (c !in '0'..'9') return false
            return k.toLong() < 4294967295L
        }
    }
}

/** A variable's value, in a box of its own so that a closure can share it. */
internal class Cell(val sym: Sym, var value: RV) {
    /** Where the variable is shown: the frame and scope of the trace and the position in it; [scopeId] is -1 once the scope is gone. */
    var frameId = -1
    var scopeId = -1
    var pos = -1

    /** The closures that hold this cell, so that their snapshot follows its value. */
    var captors: ArrayList<RV.Fn>? = null
}

/** Code with the variables it closes over: a function, an arrow, a method or a constructor. */
internal class Callable(
    val func: Func,
    val captured: Map<Sym, Cell>,
    val home: ClassRt?,
    /** `this` of an arrow function: the one of the code that made it. */
    val thisVal: RV?,
)

/** A class of the program at run time. */
internal class ClassRt(val decl: ClassDecl, val name: String, val parent: ClassRt?) {
    var self: RV.Cls? = null
    val methods = LinkedHashMap<String, Callable>()
    val staticMethods = LinkedHashMap<String, Callable>()
    val staticValues = LinkedHashMap<String, RV>()
    var ctor: Callable? = null

    /** The source text of the class, for `String(C)`. */
    var text: String = ""

    /** What the declaring code could see, for the initializers of the fields. */
    var env: Map<Sym, Cell> = emptyMap()

    /** The values of the methods that were read as values, so that a method is one function every time. */
    val methodValues = HashMap<String, RV.Fn>()

    fun findMethod(name: String): Pair<ClassRt, Callable>? {
        var c: ClassRt? = this
        while (c != null) {
            c.methods[name]?.let { return c to it }
            c = c.parent
        }
        return null
    }

    fun findStatic(name: String): Pair<ClassRt, Callable>? {
        var c: ClassRt? = this
        while (c != null) {
            c.staticMethods[name]?.let { return c to it }
            c = c.parent
        }
        return null
    }

    fun findStaticValueOwner(name: String): ClassRt? {
        var c: ClassRt? = this
        while (c != null) {
            if (name in c.staticValues) return c
            c = c.parent
        }
        return null
    }

    fun chain(): List<ClassRt> {
        val out = ArrayList<ClassRt>()
        var c: ClassRt? = this
        while (c != null) {
            out.add(c)
            c = c.parent
        }
        out.reverse()
        return out
    }
}

/** What the program throws and the evaluator catches: `break`, `continue` and errors travel as exceptions without stack traces. */
internal abstract class Signal : RuntimeException(null, null, false, false)

internal class BreakSignal(val label: String?) : Signal()

internal class ContinueSignal(val label: String?) : Signal()

/** A `return` on its way to the call that made the frame. */
internal class ReturnSignal(val value: RV) : Signal()

/** A JavaScript error thrown by the program (or by the library on its behalf). [at] is where the frame being left was executing. */
internal open class JsThrow(val typeName: String, val detail: String, val error: HeapId, val span: Span) : Signal() {
    var at: Span = span

    /** The error as a value: what a `catch` binds, or a rejected promise holds. */
    val value: RV.Err get() = RV.Err(error, typeName, detail)
}

/** A rejected promise nobody waited for: Node ends the program with its error. */
internal class UnhandledRejection(val promise: RV.Prom, typeName: String, detail: String, error: HeapId, span: Span) : JsThrow(typeName, detail, error, span)

/** The program uses something the interpreter does not model, found while it ran. */
internal class UnsupportedAtRun(val feature: String, val span: Span) : Signal()

/** The run reached a limit; the step that reached it is the last one. */
internal class LimitSignal(val kind: LimitKind) : Signal()


/**
 * Something waiting for a promise: its [onFulfilled] and [onRejected] handlers (null means "pass it on"), and the promise
 * [derived] that `then` gave back. An `await` is a reaction whose handlers resume the paused function.
 */
internal class Reaction(
    val kind: ReactionKind,
    val onFulfilled: Handler?,
    val onRejected: Handler?,
    val derived: RV.Prom?,
    /** The name shown for the job in the queue: the callback's, or the function that awaits. */
    val label: String,
    val line: Int,
    val resumesFrame: Int?,
)

internal enum class ReactionKind { THEN, CATCH, FINALLY, AWAIT, NATIVE }

/** What runs when a reaction fires: a function of the program, or code of the library. A library handler may throw [JsThrow]. */
internal sealed class Handler {
    class User(val fn: RV) : Handler()
    class Lib(val run: (RV) -> RV) : Handler()
}
