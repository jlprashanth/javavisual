package com.javavisual.interp.java.check

import com.javavisual.interp.java.ast.ClassDecl
import com.javavisual.interp.java.ast.MethodDecl
import com.javavisual.interp.java.ast.Stmt
import com.javavisual.interp.java.ast.TypeNode
import com.javavisual.trace.Span

/**
 * The exception classes of the JDK (J10), as classes of the program with no code: `Throwable` is the root, with one private field,
 * `message`. Each has the two constructors `X()` and `X(String)`, which run without a frame of their own, and `getMessage()`
 * (`Library`, owner `Throwable`). A class of the program can extend any of them; the evaluator makes the objects the library throws
 * from the same classes, so a `catch` finds a runtime exception exactly as it finds one thrown with `throw`.
 */
internal object ExceptionClasses {
    private class Row(val name: String, val parent: String?, val pkg: String)

    private val ROWS = listOf(
        Row("Throwable", null, "java.lang"),
        Row("Exception", "Throwable", "java.lang"),
        Row("Error", "Throwable", "java.lang"),
        Row("RuntimeException", "Exception", "java.lang"),
        Row("ArithmeticException", "RuntimeException", "java.lang"),
        Row("IndexOutOfBoundsException", "RuntimeException", "java.lang"),
        Row("ArrayIndexOutOfBoundsException", "IndexOutOfBoundsException", "java.lang"),
        Row("StringIndexOutOfBoundsException", "IndexOutOfBoundsException", "java.lang"),
        Row("NegativeArraySizeException", "RuntimeException", "java.lang"),
        Row("NullPointerException", "RuntimeException", "java.lang"),
        Row("ClassCastException", "RuntimeException", "java.lang"),
        Row("IllegalArgumentException", "RuntimeException", "java.lang"),
        Row("NumberFormatException", "IllegalArgumentException", "java.lang"),
        Row("IllegalStateException", "RuntimeException", "java.lang"),
        Row("UnsupportedOperationException", "RuntimeException", "java.lang"),
        Row("ConcurrentModificationException", "RuntimeException", "java.util"),
        Row("NoSuchElementException", "RuntimeException", "java.util"),
        Row("EmptyStackException", "RuntimeException", "java.util"),
        Row("IllegalFormatException", "IllegalArgumentException", "java.util"),
        Row("UnknownFormatConversionException", "IllegalFormatException", "java.util"),
        Row("MissingFormatArgumentException", "IllegalFormatException", "java.util"),
        Row("IllegalFormatConversionException", "IllegalFormatException", "java.util"),
        Row("VirtualMachineError", "Error", "java.lang"),
        Row("StackOverflowError", "VirtualMachineError", "java.lang"),
        Row("IOException", "Exception", "java.io"),
    )

    /** The names a learner can write for an exception of the JDK. */
    val NAMES: Set<String> = ROWS.map { it.name }.toSet()

    private val DUMMY = Span(1, 1, 1, 1)

    /** Every exception class of the table, parents first. */
    fun build(): MutableMap<String, ClassInfo> {
        val map = LinkedHashMap<String, ClassInfo>()
        for (row in ROWS) make(map, row.name, row.parent?.let { map.getValue(it) }, row.pkg)
        return map
    }

    /** A class the library throws that is not in the table: it is made when first needed, as a kind of `RuntimeException`. */
    fun synthesize(map: MutableMap<String, ClassInfo>, name: String): ClassInfo =
        map[name] ?: make(map, name, map.getValue("RuntimeException"), "java.lang")

    private fun make(map: MutableMap<String, ClassInfo>, name: String, parent: ClassInfo?, pkg: String): ClassInfo {
        val decl = ClassDecl(name, DUMMY, setOf("public"), emptyList(), emptyList(), emptyList(), DUMMY)
        val info = ClassInfo(decl)
        decl.info = info
        info.isLibrary = true
        info.qualifiedName = "$pkg.$name"
        info.superclass = parent
        if (parent == null) {
            val message = VarSymbol("message", JType.STRING, 0, false, 0)
            message.owner = info
            message.isPrivate = true
            info.fields["message"] = message
            info.instanceFields.add(message)
        } else {
            info.instanceFields.addAll(parent.instanceFields)
        }
        info.constructors.add(constructor(info, emptyList()))
        info.constructors.add(constructor(info, listOf(JType.STRING)))
        map[name] = info
        return info
    }

    private fun constructor(info: ClassInfo, params: List<JType>): MethodSym {
        val decl = MethodDecl(
            info.name, DUMMY, setOf("public"), TypeNode("void", 0, DUMMY), emptyList(), Stmt.Block(emptyList(), DUMMY), DUMMY,
            isConstructor = true,
        )
        decl.owner = info
        decl.frameName = "new ${info.name}"
        decl.paramTypes = params
        decl.paramSymbols = params.mapIndexed { i, t -> VarSymbol("message", t, 0, false, i) }
        decl.returns = JType.VOID
        return MethodSym(decl, false)
    }
}
