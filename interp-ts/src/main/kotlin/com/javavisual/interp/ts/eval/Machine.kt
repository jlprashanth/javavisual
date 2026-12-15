package com.javavisual.interp.ts.eval

import com.javavisual.interp.ts.ast.VarKind
import com.javavisual.interp.ts.check.Sym
import com.javavisual.trace.ArrayObj
import com.javavisual.trace.Frame
import com.javavisual.trace.FrameState
import com.javavisual.trace.FuncObj
import com.javavisual.trace.HeapId
import com.javavisual.trace.HeapObject
import com.javavisual.trace.LimitKind
import com.javavisual.trace.Limits
import com.javavisual.trace.Loc
import com.javavisual.trace.PromiseObj
import com.javavisual.trace.PromiseState
import com.javavisual.trace.LoopPos
import com.javavisual.trace.RecordObj
import com.javavisual.trace.Scope
import com.javavisual.trace.ScopeKind
import com.javavisual.trace.StaticScope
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
 *
 * Next to the frames of the trace there are frames of the run: the cells that hold the variables' values. A closure holds the
 * cells it uses, so a variable it changes is the one its owner sees.
 */
internal class Machine(private val limits: Limits = Limits()) {
    var frames: PersistentList<Frame> = persistentListOf()
        private set
    var heap: PersistentMap<HeapId, HeapObject> = persistentHashMapOf()
        private set
    var statics: PersistentList<StaticScope> = persistentListOf()
        private set
    val out = StringBuilder()

    /** Async frames paused at an `await`: off the call stack, with their variables intact. Oldest first. */
    var suspended: PersistentList<Frame> = persistentListOf()
        private set
    private val rsuspended = HashMap<Int, RFrame>()

    private class RFrame(
        val id: Int,
        val captured: Map<Sym, Cell>,
        val closureOrder: List<Cell>,
        var thisVal: RV?,
        val home: ClassRt?,
    ) {
        val cells = HashMap<Sym, Cell>()
        val scopes = ArrayList<ArrayList<Cell>>()
        var closureScopeId = -1

        /** What the initializers of a class's fields see besides the frame's own variables. */
        var extra: Map<Sym, Cell>? = null
    }

    private val rframes = ArrayList<RFrame>()
    private var nextFrameId = 0
    private var nextScopeId = 0
    private var nextHeapId = 1
    private var arrayElements = 0L

    private val top: Frame get() = frames.last()
    private val rtop: RFrame get() = rframes.last()

    val frameId: Int get() = top.id
    val frameName: String get() = top.name
    val frameCount: Int get() = frames.size
    val scopeDepth: Int get() = top.scopes.size
    val thisValue: RV? get() = rtop.thisVal
    val homeClass: ClassRt? get() = rtop.home
    val parentFrameName: String? get() = if (frames.size >= 2) frames[frames.size - 2].name else null

    fun pushFrame(name: String, line: Int, receiver: HeapId?, callable: Callable?, thisVal: RV?) {
        val id = nextFrameId++
        val captured = callable?.captured ?: emptyMap()
        val order = callable?.func?.captures?.mapNotNull { captured[it] } ?: emptyList()
        frames = frames.add(
            Frame(
                id = id,
                parentId = frames.lastOrNull()?.id,
                name = name,
                line = line,
                receiver = receiver,
                scopes = persistentListOf(),
                loops = persistentListOf(),
                handlers = persistentListOf(),
                state = FrameState.RUNNING,
            ),
        )
        rframes.add(RFrame(id, captured, order, thisVal, callable?.home))
    }

    /** The script's own frame, while it is off the call stack ([leaveScript]). */
    private var parked: Frame? = null

    /**
     * The script has run its last line: its frame leaves the call stack, as in a real event loop, where a timer callback or a
     * microtask runs on an empty stack. Its variables stay for the closures that hold them (the run keeps the cells).
     */
    fun leaveScript() {
        if (frames.size != 1) return
        parked = frames[0]
        frames = frames.removeAt(0)
    }

    /** Puts the script's frame back, for the one step that says the program stopped because nothing caught an error. */
    fun returnScript() {
        val frame = parked ?: return
        parked = null
        frames = frames.add(0, frame)
    }

    fun popFrame() {
        frames = frames.removeAt(frames.lastIndex)
        rframes.removeAt(rframes.lastIndex)
    }

    /** An async function reaches an `await`: its frame leaves the call stack and waits on the shelf. */
    fun suspendTop() {
        val frame = top.copy(state = FrameState.SUSPENDED)
        suspended = suspended.add(frame)
        rsuspended[frame.id] = rframes.removeAt(rframes.lastIndex)
        frames = frames.removeAt(frames.lastIndex)
    }

    /** The paused frame [id] goes back on top of the call stack. */
    fun resumeFrame(id: Int) {
        val at = suspended.indexOfFirst { it.id == id }
        val frame = suspended[at]
        suspended = suspended.removeAt(at)
        frames = frames.add(frame.copy(state = FrameState.RUNNING))
        rframes.add(rsuspended.remove(id)!!)
    }

    /** The frame that is running now was suspended or finished without being on the stack: nothing of it is left. */
    fun dropSuspended(id: Int) {
        val at = suspended.indexOfFirst { it.id == id }
        if (at >= 0) suspended = suspended.removeAt(at)
        rsuspended.remove(id)
    }

    private fun replaceTop(frame: Frame) {
        frames = frames.set(frames.lastIndex, frame)
    }

    fun frameState(): FrameState = top.state

    fun setLine(line: Int) {
        if (frames.isEmpty()) return
        if (top.line != line) replaceTop(top.copy(line = line))
    }

    fun setState(state: FrameState) {
        replaceTop(top.copy(state = state))
    }

    /** The caller of the frame that is about to run waits for it, at the line of the call. */
    fun setCallerWaiting(line: Int) {
        replaceTop(top.copy(state = FrameState.WAITING, line = line))
    }

    fun setRunning() {
        replaceTop(top.copy(state = FrameState.RUNNING))
    }

    fun setReturning(value: RV?) {
        replaceTop(top.copy(state = FrameState.RETURNING, returnValue = value?.let { toValue(it) }))
    }

    /** Runs [block] with `this` of the top frame replaced and the variables of a class's declaration in view. */
    fun <T> withThisAndEnv(thisVal: RV, env: Map<Sym, Cell>, block: () -> T): T {
        val rf = rtop
        val savedThis = rf.thisVal
        val savedExtra = rf.extra
        rf.thisVal = thisVal
        rf.extra = env
        try {
            return block()
        } finally {
            rf.thisVal = savedThis
            rf.extra = savedExtra
        }
    }

    // ---- Scopes and variables ----

    private fun variableOf(sym: Sym, value: Value) = Variable(sym.name, sym.display, value, sym.line, sym.isConst)

    /**
     * Opens a scope. Every name it owns is there from the start: a `let` or `const` as unset (the dead zone), a `var` as
     * `undefined`.
     */
    fun pushScope(kind: ScopeKind, owned: List<Sym>) {
        val rf = rtop
        val cells = ArrayList<Cell>(owned.size)
        val variables = ArrayList<Variable>(owned.size)
        val scopeId = nextScopeId++
        for ((position, sym) in owned.withIndex()) {
            val initial = if (sym.kind == VarKind.VAR) RV.Undef else RV.Unset
            val cell = Cell(sym, initial)
            cell.frameId = rf.id
            cell.scopeId = scopeId
            cell.pos = position
            cells.add(cell)
            rf.cells[sym] = cell
            variables.add(variableOf(sym, if (sym.kind == VarKind.VAR) Value.Undefined else Value.Unset))
        }
        rf.scopes.add(cells)
        replaceTop(top.copy(scopes = top.scopes.toPersistentList().add(Scope(scopeId, kind, variables.toPersistentList()))))
    }

    /** The scope that shows what the running closure holds: its captured variables with their current values. */
    fun pushClosureScope() {
        val rf = rtop
        if (rf.closureOrder.isEmpty()) return
        val scopeId = nextScopeId++
        rf.closureScopeId = scopeId
        val variables = rf.closureOrder.map { variableOf(it.sym, toValue(it.value)) }
        rf.scopes.add(ArrayList())
        replaceTop(top.copy(scopes = top.scopes.toPersistentList().add(Scope(scopeId, ScopeKind.CLOSURE, variables.toPersistentList()))))
    }

    fun popScope() {
        val rf = rtop
        val scopes = top.scopes.toPersistentList()
        val index = scopes.lastIndex
        replaceTop(top.copy(scopes = scopes.removeAt(index)))
        for (cell in rf.scopes.removeAt(rf.scopes.lastIndex)) cell.scopeId = -1
    }

    fun popScopesTo(depth: Int) {
        while (scopeDepth > depth) popScope()
    }

    fun cell(sym: Sym): Cell {
        val rf = rtop
        rf.cells[sym]?.let { return it }
        rf.captured[sym]?.let { return it }
        rf.extra?.get(sym)?.let { return it }
        return rframes[0].cells[sym] ?: error("${sym.name} has no cell")
    }

    /** Everything the running code can see, for a class that will run field initializers later. */
    fun visibleCells(): Map<Sym, Cell> {
        val rf = rtop
        val all = HashMap<Sym, Cell>()
        rf.extra?.let { all.putAll(it) }
        all.putAll(rf.captured)
        all.putAll(rf.cells)
        return all
    }

    /** The current value, or [RV.Unset] while it is in the dead zone. */
    fun peek(sym: Sym): RV = cell(sym).value

    /** Where [cell] is shown, from the point of view of the running frame. */
    private fun locOf(cell: Cell): Loc.Local {
        val rf = rtop
        if (cell.frameId == rf.id && cell.scopeId >= 0) return Loc.Local(rf.id, cell.scopeId, cell.sym.name)
        if (rf.closureScopeId >= 0 && rf.closureOrder.any { it === cell }) return Loc.Local(rf.id, rf.closureScopeId, cell.sym.name)
        return Loc.Local(cell.frameId, cell.scopeId, cell.sym.name)
    }

    /** Sets a variable without anything shown to the program: a function declaration, found at the start of its scope. */
    fun init(cell: Cell, value: RV) {
        cell.value = value
        refresh(cell)
    }

    /** Gives [cell] a value: the cell, every place that shows it, and the closures that hold it. Returns where it is shown. */
    fun store(cell: Cell, value: RV): Pair<Loc.Local, Value> {
        cell.value = value
        refresh(cell)
        return locOf(cell) to toValue(value)
    }

    /** Declares: the same as [store], for a variable of the running frame. */
    private fun refresh(cell: Cell) {
        val shown = toValue(cell.value)
        if (cell.scopeId >= 0) updateVariable(cell.frameId, cell.scopeId, cell.pos, cell.sym, shown)
        val captors = cell.captors ?: return
        for (rf in rframes + rsuspended.values) {
            if (rf.closureScopeId < 0) continue
            val at = rf.closureOrder.indexOfFirst { it === cell }
            if (at >= 0) updateVariable(rf.id, rf.closureScopeId, at, cell.sym, shown)
        }
        for (fn in captors) putFn(fn)
    }

    private fun updateVariable(frameId: Int, scopeId: Int, position: Int, sym: Sym, shown: Value) {
        var fi = frames.lastIndex
        while (fi >= 0 && frames[fi].id != frameId) fi--
        if (fi >= 0) {
            frames = frames.set(fi, withVariable(frames[fi], scopeId, position, shown) ?: return)
            return
        }
        // The variable may belong to a frame that is paused at an await.
        val pi = suspended.indexOfFirst { it.id == frameId }
        if (pi >= 0) suspended = suspended.set(pi, withVariable(suspended[pi], scopeId, position, shown) ?: return)
    }

    private fun withVariable(frame: Frame, scopeId: Int, position: Int, shown: Value): Frame? {
        val si = frame.scopes.indexOfFirst { it.id == scopeId }
        if (si < 0) return null
        val scope = frame.scopes[si]
        val old = scope.variables[position]
        val variables = scope.variables.toPersistentList().set(position, old.copy(value = shown))
        val scopes = frame.scopes.toPersistentList().set(si, scope.copy(variables = variables))
        return frame.copy(scopes = scopes)
    }

    /** Gives a loop variable a new cell for the next round when a closure holds the old one: each round has a variable of its own. */
    fun renew(sym: Sym) {
        val rf = rtop
        val old = rf.cells[sym] ?: return
        if (old.captors == null) return
        val fresh = Cell(sym, old.value)
        fresh.frameId = old.frameId
        fresh.scopeId = old.scopeId
        fresh.pos = old.pos
        rf.cells[sym] = fresh
        if (old.scopeId >= 0) {
            val index = top.scopes.indexOfFirst { it.id == old.scopeId }
            if (index >= 0) rf.scopes[index][old.pos] = fresh
        }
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

    // ---- Try blocks ----

    val handlerDepth: Int get() = top.handlers.size

    fun pushHandler(h: com.javavisual.trace.Handler) {
        replaceTop(top.copy(handlers = top.handlers.toPersistentList().add(h)))
    }

    fun popHandlersTo(depth: Int) {
        var handlers = top.handlers.toPersistentList()
        if (handlers.size <= depth) return
        while (handlers.size > depth) handlers = handlers.removeAt(handlers.lastIndex)
        replaceTop(top.copy(handlers = handlers))
    }

    // ---- Heap ----

    private fun newId(): HeapId = HeapId(nextHeapId++)

    /** An error value: the object on the heap and the value that refers to it. */
    fun allocErr(name: String, message: String): RV.Err = RV.Err(allocError(name, message), name, message)

    fun allocPromise(): RV.Prom {
        val p = RV.Prom(newId())
        putPromise(p)
        return p
    }

    fun putPromise(p: RV.Prom) {
        heap = heap.put(p.id, PromiseObj(p.id, "Promise", p.state, if (p.state == PromiseState.PENDING) null else toValue(p.result)))
    }

    fun allocNative(name: String, call: (List<RV>) -> RV): RV.Native {
        val f = RV.Native(newId(), name, call)
        heap = heap.put(f.id, FuncObj(f.id, "Function", name.ifEmpty { "function" }, emptyList()))
        return f
    }

    fun allocTimer(timerId: Int): RV.Timer {
        val t = RV.Timer(newId(), timerId)
        heap = heap.put(t.id, RecordObj(t.id, "Timeout", emptyList()))
        return t
    }

    /** An error object. Its one field is its message. */
    fun allocError(name: String, message: String): HeapId {
        val id = newId()
        val fields = persistentListOf(Variable("message", "string", Value.Prim("string", Ops.quote(message)), 0))
        heap = heap.put(id, RecordObj(id, name, fields))
        return id
    }

    /** Counts the elements of a new array or of a bigger one; a run that asks for too many ends with the HEAP limit. */
    private fun countElements(n: Int) {
        arrayElements += n
        if (arrayElements > limits.maxArrayElements) throw LimitSignal(LimitKind.HEAP)
    }

    fun allocArray(items: List<RV>): RV.Arr {
        countElements(items.size)
        val a = RV.Arr(newId())
        a.items = items.toPersistentList()
        a.shown = items.map { toValue(it) }.toPersistentList()
        putArr(a)
        return a
    }

    fun putArr(a: RV.Arr) {
        heap = heap.put(a.id, ArrayObj(a.id, "Array", a.shown))
    }

    fun arrSet(a: RV.Arr, index: Int, value: RV) {
        a.items = a.items.set(index, value)
        a.shown = a.shown.set(index, toValue(value))
        putArr(a)
    }

    fun arrAdd(a: RV.Arr, value: RV) {
        countElements(1)
        a.items = a.items.add(value)
        a.shown = a.shown.add(toValue(value))
        putArr(a)
    }

    fun arrReplace(a: RV.Arr, items: List<RV>) {
        if (items.size > a.items.size) countElements(items.size - a.items.size)
        a.items = items.toPersistentList()
        a.shown = items.map { toValue(it) }.toPersistentList()
        putArr(a)
    }

    fun allocRec(cls: ClassRt?): RV.Rec {
        val r = RV.Rec(newId(), cls)
        putRec(r)
        return r
    }

    fun putRec(r: RV.Rec) {
        val fields = r.keys().map { k -> val v = r.props[k]!!; Variable(k, Ops.typeName(v), toValue(v), 0) }
        heap = heap.put(r.id, RecordObj(r.id, r.typeName, fields))
    }

    fun recSet(r: RV.Rec, key: String, value: RV) {
        r.props[key] = value
        putRec(r)
    }

    fun allocFn(callable: Callable, name: String, text: String, label: String): RV.Fn {
        val fn = RV.Fn(newId(), callable, name, text)
        fnLabels[fn.id] = label
        for (sym in callable.func.captures) {
            val cell = callable.captured[sym] ?: continue
            (cell.captors ?: ArrayList<RV.Fn>().also { cell.captors = it }).add(fn)
        }
        putFn(fn)
        return fn
    }

    private val fnLabels = HashMap<HeapId, String>()

    fun putFn(fn: RV.Fn) {
        val vars = fn.callable.func.captures.mapNotNull { sym -> fn.callable.captured[sym]?.let { variableOf(sym, toValue(it.value)) } }
        heap = heap.put(fn.id, FuncObj(fn.id, "Function", fnLabels[fn.id] ?: fn.name, vars))
    }

    fun allocClass(rt: ClassRt, label: String): RV.Cls {
        val c = RV.Cls(newId(), rt)
        rt.self = c
        heap = heap.put(c.id, FuncObj(c.id, "Class", label, emptyList()))
        return c
    }

    // ---- Static fields ----

    /** A method of a class holds its variables like a closure does: marks the cells so that their changes are shown to it. */
    fun capture(callable: Callable) {
        for (sym in callable.func.captures) {
            val cell = callable.captured[sym] ?: continue
            if (cell.captors == null) cell.captors = ArrayList()
        }
    }

    /** Makes a class's static fields appear in the trace, all `undefined` until their initializers run. */
    fun declareStatics(owner: String, names: List<Pair<String, Int>>) {
        if (names.isEmpty()) return
        val variables = names.map { Variable(it.first, "any", Value.Undefined, it.second) }
        statics = statics.add(StaticScope(owner, variables.toPersistentList()))
    }

    fun setStatic(owner: String, name: String, value: RV): Loc.Static {
        val i = statics.indexOfFirst { it.owner == owner }
        if (i >= 0) {
            val scope = statics[i]
            val vi = scope.variables.indexOfFirst { it.name == name }
            if (vi >= 0) {
                val v = scope.variables[vi]
                statics = statics.set(i, scope.copy(variables = scope.variables.toPersistentList().set(vi, v.copy(typeName = Ops.typeName(value), value = toValue(value)))))
            }
        }
        return Loc.Static(owner, name)
    }

    // ---- Values ----

    fun toValue(v: RV): Value = when (v) {
        is RV.Num -> Value.Prim("number", Ops.show(v))
        is RV.Str -> Value.Prim("string", Ops.show(v))
        is RV.Bool -> Value.Prim("boolean", if (v.b) "true" else "false")
        RV.Null -> Value.Null
        RV.Undef, RV.Short -> Value.Undefined
        RV.Unset -> Value.Unset
        is RV.Ref -> Value.Ref(v.id)
    }
}
