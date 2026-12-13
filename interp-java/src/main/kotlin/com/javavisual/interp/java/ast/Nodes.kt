package com.javavisual.interp.java.ast

import com.javavisual.interp.java.check.JType
import com.javavisual.interp.java.check.VarSymbol
import com.javavisual.interp.java.eval.RValue
import com.javavisual.interp.java.lib.LibMethod
import com.javavisual.trace.Span

/** Every node knows the exact source text it came from. */
internal sealed class Node {
    abstract val span: Span
}

// ---- Declarations ----

internal class CompilationUnit(
    val imports: List<ImportDecl>,
    val classes: List<ClassDecl>,
    override val span: Span,
) : Node()

/** Imports are accepted and ignored. `name` is the dotted name without a trailing `.*`. */
internal class ImportDecl(
    val name: String,
    val isStatic: Boolean,
    val onDemand: Boolean,
    override val span: Span,
) : Node()

internal class ClassDecl(
    val name: String,
    val nameSpan: Span,
    val modifiers: Set<String>,
    val methods: List<MethodDecl>,
    /** Fields, in source order. Level J5 runs the static ones. */
    val fields: List<FieldDecl> = emptyList(),
    override val span: Span,
) : Node()

/** `static int count = 0, total;` in the body of a class. */
internal class FieldDecl(
    val modifiers: Set<String>,
    val type: TypeNode,
    val declarators: List<Declarator>,
    override val span: Span,
) : Node()

internal class MethodDecl(
    val name: String,
    val nameSpan: Span,
    val modifiers: Set<String>,
    val returnType: TypeNode,
    val params: List<Param>,
    val body: Stmt.Block,
    override val span: Span,
) : Node() {
    /** Set by the checker: how many local variable slots a call of this method needs. */
    var slotCount: Int = 0

    /** Set by the checker: what the method takes and gives back, and the parameters as variables. */
    var paramTypes: List<JType> = emptyList()
    var returns: JType = JType.VOID
    var paramSymbols: List<VarSymbol> = emptyList()
}

internal class Param(
    val type: TypeNode,
    val name: String,
    val isFinal: Boolean,
    override val span: Span,
) : Node()

/** A written type: `int`, `String`, `void`. `dims` counts `[]` pairs. */
internal class TypeNode(
    val name: String,
    val dims: Int,
    override val span: Span,
) : Node()

// ---- Statements ----

internal sealed class Stmt : Node() {
    class Block(val statements: List<Stmt>, override val span: Span) : Stmt()

    class LocalVar(
        val type: TypeNode,
        val isFinal: Boolean,
        val declarators: List<Declarator>,
        override val span: Span,
    ) : Stmt()

    class ExprStmt(val expr: Expr, override val span: Span) : Stmt()

    class If(
        val condition: Expr,
        val thenBranch: Stmt,
        val elseBranch: Stmt?,
        override val span: Span,
    ) : Stmt()

    class Switch(val selector: Expr, val groups: List<SwitchGroup>, override val span: Span) : Stmt()

    class While(val condition: Expr, val body: Stmt, override val span: Span) : Stmt()

    class DoWhile(val body: Stmt, val condition: Expr, override val span: Span) : Stmt()

    /** `init` is one LocalVar or any number of ExprStmt. Any part may be empty. */
    class For(
        val init: List<Stmt>,
        val condition: Expr?,
        val update: List<Expr>,
        val body: Stmt,
        override val span: Span,
    ) : Stmt()

    /** `for (int x : numbers) body`: one round for each element of an array (J6). */
    class ForEach(
        val isFinal: Boolean,
        val type: TypeNode,
        val name: String,
        val nameSpan: Span,
        val iterable: Expr,
        val body: Stmt,
        override val span: Span,
    ) : Stmt() {
        /** Set by the checker: the loop variable. */
        var symbol: VarSymbol? = null
    }

    /** `return;` or `return value;`. */
    class Return(val value: Expr?, override val span: Span) : Stmt()

    class Break(val label: String?, override val span: Span) : Stmt()

    class Continue(val label: String?, override val span: Span) : Stmt()

    class Labeled(val label: String, val labelSpan: Span, val body: Stmt, override val span: Span) : Stmt()

    class Empty(override val span: Span) : Stmt()
}

internal class Declarator(
    val name: String,
    val nameSpan: Span,
    val init: Expr?,
    override val span: Span,
    /** `int a[]`: the `[]` pairs written after the name (J6). */
    val extraDims: Int = 0,
) : Node() {
    /** Set by the checker. Null when the declaration is wrong. */
    var symbol: VarSymbol? = null
}

/** One or more labels followed by the statements that run from there. */
internal class SwitchGroup(
    val labels: List<SwitchLabel>,
    val body: List<Stmt>,
    override val span: Span,
) : Node()

/** `value == null` is `default`. */
internal class SwitchLabel(val value: Expr?, override val span: Span) : Node()

// ---- Expressions ----

internal enum class LiteralKind { INT, LONG, FLOAT, DOUBLE, CHAR, STRING, BOOLEAN, NULL }

internal sealed class Expr : Node() {
    /** Set by the checker: the type of the value this expression gives. */
    var jtype: JType = JType.ERROR

    /** Set by the checker when the value is known without running the program. */
    var constant: RValue? = null

    /** `text` is the source form. `value` is the decoded content of a char or String literal. */
    class Literal(
        val kind: LiteralKind,
        val text: String,
        val value: String?,
        override val span: Span,
    ) : Expr()

    class Name(val name: String, override val span: Span) : Expr() {
        /** Set by the checker: the variable this name refers to. */
        var symbol: VarSymbol? = null
    }

    /** Prefix `+`, `-`, `!`, `~`. */
    class Unary(val op: String, val operand: Expr, override val span: Span) : Expr()

    /** `++` or `--`, before or after the target. */
    class IncDec(val op: String, val prefix: Boolean, val target: Expr, override val span: Span) : Expr()

    class Binary(
        val op: String,
        val left: Expr,
        val right: Expr,
        val opSpan: Span,
        override val span: Span,
    ) : Expr()

    /** `=` and every compound assignment. */
    class Assign(
        val op: String,
        val target: Expr,
        val value: Expr,
        val opSpan: Span,
        override val span: Span,
    ) : Expr()

    class Conditional(
        val condition: Expr,
        val whenTrue: Expr,
        val whenFalse: Expr,
        override val span: Span,
    ) : Expr()

    class Cast(val type: TypeNode, val operand: Expr, override val span: Span) : Expr()

    class Paren(val inner: Expr, override val span: Span) : Expr()

    /** `target.name` */
    class Select(val target: Expr, val name: String, val nameSpan: Span, override val span: Span) : Expr() {
        /** Set by the checker for `Main.count`: the static field this names. */
        var symbol: VarSymbol? = null

        /** Set by the checker for `a.length` on an array. */
        var isArrayLength: Boolean = false
    }

    /** `array[index]` (J6). */
    class Index(val array: Expr, val index: Expr, override val span: Span) : Expr()

    /**
     * `new int[3]`, `new int[2][3]`, `new int[2][]`, `new int[]{1, 2}` (J6). [dims] are the sizes written,
     * [openDims] the `[]` pairs without a size after them; [init] is the `{...}` list of the last form.
     * [type] is the element type with no `[]` in it.
     */
    class NewArray(
        val type: TypeNode,
        val dims: List<Expr>,
        val openDims: Int,
        val init: ArrayInit?,
        override val span: Span,
    ) : Expr()

    /** `new String("hi")`, `new StringBuilder()` (J7): a library class made with its constructor. [name] is the class as written. */
    class NewObject(
        val name: String,
        val nameSpan: Span,
        val args: List<Expr>,
        override val span: Span,
    ) : Expr() {
        /** Set by the checker: the constructor this runs. */
        var lib: LibMethod? = null
    }

    /** `{1, 2, 3}`: the list that fills an array. Its [jtype] is the array type it fills, set by the checker. */
    class ArrayInit(val elements: List<Expr>, override val span: Span) : Expr()

    /** `name(args)` or `target.name(args)` */
    class Call(
        val target: Expr?,
        val name: String,
        val nameSpan: Span,
        val args: List<Expr>,
        override val span: Span,
    ) : Expr() {
        /** Set by the checker: which built-in this call runs. */
        var builtin: Builtin? = null

        /** Set by the checker: the library method this call runs (`Math.max`, `s.length`, ...). */
        var lib: LibMethod? = null

        /** Set by the checker: the method of the program this call runs. */
        var method: MethodDecl? = null
    }
}

/** Library calls the evaluator knows. */
internal enum class Builtin { PRINT, PRINTLN, PRINTF }
