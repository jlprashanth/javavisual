package com.javavisual.interp.ts.check

import com.javavisual.interp.ts.ast.Declarator
import com.javavisual.interp.ts.ast.Expr
import com.javavisual.interp.ts.ast.Program
import com.javavisual.interp.ts.ast.Stmt
import com.javavisual.interp.ts.ast.VarKind
import com.javavisual.interp.ts.feature.Features
import com.javavisual.interp.ts.lib.Builtins
import com.javavisual.interp.ts.lib.Member
import com.javavisual.interp.ts.lib.Sig
import com.javavisual.trace.Diagnostic
import com.javavisual.trace.Span

internal class Checked(val compile: List<Diagnostic>, val unsupported: List<Diagnostic>)

/**
 * Names the variables, works out types, and reports what the TypeScript compiler (strict mode) would refuse. It checks
 * lightly: where a type is a union, `any` or `unknown`, the compiler's flow analysis (narrowing by `typeof`, by assignment)
 * decides what is allowed, and the checker says nothing rather than guess. Everything it does report is what `tsc` reports,
 * with the same code on the same line.
 */
internal class Checker(private val program: Program) {
    private val diags = ArrayList<Diagnostic>()
    private val seen = HashSet<String>()
    private val unsupported = LinkedHashMap<String, Diagnostic>()
    private var quiet = 0
    private var nextSlot = 0

    private class Scope(val parent: Scope?) {
        val syms = LinkedHashMap<String, Sym>()
    }

    private val top = Scope(null)
    private var scope = top

    /** Which variables may still have no value at this point of the program (definite assignment); [dead] after a jump. */
    private class Flow(val un: Set<Sym> = emptySet(), val dead: Boolean = false) {
        fun without(sym: Sym) = if (dead || sym !in un) this else Flow(un - sym)
        fun with(sym: Sym) = if (dead) this else Flow(un + sym)

        companion object {
            val DEAD = Flow(emptySet(), true)
            fun merge(a: Flow, b: Flow): Flow = when {
                a.dead -> b
                b.dead -> a
                else -> Flow(a.un + b.un)
            }
        }
    }

    private var flow = Flow()

    private class Target(val label: String?, val isLoop: Boolean, val isSwitch: Boolean) {
        val breaks = ArrayList<Flow>()
        val continues = ArrayList<Flow>()
    }

    private val targets = ArrayList<Target>()

    fun check(): Checked {
        hoistTop()
        flow = Flow(top.syms.values.filter { it.kind == VarKind.VAR }.toSet())
        for (s in program.stmts) stmt(s)
        program.declared = top.syms.values.sortedWith(compareBy({ it.declSpan.startLine }, { it.declSpan.startCol }))
        program.slotCount = nextSlot
        val sorted = diags.sortedWith(compareBy({ it.span.startLine }, { it.span.startCol })).take(MAX_DIAGNOSTICS)
        return Checked(sorted, unsupported.values.take(MAX_UNSUPPORTED))
    }

    // ---- Reporting ----

    private fun report(d: Diagnostic) {
        if (quiet > 0) return
        if (seen.add("${d.code}:${d.span.startLine}:${d.span.startCol}")) diags.add(d)
    }

    private fun unsupported(feature: String, span: Span) {
        if (feature !in unsupported) unsupported[feature] = Messages.unsupported(feature, span)
    }

    // ---- Declarations and scopes ----

    private fun newSym(name: String, kind: VarKind, span: Span, d: Declarator?): Sym {
        val sym = Sym(name, kind, span, span.startLine * 100_000 + span.startCol, nextSlot++)
        sym.declarator = d
        return sym
    }

    /** `var` is function scoped: every one of them is the script's, wherever it is written. Top-level `let` and `const` go with them. */
    private fun hoistTop() {
        val vars = ArrayList<Pair<VarKind, Declarator>>()
        collectVars(program.stmts, vars)
        for ((kind, d) in vars) {
            val existing = top.syms[d.name]
            if (existing == null) {
                val sym = newSym(d.name, kind, d.nameSpan, d)
                top.syms[d.name] = sym
            }
        }
        declareLexical(program.stmts, top)
    }

    private fun collectVars(stmts: List<Stmt>, out: MutableList<Pair<VarKind, Declarator>>) {
        fun one(s: Stmt?) {
            when (s) {
                is Stmt.VarDecl -> if (s.kind == VarKind.VAR) s.decls.forEach { out.add(VarKind.VAR to it) }
                is Stmt.Block -> collectVars(s.stmts, out)
                is Stmt.If -> {
                    one(s.then)
                    one(s.orElse)
                }
                is Stmt.While -> one(s.body)
                is Stmt.DoWhile -> one(s.body)
                is Stmt.For -> {
                    one(s.init)
                    one(s.body)
                }
                is Stmt.ForOf -> {
                    if (s.kind == VarKind.VAR) out.add(VarKind.VAR to s.decl)
                    one(s.body)
                }
                is Stmt.Switch -> s.cases.forEach { collectVars(it.body, out) }
                is Stmt.Labeled -> one(s.body)
                else -> {}
            }
        }
        stmts.forEach { one(it) }
    }

    /** The `let` and `const` names written directly in [stmts] belong to [into]: they exist from the start of the block, unset. */
    private fun declareLexical(stmts: List<Stmt>, into: Scope): List<Sym> {
        val made = ArrayList<Sym>()
        for (s in stmts) {
            if (s !is Stmt.VarDecl || s.kind == VarKind.VAR) continue
            for (d in s.decls) {
                val existing = into.syms[d.name]
                if (existing != null) {
                    report(Messages.redeclared(d.name, d.nameSpan, existing.line))
                    d.sym = existing
                    continue
                }
                val sym = newSym(d.name, s.kind, d.nameSpan, d)
                into.syms[d.name] = sym
                d.sym = sym
                made.add(sym)
            }
        }
        return made
    }

    private fun lookup(name: String): Sym? {
        var s: Scope? = scope
        while (s != null) {
            s.syms[name]?.let { return it }
            s = s.parent
        }
        return null
    }

    private fun <T> inScope(block: (Scope) -> T): T {
        val saved = scope
        scope = Scope(saved)
        try {
            return block(scope)
        } finally {
            scope = saved
        }
    }

    // ---- Statements ----

    private fun stmt(s: Stmt) {
        when (s) {
            is Stmt.VarDecl -> varDecl(s)
            is Stmt.ExprStmt -> expr(s.expr)
            is Stmt.Block -> inScope { sc ->
                s.declared = declareLexical(s.stmts, sc)
                for (inner in s.stmts) stmt(inner)
            }
            is Stmt.If -> {
                condition(s.test)
                val after = flow
                stmt(s.then)
                val thenEnd = flow
                flow = after
                if (s.orElse != null) stmt(s.orElse)
                flow = Flow.merge(thenEnd, flow)
            }
            is Stmt.While -> loop(null, s) { target ->
                condition(s.test)
                val exit = flow
                stmt(s.body)
                finishLoop(target, exit, isTrue(s.test))
            }
            is Stmt.DoWhile -> loop(null, s) { target ->
                stmt(s.body)
                for (c in target.continues) flow = Flow.merge(flow, c)
                condition(s.test)
                finishLoop(target, flow, isTrue(s.test))
            }
            is Stmt.For -> loop(null, s) { target -> forLoop(s, target) }
            is Stmt.ForOf -> loop(null, s) { target -> forOf(s, target) }
            is Stmt.Switch -> switchStmt(s)
            is Stmt.Break -> jump(s.label, false, s.span)
            is Stmt.Continue -> jump(s.label, true, s.span)
            is Stmt.Labeled -> labeled(s)
            is Stmt.Throw -> {
                throwOperand(s.value)
                flow = Flow.DEAD
            }
            is Stmt.Empty -> {}
        }
    }

    private fun isTrue(e: Expr?): Boolean = e == null || (e is Expr.Bool && e.value) || (e is Expr.Paren && isTrue(e.inner))

    private fun condition(e: Expr) {
        expr(e)
        if (e is Expr.Str) report(if (e.value.isEmpty()) Messages.alwaysFalsy("This text", e.span) else Messages.alwaysTruthy("This text", e.span))
    }

    private fun loop(label: String?, s: Stmt, body: (Target) -> Unit) {
        val target = Target(label ?: pendingLabel, true, false)
        pendingLabel = null
        targets.add(target)
        try {
            body(target)
        } finally {
            targets.removeAt(targets.lastIndex)
        }
    }

    private var pendingLabel: String? = null

    /** After a loop's body: the program goes on from the places the loop can be left. */
    private fun finishLoop(target: Target, exit: Flow, alwaysTrue: Boolean) {
        var after = if (alwaysTrue) Flow.DEAD else exit
        for (b in target.breaks) after = Flow.merge(after, b)
        flow = after
    }

    private fun forLoop(s: Stmt.For, target: Target) {
        inScope { sc ->
            val init = s.init
            if (init is Stmt.VarDecl && init.kind != VarKind.VAR) s.declared = declareLexical(listOf(init), sc)
            if (init != null) stmt(init)
            if (s.test != null) condition(s.test)
            val exit = flow
            stmt(s.body)
            for (c in target.continues) flow = Flow.merge(flow, c)
            for (u in s.update) expr(u)
            finishLoop(target, exit, isTrue(s.test))
        }
    }

    private fun forOf(s: Stmt.ForOf, target: Target) {
        val iterable = expr(s.iterable)
        val element = when {
            iterable.isStringLike -> Ty.Str
            iterable == Ty.Any -> Ty.Any
            iterable.isLoose -> Ty.Any
            else -> {
                report(Messages.notIterable(iterable, s.iterable.span))
                Ty.Any
            }
        }
        inScope { sc ->
            val sym: Sym
            if (s.kind == VarKind.VAR) {
                sym = top.syms[s.decl.name]!!
            } else {
                sym = newSym(s.decl.name, s.kind, s.decl.nameSpan, s.decl)
                sc.syms[sym.name] = sym
                s.declared = listOf(sym)
            }
            s.decl.sym = sym
            sym.type = element
            sym.display = element.display()
            sym.opaque = element.isLoose
            sym.declared = true
            val entry = flow
            if (s.kind == VarKind.VAR) flow = flow.without(sym)
            stmt(s.body)
            finishLoop(target, entry, false)
        }
    }

    private fun switchStmt(s: Stmt.Switch) {
        val disc = expr(s.disc)
        val target = Target(pendingLabel, false, true)
        pendingLabel = null
        targets.add(target)
        inScope { sc ->
            s.declared = declareLexical(s.cases.flatMap { it.body }, sc)
            var hasDefault = false
            val start = flow
            var previousEnd: Flow = Flow.DEAD
            for (case in s.cases) {
                if (case.test == null) {
                    if (hasDefault) report(Messages.twoDefaults(case.span))
                    hasDefault = true
                } else {
                    flow = start
                    val t = expr(case.test)
                    if (!Ty.comparable(t, disc)) report(Messages.caseNotComparable(t, disc, case.test.span))
                }
                flow = Flow.merge(start, previousEnd)
                for (inner in case.body) stmt(inner)
                previousEnd = flow
            }
            var after = previousEnd
            if (!hasDefault) after = Flow.merge(after, start)
            for (b in target.breaks) after = Flow.merge(after, b)
            flow = after
        }
        targets.removeAt(targets.lastIndex)
    }

    private fun jump(label: String?, isContinue: Boolean, span: Span) {
        val target = when {
            label != null -> targets.lastOrNull { it.label == label && (!isContinue || it.isLoop) }
            isContinue -> targets.lastOrNull { it.isLoop }
            else -> targets.lastOrNull { it.isLoop || it.isSwitch }
        }
        if (target == null) {
            report(if (label != null) Messages.noLabel(label, isContinue, span) else Messages.breakOutside(isContinue, span))
        } else if (isContinue) {
            target.continues.add(flow)
        } else {
            target.breaks.add(flow)
        }
        flow = Flow.DEAD
    }

    private fun labeled(s: Stmt.Labeled) {
        if (targets.any { it.label == s.label }) report(Messages.duplicateLabel(s.label, s.span))
        when (s.body) {
            is Stmt.While, is Stmt.DoWhile, is Stmt.For, is Stmt.ForOf -> {
                pendingLabel = s.label
                stmt(s.body)
            }
            else -> {
                val target = Target(s.label, false, false)
                targets.add(target)
                stmt(s.body)
                targets.removeAt(targets.lastIndex)
                for (b in target.breaks) flow = Flow.merge(flow, b)
            }
        }
    }

    private fun throwOperand(e: Expr) {
        val inner = unwrap(e)
        if (inner is Expr.New && inner.name in Builtins.ERROR_NAMES) {
            for (a in inner.args) expr(a)
            val args = inner.args
            if (args.size > 1) unsupported(Features.NEW, inner.span)
            if (args.size == 1) {
                val t = args[0].ty ?: Ty.Any
                if (!t.isLoose && !Ty.assignable(t, Ty.Union(listOf(Ty.Str, Ty.Undef)))) report(Messages.badArgument(t, Ty.Str, args[0].span))
            }
            inner.ty = Ty.Err(inner.name)
            e.ty = inner.ty
            return
        }
        expr(e)
        unsupported(Features.THROW_OTHER, e.span)
    }

    private fun unwrap(e: Expr): Expr = if (e is Expr.Paren) unwrap(e.inner) else e

    // ---- Variable declarations ----

    private fun varDecl(s: Stmt.VarDecl) {
        for (d in s.decls) {
            val sym = d.sym ?: (if (s.kind == VarKind.VAR) top.syms[d.name] else null)
                ?: newSym(d.name, s.kind, d.nameSpan, d).also { scope.syms[d.name] = it }
            d.sym = sym
            val annotation = d.type?.let { Ty.of(it) }
            val init = d.init
            val initTy = if (init != null) expr(init) else null
            if (init == null && s.kind == VarKind.CONST) report(Messages.constNeedsValue(d.name, d.nameSpan))
            if (annotation != null && initTy != null && !initTy.isLoose && !Ty.assignable(initTy, annotation)) {
                report(Messages.notAssignable(initTy, annotation, d.nameSpan))
            }
            val type = declaredType(s.kind, annotation, initTy)
            sym.annotation = annotation
            sym.type = type
            sym.display = type.display()
            sym.opaque = type.isLoose
            sym.declared = true
            // The flow: a variable with a starting value has a value; one without may not.
            if (init != null) {
                flow = flow.without(sym)
            } else if (s.kind != VarKind.VAR && !type.allowsUndefined) {
                flow = flow.with(sym)
            }
        }
    }

    private fun declaredType(kind: VarKind, annotation: Ty?, init: Ty?): Ty = when {
        annotation != null -> annotation
        init == null -> Ty.Any
        kind == VarKind.CONST -> init
        init == Ty.Null || init == Ty.Undef -> Ty.Any
        else -> init.widen()
    }

    /** The type of a variable whose declaration the walk has not reached (a `var` used above its line). */
    private fun ensureType(sym: Sym): Ty {
        sym.type?.let { return it }
        sym.type = Ty.Any
        val d = sym.declarator
        if (d != null) {
            quiet++
            val saved = flow
            try {
                val annotation = d.type?.let { Ty.of(it) }
                val initTy = d.init?.let { expr(it) }
                val type = declaredType(sym.kind, annotation, initTy)
                sym.type = type
                sym.display = type.display()
                sym.opaque = type.isLoose
            } finally {
                flow = saved
                quiet--
            }
        }
        return sym.type!!
    }

    // ---- Expressions ----

    /** A built-in object such as `Math` may only be the left of a dot or a call: [allowNs] says this is such a place. */
    private fun expr(e: Expr, allowNs: Boolean = false): Ty {
        val t = exprInner(e, allowNs)
        if (t is Ty.Ns && !allowNs) {
            unsupported(Features.FUNCTIONS_AS_VALUES, e.span)
            e.ty = Ty.Any
            return Ty.Any
        }
        e.ty = t
        return t
    }

    private fun exprInner(e: Expr, allowNs: Boolean): Ty = when (e) {
        is Expr.Num -> Ty.NumLit(e.value)
        is Expr.Str -> Ty.StrLit(e.value)
        is Expr.Bool -> Ty.BoolLit(e.value)
        is Expr.Null -> Ty.Null
        is Expr.Template -> {
            e.exprs.forEach { expr(it) }
            if (e.exprs.isEmpty()) Ty.StrLit(e.quasis[0]) else Ty.Str
        }
        is Expr.Ident -> ident(e)
        is Expr.Paren -> expr(e.inner, allowNs)
        is Expr.Unary -> unary(e)
        is Expr.Update -> update(e)
        is Expr.Binary -> binary(e)
        is Expr.Cond -> {
            condition(e.test)
            val before = flow
            val a = expr(e.then)
            val afterThen = flow
            flow = before
            val b = expr(e.orElse)
            flow = Flow.merge(afterThen, flow)
            Ty.union(listOf(a, b))
        }
        is Expr.Assign -> assign(e)
        is Expr.Comma -> {
            var last: Ty = Ty.Undef
            for (p in e.parts) last = expr(p)
            last
        }
        is Expr.Call -> call(e)
        is Expr.Member -> member(e)
        is Expr.Index -> index(e)
        is Expr.As -> asExpr(e)
        is Expr.New -> {
            unsupported(if (e.name in Builtins.ERROR_NAMES) Features.NEW_ERROR_OUTSIDE_THROW else Features.NEW, e.span)
            e.args.forEach { expr(it) }
            Ty.Any
        }
    }

    private fun ident(e: Expr.Ident, forWrite: Boolean = false): Ty {
        val sym = lookup(e.name)
        if (sym != null) {
            e.sym = sym
            if (sym.kind != VarKind.VAR && !sym.declared) {
                report(Messages.usedBeforeDeclared(e.name, e.span, sym.line))
                return Ty.Any
            }
            val type = ensureType(sym)
            if (!forWrite && !flow.dead && sym in flow.un && !type.allowsUndefined) report(Messages.usedBeforeAssigned(e.name, e.span))
            return if (sym.opaque) Ty.Any else type
        }
        return when (e.name) {
            "undefined" -> Ty.Undef
            "NaN", "Infinity" -> Ty.Num
            "Math", "Number", "String", "Boolean", "console" -> Ty.Ns(e.name)
            in Builtins.GLOBAL_NAMES -> {
                unsupported(Features.FUNCTIONS_AS_VALUES, e.span)
                Ty.Any
            }
            else -> {
                val feature = Features.UNMODELLED_GLOBALS[e.name]
                if (feature != null) {
                    unsupported(feature, e.span)
                } else {
                    report(Messages.cannotFind(e.name, e.span, similarName(e.name)).let { d ->
                        if (similarName(e.name) != null) d.copy(code = "TS2552") else d
                    })
                }
                Ty.Any
            }
        }
    }

    private fun similarName(name: String): String? {
        val candidates = ArrayList<String>()
        var s: Scope? = scope
        while (s != null) {
            candidates.addAll(s.syms.keys)
            s = s.parent
        }
        candidates.addAll(Builtins.GLOBAL_NAMES)
        return Spelling.suggest(name, candidates)
    }

    private fun unary(e: Expr.Unary): Ty {
        val t = expr(e.operand)
        return when (e.op) {
            "!" -> Ty.Bool
            "typeof" -> Ty.TYPEOF
            "void" -> Ty.Undef
            "-" -> {
                nonNull(t, e.operand)
                if (t is Ty.NumLit) Ty.NumLit(-t.v) else Ty.Num
            }
            else -> {
                nonNull(t, e.operand)
                Ty.Num
            }
        }
    }

    /** Using `null` or `undefined` as an operand is TS18050 (for a variable, TS18048). */
    private fun nonNull(t: Ty, operand: Expr): Boolean {
        if (t != Ty.Null && t != Ty.Undef) return true
        val inner = unwrap(operand)
        report(
            if (inner is Expr.Ident && inner.sym != null) {
                Messages.possiblyUndefined(inner.name, t.describe(), operand.span)
            } else {
                Messages.cannotUse(t.describe(), operand.span)
            },
        )
        return false
    }

    private fun update(e: Expr.Update): Ty {
        val target = e.target as Expr.Ident
        val sym = lookup(target.name)
        if (sym == null) {
            ident(target)
            return Ty.Num
        }
        val t = ident(target)
        if (sym.isConst) report(Messages.constantAssigned(sym.name, target.span))
        if (!t.isLoose && !t.isNumberLike) report(Messages.updateOperand(target.span))
        target.ty = t
        return Ty.Num
    }

    private fun binary(e: Expr.Binary): Ty {
        val op = e.op
        if (op == "&&" || op == "||" || op == "??") {
            val a = expr(e.left)
            val before = flow
            val b = expr(e.right)
            flow = Flow.merge(before, flow)
            return when {
                a.isLoose || b.isLoose -> Ty.Any
                a == b -> a
                a.isBooleanLike && b.isBooleanLike -> Ty.Bool
                else -> Ty.Any
            }
        }
        val a = expr(e.left)
        val b = expr(e.right)
        return binaryResult(op, a, b, e.left, e.right, e.span)
    }

    /** The type `a op b` has, reporting what the compiler reports about the operands. */
    private fun binaryResult(op: String, a: Ty, b: Ty, left: Expr, right: Expr, span: Span): Ty {
        when (op) {
            "+" -> {
                if (a.isStringLike || b.isStringLike) return Ty.Str
                if (a == Ty.Any || b == Ty.Any) return Ty.Any
                if (a.isLoose || b.isLoose) return Ty.Any
                if (!nonNull(a, left) || !nonNull(b, right)) return Ty.Num
                if (a.isNumberLike && b.isNumberLike) return Ty.Num
                report(Messages.noOperator("+", a, b, span))
                return Ty.Any
            }
            "-", "*", "/", "%", "**", "<<", ">>", ">>>", "&", "|", "^" -> {
                if (!a.isLoose && !a.isNumberLike) {
                    if (nonNull(a, left)) report(Messages.arithmeticOperand(true, left.span))
                }
                if (!b.isLoose && !b.isNumberLike) {
                    if (nonNull(b, right)) report(Messages.arithmeticOperand(false, right.span))
                }
                return Ty.Num
            }
            "<", ">", "<=", ">=" -> {
                if (!a.isLoose && !b.isLoose && a != Ty.Any && b != Ty.Any) {
                    val ok = (a.isNumberLike && b.isNumberLike) || (a.isStringLike && b.isStringLike)
                    if (!ok) {
                        if (nonNull(a, left) && nonNull(b, right)) report(Messages.noOperator(op, a, b, span))
                    }
                }
                return Ty.Bool
            }
            "==", "!=", "===", "!==" -> {
                if (!Ty.comparable(a, b)) report(Messages.noOverlap(a, b, span))
                return Ty.Bool
            }
        }
        return Ty.Any
    }

    private fun assign(e: Expr.Assign): Ty {
        val target = e.target as Expr.Ident
        val sym = lookup(target.name)
        if (sym == null) {
            ident(target, forWrite = true)
            expr(e.value)
            return Ty.Any
        }
        target.sym = sym
        if (sym.kind != VarKind.VAR && !sym.declared) report(Messages.usedBeforeDeclared(sym.name, target.span, sym.line))
        if (sym.isConst) report(Messages.constantAssigned(sym.name, target.span))
        val declared = ensureType(sym)
        val op = e.op
        val resultTy: Ty
        when (op) {
            "=" -> {
                val v = expr(e.value)
                if (!v.isLoose && !Ty.assignable(v, declared)) report(Messages.notAssignable(v, declared, target.span))
                flow = flow.without(sym)
                resultTy = v
            }
            "&&=", "||=", "??=" -> {
                val current = ident(target)
                val before = flow
                val v = expr(e.value)
                flow = Flow.merge(before, flow)
                if (!v.isLoose && !Ty.assignable(v, declared)) report(Messages.notAssignable(v, declared, target.span))
                resultTy = if (current.isLoose || v.isLoose) Ty.Any else v
            }
            else -> {
                val current = ident(target)
                val v = expr(e.value)
                val result = binaryResult(op.dropLast(1), if (sym.opaque) Ty.Any else declared, v, target, e.value, e.span)
                if (!result.isLoose && !Ty.assignable(result, declared)) report(Messages.notAssignable(result, declared, target.span))
                flow = flow.without(sym)
                resultTy = result
                target.ty = current
            }
        }
        return resultTy
    }

    private fun asExpr(e: Expr.As): Ty {
        val from = expr(e.inner)
        val to = Ty.of(e.type)
        if (!from.isLoose && !to.isLoose) {
            val ok = Ty.comparable(from.widen(), to) || Ty.comparable(to, from.widen()) || Ty.comparable(from, to)
            if (!ok) report(Messages.badAssertion(from.widen(), to, e.span))
        }
        return to
    }

    // ---- Members and calls ----

    private fun member(e: Expr.Member): Ty {
        val receiver = expr(e.obj, allowNs = true)
        return when (val m = memberOf(receiver, e.obj, e.name, e.nameSpan)) {
            is Member.Const -> m.ty
            is Member.Fn -> {
                unsupported(Features.FUNCTIONS_AS_VALUES, e.span)
                Ty.Any
            }
            null -> Ty.Any
        }
    }

    /** Looks [name] up on a value of type [receiver]; reports the compiler's complaint when there is none. Null: nothing to use. */
    private fun memberOf(receiver: Ty, obj: Expr, name: String, nameSpan: Span): Member? {
        if (receiver.isLoose) return null
        if (receiver == Ty.Null || receiver == Ty.Undef) {
            nonNull(receiver, obj)
            return null
        }
        if (receiver is Ty.Err) {
            unsupported(Features.OBJECTS, nameSpan)
            return null
        }
        val found = if (receiver is Ty.Ns) Builtins.namespaceMember(receiver.name, name) else Builtins.primitiveMember(receiver, name)
        if (found != null) return found
        if (Builtins.isRealMember(receiver, name)) {
            val owner = if (receiver is Ty.Ns) receiver.name else Builtins.typeKey(receiver)!!.replaceFirstChar { it.uppercase() }
            unsupported(
                when {
                    receiver is Ty.Ns && receiver.name == "Math" && name == "random" -> Features.RANDOM
                    receiver is Ty.Ns && receiver.name == "console" && (name == "error" || name == "warn") -> Features.CONSOLE_ERR
                    else -> "$owner.$name"
                },
                nameSpan,
            )
            return null
        }
        report(Messages.noProperty(name, receiver.widen(), nameSpan, Spelling.suggest(name, Builtins.memberNames(receiver).toList())))
        return null
    }

    private fun call(e: Expr.Call): Ty {
        val callee = unwrap(e.callee)
        when (callee) {
            is Expr.Ident -> {
                val sym = lookup(callee.name)
                if (sym == null) {
                    val sig = Builtins.globalFunction(callee.name)
                    if (sig != null) return applySig(e, sig)
                    if (callee.name in Builtins.ERROR_NAMES) {
                        unsupported(Features.NEW, callee.span)
                        e.args.forEach { expr(it) }
                        return Ty.Any
                    }
                    val t = ident(callee)
                    e.args.forEach { expr(it) }
                    return notCallable(t, e)
                }
                val t = ident(callee)
                e.args.forEach { expr(it) }
                return notCallable(t, e)
            }
            is Expr.Member -> {
                val receiver = expr(callee.obj, allowNs = true)
                callee.ty = Ty.Any
                val m = memberOf(receiver, callee.obj, callee.name, callee.nameSpan)
                return when (m) {
                    is Member.Fn -> applySig(e, m.sig)
                    is Member.Const -> {
                        e.args.forEach { expr(it) }
                        report(Messages.notCallable(m.ty, e.span))
                        Ty.Any
                    }
                    null -> {
                        e.args.forEach { expr(it) }
                        Ty.Any
                    }
                }
            }
            else -> {
                val t = expr(callee)
                e.args.forEach { expr(it) }
                return notCallable(t, e)
            }
        }
    }

    private fun notCallable(t: Ty, e: Expr.Call): Ty {
        if (!t.isLoose && t != Ty.Null && t != Ty.Undef) report(Messages.notCallable(t.widen(), e.span))
        return Ty.Any
    }

    private fun applySig(e: Expr.Call, sig: Sig): Ty {
        val types = e.args.map { expr(it) }
        val max = sig.params.size
        if (types.size < sig.required) {
            report(Messages.argumentCount(countText(sig), types.size, e.span))
        } else if (sig.rest == null && types.size > max) {
            report(Messages.argumentCount(countText(sig), types.size, e.args[max].span))
        } else {
            for ((i, t) in types.withIndex()) {
                val param = if (i < max) sig.params[i] else sig.rest ?: continue
                if (!t.isLoose && !Ty.assignable(t, param)) report(Messages.badArgument(t.widen(), param, e.args[i].span))
            }
        }
        return sig.ret
    }

    private fun countText(sig: Sig): String = when {
        sig.rest != null -> "at least ${sig.required} argument${if (sig.required == 1) "" else "s"}"
        sig.required == sig.params.size -> "${sig.required} argument${if (sig.required == 1) "" else "s"}"
        else -> "${sig.required} to ${sig.params.size} arguments"
    }

    private fun index(e: Expr.Index): Ty {
        val receiver = expr(e.obj)
        val idx = expr(e.index)
        return when {
            receiver.isLoose -> Ty.Any
            receiver.isStringLike -> {
                if (!idx.isLoose && !idx.isNumberLike && !idx.isStringLike) report(Messages.cannotIndex(receiver.widen(), e.span))
                if (idx.isStringLike) Ty.Any else Ty.Str
            }
            receiver == Ty.Null || receiver == Ty.Undef -> {
                nonNull(receiver, e.obj)
                Ty.Any
            }
            else -> {
                report(Messages.cannotIndex(receiver.widen(), e.span))
                Ty.Any
            }
        }
    }

    private companion object {
        const val MAX_DIAGNOSTICS = 10
        const val MAX_UNSUPPORTED = 5
    }
}

/** tsc's "Did you mean" rule (`getSpellingSuggestion`): the nearest name, if it is near enough. */
internal object Spelling {
    fun suggest(name: String, candidates: List<String>): String? {
        val maxLengthDifference = maxOf(2, (name.length * 0.34).toInt())
        var best = (name.length * 0.4).toInt() + 1.0
        var found: String? = null
        for (candidate in candidates) {
            if (candidate == name || Math.abs(candidate.length - name.length) > maxLengthDifference) continue
            if (candidate.length < 3 && !candidate.equals(name, ignoreCase = true)) continue
            val d = distance(name, candidate, best - 0.1) ?: continue
            best = d
            found = candidate
        }
        return found
    }

    /** Levenshtein distance where changing only the case costs 0.1; null when it is above [max]. */
    private fun distance(a: String, b: String, max: Double): Double? {
        var prev = DoubleArray(b.length + 1) { it.toDouble() }
        for (i in 1..a.length) {
            val cur = DoubleArray(b.length + 1)
            cur[0] = i.toDouble()
            var rowMin = cur[0]
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0.0 else if (a[i - 1].lowercaseChar() == b[j - 1].lowercaseChar()) 0.1 else 1.0
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + cost)
                rowMin = minOf(rowMin, cur[j])
            }
            if (rowMin > max) return null
            prev = cur
        }
        return if (prev[b.length] <= max) prev[b.length] else null
    }
}
