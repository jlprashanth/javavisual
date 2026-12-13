package com.javavisual.interp.ts.eval

import com.javavisual.trace.HeapId
import com.javavisual.trace.LimitKind
import com.javavisual.trace.Span
import com.javavisual.trace.Value

/**
 * A value as the evaluator holds it. JavaScript's own primitive types, in Kotlin's: a number is always a double.
 * Converted to a trace [Value] only when a step needs a snapshot.
 */
internal sealed class RV {
    class Num(val v: Double) : RV()
    class Str(val s: String) : RV()
    class Bool(val b: Boolean) : RV()
    data object Null : RV()
    data object Undef : RV()

    /** The dead zone: a `let` or `const` whose declaration has not run. Never a value a program can hold. */
    data object Unset : RV()

    /** An object made by `new Error(...)`: lives on the heap. */
    class Err(val id: HeapId, val name: String, val message: String) : RV()

    companion object {
        val TRUE = Bool(true)
        val FALSE = Bool(false)
        fun of(b: Boolean) = if (b) TRUE else FALSE
        fun of(d: Double) = Num(d)
        fun of(i: Int) = Num(i.toDouble())
    }
}

/** What the program throws and the evaluator catches: `break`, `continue` and errors travel as exceptions without stack traces. */
internal abstract class Signal : RuntimeException(null, null, false, false)

internal class BreakSignal(val label: String?) : Signal()

internal class ContinueSignal(val label: String?) : Signal()

/** A JavaScript error thrown by the program (or by the library on its behalf). */
internal class JsThrow(val typeName: String, val detail: String, val error: HeapId, val span: Span) : Signal()

/** The run reached a limit; the step that reached it is the last one. */
internal class LimitSignal(val kind: LimitKind) : Signal()
