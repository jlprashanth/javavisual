package com.javavisual.interp.java.eval

import com.javavisual.trace.HeapId
import com.javavisual.trace.Span

/** Control flow that leaves several levels of the evaluator at once. Carries no stack trace. */
internal abstract class Signal : RuntimeException() {
    override fun fillInStackTrace(): Throwable = this
}

/** A `break` on its way to the switch (or, later, the loop) it leaves. */
internal class BreakSignal(val label: String?) : Signal()

/** A Java exception on its way up. Its `Throw` step has already been emitted. */
internal class JavaThrow(
    val typeName: String,
    val detail: String?,
    val error: HeapId,
    /** Where it was thrown. */
    val span: Span,
) : Signal()

/** Integer `/` or `%` by zero, raised by [Arith] before anyone knows where in the source it happened. */
internal object DivideByZero : Signal()
