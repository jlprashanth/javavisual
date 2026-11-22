package com.javavisual.interp.java.eval

import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.check.VarSymbol
import com.javavisual.interp.java.lib.Format
import com.javavisual.trace.BoxObj
import com.javavisual.trace.Frame
import com.javavisual.trace.FrameState
import com.javavisual.trace.HeapId
import com.javavisual.trace.HeapObject
import com.javavisual.trace.Loc
import com.javavisual.trace.LoopPos
import com.javavisual.trace.RecordObj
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
    val statics: PersistentList<StaticScope> = persistentListOf()
    val out = StringBuilder()

    private val running = ArrayList<RFrame>()
    private val internTable = HashMap<String, RValue.StrV>()
    private var nextFrameId = 0
    private var nextScopeId = 0
    private var nextHeapId = 1

    /** The evaluator's side of one frame: values in Kotlin's own types, by variable slot. */
    private class RFrame(slotCount: Int) {
        val values = arrayOfNulls<RValue>(slotCount)

        /** For each slot: index of the scope its variable is shown in, or -1 while it is not declared. */
        val scopeOf = IntArray(slotCount) { -1 }

        /** For each open scope: the slots declared in it. */
        val slotsByScope = ArrayList<ArrayList<Int>>()
    }

    private val top: Frame get() = frames.last()
    private val rtop: RFrame get() = running.last()

    val frameId: Int get() = top.id

    // ---- Frames and scopes ----

    fun pushFrame(name: String, line: Int, slotCount: Int) {
        val frame = Frame(
            id = nextFrameId++,
            parentId = frames.lastOrNull()?.id,
            name = name,
            line = line,
            receiver = null,
            scopes = persistentListOf(Scope(nextScopeId++, ScopeKind.PARAMETERS, persistentListOf())),
            loops = persistentListOf(),
            handlers = persistentListOf(),
            state = FrameState.RUNNING,
        )
        frames = frames.add(frame)
        running.add(RFrame(slotCount).also { it.slotsByScope.add(ArrayList()) })
    }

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
        rtop.values[symbol.slot] ?: error("${symbol.name} is read before it has a value")

    /** The current value, or null when the variable has none yet. */
    fun peek(symbol: VarSymbol): RValue? = rtop.values[symbol.slot]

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
    fun assign(symbol: VarSymbol, value: RValue): Triple<Loc.Local, Value, Value> {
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

    private fun replaceScope(index: Int, scope: Scope) {
        replaceTop(top.copy(scopes = top.scopes.toPersistentList().set(index, scope)))
    }

    // ---- Heap ----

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
        RValue.NullV -> Value.Null
    }

    /** A built-in exception object, with its message as a field. */
    fun newException(typeName: String, message: String?): HeapId {
        val messageValue = if (message == null) Value.Null else toValue(RValue.StrV(message, interned = false))
        return allocate { id -> RecordObj(id, typeName, listOf(Variable("message", "String", messageValue, 0))) }
    }

    private fun allocate(make: (HeapId) -> HeapObject): HeapId {
        val id = HeapId(nextHeapId++)
        heap = heap.put(id, make(id))
        return id
    }
}
