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

    /** The parent class (J8b). Null for every class at level J8a: the parent is `Object`. */
    var superclass: ClassInfo? = null

    /** While the starting values of the fields are checked, the fields declared above the one being checked. */
    val fieldsInScope = HashSet<String>()
    var allFieldsInScope = false

    /** The classes whose static fields the starting values of this class's static fields read: they are set first. */
    val staticDependencies = LinkedHashSet<ClassInfo>()

    fun isSubclassOf(other: ClassInfo): Boolean = this === other || superclass?.isSubclassOf(other) == true

    /**
     * The method of this class (or, from J8b, of a parent) that a call of [method] reaches when the object is of this class:
     * the one with the same name and parameter types. At level J8a that is [method] itself, or the method of the same name
     * that an `Object` receiver asks for.
     */
    fun dispatch(method: MethodDecl): MethodDecl = find(method.name, method.paramTypes) ?: method

    /** The method with this name and exactly these parameter types, declared here or in a parent class. */
    fun find(name: String, params: List<JType>): MethodDecl? =
        methods[name]?.firstOrNull { it.params == params }?.decl ?: superclass?.find(name, params)
}
