package com.javavisual.interp.java.eval

import com.javavisual.trace.HeapId
import com.javavisual.trace.LimitKind
import com.javavisual.trace.Span

/** Control flow that leaves several levels of the evaluator at once. Carries no stack trace. */
internal abstract class Signal : RuntimeException() {
    override fun fillInStackTrace(): Throwable = this
}

/** A `break` on its way to the switch or loop it leaves. Its `Jump` step has already been emitted. */
internal class BreakSignal(val label: String?) : Signal()

/** A `continue` on its way to the loop whose next round it starts. */
internal class ContinueSignal(val label: String?) : Signal()

/** A `return` on its way to the end of its method. Its `Return` step has already been emitted. [value] is null for `return;`. */
internal class ReturnSignal(val value: RValue?) : Signal()

/** A limit of the run was reached (rule 4.8). The step that reached it is the last one of the trace. */
internal class LimitSignal(val kind: LimitKind) : Signal()

/** A Java exception on its way up. Its `Throw` step has already been emitted. */
internal class JavaThrow(
    /** The exception object, on the heap since it was made. */
    val obj: RValue.ObjV,
    /** Its message, or null for an exception made with none. */
    val detail: String?,
    /** Where the frame it is leaving was executing: where it was thrown, then each call it passes. */
    var span: Span,
) : Signal() {
    val typeName: String get() = obj.cls.name
    val error: HeapId get() = obj.heapId!!
}

/** Integer `/` or `%` by zero, raised by [Arith] before anyone knows where in the source it happened. */
internal object DivideByZero : Signal()
