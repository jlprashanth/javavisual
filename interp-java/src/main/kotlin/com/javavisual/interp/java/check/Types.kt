package com.javavisual.interp.java.check

import com.javavisual.interp.java.eval.RValue

/** The types of levels J1a to J6, plus a few that are not types of a variable. */
internal sealed class JType(val display: String) {
    object INT : JType("int")
    object LONG : JType("long")
    object DOUBLE : JType("double")
    object BOOLEAN : JType("boolean")
    object CHAR : JType("char")
    object BYTE : JType("byte")
    object SHORT : JType("short")
    object FLOAT : JType("float")
    object STRING : JType("String")

    /** `StringBuilder` (J7): text that changes in place. An object on the heap. */
    object STRING_BUILDER : JType("StringBuilder")

    // The five wrapper classes of J1b. Their values are objects on the heap.
    object INTEGER : JType("Integer")
    object LONG_BOX : JType("Long")
    object DOUBLE_BOX : JType("Double")
    object CHARACTER : JType("Character")
    object BOOLEAN_BOX : JType("Boolean")

    /** The type of the literal `null`. */
    object NULL : JType("null")
    object VOID : JType("void")

    /** `Object` (J8a): a variable of this type holds any object. It is also what `equals(Object)` takes. */
    object OBJECT : JType("Object")

    /** What `contains` and `replace` take: a `String` or a `StringBuilder`. Not a type of a variable. */
    object CHAR_SEQUENCE : JType("CharSequence")

    /** Something already reported. Nothing more is said about it. */
    object ERROR : JType("?")

    /** An array of [element]s (J6): `int[]`, `String[]`, `int[][]` (an array of `int[]`). Two array types are equal when their elements are. */
    data class Arr(val element: JType) : JType(element.display + "[]")

    /** An object of a class of the program (J8a): `Counter`, `Point`. Two are equal when the class is the same. */
    data class Obj(val info: ClassInfo) : JType(info.name)

    override fun toString(): String = display

    /** A primitive number: the types arithmetic works on. */
    val isNumeric: Boolean
        get() = this == INT || this == LONG || this == DOUBLE || this == CHAR || this == BYTE || this == SHORT || this == FLOAT

    val isIntegral: Boolean get() = this == INT || this == LONG || this == CHAR || this == BYTE || this == SHORT

    val isBox: Boolean get() = this == INTEGER || this == LONG_BOX || this == DOUBLE_BOX || this == CHARACTER || this == BOOLEAN_BOX

    val isArray: Boolean get() = this is Arr

    /** The primitive inside a wrapper, or null for any other type. */
    val unboxed: JType?
        get() = when (this) {
            INTEGER -> INT
            LONG_BOX -> LONG
            DOUBLE_BOX -> DOUBLE
            CHARACTER -> CHAR
            BOOLEAN_BOX -> BOOLEAN
            else -> null
        }

    /** The wrapper of a primitive, or null for any other type. */
    val boxed: JType?
        get() = when (this) {
            INT -> INTEGER
            LONG -> LONG_BOX
            DOUBLE -> DOUBLE_BOX
            CHAR -> CHARACTER
            BOOLEAN -> BOOLEAN_BOX
            else -> null
        }

    /** Values that live on the heap and are compared by identity with `==`. */
    val isReference: Boolean get() = this == STRING || this == STRING_BUILDER || this == NULL || this == OBJECT || isBox || this is Arr || this is Obj

    /** The primitive a wrapper holds, or the type itself. What arithmetic and conditions look at. */
    val prim: JType get() = unboxed ?: this
}

internal object Types {
    /** Names a learner can write as the type of a variable at this level. */
    val WRITABLE: Map<String, JType> = mapOf(
        "int" to JType.INT,
        "long" to JType.LONG,
        "double" to JType.DOUBLE,
        "boolean" to JType.BOOLEAN,
        "char" to JType.CHAR,
        "byte" to JType.BYTE,
        "short" to JType.SHORT,
        "float" to JType.FLOAT,
        "String" to JType.STRING,
        "StringBuilder" to JType.STRING_BUILDER,
        "Integer" to JType.INTEGER,
        "Long" to JType.LONG_BOX,
        "Double" to JType.DOUBLE_BOX,
        "Character" to JType.CHARACTER,
        "Boolean" to JType.BOOLEAN_BOX,
        "Object" to JType.OBJECT,
    )

    /**
     * Can a value of the reference type [from] be used where [to] is wanted, with no cast? `null` goes anywhere,
     * every object goes into an `Object`, an object of a class goes into the class (and, from J8b, its parents).
     */
    fun refAssignable(from: JType, to: JType): Boolean = when {
        from == to -> true
        from == JType.NULL -> to.isReference || to is JType.Arr
        to == JType.OBJECT -> from.isReference
        from is JType.Obj && to is JType.Obj -> from.info.isSubclassOf(to.info)
        else -> false
    }

    /** Can a value of reference type [a] and one of [b] be the same object? (`==`, `instanceof` and casts need this.) */
    fun related(a: JType, b: JType): Boolean = when {
        a == JType.NULL || b == JType.NULL || a == JType.OBJECT || b == JType.OBJECT -> true
        a is JType.Obj && b is JType.Obj -> when {
            a.info.isSubclassOf(b.info) || b.info.isSubclassOf(a.info) -> true
            // Two interfaces can always meet in one class; a class and an interface unless the class is final (it cannot have a child that implements it).
            a.info.isInterface && b.info.isInterface -> true
            a.info.isInterface -> !b.info.isFinal
            b.info.isInterface -> !a.info.isFinal
            else -> false
        }
        else -> a == b
    }

    /** `char`, `byte` and `short` become `int` before any arithmetic. */
    fun unaryPromote(type: JType): JType = when (type) {
        JType.CHAR, JType.BYTE, JType.SHORT -> JType.INT
        else -> type
    }

    /** Binary numeric promotion: the wider of the two, and never narrower than `int`. */
    fun promote(a: JType, b: JType): JType = when {
        a == JType.DOUBLE || b == JType.DOUBLE -> JType.DOUBLE
        a == JType.FLOAT || b == JType.FLOAT -> JType.FLOAT
        a == JType.LONG || b == JType.LONG -> JType.LONG
        else -> JType.INT
    }

    /** A conversion Java does by itself because no digit order is lost (long to float and double may round). */
    fun widens(from: JType, to: JType): Boolean = when (from) {
        JType.BYTE -> to == JType.SHORT || to == JType.INT || to == JType.LONG || to == JType.FLOAT || to == JType.DOUBLE
        JType.SHORT, JType.CHAR -> to == JType.INT || to == JType.LONG || to == JType.FLOAT || to == JType.DOUBLE
        JType.INT -> to == JType.LONG || to == JType.FLOAT || to == JType.DOUBLE
        JType.LONG -> to == JType.FLOAT || to == JType.DOUBLE
        JType.FLOAT -> to == JType.DOUBLE
        else -> false
    }

    /** A constant `int`, `char`, `short` or `byte` may go into a `byte`, `short` or `char` when its value is in range. */
    fun constantFits(constant: RValue?, to: JType): Boolean {
        val value = when (constant) {
            is RValue.IntV -> constant.v
            is RValue.CharV -> constant.v.code
            is RValue.ShortV -> constant.v.toInt()
            is RValue.ByteV -> constant.v.toInt()
            else -> return false
        }
        return when (to) {
            JType.CHAR -> value in 0..0xFFFF
            JType.BYTE -> value in Byte.MIN_VALUE..Byte.MAX_VALUE
            JType.SHORT -> value in Short.MIN_VALUE..Short.MAX_VALUE
            else -> false
        }
    }
}
