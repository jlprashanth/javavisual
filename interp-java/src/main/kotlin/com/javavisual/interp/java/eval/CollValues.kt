package com.javavisual.interp.java.eval

import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.lib.MapNode
import com.javavisual.interp.java.lib.MapTable
import com.javavisual.trace.HeapId
import com.javavisual.trace.SeqKind
import com.javavisual.trace.Variable

/** How much of a list a program may change: `List.of` is read-only, `Arrays.asList` has a fixed size. */
internal enum class Mutability { FULL, FIXED_SIZE, READ_ONLY }

/**
 * A list, queue, deque or stack (J9a): `ArrayList`, `LinkedList`, `ArrayDeque`, `Stack`, and what `List.of` and `Arrays.asList` make.
 * [items] are in the order the collection is walked and printed (a deque's front is item 0; `Stack` keeps its top last).
 * It changes in place; the heap of the trace holds a copy that `Machine.syncSeq` keeps in step.
 */
internal class SeqV(val cls: String, val kind: SeqKind, val items: ArrayList<RValue>, val mutability: Mutability = Mutability.FULL) : RValue() {
    var heapId: HeapId? = null

    /** Counts changes of the size (and `sort`): an iterator that sees another number than it started with fails (rule 7 item 22). */
    var modCount = 0

    /** For a `PriorityQueue` (J9b): the `Comparator` it was made with (an object of the program), or null for the natural order. */
    var comparator: RValue? = null
    override val jtype: JType get() = JType.Coll(cls, emptyList())
    override val isPrimitive get() = false
}

/** A `HashMap`, `HashSet`, `LinkedHashMap`, `TreeMap` or one of the sets: the real table (`lib/HashTable.kt`, `lib/TreeTable.kt`), so the order of walking it is the JDK's. */
internal class HashV(val cls: String, val setLike: Boolean, val table: MapTable) : RValue() {
    var heapId: HeapId? = null

    /** `keySet()`, `values()` and `entrySet()` that were made and shown: they follow the map, so each change updates them. */
    val views = ArrayList<ViewV>()
    override val jtype: JType get() = JType.Coll(cls, emptyList())
    override val isPrimitive get() = false
}

internal enum class ViewKind { KEYS, VALUES, ENTRIES }

/** `map.keySet()`, `map.values()` or `map.entrySet()`: a window onto the map, not a copy. */
internal class ViewV(val map: HashV, val kind: ViewKind) : RValue() {
    var heapId: HeapId? = null
    override val jtype: JType get() = JType.Coll(if (kind == ViewKind.VALUES) "Collection" else "Set", emptyList())
    override val isPrimitive get() = false
}

/** One `Map.Entry`: the table's own node, so `setValue` changes the map. */
internal class EntryV(val node: MapNode, val owner: HashV) : RValue() {
    var heapId: HeapId? = null
    override val jtype: JType get() = JType.Coll("Map.Entry", emptyList())
    override val isPrimitive get() = false

    companion object {
        /** The one `Map.Entry` object a node has, so `==` and the heap agree. */
        fun of(map: HashV, node: MapNode): EntryV = node.entry ?: EntryV(node, map).also { node.entry = it }
    }
}

/** An iterator over a collection (`list.iterator()`, and what a for-each loop uses). */
internal abstract class IterV : RValue() {
    var heapId: HeapId? = null
    override val jtype: JType get() = JType.Coll("Iterator", emptyList())
    override val isPrimitive get() = false

    abstract val source: RValue

    /** Is there another value? (`hasNext`; for a list it does not look at changes made meanwhile.) */
    abstract fun hasNext(): Boolean

    /** The next value. Throws `LibError` (`NoSuchElementException`, `ConcurrentModificationException`). */
    abstract fun next(): RValue

    /** Removes the value `next` gave last. Throws `LibError` (`IllegalStateException`, `ConcurrentModificationException`). */
    abstract fun remove()

    /** How many values `next` has given so far: shown on the iterator's card. */
    abstract val given: Int

    /** What the check of a loop over it says, with the numbers in: `1 != 3`. */
    abstract fun test(): String

    /** What the heap card of the iterator holds, after [sourceValue] (the collection, as the trace shows it). */
    fun card(sourceValue: com.javavisual.trace.Value): List<Variable> = listOf(
        Variable("source", "Collection", sourceValue, 0),
        Variable("given", "int", com.javavisual.trace.Value.Prim("int", given.toString()), 0),
    )
}
