package com.javavisual.interp.java.lib

import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.eval.RValue
import java.util.Locale

/**
 * `String` (J1b and J7). A method that has nothing to change gives back the receiver itself, as the JDK does
 * (`toUpperCase` on "JAVA", `trim` on "java", `substring(0)`, `replace` of a letter that is not there, `concat("")`,
 * `repeat(1)`), so `==` on the result is true exactly when it is in Java. The messages of `StringIndexOutOfBoundsException`
 * are JDK 21's (INTERPRETER_SPEC section 7); the phone's own runtime may word them differently.
 */
internal object StringLib {
    private fun inst(name: String, params: List<JType>, returns: JType, run: (LibEnv, RValue.StrV, List<RValue>) -> RValue) =
        LibMethod("String", name, false, params, returns) { env, receiver, args -> run(env, receiver as RValue.StrV, args) }

    private fun stat(name: String, params: List<JType>, returns: JType, run: (LibEnv, List<RValue>) -> RValue) =
        LibMethod("String", name, true, params, returns) { env, _, args -> run(env, args) }

    private fun ctor(params: List<JType>, run: (LibEnv, List<RValue>) -> RValue) =
        LibMethod("String", LibMethod.INIT, true, params, JType.STRING) { env, _, args -> run(env, args) }

    private fun int(v: RValue): Int = (v as RValue.IntV).v

    /** The text of a `String` or `StringBuilder` argument; `null` is a NullPointerException, as in Java. */
    fun textOf(env: LibEnv, v: RValue): String = when (v) {
        is RValue.StrV -> v.text
        is RValue.BuilderV -> v.text.toString()
        else -> env.fail("NullPointerException", "Cannot use null as the text of this call.")
    }

    /** `Range [2, 1) out of bounds for length 3`: the JDK 21 message of `substring` and of the `StringBuilder` range methods. */
    fun rangeError(env: LibEnv, from: Int, to: Int, length: Int): Nothing =
        env.fail("StringIndexOutOfBoundsException", "Range [$from, $to) out of bounds for length $length")

    /** `Index 3 out of bounds for length 3`: the JDK 21 message of `charAt`. */
    fun indexError(env: LibEnv, index: Int, length: Int): Nothing =
        env.fail("StringIndexOutOfBoundsException", "Index $index out of bounds for length $length")

    private fun substring(env: LibEnv, self: RValue.StrV, from: Int, to: Int): RValue {
        val s = self.text
        if (from < 0 || from > to || to > s.length) rangeError(env, from, to, s.length)
        return when {
            from == 0 && to == s.length -> self
            // The JDK gives back its one empty String.
            from == to -> env.interned("")
            else -> env.text(s.substring(from, to))
        }
    }

    /** `toUpperCase` and `toLowerCase`: the same object when no letter changes. */
    private fun mapped(env: LibEnv, self: RValue.StrV, changed: String): RValue = if (changed == self.text) self else env.text(changed)

    private fun replaceChar(env: LibEnv, self: RValue.StrV, old: Char, new: Char): RValue =
        if (old == new || self.text.indexOf(old) < 0) self else env.text(self.text.replace(old, new))

    private fun replaceText(env: LibEnv, self: RValue.StrV, target: String, replacement: String): RValue {
        val s = self.text
        if (target.length == 1 && replacement.length == 1) return replaceChar(env, self, target[0], replacement[0])
        if (target.isEmpty()) {
            // Between every two characters, and at both ends.
            if (replacement.length.toLong() * (s.length + 1L) + s.length > env.textRoom) {
                return env.text(buildString { for (c in s) { append(replacement); append(c) }; append(replacement) }.take(env.textRoom + 1))
            }
            return env.text(buildString { for (c in s) { append(replacement); append(c) }; append(replacement) })
        }
        if (s.indexOf(target) < 0) return self
        return env.text(s.replace(target, replacement))
    }

    /** `"ab".repeat(3)`, never longer than the limit. */
    private fun repeated(env: LibEnv, self: RValue.StrV, count: Int): RValue {
        if (count < 0) env.fail("IllegalArgumentException", "count is negative: $count")
        val s = self.text
        if (count == 1) return self
        if (count == 0 || s.isEmpty()) return env.interned("")
        if (s.length.toLong() * count > env.textRoom) {
            val sb = StringBuilder()
            while (sb.length <= env.textRoom) sb.append(s)
            return env.text(sb.toString())
        }
        return env.text(s.repeat(count))
    }

    /**
     * `split` with a literal separator, or `\\s+`. Java drops the empty strings at the end (limit 0); a text with
     * no separator in it comes back as an array holding that same String.
     */
    private fun split(env: LibEnv, self: RValue.StrV, separator: String, limit: Int): RValue {
        val s = self.text
        val pieces = ArrayList<String>()
        if (separator == WHITESPACE) {
            var start = 0
            val regex = Regex("\\s+")
            for (m in regex.findAll(s)) {
                if (limit > 0 && pieces.size == limit - 1) break
                // A match of the empty string at the very start does not make an empty first piece; \\s+ is never empty.
                pieces.add(s.substring(start, m.range.first))
                start = m.range.last + 1
            }
            if (pieces.isEmpty()) return array(env, listOf(self))
            pieces.add(s.substring(start))
        } else if (separator.isEmpty()) {
            if (s.isEmpty()) return array(env, listOf(self))
            for ((i, c) in s.withIndex()) {
                if (limit > 0 && pieces.size == limit - 1) {
                    pieces.add(s.substring(i))
                    break
                }
                pieces.add(c.toString())
            }
        } else {
            var start = 0
            while (true) {
                if (limit > 0 && pieces.size == limit - 1) break
                val at = s.indexOf(separator, start)
                if (at < 0) break
                pieces.add(s.substring(start, at))
                start = at + separator.length
            }
            if (pieces.isEmpty()) return array(env, listOf(self))
            pieces.add(s.substring(start))
        }
        if (limit == 0) while (pieces.isNotEmpty() && pieces.last().isEmpty()) pieces.removeAt(pieces.lastIndex)
        return array(env, pieces.map { env.text(it) })
    }

    private const val WHITESPACE = "\\s+"

    private fun array(env: LibEnv, items: List<RValue>): RValue {
        env.machine.reserve(items.size)
        return env.machine.newArray(JType.Arr(JType.STRING), items.toTypedArray())
    }

    private fun toChars(env: LibEnv, self: RValue.StrV): RValue {
        env.machine.reserve(self.text.length)
        return env.machine.newArray(JType.Arr(JType.CHAR), Array(self.text.length) { RValue.CharV(self.text[it]) })
    }

    // ---- indexOf and lastIndexOf: char, int and String forms, with and without a start ----

    private fun indexOfChar(s: String, code: Int, from: Int): Int =
        if (code !in 0..0xFFFF) -1 else s.indexOf(code.toChar(), from)

    private fun lastIndexOfChar(s: String, code: Int, from: Int): Int =
        if (code !in 0..0xFFFF) -1 else s.lastIndexOf(code.toChar(), from)

    private fun codeOf(v: RValue): Int = when (v) {
        is RValue.CharV -> v.v.code
        else -> int(v)
    }

    private fun searches(name: String, last: Boolean): List<LibMethod> {
        val byText: (String, String, Int) -> Int = if (last) { s, t, from -> s.lastIndexOf(t, from) } else { s, t, from -> s.indexOf(t, from) }
        val byChar: (String, Int, Int) -> Int = if (last) ::lastIndexOfChar else ::indexOfChar
        val none = if (last) Int.MAX_VALUE else 0
        return buildList {
            add(inst(name, listOf(JType.STRING), JType.INT) { env, s, a -> RValue.IntV(byText(s.text, textOf(env, a[0]), none)) })
            add(inst(name, listOf(JType.STRING, JType.INT), JType.INT) { env, s, a -> RValue.IntV(byText(s.text, textOf(env, a[0]), int(a[1]))) })
            for (kind in listOf(JType.CHAR, JType.INT)) {
                add(inst(name, listOf(kind), JType.INT) { _, s, a -> RValue.IntV(byChar(s.text, codeOf(a[0]), none)) })
                add(inst(name, listOf(kind, JType.INT), JType.INT) { _, s, a -> RValue.IntV(byChar(s.text, codeOf(a[0]), int(a[1]))) })
            }
        }
    }

    // ---- String.valueOf ----

    private fun valueOf(param: JType) =
        stat("valueOf", listOf(param), JType.STRING) { env, args -> env.text(Format.text(args[0])) }

    /** `String.valueOf(Object)`: a String comes back as it is, `null` as the one text "null". */
    private val valueOfObject = stat("valueOf", listOf(JType.OBJECT), JType.STRING) { env, args ->
        when (val v = args[0]) {
            is RValue.StrV -> v
            RValue.NullV -> env.interned("null")
            else -> env.text(Format.text(v))
        }
    }

    private val valueOfChars = stat("valueOf", listOf(JType.Arr(JType.CHAR)), JType.STRING) { env, args ->
        val array = args[0] as? RValue.ArrayV ?: env.fail("NullPointerException", "Cannot read the array length because the array is null.")
        env.text(array.elements.joinToString("") { (it as RValue.CharV).v.toString() })
    }

    // ---- String.join and String.format ----

    /** The extra arguments of a variable-length call: one array of objects stands for its elements, as in Java. */
    fun spread(extras: List<RValue>): List<RValue> {
        val only = extras.singleOrNull()
        return if (only is RValue.ArrayV && !only.jtype.element.let { it.isNumeric || it == JType.BOOLEAN }) only.elements.toList() else extras
    }

    private val join = stat("join", listOf(JType.CHAR_SEQUENCE), JType.STRING) { env, args ->
        val separator = textOf(env, args[0])
        val items = spread(args.drop(1))
        env.text(items.joinToString(separator) { if (it === RValue.NullV) "null" else textOf(env, it) })
    }.also { it.variadic = JType.CHAR_SEQUENCE }

    private val format = stat("format", listOf(JType.STRING), JType.STRING) { env, args ->
        env.text(Printf.format(env, args[0], spread(args.drop(1))))
    }.also { it.variadic = JType.OBJECT }

    val methods: List<LibMethod> = listOf(
        inst("length", emptyList(), JType.INT) { _, s, _ -> RValue.IntV(s.text.length) },
        inst("charAt", listOf(JType.INT), JType.CHAR) { env, s, args ->
            val i = int(args[0])
            if (i < 0 || i >= s.text.length) indexError(env, i, s.text.length)
            RValue.CharV(s.text[i])
        },
        inst("isEmpty", emptyList(), JType.BOOLEAN) { _, s, _ -> RValue.BoolV(s.text.isEmpty()) },
        inst("equals", listOf(JType.OBJECT), JType.BOOLEAN) { _, s, args ->
            val other = args[0]
            RValue.BoolV(other is RValue.StrV && other.text == s.text)
        },
        inst("equalsIgnoreCase", listOf(JType.STRING), JType.BOOLEAN) { _, s, args ->
            val other = args[0]
            RValue.BoolV(other is RValue.StrV && other.text.equals(s.text, ignoreCase = true))
        },
        inst("compareTo", listOf(JType.STRING), JType.INT) { env, s, args -> RValue.IntV(s.text.compareTo(textOf(env, args[0]))) },
        inst("hashCode", emptyList(), JType.INT) { _, s, _ -> RValue.IntV(s.text.hashCode()) },
        inst("compareToIgnoreCase", listOf(JType.STRING), JType.INT) { env, s, args ->
            RValue.IntV(s.text.compareTo(textOf(env, args[0]), ignoreCase = true))
        },
        inst("toString", emptyList(), JType.STRING) { _, s, _ -> s },
        inst("substring", listOf(JType.INT), JType.STRING) { env, s, a -> substring(env, s, int(a[0]), s.text.length) },
        inst("substring", listOf(JType.INT, JType.INT), JType.STRING) { env, s, a -> substring(env, s, int(a[0]), int(a[1])) },
        inst("contains", listOf(JType.CHAR_SEQUENCE), JType.BOOLEAN) { env, s, a -> RValue.BoolV(s.text.contains(textOf(env, a[0]))) },
        inst("startsWith", listOf(JType.STRING), JType.BOOLEAN) { env, s, a -> RValue.BoolV(s.text.startsWith(textOf(env, a[0]))) },
        inst("startsWith", listOf(JType.STRING, JType.INT), JType.BOOLEAN) { env, s, a ->
            RValue.BoolV(s.text.startsWith(textOf(env, a[0]), int(a[1])))
        },
        inst("endsWith", listOf(JType.STRING), JType.BOOLEAN) { env, s, a -> RValue.BoolV(s.text.endsWith(textOf(env, a[0]))) },
        inst("toUpperCase", emptyList(), JType.STRING) { env, s, _ -> mapped(env, s, s.text.uppercase(Locale.ROOT)) },
        inst("toLowerCase", emptyList(), JType.STRING) { env, s, _ -> mapped(env, s, s.text.lowercase(Locale.ROOT)) },
        // Java's trim cuts every character up to and including the space (code 32), not only white space.
        inst("trim", emptyList(), JType.STRING) { env, s, _ -> mapped(env, s, s.text.trim { it <= ' ' }) },
        inst("concat", listOf(JType.STRING), JType.STRING) { env, s, a ->
            val other = textOf(env, a[0])
            if (other.isEmpty()) s else env.text(s.text + other)
        },
        inst("replace", listOf(JType.CHAR, JType.CHAR), JType.STRING) { env, s, a ->
            replaceChar(env, s, (a[0] as RValue.CharV).v, (a[1] as RValue.CharV).v)
        },
        inst("replace", listOf(JType.CHAR_SEQUENCE, JType.CHAR_SEQUENCE), JType.STRING) { env, s, a ->
            replaceText(env, s, textOf(env, a[0]), textOf(env, a[1]))
        },
        inst("repeat", listOf(JType.INT), JType.STRING) { env, s, a -> repeated(env, s, int(a[0])) },
        inst("split", listOf(JType.STRING), JType.Arr(JType.STRING)) { env, s, a -> split(env, s, textOf(env, a[0]), 0) },
        inst("split", listOf(JType.STRING, JType.INT), JType.Arr(JType.STRING)) { env, s, a -> split(env, s, textOf(env, a[0]), int(a[1])) },
        inst("toCharArray", emptyList(), JType.Arr(JType.CHAR)) { env, s, _ -> toChars(env, s) },
        inst("intern", emptyList(), JType.STRING) { env, s, _ -> if (s.interned) s else env.interned(s.text) },
        valueOfObject,
        valueOfChars,
        valueOf(JType.BOOLEAN),
        valueOf(JType.CHAR),
        valueOf(JType.INT),
        valueOf(JType.LONG),
        valueOf(JType.FLOAT),
        valueOf(JType.DOUBLE),
        join,
        format,
        ctor(emptyList()) { env, _ -> env.text("") },
        ctor(listOf(JType.STRING)) { env, args -> env.text(textOf(env, args[0])) },
        ctor(listOf(JType.Arr(JType.CHAR))) { env, args ->
            val array = args[0] as? RValue.ArrayV ?: env.fail("NullPointerException", "Cannot read the array length because the array is null.")
            env.text(array.elements.joinToString("") { (it as RValue.CharV).v.toString() })
        },
    ) + searches("indexOf", last = false) + searches("lastIndexOf", last = true)
}
