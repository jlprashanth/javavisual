package com.javavisual.trace

sealed interface HeapObject {
    val id: HeapId
    val typeName: String
}

data class TextObj(override val id: HeapId, override val typeName: String, val text: String, val interned: Boolean) : HeapObject
data class ArrayObj(override val id: HeapId, override val typeName: String, val elements: List<Value>) : HeapObject
data class RecordObj(override val id: HeapId, override val typeName: String, val fields: List<Variable>) : HeapObject

/** `value == null` means an empty Optional. */
data class BoxObj(override val id: HeapId, override val typeName: String, val value: Value?) : HeapObject
data class BuilderObj(override val id: HeapId, override val typeName: String, val text: String) : HeapObject
data class SeqObj(override val id: HeapId, override val typeName: String, val kind: SeqKind, val elements: List<Value>) : HeapObject

/** Entries are in iteration order. */
data class MapObj(override val id: HeapId, override val typeName: String, val entries: List<MapEntry>, val setLike: Boolean) : HeapObject
data class HashObj(override val id: HeapId, override val typeName: String, val buckets: List<List<HashEntry>>, val size: Int, val setLike: Boolean) : HeapObject
data class FuncObj(override val id: HeapId, override val typeName: String, val label: String, val captured: List<Variable>) : HeapObject
data class PipeObj(override val id: HeapId, override val typeName: String, val source: List<Value>, val stages: List<String>, val done: Boolean) : HeapObject

/** Reserved for TypeScript. */
data class PromiseObj(override val id: HeapId, override val typeName: String, val state: PromiseState, val result: Value?) : HeapObject

enum class SeqKind { LIST, QUEUE, STACK, DEQUE }

/** A set entry has `value == null`. */
data class MapEntry(val key: Value, val value: Value?)

data class HashEntry(val hash: Int, val key: Value, val value: Value?)

enum class PromiseState { PENDING, FULFILLED, REJECTED }
