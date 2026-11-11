package com.javavisual.trace

sealed interface Loc {
    data class Local(val frameId: Int, val scopeId: Int, val name: String) : Loc
    data class Static(val owner: String, val name: String) : Loc
    data class Field(val obj: HeapId, val name: String) : Loc
    data class Element(val obj: HeapId, val index: Int) : Loc
}

sealed interface Event {
    data object Start : Event
    data object End : Event
    data class Declare(val loc: Loc.Local, val value: Value) : Event
    data class Assign(val loc: Loc, val old: Value, val new: Value, val op: String) : Event

    /** `text` is the source text (`i <= n`); `evaluated` has the values filled in (`3 <= 5`). */
    data class Condition(val construct: Construct, val text: String, val evaluated: String, val result: Boolean) : Event

    /** `target` is "case 2", "default" or "none". */
    data class Switch(val value: Value, val target: String) : Event
    data class Jump(val kind: JumpKind, val label: String?) : Event

    /** Includes "\n" for println. */
    data class Print(val text: String) : Event
    data class Call(val frameId: Int, val name: String, val args: List<Value>) : Event
    data class Return(val frameId: Int, val name: String, val value: Value?) : Event
    data class New(val obj: HeapId, val typeName: String) : Event
    data class Op(val target: HeapId?, val name: String, val args: List<Value>, val result: Value?, val hash: HashInfo? = null) : Event
    data class Hash(val obj: HeapId, val phase: HashPhase, val key: Value, val hash: Int, val bucket: Int, val chainPos: Int?) : Event
    data class Pipe(val pipe: HeapId, val stage: Int, val action: PipeAction, val input: Value, val output: Value?) : Event
    data class Throw(val error: HeapId, val typeName: String, val message: String?) : Event
    data class Unwind(val frameId: Int, val name: String) : Event
    data class Catch(val error: HeapId, val typeName: String) : Event
    data object Finally : Event

    /** Reserved for TypeScript. */
    data class Async(val kind: AsyncKind, val taskId: Int?, val frameId: Int?, val promise: HeapId?) : Event
}

enum class Construct { IF, WHILE, DO_WHILE, FOR, FOR_EACH }

enum class JumpKind { BREAK, CONTINUE }

enum class HashPhase { HASH, INDEX, COMPARE, PLACE, REPLACE, RESIZE }

enum class PipeAction { PASS, DROP, MAP, HOLD, COLLECT, STOP }

data class HashInfo(
    val key: Value,
    val hash: Int,
    val bucket: Int,
    val chainPos: Int,
    val collided: Boolean,
    val replaced: Boolean,
    val resizedTo: Int?,
)
