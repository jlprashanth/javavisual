package com.javavisual.interp.java.lib

import com.javavisual.interp.java.check.Colls
import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.eval.EntryV
import com.javavisual.interp.java.eval.HashV
import com.javavisual.interp.java.eval.IterV
import com.javavisual.interp.java.eval.Mutability
import com.javavisual.interp.java.eval.RValue
import com.javavisual.interp.java.eval.SeqV
import com.javavisual.interp.java.eval.ViewKind
import com.javavisual.interp.java.eval.ViewV
import com.javavisual.trace.SeqKind

/**
 * The collections of level J9a (INTERPRETER_SPEC section 6): what each class has, with its type arguments filled in, and what the
 * methods do. The messages of the exceptions are JDK 21's, per class (an `ArrayList` says `Index 7 out of bounds for length 3`, a
 * `LinkedList` `Index: 7, Size: 3`). A method that changes the collection is one `Op` step (rule 4.6, [LibMethod.changesColl]).
 */
internal object CollLib {
    // ---- Which classes there are ----

    /** The classes that have static methods of collections. */
    val staticOwners: Set<String> = setOf("List", "Collections")

    private val OBJECT = JType.OBJECT

    // ---- Methods of a receiver of static type [recv] ----

    /** The methods called [name] that a value of type [recv] has. */
    fun candidates(recv: JType.Coll, name: String): List<LibMethod> = table(recv).filter { it.name == name }

    /** Every name a value of type [recv] has a method of: for "Did you mean". */
    fun names(recv: JType.Coll): List<String> = table(recv).map { it.name }.distinct().sorted()

    private val cache = HashMap<JType.Coll, List<LibMethod>>()

    private fun table(recv: JType.Coll): List<LibMethod> = synchronized(cache) { cache.getOrPut(recv) { build(recv) } }

    private fun method(
        recv: JType.Coll,
        name: String,
        params: List<JType>,
        returns: JType,
        changes: Boolean = false,
        run: (LibEnv, RValue, List<RValue>) -> RValue,
    ): LibMethod = LibMethod(recv.name, name, false, params, returns) { env, self, args ->
        env.hashInfo = null
        run(env, self!!, args)
    }.also {
        it.changesColl = changes
        it.boxArgs = true
    }

    private fun build(recv: JType.Coll): List<LibMethod> {
        val e = recv.args.getOrElse(0) { OBJECT }
        val out = ArrayList<LibMethod>()
        fun add(name: String, params: List<JType>, returns: JType, changes: Boolean = false, run: (LibEnv, RValue, List<RValue>) -> RValue) {
            out.add(method(recv, name, params, returns, changes, run))
        }
        val name = recv.name
        val bool = JType.BOOLEAN
        val int = JType.INT
        val void = JType.VOID
        val collOfE = JType.Coll("Collection", listOf(e))

        // Every `Object` method, answered for collections too.
        add("equals", listOf(OBJECT), bool) { _, self, a -> RValue.BoolV(ObjectLib.same(self, a[0])) }
        add("hashCode", emptyList(), int) { _, self, _ -> RValue.IntV(ObjectLib.hash(self)) }
        add("toString", emptyList(), JType.STRING) { env, self, _ -> env.text(Format.text(self)) }

        when {
            name == "Map.Entry" -> {
                val k = recv.args.getOrElse(0) { OBJECT }
                val v = recv.args.getOrElse(1) { OBJECT }
                add("getKey", emptyList(), k) { _, self, _ -> (self as EntryV).node.key }
                add("getValue", emptyList(), v) { _, self, _ -> (self as EntryV).node.value ?: RValue.NullV }
                add("setValue", listOf(v), v, changes = true) { env, self, a ->
                    val entry = self as EntryV
                    val old = entry.node.value ?: RValue.NullV
                    entry.node.value = a[0]
                    env.machine.syncEntry(entry)
                    env.machine.syncHash(entry.owner)
                    old
                }
            }
            name == "Iterator" -> {
                add("hasNext", emptyList(), bool) { _, self, _ -> RValue.BoolV((self as IterV).hasNext()) }
                add("next", emptyList(), e, changes = true) { env, self, _ ->
                    val it = self as IterV
                    val value = it.next()
                    env.machine.syncIterator(it)
                    value
                }
                add("remove", emptyList(), void, changes = true) { env, self, _ ->
                    val it = self as IterV
                    it.remove()
                    syncSource(env, it.source)
                    env.machine.syncIterator(it)
                    RValue.NullV
                }
            }
            Colls.isMap(recv) -> {
                val k = recv.args.getOrElse(0) { OBJECT }
                val v = recv.args.getOrElse(1) { OBJECT }
                fun hm(self: RValue): HashV = self as HashV
                add("put", listOf(k, v), v, changes = true) { env, self, a ->
                    val map = hm(self)
                    val put = map.table.put(a[0], a[1])
                    env.hashInfo = put.info.copy(key = env.machine.toValue(a[0]))
                    env.machine.reserve(if (put.existed) 0 else 1)
                    env.machine.syncHash(map)
                    put.old ?: RValue.NullV
                }
                add("get", listOf(OBJECT), v) { _, self, a -> hm(self).table.get(a[0]) ?: RValue.NullV }
                add("getOrDefault", listOf(OBJECT, v), v) { _, self, a ->
                    val node = hm(self).table.find(a[0])
                    if (node != null) node.value ?: RValue.NullV else a[1]
                }
                add("containsKey", listOf(OBJECT), bool) { _, self, a -> RValue.BoolV(hm(self).table.containsKey(a[0])) }
                add("containsValue", listOf(OBJECT), bool) { _, self, a ->
                    RValue.BoolV(hm(self).table.nodes().any { ObjectLib.same(it.value ?: RValue.NullV, a[0]) })
                }
                add("remove", listOf(OBJECT), v, changes = true) { env, self, a ->
                    val map = hm(self)
                    val (h, bucket, pos) = map.table.locate(a[0])
                    val node = map.table.remove(a[0])
                    env.hashInfo = com.javavisual.trace.HashInfo(env.machine.toValue(a[0]), h, bucket, pos, collided = false, replaced = false, resizedTo = null)
                    env.machine.syncHash(map)
                    node?.value ?: RValue.NullV
                }
                add("putIfAbsent", listOf(k, v), v, changes = true) { env, self, a ->
                    val map = hm(self)
                    val put = map.table.put(a[0], a[1], onlyIfAbsent = true)
                    env.hashInfo = put.info.copy(key = env.machine.toValue(a[0]))
                    env.machine.reserve(if (put.existed) 0 else 1)
                    env.machine.syncHash(map)
                    put.old ?: RValue.NullV
                }
                add("size", emptyList(), int) { _, self, _ -> RValue.IntV(hm(self).table.size) }
                add("isEmpty", emptyList(), bool) { _, self, _ -> RValue.BoolV(hm(self).table.size == 0) }
                add("clear", emptyList(), void, changes = true) { env, self, _ ->
                    val map = hm(self)
                    map.table.clear()
                    env.machine.syncHash(map)
                    RValue.NullV
                }
                add("keySet", emptyList(), JType.Coll("Set", listOf(k))) { _, self, _ -> ViewV(hm(self), ViewKind.KEYS) }
                add("values", emptyList(), JType.Coll("Collection", listOf(v))) { _, self, _ -> ViewV(hm(self), ViewKind.VALUES) }
                add("entrySet", emptyList(), JType.Coll("Set", listOf(JType.Coll("Map.Entry", listOf(k, v))))) { _, self, _ ->
                    ViewV(hm(self), ViewKind.ENTRIES)
                }
                add("putAll", listOf(JType.Coll("Map", listOf(k, v))), void, changes = true) { env, self, a ->
                    val map = hm(self)
                    val other = a[0] as? HashV ?: env.fail("NullPointerException", null)
                    val nodes = other.table.nodes()
                    map.table.presize(nodes.size)
                    env.machine.reserve(nodes.size)
                    for (n in nodes) map.table.put(n.key, n.value)
                    env.machine.syncHash(map)
                    RValue.NullV
                }
            }
            else -> {
                // A collection of values: a list, a queue, a deque, a stack, a set, or `Collection` itself.
                add("size", emptyList(), int) { _, self, _ -> RValue.IntV(sizeOf(self)) }
                add("isEmpty", emptyList(), bool) { _, self, _ -> RValue.BoolV(sizeOf(self) == 0) }
                add("contains", listOf(OBJECT), bool) { env, self, a -> RValue.BoolV(containsIn(env, self, a[0])) }
                add("iterator", emptyList(), JType.Coll("Iterator", listOf(e))) { _, self, _ -> iteratorOf(self) }
                add("clear", emptyList(), void, changes = true) { env, self, _ -> clear(env, self); RValue.NullV }
                add("add", listOf(e), bool, changes = true) { env, self, a -> RValue.BoolV(addTo(env, self, a[0])) }
                add("remove", listOf(OBJECT), bool, changes = true) { env, self, a -> RValue.BoolV(removeObject(env, self, a[0])) }
                add("addAll", listOf(collOfE), bool, changes = true) { env, self, a -> RValue.BoolV(addAll(env, self, a[0])) }
                if (Colls.isList(recv)) listMethods(recv, e, ::add)
                if (Colls.isDeque(recv)) dequeMethods(recv, e, ::add)
                if (name == "Stack") stackMethods(e, ::add)
            }
        }
        return dedupe(out)
    }

    /** `LinkedList` has the methods of a list and of a deque; where the two say the same, one is kept. */
    private fun dedupe(list: List<LibMethod>): List<LibMethod> {
        val seen = HashSet<String>()
        return list.filter { seen.add(it.name + it.params.joinToString(",") { p -> p.display }) }
    }

    private fun listMethods(
        recv: JType.Coll,
        e: JType,
        add: (String, List<JType>, JType, Boolean, (LibEnv, RValue, List<RValue>) -> RValue) -> Unit,
    ) {
        val int = JType.INT
        add("add", listOf(int, e), JType.VOID, true) { env, self, a ->
            val s = self as SeqV
            val at = (a[0] as RValue.IntV).v
            growCheck(env, s)
            if (at < 0 || at > s.items.size) env.fail(positionError(s), positionMessage(s, at))
            env.machine.reserve(1)
            s.items.add(at, a[1])
            s.modCount++
            env.machine.syncSeq(s)
            RValue.NullV
        }
        add("addAll", listOf(int, JType.Coll("Collection", listOf(e), recv.diamond)), JType.BOOLEAN, true) { env, self, a ->
            val s = self as SeqV
            val at = (a[0] as RValue.IntV).v
            if (a[1] === RValue.NullV) env.fail("NullPointerException", null)
            growCheck(env, s)
            if (at < 0 || at > s.items.size) env.fail(positionError(s), positionMessage(s, at))
            val values = valuesOf(a[1])
            env.machine.reserve(values.size)
            s.items.addAll(at, values)
            if (values.isNotEmpty()) s.modCount++
            env.machine.syncSeq(s)
            RValue.BoolV(values.isNotEmpty())
        }
        add("get", listOf(int), e, false) { env, self, a ->
            val s = self as SeqV
            val at = (a[0] as RValue.IntV).v
            checkIndex(env, s, at)
            s.items[at]
        }
        add("set", listOf(int, e), e, true) { env, self, a ->
            val s = self as SeqV
            val at = (a[0] as RValue.IntV).v
            if (s.mutability == Mutability.READ_ONLY) env.fail("UnsupportedOperationException", null)
            checkIndex(env, s, at)
            val old = s.items[at]
            s.items[at] = a[1]
            env.machine.syncSeq(s)
            old
        }
        add("remove", listOf(int), e, true) { env, self, a ->
            val s = self as SeqV
            val at = (a[0] as RValue.IntV).v
            growCheck(env, s)
            checkIndex(env, s, at)
            val old = s.items.removeAt(at)
            s.modCount++
            env.machine.syncSeq(s)
            old
        }
        add("indexOf", listOf(OBJECT), int, false) { env, self, a -> RValue.IntV(indexIn(env, self as SeqV, a[0])) }
        add("lastIndexOf", listOf(OBJECT), int, false) { env, self, a ->
            val s = self as SeqV
            nullCheck(env, s, a[0])
            RValue.IntV(s.items.indexOfLast { ObjectLib.same(it, a[0]) })
        }
    }

    private fun dequeMethods(
        recv: JType.Coll,
        e: JType,
        add: (String, List<JType>, JType, Boolean, (LibEnv, RValue, List<RValue>) -> RValue) -> Unit,
    ) {
        val bool = JType.BOOLEAN
        val void = JType.VOID
        val isQueue = recv.name == "Queue"
        fun front(env: LibEnv, s: SeqV, remove: Boolean, fails: Boolean): RValue {
            if (s.items.isEmpty()) {
                if (fails) env.fail("NoSuchElementException", null)
                return RValue.NullV
            }
            val v = s.items[0]
            if (remove) removeAtIndex(env, s, 0)
            return v
        }
        fun back(env: LibEnv, s: SeqV, remove: Boolean, fails: Boolean): RValue {
            if (s.items.isEmpty()) {
                if (fails) env.fail("NoSuchElementException", null)
                return RValue.NullV
            }
            val v = s.items.last()
            if (remove) removeAtIndex(env, s, s.items.size - 1)
            return v
        }
        add("offer", listOf(e), bool, true) { env, self, a -> RValue.BoolV(addTo(env, self, a[0])) }
        add("remove", emptyList(), e, true) { env, self, _ -> front(env, self as SeqV, remove = true, fails = true) }
        add("poll", emptyList(), e, true) { env, self, _ -> front(env, self as SeqV, remove = true, fails = false) }
        add("element", emptyList(), e, false) { env, self, _ -> front(env, self as SeqV, remove = false, fails = true) }
        add("peek", emptyList(), e, false) { env, self, _ -> front(env, self as SeqV, remove = false, fails = false) }
        if (isQueue) return
        add("push", listOf(e), void, true) { env, self, a -> insertAt(env, self as SeqV, 0, a[0]); RValue.NullV }
        add("pop", emptyList(), e, true) { env, self, _ -> front(env, self as SeqV, remove = true, fails = true) }
        add("addFirst", listOf(e), void, true) { env, self, a -> insertAt(env, self as SeqV, 0, a[0]); RValue.NullV }
        add("addLast", listOf(e), void, true) { env, self, a -> insertAt(env, self as SeqV, (self as SeqV).items.size, a[0]); RValue.NullV }
        add("offerFirst", listOf(e), bool, true) { env, self, a -> insertAt(env, self as SeqV, 0, a[0]); RValue.BoolV(true) }
        add("offerLast", listOf(e), bool, true) { env, self, a -> insertAt(env, self as SeqV, (self as SeqV).items.size, a[0]); RValue.BoolV(true) }
        add("removeFirst", emptyList(), e, true) { env, self, _ -> front(env, self as SeqV, remove = true, fails = true) }
        add("removeLast", emptyList(), e, true) { env, self, _ -> back(env, self as SeqV, remove = true, fails = true) }
        add("pollFirst", emptyList(), e, true) { env, self, _ -> front(env, self as SeqV, remove = true, fails = false) }
        add("pollLast", emptyList(), e, true) { env, self, _ -> back(env, self as SeqV, remove = true, fails = false) }
        add("getFirst", emptyList(), e, false) { env, self, _ -> front(env, self as SeqV, remove = false, fails = true) }
        add("getLast", emptyList(), e, false) { env, self, _ -> back(env, self as SeqV, remove = false, fails = true) }
        add("peekFirst", emptyList(), e, false) { env, self, _ -> front(env, self as SeqV, remove = false, fails = false) }
        add("peekLast", emptyList(), e, false) { env, self, _ -> back(env, self as SeqV, remove = false, fails = false) }
    }

    /** `java.util.Stack`: the top is the last value. `push` gives the value back; `pop` and `peek` on an empty stack throw `EmptyStackException`. */
    private fun stackMethods(
        e: JType,
        add: (String, List<JType>, JType, Boolean, (LibEnv, RValue, List<RValue>) -> RValue) -> Unit,
    ) {
        add("push", listOf(e), e, true) { env, self, a -> insertAt(env, self as SeqV, self.items.size, a[0]); a[0] }
        add("pop", emptyList(), e, true) { env, self, _ ->
            val s = self as SeqV
            if (s.items.isEmpty()) env.fail("EmptyStackException", null)
            removeAtIndex(env, s, s.items.size - 1)
        }
        add("peek", emptyList(), e, false) { env, self, _ ->
            val s = self as SeqV
            if (s.items.isEmpty()) env.fail("EmptyStackException", null)
            s.items.last()
        }
        add("empty", emptyList(), JType.BOOLEAN, false) { _, self, _ -> RValue.BoolV((self as SeqV).items.isEmpty()) }
        add("search", listOf(OBJECT), JType.INT, false) { _, self, a ->
            val s = self as SeqV
            val i = s.items.indexOfLast { ObjectLib.same(it, a[0]) }
            RValue.IntV(if (i >= 0) s.items.size - i else -1)
        }
    }

    // ---- Seq helpers ----

    private fun growCheck(env: LibEnv, s: SeqV) {
        if (s.mutability != Mutability.FULL) env.fail("UnsupportedOperationException", null)
    }

    private fun nullCheck(env: LibEnv, s: SeqV, o: RValue) {
        // `List.of(...).contains(null)` and `ArrayDeque.contains(null)`'s cousins: the JDK's immutable lists refuse a null question.
        if (s.mutability == Mutability.READ_ONLY && o === RValue.NullV) env.fail("NullPointerException", null)
    }

    private fun indexIn(env: LibEnv, s: SeqV, o: RValue): Int {
        nullCheck(env, s, o)
        return s.items.indexOfFirst { ObjectLib.same(it, o) }
    }

    /** A class's own message for an index outside a list (JDK 21). */
    private fun checkIndex(env: LibEnv, s: SeqV, at: Int) {
        if (at >= 0 && at < s.items.size) return
        when (s.cls) {
            "LinkedList" -> env.fail("IndexOutOfBoundsException", "Index: $at, Size: ${s.items.size}")
            "Stack" -> if (at >= s.items.size) env.fail("ArrayIndexOutOfBoundsException", "Array index out of range: $at")
            else -> {}
        }
        env.fail("IndexOutOfBoundsException", "Index $at out of bounds for length ${s.items.size}")
    }

    private fun positionError(s: SeqV): String = if (s.cls == "Stack") "ArrayIndexOutOfBoundsException" else "IndexOutOfBoundsException"

    private fun positionMessage(s: SeqV, at: Int): String =
        if (s.cls == "Stack") "$at > ${s.items.size}" else "Index: $at, Size: ${s.items.size}"

    private fun insertAt(env: LibEnv, s: SeqV, at: Int, v: RValue) {
        growCheck(env, s)
        if (v === RValue.NullV && s.cls == "ArrayDeque") env.fail("NullPointerException", null)
        env.machine.reserve(1)
        s.items.add(at, v)
        s.modCount++
        env.machine.syncSeq(s)
    }

    private fun removeAtIndex(env: LibEnv, s: SeqV, at: Int): RValue {
        growCheck(env, s)
        val v = s.items.removeAt(at)
        s.modCount++
        env.machine.syncSeq(s)
        return v
    }

    // ---- Operations that work on any collection of values ----

    fun sizeOf(c: RValue): Int = when (c) {
        is SeqV -> c.items.size
        is HashV -> c.table.size
        is ViewV -> c.map.table.size
        else -> 0
    }

    private fun containsIn(env: LibEnv, c: RValue, o: RValue): Boolean = when (c) {
        is SeqV -> {
            nullCheck(env, c, o)
            c.items.any { ObjectLib.same(it, o) }
        }
        is HashV -> c.table.containsKey(o)
        is ViewV -> when (c.kind) {
            ViewKind.KEYS -> c.map.table.containsKey(o)
            ViewKind.VALUES -> c.map.table.nodes().any { ObjectLib.same(it.value ?: RValue.NullV, o) }
            ViewKind.ENTRIES -> o is EntryV && c.map.table.find(o.node.key)?.let { ObjectLib.same(it.value ?: RValue.NullV, o.node.value ?: RValue.NullV) } == true
        }
        else -> false
    }

    private fun clear(env: LibEnv, c: RValue) {
        when (c) {
            is SeqV -> {
                growCheck(env, c)
                c.items.clear()
                c.modCount++
                env.machine.syncSeq(c)
            }
            is HashV -> {
                c.table.clear()
                env.machine.syncHash(c)
            }
            is ViewV -> {
                c.map.table.clear()
                env.machine.syncHash(c.map)
            }
            else -> {}
        }
    }

    /** `add`: gives back whether the collection changed. */
    private fun addTo(env: LibEnv, c: RValue, v: RValue): Boolean = when (c) {
        is SeqV -> {
            insertAt(env, c, c.items.size, v)
            true
        }
        is HashV -> {
            val put = c.table.put(v, null)
            env.hashInfo = put.info.copy(key = env.machine.toValue(v))
            env.machine.reserve(if (put.existed) 0 else 1)
            env.machine.syncHash(c)
            !put.existed
        }
        else -> env.fail("UnsupportedOperationException", null)
    }

    private fun removeObject(env: LibEnv, c: RValue, o: RValue): Boolean = when (c) {
        is SeqV -> {
            growCheck(env, c)
            nullCheck(env, c, o)
            val at = c.items.indexOfFirst { ObjectLib.same(it, o) }
            if (at >= 0) {
                c.items.removeAt(at)
                c.modCount++
                env.machine.syncSeq(c)
            }
            at >= 0
        }
        is HashV -> {
            val (h, bucket, pos) = c.table.locate(o)
            val node = c.table.remove(o)
            env.hashInfo = com.javavisual.trace.HashInfo(env.machine.toValue(o), h, bucket, pos, collided = false, replaced = false, resizedTo = null)
            env.machine.syncHash(c)
            node != null
        }
        is ViewV -> {
            val node = when (c.kind) {
                ViewKind.KEYS -> c.map.table.find(o)
                ViewKind.VALUES -> c.map.table.nodes().firstOrNull { ObjectLib.same(it.value ?: RValue.NullV, o) }
                ViewKind.ENTRIES -> (o as? EntryV)?.node?.let { n -> c.map.table.find(n.key)?.takeIf { ObjectLib.same(it.value ?: RValue.NullV, n.value ?: RValue.NullV) } }
            }
            if (node != null) c.map.table.remove(node.key)
            env.machine.syncHash(c.map)
            node != null
        }
        else -> false
    }

    /** `addAll(other)`: every value of [other] in its order; true when something was added. */
    private fun addAll(env: LibEnv, c: RValue, other: RValue): Boolean {
        if (other === RValue.NullV) env.fail("NullPointerException", null)
        val values = valuesOf(other)
        when (c) {
            is SeqV -> {
                growCheck(env, c)
                if (c.cls == "ArrayDeque" && values.any { it === RValue.NullV }) env.fail("NullPointerException", null)
                env.machine.reserve(values.size)
                c.items.addAll(values)
                if (values.isNotEmpty()) c.modCount++
                env.machine.syncSeq(c)
            }
            is HashV -> {
                var changed = false
                for (v in values) {
                    val put = c.table.put(v, null)
                    if (!put.existed) {
                        env.machine.reserve(1)
                        changed = true
                    }
                }
                env.machine.syncHash(c)
                return changed
            }
            else -> env.fail("UnsupportedOperationException", null)
        }
        return values.isNotEmpty()
    }

    /** The values of a collection in the order a program walks them (a copy: the walk may change the collection). */
    fun valuesOf(c: RValue): List<RValue> = when (c) {
        is SeqV -> ArrayList(c.items)
        is HashV -> c.table.nodes().map { it.key }
        is ViewV -> c.map.table.nodes().map { projection(c.kind, c.map, it) }
        else -> emptyList()
    }

    private fun projection(kind: ViewKind, map: HashV, node: HashTable.Node): RValue = when (kind) {
        ViewKind.KEYS -> node.key
        ViewKind.VALUES -> node.value ?: RValue.NullV
        ViewKind.ENTRIES -> EntryV.of(map, node)
    }

    /** Syncs what shows the collection after an iterator changed it. */
    private fun syncSource(env: LibEnv, source: RValue) {
        when (source) {
            is SeqV -> env.machine.syncSeq(source)
            is HashV -> env.machine.syncHash(source)
            is ViewV -> env.machine.syncHash(source.map)
            else -> {}
        }
    }

    // ---- Iterators ----

    fun iteratorOf(c: RValue): IterV = when (c) {
        is SeqV -> SeqIter(c)
        is HashV -> HashIter(c, c) { it.key }
        is ViewV -> HashIter(c, c.map) { projection(c.kind, c.map, it) }
        else -> error("Not a collection")
    }

    /** What the JDK's list iterators do: `ArrayList`'s and `Vector`'s `hasNext` is `cursor != size`, `LinkedList`'s `cursor < size`, and `ArrayDeque`'s counts what is left. */
    private class SeqIter(private val seq: SeqV) : IterV() {
        override val source: RValue get() = seq
        private var cursor = 0
        private var lastRet = -1
        private var expected = seq.modCount
        private var remaining = seq.items.size
        private val isDeque = seq.cls == "ArrayDeque"
        private val isLinked = seq.cls == "LinkedList"
        override val given: Int get() = cursor

        override fun test(): String = when {
            isDeque -> "$remaining > 0"
            isLinked -> "$cursor < ${seq.items.size}"
            else -> "$cursor != ${seq.items.size}"
        }

        override fun hasNext(): Boolean = when {
            isDeque -> remaining > 0
            isLinked -> cursor < seq.items.size
            else -> cursor != seq.items.size
        }

        override fun next(): RValue {
            if (isDeque) {
                if (remaining <= 0) throw LibError("NoSuchElementException", null)
                // A slot that is empty means the deque was changed under the walk.
                if (cursor >= seq.items.size) throw LibError("ConcurrentModificationException", null)
                remaining--
            } else {
                if (seq.modCount != expected) throw LibError("ConcurrentModificationException", null)
                if (cursor >= seq.items.size) throw LibError("NoSuchElementException", null)
            }
            lastRet = cursor
            cursor++
            return seq.items[lastRet]
        }

        override fun remove() {
            if (lastRet < 0) throw LibError("IllegalStateException", null)
            if (!isDeque && seq.modCount != expected) throw LibError("ConcurrentModificationException", null)
            if (seq.mutability != Mutability.FULL) throw LibError("UnsupportedOperationException", null)
            seq.items.removeAt(lastRet)
            seq.modCount++
            cursor = lastRet
            lastRet = -1
            expected = seq.modCount
        }
    }

    /** The walk of a `HashMap`, `HashSet` or one of the map's windows: bucket by bucket (the JDK's `HashIterator`). */
    private class HashIter(
        override val source: RValue,
        private val map: HashV,
        private val project: (HashTable.Node) -> RValue,
    ) : IterV() {
        private val table = map.table
        private var nextNode: HashTable.Node?
        private var bucket: Int
        private var last: HashTable.Node? = null
        private var expected = table.modCount
        override var given: Int = 0
            private set

        init {
            val first = table.firstNodeFrom(0)
            nextNode = first?.first
            bucket = first?.second ?: table.bucketCount()
        }

        override fun test(): String = "$given < ${table.size}"

        override fun hasNext(): Boolean = nextNode != null

        override fun next(): RValue {
            if (table.modCount != expected) throw LibError("ConcurrentModificationException", null)
            val e = nextNode ?: throw LibError("NoSuchElementException", null)
            last = e
            val following = e.next
            if (following != null) {
                nextNode = following
            } else {
                val found = table.firstNodeFrom(bucket + 1)
                nextNode = found?.first
                bucket = found?.second ?: table.bucketCount()
            }
            given++
            return project(e)
        }

        override fun remove() {
            val node = last ?: throw LibError("IllegalStateException", null)
            if (table.modCount != expected) throw LibError("ConcurrentModificationException", null)
            table.remove(node.key)
            last = null
            expected = table.modCount
        }
    }

    // ---- Text, equality and hash codes ----

    /** `[a, b]` and `{k=v}`, as `AbstractCollection.toString` and `AbstractMap.toString` write them. */
    fun text(v: RValue, textOf: (RValue) -> String): String = when (v) {
        is SeqV -> joined(v.items, v, "(this Collection)", textOf)
        is HashV -> if (v.setLike) joined(v.table.nodes().map { it.key }, v, "(this Collection)", textOf) else mapText(v, textOf)
        is ViewV -> joined(valuesOf(v), v, "(this Collection)", textOf)
        is EntryV -> textOf(v.node.key) + "=" + textOf(v.node.value ?: RValue.NullV)
        else -> ""
    }

    private fun joined(items: List<RValue>, self: RValue, selfText: String, textOf: (RValue) -> String): String =
        items.joinToString(", ", "[", "]") { if (it === self) selfText else textOf(it) }

    private fun mapText(map: HashV, textOf: (RValue) -> String): String =
        map.table.nodes().joinToString(", ", "{", "}") {
            (if (it.key === map) "(this Map)" else textOf(it.key)) + "=" + (if (it.value === map) "(this Map)" else textOf(it.value ?: RValue.NullV))
        }

    /** Does a `List`'s `equals` apply (an `ArrayDeque` and an iterator have none of their own: they are equal to themselves only)? */
    private fun isListLike(v: RValue): Boolean = v is SeqV && v.cls != "ArrayDeque"

    private fun isSetLike(v: RValue): Boolean = (v is HashV && v.setLike) || (v is ViewV && v.kind != ViewKind.VALUES)

    /** `equals` of two collections, as the JDK has it. */
    fun equalsOf(a: RValue, b: RValue): Boolean = when {
        a === b -> true
        isListLike(a) -> isListLike(b) && (a as SeqV).items.size == (b as SeqV).items.size &&
            a.items.indices.all { ObjectLib.same(a.items[it], b.items[it]) }
        isSetLike(a) -> isSetLike(b) && sizeOf(a) == sizeOf(b) && valuesOf(a).all { x -> valuesOf(b).any { ObjectLib.same(x, it) } }
        a is HashV && !a.setLike -> b is HashV && !b.setLike && a.table.size == b.table.size &&
            a.table.nodes().all { n -> b.table.find(n.key)?.let { ObjectLib.same(it.value ?: RValue.NullV, n.value ?: RValue.NullV) } == true }
        a is EntryV -> b is EntryV && ObjectLib.same(a.node.key, b.node.key) &&
            ObjectLib.same(a.node.value ?: RValue.NullV, b.node.value ?: RValue.NullV)
        else -> false
    }

    /** `hashCode` of a collection, as the JDK has it; one without a `hashCode` of its own gets its place on the heap, as any object does. */
    fun hashOf(v: RValue): Int = when {
        isListLike(v) -> (v as SeqV).items.fold(1) { h, x -> 31 * h + ObjectLib.hash(x) }
        isSetLike(v) -> valuesOf(v).sumOf { ObjectLib.hash(it) }
        v is HashV -> v.table.nodes().sumOf { ObjectLib.hash(it.key) xor ObjectLib.hash(it.value ?: RValue.NullV) }
        v is EntryV -> ObjectLib.hash(v.node.key) xor ObjectLib.hash(v.node.value ?: RValue.NullV)
        v is SeqV -> (v.heapId?.n ?: 0) * 31
        v is ViewV -> (v.heapId?.n ?: 0) * 31
        v is IterV -> (v.heapId?.n ?: 0) * 31
        else -> 0
    }

    // ---- The constructors ----

    /** `new ArrayList<>()`, `new ArrayList<>(collection)`, ...: one per class and argument; found by the checker for `new`. */
    fun constructors(recv: JType.Coll): List<LibMethod> {
        val e = recv.args.getOrElse(0) { OBJECT }
        val collOfE = JType.Coll("Collection", listOf(e), recv.diamond)
        fun ctor(params: List<JType>, run: (LibEnv, List<RValue>) -> RValue) =
            LibMethod(recv.name, LibMethod.INIT, true, params, recv) { env, _, args -> run(env, args) }.also { it.boxArgs = true }
        return when (recv.name) {
            "ArrayList", "LinkedList", "Stack", "ArrayDeque" -> {
                val kind = if (recv.name == "ArrayDeque") SeqKind.DEQUE else if (recv.name == "Stack") SeqKind.STACK else SeqKind.LIST
                val list = ArrayList<LibMethod>()
                list.add(ctor(emptyList()) { env, _ -> env.machine.newSeq(recv.name, kind, emptyList()) })
                if (recv.name != "Stack") {
                    list.add(ctor(listOf(collOfE)) { env, a ->
                        if (a[0] === RValue.NullV) env.fail("NullPointerException", null)
                        val values = valuesOf(a[0])
                        if (recv.name == "ArrayDeque" && values.any { it === RValue.NullV }) env.fail("NullPointerException", null)
                        env.machine.newSeq(recv.name, kind, values)
                    })
                }
                if (recv.name == "ArrayList" || recv.name == "ArrayDeque") {
                    list.add(ctor(listOf(JType.INT)) { env, a ->
                        val n = (a[0] as RValue.IntV).v
                        if (n < 0 && recv.name == "ArrayList") env.fail("IllegalArgumentException", "Illegal Capacity: $n")
                        env.machine.newSeq(recv.name, kind, emptyList())
                    })
                }
                list
            }
            "HashSet" -> listOf(
                ctor(emptyList()) { env, _ -> env.machine.newHash("HashSet", true, HashTable()) },
                ctor(listOf(JType.INT)) { env, a ->
                    val n = (a[0] as RValue.IntV).v
                    if (n < 0) env.fail("IllegalArgumentException", "Illegal initial capacity: $n")
                    env.machine.newHash("HashSet", true, HashTable(n))
                },
                ctor(listOf(collOfE)) { env, a ->
                    if (a[0] === RValue.NullV) env.fail("NullPointerException", null)
                    val values = valuesOf(a[0])
                    val table = HashTable(maxOf((values.size / HashTable.LOAD_FACTOR).toInt() + 1, 16))
                    env.machine.reserve(values.size)
                    for (v in values) table.put(v, null)
                    env.machine.newHash("HashSet", true, table)
                },
            )
            "HashMap" -> {
                val k = recv.args.getOrElse(0) { OBJECT }
                val v = recv.args.getOrElse(1) { OBJECT }
                listOf(
                    ctor(emptyList()) { env, _ -> env.machine.newHash("HashMap", false, HashTable()) },
                    ctor(listOf(JType.INT)) { env, a ->
                        val n = (a[0] as RValue.IntV).v
                        if (n < 0) env.fail("IllegalArgumentException", "Illegal initial capacity: $n")
                        env.machine.newHash("HashMap", false, HashTable(n))
                    },
                    ctor(listOf(JType.Coll("Map", listOf(k, v), recv.diamond))) { env, a ->
                        val other = a[0] as? HashV ?: env.fail("NullPointerException", null)
                        val table = HashTable()
                        val nodes = other.table.nodes()
                        table.presize(nodes.size)
                        env.machine.reserve(nodes.size)
                        for (n in nodes) table.put(n.key, n.value)
                        env.machine.newHash("HashMap", false, table)
                    },
                )
            }
            else -> emptyList()
        }
    }

    // ---- Static methods: List.of, Arrays.asList, Collections ----

    /** `List.of(a, b, c)` and `Arrays.asList(a, b, c)` made of [count] values of type [element]. */
    fun listOfValues(owner: String, name: String, element: JType, count: Int, readOnly: Boolean): LibMethod {
        val result = JType.Coll("List", listOf(element))
        return LibMethod(owner, name, true, List(count) { element }, result) { env, _, args ->
            if (readOnly && args.any { it === RValue.NullV }) env.fail("NullPointerException", null)
            env.machine.newSeq(if (readOnly) "List" else "ArrayList", SeqKind.LIST, args, if (readOnly) Mutability.READ_ONLY else Mutability.FIXED_SIZE)
        }.also { it.boxArgs = true }
    }

    /**
     * `List.of(array)` and `Arrays.asList(array)`: a list of the values of an array of objects. It is a copy: a change to the list
     * does not write through to the array, as `Arrays.asList` would (a known difference).
     */
    fun listOfArray(element: JType, readOnly: Boolean): LibMethod {
        val result = JType.Coll("List", listOf(element))
        return LibMethod(if (readOnly) "List" else "Arrays", if (readOnly) "of" else "asList", true, listOf(JType.Arr(element)), result) { env, _, args ->
            val array = args[0] as? RValue.ArrayV ?: env.fail("NullPointerException", null)
            if (readOnly && array.elements.any { it === RValue.NullV }) env.fail("NullPointerException", null)
            env.machine.newSeq(
                if (readOnly) "List" else "ArrayList", SeqKind.LIST, array.elements.toList(),
                if (readOnly) Mutability.READ_ONLY else Mutability.FIXED_SIZE,
            )
        }
    }

    /** True for the element types `Collections.sort`, `max` and `min` can compare without a `Comparator`. */
    fun isNaturallyOrdered(type: JType): Boolean =
        type == JType.STRING || type == JType.INTEGER || type == JType.LONG_BOX || type == JType.DOUBLE_BOX ||
            type == JType.CHARACTER || type == JType.BOOLEAN_BOX

    private fun compareValues(a: RValue, b: RValue): Int = when {
        a is RValue.StrV && b is RValue.StrV -> a.text.compareTo(b.text)
        a is RValue.BoxV && b is RValue.BoxV -> when (val x = a.prim) {
            is RValue.IntV -> x.v.compareTo((b.prim as RValue.IntV).v)
            is RValue.LongV -> x.v.compareTo((b.prim as RValue.LongV).v)
            is RValue.DoubleV -> java.lang.Double.compare(x.v, (b.prim as RValue.DoubleV).v)
            is RValue.CharV -> x.v.compareTo((b.prim as RValue.CharV).v)
            is RValue.BoolV -> x.v.compareTo((b.prim as RValue.BoolV).v)
            else -> 0
        }
        else -> 0
    }

    /** `Collections.sort`, `reverse`, `swap`, `max` and `min`, for a list or collection of type [list] (checked: a list of naturally ordered values). */
    fun collectionsMethod(name: String, list: JType.Coll): LibMethod? {
        val e = list.args.getOrElse(0) { OBJECT }
        val listType = JType.Coll("List", listOf(e))
        fun make(params: List<JType>, returns: JType, changes: Boolean, run: (LibEnv, List<RValue>) -> RValue) =
            LibMethod("Collections", name, true, params, returns) { env, _, args -> run(env, args) }.also { it.changesColl = changes; it.boxArgs = true }
        return when (name) {
            "sort" -> make(listOf(listType), JType.VOID, true) { env, a ->
                val s = a[0] as? SeqV ?: env.fail("NullPointerException", null)
                if (s.mutability == Mutability.READ_ONLY) env.fail("UnsupportedOperationException", null)
                if (s.items.any { it === RValue.NullV }) env.fail("NullPointerException", null)
                val sorted = s.items.sortedWith(::compareValues)
                for (i in sorted.indices) s.items[i] = sorted[i]
                // `ArrayList.sort` and `Vector.sort` count as a change of the list; `LinkedList` sorts through `set`.
                if (s.cls != "LinkedList") s.modCount++
                env.machine.syncSeq(s)
                RValue.NullV
            }
            "reverse" -> make(listOf(listType), JType.VOID, true) { env, a ->
                val s = a[0] as? SeqV ?: env.fail("NullPointerException", null)
                if (s.mutability == Mutability.READ_ONLY && s.items.size > 1) env.fail("UnsupportedOperationException", null)
                s.items.reverse()
                env.machine.syncSeq(s)
                RValue.NullV
            }
            "swap" -> make(listOf(listType, JType.INT, JType.INT), JType.VOID, true) { env, a ->
                val s = a[0] as? SeqV ?: env.fail("NullPointerException", null)
                val i = (a[1] as RValue.IntV).v
                val j = (a[2] as RValue.IntV).v
                checkIndex(env, s, i)
                checkIndex(env, s, j)
                if (s.mutability == Mutability.READ_ONLY) env.fail("UnsupportedOperationException", null)
                val t = s.items[i]
                s.items[i] = s.items[j]
                s.items[j] = t
                env.machine.syncSeq(s)
                RValue.NullV
            }
            "max", "min" -> make(listOf(JType.Coll("Collection", listOf(e))), e, false) { env, a ->
                val values = valuesOf(a[0].also { if (it === RValue.NullV) env.fail("NullPointerException", null) })
                if (values.isEmpty()) env.fail("NoSuchElementException", null)
                var best = values[0]
                for (v in values.drop(1)) {
                    val c = compareValues(v, best)
                    if ((name == "max" && c > 0) || (name == "min" && c < 0)) best = v
                }
                best
            }
            else -> null
        }
    }
}
