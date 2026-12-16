package com.javavisual.interp.java.eval

import com.javavisual.interp.java.check.ClassInfo
import com.javavisual.interp.java.check.ExceptionClasses
import com.javavisual.trace.Handler
import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.check.VarSymbol
import com.javavisual.interp.java.lib.Format
import com.javavisual.interp.java.lib.HashTable
import com.javavisual.interp.java.lib.MapTable
import com.javavisual.interp.java.lib.TableKind
import com.javavisual.trace.MapEntry
import com.javavisual.trace.MapObj
import com.javavisual.trace.ArrayObj
import com.javavisual.trace.BoxObj
import com.javavisual.trace.BuilderObj
import com.javavisual.trace.Frame
import com.javavisual.trace.FuncObj
import com.javavisual.trace.FrameState
import com.javavisual.trace.HeapId
import com.javavisual.trace.HashObj
import com.javavisual.trace.HeapObject
import com.javavisual.trace.LimitKind
import com.javavisual.trace.Loc
import com.javavisual.trace.LoopPos
import com.javavisual.trace.PipeObj
import com.javavisual.trace.RecordObj
import com.javavisual.trace.SeqKind
import com.javavisual.trace.SeqObj
import com.javavisual.trace.Scope
import com.javavisual.trace.ScopeKind
import com.javavisual.trace.StaticScope
import com.javavisual.trace.TextObj
import com.javavisual.trace.Value
import com.javavisual.trace.Variable
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentHashMapOf
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList

/**
 * The state of the running program. Frames, scopes and the heap are persistent collections:
 * a change makes a new version and leaves the old one untouched, so every step of the trace
 * can keep the version it saw without copying anything.
 */
internal class Machine {
    var frames: PersistentList<Frame> = persistentListOf()
        private set
    var heap: PersistentMap<HeapId, HeapObject> = persistentHashMapOf()
        private set
    var statics: PersistentList<StaticScope> = persistentListOf()
        private set
    val out = StringBuilder()

    /** The values of the static fields, by slot. */
    private val staticValues = ArrayList<RValue?>()

    private val running = ArrayList<RFrame>()
    private val internTable = HashMap<String, RValue.StrV>()
    private var nextFrameId = 0
    private var nextScopeId = 0
    private var nextHeapId = 1

    /** The evaluator's side of one frame: values in Kotlin's own types, by variable slot. */
    private class RFrame(slotCount: Int, var receiver: RValue.ObjV?) {
        val values = arrayOfNulls<RValue>(slotCount)

        /** For each slot: index of the scope its variable is shown in, or -1 while it is not declared. */
        val scopeOf = IntArray(slotCount) { -1 }

        /** For each open scope: the slots declared in it. */
        val slotsByScope = ArrayList<ArrayList<Int>>()
    }

    private val top: Frame get() = frames.last()
    private val rtop: RFrame get() = running.last()

    val frameId: Int get() = top.id

    /** `this` of the running frame; null in static code. */
    val receiver: RValue.ObjV? get() = rtop.receiver

    val frameName: String get() = top.name

    // ---- Frames and scopes ----

    /** A call: the caller waits, and the new frame is the one that runs. */
    fun pushFrame(name: String, line: Int, slotCount: Int, receiver: RValue.ObjV? = null) {
        if (frames.isNotEmpty()) replaceTop(top.copy(state = FrameState.WAITING))
        val frame = Frame(
            id = nextFrameId++,
            parentId = frames.lastOrNull()?.id,
            name = name,
            line = line,
            receiver = receiver?.heapId,
            scopes = persistentListOf(Scope(nextScopeId++, ScopeKind.PARAMETERS, persistentListOf())),
            loops = persistentListOf(),
            handlers = persistentListOf(),
            state = FrameState.RUNNING,
        )
        frames = frames.add(frame)
        running.add(RFrame(slotCount, receiver).also { it.slotsByScope.add(ArrayList()) })
    }

    /** The frame goes away: the caller runs again. */
    fun popFrame() {
        frames = frames.removeAt(frames.lastIndex)
        running.removeAt(running.lastIndex)
        if (frames.isNotEmpty()) replaceTop(top.copy(state = FrameState.RUNNING))
    }

    /** The frame is on its `Return` step: it is still on the stack, with what it gives back. */
    fun setReturning(value: Value?) {
        replaceTop(top.copy(state = FrameState.RETURNING, returnValue = value))
    }

    /** The name of the frame below the running one: who gets the value back. */
    val callerName: String? get() = frames.getOrNull(frames.size - 2)?.name

    val scopeDepth: Int get() = top.scopes.size

    fun pushScope(kind: ScopeKind) {
        replaceTop(top.copy(scopes = top.scopes.toPersistentList().add(Scope(nextScopeId++, kind, persistentListOf()))))
        rtop.slotsByScope.add(ArrayList())
    }

    fun popScope() {
        val scopes = top.scopes.toPersistentList()
        replaceTop(top.copy(scopes = scopes.removeAt(scopes.lastIndex)))
        val frame = rtop
        for (slot in frame.slotsByScope.removeAt(frame.slotsByScope.lastIndex)) {
            frame.scopeOf[slot] = -1
            frame.values[slot] = null
        }
    }

    /** Closes scopes until [depth] are left. Used when `break` or `continue` leaves nested blocks at once. */
    fun popScopesTo(depth: Int) {
        while (scopeDepth > depth) popScope()
    }

    fun setLine(line: Int) {
        if (top.line != line) replaceTop(top.copy(line = line))
    }

    fun setState(state: FrameState) {
        replaceTop(top.copy(state = state))
    }

    // ---- Loop positions ----

    /** How many loops the executing frame is inside. */
    val loopDepth: Int get() = top.loops.size

    /** Entering a loop: it becomes the innermost one. */
    fun pushLoop(pos: LoopPos) {
        replaceTop(top.copy(loops = top.loops.toPersistentList().add(pos)))
    }

    /** The innermost loop moves on: another part, another round. */
    fun setLoop(pos: LoopPos) {
        val loops = top.loops.toPersistentList()
        replaceTop(top.copy(loops = loops.set(loops.lastIndex, pos)))
    }

    // ---- Try statements (J10) ----

    /** How many `try` statements the executing frame is inside. */
    val handlerDepth: Int get() = top.handlers.size

    /** Entering a `try`: it becomes the innermost one. */
    fun pushHandler(handler: Handler) {
        replaceTop(top.copy(handlers = top.handlers.toPersistentList().add(handler)))
    }

    /** The `try` at [index] changes what it still guards (a `catch` has started: only its `finally` is left). */
    fun setHandler(index: Int, handler: Handler) {
        replaceTop(top.copy(handlers = top.handlers.toPersistentList().set(index, handler)))
    }

    /** Leaves `try` statements until [depth] are left. */
    fun popHandlersTo(depth: Int) {
        var handlers = top.handlers.toPersistentList()
        if (handlers.size <= depth) return
        while (handlers.size > depth) handlers = handlers.removeAt(handlers.lastIndex)
        replaceTop(top.copy(handlers = handlers))
    }

    /** A `finally` starts after a `return`: the frame runs again, with no value on its way out. */
    fun setRunning() {
        replaceTop(top.copy(state = FrameState.RUNNING, returnValue = null))
    }

    /** Leaves loops until [depth] are left. A labeled `break` leaves several at once. */
    fun popLoopsTo(depth: Int) {
        var loops = top.loops.toPersistentList()
        if (loops.size <= depth) return
        while (loops.size > depth) loops = loops.removeAt(loops.lastIndex)
        replaceTop(top.copy(loops = loops))
    }

    private fun replaceTop(frame: Frame) {
        frames = frames.set(frames.lastIndex, frame)
    }

    // ---- Variables ----

    fun read(symbol: VarSymbol): RValue =
        peek(symbol) ?: error("${symbol.name} is read before it has a value")

    /** The current value, or null when the variable has none yet. */
    fun peek(symbol: VarSymbol): RValue? = if (symbol.isStatic) staticValues.getOrNull(symbol.slot) else rtop.values[symbol.slot]

    /** A static field gets its first value, before the program starts. */
    fun declareStatic(owner: String, symbol: VarSymbol, value: RValue) {
        while (staticValues.size <= symbol.slot) staticValues.add(null)
        staticValues[symbol.slot] = value
        val variable = Variable(symbol.name, symbol.type.display, toValue(value), symbol.declLine, symbol.isFinal)
        val index = statics.indexOfFirst { it.owner == owner }
        statics = if (index < 0) {
            statics.add(StaticScope(owner, persistentListOf(variable)))
        } else {
            statics.set(index, statics[index].copy(variables = statics[index].variables.toPersistentList().add(variable)))
        }
    }

    /** Adds a variable to the innermost scope. `value == null`: declared without a value. */
    fun declare(symbol: VarSymbol, value: RValue?): Pair<Loc.Local, Value> {
        val shown = if (value == null) Value.Unset else toValue(value)
        val index = top.scopes.lastIndex
        val scope = top.scopes[index]
        val variable = Variable(symbol.name, symbol.type.display, shown, symbol.declLine, symbol.isFinal)
        replaceScope(index, scope.copy(variables = scope.variables.toPersistentList().add(variable)))
        val frame = rtop
        frame.values[symbol.slot] = value
        frame.scopeOf[symbol.slot] = index
        frame.slotsByScope[index].add(symbol.slot)
        return Loc.Local(top.id, scope.id, symbol.name) to shown
    }

    /** Stores a value. Gives back where it went, what was there before and what is there now. */
    fun assign(symbol: VarSymbol, value: RValue): Triple<Loc, Value, Value> {
        if (symbol.isStatic) return assignStatic(symbol, value)
        val frame = rtop
        if (frame.scopeOf[symbol.slot] < 0) {
            // A switch jumped over the declaration. The variable exists; show it from now on.
            declare(symbol, null)
        }
        val index = frame.scopeOf[symbol.slot]
        val scope = top.scopes[index]
        val position = scope.variables.indexOfLast { it.name == symbol.name }
        val old = scope.variables[position]
        val shown = toValue(value)
        replaceScope(index, scope.copy(variables = scope.variables.toPersistentList().set(position, old.copy(value = shown))))
        frame.values[symbol.slot] = value
        return Triple(Loc.Local(top.id, scope.id, symbol.name), old.value, shown)
    }

    private fun assignStatic(symbol: VarSymbol, value: RValue): Triple<Loc, Value, Value> {
        val ownerName = symbol.owner?.name
        val owner = statics.first { scope -> scope.variables.any { it.name == symbol.name } && (ownerName == null || scope.owner == ownerName) }
        val ownerIndex = statics.indexOf(owner)
        val position = owner.variables.indexOfFirst { it.name == symbol.name }
        val old = owner.variables[position]
        val shown = toValue(value)
        statics = statics.set(ownerIndex, owner.copy(variables = owner.variables.toPersistentList().set(position, old.copy(value = shown))))
        staticValues[symbol.slot] = value
        return Triple(Loc.Static(owner.owner, symbol.name), old.value, shown)
    }

    private fun replaceScope(index: Int, scope: Scope) {
        replaceTop(top.copy(scopes = top.scopes.toPersistentList().set(index, scope)))
    }

    // ---- Heap ----

    /** What a field holds before anything is stored in it. */
    fun defaultValue(type: JType): RValue = when (type) {
        JType.INT -> RValue.IntV(0)
        JType.LONG -> RValue.LongV(0)
        JType.DOUBLE -> RValue.DoubleV(0.0)
        JType.FLOAT -> RValue.FloatV(0f)
        JType.BYTE -> RValue.ByteV(0)
        JType.SHORT -> RValue.ShortV(0)
        JType.CHAR -> RValue.CharV('\u0000')
        JType.BOOLEAN -> RValue.BoolV(false)
        else -> RValue.NullV
    }

    /** The one shared object for a String literal or constant. */
    fun intern(text: String): RValue.StrV = internTable.getOrPut(text) { RValue.StrV(text, interned = true) }

    private val boxCache = HashMap<Pair<JType, String>, RValue.BoxV>()

    /**
     * The wrapper for [prim] (`Integer.valueOf` and autoboxing). Integer, Long, Character and Boolean
     * values in the cache range are one shared object each; every other call makes a new one.
     */
    fun box(type: JType, prim: RValue): RValue.BoxV {
        val cached = when (prim) {
            is RValue.IntV -> prim.v in -128..127
            is RValue.LongV -> prim.v in -128L..127L
            is RValue.CharV -> prim.v.code <= 127
            is RValue.BoolV -> true
            else -> false
        }
        if (!cached) return RValue.BoxV(type, prim)
        return boxCache.getOrPut(type to Format.text(prim)) { RValue.BoxV(type, prim) }
    }

    /**
     * Converts a value to the type a variable or parameter has: boxing, unboxing and widening.
     * Throws [NullUnbox] when a null wrapper would be unboxed.
     */
    fun convert(v: RValue, to: JType): RValue = when {
        to.isBox -> if (v.isPrimitive) box(to, Arith.cast(v, to.unboxed!!)) else v
        to.isNumeric || to == JType.BOOLEAN -> Arith.cast(Arith.unbox(v), to)
        else -> v
    }

    /** The trace form of a value. A String or a wrapper is put on the heap the first time it is shown. */
    fun toValue(v: RValue): Value = when (v) {
        is RValue.IntV, is RValue.LongV, is RValue.DoubleV, is RValue.BoolV, is RValue.CharV,
        is RValue.ByteV, is RValue.ShortV, is RValue.FloatV,
        -> Value.Prim(v.jtype.display, Format.text(v))
        is RValue.BoxV -> Value.Ref(
            v.heapId ?: allocate { id -> BoxObj(id, v.jtype.display, toValue(v.prim)) }.also { v.heapId = it },
        )
        is RValue.StrV -> Value.Ref(
            v.heapId ?: allocate { id -> TextObj(id, "String", v.text, v.interned) }.also { v.heapId = it },
        )
        is RValue.ArrayV -> Value.Ref(v.heapId ?: error("An array without a place on the heap"))
        is RValue.BuilderV -> Value.Ref(v.heapId ?: error("A builder without a place on the heap"))
        is RValue.ObjV -> Value.Ref(v.heapId ?: error("An object without a place on the heap"))
        is RValue.FuncV -> Value.Ref(v.heapId ?: newFunction(v))
        is SeqV -> Value.Ref(v.heapId ?: error("A list without a place on the heap"))
        is HashV -> Value.Ref(v.heapId ?: error("A table without a place on the heap"))
        is ViewV -> Value.Ref(v.heapId ?: newView(v))
        is EntryV -> Value.Ref(v.heapId ?: newEntry(v))
        is IterV -> Value.Ref(v.heapId ?: newIterator(v))
        is PipeV -> Value.Ref(v.heapId ?: newPipe(v))
        is OptV -> Value.Ref(v.heapId ?: newOptional(v))
        is CollectorV -> Value.Null
        RValue.NullV -> Value.Null
    }

    // ---- Streams (J11b) ----

    private fun pipeObject(p: PipeV, id: HeapId, source: List<Value>): PipeObj {
        val names = p.stages.map { it.name } + listOfNotNull(p.terminal)
        return PipeObj(id, if (p.isInt) "IntStream" else "Stream", source, names, p.done)
    }

    /** A stream reaches the heap when it is first shown: its source, and the stages written so far. */
    private fun newPipe(p: PipeV): HeapId {
        val source = (p.seen ?: p.shown).map { toValue(it) }
        val id = allocate { id -> pipeObject(p, id, source) }
        p.heapId = id
        return id
    }

    /** The stream's card follows what its terminal operation reads and does (the source as read then, the operation's name, whether it is done). */
    fun syncPipe(p: PipeV) {
        val id = p.heapId ?: newPipe(p)
        val source = (p.seen ?: p.shown).map { toValue(it) }
        heap = heap.put(id, pipeObject(p, id, source))
    }

    /** An `Optional` reaches the heap when it is first shown (`BoxObj`: no value means empty). */
    private fun newOptional(o: OptV): HeapId {
        val shown = o.value?.let { toValue(it) }
        val id = allocate { id -> BoxObj(id, o.kind, shown) }
        o.heapId = id
        return id
    }

    // ---- Lambdas (J11a) ----

    /** A lambda or method reference reaches the heap when it is first shown, holding the variables it has captured. */
    private fun newFunction(f: RValue.FuncV): HeapId {
        val lambda = f.lambda
        val captured = lambda?.captures.orEmpty().mapIndexed { i, (_, inner) ->
            Variable(inner.name, inner.type.display, toValue(f.captured[i]), inner.declLine)
        }
        val id = allocate { id -> FuncObj(id, f.jtype.display, f.label, captured) }
        f.heapId = id
        return id
    }

    /**
     * A reference to a method runs with no frame of its own (it adds no `Call` and no `Return`): the values it works on live in a
     * frame that the trace never shows. Everything it calls pushes a real frame on top of the one that called it.
     */
    fun pushHidden(slotCount: Int, receiver: RValue.ObjV?) {
        running.add(RFrame(slotCount, receiver))
    }

    fun popHidden() {
        running.removeAt(running.lastIndex)
    }

    /** Gives the hidden frame's [slot] its value. */
    fun bindHidden(slot: Int, value: RValue) {
        rtop.values[slot] = value
    }

    // ---- Arrays (J6) ----

    /** The most array elements the whole run may make; set from `Limits.maxArrayElements`. */
    var elementBudget: Int = Int.MAX_VALUE

    /** Asks for room for [count] more array elements. More than the run's budget ends the run (`LimitHit(HEAP)`); call this before making them. */
    fun reserve(count: Int) {
        if (count > elementBudget) throw LimitSignal(LimitKind.HEAP)
        elementBudget -= count
    }

    /** Makes an array on the heap holding [elements]. */
    fun newArray(type: JType.Arr, elements: Array<RValue>): RValue.ArrayV {
        val array = RValue.ArrayV(type, elements)
        val shown = elements.map { toValue(it) }.toPersistentList()
        array.heapId = allocate { id -> ArrayObj(id, type.display, shown) }
        return array
    }

    /** Puts all of [values] in the array at once (`Arrays.sort`, `Arrays.fill`). */
    fun replaceElements(array: RValue.ArrayV, values: List<RValue>) {
        val id = array.heapId ?: error("An array without a place on the heap")
        val obj = heap[id] as ArrayObj
        for (i in values.indices) array.elements[i] = values[i]
        heap = heap.put(id, obj.copy(elements = values.map { toValue(it) }.toPersistentList()))
    }

    /** Stores [value] in the array. Gives back where it went, what was there before and what is there now. */
    fun storeElement(array: RValue.ArrayV, index: Int, value: RValue): Triple<Loc, Value, Value> {
        val id = array.heapId ?: error("An array without a place on the heap")
        val obj = heap[id] as ArrayObj
        val elements = obj.elements.toPersistentList()
        val old = elements[index]
        val shown = toValue(value)
        array.elements[index] = value
        heap = heap.put(id, obj.copy(elements = elements.set(index, shown)))
        return Triple(Loc.Element(id, index), old, shown)
    }

    // ---- Objects (J8a) ----

    /** Runs [block] with `this` of the running frame set to [obj] (the starting values of a class with no constructor). */
    fun <T> withReceiver(obj: RValue.ObjV, block: () -> T): T {
        val frame = rtop
        val before = frame.receiver
        frame.receiver = obj
        try {
            return block()
        } finally {
            frame.receiver = before
        }
    }

    /** Makes an object of [cls] with every field at its starting value (`0`, `false`, `'\u0000'`, `null`), on the heap at once. */
    fun newObject(cls: ClassInfo): RValue.ObjV {
        val values = Array(cls.instanceFields.size) { defaultValue(cls.instanceFields[it].type) }
        val obj = RValue.ObjV(cls, values)
        val all = cls.instanceFields
        val shown = all.mapIndexed { i, f ->
            // A field a child class hides is shown with its class's name (`Parent.name`), so the two are told apart.
            val hidden = (i + 1 until all.size).any { all[it].name == f.name }
            val name = if (hidden) "${f.owner?.name}.${f.name}" else f.name
            Variable(name, f.type.display, toValue(values[i]), f.declLine, f.isFinal)
        }
        obj.heapId = allocate { id -> RecordObj(id, cls.name, shown) }
        return obj
    }

    /** Stores [value] in the field of [obj]. Gives back where it went, what was there before and what is there now. */
    fun storeField(obj: RValue.ObjV, symbol: VarSymbol, value: RValue): Triple<Loc, Value, Value> {
        val id = obj.heapId ?: error("An object without a place on the heap")
        val record = heap[id] as RecordObj
        val old = record.fields[symbol.slot]
        val shown = toValue(value)
        obj.fields[symbol.slot] = value
        val fields = record.fields.toMutableList()
        fields[symbol.slot] = old.copy(value = shown)
        heap = heap.put(id, record.copy(fields = fields))
        return Triple(Loc.Field(id, old.name), old.value, shown)
    }

    /** Where the field [symbol] of [obj] is on the heap (a hidden field has its class's name in front, as the card shows it). */
    fun fieldLoc(obj: RValue.ObjV, symbol: VarSymbol): Loc {
        val id = obj.heapId ?: error("An object without a place on the heap")
        return Loc.Field(id, (heap[id] as RecordObj).fields[symbol.slot].name)
    }

    // ---- Collections (J9a) ----

    /** Makes a list, queue, deque or stack on the heap holding [items]. */
    fun newSeq(cls: String, kind: SeqKind, items: List<RValue>, mutability: Mutability = Mutability.FULL): SeqV {
        reserve(items.size)
        val seq = SeqV(cls, kind, ArrayList(items), mutability)
        val shown = seq.items.map { toValue(it) }.toPersistentList()
        seq.heapId = allocate { id -> SeqObj(id, cls, kind, shown) }
        return seq
    }

    /** The list changed: the heap shows its new values from the next step on. */
    fun syncSeq(seq: SeqV) {
        val id = seq.heapId ?: error("A list without a place on the heap")
        val shown = seq.items.map { toValue(it) }.toPersistentList()
        heap = heap.put(id, SeqObj(id, seq.cls, seq.kind, shown))
    }

    /** Makes a `HashMap` or `HashSet` on the heap. */
    fun newHash(cls: String, setLike: Boolean, table: MapTable): HashV {
        val hash = HashV(cls, setLike, table)
        val shown = hashObject(hash, 0)
        hash.heapId = allocate { id -> withId(shown, id) }
        return hash
    }

    /** A `HashMap` or `HashSet` is shown as its buckets; the ordered ones (`LinkedHash...`, `Tree...`) as their entries in order. */
    private fun hashObject(hash: HashV, id: Int): HeapObject {
        val table = hash.table
        if (table is HashTable && table.kind == TableKind.HASH) {
            val buckets = table.snapshot({ toValue(it) }, { it?.let { v -> toValue(v) } })
            return HashObj(HeapId(id), hash.cls, buckets, table.size, hash.setLike)
        }
        val entries = table.nodes().map { MapEntry(toValue(it.key), if (hash.setLike) null else it.value?.let { v -> toValue(v) } ?: Value.Null) }
        return MapObj(HeapId(id), hash.cls, entries, hash.setLike)
    }

    private fun withId(shown: HeapObject, id: HeapId): HeapObject = when (shown) {
        is HashObj -> shown.copy(id = id)
        is MapObj -> shown.copy(id = id)
        else -> shown
    }

    /** The table changed: the heap shows it, and every window onto it that was shown, from the next step on. */
    fun syncHash(hash: HashV) {
        val id = hash.heapId ?: error("A table without a place on the heap")
        val shown = withId(hashObject(hash, id.n), id)
        heap = heap.put(id, shown)
        for (view in hash.views) syncView(view)
    }

    private fun viewValues(view: ViewV): List<Value> = view.map.table.nodes().map {
        when (view.kind) {
            ViewKind.KEYS -> toValue(it.key)
            ViewKind.VALUES -> it.value?.let { v -> toValue(v) } ?: Value.Null
            ViewKind.ENTRIES -> toValue(EntryV.of(view.map, it))
        }
    }

    private fun newView(view: ViewV): HeapId {
        val shown = viewValues(view).toPersistentList()
        val name = when (view.kind) {
            ViewKind.KEYS -> "KeySet"
            ViewKind.VALUES -> "Values"
            ViewKind.ENTRIES -> "EntrySet"
        }
        val id = allocate { id -> SeqObj(id, name, SeqKind.LIST, shown) }
        view.heapId = id
        view.map.views.add(view)
        return id
    }

    fun syncView(view: ViewV) {
        val id = view.heapId ?: return
        val old = heap[id] as SeqObj
        heap = heap.put(id, old.copy(elements = viewValues(view)))
    }

    private fun entryFields(entry: EntryV): List<Variable> = listOf(
        Variable("key", "Object", toValue(entry.node.key), 0),
        Variable("value", "Object", entry.node.value?.let { toValue(it) } ?: Value.Null, 0),
    )

    private fun newEntry(entry: EntryV): HeapId {
        val fields = entryFields(entry)
        val id = allocate { id -> RecordObj(id, "Entry", fields) }
        entry.heapId = id
        return id
    }

    /** The entry's value changed (`setValue`): the card shows it. */
    fun syncEntry(entry: EntryV) {
        val id = entry.heapId ?: return
        heap = heap.put(id, RecordObj(id, "Entry", entryFields(entry)))
    }

    private fun newIterator(it: IterV): HeapId {
        val fields = it.card(toValue(it.source))
        val id = allocate { id -> RecordObj(id, "Iterator", fields) }
        it.heapId = id
        return id
    }

    /** The iterator moved on: its card shows how many values it has given. */
    fun syncIterator(it: IterV) {
        val id = it.heapId ?: return
        heap = heap.put(id, RecordObj(id, "Iterator", it.card(toValue(it.source))))
    }

    // ---- StringBuilder (J7) ----

    /** A new `StringBuilder` holding [text], on the heap at once: it changes in place, so the trace must see every change. */
    fun newBuilder(text: String): RValue.BuilderV {
        val builder = RValue.BuilderV(StringBuilder(text))
        builder.heapId = allocate { id -> BuilderObj(id, "StringBuilder", text) }
        return builder
    }

    /** The builder's text changed: the heap shows the new text from the next step on. */
    fun updateBuilder(builder: RValue.BuilderV) {
        val id = builder.heapId ?: error("A builder without a place on the heap")
        val obj = heap[id] as BuilderObj
        heap = heap.put(id, obj.copy(text = builder.text.toString()))
    }

    /** The exception classes of the JDK, by name (set by the evaluator from the checker's list). */
    var libraryClasses: MutableMap<String, ClassInfo> = LinkedHashMap()

    /** The exception class called [name]; one the library throws that the program never named is made when first needed. */
    fun exceptionClass(name: String): ClassInfo = libraryClasses[name] ?: ExceptionClasses.synthesize(libraryClasses, name)

    /** An exception object the library throws, with its message in its one field. The message text is on the heap before the object, as before. */
    fun newException(typeName: String, message: String?): RValue.ObjV {
        val text = message?.let { RValue.StrV(it, interned = false) }
        text?.let { toValue(it) }
        val obj = newObject(exceptionClass(typeName))
        if (text != null) storeField(obj, obj.cls.instanceFields[0], text)
        return obj
    }

    /** The message an exception object holds, or null. */
    fun messageOf(obj: RValue.ObjV): String? = (obj.fields[0] as? RValue.StrV)?.text

    private fun allocate(make: (HeapId) -> HeapObject): HeapId {
        val id = HeapId(nextHeapId++)
        heap = heap.put(id, make(id))
        return id
    }
}
