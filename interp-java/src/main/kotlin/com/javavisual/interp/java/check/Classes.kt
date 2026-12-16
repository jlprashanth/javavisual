package com.javavisual.interp.java.check

import com.javavisual.interp.java.ast.ClassDecl
import com.javavisual.interp.java.ast.MethodDecl

/**
 * One class of the program (J8a), as the checker and the evaluator see it: its fields, its methods, its constructors.
 * Built by the checker before any body is looked at, so a class can use one that is declared further down.
 */
internal class ClassInfo(val decl: ClassDecl) {
    val name: String get() = decl.name

    /** The type of a variable that holds an object of this class. */
    val type: JType.Obj = JType.Obj(this)

    /** Every field, static and not, by name. */
    val fields = LinkedHashMap<String, VarSymbol>()

    /** The fields every object has, in the order they are declared: an object's field values are kept in this order. */
    val instanceFields = ArrayList<VarSymbol>()

    /** The methods by name (static and not). */
    val methods = LinkedHashMap<String, MutableList<MethodSym>>()

    /** The constructors. Empty when the class writes none: Java then adds one with no parameters and no statements. */
    val constructors = ArrayList<MethodSym>()

    /** The parent class (J8b). Null when the class has none written: the parent is `Object`. */
    var superclass: ClassInfo? = null

    /** The interfaces this class implements, or, for an interface, the ones it extends (J8b). */
    val interfaces = ArrayList<ClassInfo>()

    /** The JDK interfaces this class names after `implements` (J9b): `Comparable<Person>`, `Comparator<Person>`, with their argument. */
    val jdkInterfaces = ArrayList<JType.Coll>()

    /** `Comparable<T>` or `Comparator<T>` as this class, a parent or an interface of it has it, or null. */
    fun jdkInterface(name: String): JType.Coll? =
        (classChain + allInterfaces).firstNotNullOfOrNull { c -> c.jdkInterfaces.firstOrNull { it.name == name } }

    /** For the class of `new Rule() { ... }` (J11a): the class whose code made it, and the names of the local variables of the method it was made in. */
    var outer: ClassInfo? = null
    var enclosingLocals: Set<String> = emptySet()

    /** Is this class one that `new Rule() { ... }` made? */
    val isAnonymous: Boolean get() = decl.isAnonymous

    /** A class of the JDK that the program can use as if it were its own (J10: the exception classes). It has no code of its own to run. */
    var isLibrary: Boolean = false

    /** The name with its package, as `Throwable.toString()` writes it for a library class: `java.lang.ArithmeticException`. Plain for a class of the program. */
    var qualifiedName: String = decl.name

    /** Is this class `Throwable` or a kind of it (J10)? Only an object of such a class can be thrown. */
    val isThrowable: Boolean get() = classChain.any { it.isLibrary && it.name == "Throwable" }

    /** Is this class a kind of `RuntimeException` or `Error`: an exception javac does not make the program catch or declare? */
    val isUnchecked: Boolean get() = classChain.any { it.isLibrary && (it.name == "RuntimeException" || it.name == "Error") }

    val isInterface: Boolean get() = decl.isInterface
    val isAbstract: Boolean get() = decl.isInterface || "abstract" in decl.modifiers
    val isFinal: Boolean get() = "final" in decl.modifiers

    /** While the starting values of the fields are checked, the fields declared above the one being checked. */
    val fieldsInScope = HashSet<String>()
    var allFieldsInScope = false

    /** The classes whose static fields the starting values of this class's static fields read: they are set first. */
    val staticDependencies = LinkedHashSet<ClassInfo>()

    /** Is an object of this class also an object of [other]: the same class, a parent, or an interface any of them implements? */
    fun isSubclassOf(other: ClassInfo): Boolean =
        this === other || superclass?.isSubclassOf(other) == true || interfaces.any { it.isSubclassOf(other) }

    /** This class, then its parents, nearest first. */
    val classChain: List<ClassInfo> get() = generateSequence(this) { it.superclass }.toList()

    /** Every interface this class has, directly or through a parent or another interface, nearest first. */
    val allInterfaces: List<ClassInfo>
        get() {
            val found = LinkedHashSet<ClassInfo>()
            fun add(i: ClassInfo) {
                if (found.add(i)) i.interfaces.forEach { add(it) }
            }
            for (c in classChain) c.interfaces.forEach { add(it) }
            return found.toList()
        }

    /** The names of every field a class can use by name: its own and its parents', and the constants of its interfaces. For "did you mean". */
    val allFieldNames: List<String>
        get() = (classChain + allInterfaces).flatMap { it.fields.keys }.distinct()

    /** The names of every method a call on an object of this class can use. */
    val allMethodNames: List<String>
        get() = (classChain + allInterfaces).flatMap { it.methods.keys }.distinct()

    /** The field called [name]: this class's own, else a parent's, else an interface's constant. A field of this class hides one of a parent. */
    fun findField(name: String): VarSymbol? =
        fields[name] ?: superclass?.findField(name) ?: interfaces.firstNotNullOfOrNull { it.findField(name) }

    /**
     * The methods called [name] that a call on an object of this class can mean: its own, then a parent's, then the ones in an
     * interface, a method that another with the same parameters already replaces left out (so there is one per parameter list).
     */
    fun visibleMethods(name: String): List<MethodSym> {
        val out = ArrayList<MethodSym>()
        fun add(list: List<MethodSym>?) {
            for (m in list.orEmpty()) if (out.none { it.params == m.params }) out.add(m)
        }
        for (c in classChain) add(c.methods[name])
        for (i in allInterfaces) add(i.methods[name])
        return out
    }

    /**
     * The method of this class (or of a parent or an interface) that a call of [method] reaches when the object is of this class:
     * the one with the same name and parameter types that has a body. A `private` or `static` method, and a constructor, are not
     * looked up again: they run as they were named.
     */
    fun dispatch(method: MethodDecl): MethodDecl {
        if (method.isPrivate || method.isStatic || method.isConstructor) return method
        return find(method.name, method.paramTypes) ?: method
    }

    /**
     * The method with this name and exactly these parameter types that runs for an object of this class: the nearest one with a
     * body in the class and its parents; else a `default` method of an interface (the most specific one).
     */
    fun find(name: String, params: List<JType>): MethodDecl? {
        for (c in classChain) {
            val m = c.methods[name]?.firstOrNull { it.params == params && !it.isStatic && it.decl.hasBody }
            if (m != null) return m.decl
        }
        val defaults = allInterfaces.mapNotNull { i ->
            i.methods[name]?.firstOrNull { it.params == params && it.decl.hasBody && !it.isStatic }?.decl?.let { i to it }
        }
        // The most specific: one that no other candidate's interface extends.
        return defaults.firstOrNull { (i, _) -> defaults.none { (j, _) -> j !== i && j.isSubclassOf(i) } }?.second
    }

    /** The methods without a body that an object of this class must have a body for: its own, a parent's, an interface's. */
    fun unimplemented(): List<MethodSym> {
        val missing = ArrayList<MethodSym>()
        val holders = classChain + allInterfaces
        for (holder in holders) {
            for (list in holder.methods.values) {
                for (m in list) {
                    // Only a method that is abstract by what is written (`abstract`, or in an interface): one with no body and no `abstract` is E042.
                    if (m.decl.hasBody || m.isStatic || !(holder.isInterface || "abstract" in m.decl.modifiers)) continue
                    if (find(m.decl.name, m.params) == null && missing.none { it.decl.name == m.decl.name && it.params == m.params }) missing.add(m)
                }
            }
        }
        return missing
    }
}
