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

    /**
     * A lambda or a method reference that is an argument (J11a): its type is only known once the call has chosen the method that
     * takes it. [arities] are the numbers of values it can take (a lambda has one; a method reference may have several), or null for any.
     */
    class PolyFn(val isLambda: Boolean, val arities: Set<Int>?) : JType(if (isLambda) "a lambda" else "a method reference")

    /** The result of a lambda whose type the body decides (`map(n -> n * 10)`, J11b): never the type of a variable. */
    object INFER : JType("?")

    /** Stands for "no common type found" while the type of `List.of(...)` is worked out. Never the type of a variable. */
    object CLASS_PLACEHOLDER : JType("?")

    /** An array of [element]s (J6): `int[]`, `String[]`, `int[][]` (an array of `int[]`). Two array types are equal when their elements are. */
    data class Arr(val element: JType) : JType(element.display + "[]")

    /** An object of a class of the program (J8a): `Counter`, `Point`. Two are equal when the class is the same. */
    data class Obj(val info: ClassInfo) : JType(info.name)

    /**
     * A collection of the JDK (J9a) with its type arguments: `List<Integer>`, `Map<String, List<Integer>>`, `Iterator<String>`,
     * `Map.Entry<String, Integer>`. [diamond] is the type of `new ArrayList<>()` (and of an empty `List.of()`), whose arguments
     * are the ones of whatever it is stored in; it only exists until it meets its target. Two are equal when everything is.
     */
    data class Coll(val name: String, val args: List<JType>, val diamond: Boolean = false) :
        JType(name + (if (diamond) "<>" else if (args.isEmpty()) "" else args.joinToString(", ", "<", ">") { it.display }))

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
    val isReference: Boolean get() = this == STRING || this == STRING_BUILDER || this == NULL || this == OBJECT || isBox || this is Arr || this is Obj || this is Coll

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
        from is JType.Coll && to is JType.Coll -> Colls.assignable(from, to)
        from is JType.Obj && to is JType.Coll -> implementsJdk(from, to)
        else -> false
    }

    /**
     * Does the class of [from] implement the JDK interface [to] (`Comparable<Person>`, `Comparator<Person>`)? A `Comparator<Animal>` may
     * stand where a `Comparator<Dog>` is wanted (the JDK's `Comparator<? super T>`), so the argument may be a parent of the wanted one.
     */
    fun implementsJdk(from: JType.Obj, to: JType.Coll): Boolean {
        val own = from.info.jdkInterface(to.name) ?: return false
        if (to.diamond || own.args == to.args) return true
        val ownArg = own.args.singleOrNull() as? JType.Obj ?: return false
        val wanted = to.args.singleOrNull() as? JType.Obj ?: return false
        return to.name == "Comparator" && wanted.info.isSubclassOf(ownArg.info)
    }

    /** Can a value of reference type [a] and one of [b] be the same object? (`==`, `instanceof` and casts need this.) */
    fun related(a: JType, b: JType): Boolean = when {
        a == JType.NULL || b == JType.NULL || a == JType.OBJECT || b == JType.OBJECT -> true
        // Two collections can be the same object when one is a kind of the other (`List` and `ArrayList`) with the same arguments;
        // a collection and an object of the program only through an interface of the program (never: the JDK types are not theirs).
        a is JType.Coll && b is JType.Coll -> Colls.assignable(a, b) || Colls.assignable(b, a)
        a is JType.Coll && b is JType.Obj -> implementsJdk(b, a)
        a is JType.Obj && b is JType.Coll -> implementsJdk(a, b)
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

/** The collection classes of J9a (INTERPRETER_SPEC section 6): their names, what each is a kind of, and what is allowed as a type argument. */
internal object Colls {
    /** Class name to the number of type arguments it takes. */
    val ARITY: Map<String, Int> = mapOf(
        "ArrayList" to 1, "LinkedList" to 1, "List" to 1, "ArrayDeque" to 1, "Deque" to 1, "Queue" to 1, "Stack" to 1,
        "HashSet" to 1, "Set" to 1, "HashMap" to 2, "Map" to 2, "Map.Entry" to 2, "Iterator" to 1, "Collection" to 1,
        "PriorityQueue" to 1, "LinkedHashMap" to 2, "TreeMap" to 2, "LinkedHashSet" to 1, "TreeSet" to 1, "Comparator" to 1, "Comparable" to 1,
        "Runnable" to 0, "Predicate" to 1, "Function" to 2, "BiFunction" to 3, "Consumer" to 1, "BiConsumer" to 2,
        "Supplier" to 1, "UnaryOperator" to 1, "BinaryOperator" to 1,
        "Stream" to 1, "IntStream" to 0, "Optional" to 1, "OptionalInt" to 0, "OptionalDouble" to 0,
    )

    /** The classes of J11b a program imports from `java.util.stream` (`Optional` is `java.util`'s). */
    val STREAM_CLASSES = setOf("Stream", "IntStream", "Collectors")

    /** The classes a learner can make with `new`. */
    val CONCRETE = setOf("ArrayList", "LinkedList", "ArrayDeque", "Stack", "HashSet", "HashMap", "PriorityQueue", "LinkedHashMap", "TreeMap", "LinkedHashSet", "TreeSet")

    /** For each class, the classes and interfaces it is a kind of (itself first). */
    private val KINDS: Map<String, Set<String>> = mapOf(
        "ArrayList" to setOf("ArrayList", "List", "Collection"),
        "LinkedList" to setOf("LinkedList", "List", "Deque", "Queue", "Collection"),
        "List" to setOf("List", "Collection"),
        "ArrayDeque" to setOf("ArrayDeque", "Deque", "Queue", "Collection"),
        "Deque" to setOf("Deque", "Queue", "Collection"),
        "Queue" to setOf("Queue", "Collection"),
        "Stack" to setOf("Stack", "List", "Collection"),
        "HashSet" to setOf("HashSet", "Set", "Collection"),
        "Set" to setOf("Set", "Collection"),
        "Collection" to setOf("Collection"),
        "HashMap" to setOf("HashMap", "Map"),
        "LinkedHashMap" to setOf("LinkedHashMap", "HashMap", "Map"),
        "TreeMap" to setOf("TreeMap", "Map"),
        "LinkedHashSet" to setOf("LinkedHashSet", "HashSet", "Set", "Collection"),
        "TreeSet" to setOf("TreeSet", "Set", "Collection"),
        "PriorityQueue" to setOf("PriorityQueue", "Queue", "Collection"),
        "Comparator" to setOf("Comparator"),
        "Comparable" to setOf("Comparable"),
        "Runnable" to setOf("Runnable"), "Predicate" to setOf("Predicate"), "Function" to setOf("Function"),
        "BiFunction" to setOf("BiFunction"), "Consumer" to setOf("Consumer"), "BiConsumer" to setOf("BiConsumer"),
        "Supplier" to setOf("Supplier"), "UnaryOperator" to setOf("UnaryOperator", "Function"), "BinaryOperator" to setOf("BinaryOperator", "BiFunction"),
        "Map" to setOf("Map"),
        "Map.Entry" to setOf("Map.Entry"),
        "Iterator" to setOf("Iterator"),
        "Stream" to setOf("Stream"), "IntStream" to setOf("IntStream"), "Optional" to setOf("Optional"),
        "OptionalInt" to setOf("OptionalInt"), "OptionalDouble" to setOf("OptionalDouble"), "Collector" to setOf("Collector"),
        "IntPredicate" to setOf("IntPredicate"), "IntUnaryOperator" to setOf("IntUnaryOperator"), "IntBinaryOperator" to setOf("IntBinaryOperator"),
        "IntFunction" to setOf("IntFunction"), "ToIntFunction" to setOf("ToIntFunction"), "IntConsumer" to setOf("IntConsumer"),
    )

    fun isKindOf(sub: String, sup: String): Boolean = sup in KINDS[sub].orEmpty()

    /** Can a value of [from] go where [to] is wanted, with no cast? The type arguments must be equal (generics do not bend); a diamond takes the target's. */
    fun assignable(from: JType.Coll, to: JType.Coll): Boolean {
        if (!isKindOf(from.name, to.name)) return false
        if (from.diamond || to.diamond) return true
        // `UnaryOperator<T>` is a `Function<T, T>`, and `BinaryOperator<T>` a `BiFunction<T, T, T>`.
        if (from.name == "UnaryOperator" || from.name == "BinaryOperator") {
            if (from.name != to.name) return from.args.size == 1 && to.args.all { it == from.args[0] }
        }
        return from.args == to.args
    }

    /** The collections you can go through with a for-each loop (`Map` and `Iterator` are not). */
    fun isIterable(type: JType.Coll): Boolean = isKindOf(type.name, "Collection")

    /** The type a for-each loop over [type] gives its variable. */
    fun elementOf(type: JType.Coll): JType = type.args.firstOrNull() ?: JType.OBJECT

    fun isList(type: JType.Coll): Boolean = isKindOf(type.name, "List")
    fun isDeque(type: JType.Coll): Boolean = isKindOf(type.name, "Deque") || type.name == "Queue" || type.name == "PriorityQueue"
    fun isSet(type: JType.Coll): Boolean = isKindOf(type.name, "Set")
    fun isMap(type: JType.Coll): Boolean = isKindOf(type.name, "Map")
}
