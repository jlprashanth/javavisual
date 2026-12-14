package com.javavisual.interp.java.lib

import com.javavisual.interp.java.eval.RValue
import com.javavisual.trace.HashEntry
import com.javavisual.trace.HashInfo

/** One entry of any map or set table: a key and, for a map, its value. A tree table moves keys between nodes when it deletes (as the JDK's does). */
internal open class MapNode(key: RValue, var value: RValue?) {
    var key: RValue = key
        internal set

    /** The `Map.Entry` object of this node, once a program asked for one. */
    var entry: com.javavisual.interp.java.eval.EntryV? = null
}

/** What a `put` found and did: for the `Op` step's [HashInfo] (null for a table that is not a hash table). */
internal class Put(val old: RValue?, val existed: Boolean, val info: HashInfo?, val resized: Boolean)

/**
 * Told, as a hash table works, what it does: the facts the Hash steps (rule 4.9) say. Each call comes when it happens, after
 * the learner's own `hashCode` or `equals` that it needed have run, so their steps come first.
 */
internal interface Probe {
    fun hashed(hash: Int)
    fun indexed(bucket: Int)
    fun compared(position: Int, other: RValue, same: Boolean)
    fun placed(position: Int)
    fun replaced(position: Int)
    fun resized(buckets: Int)
}

/** The three kinds of map and set (J9a, J9b): how a table orders what it holds. */
internal enum class TableKind { HASH, LINKED, TREE }

/** What every map or set table does, whatever order it keeps. */
internal interface MapTable {
    val kind: TableKind
    val size: Int

    /** Counts changes of the table: an iterator that sees another number than it started with fails. */
    val modCount: Int
    fun find(key: RValue): MapNode?
    fun containsKey(key: RValue): Boolean = find(key) != null
    fun get(key: RValue): RValue? = find(key)?.value

    /** `put`; with [onlyIfAbsent] (`putIfAbsent`, a set's `add`) an entry that has a value keeps it. */
    fun put(key: RValue, value: RValue?, onlyIfAbsent: Boolean = false, probe: Probe? = null): Put

    /** Takes [key] out. Gives back the node it was, or null. */
    fun remove(key: RValue, probe: Probe? = null): MapNode?
    fun clear()

    /** Every entry in the order a program walks them. */
    fun nodes(): List<MapNode>
    fun presize(count: Int) {}
}

/**
 * The table behind `HashMap` and `HashSet` (J9a; INTERPRETER_SPEC section 7 item 20), built as the JDK builds it so that
 * the order of walking it is the JDK's: `hash = h ^ (h >>> 16)`, a bucket is `hash & (n - 1)`, a new entry goes to the end
 * of its bucket's chain, the table doubles when the size passes 3/4 of it and a chain keeps its order when it is split.
 * Chains are never turned into trees (the JDK does that only from 64 buckets; its order inside a tree bin differs).
 * A chain of 9 in a table smaller than 64 doubles the table instead, as the JDK does.
 */
internal class HashTable(initialCapacity: Int = 0, private val linked: Boolean = false) : MapTable {
    class Node(val hash: Int, key: RValue, value: RValue?) : MapNode(key, value) {
        var next: Node? = null
    }

    /** A `LinkedHashMap` (and `LinkedHashSet`) is a hash table that also keeps its entries in the order they were put in. */
    private val order: LinkedHashSet<Node>? = if (linked) LinkedHashSet() else null

    override val kind: TableKind get() = if (linked) TableKind.LINKED else TableKind.HASH

    private var table: Array<Node?>? = null

    /** The size at which the table grows; before the first entry it holds the capacity to start with (0: the default, 16). */
    private var threshold = if (initialCapacity > 0) tableSizeFor(initialCapacity) else 0

    override var size = 0
        private set

    override var modCount = 0
        private set

    /** The number of buckets: 16 for a table that has no entry yet (a table that was asked for another size shows that). */
    val capacity: Int get() = table?.size ?: if (threshold > 0) threshold else DEFAULT_CAPACITY

    private fun spread(h: Int): Int = h xor (h ushr 16)

    private fun nodeOf(key: RValue): Node? {
        // The JDK works out the hash only when there is a table: a lookup in an empty map never asks the key for its `hashCode`.
        val tab = table ?: return null
        val h = spread(ObjectLib.hash(key))
        var e = tab[(tab.size - 1) and h]
        while (e != null) {
            // The JDK asks the key it was given: `key.equals(e.key)`, and only when the hashes are the same.
            if (e.hash == h && ObjectLib.same(key, e.key)) return e
            e = e.next
        }
        return null
    }

    override fun find(key: RValue): Node? = nodeOf(key)

    override fun nodes(): List<MapNode> = order?.toList() ?: chainNodes()

    override fun put(key: RValue, value: RValue?, onlyIfAbsent: Boolean, probe: Probe?): Put {
        val h = spread(ObjectLib.hash(key))
        probe?.hashed(h)
        if (table == null) resize()
        val tab = table!!
        val index = (tab.size - 1) and h
        probe?.indexed(index)
        val first = tab[index]
        if (first == null) {
            val node = Node(h, key, value)
            tab[index] = node
            order?.add(node)
            probe?.placed(0)
            return added(key, h, index, 0, collided = false, probe = probe)
        }
        var p: Node = first
        var position = 0
        while (true) {
            val same = p.hash == h && ObjectLib.same(key, p.key)
            probe?.compared(position, p.key, same)
            if (same) {
                val old = p.value
                if (!onlyIfAbsent || old == null) p.value = value
                probe?.replaced(position)
                return Put(old, true, HashInfo(key = NOT_SET, hash = h, bucket = index, chainPos = position, collided = false, replaced = true, resizedTo = null), false)
            }
            val next = p.next ?: break
            p = next
            position++
        }
        val appended = Node(h, key, value)
        p.next = appended
        order?.add(appended)
        probe?.placed(position + 1)
        val length = position + 2
        // A ninth entry in one bucket: a table under 64 buckets doubles (the JDK's treeifyBin) instead of making a tree.
        var treeifyResize: Int? = null
        if (length >= TREEIFY_THRESHOLD + 1 && tab.size < MIN_TREEIFY_CAPACITY) {
            resize()
            treeifyResize = table!!.size
            probe?.resized(treeifyResize)
        }
        return added(key, h, index, position + 1, collided = true, resizedBefore = treeifyResize, probe = probe)
    }

    private fun added(key: RValue, h: Int, index: Int, position: Int, collided: Boolean, resizedBefore: Int? = null, probe: Probe? = null): Put {
        modCount++
        size++
        var resizedTo: Int? = resizedBefore
        if (size > threshold) {
            resize()
            resizedTo = table!!.size
            probe?.resized(resizedTo)
        }
        return Put(null, false, HashInfo(key = NOT_SET, hash = h, bucket = index, chainPos = position, collided = collided, replaced = false, resizedTo = resizedTo), resizedTo != null)
    }

    override fun remove(key: RValue, probe: Probe?): Node? {
        val h = spread(ObjectLib.hash(key))
        probe?.hashed(h)
        val tab = table
        val index = ((tab?.size ?: capacity) - 1) and h
        probe?.indexed(index)
        located = Triple(h, index, 0)
        if (tab == null) return null
        var prev: Node? = null
        var e = tab[index]
        var position = 0
        while (e != null) {
            val same = e.hash == h && ObjectLib.same(key, e.key)
            probe?.compared(position, e.key, same)
            if (same) {
                located = Triple(h, index, position)
                if (prev == null) tab[index] = e.next else prev.next = e.next
                order?.remove(e)
                modCount++
                size--
                return e
            }
            prev = e
            e = e.next
            position++
            located = Triple(h, index, position)
        }
        return null
    }

    /** Where the last [remove] looked: `(hash, bucket, how far along the chain)`, for the `Op` step. */
    var located: Triple<Int, Int, Int> = Triple(0, 0, 0)
        private set

    override fun clear() {
        order?.clear()
        modCount++
        val tab = table
        if (tab != null && size > 0) {
            size = 0
            tab.fill(null)
        }
    }

    /** The doubling: each chain splits in two and both halves keep the order they had (the JDK's `resize`). */
    private fun resize() {
        val old = table
        val oldCap = old?.size ?: 0
        val oldThr = threshold
        val newCap: Int
        val newThr: Int
        if (oldCap > 0) {
            newCap = oldCap shl 1
            newThr = if (oldCap >= DEFAULT_CAPACITY) oldThr shl 1 else (newCap * LOAD_FACTOR).toInt()
        } else if (oldThr > 0) {
            newCap = oldThr
            newThr = (newCap * LOAD_FACTOR).toInt()
        } else {
            newCap = DEFAULT_CAPACITY
            newThr = (DEFAULT_CAPACITY * LOAD_FACTOR).toInt()
        }
        threshold = newThr
        val fresh = arrayOfNulls<Node>(newCap)
        table = fresh
        if (old != null) {
            for (j in 0 until oldCap) {
                var e = old[j]
                var loHead: Node? = null
                var loTail: Node? = null
                var hiHead: Node? = null
                var hiTail: Node? = null
                while (e != null) {
                    val next = e.next
                    e.next = null
                    if (e.hash and oldCap == 0) {
                        if (loTail == null) loHead = e else loTail.next = e
                        loTail = e
                    } else {
                        if (hiTail == null) hiHead = e else hiTail.next = e
                        hiTail = e
                    }
                    e = next
                }
                fresh[j] = loHead
                fresh[j + oldCap] = hiHead
            }
        }
    }

    /** `new HashMap<>(otherMap)` and `putAll` on a table with no entry yet: the JDK sizes the table for [count] entries first. */
    override fun presize(count: Int) {
        if (count <= 0) return
        if (table == null) {
            val t = (count / LOAD_FACTOR + 1.0f).toInt()
            if (t > threshold) threshold = tableSizeFor(t)
        } else {
            while (count > threshold && table!!.size < MAXIMUM_CAPACITY) resize()
        }
    }

    /** Every entry, bucket by bucket and along each chain: the order a program walks a `HashMap` in. */
    private fun chainNodes(): List<Node> {
        val out = ArrayList<Node>(size)
        val tab = table ?: return out
        for (head in tab) {
            var e = head
            while (e != null) {
                out.add(e)
                e = e.next
            }
        }
        return out
    }

    /** The buckets as the trace shows them (an empty table still shows its buckets). */
    fun snapshot(shown: (RValue) -> com.javavisual.trace.Value, shownValue: (RValue?) -> com.javavisual.trace.Value?): List<List<HashEntry>> {
        val tab = table
        if (tab == null) return List(capacity) { emptyList() }
        return tab.map { head ->
            val chain = ArrayList<HashEntry>(1)
            var e = head
            while (e != null) {
                chain.add(HashEntry(e.hash, shown(e.key), shownValue(e.value)))
                e = e.next
            }
            chain
        }
    }

    /** The first node along the walk that starts at bucket [from], or null: what an iterator uses. */
    fun firstNodeFrom(from: Int): Pair<Node, Int>? {
        val tab = table ?: return null
        var i = from
        while (i < tab.size) {
            tab[i]?.let { return it to i }
            i++
        }
        return null
    }

    fun bucketCount(): Int = table?.size ?: 0

    companion object {
        /** The key of a [HashInfo] made here: the caller puts the key as the trace shows it. */
        val NOT_SET: com.javavisual.trace.Value = com.javavisual.trace.Value.Unset
        const val DEFAULT_CAPACITY = 16
        const val LOAD_FACTOR = 0.75f
        const val MAXIMUM_CAPACITY = 1 shl 30
        const val TREEIFY_THRESHOLD = 8
        const val MIN_TREEIFY_CAPACITY = 64

        /** The smallest power of two that is at least [cap]. */
        fun tableSizeFor(cap: Int): Int {
            val n = -1 ushr Integer.numberOfLeadingZeros(cap - 1)
            return if (n < 0) 1 else if (n >= MAXIMUM_CAPACITY) MAXIMUM_CAPACITY else n + 1
        }
    }
}
