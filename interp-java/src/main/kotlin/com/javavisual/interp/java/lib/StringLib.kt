package com.javavisual.interp.java.lib

import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.eval.RValue

/** `String`: the J1b part (`length`, `charAt`, `equals`, `isEmpty`, `String.valueOf`). */
internal object StringLib {
    private fun self(v: RValue?) = (v as RValue.StrV).text

    private fun instance(name: String, params: List<JType>, returns: JType, run: (LibEnv, String, List<RValue>) -> RValue) =
        LibMethod("String", name, false, params, returns) { env, receiver, args -> run(env, self(receiver), args) }

    private fun valueOf(param: JType) =
        LibMethod("String", "valueOf", true, listOf(param), JType.STRING) { env, _, args -> env.text(Format.text(args[0])) }

    val methods: List<LibMethod> = listOf(
        instance("length", emptyList(), JType.INT) { _, s, _ -> RValue.IntV(s.length) },
        instance("charAt", listOf(JType.INT), JType.CHAR) { env, s, args ->
            val i = (args[0] as RValue.IntV).v
            if (i < 0 || i >= s.length) env.fail("StringIndexOutOfBoundsException", "Index $i out of bounds for length ${s.length}")
            RValue.CharV(s[i])
        },
        instance("isEmpty", emptyList(), JType.BOOLEAN) { _, s, _ -> RValue.BoolV(s.isEmpty()) },
        instance("equals", listOf(JType.OBJECT), JType.BOOLEAN) { _, s, args ->
            val other = args[0]
            RValue.BoolV(other is RValue.StrV && other.text == s)
        },
        valueOf(JType.OBJECT),
        valueOf(JType.BOOLEAN),
        valueOf(JType.CHAR),
        valueOf(JType.INT),
        valueOf(JType.LONG),
        valueOf(JType.FLOAT),
        valueOf(JType.DOUBLE),
    )
}
