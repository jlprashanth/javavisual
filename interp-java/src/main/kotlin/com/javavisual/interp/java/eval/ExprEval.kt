package com.javavisual.interp.java.eval

import com.javavisual.interp.java.ast.Expr
import com.javavisual.interp.java.ast.MethodDecl
import com.javavisual.interp.java.check.ClassInfo
import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.check.VarSymbol
import com.javavisual.interp.java.lib.Format
import com.javavisual.interp.java.lib.HashTable
import com.javavisual.interp.java.lib.Probe
import com.javavisual.interp.java.lib.TableKind
import com.javavisual.trace.HashPhase
import com.javavisual.interp.java.lib.LibEnv
import com.javavisual.interp.java.lib.LibMethod
import com.javavisual.interp.java.lib.LibError
import com.javavisual.interp.java.lib.Printf
import com.javavisual.interp.java.lib.StringLib
import com.javavisual.interp.java.lib.UserCalls
import com.javavisual.interp.java.narrate.Calc
import com.javavisual.interp.java.narrate.Explain
import com.javavisual.interp.java.narrate.Narrator
import com.javavisual.trace.Event
import com.javavisual.trace.Loc
import com.javavisual.trace.Span
import com.javavisual.trace.Value
import java.util.IdentityHashMap

/** What an assignment or `++` did, for the step that reports it. */
internal class Written(
    /** What the narration calls the place that was written: `total`, `a[2]`. */
    val name: String,
    val loc: Loc,
    /** What the variable held just before the write. */
    val oldValue: Value,
    val newValue: Value,
    /** The same two in the evaluator's form. [old] is null when the variable had no value yet. */
    val old: RValue?,
    val new: RValue,
    /** The value of the expression itself: the old value for `i++`, the new one otherwise. */
    val result: RValue,
    /** For `+=` and friends: the value of the right side. */
    val operand: RValue? = null,
)

/**
 * Evaluates expressions, strictly left to right. A side effect that is not the statement's own
 * top-level expression emits its own Assign step the moment it happens (rule 4.3).
 */
internal class ExprEval(
    private val machine: Machine,
    private val trace: TraceBuilder,
    private val source: SourceText,
    /** The longest text one String may hold (`Limits.maxTextChars`). */
    private val maxTextChars: Int,
) {
    /** The value each part of the current expression gave, so the narration can fill values in. */
    private var seen = IdentityHashMap<Expr, RValue>()

    /** `&&` and `||` nodes whose right side was not run. */
    private var skipped = IdentityHashMap<Expr, Boolean>()

    /** The index each `a[i]` of the current expression had when it ran, so the narration can say `a[2]`. */
    private var indexes = IdentityHashMap<Expr.Index, Int>()

    /**
     * Runs a method or constructor of the program with the arguments given (the receiver is null for a static method): the
     * evaluator's side of a call. [Span] is the call. Gives back the value, or null for a `void` method.
     */
    lateinit var invoke: (Span, MethodDecl, RValue.ObjV?, List<RValue>) -> RValue?

    /** Runs a lambda, a method reference or a library function (J11a) with the arguments given: gives its value, or null when it gives nothing. */
    lateinit var invokeFunc: (Span, RValue.FuncV, List<RValue>) -> RValue?

    /**
     * What Java's empty constructor does for a class that writes none (the evaluator's side): its parent's constructor with no
     * values, then the starting values of its own fields. The [Span] is the line the work is done for.
     */
    lateinit var implicitConstruct: (RValue.ObjV, ClassInfo, Span) -> Unit

    /** The expression that is being turned into text, so a `toString()` that runs for it has a line to stand on. */
    var textSpan: Span = Span(1, 1, 1, 1)

    /** `RunOptions.hashSteps`: every `put`, `add` and `remove` on a hash table also gives its Hash steps (rule 4.9). */
    var hashSteps: Boolean = false

    /**
     * What the library asks of the program's classes (J9b): `hashCode`, `equals`, `compareTo` and `compare`. Each is a call like any
     * other, made on the line of the library call that needs it (`textSpan`).
     */
    val userCalls: UserCalls = object : UserCalls {
        private fun run(method: MethodDecl, receiver: RValue.ObjV, args: List<RValue>): RValue? = isolated { invoke(textSpan, method, receiver, args) }

        override fun hashCode(v: RValue.ObjV): Int? =
            v.cls.find("hashCode", emptyList())?.let { (run(it, v, emptyList()) as RValue.IntV).v }

        override fun equals(a: RValue.ObjV, b: RValue): Boolean? =
            a.cls.find("equals", listOf(JType.OBJECT))?.let { (run(it, a, listOf(b)) as RValue.BoolV).v }

        override fun compareTo(a: RValue.ObjV, b: RValue): Int? {
            if (a.cls.jdkInterface("Comparable") == null) return null
            val method = a.cls.classChain.firstNotNullOfOrNull { c ->
                c.methods["compareTo"]?.firstOrNull { it.params.size == 1 && !it.isStatic && it.decl.hasBody }
            }?.decl ?: return null
            return (run(method, a, listOf(b)) as RValue.IntV).v
        }

        override fun call(fn: RValue, method: String, args: List<RValue>): RValue? = when (fn) {
            is RValue.FuncV -> isolated { invokeFunc(textSpan, fn, args) }
            is RValue.ObjV -> {
                val found = fn.cls.classChain.firstNotNullOfOrNull { c ->
                    c.methods[method]?.firstOrNull { it.params.size == args.size && !it.isStatic && it.decl.hasBody }
                }?.decl ?: throw LibError("ClassCastException", "class ${fn.cls.name} cannot be cast to class java.util.function.${method}")
                run(fn.cls.dispatch(found), fn, args)
            }
            else -> throw LibError("NullPointerException", null)
        }

        override fun compare(comparator: RValue, a: RValue, b: RValue): Int {
            if (comparator is RValue.FuncV) return (isolated { invokeFunc(textSpan, comparator, listOf(a, b)) } as RValue.IntV).v
            comparator as? RValue.ObjV ?: throw LibError("NullPointerException", null)
            val method = comparator.cls.classChain.firstNotNullOfOrNull { c ->
                c.methods["compare"]?.firstOrNull { it.params.size == 2 && !it.isStatic && it.decl.hasBody }
            }?.decl ?: throw LibError("ClassCastException", "class ${comparator.cls.name} cannot be cast to class java.util.Comparator")
            return (run(method, comparator, listOf(a, b)) as RValue.IntV).v
        }
    }

    /**
     * Runs [block] (a call made while an expression is half worked out): the parts of the expression that is waiting for the
     * value are kept apart, because the method's own statements use `top` too, and put back afterwards.
     */
    private fun <T> isolated(block: () -> T): T {
        val outerSeen = seen
        val outerSkipped = skipped
        val outerIndexes = indexes
        seen = IdentityHashMap()
        skipped = IdentityHashMap()
        indexes = IdentityHashMap()
        try {
            return block()
        } finally {
            seen = outerSeen
            skipped = outerSkipped
            indexes = outerIndexes
        }
    }

    /** What `Object.toString()` gives for an object that does not write its own, or when `super.toString()` reaches it: `Name@hash`. */
    private fun objectDefaultText(v: RValue.ObjV): RValue {
        if (v.cls.isThrowable) return libEnv.text(throwableText(v))
        val hashCode = v.cls.find("hashCode", emptyList())
        val hash = if (hashCode == null) (v.heapId?.n ?: 0) * 31 else (isolated { invoke(textSpan, hashCode, v, emptyList()) } as RValue.IntV).v
        return libEnv.text(Format.defaultText(v, hash))
    }

    /** `toString()` of an object of the program, as `+` and `println` ask for it: the class's own if it wrote one, else `Name@hash`. */
    fun textOfObject(v: RValue.ObjV): String {
        val span = textSpan
        val own = v.cls.find("toString", emptyList())
        if (own != null) {
            return when (val result = isolated { invoke(span, own, v, emptyList()) }) {
                is RValue.StrV -> result.text
                else -> "null"
            }
        }
        if (v.cls.isThrowable) return throwableText(v)
        val hashCode = v.cls.find("hashCode", emptyList())
        val hash = if (hashCode == null) (v.heapId?.n ?: 0) * 31 else (isolated { invoke(span, hashCode, v, emptyList()) } as RValue.IntV).v
        return Format.defaultText(v, hash)
    }

    /** Evaluates one whole expression of a statement. */
    fun top(e: Expr): RValue {
        startStatement()
        return eval(e)
    }

    /** A new statement starts: nothing of the one before is left to show or to count as read. */
    private fun startStatement() {
        seen.clear()
        skipped.clear()
        indexes.clear()
        trace.clearReads()
    }

    /** The array a for-each loop goes through, evaluated once. A `null` array throws. */
    fun forEachArray(e: Expr): RValue.ArrayV {
        val value = top(e)
        if (value !is RValue.ArrayV) {
            val name = source.text(e.span)
            throwJava(
                e.span, "NullPointerException", "Cannot read the array length because $name is null.",
                Narrator.throwBecause("$name is null, so it has no elements", "NullPointerException"),
            )
        }
        return value
    }

    /** Notes that the step to come reads element [index] of [array]. */
    fun noteElementRead(array: RValue.ArrayV, index: Int) {
        trace.clearReads()
        trace.noteRead(Loc.Element(array.heapId!!, index))
    }

    /** The statement `x = ...;` or `x += ...;`. The caller emits the step. */
    fun topAssign(e: Expr.Assign): Written {
        startStatement()
        return assign(e)
    }

    /** The statement `i++;`. The caller emits the step. */
    fun topIncDec(e: Expr.IncDec): Written {
        startStatement()
        return incDec(e)
    }

    private val libEnv = LibEnv(machine, maxTextChars) { trace.textCut = true }.also { env ->
        env.probes = { map, key -> if (hashSteps && map.table is HashTable && map.table.kind == TableKind.HASH) StepProbe(map, key) else null }
        env.at = { span -> textSpan = span }
        // One value at one stage of a stream (rule 4.10): a step on the line the stage is written on.
        env.pipeStep = { p ->
            val id = (machine.toValue(p.pipe) as Value.Ref).id
            val input = machine.toValue(p.input)
            val output = p.output?.let { machine.toValue(it) }
            val narration = Narrator.pipe(p.action, p.name, Format.show(p.input), p.output?.let { Format.show(it) })
            trace.emit(Event.Pipe(id, p.stage, p.action, input, output), p.span, narration, line = p.span.startLine)
        }
    }

    /** Turns what a hash table does for one key into Hash steps, each on the line of the call (rule 4.9). */
    private inner class StepProbe(private val map: HashV, private val key: RValue) : Probe {
        private val table = map.table as HashTable
        private val shown = Format.show(key)
        private var hash = 0
        private var bucket = 0
        private var buckets = table.capacity
        private var looked = false

        private fun emit(phase: HashPhase, chainPos: Int?, narration: String) {
            trace.emit(Event.Hash(map.heapId!!, phase, machine.toValue(key), hash, bucket, chainPos), textSpan, narration)
        }

        override fun hashed(hash: Int) {
            this.hash = hash
            buckets = table.capacity
            bucket = hash and (buckets - 1)
            emit(HashPhase.HASH, null, Narrator.hashOf(shown, hash))
        }

        override fun indexed(bucket: Int) {
            this.bucket = bucket
            emit(HashPhase.INDEX, null, Narrator.hashIndex(hash, buckets, bucket))
        }

        override fun compared(position: Int, other: RValue, same: Boolean) {
            looked = true
            emit(HashPhase.COMPARE, position, Narrator.hashCompare(bucket, Format.show(other), shown, same))
        }

        override fun placed(position: Int) = emit(HashPhase.PLACE, position, Narrator.hashPlace(shown, bucket, !looked))

        override fun replaced(position: Int) = emit(HashPhase.REPLACE, position, Narrator.hashReplace(shown, map.setLike))

        override fun resized(buckets: Int) {
            val before = this.bucket
            this.bucket = buckets
            emit(HashPhase.RESIZE, null, Narrator.hashResize(buckets))
            this.bucket = before
        }
    }

    /** Turns a value into the type a variable or parameter has (boxing, unboxing, widening). [source] is the expression that gave it. */
    fun convert(v: RValue, to: JType, source: Expr): RValue =
        try {
            // A number or truth value put in an `Object` is boxed on the way.
            if (to == JType.OBJECT && v.isPrimitive) machine.box(v.jtype.boxed ?: v.jtype, v) else machine.convert(v, to)
        } catch (nothing: NullUnbox) {
            unboxFailed(source)
        }

    /** The conversion of an argument of a library method: what [convert] does, but a value put in an `Object` stays as it is. */
    private fun libConvert(v: RValue, to: JType, source: Expr): RValue =
        try {
            machine.convert(v, to)
        } catch (nothing: NullUnbox) {
            unboxFailed(source)
        }

    /** The value of a condition, which may be a `Boolean` object. */
    fun truth(v: RValue, source: Expr): Boolean =
        try {
            Arith.truth(v)
        } catch (nothing: NullUnbox) {
            unboxFailed(source)
        }

    private fun eval(e: Expr): RValue = when (e) {
        is Expr.Literal -> when (val c = e.constant) {
            null -> RValue.NullV
            is RValue.StrV -> machine.intern(c.text)
            else -> c
        }.also { seen[e] = it }
        is Expr.Name -> readName(e).also { seen[e] = it }
        is Expr.This -> (machine.receiver ?: error("this in static code")).also { seen[e] = it }
        is Expr.Super -> (machine.receiver ?: error("super in static code")).also { seen[e] = it }
        is Expr.InstanceOf -> {
            val v = eval(e.operand)
            RValue.BoolV(v !== RValue.NullV && isInstance(v, e.tested)).also { seen[e] = it }
        }
        is Expr.Paren -> eval(e.inner)
        is Expr.Unary -> {
            val operand = eval(e.operand)
            try {
                Arith.unary(e.op, operand)
            } catch (nothing: NullUnbox) {
                unboxFailed(e.operand)
            }.also { seen[e] = it }
        }
        // Kept for the narration's working, which shows what each operator gave.
        is Expr.Binary -> binary(e).also { seen[e] = it }
        is Expr.Conditional -> {
            val taken = if (truth(eval(e.condition), e.condition)) e.whenTrue else e.whenFalse
            convert(eval(taken), e.jtype, taken).also { seen[e] = it }
        }
        is Expr.Cast -> cast(e).also { seen[e] = it }
        is Expr.IncDec -> {
            val w = incDec(e)
            val name = w.name
            val narration = if (e.prefix) {
                Narrator.prefixInside(source.text(e.span), name, Format.show(w.new))
            } else {
                Narrator.postfixInside(source.text(e.span), name, Format.show(w.old!!), Format.show(w.new))
            }
            trace.emit(Event.Assign(w.loc, w.oldValue, w.newValue, e.op), e.span, narration)
            seen[e] = w.result
            w.result
        }
        is Expr.Assign -> {
            val w = assign(e)
            val narration = Narrator.assignInside(source.text(e.span), w.name, Format.show(w.new))
            trace.emit(Event.Assign(w.loc, w.oldValue, w.newValue, e.op), e.span, narration)
            seen[e] = w.result
            w.result
        }
        is Expr.Select -> selectValue(e).also { seen[e] = it }
        is Expr.Index -> index(e).also { seen[e] = it }
        is Expr.NewArray -> newArray(e).also { seen[e] = it }
        is Expr.NewObject -> newObject(e).also { seen[e] = it }
        is Expr.ArrayInit -> arrayList(e).also { seen[e] = it }
        is Expr.Call -> (if (e.method != null) userCall(e) else libCall(e)).also { seen[e] = it }
        is Expr.Lambda -> makeFunction(e).also { seen[e] = it }
        is Expr.MethodRef -> makeFunction(e.lambda ?: error("A method reference that was not checked")).also { seen[e] = it }
    }

    /** A lambda or method reference as a value (J11a): it keeps the values of the variables it uses and `this`; making it runs nothing. */
    private fun makeFunction(lambda: Expr.Lambda): RValue {
        val captured = lambda.captures.map { (outer, _) -> machine.peek(outer) ?: RValue.NullV }
        return RValue.FuncV(functionLabel(lambda), lambda.jtype, lambda, captured, machine.receiver)
    }

    /** `n -> n > 10`, or `(a, b) -> { ... }` for a body of statements: how a lambda is named in a narration line. */
    private fun functionLabel(lambda: Expr.Lambda): String {
        val params = source.text(lambda.paramsSpan)
        if (lambda.isReference) return source.text(lambda.span)
        val text = if (lambda.bodyExpr != null) source.text(lambda.span).replace(Regex("\\s+"), " ") else "$params -> { ... }"
        return if (text.length > 40) text.take(37) + "..." else text
    }

    /**
     * A call of a method of the program. The object it is called on comes first, then the arguments, left to right, turned into
     * the parameter types; only then is the object looked at (null throws). The method's own statements use `top` too, so the
     * parts of the expression that is waiting for the value are kept apart and put back afterwards.
     */
    private fun userCall(e: Expr.Call): RValue {
        val method = e.method!!
        val target = e.target
        // A static method has no object: `Main.add(1, 2)` names a class, which is not a value.
        val holder: RValue? = when {
            method.isStatic -> null
            target == null -> machine.receiver
            else -> eval(target)
        }
        val args = ArrayList<RValue>(e.args.size)
        for ((i, arg) in e.args.withIndex()) args.add(convert(eval(arg), method.paramTypes[i], arg))
        var receiver: RValue.ObjV? = null
        if (!method.isStatic) {
            // An interface of the program with one method, given a lambda: the lambda is what answers the call.
            if (holder is RValue.FuncV) return isolated { invokeFunc(e.span, holder, args) } ?: RValue.NullV
            if (holder !is RValue.ObjV) {
                val name = source.text(target!!.span)
                throwJava(
                    e.span, "NullPointerException", "Cannot call ${e.name}() because $name is null.",
                    Narrator.throwBecause("$name is null, so ${e.name}() has no object to work on", "NullPointerException"),
                )
            }
            receiver = holder
        }
        // `super.m()` runs the parent's version, not the object's own.
        val run = if (receiver != null && target !is Expr.Super) receiver.cls.dispatch(method) else method
        // A void method gives nothing; only a statement can call one, and it never looks at the value.
        return isolated { invoke(e.span, run, receiver, args) } ?: RValue.NullV
    }

    /** A call of a built-in method. The receiver comes first, then the arguments, left to right. */
    private fun libCall(e: Expr.Call): RValue {
        val method = e.lib ?: error("Not a value: ${source.text(e.span)}")
        // `toString()` written alone in a method of a class is a call on `this`.
        val receiver = if (method.isStatic) null else if (e.target == null) machine.receiver else eval(e.target)
        val args = ArrayList<RValue>(e.args.size)
        // The extra arguments of `String.format(String, Object...)` keep the kind they have.
        // A number put where an `Object` is wanted is boxed, so `o.equals(42)` asks an `Integer`; the other library methods keep what they are given.
        val convertArg: (RValue, JType, Expr) -> RValue = if (method.owner == "Object" || method.boxArgs) ::convert else ::libConvert
        for ((i, arg) in e.args.withIndex()) args.add(convertArg(eval(arg), method.params.getOrNull(i) ?: method.variadic!!, arg))
        if (receiver === RValue.NullV) {
            val target = source.text(e.target!!.span)
            val message = "Cannot call ${e.name}() because $target is null."
            throwJava(
                e.span, "NullPointerException", message,
                Narrator.throwBecause("$target is null, so ${e.name}() has nothing to work on", "NullPointerException"),
            )
        }
        // An object of the program that wrote its own `equals`, `hashCode` or `toString` answers with that.
        if ((method.owner == "Object" || method.owner == "Throwable") && receiver is RValue.ObjV) {
            // `super.toString()` looks from the parent up; any other call starts at the object's own class.
            val start = if (e.target is Expr.Super) e.target.from else receiver.cls
            val own = start?.find(method.name, method.params)
            if (own != null) return isolated { invoke(e.span, own, receiver, args) } ?: RValue.NullV
            if (e.target is Expr.Super && method.name == "toString") return objectDefaultText(receiver)
        }
        textSpan = e.span
        val result = try {
            method.run(libEnv, receiver, args)
        } catch (error: LibError) {
            throwJava(e.span, error.type, error.detail, Narrator.throwNotAllowed(renderCall(e, args), error.type))
        }
        if (method.changesArray) arrayChanged(e, method, args)
        if (method.changesBuilder) builderChanged(e, receiver as RValue.BuilderV, args)
        if (method.changesColl) collChanged(e, method, receiver, args, result)
        return result
    }

    /**
     * A call that changes a collection, or the iterator over one (`list.add(1)`, `map.put(k, v)`, `it.next()`,
     * `Collections.sort(list)`): one `Op` step wherever it stands in the expression (rule 4.6). For a hash table the step
     * carries what the table did (`Op.hash`).
     */
    private fun collChanged(e: Expr.Call, method: LibMethod, receiver: RValue?, args: List<RValue>, result: RValue) {
        val target = receiver ?: args[0]
        val ref = machine.toValue(target) as? Value.Ref ?: return
        val core = strip(e.target ?: e.args[0])
        val name = (core as? Expr.Name)?.name ?: source.text(core.span)
        val shown = args.map { Format.show(it) }
        val callee = if (receiver == null) "${(e.target as? Expr.Name)?.name ?: method.owner}.${e.name}" else "$name.${e.name}"
        val call = callee + "(" + shown.joinToString(", ") + ")"
        val gave = if (method.returns == JType.VOID) null else Format.show(result)
        val narration = Narrator.collChanged(
            method = e.name, call = call, args = shown, result = gave, name = name, now = Format.show(target),
            owner = (receiver as? SeqV)?.cls ?: (receiver as? HashV)?.cls ?: method.owner, hash = libEnv.hashInfo, isStatic = receiver == null,
        )
        val resultValue = if (method.returns == JType.VOID) null else machine.toValue(result)
        trace.emit(Event.Op(ref.id, e.name, args.map { machine.toValue(it) }, resultValue, libEnv.hashInfo), e.span, narration)
    }

    /** The collection a for-each loop goes through, evaluated once. A `null` collection throws. */
    fun forEachCollection(e: Expr): RValue {
        val value = top(e)
        if (value === RValue.NullV) {
            val name = source.text(e.span)
            throwJava(
                e.span, "NullPointerException", "Cannot call iterator() because $name is null.",
                Narrator.throwBecause("$name is null, so it has no values", "NullPointerException"),
            )
        }
        return value
    }

    /** Notes that the step to come reads box [index] of the list [seq]. */
    fun noteListRead(seq: SeqV, index: Int) {
        trace.clearReads()
        seq.heapId?.let { trace.noteRead(Loc.Element(it, index)) }
    }

    /** A collection method that throws (`next()` of a loop): the `Throw` step on [span]. */
    fun throwFromLibrary(span: Span, error: LibError, call: String): Nothing =
        throwJava(span, error.type, error.detail, Narrator.throwNotAllowed(call, error.type))

    /** `new String("hi")`, `new StringBuilder()`: the arguments left to right, then the constructor. The object reaches the heap with the statement's step. */
    private fun newObject(e: Expr.NewObject): RValue {
        e.cls?.let { return newUserObject(e, it) }
        val method = e.lib ?: error("Not a value: ${source.text(e.span)}")
        val args = ArrayList<RValue>(e.args.size)
        for ((i, arg) in e.args.withIndex()) args.add(libConvert(eval(arg), method.params[i], arg))
        return try {
            method.run(libEnv, null, args)
        } catch (error: LibError) {
            throwJava(e.span, error.type, error.detail, Narrator.throwNotAllowed("new ${e.name}(" + args.joinToString(", ") { Format.show(it) } + ")", error.type))
        }
    }

    /**
     * `new Counter("clicks")` (rule 4.5): the object is made first, with every field at its starting value, and the `New` step shows
     * it; then the arguments, left to right; then the constructor runs, or, for a class with none, the fields get their written
     * starting values.
     */
    private fun newUserObject(e: Expr.NewObject, cls: ClassInfo): RValue {
        if (cls.isLibrary) return newLibraryException(e, cls)
        val obj = machine.newObject(cls)
        trace.emit(Event.New(obj.heapId!!, cls.name), e.span, Narrator.created(cls.name))
        val ctor = e.ctor
        val args = ArrayList<RValue>(e.args.size)
        for ((i, arg) in e.args.withIndex()) args.add(convert(eval(arg), ctor!!.paramTypes[i], arg))
        isolated {
            if (ctor != null) invoke(e.span, ctor, obj, args) else implicitConstruct(obj, cls, e.span)
        }
        return obj
    }

    /**
     * `new IOException("disk full")` (J10): an exception class of the JDK. It appears on the heap with no step of its own (rule 4.5),
     * as a library collection does, holding its message.
     */
    private fun newLibraryException(e: Expr.NewObject, cls: ClassInfo): RValue {
        val args = ArrayList<RValue>(e.args.size)
        for ((i, arg) in e.args.withIndex()) args.add(convert(eval(arg), e.ctor!!.paramTypes[i], arg))
        val message = args.firstOrNull()
        // The message text reaches the heap before the exception object, as for one the library throws.
        message?.let { machine.toValue(it) }
        val obj = machine.newObject(cls)
        if (message != null) machine.storeField(obj, cls.instanceFields[0], message)
        return obj
    }

    /** `toString()` of an exception that writes none: `java.lang.IllegalStateException: boom`, or just the class when it has no message. */
    private fun throwableText(v: RValue.ObjV): String {
        val getter = v.cls.find("getMessage", emptyList())
        val message = if (getter != null) (isolated { invoke(textSpan, getter, v, emptyList()) } as? RValue.StrV)?.text else machine.messageOf(v)
        return v.cls.qualifiedName + (if (message != null) ": $message" else "")
    }

    /** A name used as a value: a variable, a static field, or a field of `this`. */
    private fun readName(e: Expr.Name): RValue {
        val symbol = e.symbol!!
        if (!symbol.isInstanceField) return machine.read(symbol)
        return readField(machine.receiver ?: error("A field of an object in static code"), symbol)
    }

    private fun readField(obj: RValue.ObjV, symbol: VarSymbol): RValue {
        trace.noteRead(machine.fieldLoc(obj, symbol))
        return obj.fields[symbol.slot]
    }

    /** `target.name` as a value: `array.length`, a static field, the field of an object, or a constant. */
    private fun selectValue(e: Expr.Select): RValue {
        if (e.isArrayLength) return arrayLength(e)
        val symbol = e.symbol ?: return e.constant ?: error("Not a value: ${source.text(e.span)}")
        if (symbol.isStatic) return machine.read(symbol)
        val holder = checkedObject(eval(e.target), e, "read")
        return readField(holder, symbol)
    }

    /** The object a field is looked up in; a `null` there throws NullPointerException. [verb] is `read` or `assign`. */
    private fun checkedObject(holder: RValue, select: Expr.Select, verb: String): RValue.ObjV {
        if (holder is RValue.ObjV) return holder
        val name = source.text(select.target.span)
        throwJava(
            select.span, "NullPointerException", "Cannot $verb field ${select.name} because $name is null.",
            Narrator.throwBecause("$name is null, so it has no field ${select.name}", "NullPointerException"),
        )
    }

    /** Is [v] an object that a variable of type [to] may hold (`instanceof`, casts)? `null` is not. */
    private fun isInstance(v: RValue, to: JType): Boolean = when {
        v === RValue.NullV -> false
        to == JType.OBJECT -> true
        to is JType.Obj -> v is RValue.ObjV && v.cls.isSubclassOf(to.info)
        else -> v.jtype == to
    }

    /** How a value is named when a cast fails: `a Dog`, `an Integer`. */
    private fun kindOf(v: RValue): String = kindOf(if (v is RValue.ObjV) v.cls.name else v.jtype.display)

    private fun kindOf(name: String): String = (if (name.first() in "AEIOU") "an " else "a ") + name

    /** `(Dog) animal`, `(Object) 5`, `(int) obj`, `(double) n`: a cast between objects is checked when it runs. */
    private fun cast(e: Expr.Cast): RValue {
        val v = eval(e.operand)
        val to = e.jtype
        val from = e.operand.jtype
        val fromObject = from == JType.OBJECT || from is JType.Obj
        when {
            fromObject && to.isReference -> {
                if (v !== RValue.NullV && !isInstance(v, to)) castFailed(e, v, to.display)
                return v
            }
            fromObject && to.boxed != null -> {
                val name = source.text(e.operand.span)
                if (v === RValue.NullV) {
                    throwJava(
                        e.span, "NullPointerException", "Cannot call ${to.display}Value() because $name is null.",
                        Narrator.throwBecause("$name is null, so it has no ${to.display} value", "NullPointerException"),
                    )
                }
                if (v is RValue.BoxV && v.jtype == to.boxed) return v.prim
                castFailed(e, v, to.boxed!!.display)
            }
        }
        return convert(v, to, e.operand)
    }

    private fun castFailed(e: Expr.Cast, v: RValue, target: String): Nothing {
        val name = source.text(e.operand.span)
        val held = if (v is RValue.ObjV) v.cls.name else v.jtype.display
        throwJava(
            e.span, "ClassCastException", "class $held cannot be cast to class $target",
            Narrator.throwBecause("$name holds ${kindOf(v)}, which is not ${kindOf(target)}", "ClassCastException"),
        )
    }

    /** What the narration calls the builder a call works on: its name, also for a chain `sb.append(a).append(b)`. */
    private fun receiverName(target: Expr?): String? {
        var core = target?.let { strip(it) }
        while (core is Expr.Call && core.lib?.changesBuilder == true) core = core.target?.let { strip(it) }
        return (core as? Expr.Name)?.name
    }

    /** The argument as the narration shows it: text in quotes, a `char[]` as the text it holds. */
    private fun shownArgument(v: RValue): String =
        if (v is RValue.ArrayV && v.jtype.element == JType.CHAR) Format.quote(v.elements.joinToString("") { (it as RValue.CharV).v.toString() }) else Format.show(v)

    /** `sb.append("d")` and the other calls that change a StringBuilder: one `Op` step each, wherever they stand (rule 4.6). */
    private fun builderChanged(e: Expr.Call, builder: RValue.BuilderV, args: List<RValue>) {
        val name = receiverName(e.target) ?: "The builder"
        val call = (receiverName(e.target) ?: source.text(e.target!!.span)) + "." + e.name + "(" + args.joinToString(", ") { shownArgument(it) } + ")"
        val narration = Narrator.builderChanged(e.name, call, args.map { shownArgument(it) }, name, Format.show(builder))
        trace.emit(Event.Op(builder.heapId, e.name, args.map { machine.toValue(it) }, null), e.span, narration)
    }

    /**
     * A call of a method of a String or StringBuilder that reads, and is a whole statement (`s.toUpperCase();`): nothing keeps
     * its value. It is a step of its own, which says so and that the receiver is unchanged (rule 4.6). [result] is what the
     * call gave. Any other call used as a statement makes no step here.
     */
    fun discardedCall(e: Expr.Call, result: RValue) {
        val method = e.lib ?: return
        if (method.isStatic || method.changesBuilder || method.changesArray) return
        if (method.owner != "String" && method.owner != "StringBuilder") return
        val receiver = valueOf(e.target!!) ?: return
        val target = machine.toValue(receiver) as? Value.Ref ?: return
        val name = (strip(e.target) as? Expr.Name)?.name
        val narration = Narrator.discarded(
            call = source.text(e.span),
            gave = Format.show(result),
            isNewText = result is RValue.StrV && result !== receiver && method.returns == JType.STRING,
            receiver = name,
            receiverShown = Format.show(receiver),
        )
        trace.emit(Event.Op(target.id, e.name, emptyList(), null), e.span, narration)
    }

    /** The values of the arguments of a call that is a statement of its own (`this(...)`), turned into the parameter types. */
    fun arguments(args: List<Expr>, types: List<JType>): List<RValue> {
        startStatement()
        return args.mapIndexed { i, arg -> convert(eval(arg), types[i], arg) }
    }

    /** The statement `System.out.printf(...)`: what it writes, as one text. */
    fun printfText(e: Expr.Call): String {
        startStatement()
        val values = e.args.map { eval(it) }
        textSpan = e.span
        return try {
            libEnv.clip(Printf.format(libEnv, values[0], StringLib.spread(values.drop(1))))
        } catch (error: LibError) {
            throwJava(e.span, error.type, error.detail, Narrator.throwNotAllowed(e.name + "(" + values.joinToString(", ") { Format.show(it) } + ")", error.type))
        }
    }

    /** `Arrays.sort(a)` and `Arrays.fill(a, 0)` change the array they are given: a step of their own (rule 4.6). */
    private fun arrayChanged(e: Expr.Call, method: LibMethod, args: List<RValue>) {
        val array = args[0] as RValue.ArrayV
        val call = source.text(e.span)
        val narration = if (method.name == "sort") {
            Narrator.arraySorted(call, Format.show(array))
        } else {
            Narrator.arrayFilled(call, Format.show(args[1]), Format.show(array))
        }
        trace.emit(Event.Op(array.heapId, method.name, args.drop(1).map { machine.toValue(it) }, null), e.span, narration)
    }

    /** The call with its argument values filled in: `Integer.parseInt("abc")`. */
    private fun renderCall(e: Expr.Call, args: List<RValue>): String {
        val callee = source.text(Span(e.span.startLine, e.span.startCol, e.nameSpan.endLine, e.nameSpan.endCol))
        return callee + "(" + args.joinToString(", ") { Format.show(it) } + ")"
    }

    private fun binary(e: Expr.Binary): RValue {
        if (e.op == "&&" || e.op == "||") {
            val left = truth(eval(e.left), e.left)
            // `&&` stops at false, `||` stops at true.
            if (left == (e.op == "||")) {
                skipped[e] = true
                return RValue.BoolV(left)
            }
            return RValue.BoolV(truth(eval(e.right), e.right))
        }
        val left = eval(e.left)
        val right = eval(e.right)
        if (e.jtype == JType.STRING && e.op == "+") {
            val text = join(left, right, e.span)
            // A constant expression is one shared object, like a literal.
            return if (e.constant != null) machine.intern(text) else RValue.StrV(text, interned = false)
        }
        return try {
            Arith.binary(e.op, left, right)
        } catch (zero: DivideByZero) {
            throwDivideByZero(e.span, render(e))
        } catch (nothing: NullUnbox) {
            unboxFailed(if (left === RValue.NullV) e.left else e.right)
        }
    }

    /**
     * `+` on text. A String never grows past the limit: a longer result is cut there, like output
     * at its limit, and the run stops at the step that shows it. Without this a loop that doubles
     * a String (`s += s;`) would use up the device's memory long before the step limit.
     */
    private fun join(left: RValue, right: RValue, at: Span): String {
        textSpan = at
        val a = Format.text(left)
        val b = Format.text(right)
        if (a.length.toLong() + b.length <= maxTextChars) return a + b
        trace.textCut = true
        return if (a.length >= maxTextChars) a.take(maxTextChars) else a + b.take(maxTextChars - a.length)
    }

    private fun incDec(e: Expr.IncDec): Written {
        val element = e.target as? Expr.Index
        if (element != null) return incDecElement(e, element)
        if (isObjectField(e.target)) return incDecField(e)
        val symbol = symbolOf(e.target)
        val old = machine.read(symbol)
        // The sum is cast back to the variable's type: a byte at 127 becomes -128, an Integer gets a new object.
        val new = convert(Arith.cast(sumWithOne(e, old), symbol.type.prim), symbol.type, e.target)
        val (loc, before, after) = machine.assign(symbol, new)
        return Written(symbol.name, loc, before, after, old, new, result = if (e.prefix) new else old)
    }

    private fun sumWithOne(e: Expr.IncDec, old: RValue): RValue =
        try {
            Arith.binary(if (e.op == "++") "+" else "-", old, RValue.IntV(1))
        } catch (nothing: NullUnbox) {
            unboxFailed(e.target)
        }

    private fun assign(e: Expr.Assign): Written {
        val element = e.target as? Expr.Index
        if (element != null) return assignElement(e, element)
        if (isObjectField(e.target)) return assignField(e)
        val symbol = symbolOf(e.target)
        if (e.op == "=") {
            val new = convert(eval(e.value), symbol.type, e.value)
            val old = machine.peek(symbol)
            val (loc, before, after) = machine.assign(symbol, new)
            return Written(symbol.name, loc, before, after, old, new, result = new)
        }
        // The variable is read before the right side runs: in `k += k++` the left k is the old one.
        val left = machine.read(symbol)
        val right = eval(e.value)
        val op = e.op.dropLast(1)
        val new = if (symbol.type == JType.STRING) {
            RValue.StrV(join(left, right, e.span), interned = false)
        } else {
            try {
                // Compound assignment casts the result back to the variable's type.
                machine.convert(Arith.cast(Arith.binary(op, left, right), symbol.type.prim), symbol.type)
            } catch (zero: DivideByZero) {
                throwDivideByZero(e.span, "${Format.show(left)} $op ${Format.show(right)}")
            } catch (nothing: NullUnbox) {
                unboxFailed(if (left === RValue.NullV) e.target else e.value)
            }
        }
        // The right side may have changed the variable meanwhile, as k++ does in `k += k++`.
        val old = machine.peek(symbol)
        val (loc, before, after) = machine.assign(symbol, new)
        return Written(symbol.name, loc, before, after, old, new, result = new, operand = right)
    }

    // ---- Fields of objects (J8a) ----

    /** True for `count`, `this.count` and `c.count` when they name a field of an object (not a static field, not a variable). */
    private fun isObjectField(target: Expr): Boolean =
        ((target as? Expr.Name)?.symbol ?: (target as? Expr.Select)?.symbol)?.isInstanceField == true

    /** What the narration calls the field: `this.label` for a bare name, the source text for `c.count`. */
    private fun fieldName(target: Expr): String = if (target is Expr.Name) "this.${target.name}" else source.text(target.span)

    /** The object a field target names, before it is looked at: `this` for a bare name, the value in front of the dot otherwise. */
    private fun holderValue(target: Expr): RValue =
        if (target is Expr.Select) eval(target.target) else (machine.receiver ?: error("A field of an object in static code"))

    private fun lookedAt(holder: RValue, target: Expr, verb: String): RValue.ObjV =
        if (target is Expr.Select) checkedObject(holder, target, verb) else holder as RValue.ObjV

    /** `c.count = value;` The object first, then the value; only then is the object looked at (JLS 15.26.1). */
    private fun assignField(e: Expr.Assign): Written {
        val symbol = symbolOf(e.target)
        val holder = holderValue(e.target)
        if (e.op == "=") {
            val new = convert(eval(e.value), symbol.type, e.value)
            val obj = lookedAt(holder, e.target, "assign")
            val old = obj.fields[symbol.slot]
            val (loc, before, after) = machine.storeField(obj, symbol, new)
            return Written(fieldName(e.target), loc, before, after, old, new, result = new)
        }
        // `c.count += value`: the object is looked at first, and the field is read before the right side runs.
        val obj = lookedAt(holder, e.target, "read")
        val left = readField(obj, symbol)
        val right = eval(e.value)
        val op = e.op.dropLast(1)
        val new = if (symbol.type == JType.STRING) {
            RValue.StrV(join(left, right, e.span), interned = false)
        } else {
            try {
                machine.convert(Arith.cast(Arith.binary(op, left, right), symbol.type.prim), symbol.type)
            } catch (zero: DivideByZero) {
                throwDivideByZero(e.span, "${Format.show(left)} $op ${Format.show(right)}")
            } catch (nothing: NullUnbox) {
                unboxFailed(if (left === RValue.NullV) e.target else e.value)
            }
        }
        val (loc, before, after) = machine.storeField(obj, symbol, new)
        return Written(fieldName(e.target), loc, before, after, left, new, result = new, operand = right)
    }

    /** `c.count++` and friends. */
    private fun incDecField(e: Expr.IncDec): Written {
        val symbol = symbolOf(e.target)
        val obj = lookedAt(holderValue(e.target), e.target, "read")
        val old = readField(obj, symbol)
        val new = convert(Arith.cast(sumWithOne(e, old), symbol.type.prim), symbol.type, e.target)
        val (loc, before, after) = machine.storeField(obj, symbol, new)
        return Written(fieldName(e.target), loc, before, after, old, new, result = if (e.prefix) new else old)
    }

    // ---- Arrays (J6) ----

    /** The `int` an index or a size gives: a `char`, `short`, `byte` or `Integer` is turned into one first. */
    private fun intOf(e: Expr): Int {
        val v = eval(e)
        return try {
            (Arith.cast(Arith.unbox(v), JType.INT) as RValue.IntV).v
        } catch (nothing: NullUnbox) {
            unboxFailed(e)
        }
    }

    /** `a`, `a[2]`, `m[1][2]`: a place in an array as the narration names it, with the indexes that were used. */
    private fun placeName(e: Expr): String {
        val core = strip(e)
        if (core is Expr.Index) {
            val at = indexes[core]
            if (at != null) return placeName(core.array) + "[" + at + "]"
        }
        return source.text(core.span)
    }

    /** The array to work on, after the checks Java makes: not null, and the index inside it. [verb] is `load from` or `store to`. */
    private fun checkedArray(array: RValue, place: Expr.Index, at: Int, verb: String): RValue.ArrayV {
        val name = source.text(place.array.span)
        if (array !is RValue.ArrayV) {
            val element = (place.array.jtype as? JType.Arr)?.element
            val kind = if (element != null && !element.isReference) "${element.display} array" else "object array"
            throwJava(
                place.span, "NullPointerException", "Cannot $verb $kind because $name is null.",
                Narrator.throwBecause("$name is null, so it has no elements", "NullPointerException"),
            )
        }
        if (at < 0 || at >= array.elements.size) {
            throwJava(
                place.span, "ArrayIndexOutOfBoundsException", "Index $at out of bounds for length ${array.elements.size}",
                Narrator.outOfBounds(placeName(place.array) + "[" + at + "]", placeName(place.array), array.elements.size),
            )
        }
        return array
    }

    private fun index(e: Expr.Index): RValue {
        val array = eval(e.array)
        val at = intOf(e.index)
        val checked = checkedArray(array, e, at, "load from")
        indexes[e] = at
        trace.noteRead(Loc.Element(checked.heapId!!, at))
        return checked.elements[at]
    }

    private fun arrayLength(e: Expr.Select): RValue {
        val array = eval(e.target)
        if (array !is RValue.ArrayV) {
            val name = source.text(e.target.span)
            throwJava(
                e.span, "NullPointerException", "Cannot read the array length because $name is null.",
                Narrator.throwBecause("$name is null, so it has no length", "NullPointerException"),
            )
        }
        return RValue.IntV(array.elements.size)
    }

    /** `a[i] = value;` Array and index first, then the value; only then is the array looked at (JLS 15.26.1). */
    private fun assignElement(e: Expr.Assign, target: Expr.Index): Written {
        val array = eval(target.array)
        val at = intOf(target.index)
        val type = target.jtype
        if (e.op == "=") {
            val new = convert(eval(e.value), type, e.value)
            val checked = checkedArray(array, target, at, "store to")
            indexes[target] = at
            val old = checked.elements[at]
            val (loc, before, after) = machine.storeElement(checked, at, new)
            return Written(placeName(target), loc, before, after, old, new, result = new)
        }
        // `a[i] += value`: the array is looked at first, and the element is read before the right side runs.
        val checked = checkedArray(array, target, at, "load from")
        indexes[target] = at
        trace.noteRead(Loc.Element(checked.heapId!!, at))
        val left = checked.elements[at]
        val right = eval(e.value)
        val op = e.op.dropLast(1)
        val new = if (type == JType.STRING) {
            RValue.StrV(join(left, right, e.span), interned = false)
        } else {
            try {
                machine.convert(Arith.cast(Arith.binary(op, left, right), type.prim), type)
            } catch (zero: DivideByZero) {
                throwDivideByZero(e.span, "${Format.show(left)} $op ${Format.show(right)}")
            } catch (nothing: NullUnbox) {
                unboxFailed(if (left === RValue.NullV) target else e.value)
            }
        }
        val (loc, before, after) = machine.storeElement(checked, at, new)
        return Written(placeName(target), loc, before, after, left, new, result = new, operand = right)
    }

    /** `a[i]++` and friends. */
    private fun incDecElement(e: Expr.IncDec, target: Expr.Index): Written {
        val array = eval(target.array)
        val at = intOf(target.index)
        val checked = checkedArray(array, target, at, "load from")
        indexes[target] = at
        trace.noteRead(Loc.Element(checked.heapId!!, at))
        val old = checked.elements[at]
        val type = target.jtype
        val new = convert(Arith.cast(sumWithOne(e, old), type.prim), type, target)
        val (loc, before, after) = machine.storeElement(checked, at, new)
        return Written(placeName(target), loc, before, after, old, new, result = if (e.prefix) new else old)
    }

    /** `new int[3]`, `new int[2][3]`, `new int[]{1, 2}`. */
    private fun newArray(e: Expr.NewArray): RValue {
        e.init?.let { return arrayList(it) }
        val sizes = e.dims.map { intOf(it) }
        for (size in sizes) {
            if (size < 0) {
                throwJava(
                    e.span, "NegativeArraySizeException", size.toString(),
                    Narrator.throwNotAllowed("An array of $size elements", "NegativeArraySizeException"),
                )
            }
        }
        return make(e.jtype as JType.Arr, sizes, 0)
    }

    /** An array of `sizes[level]` elements; below the last size given the elements are null (`new int[3][]`) or arrays of their own. */
    private fun make(type: JType.Arr, sizes: List<Int>, level: Int): RValue.ArrayV {
        val size = sizes[level]
        machine.reserve(size)
        val elementType = type.element
        val elements: Array<RValue> =
            if (level + 1 < sizes.size) Array(size) { make(elementType as JType.Arr, sizes, level + 1) }
            else Array(size) { machine.defaultValue(elementType) }
        return machine.newArray(type, elements)
    }

    /** `{1, 2, 3}`: each element is worked out in order and turned into the element type. */
    private fun arrayList(e: Expr.ArrayInit): RValue {
        val type = e.jtype as JType.Arr
        machine.reserve(e.elements.size)
        val values = ArrayList<RValue>(e.elements.size)
        for (item in e.elements) {
            values.add(if (item is Expr.ArrayInit) arrayList(item) else convert(eval(item), type.element, item))
        }
        return machine.newArray(type, values.toTypedArray())
    }

    /** The variable or static field an assignment or `++` writes to. */
    private fun symbolOf(target: Expr): VarSymbol = (target as? Expr.Name)?.symbol ?: (target as Expr.Select).symbol!!

    private fun throwDivideByZero(span: Span, evaluated: String): Nothing =
        throwJava(span, "ArithmeticException", "/ by zero", Narrator.throwNotAllowed(evaluated, "ArithmeticException"))

    /** A wrapper that is `null` was needed as a number or a truth value. [source] is the expression that gave it. */
    private fun unboxFailed(source: Expr): Nothing {
        val text = this.source.text(source.span)
        val method = when (source.jtype) {
            JType.INTEGER -> "intValue"
            JType.LONG_BOX -> "longValue"
            JType.DOUBLE_BOX -> "doubleValue"
            JType.CHARACTER -> "charValue"
            else -> "booleanValue"
        }
        val type = "NullPointerException"
        throwJava(
            source.span, type, "Cannot call $method() because $text is null.",
            Narrator.throwBecause("$text is null, so it has no ${source.jtype.prim.display} value", type),
        )
    }

    /** Creates the exception, records the `Throw` step and starts the unwinding. [message] is null for an exception that has none. */
    fun throwJava(span: Span, type: String, message: String?, narration: String): Nothing {
        val error = machine.newException(type, message)
        trace.emit(Event.Throw(error.heapId!!, type, message), span, narration)
        throw JavaThrow(error, message, span)
    }

    // ---- Text for narration and for Condition events ----

    /** True when the expression is a calculation worth telling: it has an operator. */
    fun isCalculation(e: Expr): Boolean = when (val core = strip(e)) {
        is Expr.Binary, is Expr.Conditional, is Expr.Cast -> true
        is Expr.Call -> core.lib != null
        is Expr.Unary -> strip(core.operand) !is Expr.Literal
        else -> false
    }

    /** The source text, the text with values filled in, and the result, of the expression just evaluated. */
    fun calc(e: Expr, result: RValue): Calc = Calc(source.text(e.span), render(e), Format.show(result))

    /** The first sentence for a value: a calculation, or a skipped right side (N15), or nothing. */
    fun explainValue(e: Expr, result: RValue): Explain? {
        shortCircuit(e)?.let { return Explain(it) }
        // `a[i]` is `a[2]`, which is 15: the index the name stands for, then the value.
        val core = strip(e)
        if (core is Expr.Index && indexes.containsKey(core)) {
            return Explain(Narrator.calc(Calc(source.text(core.span), placeName(core), Format.show(result))))
        }
        identity(e, result)?.let { return Explain(it) }
        if (!isCalculation(e)) return null
        val calc = calc(e, result)
        return Explain(Narrator.calc(calc), working(e)?.let { Narrator.working(calc.text, it, calc.result, test = false) }.orEmpty())
    }

    /** The first sentence for a condition. */
    fun explainTest(e: Expr, result: RValue): Explain {
        shortCircuit(e)?.let { return Explain(it) }
        // `while (true)`: "true is true" would say nothing.
        if (strip(e) is Expr.Literal && result is RValue.BoolV) return Explain(Narrator.constantTest(result.v))
        identity(e, result)?.let { return Explain(it) }
        val calc = calc(e, result)
        return Explain(Narrator.test(calc), working(e)?.let { Narrator.working(calc.text, it, calc.result, test = true) }.orEmpty())
    }

    /**
     * `==` or `!=` between two objects (N33 of INTERPRETER_SPEC section 5): whether both sides are the same
     * object. Null for any other expression, and when a side is `null`.
     */
    private fun identity(e: Expr, result: RValue): String? {
        val core = strip(e)
        if (core !is Expr.Binary || (core.op != "==" && core.op != "!=")) return null
        if (!core.left.jtype.isReference || !core.right.jtype.isReference) return null
        val left = valueOf(core.left) ?: return null
        val right = valueOf(core.right) ?: return null
        if (left === RValue.NullV || right === RValue.NullV || result !is RValue.BoolV) return null
        val leftClass = left.jtype.display
        val className = leftClass.takeIf { it == right.jtype.display }
        val l = strip(core.left)
        val r = strip(core.right)
        val names = if (l is Expr.Name && r is Expr.Name) l.name to r.name else null
        return Narrator.identity(source.text(core.span), result.v, same = left === right, className = className, names = names)
    }

    /** The value a part gave; a part in brackets gave the value of what it holds. */
    private fun valueOf(e: Expr): RValue? = seen[strip(e)]

    /**
     * Java's working of an expression with two or more arithmetic or comparison operators
     * (N34 of INTERPRETER_SPEC section 5): the expression with the values filled in, then again after each
     * operator, in the order Java applies them (left side, right side, then the operator). The
     * last step, the result, is not in the list. Null for an expression that has fewer such
     * operators, or anything else in it: `&&`, `||`, `!`, `?:`, `++`, `--`, an assignment, a call,
     * text joined with `+`, or `==` between two objects.
     */
    fun working(e: Expr): List<String>? {
        val core = strip(e)
        val order = ArrayList<Expr>()
        if (!collectSteps(core, order)) return null
        if (order.count { it is Expr.Binary } < 2) return null
        val reduced = java.util.Collections.newSetFromMap(IdentityHashMap<Expr, Boolean>())
        val steps = arrayListOf(renderStep(core, reduced))
        for (op in order.dropLast(1)) {
            reduced.add(op)
            val step = renderStep(core, reduced)
            // `-x` turns into the same text as before (`-3`): no new step.
            if (step != steps.last()) steps.add(step)
        }
        return steps
    }

    /** Adds the operators of [e] to [order] in the order Java applies them. False when [e] has something the working does not show. */
    private fun collectSteps(e: Expr, order: MutableList<Expr>): Boolean = when (e) {
        is Expr.Literal, is Expr.Name, is Expr.Select, is Expr.Index -> seen.containsKey(e)
        is Expr.Paren -> collectSteps(e.inner, order)
        // A cast shows the value it gave; what is inside it is not worked out step by step.
        is Expr.Cast -> seen.containsKey(e) && collectSteps(e.operand, ArrayList())
        is Expr.Unary -> (e.op == "-" || e.op == "+") && seen.containsKey(e) && collectSteps(e.operand, order) && order.add(e)
        is Expr.Binary -> e.op in WORKING_OPS && e.jtype != JType.STRING && seen.containsKey(e) &&
            !(e.op in setOf("==", "!=") && e.left.jtype.isReference && e.right.jtype.isReference) &&
            collectSteps(e.left, order) && collectSteps(e.right, order) && order.add(e)
        else -> false
    }

    /** [e] written out with every part in [reduced] replaced by the value it gave. */
    private fun renderStep(e: Expr, reduced: Set<Expr>): String = when {
        e in reduced -> Format.show(seen[e]!!)
        e is Expr.Paren -> {
            val inner = renderStep(e.inner, reduced)
            val core = strip(e.inner)
            // Brackets go when what they hold has become one value.
            if (core in reduced || (core !is Expr.Binary && core !is Expr.Unary)) inner else "($inner)"
        }
        e is Expr.Unary -> {
            val operand = renderStep(e.operand, reduced)
            if (operand.startsWith(e.op)) e.op + " " + operand else e.op + operand
        }
        e is Expr.Binary -> renderStep(e.left, reduced) + " " + e.op + " " + renderStep(e.right, reduced)
        else -> render(e)
    }

    private fun shortCircuit(e: Expr): String? {
        val core = strip(e)
        if (core !is Expr.Binary || skipped[core] != true) return null
        return Narrator.shortCircuit(source.text(core.left.span), core.op, leftResult = core.op == "||")
    }

    /** The expression with every value that was read written in place of its name: `3 <= 5`. */
    fun render(e: Expr): String = when (e) {
        is Expr.Literal -> e.text
        is Expr.Name -> seen[e]?.let { Format.show(it) } ?: e.name
        // Brackets stay around a calculation; around a single value they would only be noise.
        is Expr.Paren -> if (e.inner is Expr.Binary || e.inner is Expr.Unary) "(" + render(e.inner) + ")" else render(e.inner)
        is Expr.Unary -> {
            val operand = render(e.operand)
            // `- -5` must not turn into `--5`.
            if (operand.startsWith(e.op)) e.op + " " + operand else e.op + operand
        }
        is Expr.Binary -> render(e.left) + " " + e.op + " " + render(e.right)
        // Parts that are not plain names show the value they gave, or their source when they never ran.
        else -> seen[e]?.let { Format.show(it) } ?: source.text(e.span)
    }

    private companion object {
        /** The operators whose working is shown step by step. */
        val WORKING_OPS = setOf("+", "-", "*", "/", "%", "<", "<=", ">", ">=", "==", "!=")
    }

    private fun strip(e: Expr): Expr {
        var core = e
        while (core is Expr.Paren) core = core.inner
        return core
    }
}
