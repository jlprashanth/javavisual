package com.javavisual.trace

sealed interface Value {
    /** `text` is the display form: exactly what printing the value would show. */
    data class Prim(val typeName: String, val text: String) : Value
    data class Ref(val id: HeapId) : Value
    data object Null : Value

    /** Declared, not yet assigned. */
    data object Unset : Value

    /** Reserved for TypeScript. */
    data object Undefined : Value
}

/** 1, 2, 3 ... in allocation order. */
@JvmInline
value class HeapId(val n: Int)
