package com.javavisual.interp.java.lib

import com.javavisual.interp.java.eval.RValue

/**
 * The table behind `TreeMap` and `TreeSet` (J9b): `java.util.TreeMap`'s red-black tree, written as the JDK writes it so that the
 * learner's `compareTo` or `compare` is called as often and in the same order as the JDK calls it (a search goes down the tree
 * asking `compare(key, node.key)`, and the first key put into an empty map is compared with itself).
 *
 * [compare] is the order: the natural one of the keys, or a `Comparator`. [natural] says it is the natural one, so a `null`
 * key is refused before anything is compared.
 */
internal class TreeTable(private val compare: (RValue, RValue) -> Int, private val natural: Boolean) : MapTable {
    /** True when no `Comparator` was given: the values are in their own order (what the JDK calls a SORTED source). */
    val isNatural: Boolean get() = natural

    class Node(key: RValue, value: RValue?, var parent: Node?) : MapNode(key, value) {
        var left: Node? = null
        var right: Node? = null
        var black = true

        fun setKey(k: RValue) {
            key = k
        }
    }

    private var root: Node? = null
    override val kind: TableKind get() = TableKind.TREE
    override var size = 0
        private set
    override var modCount = 0
        private set

    private fun nullCheck(key: RValue) {
        if (natural && key === RValue.NullV) throw LibError("NullPointerException", null)
    }

    override fun find(key: RValue): MapNode? {
        nullCheck(key)
        var p = root
        while (p != null) {
            val c = compare(key, p.key)
            p = if (c < 0) p.left else if (c > 0) p.right else return p
        }
        return null
    }

    override fun put(key: RValue, value: RValue?, onlyIfAbsent: Boolean, probe: Probe?): Put {
        var t = root
        if (t == null) {
            // The JDK compares the first key with itself: it checks the key can be compared, and a learner's `compareTo` runs once.
            compare(key, key)
            root = Node(key, value, null)
            size = 1
            modCount++
            return Put(null, false, null, false)
        }
        nullCheck(key)
        var parent: Node
        var c: Int
        do {
            parent = t!!
            c = compare(key, parent.key)
            if (c < 0) {
                t = parent.left
            } else if (c > 0) {
                t = parent.right
            } else {
                val old = parent.value
                if (!onlyIfAbsent || old == null) parent.value = value
                return Put(old, true, null, false)
            }
        } while (t != null)
        val e = Node(key, value, parent)
        if (c < 0) parent.left = e else parent.right = e
        fixAfterInsertion(e)
        size++
        modCount++
        return Put(null, false, null, false)
    }

    override fun remove(key: RValue, probe: Probe?): MapNode? {
        val p = find(key) as Node? ?: return null
        val gone = MapNode(p.key, p.value)
        deleteEntry(p)
        return gone
    }

    override fun clear() {
        modCount++
        size = 0
        root = null
    }

    override fun nodes(): List<MapNode> {
        val out = ArrayList<MapNode>(size)
        var e = first()
        while (e != null) {
            out.add(e)
            e = successor(e)
        }
        return out
    }

    // ---- Navigation (`firstKey`, `lastKey`, `floor`, `ceiling`, `higher`, `lower`) ----

    fun first(): Node? {
        var p = root ?: return null
        while (p.left != null) p = p.left!!
        return p
    }

    fun last(): Node? {
        var p = root ?: return null
        while (p.right != null) p = p.right!!
        return p
    }

    fun ceiling(key: RValue): Node? {
        nullCheck(key)
        var p = root
        while (p != null) {
            val c = compare(key, p.key)
            if (c < 0) {
                if (p.left != null) p = p.left else return p
            } else if (c > 0) {
                if (p.right != null) {
                    p = p.right
                } else {
                    var parent = p.parent
                    var ch: Node = p
                    while (parent != null && ch === parent.right) {
                        ch = parent
                        parent = parent.parent
                    }
                    return parent
                }
            } else {
                return p
            }
        }
        return null
    }

    fun floor(key: RValue): Node? {
        nullCheck(key)
        var p = root
        while (p != null) {
            val c = compare(key, p.key)
            if (c > 0) {
                if (p.right != null) p = p.right else return p
            } else if (c < 0) {
                if (p.left != null) {
                    p = p.left
                } else {
                    var parent = p.parent
                    var ch: Node = p
                    while (parent != null && ch === parent.left) {
                        ch = parent
                        parent = parent.parent
                    }
                    return parent
                }
            } else {
                return p
            }
        }
        return null
    }

    fun higher(key: RValue): Node? {
        nullCheck(key)
        var p = root
        while (p != null) {
            val c = compare(key, p.key)
            if (c < 0) {
                if (p.left != null) p = p.left else return p
            } else {
                if (p.right != null) {
                    p = p.right
                } else {
                    var parent = p.parent
                    var ch: Node = p
                    while (parent != null && ch === parent.right) {
                        ch = parent
                        parent = parent.parent
                    }
                    return parent
                }
            }
        }
        return null
    }

    fun lower(key: RValue): Node? {
        nullCheck(key)
        var p = root
        while (p != null) {
            val c = compare(key, p.key)
            if (c > 0) {
                if (p.right != null) p = p.right else return p
            } else {
                if (p.left != null) {
                    p = p.left
                } else {
                    var parent = p.parent
                    var ch: Node = p
                    while (parent != null && ch === parent.left) {
                        ch = parent
                        parent = parent.parent
                    }
                    return parent
                }
            }
        }
        return null
    }

    /** Takes the first (or last) entry out and gives back a copy of it, or null when the map is empty. */
    fun pollFirst(): MapNode? = first()?.let { MapNode(it.key, it.value).also { _ -> deleteEntry(it) } }

    fun pollLast(): MapNode? = last()?.let { MapNode(it.key, it.value).also { _ -> deleteEntry(it) } }

    // ---- The red-black tree, as `java.util.TreeMap` has it ----

    private fun successor(t: Node?): Node? {
        if (t == null) return null
        if (t.right != null) {
            var p = t.right!!
            while (p.left != null) p = p.left!!
            return p
        }
        var p = t.parent
        var ch: Node = t
        while (p != null && ch === p.right) {
            ch = p
            p = p.parent
        }
        return p
    }

    private fun colorOf(p: Node?) = p?.black ?: true
    private fun parentOf(p: Node?) = p?.parent
    private fun setColor(p: Node?, black: Boolean) {
        if (p != null) p.black = black
    }

    private fun leftOf(p: Node?) = p?.left
    private fun rightOf(p: Node?) = p?.right

    private fun rotateLeft(p: Node?) {
        if (p == null) return
        val r = p.right!!
        p.right = r.left
        r.left?.parent = p
        r.parent = p.parent
        if (p.parent == null) root = r else if (p.parent!!.left === p) p.parent!!.left = r else p.parent!!.right = r
        r.left = p
        p.parent = r
    }

    private fun rotateRight(p: Node?) {
        if (p == null) return
        val l = p.left!!
        p.left = l.right
        l.right?.parent = p
        l.parent = p.parent
        if (p.parent == null) root = l else if (p.parent!!.right === p) p.parent!!.right = l else p.parent!!.left = l
        l.right = p
        p.parent = l
    }

    private fun fixAfterInsertion(node: Node) {
        var x: Node? = node
        x!!.black = false
        while (x != null && x !== root && !x.parent!!.black) {
            if (parentOf(x) === leftOf(parentOf(parentOf(x)))) {
                val y = rightOf(parentOf(parentOf(x)))
                if (!colorOf(y)) {
                    setColor(parentOf(x), true)
                    setColor(y, true)
                    setColor(parentOf(parentOf(x)), false)
                    x = parentOf(parentOf(x))
                } else {
                    if (x === rightOf(parentOf(x))) {
                        x = parentOf(x)
                        rotateLeft(x)
                    }
                    setColor(parentOf(x), true)
                    setColor(parentOf(parentOf(x)), false)
                    rotateRight(parentOf(parentOf(x)))
                }
            } else {
                val y = leftOf(parentOf(parentOf(x)))
                if (!colorOf(y)) {
                    setColor(parentOf(x), true)
                    setColor(y, true)
                    setColor(parentOf(parentOf(x)), false)
                    x = parentOf(parentOf(x))
                } else {
                    if (x === leftOf(parentOf(x))) {
                        x = parentOf(x)
                        rotateRight(x)
                    }
                    setColor(parentOf(x), true)
                    setColor(parentOf(parentOf(x)), false)
                    rotateLeft(parentOf(parentOf(x)))
                }
            }
        }
        root!!.black = true
    }

    private fun deleteEntry(node: Node) {
        var p = node
        modCount++
        size--
        if (p.left != null && p.right != null) {
            val s = successor(p)!!
            p.setKey(s.key)
            p.value = s.value
            p = s
        }
        val replacement = p.left ?: p.right
        if (replacement != null) {
            replacement.parent = p.parent
            if (p.parent == null) root = replacement else if (p === p.parent!!.left) p.parent!!.left = replacement else p.parent!!.right = replacement
            p.left = null
            p.right = null
            p.parent = null
            if (p.black) fixAfterDeletion(replacement)
        } else if (p.parent == null) {
            root = null
        } else {
            if (p.black) fixAfterDeletion(p)
            if (p.parent != null) {
                if (p === p.parent!!.left) p.parent!!.left = null else if (p === p.parent!!.right) p.parent!!.right = null
                p.parent = null
            }
        }
    }

    private fun fixAfterDeletion(node: Node) {
        var x: Node? = node
        while (x !== root && colorOf(x)) {
            if (x === leftOf(parentOf(x))) {
                var sib = rightOf(parentOf(x))
                if (!colorOf(sib)) {
                    setColor(sib, true)
                    setColor(parentOf(x), false)
                    rotateLeft(parentOf(x))
                    sib = rightOf(parentOf(x))
                }
                if (colorOf(leftOf(sib)) && colorOf(rightOf(sib))) {
                    setColor(sib, false)
                    x = parentOf(x)
                } else {
                    if (colorOf(rightOf(sib))) {
                        setColor(leftOf(sib), true)
                        setColor(sib, false)
                        rotateRight(sib)
                        sib = rightOf(parentOf(x))
                    }
                    setColor(sib, colorOf(parentOf(x)))
                    setColor(parentOf(x), true)
                    setColor(rightOf(sib), true)
                    rotateLeft(parentOf(x))
                    x = root
                }
            } else {
                var sib = leftOf(parentOf(x))
                if (!colorOf(sib)) {
                    setColor(sib, true)
                    setColor(parentOf(x), false)
                    rotateRight(parentOf(x))
                    sib = leftOf(parentOf(x))
                }
                if (colorOf(rightOf(sib)) && colorOf(leftOf(sib))) {
                    setColor(sib, false)
                    x = parentOf(x)
                } else {
                    if (colorOf(leftOf(sib))) {
                        setColor(rightOf(sib), true)
                        setColor(sib, false)
                        rotateLeft(sib)
                        sib = leftOf(parentOf(x))
                    }
                    setColor(sib, colorOf(parentOf(x)))
                    setColor(parentOf(x), true)
                    setColor(leftOf(sib), true)
                    rotateRight(parentOf(x))
                    x = root
                }
            }
        }
        setColor(x, true)
    }
}
