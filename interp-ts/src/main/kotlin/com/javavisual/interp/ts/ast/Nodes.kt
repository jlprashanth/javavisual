package com.javavisual.interp.ts.ast

import com.javavisual.interp.ts.check.Sym
import com.javavisual.interp.ts.check.Ty
import com.javavisual.trace.Span

/** A type written after a colon, `as`, `extends` and so on. */
internal sealed class TypeNode {
    abstract val span: Span

    class Keyword(val name: String, override val span: Span) : TypeNode()
    class StrLit(val value: String, override val span: Span) : TypeNode()
    class NumLit(val value: Double, override val span: Span) : TypeNode()
    class BoolLit(val value: Boolean, override val span: Span) : TypeNode()
    class Union(val members: List<TypeNode>, override val span: Span) : TypeNode()

    /** `Point`, `Array<number>`, `Record<string, number>`. */
    class Named(val name: String, val args: List<TypeNode>, override val span: Span) : TypeNode()

    /** `number[]`. */
    class ArrayOf(val element: TypeNode, override val span: Span) : TypeNode()

    /** `[number, string]`. */
    class Tuple(val elements: List<TypeNode>, override val span: Span) : TypeNode()

    /** `{ x: number; y?: string; greet(): void; [key: string]: number }`. */
    class ObjectType(val members: List<TypeMember>, override val span: Span) : TypeNode()

    /** `(x: number, y: number) => number`. */
    class FuncType(val typeParams: List<String>, val params: List<Param>, val ret: TypeNode, override val span: Span) : TypeNode()
}

/** One member of an object type or an interface. A method has [params]; an index signature has [indexKey]. */
internal class TypeMember(
    val name: String,
    val nameSpan: Span,
    val optional: Boolean,
    val readonly: Boolean,
    val type: TypeNode?,
    val params: List<Param>?,
    val typeParams: List<String>,
    val indexKey: TypeNode?,
    val span: Span,
)

/** What a name is bound to by a binding pattern: a plain name, or an object or array pattern. */
internal sealed class Pat {
    abstract val span: Span

    class Name(val name: String, override val span: Span) : Pat() {
        var sym: Sym? = null
    }

    /** A place that already exists, in an assignment pattern: `[a[0], b.x] = ...`. */
    class Target(val expr: Expr, override val span: Span) : Pat()

    /** `{ a, b: c, d = 1, ...rest }`. */
    class ObjectPat(val props: List<PatProp>, val rest: Pat?, override val span: Span) : Pat()

    /** `[a, , b = 2, ...rest]`; a hole is null. */
    class ArrayPat(val elements: List<PatElem?>, val rest: Pat?, override val span: Span) : Pat()
}

internal class PatProp(val key: String, val keySpan: Span, val computed: Expr?, val target: Pat, val default: Expr?)

internal class PatElem(val target: Pat, val default: Expr?)

/** A parameter of a function, an arrow, a method or a constructor. */
internal class Param(
    val pat: Pat,
    val type: TypeNode?,
    val optional: Boolean,
    val default: Expr?,
    val rest: Boolean,
    /** `public`, `private`, `protected` or `readonly` on a constructor parameter: it also makes a field. */
    val access: String?,
    val readonly: Boolean,
    val span: Span,
) {
    val isProperty: Boolean get() = access != null || readonly
    val name: String get() = (pat as? Pat.Name)?.name ?: ""
}

internal enum class FuncKind { DECLARATION, EXPRESSION, ARROW, METHOD, CONSTRUCTOR }

/** Every kind of function: the checker fills in the captures and the scope contents, the evaluator reads them. */
internal class Func(
    val kind: FuncKind,
    val name: String?,
    val nameSpan: Span,
    val typeParams: List<String>,
    val params: List<Param>,
    val retType: TypeNode?,
    /** A block body, or null for an arrow with an expression body. */
    val body: Stmt.Block?,
    val exprBody: Expr?,
    val span: Span,
) {
    var isStatic = false

    /** `async function`, an async arrow or an async method: a call gives a Promise and the body may `await`. */
    var isAsync = false

    /** Set by the checker. The variable a declaration or named expression binds. */
    var sym: Sym? = null

    /** The names the function body uses from enclosing functions or blocks (not the script's top level), in first-use order. */
    var captures: List<Sym> = emptyList()

    /** The variables of the parameters, in order. */
    var paramSyms: List<Sym> = emptyList()

    /** What the body block owns: its own `let`, `const`, `var`, functions and classes. */
    var bodyDeclared: List<Sym> = emptyList()

    /** The name this function has (`Function.name`): written, or taken from what it is assigned to. */
    var inferredName: String? = null

    /** Set when the function has its own variable for a named function expression. */
    var selfSym: Sym? = null

    /** The class it belongs to, for methods and constructors. */
    var owner: ClassDecl? = null

    /** The type of its return expressions, worked out by the checker (the declared type when written). */
    var returnTy: Ty? = null

    val isArrow: Boolean get() = kind == FuncKind.ARROW
}

internal class ClassField(
    val name: String,
    val nameSpan: Span,
    val type: TypeNode?,
    val init: Expr?,
    val isStatic: Boolean,
    val access: String,
    val readonly: Boolean,
    val optional: Boolean,
    val span: Span,
    /** `x!: number`: the program promises it is set. */
    val definite: Boolean = false,
)

internal class ClassDecl(
    val name: String,
    val nameSpan: Span,
    val typeParams: List<String>,
    val superName: Expr.Ident?,
    val implements: List<TypeNode>,
    val fields: List<ClassField>,
    val ctor: Func?,
    val methods: List<Func>,
    val methodAccess: Map<Func, String>,
    val span: Span,
    val closeBrace: Span,
) {
    /** Set by the checker. */
    var sym: Sym? = null

    /** The variable the class body uses for its own name (a class sees itself, constant). */
    var superSym: Sym? = null

    /** Parent in the program, when `extends` names a class of the program. */
    var parent: ClassDecl? = null

    /** The parameter properties of the constructor, in order. */
    val paramProps: List<Param> get() = ctor?.params?.filter { it.isProperty } ?: emptyList()
}

internal class ObjProp(
    val kind: Kind,
    val key: String,
    val keySpan: Span,
    /** A computed key `[expr]`. */
    val computed: Expr?,
    val value: Expr?,
    val span: Span,
) {
    enum class Kind { VALUE, SHORTHAND, METHOD, SPREAD }
}

internal sealed class Expr {
    abstract val span: Span

    /** Set by the checker. */
    var ty: Ty? = null

    class Num(val value: Double, override val span: Span) : Expr()
    class Str(val value: String, override val span: Span) : Expr()
    class Bool(val value: Boolean, override val span: Span) : Expr()
    class Null(override val span: Span) : Expr()

    /** `quasis.size == exprs.size + 1`. */
    class Template(val quasis: List<String>, val exprs: List<Expr>, override val span: Span) : Expr()

    class Ident(val name: String, override val span: Span) : Expr() {
        /** The variable it names; null for a global (`Math`, `console`, `undefined`, ...). */
        var sym: Sym? = null
    }

    class Paren(val inner: Expr, override val span: Span) : Expr()

    /** `+ - ! ~ typeof void`. */
    class Unary(val op: String, val operand: Expr, override val span: Span) : Expr()

    /** `++` and `--`, prefix or postfix. */
    class Update(val op: String, val prefix: Boolean, val target: Expr, override val span: Span) : Expr()

    /** Every binary operator including `&&`, `||` and `??`. */
    class Binary(val op: String, val left: Expr, val right: Expr, val opSpan: Span, override val span: Span) : Expr()

    class Cond(val test: Expr, val then: Expr, val orElse: Expr, override val span: Span) : Expr()

    /** `=` and every compound assignment; [op] is the operator written. The target is a name, a member, an index or a pattern. */
    class Assign(val op: String, val target: Expr, val value: Expr, override val span: Span) : Expr()

    /** `[a, b] = [b, a]` or `({ x, y } = point)`: assignment to a destructuring pattern. */
    class AssignPattern(val pat: Pat, val value: Expr, override val span: Span) : Expr()

    class Comma(val parts: List<Expr>, override val span: Span) : Expr()

    class Call(val callee: Expr, val args: List<Expr>, val optional: Boolean, override val span: Span) : Expr()

    class Member(val obj: Expr, val name: String, val nameSpan: Span, val optional: Boolean, override val span: Span) : Expr()

    class Index(val obj: Expr, val index: Expr, val optional: Boolean, override val span: Span) : Expr()

    /** The whole of `a?.b.c(d)`: an optional step that finds `null` or `undefined` makes the whole chain `undefined`. */
    class OptChain(val inner: Expr, override val span: Span) : Expr()

    /** `expr as type`: checked a little, then erased. */
    class As(val inner: Expr, val type: TypeNode, override val span: Span) : Expr()

    /** `expr!`: erased; says "not null here". */
    class NonNull(val inner: Expr, override val span: Span) : Expr()

    /** `new Name(args)`: an Error, or a class of the program. */
    class New(val callee: Expr, val args: List<Expr>, override val span: Span) : Expr() {
        val name: String get() = (callee as? Ident)?.name ?: ""

        /** `new Promise<number>(...)`: the type arguments, read for the checker and erased. */
        var typeArgs: List<TypeNode> = emptyList()
    }

    /** `await operand`. [misplaced] is set when it is not inside an async function: the checker reports it. */
    class Await(val operand: Expr, override val span: Span) : Expr() {
        var misplaced = false
    }

    class ArrayLit(val elements: List<Expr>, override val span: Span) : Expr()

    class ObjectLit(val props: List<ObjProp>, override val span: Span) : Expr()

    /** `...x` in a call, an array literal or an object literal. */
    class Spread(val inner: Expr, override val span: Span) : Expr()

    class FuncExpr(val func: Func, override val span: Span) : Expr()

    class This(override val span: Span) : Expr()

    /** `super` before a `.` or a `(`. */
    class Super(override val span: Span) : Expr()
}

internal enum class VarKind(val word: String) { LET("let"), CONST("const"), VAR("var") }

internal class Declarator(val pat: Pat, val type: TypeNode?, val init: Expr?, val span: Span) {
    val name: String get() = (pat as? Pat.Name)?.name ?: ""
    val nameSpan: Span get() = pat.span
    var sym: Sym?
        get() = (pat as? Pat.Name)?.sym
        set(value) {
            (pat as? Pat.Name)?.sym = value
        }
}

internal sealed class Stmt {
    abstract val span: Span

    class VarDecl(val kind: VarKind, val decls: List<Declarator>, override val span: Span) : Stmt()
    class ExprStmt(val expr: Expr, override val span: Span) : Stmt()

    /** A pair of braces. [declared] are the `let`, `const`, function and class names it owns, in source order; set by the checker. */
    class Block(val stmts: List<Stmt>, override val span: Span, val closeBrace: Span) : Stmt() {
        var declared: List<Sym> = emptyList()
    }

    class If(val test: Expr, val then: Stmt, val orElse: Stmt?, override val span: Span) : Stmt()
    class While(val test: Expr, val body: Stmt, override val span: Span) : Stmt()
    class DoWhile(val body: Stmt, val test: Expr, override val span: Span) : Stmt()

    /** [init] is a declaration or an expression statement. [declared] are the `let` and `const` names of the header. */
    class For(val init: Stmt?, val test: Expr?, val update: List<Expr>, val body: Stmt, override val span: Span) : Stmt() {
        var declared: List<Sym> = emptyList()
    }

    /** `for (const x of xs)`. [of] is the iterable; [decl] is a name or a destructuring pattern. */
    class ForOf(val kind: VarKind, val decl: Declarator, val iterable: Expr, val body: Stmt, override val span: Span) : Stmt() {
        var declared: List<Sym> = emptyList()
    }

    class Case(val test: Expr?, val body: List<Stmt>, val span: Span)

    class Switch(val disc: Expr, val cases: List<Case>, override val span: Span, val closeBrace: Span) : Stmt() {
        var declared: List<Sym> = emptyList()
    }

    class Break(val label: String?, override val span: Span) : Stmt()
    class Continue(val label: String?, override val span: Span) : Stmt()
    class Labeled(val label: String, val body: Stmt, override val span: Span) : Stmt()
    class Throw(val value: Expr, override val span: Span) : Stmt()

    /**
     * `try { } catch (param) { } finally { }`. [param] is null for `catch { }` and for a try with no catch. [paramType] is `any` or
     * `unknown` when written. The checker sets [paramSym], and the names the handler's scope owns.
     */
    class Try(
        val block: Block,
        val param: Pat.Name?,
        val paramType: TypeNode?,
        val handler: Block?,
        val finalizer: Block?,
        override val span: Span,
    ) : Stmt() {
        var paramSym: Sym? = null
    }
    class Return(val value: Expr?, override val span: Span) : Stmt()
    class Empty(override val span: Span) : Stmt()

    class FuncDeclaration(val func: Func, override val span: Span) : Stmt()
    class ClassDeclaration(val decl: ClassDecl, override val span: Span) : Stmt()

    /** `interface Name<T> extends A, B { members }`. Checked, then erased. */
    class Interface(
        val name: String,
        val nameSpan: Span,
        val typeParams: List<String>,
        val extends: List<TypeNode>,
        val members: List<TypeMember>,
        override val span: Span,
    ) : Stmt()

    /** `type Name<T> = ...`. Checked, then erased. */
    class TypeAlias(val name: String, val nameSpan: Span, val typeParams: List<String>, val type: TypeNode, override val span: Span) : Stmt()
}

internal class Program(val stmts: List<Stmt>, val span: Span) {
    /** The names of the script's top level: its `var`s (hoisted from wherever they are written), `let`, `const`, functions and classes. */
    var declared: List<Sym> = emptyList()

    /** True when the program uses async functions, `await`, promises or timers: its steps then carry the state of the event loop. */
    var usesAsync = false
}
