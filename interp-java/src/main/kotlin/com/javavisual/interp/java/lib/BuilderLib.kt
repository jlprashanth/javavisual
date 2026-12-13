package com.javavisual.interp.java.lib

import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.eval.RValue

/**
 * `StringBuilder` (J7). It changes in place: every method that changes it ([LibMethod.changesBuilder]) is one `Op`
 * step of its own (rule 4.6), and the heap of the trace shows the new text from that step on. The messages of
 * `StringIndexOutOfBoundsException` are JDK 21's.
 */
internal object BuilderLib {
    private fun reading(name: String, params: List<JType>, returns: JType, run: (LibEnv, RValue.BuilderV, List<RValue>) -> RValue) =
        LibMethod("StringBuilder", name, false, params, returns) { env, receiver, args -> run(env, receiver as RValue.BuilderV, args) }

    /** A method that changes the builder. [run] changes [RValue.BuilderV.text]; the heap and the limit are looked after here. */
    private fun changing(name: String, params: List<JType>, returns: JType, run: (LibEnv, RValue.BuilderV, List<RValue>) -> RValue) =
        LibMethod("StringBuilder", name, false, params, returns) { env, receiver, args ->
            val builder = receiver as RValue.BuilderV
            val result = run(env, builder, args)
            env.limit(builder)
            env.machine.updateBuilder(builder)
            result
        }.also { it.changesBuilder = true }

    private fun ctor(params: List<JType>, run: (LibEnv, List<RValue>) -> RValue) =
        LibMethod("StringBuilder", LibMethod.INIT, true, params, JType.STRING_BUILDER) { env, _, args -> run(env, args) }

    private fun int(v: RValue): Int = (v as RValue.IntV).v

    /** What `append` and `insert` write for a value of the type the method was picked for. */
    private fun written(env: LibEnv, v: RValue): String = when (v) {
        is RValue.ArrayV -> if (v.jtype.element == JType.CHAR) v.elements.joinToString("") { (it as RValue.CharV).v.toString() } else Format.text(v)
        else -> Format.text(v)
    }

    private val APPENDABLE = listOf(
        JType.STRING, JType.CHAR, JType.INT, JType.LONG, JType.FLOAT, JType.DOUBLE, JType.BOOLEAN,
        JType.Arr(JType.CHAR), JType.OBJECT,
    )

    private val appends = APPENDABLE.map { type ->
        changing("append", listOf(type), JType.STRING_BUILDER) { env, b, a ->
            b.text.append(written(env, a[0]))
            b
        }
    }

    private val inserts = APPENDABLE.map { type ->
        changing("insert", listOf(JType.INT, type), JType.STRING_BUILDER) { env, b, a ->
            val offset = int(a[0])
            if (offset < 0 || offset > b.text.length) StringLib.rangeError(env, offset, b.text.length, b.text.length)
            if (a[1] === b) {
                insertSelf(b, offset)
            } else {
                b.text.insert(offset, written(env, a[1]))
            }
            b
        }
    }

    /**
     * `sb.insert(k, sb)`. The JDK makes room first and then copies the characters of the builder one by one out of the
     * builder itself, so the second half of the copy is read from text that has already moved: `"xyz".insert(1, itself)` is
     * `xxxxyz`, not `xxyzyz`. Done the same way here so that the text is the JDK's.
     */
    private fun insertSelf(b: RValue.BuilderV, offset: Int) {
        val length = b.text.length
        val moved = b.text.toString()
        val buffer = CharArray(length * 2)
        for (i in 0 until offset) buffer[i] = moved[i]
        for (i in offset until length) buffer[i + length] = moved[i]
        for (i in 0 until length) buffer[offset + i] = buffer[i]
        b.text.setLength(0)
        b.text.append(buffer)
    }

    /** Where a range `[start, end)` lies after `end` is cut back to the length, as `delete` and `replace` do. */
    private fun checkedRange(env: LibEnv, b: RValue.BuilderV, start: Int, end: Int): Int {
        val length = b.text.length
        val to = if (end > length) length else end
        if (start < 0 || start > to) StringLib.rangeError(env, start, to, length)
        return to
    }

    private fun checkIndex(env: LibEnv, b: RValue.BuilderV, index: Int) {
        if (index < 0 || index >= b.text.length) StringLib.indexError(env, index, b.text.length)
    }

    private val others = listOf(
        reading("length", emptyList(), JType.INT) { _, b, _ -> RValue.IntV(b.text.length) },
        reading("isEmpty", emptyList(), JType.BOOLEAN) { _, b, _ -> RValue.BoolV(b.text.isEmpty()) },
        reading("charAt", listOf(JType.INT), JType.CHAR) { env, b, a ->
            val i = int(a[0])
            checkIndex(env, b, i)
            RValue.CharV(b.text[i])
        },
        reading("toString", emptyList(), JType.STRING) { env, b, _ -> env.text(b.text.toString()) },
        reading("equals", listOf(JType.OBJECT), JType.BOOLEAN) { _, b, a -> RValue.BoolV(a[0] === b) },
        reading("indexOf", listOf(JType.STRING), JType.INT) { env, b, a -> RValue.IntV(b.text.indexOf(StringLib.textOf(env, a[0]))) },
        reading("indexOf", listOf(JType.STRING, JType.INT), JType.INT) { env, b, a ->
            RValue.IntV(b.text.indexOf(StringLib.textOf(env, a[0]), int(a[1])))
        },
        reading("lastIndexOf", listOf(JType.STRING), JType.INT) { env, b, a -> RValue.IntV(b.text.lastIndexOf(StringLib.textOf(env, a[0]))) },
        reading("substring", listOf(JType.INT), JType.STRING) { env, b, a ->
            val start = int(a[0])
            if (start < 0 || start > b.text.length) StringLib.rangeError(env, start, b.text.length, b.text.length)
            env.text(b.text.substring(start))
        },
        reading("substring", listOf(JType.INT, JType.INT), JType.STRING) { env, b, a ->
            val start = int(a[0])
            val end = int(a[1])
            if (start < 0 || start > end || end > b.text.length) StringLib.rangeError(env, start, end, b.text.length)
            env.text(b.text.substring(start, end))
        },
        changing("reverse", emptyList(), JType.STRING_BUILDER) { _, b, _ ->
            b.text.reverse()
            b
        },
        changing("deleteCharAt", listOf(JType.INT), JType.STRING_BUILDER) { env, b, a ->
            val i = int(a[0])
            checkIndex(env, b, i)
            b.text.deleteCharAt(i)
            b
        },
        changing("delete", listOf(JType.INT, JType.INT), JType.STRING_BUILDER) { env, b, a ->
            val start = int(a[0])
            val end = checkedRange(env, b, start, int(a[1]))
            b.text.delete(start, end)
            b
        },
        changing("replace", listOf(JType.INT, JType.INT, JType.STRING), JType.STRING_BUILDER) { env, b, a ->
            val start = int(a[0])
            val end = checkedRange(env, b, start, int(a[1]))
            b.text.replace(start, end, StringLib.textOf(env, a[2]))
            b
        },
        changing("setCharAt", listOf(JType.INT, JType.CHAR), JType.VOID) { env, b, a ->
            val i = int(a[0])
            checkIndex(env, b, i)
            b.text.setCharAt(i, (a[1] as RValue.CharV).v)
            RValue.NullV
        },
        changing("setLength", listOf(JType.INT), JType.VOID) { env, b, a ->
            val length = int(a[0])
            if (length < 0) env.fail("StringIndexOutOfBoundsException", "String index out of range: $length")
            // A longer length is first made as a String of that many characters, so the limit is not passed in memory.
            b.text.setLength(minOf(length, env.textRoom + 1))
            RValue.NullV
        },
        ctor(emptyList()) { env, _ -> env.machine.newBuilder("") },
        ctor(listOf(JType.INT)) { env, a ->
            val capacity = int(a[0])
            if (capacity < 0) env.fail("NegativeArraySizeException", capacity.toString())
            env.machine.newBuilder("")
        },
        ctor(listOf(JType.STRING)) { env, a -> env.machine.newBuilder(env.clip(StringLib.textOf(env, a[0]))) },
        ctor(listOf(JType.CHAR_SEQUENCE)) { env, a -> env.machine.newBuilder(env.clip(StringLib.textOf(env, a[0]))) },
    )

    val methods: List<LibMethod> = appends + inserts + others
}
