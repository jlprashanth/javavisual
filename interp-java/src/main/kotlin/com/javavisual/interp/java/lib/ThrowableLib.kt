package com.javavisual.interp.java.lib

import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.eval.RValue

/**
 * What every exception has (J10): `getMessage()` and `getLocalizedMessage()`, the text it was made with, or `null`. A class of the
 * program that writes its own `getMessage` is found first (`ExprEval.libCall`), as for `toString`.
 */
internal object ThrowableLib {
    val methods: List<LibMethod> = listOf(
        LibMethod("Throwable", "getMessage", false, emptyList(), JType.STRING) { _, self, _ -> (self as RValue.ObjV).fields[0] },
        LibMethod("Throwable", "getLocalizedMessage", false, emptyList(), JType.STRING) { _, self, _ -> (self as RValue.ObjV).fields[0] },
    )
}
