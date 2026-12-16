package com.javavisual.interp.java.ast

import com.javavisual.interp.java.check.ClassInfo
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
) : Node() {
    /** Set by the checker: the class whose `main` runs (J8a: the class named `Main`, else the first class that has a `main`). */
    var entry: ClassDecl? = null

    /** Set by the checker: the exception classes of the JDK (J10) by name, with any the library may throw that the program never names. */
    var libraryClasses: MutableMap<String, ClassInfo> = LinkedHashMap()
}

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
    /** The constructors, in source order (J8a). */
    val constructors: List<MethodDecl> = emptyList(),
    override val span: Span,
    /** `interface Shape { ... }` (J8b). */
    val isInterface: Boolean = false,
    /** `class Dog extends Animal`: the parent as written (J8b). */
    val superclass: TypeNode? = null,
    /** `class A implements B, C`, or `interface A extends B, C`: the interfaces as written (J8b). */
    val interfaces: List<TypeNode> = emptyList(),
    /** `new Rule() { ... }` (J11a): a class with no name written, made where it is used. [name] is then `Main$1`; [interfaces] holds the type after `new`. */
    val isAnonymous: Boolean = false,
) : Node() {
    /** Set by the checker: what the class has and how a call finds it. */
    var info: ClassInfo? = null
}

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
    /** A constructor (J8a): [name] is the class's name and [returnType] is `void`. */
    val isConstructor: Boolean = false,
    /** False for `abstract void f();` and an interface's `double area();`: [body] is then an empty block on the `;`. */
    val hasBody: Boolean = true,
    /** Where `@Override` stood in front of the method, if it did (J8b). */
    val overrideSpan: Span? = null,
    /** `throws IOException, InterruptedException`: the types as written (J10). */
    val throwsTypes: List<TypeNode> = emptyList(),
) : Node() {
    val isStatic: Boolean get() = "static" in modifiers
    val isPrivate: Boolean get() = "private" in modifiers
    val isAbstract: Boolean get() = !hasBody

    /** Set by the checker: the class this method is declared in. */
    var owner: ClassInfo? = null

    /** Set by the checker: the name of the frame a call makes (`square`, `Util.max`, `Counter.increment`, `new Counter`). */
    var frameName: String = name

    /** Set by the checker for a constructor: the `final` fields its body gives a value. */
    var assignedFinals: Set<VarSymbol> = emptySet()

    /** Set by the checker: how many local variable slots a call of this method needs. */
    var slotCount: Int = 0

    /** Set by the checker: the exception classes the `throws` clause names (J10). */
    var thrown: List<ClassInfo> = emptyList()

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

/**
 * A written type: `int`, `String`, `void`. `dims` counts `[]` pairs. From J9a a class name may carry type arguments:
 * `List<Integer>` has [args] = `[Integer]`; `new ArrayList<>()` has [diamond] set (the arguments are the ones the target has).
 */
internal class TypeNode(
    val name: String,
    val dims: Int,
    override val span: Span,
    val args: List<TypeNode> = emptyList(),
    val diamond: Boolean = false,
) : Node() {
    /** True when `<...>` was written, empty or not. */
    val hasArgs: Boolean get() = args.isNotEmpty() || diamond
}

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

    /** `this(args);` as the first statement of a constructor (J8a), or `super(args);` (J8b, [isSuper]). */
    class CtorCall(val args: List<Expr>, val keywordSpan: Span, override val span: Span, val isSuper: Boolean = false) : Stmt() {
        /** Set by the checker: the constructor this runs (of the same class, or of the parent for `super`). Null for a parent that writes none. */
        var target: MethodDecl? = null
    }

    /** `throw new IllegalStateException("x");` (J10). */
    class Throw(val value: Expr, override val span: Span) : Stmt()

    /**
     * `try { ... } catch (A | B e) { ... } finally { ... }` (J10). [finallySpan] is the `finally` keyword, [block] the try body.
     */
    class Try(
        val block: Block,
        val catches: List<CatchClause>,
        val finallyBlock: Block?,
        val tryKeyword: Span,
        val finallyKeyword: Span?,
        override val span: Span,
    ) : Stmt()

    class Break(val label: String?, override val span: Span) : Stmt()

    class Continue(val label: String?, override val span: Span) : Stmt()

    class Labeled(val label: String, val labelSpan: Span, val body: Stmt, override val span: Span) : Stmt()

    class Empty(override val span: Span) : Stmt()
}

/** `catch (IOException | NumberFormatException e) { ... }`: one or more types, the variable, the body (J10). */
internal class CatchClause(
    val types: List<TypeNode>,
    val name: String,
    val nameSpan: Span,
    val body: Stmt.Block,
    val keywordSpan: Span,
    override val span: Span,
) : Node() {
    /** Set by the checker: the exception classes [types] name, in order. */
    var classes: List<ClassInfo> = emptyList()

    /** Set by the checker: the variable that holds the exception. */
    var symbol: VarSymbol? = null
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
        /** Set by the checker for `Main.count` (a static field) and for `c.count`, `this.label` (the field of an object): the field this names. */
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

    /**
     * `new String("hi")`, `new StringBuilder()` (J7): a library class made with its constructor, and (J8a) `new Counter("a")`: an
     * object of a class of the program. [name] is the class as written.
     */
    class NewObject(
        val name: String,
        val nameSpan: Span,
        val args: List<Expr>,
        override val span: Span,
        /** The type arguments written after the name (`new ArrayList<Integer>()`), and whether it was the diamond `<>` (J9a). */
        val typeArgs: List<TypeNode> = emptyList(),
        val diamond: Boolean = false,
        /** `new Rule() { ... }` (J11a): the class written after the arguments. */
        val body: ClassDecl? = null,
    ) : Expr() {
        /** Set by the checker: the constructor this runs. */
        var lib: LibMethod? = null

        /** Set by the checker for a class of the program. */
        var cls: ClassInfo? = null

        /** Set by the checker: the constructor of [cls] this runs. Null when the class writes none (Java adds an empty one). */
        var ctor: MethodDecl? = null
    }

    /** `this` (J8a). */
    class This(override val span: Span) : Expr()

    /** `super` (J8b), or `Shape.super` ([qualifier] names the interface): only ever in front of `.name` or `.name(args)`. */
    class Super(val qualifier: String?, override val span: Span) : Expr() {
        /** Set by the checker: the class whose methods `super.` reaches: the parent class, or the named interface. Null when the parent is `Object`. */
        var from: ClassInfo? = null
    }

    /** `value instanceof Type` (J8a). */
    class InstanceOf(val operand: Expr, val type: TypeNode, override val span: Span) : Expr() {
        /** Set by the checker: the type the value is tested against. */
        var tested: JType = JType.ERROR
    }

    /** `{1, 2, 3}`: the list that fills an array. Its [jtype] is the array type it fills, set by the checker. */
    class ArrayInit(val elements: List<Expr>, override val span: Span) : Expr()

    /**
     * `n -> n > 10`, `(a, b) -> { ... }`, `() -> 7` (J11a). [params] have a type only when one was written. Exactly one of [bodyExpr]
     * and [bodyBlock] is set. [paramsSpan] is where the parameters are: the lambda's `Call` step stands on its line.
     */
    class Lambda(
        val params: List<LambdaParam>,
        val bodyExpr: Expr?,
        val bodyBlock: Stmt.Block?,
        val paramsSpan: Span,
        override val span: Span,
    ) : Expr() {
        /** Set by the checker: the method the lambda runs as (frame name `lambda`), with the target's parameter and return types. */
        var decl: MethodDecl? = null

        /** Set by the checker: each variable of the method around that the body uses (outer), and the copy the lambda's frame holds (inner). */
        var captures: List<Pair<VarSymbol, VarSymbol>> = emptyList()

        /** True for the lambda a method reference stands for: it runs with no frame and no `Call` or `Return` of its own. */
        var isReference: Boolean = false
    }

    /**
     * `String::length`, `System.out::println`, `Main::cost`, `Pet::new` (J11a). [qualifier] is a class name or a value; [name] is the
     * method, or `new`. The checker turns it into a [Lambda] ([lambda]) once it knows the interface it is given to.
     */
    class MethodRef(val qualifier: Expr, val name: String, override val span: Span) : Expr() {
        var lambda: Lambda? = null
    }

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

/** One parameter of a lambda: its type only when it was written (`(int a, int b) ->`). */
internal class LambdaParam(val type: TypeNode?, val name: String, override val span: Span) : Node()

/** Library calls the evaluator knows. */
internal enum class Builtin { PRINT, PRINTLN, PRINTF }
