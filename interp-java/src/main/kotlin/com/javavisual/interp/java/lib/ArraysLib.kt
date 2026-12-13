package com.javavisual.interp.java.lib

import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.eval.RValue

/**
 * `java.util.Arrays` (J6): `toString`, `deepToString`, `sort`, `equals`, `fill` and `copyOf`.
 * Each overload is its own entry, so the checker picks as Java does (rule 7.15): one for each
 * primitive type, and `Object[]` for arrays of objects where reading is all that happens.
 */
internal object ArraysLib {
    private val PRIMITIVES = listOf(JType.INT, JType.LONG, JType.DOUBLE, JType.BOOLEAN, JType.CHAR, JType.BYTE, JType.SHORT, JType.FLOAT)

    /** The array types `sort` takes: the numbers and chars, and the object types that have a natural order here. */
    private val SORTABLE = listOf(JType.INT, JType.LONG, JType.DOUBLE, JType.CHAR, JType.BYTE, JType.SHORT, JType.FLOAT)
    private val OBJECT_ELEMENTS = listOf(JType.STRING, JType.INTEGER, JType.LONG_BOX, JType.DOUBLE_BOX, JType.CHARACTER, JType.BOOLEAN_BOX)

    private val OBJECTS = JType.Arr(JType.OBJECT)

    private fun arrays(name: String, params: List<JType>, returns: JType, run: (LibEnv, List<RValue>) -> RValue) =
        LibMethod("Arrays", name, true, params, returns) { env, _, args -> run(env, args) }

    /** The array in argument [i], or a NullPointerException as Java throws it. */
    private fun array(env: LibEnv, args: List<RValue>, i: Int, what: String): RValue.ArrayV =
        args[i] as? RValue.ArrayV ?: env.fail("NullPointerException", "Cannot $what because the array is null.")

    // ---- toString, deepToString ----

    private fun elementsText(array: RValue.ArrayV, deep: Boolean): String =
        array.elements.joinToString(", ", "[", "]") { element ->
            if (deep && element is RValue.ArrayV) elementsText(element, true) else Format.text(element)
        }

    private val toStringMethods = (PRIMITIVES.map { JType.Arr(it) } + OBJECTS).map { type ->
        arrays("toString", listOf(type), JType.STRING) { env, args ->
            val a = args[0]
            env.text(if (a is RValue.ArrayV) elementsText(a, deep = false) else "null")
        }
    }

    private val deepToString = arrays("deepToString", listOf(OBJECTS), JType.STRING) { env, args ->
        val a = args[0]
        env.text(if (a is RValue.ArrayV) elementsText(a, deep = true) else "null")
    }

    // ---- sort ----

    /** Java's natural order of two elements of the same type. */
    private fun compareElements(env: LibEnv, a: RValue, b: RValue): Int {
        if (a === RValue.NullV || b === RValue.NullV) env.fail("NullPointerException", "Cannot sort an array that holds null.")
        val x = if (a is RValue.BoxV) a.prim else a
        val y = if (b is RValue.BoxV) b.prim else b
        return when {
            x is RValue.IntV && y is RValue.IntV -> x.v.compareTo(y.v)
            x is RValue.LongV && y is RValue.LongV -> x.v.compareTo(y.v)
            x is RValue.DoubleV && y is RValue.DoubleV -> java.lang.Double.compare(x.v, y.v)
            x is RValue.FloatV && y is RValue.FloatV -> java.lang.Float.compare(x.v, y.v)
            x is RValue.CharV && y is RValue.CharV -> x.v.compareTo(y.v)
            x is RValue.ByteV && y is RValue.ByteV -> x.v.compareTo(y.v)
            x is RValue.ShortV && y is RValue.ShortV -> x.v.compareTo(y.v)
            x is RValue.BoolV && y is RValue.BoolV -> x.v.compareTo(y.v)
            x is RValue.StrV && y is RValue.StrV -> x.text.compareTo(y.text)
            else -> 0
        }
    }

    private val sortMethods = (SORTABLE.map { JType.Arr(it) } + OBJECT_ELEMENTS.map { JType.Arr(it) }).map { type ->
        arrays("sort", listOf(type), JType.VOID) { env, args ->
            val array = array(env, args, 0, "sort")
            val sorted = array.elements.toList().sortedWith { a, b -> compareElements(env, a, b) }
            env.machine.replaceElements(array, sorted)
            RValue.NullV
        }.also { it.changesArray = true }
    }

    // ---- equals ----

    /** `equals` of two elements: text and wrappers by what they hold, anything else by identity. */
    private fun sameElement(a: RValue, b: RValue): Boolean {
        if (a === b) return true
        val x = if (a is RValue.BoxV) a.prim else a
        val y = if (b is RValue.BoxV) b.prim else b
        return when {
            a is RValue.BoxV && b is RValue.BoxV && a.jtype != b.jtype -> false
            x is RValue.StrV && y is RValue.StrV -> x.text == y.text
            x is RValue.DoubleV && y is RValue.DoubleV -> java.lang.Double.compare(x.v, y.v) == 0
            x is RValue.FloatV && y is RValue.FloatV -> java.lang.Float.compare(x.v, y.v) == 0
            x is RValue.ArrayV || y is RValue.ArrayV || x === RValue.NullV || y === RValue.NullV -> false
            x is RValue.StrV || y is RValue.StrV -> false
            else -> x == y
        }
    }

    private val equalsMethods = (PRIMITIVES.map { JType.Arr(it) } + OBJECTS).map { type ->
        arrays("equals", listOf(type, type), JType.BOOLEAN) { _, args ->
            val a = args[0] as? RValue.ArrayV
            val b = args[1] as? RValue.ArrayV
            RValue.BoolV(
                when {
                    a == null || b == null -> a == null && b == null
                    a.elements.size != b.elements.size -> false
                    else -> a.elements.indices.all { sameElement(a.elements[it], b.elements[it]) }
                },
            )
        }
    }

    // ---- fill ----

    private val fillMethods = (PRIMITIVES.map { it to JType.Arr(it) } + OBJECT_ELEMENTS.map { it to JType.Arr(it) }).map { (element, type) ->
        arrays("fill", listOf(type, element), JType.VOID) { env, args ->
            val array = array(env, args, 0, "fill")
            env.machine.replaceElements(array, List(array.elements.size) { args[1] })
            RValue.NullV
        }.also { it.changesArray = true }
    }

    // ---- copyOf ----

    private val copyOfMethods = (PRIMITIVES.map { JType.Arr(it) } + OBJECTS).map { type ->
        val method = arrays("copyOf", listOf(type, JType.INT), type) { env, args ->
            val source = array(env, args, 0, "copy it")
            val length = (args[1] as RValue.IntV).v
            if (length < 0) env.fail("NegativeArraySizeException", length.toString())
            val element = source.jtype.element
            env.machine.reserve(length)
            val copy = Array(length) { i -> if (i < source.elements.size) source.elements[i] else env.machine.defaultValue(element) }
            env.machine.newArray(source.jtype, copy)
        }
        // `copyOf(String[], n)` gives a `String[]`: the array type that went in comes out.
        if (type == OBJECTS) method.returnOf = { it[0] }
        method
    }

    val methods: List<LibMethod> = toStringMethods + deepToString + sortMethods + equalsMethods + fillMethods + copyOfMethods
}
