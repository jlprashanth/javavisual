package com.javavisual.interp.ts.ast

/** Visits every expression under a statement or expression, in source order. Nested functions are entered only when [intoFunctions]. */
internal object AstWalk {
    fun stmt(s: Stmt?, intoFunctions: Boolean = false, f: (Expr) -> Unit) {
        when (s) {
            null -> {}
            is Stmt.VarDecl -> s.decls.forEach { d ->
                pat(d.pat, intoFunctions, f)
                d.init?.let { expr(it, intoFunctions, f) }
            }
            is Stmt.ExprStmt -> expr(s.expr, intoFunctions, f)
            is Stmt.Block -> s.stmts.forEach { stmt(it, intoFunctions, f) }
            is Stmt.If -> {
                expr(s.test, intoFunctions, f)
                stmt(s.then, intoFunctions, f)
                stmt(s.orElse, intoFunctions, f)
            }
            is Stmt.While -> {
                expr(s.test, intoFunctions, f)
                stmt(s.body, intoFunctions, f)
            }
            is Stmt.DoWhile -> {
                stmt(s.body, intoFunctions, f)
                expr(s.test, intoFunctions, f)
            }
            is Stmt.For -> {
                stmt(s.init, intoFunctions, f)
                s.test?.let { expr(it, intoFunctions, f) }
                s.update.forEach { expr(it, intoFunctions, f) }
                stmt(s.body, intoFunctions, f)
            }
            is Stmt.ForOf -> {
                expr(s.iterable, intoFunctions, f)
                stmt(s.body, intoFunctions, f)
            }
            is Stmt.Switch -> {
                expr(s.disc, intoFunctions, f)
                s.cases.forEach { c ->
                    c.test?.let { expr(it, intoFunctions, f) }
                    c.body.forEach { stmt(it, intoFunctions, f) }
                }
            }
            is Stmt.Labeled -> stmt(s.body, intoFunctions, f)
            is Stmt.Throw -> expr(s.value, intoFunctions, f)
            is Stmt.Try -> {
                stmt(s.block, intoFunctions, f)
                stmt(s.handler, intoFunctions, f)
                stmt(s.finalizer, intoFunctions, f)
            }
            is Stmt.Return -> s.value?.let { expr(it, intoFunctions, f) }
            is Stmt.FuncDeclaration -> if (intoFunctions) func(s.func, f)
            is Stmt.ClassDeclaration -> if (intoFunctions) {
                s.decl.fields.forEach { it.init?.let { e -> expr(e, true, f) } }
                s.decl.ctor?.let { func(it, f) }
                s.decl.methods.forEach { func(it, f) }
            }
            else -> {}
        }
    }

    fun func(fn: Func, f: (Expr) -> Unit) {
        fn.params.forEach { p ->
            pat(p.pat, true, f)
            p.default?.let { expr(it, true, f) }
        }
        fn.body?.let { stmt(it, true, f) }
        fn.exprBody?.let { expr(it, true, f) }
    }

    fun pat(p: Pat, intoFunctions: Boolean, f: (Expr) -> Unit) {
        when (p) {
            is Pat.Name -> {}
            is Pat.Target -> expr(p.expr, intoFunctions, f)
            is Pat.ObjectPat -> {
                p.props.forEach { pp ->
                    pp.computed?.let { expr(it, intoFunctions, f) }
                    pat(pp.target, intoFunctions, f)
                    pp.default?.let { expr(it, intoFunctions, f) }
                }
                p.rest?.let { pat(it, intoFunctions, f) }
            }
            is Pat.ArrayPat -> {
                p.elements.forEach { el ->
                    if (el != null) {
                        pat(el.target, intoFunctions, f)
                        el.default?.let { expr(it, intoFunctions, f) }
                    }
                }
                p.rest?.let { pat(it, intoFunctions, f) }
            }
        }
    }

    fun expr(e: Expr, intoFunctions: Boolean = false, f: (Expr) -> Unit) {
        f(e)
        when (e) {
            is Expr.Paren -> expr(e.inner, intoFunctions, f)
            is Expr.Unary -> expr(e.operand, intoFunctions, f)
            is Expr.Update -> expr(e.target, intoFunctions, f)
            is Expr.Binary -> {
                expr(e.left, intoFunctions, f)
                expr(e.right, intoFunctions, f)
            }
            is Expr.Cond -> {
                expr(e.test, intoFunctions, f)
                expr(e.then, intoFunctions, f)
                expr(e.orElse, intoFunctions, f)
            }
            is Expr.Assign -> {
                expr(e.target, intoFunctions, f)
                expr(e.value, intoFunctions, f)
            }
            is Expr.AssignPattern -> {
                pat(e.pat, intoFunctions, f)
                expr(e.value, intoFunctions, f)
            }
            is Expr.Comma -> e.parts.forEach { expr(it, intoFunctions, f) }
            is Expr.Call -> {
                expr(e.callee, intoFunctions, f)
                e.args.forEach { expr(it, intoFunctions, f) }
            }
            is Expr.Member -> expr(e.obj, intoFunctions, f)
            is Expr.Index -> {
                expr(e.obj, intoFunctions, f)
                expr(e.index, intoFunctions, f)
            }
            is Expr.OptChain -> expr(e.inner, intoFunctions, f)
            is Expr.As -> expr(e.inner, intoFunctions, f)
            is Expr.NonNull -> expr(e.inner, intoFunctions, f)
            is Expr.Await -> expr(e.operand, intoFunctions, f)
            is Expr.New -> {
                expr(e.callee, intoFunctions, f)
                e.args.forEach { expr(it, intoFunctions, f) }
            }
            is Expr.Template -> e.exprs.forEach { expr(it, intoFunctions, f) }
            is Expr.ArrayLit -> e.elements.forEach { expr(it, intoFunctions, f) }
            is Expr.ObjectLit -> e.props.forEach { p ->
                p.computed?.let { expr(it, intoFunctions, f) }
                p.value?.let { expr(it, intoFunctions, f) }
            }
            is Expr.Spread -> expr(e.inner, intoFunctions, f)
            is Expr.FuncExpr -> if (intoFunctions) func(e.func, f)
            else -> {}
        }
    }
}
