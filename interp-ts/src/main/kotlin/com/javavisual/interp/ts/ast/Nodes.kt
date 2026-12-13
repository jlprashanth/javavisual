package com.javavisual.interp.ts.ast

import com.javavisual.interp.ts.check.Sym
import com.javavisual.interp.ts.check.Ty
import com.javavisual.trace.Span

/** A type written after a colon or `as`. Only the forms of `TS1` exist; the parser reports the others as unsupported. */
internal sealed class TypeNode {
    abstract val span: Span

    class Keyword(val name: String, override val span: Span) : TypeNode()
    class StrLit(val value: String, override val span: Span) : TypeNode()
    class NumLit(val value: Double, override val span: Span) : TypeNode()
    class BoolLit(val value: Boolean, override val span: Span) : TypeNode()
    class Union(val members: List<TypeNode>, override val span: Span) : TypeNode()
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

    /** `=` and every compound assignment; [op] is the operator written (`=`, `+=`, `&&=`, ...). */
    class Assign(val op: String, val target: Expr, val value: Expr, override val span: Span) : Expr()

    class Comma(val parts: List<Expr>, override val span: Span) : Expr()

    class Call(val callee: Expr, val args: List<Expr>, override val span: Span) : Expr()

    class Member(val obj: Expr, val name: String, val nameSpan: Span, override val span: Span) : Expr()

    class Index(val obj: Expr, val index: Expr, override val span: Span) : Expr()

    /** `expr as type`: checked a little, then erased. */
    class As(val inner: Expr, val type: TypeNode, override val span: Span) : Expr()

    /** `new Error("message")`, allowed only as the operand of `throw`. */
    class New(val name: String, val args: List<Expr>, override val span: Span) : Expr()
}

internal enum class VarKind(val word: String) { LET("let"), CONST("const"), VAR("var") }

internal class Declarator(val name: String, val nameSpan: Span, val type: TypeNode?, val init: Expr?, val span: Span) {
    var sym: Sym? = null
}

internal sealed class Stmt {
    abstract val span: Span

    class VarDecl(val kind: VarKind, val decls: List<Declarator>, override val span: Span) : Stmt()
    class ExprStmt(val expr: Expr, override val span: Span) : Stmt()

    /** A pair of braces. [declared] are the `let` and `const` names it owns, in source order; set by the checker. */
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
    class Empty(override val span: Span) : Stmt()
}

internal class Program(val stmts: List<Stmt>, val span: Span) {
    /** Every `var` of the script (hoisted from wherever it is written) and the top-level `let` and `const`, in source order. */
    var declared: List<Sym> = emptyList()

    /** How many variables the script has in all: the size of a frame's slot table. */
    var slotCount: Int = 0
}
