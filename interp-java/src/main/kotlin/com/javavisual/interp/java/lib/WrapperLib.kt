package com.javavisual.interp.java.lib

import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.eval.Arith
import com.javavisual.interp.java.eval.RValue

/** `Integer`, `Long`, `Double`, `Boolean`, `Character` (J1b), and the limits of `Byte` and `Short`. */
internal object WrapperLib {
    val fields: Map<String, RValue> = mapOf(
        "Integer.MAX_VALUE" to RValue.IntV(Int.MAX_VALUE),
        "Integer.MIN_VALUE" to RValue.IntV(Int.MIN_VALUE),
        "Long.MAX_VALUE" to RValue.LongV(Long.MAX_VALUE),
        "Long.MIN_VALUE" to RValue.LongV(Long.MIN_VALUE),
        "Double.MAX_VALUE" to RValue.DoubleV(Double.MAX_VALUE),
        // Java's smallest positive double, 4.9E-324.
        "Double.MIN_VALUE" to RValue.DoubleV(java.lang.Double.MIN_VALUE),
        "Character.MAX_VALUE" to RValue.CharV(Char.MAX_VALUE),
        "Character.MIN_VALUE" to RValue.CharV(Char.MIN_VALUE),
        "Byte.MAX_VALUE" to RValue.ByteV(Byte.MAX_VALUE),
        "Byte.MIN_VALUE" to RValue.ByteV(Byte.MIN_VALUE),
        "Short.MAX_VALUE" to RValue.ShortV(Short.MAX_VALUE),
        "Short.MIN_VALUE" to RValue.ShortV(Short.MIN_VALUE),
    )

    private fun static(owner: String, name: String, params: List<JType>, returns: JType, run: (LibEnv, List<RValue>) -> RValue) =
        LibMethod(owner, name, true, params, returns) { env, _, args -> run(env, args) }

    private fun instance(
        owner: String,
        name: String,
        params: List<JType>,
        returns: JType,
        run: (LibEnv, RValue.BoxV, List<RValue>) -> RValue,
    ) = LibMethod(owner, name, false, params, returns) { env, receiver, args -> run(env, receiver as RValue.BoxV, args) }

    /** The message Java gives for text that is not a number. */
    private fun notANumber(env: LibEnv, text: String): Nothing =
        env.fail("NumberFormatException", "For input string: " + Format.quote(text))

    private fun parseText(env: LibEnv, v: RValue): String =
        (v as? RValue.StrV)?.text ?: env.fail("NumberFormatException", "Cannot parse null string")

    private fun parseInt(env: LibEnv, v: RValue): Int {
        val text = parseText(env, v)
        return try {
            java.lang.Integer.parseInt(text)
        } catch (e: NumberFormatException) {
            notANumber(env, text)
        }
    }

    private fun parseLong(env: LibEnv, v: RValue): Long {
        val text = parseText(env, v)
        return try {
            java.lang.Long.parseLong(text)
        } catch (e: NumberFormatException) {
            notANumber(env, text)
        }
    }

    private fun parseDouble(env: LibEnv, v: RValue): Double {
        val text = (v as? RValue.StrV)?.text ?: env.fail("NullPointerException", "Cannot parse null text.")
        if (text.trim().isEmpty()) env.fail("NumberFormatException", "empty String")
        return try {
            java.lang.Double.parseDouble(text)
        } catch (e: NumberFormatException) {
            notANumber(env, text)
        }
    }

    /** `Boolean.valueOf(String)`: true only for "true" in any case. */
    private fun parseBoolean(v: RValue): Boolean = (v as? RValue.StrV)?.text.equals("true", ignoreCase = true)

    /** `Double.equals` compares the bits, so NaN equals NaN and 0.0 does not equal -0.0. */
    private fun sameValue(a: RValue, b: RValue): Boolean =
        if (a is RValue.DoubleV && b is RValue.DoubleV) {
            java.lang.Double.doubleToLongBits(a.v) == java.lang.Double.doubleToLongBits(b.v)
        } else {
            a == b
        }

    /** `Integer.equals(x)`: x must be a wrapper of the same class (a primitive is boxed first) with the same value. */
    private fun equalsBox(self: RValue.BoxV, other: RValue): Boolean = when {
        other is RValue.BoxV -> other.jtype == self.jtype && sameValue(self.prim, other.prim)
        other.isPrimitive -> other.jtype.boxed == self.jtype && sameValue(self.prim, other)
        else -> false
    }

    private fun common(owner: String, box: JType, prim: JType): List<LibMethod> = listOf(
        instance(owner, "equals", listOf(JType.OBJECT), JType.BOOLEAN) { _, self, args -> RValue.BoolV(equalsBox(self, args[0])) },
        instance(owner, "toString", emptyList(), JType.STRING) { env, self, _ -> env.text(Format.text(self)) },
        static(owner, "toString", listOf(prim), JType.STRING) { env, args -> env.text(Format.text(args[0])) },
        static(owner, "valueOf", listOf(prim), box) { env, args -> env.box(box, args[0]) },
        // The order and the hash of a wrapper (J9b): what a sort, a `TreeMap` and a `HashMap` ask of it.
        instance(owner, "compareTo", listOf(box), JType.INT) { _, self, args -> RValue.IntV(Natural.compare(self, args[0])) },
        instance(owner, "hashCode", emptyList(), JType.INT) { _, self, _ -> RValue.IntV(ObjectLib.hash(self)) },
        static(owner, "compare", listOf(prim, prim), JType.INT) { _, args -> RValue.IntV(Natural.compare(boxed(args[0]), boxed(args[1]))) },
    )

    /** A primitive as the wrapper that `Natural.compare` takes (`Integer.compare(a, b)`). */
    private fun boxed(v: RValue): RValue = RValue.BoxV(v.jtype.boxed ?: v.jtype, v)

    private fun numberValues(owner: String): List<LibMethod> = listOf(
        instance(owner, "intValue", emptyList(), JType.INT) { _, self, _ -> Arith.cast(self.prim, JType.INT) },
        instance(owner, "doubleValue", emptyList(), JType.DOUBLE) { _, self, _ -> Arith.cast(self.prim, JType.DOUBLE) },
    )

    val methods: List<LibMethod> =
        common("Integer", JType.INTEGER, JType.INT) + numberValues("Integer") + listOf(
            static("Integer", "parseInt", listOf(JType.STRING), JType.INT) { env, args -> RValue.IntV(parseInt(env, args[0])) },
            static("Integer", "valueOf", listOf(JType.STRING), JType.INTEGER) { env, args ->
                env.box(JType.INTEGER, RValue.IntV(parseInt(env, args[0])))
            },
        ) + common("Long", JType.LONG_BOX, JType.LONG) + numberValues("Long") + listOf(
            static("Long", "parseLong", listOf(JType.STRING), JType.LONG) { env, args -> RValue.LongV(parseLong(env, args[0])) },
            static("Long", "valueOf", listOf(JType.STRING), JType.LONG_BOX) { env, args ->
                env.box(JType.LONG_BOX, RValue.LongV(parseLong(env, args[0])))
            },
        ) + common("Double", JType.DOUBLE_BOX, JType.DOUBLE) + numberValues("Double") + listOf(
            static("Double", "parseDouble", listOf(JType.STRING), JType.DOUBLE) { env, args ->
                RValue.DoubleV(parseDouble(env, args[0]))
            },
            static("Double", "valueOf", listOf(JType.STRING), JType.DOUBLE_BOX) { env, args ->
                env.box(JType.DOUBLE_BOX, RValue.DoubleV(parseDouble(env, args[0])))
            },
        ) + common("Boolean", JType.BOOLEAN_BOX, JType.BOOLEAN) + listOf(
            static("Boolean", "valueOf", listOf(JType.STRING), JType.BOOLEAN_BOX) { env, args ->
                env.box(JType.BOOLEAN_BOX, RValue.BoolV(parseBoolean(args[0])))
            },
        ) + common("Character", JType.CHARACTER, JType.CHAR) + characterMethods()

    // ---- Character (J7): the tests and conversions on one char ----

    /** One method of `Character` in its `char` form and its `int` (code point) form, as the JDK has both. */
    private fun characterMethods(): List<LibMethod> {
        fun code(v: RValue): Int = if (v is RValue.CharV) v.v.code else (v as RValue.IntV).v
        fun test(name: String, f: (Int) -> Boolean) = listOf(JType.CHAR, JType.INT).map { kind ->
            static("Character", name, listOf(kind), JType.BOOLEAN) { _, args -> RValue.BoolV(f(code(args[0]))) }
        }
        fun convert(name: String, f: (Int) -> Int) = listOf(JType.CHAR, JType.INT).map { kind ->
            static("Character", name, listOf(kind), kind) { _, args ->
                val result = f(code(args[0]))
                if (kind == JType.CHAR) RValue.CharV(result.toChar()) else RValue.IntV(result)
            }
        }
        return test("isDigit") { java.lang.Character.isDigit(it) } +
            test("isLetter") { java.lang.Character.isLetter(it) } +
            test("isLetterOrDigit") { java.lang.Character.isLetterOrDigit(it) } +
            test("isUpperCase") { java.lang.Character.isUpperCase(it) } +
            test("isLowerCase") { java.lang.Character.isLowerCase(it) } +
            test("isWhitespace") { java.lang.Character.isWhitespace(it) } +
            convert("toUpperCase") { java.lang.Character.toUpperCase(it) } +
            convert("toLowerCase") { java.lang.Character.toLowerCase(it) } +
            listOf(JType.CHAR, JType.INT).map { kind ->
                static("Character", "getNumericValue", listOf(kind), JType.INT) { _, args ->
                    RValue.IntV(java.lang.Character.getNumericValue(code(args[0])))
                }
            }
    }
}
