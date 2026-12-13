package com.javavisual.interp.java.lib

import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.check.Overloadable
import com.javavisual.interp.java.eval.Machine
import com.javavisual.interp.java.eval.RValue
import com.javavisual.interp.java.eval.Signal

/** A library method that fails with a Java exception. The evaluator turns it into a `Throw` step. */
internal class LibError(val type: String, val detail: String) : Signal()

/** What a library method may use besides its arguments. */
internal class LibEnv(val machine: Machine) {
    /** A new String object (not interned: `==` on it is false against a literal). */
    fun text(s: String): RValue = RValue.StrV(s, interned = false)

    fun box(type: JType, prim: RValue): RValue = machine.box(type, prim)

    fun fail(type: String, detail: String): Nothing = throw LibError(type, detail)
}

/**
 * One method of a built-in class. [params] are the types the arguments are converted to
 * (widening, boxing, unboxing) before [run] sees them. [run] gets the receiver (null for a static method).
 */
internal class LibMethod(
    val owner: String,
    val name: String,
    val isStatic: Boolean,
    override val params: List<JType>,
    val returns: JType,
    val run: (LibEnv, RValue?, List<RValue>) -> RValue,
) : Overloadable {
    /** `max(int, int)` */
    val signature: String get() = "$name(${params.joinToString(", ") { it.display }})"

    /** For a method whose result type depends on its arguments (`Arrays.copyOf` gives back the array type it was given). */
    var returnOf: ((List<JType>) -> JType)? = null

    /** True for a method that changes the array it is given as its first argument (`Arrays.sort`, `Arrays.fill`): a step of its own (rule 4.6). */
    var changesArray: Boolean = false
}

/** The built-in classes of level J1b: what they have and how the checker finds it. */
internal object Library {
    private val methods: Map<String, List<LibMethod>> =
        (MathLib.methods + WrapperLib.methods + StringLib.methods + ArraysLib.methods).groupBy { "${it.owner}.${it.name}" }

    /** `Math.max`, `Integer.parseInt`, `String.valueOf`, ... (static) or `String.length`, `Integer.intValue`, ... (instance). */
    fun candidates(owner: String, name: String, isStatic: Boolean): List<LibMethod> =
        methods["$owner.$name"].orEmpty().filter { it.isStatic == isStatic }

    /** The classes whose static members are implemented. */
    val staticOwners: Set<String> = setOf("Math", "Integer", "Long", "Double", "Boolean", "Character", "Byte", "Short", "String", "Arrays")

    /** The class that the methods of a value of [type] belong to, or null when it has none. */
    fun ownerOf(type: JType): String? = when (type) {
        JType.STRING -> "String"
        JType.INTEGER -> "Integer"
        JType.LONG_BOX -> "Long"
        JType.DOUBLE_BOX -> "Double"
        JType.CHARACTER -> "Character"
        JType.BOOLEAN_BOX -> "Boolean"
        else -> null
    }

    /** A constant such as `Integer.MAX_VALUE`, or null. */
    fun field(owner: String, name: String): RValue? = WrapperLib.fields["$owner.$name"]

    /** Names of the methods of [owner] with this kind of access, for "Did you mean". */
    fun names(owner: String, isStatic: Boolean): List<String> =
        methods.values.flatten().filter { it.owner == owner && it.isStatic == isStatic }.map { it.name }.distinct().sorted()
}
