package com.javavisual.interp.java.lib

import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.check.Overloadable
import com.javavisual.interp.java.eval.Machine
import com.javavisual.interp.java.eval.RValue
import com.javavisual.interp.java.eval.Signal

/** A library method that fails with a Java exception. The evaluator turns it into a `Throw` step. */
internal class LibError(val type: String, val detail: String?) : Signal()

/**
 * What a library method may use besides its arguments. [maxText] is the longest text one String or
 * StringBuilder may hold (`Limits.maxTextChars`); [cut] is told when a text had to be cut there.
 */
internal class LibEnv(val machine: Machine, private val maxText: Int = Int.MAX_VALUE, private val cut: () -> Unit = {}) {
    /** [s] as it may be kept: never longer than the limit (a longer text is cut and the run stops at the step that shows it). */
    fun clip(s: String): String {
        if (s.length <= maxText) return s
        cut()
        return s.take(maxText)
    }

    /** A new String object (not interned: `==` on it is false against a literal). */
    fun text(s: String): RValue = RValue.StrV(clip(s), interned = false)

    /** The one shared object for [s], as for a literal. */
    fun interned(s: String): RValue = machine.intern(s)

    /** A builder that grew past the limit is cut back to it. */
    fun limit(b: RValue.BuilderV) {
        if (b.text.length > maxText) {
            cut()
            b.text.setLength(maxText)
        }
    }

    /** How many characters one text may still have: for methods that would build a very long one (`repeat`). */
    val textRoom: Int get() = maxText

    fun box(type: JType, prim: RValue): RValue = machine.box(type, prim)

    fun fail(type: String, detail: String?): Nothing = throw LibError(type, detail)

    /** Gives what turns a hash table's work on [key] into Hash steps (rule 4.9), or null when they are off: the evaluator's side. */
    var probes: (com.javavisual.interp.java.eval.HashV, RValue) -> Probe? = { _, _ -> null }

    /** Tells the evaluator which source line the next steps of a library call are on (a stream's stage is written on a line of its own). */
    var at: (com.javavisual.trace.Span) -> Unit = {}

    /** Shows one `Pipe` step (rule 4.10): the evaluator's side. */
    var pipeStep: (PipeEmit) -> Unit = {}

    /** The hash steps' facts of the last hash-table call (`put`, `add`, `remove`): read by the evaluator for the `Op` step (rule 4.6). */
    var hashInfo: com.javavisual.trace.HashInfo? = null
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
    val signature: String get() = "${if (isConstructor) owner else name}(${params.joinToString(", ") { it.display }})"

    /** For a method whose result type depends on its arguments (`Arrays.copyOf` gives back the array type it was given). */
    var returnOf: ((List<JType>) -> JType)? = null

    /** True for a method that changes the array it is given as its first argument (`Arrays.sort`, `Arrays.fill`): a step of its own (rule 4.6). */
    var changesArray: Boolean = false

    /** True for a method that changes the `StringBuilder` it is called on (`append`, `insert`, `reverse`, ...): a step of its own (rule 4.6). */
    var changesBuilder: Boolean = false

    /** The type of the extra arguments after [params] (`String.format(String, Object...)`), or null for a method with a fixed number. */
    var variadic: JType? = null

    /** True for a method of a collection (J9a) that changes it, or the iterator it is called on: a step of its own (rule 4.6). */
    var changesColl: Boolean = false

    /** True when a primitive argument is boxed into the kind it is (`list.contains(5)` asks for an `Integer`, a `char` is a `Character`). */
    var boxArgs: Boolean = false

    /** True for `new String(...)` and `new StringBuilder(...)`: named `<init>` in the table, found by the checker for `new`. */
    val isConstructor: Boolean get() = name == INIT

    companion object {
        const val INIT = "<init>"
    }
}

/** The built-in classes of level J1b: what they have and how the checker finds it. */
internal object Library {
    private val methods: Map<String, List<LibMethod>> =
        (MathLib.methods + WrapperLib.methods + StringLib.methods + BuilderLib.methods + ArraysLib.methods + ObjectLib.methods + ThrowableLib.methods).groupBy { "${it.owner}.${it.name}" }

    /** `Math.max`, `Integer.parseInt`, `String.valueOf`, ... (static) or `String.length`, `Integer.intValue`, ... (instance). */
    fun candidates(owner: String, name: String, isStatic: Boolean): List<LibMethod> =
        methods["$owner.$name"].orEmpty().filter { it.isStatic == isStatic }

    /** The classes whose static members are implemented. */
    val staticOwners: Set<String> = setOf("Math", "Integer", "Long", "Double", "Boolean", "Character", "Byte", "Short", "String", "Arrays")

    /** The class that the methods of a value of [type] belong to, or null when it has none. */
    fun ownerOf(type: JType): String? = when (type) {
        JType.STRING -> "String"
        JType.STRING_BUILDER -> "StringBuilder"
        JType.INTEGER -> "Integer"
        JType.LONG_BOX -> "Long"
        JType.DOUBLE_BOX -> "Double"
        JType.CHARACTER -> "Character"
        JType.BOOLEAN_BOX -> "Boolean"
        JType.OBJECT -> "Object"
        else -> null
    }

    /** A constant such as `Integer.MAX_VALUE`, or null. */
    fun field(owner: String, name: String): RValue? = WrapperLib.fields["$owner.$name"]

    /** Names of the methods of [owner] with this kind of access, for "Did you mean". */
    fun names(owner: String, isStatic: Boolean): List<String> =
        methods.values.flatten().filter { it.owner == owner && it.isStatic == isStatic }.map { it.name }.distinct().sorted()
}
