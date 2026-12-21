package com.javavisual.interp.java.lib

import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.eval.CollectorV
import com.javavisual.interp.java.eval.HashV
import com.javavisual.interp.java.eval.OptV
import com.javavisual.interp.java.eval.PipeV
import com.javavisual.interp.java.eval.RValue
import com.javavisual.interp.java.eval.SeqV
import com.javavisual.interp.java.eval.SourceFlags
import com.javavisual.interp.java.eval.StageSpec
import com.javavisual.interp.java.eval.ViewKind
import com.javavisual.interp.java.eval.ViewV
import com.javavisual.interp.java.eval.Mutability
import com.javavisual.trace.PipeAction
import com.javavisual.trace.SeqKind
import com.javavisual.trace.Span

/** One `Pipe` step to be shown (rule 4.10): the evaluator turns it into the step, on the line of [span]. */
internal class PipeEmit(
    val pipe: PipeV,
    val stage: Int,
    val action: PipeAction,
    val input: RValue,
    val output: RValue?,
    val span: Span,
    val name: String,
)

/** A collector at work: it is given the values of the stream one at a time, then says what they come to. */
internal interface Collecting {
    fun accept(v: RValue)
    fun finish(env: LibEnv): RValue
}

/**
 * Streams and `Optional` (J11b, INTERPRETER_SPEC rule 4.10 and section 6). A stream is built lazily: each stage call makes a
 * new [PipeV] that lists the stage and does nothing. A terminal operation then runs the pipeline the way the JDK does, with a
 * chain of sinks, one value at a time from the source, through every stage, to the end: so the learner's lambdas run in the
 * JDK's order and as often as the JDK runs them, and each value gives one `Pipe` step at each stage it reaches. `sorted` holds
 * every value until the source is empty; `limit`, `findFirst` and the `...Match` operations stop the pull early.
 */
internal object StreamLib {
    private val INT = JType.INT
    private val LONG = JType.LONG
    private val BOOL = JType.BOOLEAN
    private val VOID = JType.VOID
    private val OBJECT = JType.OBJECT

    /** Source values shown on a stream's card (a long range is cut). */
    const val SHOWN = 200

    // ---- Sources ----

    private fun flagsOf(c: RValue): SourceFlags = when (c) {
        is SeqV -> SourceFlags(sized = true, sorted = false, distinct = false)
        is HashV -> SourceFlags(sized = true, sorted = (c.table as? TreeTable)?.isNatural == true, distinct = c.setLike)
        is ViewV -> when (c.kind) {
            ViewKind.KEYS -> SourceFlags(sized = true, sorted = (c.map.table as? TreeTable)?.isNatural == true, distinct = true)
            ViewKind.VALUES -> SourceFlags(sized = true, sorted = false, distinct = false)
            ViewKind.ENTRIES -> SourceFlags(sized = true, sorted = false, distinct = true)
        }
        else -> SourceFlags(sized = true, sorted = false, distinct = false)
    }

    /** `collection.stream()`: the values are read when a terminal operation runs. */
    fun fromCollection(c: RValue, element: JType): PipeV {
        if (c === RValue.NullV) throw LibError("NullPointerException", null)
        return PipeV(false, { CollLib.valuesOf(c) }, CollLib.valuesOf(c).take(SHOWN), emptyList(), flagsOf(c), flagsOf(c), element)
    }

    fun fromValues(values: List<RValue>, element: JType, isInt: Boolean): PipeV {
        val flags = SourceFlags(sized = true, sorted = false, distinct = false)
        return PipeV(isInt, { values }, values.take(SHOWN), emptyList(), flags, flags, element)
    }

    /** `IntStream.range(a, b)` and `rangeClosed(a, b)`: the numbers are made one at a time as the pipeline pulls them. */
    fun range(from: Int, toExclusive: Long): PipeV {
        val count = maxOf(0L, toExclusive - from)
        val list = object : AbstractList<RValue>() {
            override val size: Int get() = count.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            override fun get(index: Int): RValue = RValue.IntV(from + index)
        }
        val flags = SourceFlags(sized = true, sorted = true, distinct = true)
        return PipeV(true, { list }, list.take(SHOWN), emptyList(), flags, flags, INT)
    }

    // ---- The methods of a stream or an Optional, per call site ----

    private fun m(owner: String, name: String, params: List<JType>, returns: JType, run: (LibEnv, RValue, List<RValue>) -> RValue): LibMethod =
        LibMethod(owner, name, false, params, returns) { env, self, args -> run(env, self!!, args) }.also { it.boxArgs = true }

    private fun pipe(self: RValue): PipeV {
        val p = self as PipeV
        return p
    }

    /** A stage call: the stream it was called on is used up, and a new one with the stage added takes its place. */
    private fun addStage(
        self: RValue,
        stage: StageSpec,
        isInt: Boolean,
        element: JType,
        sized: Boolean? = null,
        sorted: Boolean? = null,
        distinct: Boolean? = null,
    ): PipeV {
        val p = pipe(self)
        use(p)
        stage.onInts = p.isInt
        val f = p.flags
        // The flags the stages keep or clear are the JDK's (`StreamOpFlag`): they decide what `count()`, `sorted()` and `distinct()` skip.
        val flags = SourceFlags(sized ?: f.sized, sorted ?: f.sorted, distinct ?: f.distinct)
        return PipeV(isInt, p.values, p.shown, p.stages + stage, flags, p.sourceFlags, element)
    }

    private fun use(p: PipeV) {
        if (p.linked) throw LibError("IllegalStateException", "stream has already been operated upon or closed")
        p.linked = true
    }

    private fun nonNull(vararg args: RValue) {
        if (args.any { it === RValue.NullV }) throw LibError("NullPointerException", null)
    }

    /**
     * The methods of a `Stream<T>`, `IntStream`, `Optional<T>`, `OptionalInt` or `OptionalDouble` called [name], for one call site written at
     * [span] (a stage keeps where it was written: its steps are on that line). The ones that need the result type of a lambda
     * (`map`, `mapToObj`, `collect`, `Optional.map`) are made by [mapStage], [mapToObjStage], [collect] and [optionalMap].
     */
    fun methods(recv: JType.Coll, name: String, span: Span): List<LibMethod> =
        when (recv.name) {
            "Stream" -> streamMethods(recv.args.getOrElse(0) { OBJECT }, span)
            "IntStream" -> intStreamMethods(span)
            "Optional" -> optionalMethods(recv.args.getOrElse(0) { OBJECT })
            "OptionalInt" -> optionalNumberMethods("OptionalInt", INT, "getAsInt", JType.Coll("IntConsumer", emptyList()))
            "OptionalDouble" -> optionalNumberMethods("OptionalDouble", JType.DOUBLE, "getAsDouble", null)
            else -> emptyList()
        }.filter { it.name == name } + objectMethods(recv).filter { it.name == name }

    /** Every name the type has a method of, for "Did you mean". */
    fun names(recv: JType.Coll): List<String> {
        val extra = when (recv.name) {
            "Stream" -> listOf("map", "collect")
            "IntStream" -> listOf("mapToObj")
            "Optional" -> listOf("map")
            else -> emptyList()
        }
        return (methods(recv, "", Span(1, 1, 1, 1)).map { it.name } + extra + methodNames(recv)).distinct().sorted()
    }

    private fun methodNames(recv: JType.Coll): List<String> {
        val span = Span(1, 1, 1, 1)
        return when (recv.name) {
            "Stream" -> streamMethods(recv.args.getOrElse(0) { OBJECT }, span)
            "IntStream" -> intStreamMethods(span)
            "Optional" -> optionalMethods(recv.args.getOrElse(0) { OBJECT })
            "OptionalInt" -> optionalNumberMethods("OptionalInt", INT, "getAsInt", JType.Coll("IntConsumer", emptyList()))
            "OptionalDouble" -> optionalNumberMethods("OptionalDouble", JType.DOUBLE, "getAsDouble", null)
            else -> emptyList()
        }.map { it.name } + objectMethods(recv).map { it.name }
    }

    private fun objectMethods(recv: JType.Coll): List<LibMethod> = listOf(
        m(recv.name, "equals", listOf(OBJECT), BOOL) { _, self, a -> RValue.BoolV(ObjectLib.same(self, a[0])) },
        m(recv.name, "hashCode", emptyList(), INT) { _, self, _ -> RValue.IntV(ObjectLib.hash(self)) },
        m(recv.name, "toString", emptyList(), JType.STRING) { env, self, _ -> env.text(Format.text(self)) },
    )

    private fun pred(t: JType) = JType.Coll("Predicate", listOf(t))
    private fun consumer(t: JType) = JType.Coll("Consumer", listOf(t))
    private fun comparator(t: JType) = JType.Coll("Comparator", listOf(t))
    private fun binary(t: JType) = JType.Coll("BinaryOperator", listOf(t))

    private fun streamMethods(t: JType, span: Span): List<LibMethod> {
        val self = JType.Coll("Stream", listOf(t))
        val out = ArrayList<LibMethod>()
        fun add(name: String, params: List<JType>, returns: JType, run: (LibEnv, RValue, List<RValue>) -> RValue) {
            out.add(m("Stream", name, params, returns, run))
        }
        fun stage(name: String, method: String, params: List<JType>, run: (RValue, List<RValue>) -> PipeV) =
            add(name, params, self) { _, s, a ->
                nonNull(*a.toTypedArray())
                run(s, a)
            }
        stage("filter", "test", listOf(pred(t))) { s, a -> addStage(s, StageSpec("filter", "test", a[0], 0, span), false, t, sized = false) }
        add("mapToInt", listOf(JType.Coll("ToIntFunction", listOf(t))), JType.Coll("IntStream", emptyList())) { _, s, a ->
            nonNull(a[0])
            addStage(s, StageSpec("mapToInt", "applyAsInt", a[0], 0, span), true, INT, sorted = false, distinct = false)
        }
        add("sorted", emptyList(), self) { _, s, _ -> addStage(s, StageSpec("sorted", "compare", null, 0, span), false, t, sorted = true) }
        add("sorted", listOf(comparator(t)), self) { _, s, a ->
            nonNull(a[0])
            addStage(s, StageSpec("sorted", "compare", a[0], 0, span), false, t, sorted = false)
        }
        add("distinct", emptyList(), self) { _, s, _ -> addStage(s, StageSpec("distinct", "", null, 0, span), false, t, sized = false, distinct = true) }
        add("limit", listOf(LONG), self) { _, s, a -> limit(s, a, span, false, t) }
        add("skip", listOf(LONG), self) { _, s, a -> skip(s, a, span, false, t) }
        add("peek", listOf(consumer(t)), self) { _, s, a ->
            nonNull(a[0])
            addStage(s, StageSpec("peek", "accept", a[0], 0, span), false, t)
        }
        // Terminal operations.
        add("forEach", listOf(consumer(t)), VOID) { env, s, a ->
            nonNull(a[0])
            forEach(env, pipe(s), span, a[0], "accept")
        }
        add("toList", emptyList(), JType.Coll("List", listOf(t))) { env, s, _ ->
            val items = ArrayList<RValue>()
            run(env, pipe(s), terminal("toList", span, take = { _, v -> items.add(v) }) { env.machine.newSeq("List", SeqKind.LIST, items, Mutability.READ_ONLY) })
        }
        add("count", emptyList(), LONG) { env, s, _ -> count(env, pipe(s), span) }
        add("reduce", listOf(t, binary(t)), t) { env, s, a ->
            nonNull(a[1])
            reduceWith(env, pipe(s), span, a[0], a[1])
        }
        add("reduce", listOf(binary(t)), JType.Coll("Optional", listOf(t))) { env, s, a ->
            nonNull(a[0])
            reduceFirst(env, pipe(s), span, "Optional", a[0])
        }
        for (name in listOf("min", "max")) {
            add(name, listOf(comparator(t)), JType.Coll("Optional", listOf(t))) { env, s, a ->
                nonNull(a[0])
                extreme(env, pipe(s), span, name, "Optional", a[0])
            }
        }
        for (kind in listOf("anyMatch", "allMatch", "noneMatch")) {
            add(kind, listOf(pred(t)), BOOL) { env, s, a ->
                nonNull(a[0])
                match(env, pipe(s), span, kind, a[0])
            }
        }
        for (kind in listOf("findFirst", "findAny")) {
            add(kind, emptyList(), JType.Coll("Optional", listOf(t))) { env, s, _ -> findFirst(env, pipe(s), span, kind, "Optional") }
        }
        return out
    }

    private fun intStreamMethods(span: Span): List<LibMethod> {
        val self = JType.Coll("IntStream", emptyList())
        val out = ArrayList<LibMethod>()
        fun add(name: String, params: List<JType>, returns: JType, run: (LibEnv, RValue, List<RValue>) -> RValue) {
            out.add(m("IntStream", name, params, returns, run))
        }
        val intPred = JType.Coll("IntPredicate", emptyList())
        val intConsumer = JType.Coll("IntConsumer", emptyList())
        val intBinary = JType.Coll("IntBinaryOperator", emptyList())
        add("filter", listOf(intPred), self) { _, s, a ->
            nonNull(a[0])
            addStage(s, StageSpec("filter", "test", a[0], 0, span), true, INT, sized = false)
        }
        add("map", listOf(JType.Coll("IntUnaryOperator", emptyList())), self) { _, s, a ->
            nonNull(a[0])
            addStage(s, StageSpec("map", "applyAsInt", a[0], 0, span), true, INT, sorted = false, distinct = false)
        }
        add("boxed", emptyList(), JType.Coll("Stream", listOf(JType.INTEGER))) { _, s, _ ->
            addStage(s, StageSpec("boxed", "", null, 0, span), false, JType.INTEGER, sorted = false, distinct = false)
        }
        add("sorted", emptyList(), self) { _, s, _ -> addStage(s, StageSpec("sorted", "compare", null, 0, span), true, INT, sorted = true) }
        add("distinct", emptyList(), self) { _, s, _ -> addStage(s, StageSpec("distinct", "", null, 0, span), true, INT, sized = false, distinct = true) }
        add("limit", listOf(LONG), self) { _, s, a -> limit(s, a, span, true, INT) }
        add("skip", listOf(LONG), self) { _, s, a -> skip(s, a, span, true, INT) }
        add("peek", listOf(intConsumer), self) { _, s, a ->
            nonNull(a[0])
            addStage(s, StageSpec("peek", "accept", a[0], 0, span), true, INT)
        }
        add("forEach", listOf(intConsumer), VOID) { env, s, a ->
            nonNull(a[0])
            forEach(env, pipe(s), span, a[0], "accept")
        }
        add("sum", emptyList(), INT) { env, s, _ ->
            var total = 0
            run(env, pipe(s), terminal("sum", span, take = { _, v -> total += (v as RValue.IntV).v }) { RValue.IntV(total) })
        }
        add("count", emptyList(), LONG) { env, s, _ -> count(env, pipe(s), span) }
        for (name in listOf("min", "max")) {
            add(name, emptyList(), JType.Coll("OptionalInt", emptyList())) { env, s, _ ->
                var best: Int? = null
                run(
                    env, pipe(s),
                    terminal(name, span, take = { _, v ->
                        val x = (v as RValue.IntV).v
                        best = best?.let { b -> if (name == "max") maxOf(b, x) else minOf(b, x) } ?: x
                    }) { OptV("OptionalInt", best?.let { RValue.IntV(it) }) },
                )
            }
        }
        add("average", emptyList(), JType.Coll("OptionalDouble", emptyList())) { env, s, _ ->
            var n = 0L
            var total = 0L
            run(
                env, pipe(s),
                terminal("average", span, take = { _, v -> n++; total += (v as RValue.IntV).v }) {
                    OptV("OptionalDouble", if (n > 0) RValue.DoubleV(total.toDouble() / n) else null)
                },
            )
        }
        for (kind in listOf("anyMatch", "allMatch", "noneMatch")) {
            add(kind, listOf(intPred), BOOL) { env, s, a ->
                nonNull(a[0])
                match(env, pipe(s), span, kind, a[0])
            }
        }
        add("reduce", listOf(INT, intBinary), INT) { env, s, a ->
            nonNull(a[1])
            reduceWith(env, pipe(s), span, a[0], a[1], "applyAsInt")
        }
        add("reduce", listOf(intBinary), JType.Coll("OptionalInt", emptyList())) { env, s, a ->
            nonNull(a[0])
            reduceFirst(env, pipe(s), span, "OptionalInt", a[0], "applyAsInt")
        }
        for (kind in listOf("findFirst", "findAny")) {
            add(kind, emptyList(), JType.Coll("OptionalInt", emptyList())) { env, s, _ -> findFirst(env, pipe(s), span, kind, "OptionalInt") }
        }
        add("toArray", emptyList(), JType.Arr(INT)) { env, s, _ ->
            val items = ArrayList<RValue>()
            run(
                env, pipe(s),
                terminal("toArray", span, take = { _, v -> items.add(v) }) {
                    env.machine.reserve(items.size)
                    env.machine.newArray(JType.Arr(INT), items.toTypedArray())
                },
            )
        }
        return out
    }

    private fun limit(s: RValue, a: List<RValue>, span: Span, isInt: Boolean, t: JType): PipeV {
        val n = (a[0] as RValue.LongV).v
        if (n < 0) throw LibError("IllegalArgumentException", n.toString())
        return addStage(s, StageSpec("limit", "", null, n, span), isInt, t)
    }

    private fun skip(s: RValue, a: List<RValue>, span: Span, isInt: Boolean, t: JType): PipeV {
        val n = (a[0] as RValue.LongV).v
        if (n < 0) throw LibError("IllegalArgumentException", n.toString())
        return addStage(s, StageSpec("skip", "", null, n, span), isInt, t)
    }

    /** `stream.map(f)`: a stage that sends on what [fn] gives. The type of the new stream was worked out by the checker. */
    fun mapStage(span: Span, t: JType, result: JType): LibMethod =
        m("Stream", "map", listOf(JType.Coll("Function", listOf(t, result))), JType.Coll("Stream", listOf(result))) { _, s, a ->
            nonNull(a[0])
            addStage(s, StageSpec("map", "apply", a[0], 0, span), false, result, sorted = false, distinct = false)
        }

    /** `intStream.mapToObj(f)`. */
    fun mapToObjStage(span: Span, result: JType): LibMethod =
        m("IntStream", "mapToObj", listOf(JType.Coll("IntFunction", listOf(result))), JType.Coll("Stream", listOf(result))) { _, s, a ->
            nonNull(a[0])
            addStage(s, StageSpec("mapToObj", "apply", a[0], 0, span), false, result, sorted = false, distinct = false)
        }

    // ---- Running a pipeline ----

    /** One terminal operation: its name, where it was written, and how it receives the values. */
    private class Terminal(
        val name: String,
        val span: Span,
        /** True for `findFirst` and the `...Match` operations, which end the pull early. */
        val shortCircuit: Boolean,
        /** Has the operation got what it needs (`anyMatch` found its yes)? The source is asked before each value. */
        val stops: () -> Boolean,
        /** Takes one value in (the learner's own functions it calls give their steps here, before the value's `Pipe` step). */
        val take: (Ctx, RValue) -> Unit,
        /** What the operation gives back, once every value came. */
        val result: () -> RValue,
    )

    private fun terminal(
        name: String,
        span: Span,
        shortCircuit: Boolean = false,
        stops: () -> Boolean = { false },
        take: (Ctx, RValue) -> Unit,
        result: () -> RValue,
    ): Terminal = Terminal(name, span, shortCircuit, stops, take, result)

    private class Ctx(val env: LibEnv, val pipe: PipeV, val terminal: Terminal) {
        /** One `Pipe` step on the line of [span] (rule 4.10). */
        fun step(stage: Int, action: PipeAction, input: RValue, output: RValue?, span: Span, name: String) {
            env.at(span)
            env.pipeStep(PipeEmit(pipe, stage, action, input, output, span, name))
        }

        /** Runs the learner's function [fn] on [args]: its `Call` and `Return` steps come first. */
        fun call(span: Span, fn: RValue, method: String, args: List<RValue>): RValue {
            env.at(span)
            return Users.current!!.call(fn, method, args) ?: RValue.NullV
        }

        fun test(span: Span, fn: RValue, args: List<RValue>): Boolean {
            val r = call(span, fn, "test", args)
            return (r as? RValue.BoolV)?.v ?: ((r as? RValue.BoxV)?.prim as? RValue.BoolV)?.v ?: throw LibError("NullPointerException", null)
        }
    }

    /** A step along the chain of sinks (the JDK's `Sink`): values arrive one at a time. */
    internal abstract class Sink {
        var down: Sink? = null
        open fun begin() {
            down?.begin()
        }

        abstract fun accept(v: RValue)

        open fun end() {
            down?.end()
        }

        /** Has the stream been told to stop pulling? (`Sink.cancellationRequested`.) */
        open fun cancelled(): Boolean = down?.cancelled() ?: false

        /** The stage that told it to stop: the one the `STOP` step is on. */
        open fun origin(): Int = down?.origin() ?: -1
    }

    private fun run(env: LibEnv, pipe: PipeV, terminal: Terminal): RValue = execute(env, pipe, terminal)

    private fun execute(env: LibEnv, pipe: PipeV, terminal: Terminal): RValue {
        use(pipe)
        val values = pipe.values()
        val ctx = Ctx(env, pipe, terminal)
        pipe.seen = values.take(SHOWN)
        pipe.terminal = terminal.name
        env.machine.syncPipe(pipe)
        val stages = pipe.stages
        // The chain, from the last stage back to the first.
        var sorted = pipe.sourceFlags.sorted
        var distinct = pipe.sourceFlags.distinct
        val skipped = HashSet<Int>()
        var shortCircuit = terminal.shortCircuit
        for ((i, s) in stages.withIndex()) {
            when (s.name) {
                "sorted" -> {
                    // Values already in their natural order are not sorted again; one sorted by a `Comparator` are no longer known to be in natural order.
                    if (s.fn == null && sorted) skipped.add(i)
                    sorted = s.fn == null
                }
                "distinct" -> {
                    if (distinct) skipped.add(i)
                    distinct = true
                }
                "map", "mapToInt", "mapToObj", "boxed" -> {
                    sorted = false
                    distinct = false
                }
                "limit" -> shortCircuit = true
            }
        }
        // Sort order and distinctness known when each stage starts, for the stages that care.
        val sortedBefore = BooleanArray(stages.size)
        val distinctBefore = BooleanArray(stages.size)
        run {
            var so = pipe.sourceFlags.sorted
            var di = pipe.sourceFlags.distinct
            for ((i, s) in stages.withIndex()) {
                sortedBefore[i] = so
                distinctBefore[i] = di
                when (s.name) {
                    "sorted" -> so = s.fn == null
                    "distinct" -> di = true
                    "map", "mapToInt", "mapToObj", "boxed" -> { so = false; di = false }
                }
            }
        }
        val end = stages.size
        var chain: Sink = object : Sink() {
            override fun accept(v: RValue) {
                terminal.take(ctx, v)
                ctx.step(end, PipeAction.COLLECT, v, null, terminal.span, terminal.name)
            }

            override fun cancelled(): Boolean = terminal.stops()
            override fun origin(): Int = end
        }
        for (i in stages.indices.reversed()) {
            if (i in skipped) continue
            val s = stages[i]
            val sink: Sink = when (s.name) {
                "filter" -> object : Sink() {
                    override fun accept(v: RValue) {
                        val keep = ctx.test(s.span, s.fn!!, listOf(v))
                        ctx.step(i, if (keep) PipeAction.PASS else PipeAction.DROP, v, null, s.span, s.name)
                        if (keep) down!!.accept(v)
                    }
                }
                "map", "mapToInt", "mapToObj" -> object : Sink() {
                    override fun accept(v: RValue) {
                        val out = ctx.call(s.span, s.fn!!, s.method, listOf(v))
                        ctx.step(i, PipeAction.MAP, v, out, s.span, s.name)
                        down!!.accept(out)
                    }
                }
                "boxed" -> object : Sink() {
                    override fun accept(v: RValue) {
                        val out = env.box(JType.INTEGER, v)
                        ctx.step(i, PipeAction.MAP, v, out, s.span, s.name)
                        down!!.accept(out)
                    }
                }
                "peek" -> object : Sink() {
                    override fun accept(v: RValue) {
                        ctx.call(s.span, s.fn!!, s.method, listOf(v))
                        ctx.step(i, PipeAction.PASS, v, null, s.span, s.name)
                        down!!.accept(v)
                    }
                }
                "distinct" -> if (sortedBefore[i]) object : Sink() {
                    private var lastSeen: RValue? = null
                    override fun accept(v: RValue) {
                        val last = lastSeen
                        val fresh = last == null || !ObjectLib.same(v, last)
                        if (fresh) lastSeen = v
                        ctx.step(i, if (fresh) PipeAction.PASS else PipeAction.DROP, v, null, s.span, s.name)
                        if (fresh) down!!.accept(v)
                    }
                } else object : Sink() {
                    private val seen = HashTable(0, false)
                    override fun accept(v: RValue) {
                        // The JDK's `IntStream.distinct` boxes the numbers first: they are compared as `Integer`s are.
                        val key = if (v is RValue.IntV) env.box(JType.INTEGER, v) else v
                        val fresh = !seen.containsKey(key)
                        if (fresh) seen.put(key, null)
                        ctx.step(i, if (fresh) PipeAction.PASS else PipeAction.DROP, v, null, s.span, s.name)
                        if (fresh) down!!.accept(v)
                    }
                }
                "limit", "skip" -> object : Sink() {
                    private var n = if (s.name == "skip") s.n else 0L
                    private var m = if (s.name == "limit") s.n else Long.MAX_VALUE
                    override fun accept(v: RValue) {
                        if (n == 0L) {
                            if (m > 0) {
                                m--
                                ctx.step(i, PipeAction.PASS, v, null, s.span, s.name)
                                down!!.accept(v)
                            } else {
                                ctx.step(i, PipeAction.DROP, v, null, s.span, s.name)
                            }
                        } else {
                            n--
                            ctx.step(i, PipeAction.DROP, v, null, s.span, s.name)
                        }
                    }

                    override fun cancelled(): Boolean = m == 0L || down!!.cancelled()
                    override fun origin(): Int = if (m == 0L) i else down!!.origin()
                }
                "sorted" -> sortSink(ctx, i, s)
                else -> error("Unknown stage ${s.name}")
            }
            sink.down = chain
            chain = sink
        }
        // `sortSink` finds the sink after it through `down`.
        chain.begin()
        if (!shortCircuit) {
            for (v in values) chain.accept(v)
        } else {
            var index = 0
            while (true) {
                if (chain.cancelled()) {
                    if (index < values.size) ctx.stop(chain.origin(), values[index], stages, terminal)
                    break
                }
                if (index >= values.size) break
                chain.accept(values[index++])
            }
        }
        chain.end()
        pipe.done = true
        env.machine.syncPipe(pipe)
        return terminal.result()
    }

    private fun Ctx.stop(stage: Int, next: RValue, stages: List<StageSpec>, terminal: Terminal) {
        val span = if (stage in stages.indices) stages[stage].span else terminal.span
        val name = if (stage in stages.indices) stages[stage].name else terminal.name
        step(stage, PipeAction.STOP, next, null, span, name)
    }

    /** `sorted`: holds every value that arrives; when the source is empty, sorts them and sends them on in order. */
    private fun sortSink(ctx: Ctx, i: Int, s: StageSpec): Sink = object : Sink() {
        private val held = ArrayList<RValue>()
        private var cancelAsked = false

        override fun begin() {
            held.clear()
            this.down!!.begin()
        }

        override fun accept(v: RValue) {
            held.add(v)
            ctx.step(i, PipeAction.HOLD, v, null, s.span, s.name)
        }

        override fun cancelled(): Boolean {
            cancelAsked = true
            return false
        }

        override fun end() {
            ctx.env.at(s.span)
            val compare: (RValue, RValue) -> Int = if (s.onInts && s.fn == null) { a, b -> (a as RValue.IntV).v.compareTo((b as RValue.IntV).v) } else Natural.by(s.fn)
            val array = held.toTypedArray()
            try {
                java.util.Arrays.sort(array, java.util.Comparator<RValue> { a, b -> compare(a, b) })
            } catch (e: IllegalArgumentException) {
                throw LibError("IllegalArgumentException", e.message)
            }
            val next = this.down!!
            next.begin()
            if (!cancelAsked) {
                for (v in array) next.accept(v)
            } else {
                for ((k, v) in array.withIndex()) {
                    if (next.cancelled()) {
                        ctx.stop(next.origin(), v, ctx.pipe.stages, ctx.terminal)
                        break
                    }
                    next.accept(v)
                }
            }
            next.end()
            held.clear()
        }
    }

    // ---- Terminal operations ----

    private fun forEach(env: LibEnv, p: PipeV, span: Span, fn: RValue, method: String): RValue {
        run(env, p, terminal("forEach", span, take = { ctx, v -> ctx.call(span, fn, method, listOf(v)) }) { RValue.NullV })
        return RValue.NullV
    }

    private fun count(env: LibEnv, p: PipeV, span: Span): RValue {
        // `count()` of a stream whose size is known runs no stage at all (the JDK counts the source and adjusts for `skip` and `limit`).
        if (!p.linked && p.flags.sized && p.stages.none { it.name == "filter" } && !p.stages.any { it.name == "distinct" }) {
            use(p)
            val values = p.values()
            var n = values.size.toLong()
            for (s in p.stages) {
                when (s.name) {
                    "limit" -> n = minOf(n, s.n)
                    "skip" -> n = maxOf(0L, n - s.n)
                }
            }
            // No step is made, but a stream that was already shown (stored in a variable) ends as done, with `count` last, at the next step.
            p.seen = values.take(SHOWN)
            p.terminal = "count"
            p.done = true
            if (p.heapId != null) env.machine.syncPipe(p)
            return RValue.LongV(n)
        }
        var n = 0L
        return run(env, p, terminal("count", span, take = { _, _ -> n++ }) { RValue.LongV(n) })
    }

    private fun reduceWith(env: LibEnv, p: PipeV, span: Span, identity: RValue, fn: RValue, method: String = "apply"): RValue {
        var state = identity
        return run(
            env, p,
            terminal("reduce", span, take = { ctx, v -> state = ctx.call(span, fn, method, listOf(state, v)) }) { state },
        )
    }

    private fun reduceFirst(env: LibEnv, p: PipeV, span: Span, kind: String, fn: RValue, method: String = "apply"): RValue {
        var state: RValue? = null
        return run(
            env, p,
            terminal("reduce", span, take = { ctx, v -> state = state?.let { ctx.call(span, fn, method, listOf(it, v)) } ?: v }) { optionalOf(kind, state) },
        )
    }

    /** `max(c)` and `min(c)`: `reduce(BinaryOperator.maxBy(c))`: the largest so far is compared with each new value, and on a tie the earlier one stays. */
    private fun extreme(env: LibEnv, p: PipeV, span: Span, name: String, kind: String, comparator: RValue): RValue {
        var best: RValue? = null
        return run(
            env, p,
            terminal(name, span, take = { ctx, v ->
                val b = best
                if (b == null) {
                    best = v
                } else {
                    ctx.env.at(span)
                    val c = Users.current!!.compare(comparator, b, v)
                    best = if (name == "max") (if (c >= 0) b else v) else (if (c <= 0) b else v)
                }
            }) { optionalOf(kind, best) },
        )
    }

    private fun match(env: LibEnv, p: PipeV, span: Span, kind: String, fn: RValue): RValue {
        // `anyMatch` stops at the first yes, `allMatch` at the first no, `noneMatch` at the first yes.
        val stopsOn = kind != "allMatch"
        var stop = false
        return run(
            env, p,
            terminal(kind, span, shortCircuit = true, stops = { stop }, take = { ctx, v ->
                if (!stop && ctx.test(span, fn, listOf(v)) == stopsOn) stop = true
            }) { RValue.BoolV(if (stop) kind == "anyMatch" else kind != "anyMatch") },
        )
    }

    private fun findFirst(env: LibEnv, p: PipeV, span: Span, name: String, kind: String): RValue {
        var found: RValue? = null
        return run(
            env, p,
            terminal(name, span, shortCircuit = true, stops = { found != null }, take = { _, v -> if (found == null) found = v }) { optionalOf(kind, found) },
        )
    }

    /** `stream.collect(collector)`: the values go to the collector one at a time. [result] is the type it gives. */
    fun collect(span: Span, t: JType, collector: JType, result: JType): LibMethod =
        m("Stream", "collect", listOf(collector), result) { env, s, a ->
            nonNull(a[0])
            val c = (a[0] as CollectorV).make()
            run(
                env, pipe(s),
                terminal("collect", span, take = { ctx, v ->
                    ctx.env.at(span)
                    c.accept(v)
                }) { c.finish(env) },
            )
        }

    // ---- Collectors ----

    private fun collectorMethod(name: String, params: List<JType>, returns: JType, make: (LibEnv, List<RValue>) -> Pair<String, () -> Collecting>): LibMethod =
        LibMethod("Collectors", name, true, params, returns) { env, _, args ->
            args.forEach { if (it === RValue.NullV) throw LibError("NullPointerException", null) }
            val (label, maker) = make(env, args)
            CollectorV(label, maker)
        }.also { it.boxArgs = true }

    private fun collector(t: JType, r: JType) = JType.Coll("Collector", listOf(t, r))

    fun toList(t: JType): LibMethod = collectorMethod("toList", emptyList(), collector(t, JType.Coll("List", listOf(t)))) { env, _ ->
        "toList" to {
            val items = ArrayList<RValue>()
            object : Collecting {
                override fun accept(v: RValue) {
                    items.add(v)
                }

                override fun finish(env: LibEnv): RValue = env.machine.newSeq("ArrayList", SeqKind.LIST, items)
            }
        }
    }

    fun toSet(t: JType): LibMethod = collectorMethod("toSet", emptyList(), collector(t, JType.Coll("Set", listOf(t)))) { _, _ ->
        "toSet" to {
            val table = HashTable(0, false)
            object : Collecting {
                override fun accept(v: RValue) {
                    table.put(v, null)
                }

                override fun finish(env: LibEnv): RValue {
                    env.machine.reserve(table.size)
                    return env.machine.newHash("HashSet", true, table)
                }
            }
        }
    }

    fun joining(t: JType, hasSeparator: Boolean): LibMethod =
        collectorMethod("joining", if (hasSeparator) listOf(JType.STRING) else emptyList(), collector(t, JType.STRING)) { _, a ->
            val sep = (a.getOrNull(0) as? RValue.StrV)?.text ?: ""
            "joining" to {
                val parts = ArrayList<String>()
                object : Collecting {
                    override fun accept(v: RValue) {
                        parts.add(Format.text(v))
                    }

                    override fun finish(env: LibEnv): RValue = env.text(parts.joinToString(sep))
                }
            }
        }

    fun counting(t: JType): LibMethod = collectorMethod("counting", emptyList(), collector(t, JType.LONG_BOX)) { _, _ ->
        "counting" to {
            var n = 0L
            object : Collecting {
                override fun accept(v: RValue) {
                    n++
                }

                override fun finish(env: LibEnv): RValue = env.box(JType.LONG_BOX, RValue.LongV(n))
            }
        }
    }

    /** `groupingBy(f)` (a list of the values for each key) and `groupingBy(f, downstream)`: a `HashMap`, its keys in the order they first came. */
    fun groupingBy(t: JType, key: JType, downstream: JType.Coll?, result: JType, span: Span): LibMethod {
        val fn = JType.Coll("Function", listOf(t, key))
        val params = if (downstream == null) listOf(fn) else listOf(fn, downstream)
        return collectorMethod("groupingBy", params, collector(t, result)) { _, a ->
            "groupingBy" to {
                val keys = HashTable(0, false)
                val groups = ArrayList<Pair<RValue, Collecting>>()
                val make = (a.getOrNull(1) as? CollectorV)?.make ?: toListMaker
                object : Collecting {
                    override fun accept(v: RValue) {
                        val k = Users.current!!.call(a[0], "apply", listOf(v)) ?: RValue.NullV
                        if (k === RValue.NullV) throw LibError("NullPointerException", "element cannot be mapped to a null key")
                        val node = keys.find(k)
                        val group = if (node != null) {
                            groups[(node.value as RValue.IntV).v].second
                        } else {
                            val fresh = make()
                            keys.put(k, RValue.IntV(groups.size))
                            groups.add(k to fresh)
                            fresh
                        }
                        group.accept(v)
                    }

                    override fun finish(env: LibEnv): RValue {
                        val table = HashTable(0, false)
                        env.machine.reserve(groups.size)
                        for ((k, c) in groups) table.put(k, c.finish(env))
                        return env.machine.newHash("HashMap", false, table)
                    }
                }
            }
        }
    }

    private val toListMaker: () -> Collecting = {
        val items = ArrayList<RValue>()
        object : Collecting {
            override fun accept(v: RValue) {
                items.add(v)
            }

            override fun finish(env: LibEnv): RValue = env.machine.newSeq("ArrayList", SeqKind.LIST, items)
        }
    }

    /** `toMap(keyFunction, valueFunction)`: a `HashMap`; a key that comes twice is an `IllegalStateException`. */
    fun toMap(t: JType, k: JType, v: JType, span: Span): LibMethod {
        val kf = JType.Coll("Function", listOf(t, k))
        val vf = JType.Coll("Function", listOf(t, v))
        return collectorMethod("toMap", listOf(kf, vf), collector(t, JType.Coll("Map", listOf(k, v)))) { _, a ->
            "toMap" to {
                val table = HashTable(0, false)
                object : Collecting {
                    override fun accept(x: RValue) {
                        val key = Users.current!!.call(a[0], "apply", listOf(x)) ?: RValue.NullV
                        val value = Users.current!!.call(a[1], "apply", listOf(x)) ?: RValue.NullV
                        if (value === RValue.NullV) throw LibError("NullPointerException", null)
                        val existing = table.find(key)
                        if (existing != null) {
                            throw LibError("IllegalStateException", "Duplicate key ${Format.text(key)} (attempted merging values ${Format.text(existing.value ?: RValue.NullV)} and ${Format.text(value)})")
                        }
                        table.put(key, value)
                    }

                    override fun finish(env: LibEnv): RValue {
                        env.machine.reserve(table.size)
                        return env.machine.newHash("HashMap", false, table)
                    }
                }
            }
        }
    }

    // ---- Static methods ----

    /** `Stream.of(a, b, c)`: [count] values of type [element]. */
    fun streamOf(element: JType, count: Int): LibMethod =
        LibMethod("Stream", "of", true, List(count) { element }, JType.Coll("Stream", listOf(element))) { _, _, args ->
            fromValues(args, element, false)
        }.also { it.boxArgs = true }

    /** `Stream.of(array)` and `Arrays.stream(array)` of objects. */
    fun streamOfArray(owner: String, name: String, element: JType): LibMethod =
        LibMethod(owner, name, true, listOf(JType.Arr(element)), JType.Coll("Stream", listOf(element))) { _, _, args ->
            val array = args[0] as? RValue.ArrayV ?: throw LibError("NullPointerException", null)
            fromValues(array.elements.toList(), element, false)
        }

    /** `Arrays.stream(intArray)`. */
    val intArrayStream: LibMethod = LibMethod("Arrays", "stream", true, listOf(JType.Arr(INT)), JType.Coll("IntStream", emptyList())) { _, _, args ->
        val array = args[0] as? RValue.ArrayV ?: throw LibError("NullPointerException", null)
        fromValues(array.elements.toList(), INT, true)
    }

    fun intRange(closed: Boolean): LibMethod =
        LibMethod("IntStream", if (closed) "rangeClosed" else "range", true, listOf(INT, INT), JType.Coll("IntStream", emptyList())) { env, _, a ->
            val from = (a[0] as RValue.IntV).v
            val to = (a[1] as RValue.IntV).v.toLong() + (if (closed) 1 else 0)
            env.machine.reserve(minOf(maxOf(0L, to - from), SHOWN.toLong()).toInt())
            range(from, to)
        }

    // ---- Optional ----

    fun optionalOf(kind: String, value: RValue?): OptV = OptV(kind, value)

    private fun noValue(): Nothing = throw LibError("NoSuchElementException", "No value present")

    fun optionalStatics(t: JType): List<LibMethod> {
        val opt = JType.Coll("Optional", listOf(t))
        return listOf(
            LibMethod("Optional", "of", true, listOf(t), opt) { _, _, a ->
                nonNull(a[0])
                OptV("Optional", a[0])
            }.also { it.boxArgs = true },
            LibMethod("Optional", "ofNullable", true, listOf(t), opt) { _, _, a -> OptV("Optional", a[0].takeIf { it !== RValue.NullV }) }.also { it.boxArgs = true },
            LibMethod("Optional", "empty", true, emptyList(), JType.Coll("Optional", listOf(OBJECT), diamond = true)) { _, _, _ -> OptV("Optional", null) },
        )
    }

    private fun optionalMethods(t: JType): List<LibMethod> {
        val self = JType.Coll("Optional", listOf(t))
        fun add(name: String, params: List<JType>, returns: JType, run: (LibEnv, OptV, List<RValue>) -> RValue) =
            m("Optional", name, params, returns) { env, s, a -> run(env, s as OptV, a) }
        return listOf(
            add("isPresent", emptyList(), BOOL) { _, o, _ -> RValue.BoolV(o.value != null) },
            add("isEmpty", emptyList(), BOOL) { _, o, _ -> RValue.BoolV(o.value == null) },
            add("get", emptyList(), t) { _, o, _ -> o.value ?: noValue() },
            add("orElseThrow", emptyList(), t) { _, o, _ -> o.value ?: noValue() },
            add("orElse", listOf(t), t) { _, o, a -> o.value ?: a[0] },
            add("orElseGet", listOf(JType.Coll("Supplier", listOf(t))), t) { env, o, a ->
                nonNull(a[0])
                o.value ?: callAt(env, a[0], "get", emptyList())
            },
            add("filter", listOf(pred(t)), self) { env, o, a ->
                nonNull(a[0])
                if (o.value == null) o else {
                    val r = callAt(env, a[0], "test", listOf(o.value))
                    if ((r as? RValue.BoolV)?.v == true) o else OptV("Optional", null)
                }
            },
            add("ifPresent", listOf(consumer(t)), VOID) { env, o, a ->
                nonNull(a[0])
                if (o.value != null) callAt(env, a[0], "accept", listOf(o.value))
                RValue.NullV
            },
        )
    }

    /** `optional.map(f)`: the result type of [fn] was worked out by the checker. */
    fun optionalMap(t: JType, result: JType): LibMethod =
        m("Optional", "map", listOf(JType.Coll("Function", listOf(t, result))), JType.Coll("Optional", listOf(result))) { env, s, a ->
            nonNull(a[0])
            val o = s as OptV
            if (o.value == null) o else OptV("Optional", callAt(env, a[0], "apply", listOf(o.value)).takeIf { it !== RValue.NullV })
        }

    private fun optionalNumberMethods(kind: String, t: JType, getter: String, consumer: JType.Coll?): List<LibMethod> {
        val out = ArrayList<LibMethod>()
        fun add(name: String, params: List<JType>, returns: JType, run: (LibEnv, OptV, List<RValue>) -> RValue) {
            out.add(m(kind, name, params, returns) { env, s, a -> run(env, s as OptV, a) })
        }
        add("isPresent", emptyList(), BOOL) { _, o, _ -> RValue.BoolV(o.value != null) }
        add("isEmpty", emptyList(), BOOL) { _, o, _ -> RValue.BoolV(o.value == null) }
        add(getter, emptyList(), t) { _, o, _ -> o.value ?: noValue() }
        add("orElseThrow", emptyList(), t) { _, o, _ -> o.value ?: noValue() }
        add("orElse", listOf(t), t) { _, o, a -> o.value ?: a[0] }
        if (consumer != null) {
            add("ifPresent", listOf(consumer), VOID) { env, o, a ->
                nonNull(a[0])
                if (o.value != null) callAt(env, a[0], "accept", listOf(o.value))
                RValue.NullV
            }
        }
        return out
    }

    /** A call of a learner's function from a library method that has no stage of its own (`Optional.map`). */
    private fun callAt(env: LibEnv, fn: RValue, method: String, args: List<RValue>): RValue = Users.current!!.call(fn, method, args) ?: RValue.NullV
}
