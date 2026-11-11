package com.javavisual.interp.java.check

import com.javavisual.interp.java.eval.RValue

/** The types of level J1a, plus three that are not types of a variable. */
internal enum class JType(val display: String) {
    INT("int"),
    LONG("long"),
    DOUBLE("double"),
    BOOLEAN("boolean"),
    CHAR("char"),
    STRING("String"),

    /** The type of the literal `null`. */
    NULL("null"),
    VOID("void"),

    /** Something already reported. Nothing more is said about it. */
    ERROR("?");

    val isNumeric: Boolean get() = this == INT || this == LONG || this == DOUBLE || this == CHAR
    val isIntegral: Boolean get() = this == INT || this == LONG || this == CHAR
    val isReference: Boolean get() = this == STRING || this == NULL
}

internal object Types {
    /** Names a learner can write as the type of a variable at this level. */
    val WRITABLE: Map<String, JType> = mapOf(
        "int" to JType.INT,
        "long" to JType.LONG,
        "double" to JType.DOUBLE,
        "boolean" to JType.BOOLEAN,
        "char" to JType.CHAR,
        "String" to JType.STRING,
    )

    /** `char` becomes `int` before any arithmetic. */
    fun unaryPromote(type: JType): JType = if (type == JType.CHAR) JType.INT else type

    /** Binary numeric promotion: the wider of the two, and never narrower than `int`. */
    fun promote(a: JType, b: JType): JType = when {
        a == JType.DOUBLE || b == JType.DOUBLE -> JType.DOUBLE
        a == JType.LONG || b == JType.LONG -> JType.LONG
        else -> JType.INT
    }

    /** A conversion Java does by itself because nothing can be lost (or close to nothing, for long to double). */
    fun widens(from: JType, to: JType): Boolean = when (from) {
        JType.CHAR -> to == JType.INT || to == JType.LONG || to == JType.DOUBLE
        JType.INT -> to == JType.LONG || to == JType.DOUBLE
        JType.LONG -> to == JType.DOUBLE
        else -> false
    }

    /** A constant `int` or `char` may go into a `char` when its value is in range. */
    fun constantFits(constant: RValue?, to: JType): Boolean {
        if (to != JType.CHAR) return false
        val value = when (constant) {
            is RValue.IntV -> constant.v
            is RValue.CharV -> constant.v.code
            else -> return false
        }
        return value in 0..0xFFFF
    }
}
