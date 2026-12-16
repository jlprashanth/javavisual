package com.javavisual.interp.java.check

/** What the one method of a functional interface takes and gives back, with the interface's type arguments filled in (J11a). */
internal class FnSig(val method: String, val params: List<JType>, val returns: JType)

/**
 * The functional interfaces a program can give a lambda or a method reference to: the ones of the JDK that J11a names
 * (`Runnable`, `Comparator`, and `java.util.function`), and an interface of the program with exactly one method to write.
 */
internal object Functional {
    /** The `java.util.function` interfaces (they need `import java.util.function.*;`). */
    val FUNCTION_NAMES = setOf("Predicate", "Function", "BiFunction", "Consumer", "BiConsumer", "Supplier", "UnaryOperator", "BinaryOperator")

    /** Every JDK functional interface that is built, with the number of type arguments it takes. */
    val ARITY: Map<String, Int> = mapOf(
        "Runnable" to 0, "Predicate" to 1, "Function" to 2, "BiFunction" to 3, "Consumer" to 1, "BiConsumer" to 2,
        "Supplier" to 1, "UnaryOperator" to 1, "BinaryOperator" to 1, "Comparator" to 1,
        // The interfaces of the `int` streams (J11b): a learner cannot name them as a type, only give a lambda to a stream method that takes one.
        "IntPredicate" to 0, "IntUnaryOperator" to 0, "IntBinaryOperator" to 0, "IntFunction" to 1, "ToIntFunction" to 1, "IntConsumer" to 0,
    )

    /** The functional interfaces a program can write as a type (`Colls.ARITY` has them); the `int` stream ones it cannot. */
    val INTERNAL_NAMES = setOf("IntPredicate", "IntUnaryOperator", "IntBinaryOperator", "IntFunction", "ToIntFunction", "IntConsumer")

    /** The package a JDK functional interface lives in, or null for `java.lang` (`Runnable` needs no import). */
    fun packageOf(name: String): String? = when (name) {
        "Runnable" -> null
        "Comparator" -> "java.util"
        else -> "java.util.function"
    }

    fun isFunctional(name: String): Boolean = name in ARITY && name !in INTERNAL_NAMES

    /** The method of a JDK functional interface type, or null when [type] is not one. */
    fun sig(type: JType.Coll): FnSig? {
        val a = type.args
        fun arg(i: Int): JType = a.getOrElse(i) { JType.OBJECT }
        return when (type.name) {
            "Runnable" -> FnSig("run", emptyList(), JType.VOID)
            "Predicate" -> FnSig("test", listOf(arg(0)), JType.BOOLEAN)
            "Function" -> FnSig("apply", listOf(arg(0)), arg(1))
            "BiFunction" -> FnSig("apply", listOf(arg(0), arg(1)), arg(2))
            "Consumer" -> FnSig("accept", listOf(arg(0)), JType.VOID)
            "BiConsumer" -> FnSig("accept", listOf(arg(0), arg(1)), JType.VOID)
            "Supplier" -> FnSig("get", emptyList(), arg(0))
            "UnaryOperator" -> FnSig("apply", listOf(arg(0)), arg(0))
            "BinaryOperator" -> FnSig("apply", listOf(arg(0), arg(0)), arg(0))
            "Comparator" -> FnSig("compare", listOf(arg(0), arg(0)), JType.INT)
            "IntPredicate" -> FnSig("test", listOf(JType.INT), JType.BOOLEAN)
            "IntUnaryOperator" -> FnSig("applyAsInt", listOf(JType.INT), JType.INT)
            "IntBinaryOperator" -> FnSig("applyAsInt", listOf(JType.INT, JType.INT), JType.INT)
            "IntFunction" -> FnSig("apply", listOf(JType.INT), arg(0))
            "ToIntFunction" -> FnSig("applyAsInt", listOf(arg(0)), JType.INT)
            "IntConsumer" -> FnSig("accept", listOf(JType.INT), JType.VOID)
            else -> null
        }
    }

    /** The one method an interface of the program has no body for, or null when it has none or several (it cannot be a lambda's type). */
    fun methodOf(info: ClassInfo): MethodSym? {
        if (!info.isInterface) return null
        val missing = ArrayList<MethodSym>()
        for (holder in listOf(info) + info.allInterfaces) {
            for (list in holder.methods.values) {
                for (m in list) if (!m.decl.hasBody && !m.isStatic && missing.none { it.decl.name == m.decl.name && it.params == m.params }) missing.add(m)
            }
        }
        return missing.singleOrNull()
    }

    /** The method of any functional type: a JDK interface, or an interface of the program. */
    fun sig(type: JType): FnSig? = when (type) {
        is JType.Coll -> sig(type)
        is JType.Obj -> methodOf(type.info)?.let { FnSig(it.decl.name, it.params, it.decl.returns) }
        else -> null
    }

    /** Is a lambda of [arity] values (or a method reference, [arity] null) allowed where [param] is wanted? */
    fun accepts(param: JType, arities: Set<Int>?): Boolean {
        val sig = sig(param) ?: return false
        return arities == null || sig.params.size in arities
    }
}
