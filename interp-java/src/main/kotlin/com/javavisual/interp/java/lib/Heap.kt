package com.javavisual.interp.java.lib

import com.javavisual.interp.java.eval.RValue
import com.javavisual.interp.java.eval.SeqV

/**
 * `java.util.PriorityQueue` (J9b): a binary heap in an array, written as the JDK writes it, so the order a program sees (printing
 * it, walking it) and the number and order of the learner's `compareTo` or `compare` calls are the JDK's. A queue is a [SeqV]
 * whose items are the heap's array.
 */
internal object Heap {
    private fun order(q: SeqV): (RValue, RValue) -> Int = Natural.by(q.comparator)

    /** `offer` and `add`: the value goes in at the end and moves up past every parent that is bigger. */
    fun offer(q: SeqV, e: RValue) {
        if (e === RValue.NullV) throw LibError("NullPointerException", null)
        // With the natural order the JDK casts the value to `Comparable` first, even when there is nothing to compare it with.
        if (q.comparator == null && e is RValue.ObjV && e.cls.jdkInterface("Comparable") == null) throw Natural.notComparable(e)
        q.modCount++
        val es = ArrayList(q.items)
        es.add(e)
        siftUp(es, es.size - 1, e, order(q))
        commit(q, es)
    }

    /** `poll`: the smallest, or null when there is none. The last value goes to the top and moves down. */
    fun poll(q: SeqV): RValue? {
        if (q.items.isEmpty()) return null
        q.modCount++
        val es = ArrayList(q.items)
        val result = es[0]
        val x = es.removeAt(es.size - 1)
        if (es.isNotEmpty()) siftDown(es, 0, x, es.size, order(q))
        commit(q, es)
        return result
    }

    /**
     * Takes the value at [i] out (`remove(Object)`, an iterator's `remove`). Gives back the value that was moved from the end to a
     * place before [i], when that happened (an iterator must still visit it), else null.
     */
    fun removeAt(q: SeqV, i: Int): RValue? {
        q.modCount++
        val es = ArrayList(q.items)
        val s = es.size - 1
        var moved: RValue? = null
        if (s == i) {
            es.removeAt(s)
        } else {
            val last = es.removeAt(s)
            siftDown(es, i, last, s, order(q))
            if (es[i] === last) {
                siftUp(es, i, last, order(q))
                if (es[i] !== last) moved = last
            }
        }
        commit(q, es)
        return moved
    }

    /** `new PriorityQueue<>(collection)`: the values are copied in as they are, then made into a heap. */
    fun heapify(q: SeqV) {
        val es = ArrayList(q.items)
        val n = es.size
        val compare = order(q)
        var i = (n ushr 1) - 1
        while (i >= 0) {
            siftDown(es, i, es[i], n, compare)
            i--
        }
        commit(q, es)
    }

    private fun commit(q: SeqV, es: List<RValue>) {
        q.items.clear()
        q.items.addAll(es)
    }

    private fun siftUp(es: MutableList<RValue>, from: Int, x: RValue, compare: (RValue, RValue) -> Int) {
        var k = from
        while (k > 0) {
            val parent = (k - 1) ushr 1
            val e = es[parent]
            if (compare(x, e) >= 0) break
            es[k] = e
            k = parent
        }
        es[k] = x
    }

    private fun siftDown(es: MutableList<RValue>, from: Int, x: RValue, n: Int, compare: (RValue, RValue) -> Int) {
        var k = from
        val half = n ushr 1
        while (k < half) {
            var child = (k shl 1) + 1
            var c = es[child]
            val right = child + 1
            if (right < n && compare(c, es[right]) > 0) {
                child = right
                c = es[child]
            }
            if (compare(x, c) <= 0) break
            es[k] = c
            k = child
        }
        es[k] = x
    }
}
