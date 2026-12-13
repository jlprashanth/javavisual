package com.javavisual.interp.ts.eval

import com.javavisual.interp.ts.check.Sym
import com.javavisual.interp.ts.ast.VarKind
import com.javavisual.trace.Frame
import com.javavisual.trace.FrameState
import com.javavisual.trace.HeapId
import com.javavisual.trace.HeapObject
import com.javavisual.trace.Loc
import com.javavisual.trace.LoopPos
import com.javavisual.trace.RecordObj
import com.javavisual.trace.Scope
import com.javavisual.trace.ScopeKind
import com.javavisual.trace.Value
import com.javavisual.trace.Variable
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentHashMapOf
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList

/**
 * The state of the running program. Frames, scopes and the heap are persistent collections: a change makes a new version and
 * leaves the old one untouched, so every step of the trace keeps the version it saw without copying anything.
 */
internal class Machine {
    var frames: PersistentList<Frame> = persistentListOf()
        private set
    var heap: PersistentMap<HeapId, HeapObject> = persistentHashMapOf()
        private set
    val out = StringBuilder()

    /** A variable's value, in a box of its own so that a closure (TS2) can share it. */
    class Cell(var value: RV)

    private class Slot(val cell: Cell, val scopeIndex: Int, val position: Int)

    private val slots = HashMap<Int, Slot>()
    private var nextFrameId = 0
    private var nextScopeId = 0
    private var nextHeapId = 1

    private val top: Frame get() = frames.last()

    val frameId: Int get() = top.id
    val scopeDepth: Int get() = top.scopes.size

    fun pushFrame(name: String, line: Int) {
        val frame = Frame(
            id = nextFrameId++,
            parentId = frames.lastOrNull()?.id,
            name = name,
            line = line,
            receiver = null,
            scopes = persistentListOf(),
            loops = persistentListOf(),
            handlers = persistentListOf(),
            state = FrameState.RUNNING,
        )
        frames = frames.add(frame)
    }

    private fun replaceTop(frame: Frame) {
        frames = frames.set(frames.lastIndex, frame)
    }

    fun setLine(line: Int) {
        if (top.line != line) replaceTop(top.copy(line = line))
    }

    fun setState(state: FrameState) {
        replaceTop(top.copy(state = state))
    }

    // ---- Scopes and variables ----

    /**
     * Opens a scope. Every name it owns is there from the start: a `let` or `const` as unset (the dead zone), a `var` as
     * `undefined`.
     */
    fun pushScope(kind: ScopeKind, owned: List<Sym>) {
        val variables = owned.map { Variable(it.name, it.display, if (it.kind == VarKind.VAR) Value.Undefined else Value.Unset, it.line, it.isConst) }
        val scope = Scope(nextScopeId++, kind, variables.toPersistentList())
        val index = top.scopes.size
        replaceTop(top.copy(scopes = top.scopes.toPersistentList().add(scope)))
        for ((position, sym) in owned.withIndex()) {
            slots[sym.slot] = Slot(Cell(if (sym.kind == VarKind.VAR) RV.Undef else RV.Unset), index, position)
        }
    }

    fun popScope() {
        val scopes = top.scopes.toPersistentList()
        val index = scopes.lastIndex
        replaceTop(top.copy(scopes = scopes.removeAt(index)))
        slots.entries.removeAll { it.value.scopeIndex == index }
    }

    fun popScopesTo(depth: Int) {
        while (scopeDepth > depth) popScope()
    }

    private fun slotOf(sym: Sym): Slot = slots[sym.slot] ?: error("${sym.name} has no slot")

    /** The current value, or [RV.Unset] while it is in the dead zone. */
    fun peek(sym: Sym): RV = slotOf(sym).cell.value

    /** Gives [sym] a value: the cell and the variable shown in the scope. Returns where it lives and what is shown. */
    fun store(sym: Sym, value: RV): Pair<Loc.Local, Value> {
        val slot = slotOf(sym)
        slot.cell.value = value
        val shown = toValue(value)
        val scope = top.scopes[slot.scopeIndex]
        val old = scope.variables[slot.position]
        val variables = scope.variables.toPersistentList().set(slot.position, old.copy(value = shown))
        replaceTop(top.copy(scopes = top.scopes.toPersistentList().set(slot.scopeIndex, scope.copy(variables = variables))))
        return Loc.Local(top.id, scope.id, sym.name) to shown
    }

    // ---- Loops ----

    val loopDepth: Int get() = top.loops.size

    fun pushLoop(pos: LoopPos) {
        replaceTop(top.copy(loops = top.loops.toPersistentList().add(pos)))
    }

    fun setLoop(pos: LoopPos) {
        val loops = top.loops.toPersistentList()
        replaceTop(top.copy(loops = loops.set(loops.lastIndex, pos)))
    }

    fun popLoopsTo(depth: Int) {
        var loops = top.loops.toPersistentList()
        if (loops.size <= depth) return
        while (loops.size > depth) loops = loops.removeAt(loops.lastIndex)
        replaceTop(top.copy(loops = loops))
    }

    // ---- Heap and values ----

    /** An error object. Its one field is its message. */
    fun allocError(name: String, message: String): HeapId {
        val id = HeapId(nextHeapId++)
        val fields = persistentListOf(Variable("message", "string", Value.Prim("string", Ops.quote(message)), 0))
        heap = heap.put(id, RecordObj(id, name, fields))
        return id
    }

    fun toValue(v: RV): Value = when (v) {
        is RV.Num -> Value.Prim("number", Ops.show(v))
        is RV.Str -> Value.Prim("string", Ops.show(v))
        is RV.Bool -> Value.Prim("boolean", if (v.b) "true" else "false")
        RV.Null -> Value.Null
        RV.Undef -> Value.Undefined
        RV.Unset -> Value.Unset
        is RV.Err -> Value.Ref(v.id)
    }
}
