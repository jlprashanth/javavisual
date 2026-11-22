package com.javavisual.interp.java.lib

import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.eval.RValue

/** `Math`: the eight methods of level J1b. Each overload is its own entry, so the checker picks as Java does. */
internal object MathLib {
    private fun math(name: String, params: List<JType>, returns: JType, run: (List<RValue>) -> RValue) =
        LibMethod("Math", name, true, params, returns) { _, _, args -> run(args) }

    private fun int(v: RValue) = (v as RValue.IntV).v
    private fun long(v: RValue) = (v as RValue.LongV).v
    private fun float(v: RValue) = (v as RValue.FloatV).v
    private fun double(v: RValue) = (v as RValue.DoubleV).v

    val methods: List<LibMethod> = listOf(
        math("abs", listOf(JType.INT), JType.INT) { RValue.IntV(Math.abs(int(it[0]))) },
        math("abs", listOf(JType.LONG), JType.LONG) { RValue.LongV(Math.abs(long(it[0]))) },
        math("abs", listOf(JType.FLOAT), JType.FLOAT) { RValue.FloatV(Math.abs(float(it[0]))) },
        math("abs", listOf(JType.DOUBLE), JType.DOUBLE) { RValue.DoubleV(Math.abs(double(it[0]))) },
        math("max", listOf(JType.INT, JType.INT), JType.INT) { RValue.IntV(Math.max(int(it[0]), int(it[1]))) },
        math("max", listOf(JType.LONG, JType.LONG), JType.LONG) { RValue.LongV(Math.max(long(it[0]), long(it[1]))) },
        math("max", listOf(JType.FLOAT, JType.FLOAT), JType.FLOAT) { RValue.FloatV(Math.max(float(it[0]), float(it[1]))) },
        math("max", listOf(JType.DOUBLE, JType.DOUBLE), JType.DOUBLE) { RValue.DoubleV(Math.max(double(it[0]), double(it[1]))) },
        math("min", listOf(JType.INT, JType.INT), JType.INT) { RValue.IntV(Math.min(int(it[0]), int(it[1]))) },
        math("min", listOf(JType.LONG, JType.LONG), JType.LONG) { RValue.LongV(Math.min(long(it[0]), long(it[1]))) },
        math("min", listOf(JType.FLOAT, JType.FLOAT), JType.FLOAT) { RValue.FloatV(Math.min(float(it[0]), float(it[1]))) },
        math("min", listOf(JType.DOUBLE, JType.DOUBLE), JType.DOUBLE) { RValue.DoubleV(Math.min(double(it[0]), double(it[1]))) },
        math("pow", listOf(JType.DOUBLE, JType.DOUBLE), JType.DOUBLE) { RValue.DoubleV(Math.pow(double(it[0]), double(it[1]))) },
        math("sqrt", listOf(JType.DOUBLE), JType.DOUBLE) { RValue.DoubleV(Math.sqrt(double(it[0]))) },
        // `round(float)` gives an int and `round(double)` a long; an int argument picks the float one, as in Java.
        math("round", listOf(JType.FLOAT), JType.INT) { RValue.IntV(Math.round(float(it[0]))) },
        math("round", listOf(JType.DOUBLE), JType.LONG) { RValue.LongV(Math.round(double(it[0]))) },
        math("floor", listOf(JType.DOUBLE), JType.DOUBLE) { RValue.DoubleV(Math.floor(double(it[0]))) },
        math("ceil", listOf(JType.DOUBLE), JType.DOUBLE) { RValue.DoubleV(Math.ceil(double(it[0]))) },
    )
}
