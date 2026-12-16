package com.javavisual.interp.java.eval

import com.javavisual.interp.java.check.JType
import com.javavisual.trace.HeapId
import com.javavisual.trace.Span

/** One stage between the source and the end of a stream (J11b): what it is called, the method of the function it was given ([method]: `test`, `apply` ...), that function and its number (`limit(3)`), and where it was written. */
internal class StageSpec(val name: String, val method: String, val fn: RValue?, val n: Long, val span: Span) {
    /** True when the values this stage receives are `int`s (it was written on an `IntStream`). */
    var onInts = false
}

/** What a source tells the JDK about its values: `count()` can skip the stages of a sized stream, and `sorted`/`distinct` do nothing on values already in order. */
internal class SourceFlags(val sized: Boolean, val sorted: Boolean, val distinct: Boolean)

/**
 * A `Stream` or `IntStream` (J11b). It holds what the JDK's own pipeline holds before a terminal operation runs: the source and the
 * stages written so far, and nothing has been done. Every stage call makes a new one (the old one is then "linked": using it again is
 * an `IllegalStateException`). [values] is read when a terminal operation runs, as the JDK does. [shown] is what the heap's card
 * lists as the source until then.
 */
internal class PipeV(
    val isInt: Boolean,
    val values: () -> List<RValue>,
    val shown: List<RValue>,
    val stages: List<StageSpec>,
    /** What is known of the values after every stage written so far (`count()` reads it). */
    val flags: SourceFlags,
    /** What the source itself says: where the stages start from. */
    val sourceFlags: SourceFlags,
    /** The type of the values it sends: `Integer`, `String`, a class of the program ... (`int` for an `IntStream`). */
    val element: JType,
) : RValue() {
    var heapId: HeapId? = null

    /** True once a stage was added or a terminal operation ran on it. */
    var linked = false

    /** True when a terminal operation has run. */
    var done = false

    /** The names shown on the card: the stages, and the terminal operation once it runs. */
    var terminal: String? = null

    /** The source as the last terminal operation read it, for the card. */
    var seen: List<RValue>? = null

    override val jtype: JType get() = JType.Coll(if (isInt) "IntStream" else "Stream", emptyList())
    override val isPrimitive get() = false
}

/** An `Optional`, `OptionalInt` or `OptionalDouble`: a box that holds a value or nothing. It has identity and never changes. */
internal class OptV(val kind: String, val value: RValue?) : RValue() {
    var heapId: HeapId? = null
    override val jtype: JType get() = JType.Coll(kind, emptyList())
    override val isPrimitive get() = false
}

/**
 * What `Collectors.toList()` and the rest make: a recipe for gathering the values of a stream into one result, run by `collect`.
 * [make] starts a fresh gathering for each `collect` call; the values are handed to it one at a time, as they arrive.
 */
internal class CollectorV(val name: String, val make: () -> com.javavisual.interp.java.lib.Collecting) : RValue() {
    override val jtype: JType get() = JType.Coll("Collector", emptyList())
    override val isPrimitive get() = false
}
