package com.javavisual.interp.ts.check

import com.javavisual.interp.ts.ast.AstWalk
import com.javavisual.interp.ts.ast.ClassDecl
import com.javavisual.interp.ts.ast.Declarator
import com.javavisual.interp.ts.ast.Expr
import com.javavisual.interp.ts.ast.Func
import com.javavisual.interp.ts.ast.FuncKind
import com.javavisual.interp.ts.ast.ObjProp
import com.javavisual.interp.ts.ast.Param
import com.javavisual.interp.ts.ast.Pat
import com.javavisual.interp.ts.ast.Program
import com.javavisual.interp.ts.ast.Stmt
import com.javavisual.interp.ts.ast.TypeNode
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

    /** Where `var` names live: the script's top scope, or the body scope of the function being checked. */
    private var varScope = top

    /** The function being checked. */
    private class FuncCtx(val func: Func, val parent: FuncCtx?, val cls: ClassInfo?, val isStaticMember: Boolean) {
        val captures = LinkedHashSet<Sym>()
        val returns = ArrayList<Ty>()
        var sawReturnValue = false
        var declaredRet: Ty? = null
        var superCalled = false
        val isCtor: Boolean get() = func.kind == FuncKind.CONSTRUCTOR
    }

    private var fctx: FuncCtx? = null
    private val currentFunc: Func? get() = fctx?.func

    /** The class whose code is being checked: its private members are visible. */
    private var currentClass: ClassInfo? = null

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

    // ---- The names of types ----

    private sealed class TypeDef
    private class IfaceDef(val node: Stmt.Interface, val info: ObjInfo) : TypeDef() {
        var done = false
    }
    private class AliasDef(val node: Stmt.TypeAlias) : TypeDef() {
        var ty: Ty? = null
        var busy = false
    }
    private class ClassDef(val info: ClassInfo) : TypeDef() {
        var done = false
        var busy = false
    }

    private val types = HashMap<String, TypeDef>()
    private val classInfos = HashMap<ClassDecl, ClassInfo>()
    private val methodTypes = HashMap<Func, Ty.Fn>()

    /** The names of the type parameters in force (`T` of `function f<T>`). They stand for `any`. */
    private var typeParams: Set<String> = emptySet()

    fun check(): Checked {
        collectTypes(program.stmts)
        for (def in types.values.toList()) resolveDef(def)
        hoistTop()
        flow = Flow(top.syms.values.filter { it.kind == VarKind.VAR && !it.isFunction }.toSet())
        for (s in program.stmts) stmt(s)
        program.declared = top.syms.values.sortedWith(compareBy({ it.declSpan.startLine }, { it.declSpan.startCol }))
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

    // ---- Interfaces, aliases and classes by name ----

    /** Every interface, alias and class of the program is known by name before anything is checked (they are hoisted). */
    private fun collectTypes(stmts: List<Stmt>) {
        for (s in stmts) {
            when (s) {
                is Stmt.Interface -> {
                    val existing = types[s.name]
                    if (existing is IfaceDef) {
                        // Two interfaces of one name merge: their members add up.
                        mergedInterfaces.getOrPut(s.name) { ArrayList<Stmt.Interface>().also { it.add(existing.node) } }.add(s)
                    } else if (existing != null) {
                        report(Messages.redeclaredType(s.name, s.nameSpan))
                    } else {
                        types[s.name] = IfaceDef(s, ObjInfo(s.name))
                    }
                }
                is Stmt.TypeAlias -> if (types[s.name] != null) report(Messages.redeclaredType(s.name, s.nameSpan)) else types[s.name] = AliasDef(s)
                is Stmt.ClassDeclaration -> {
                    if (types[s.decl.name] != null) {
                        report(Messages.redeclaredType(s.decl.name, s.decl.nameSpan))
                    } else {
                        val info = ClassInfo(s.decl.name, s.decl)
                        info.instance.cls = info
                        classInfos[s.decl] = info
                        types[s.decl.name] = ClassDef(info)
                    }
                }
                is Stmt.Block -> collectTypes(s.stmts)
                is Stmt.If -> {
                    collectTypes(listOfNotNull(s.then, s.orElse))
                }
                is Stmt.While -> collectTypes(listOf(s.body))
                is Stmt.DoWhile -> collectTypes(listOf(s.body))
                is Stmt.For -> collectTypes(listOf(s.body))
                is Stmt.ForOf -> collectTypes(listOf(s.body))
                is Stmt.Labeled -> collectTypes(listOf(s.body))
                is Stmt.Try -> collectTypes(listOfNotNull(s.block, s.handler, s.finalizer))
                is Stmt.Switch -> s.cases.forEach { collectTypes(it.body) }
                is Stmt.FuncDeclaration -> s.func.body?.let { collectTypes(it.stmts) }
                else -> {}
            }
        }
    }

    private val mergedInterfaces = HashMap<String, ArrayList<Stmt.Interface>>()

    private fun resolveDef(def: TypeDef) {
        when (def) {
            is IfaceDef -> resolveInterface(def)
            is AliasDef -> aliasType(def)
            is ClassDef -> resolveClass(def)
        }
    }

    private fun resolveInterface(def: IfaceDef) {
        if (def.done) return
        def.done = true
        val nodes = mergedInterfaces[def.node.name] ?: listOf(def.node)
        val parents = ArrayList<ObjInfo>()
        for (node in nodes) {
            val saved = typeParams
            typeParams = typeParams + node.typeParams
            try {
                for (parent in node.extends) {
                    val ty = resolve(parent)
                    if (ty is Ty.Obj) parents.add(ty.info)
                }
                for (m in node.members) addMember(def.info, m)
            } finally {
                typeParams = saved
            }
        }
        def.info.parents = parents
    }

    private fun addMember(info: ObjInfo, m: com.javavisual.interp.ts.ast.TypeMember) {
        if (m.indexKey != null) {
            info.index = m.type?.let { resolve(it) } ?: Ty.Any
            return
        }
        val saved = typeParams
        typeParams = typeParams + m.typeParams
        try {
            val ty: Ty = if (m.params != null) fnTypeOf(m.params, m.type) else m.type?.let { resolve(it) } ?: Ty.Any
            info.props[m.name] = Prop(m.name, ty, m.optional, m.readonly, "public", null, m.params != null)
        } finally {
            typeParams = saved
        }
    }

    private fun fnTypeOf(params: List<Param>, ret: TypeNode?): Ty.Fn {
        val list = params.map { p ->
            val t = p.type?.let { resolve(it) } ?: Ty.Any
            FnParam(p.name.ifEmpty { "arg" }, if (p.rest) (t as? Ty.Arr ?: Ty.Arr(Ty.Any)) else t, p.optional || p.default != null, p.rest)
        }
        return Ty.Fn(list, ret?.let { resolve(it) } ?: Ty.Any)
    }

    private fun aliasType(def: AliasDef): Ty {
        def.ty?.let { return it }
        if (def.busy) return Ty.Any
        def.busy = true
        val saved = typeParams
        typeParams = typeParams + def.node.typeParams
        try {
            val node = def.node.type
            val ty = if (node is TypeNode.ObjectType) {
                // An object type gets its members' info registered first so a recursive alias finds it.
                val info = ObjInfo(def.node.name)
                def.ty = Ty.Obj(info)
                for (m in node.members) addMember(info, m)
                def.ty!!
            } else {
                resolve(node)
            }
            def.ty = ty
            return ty
        } finally {
            typeParams = saved
            def.busy = false
        }
    }

    // ---- Writing a type in the program ----

    private fun resolve(node: TypeNode): Ty = when (node) {
        is TypeNode.Keyword -> if (node.name == "object") Ty.Any else Ty.keyword(node.name)
        is TypeNode.StrLit -> Ty.StrLit(node.value)
        is TypeNode.NumLit -> Ty.NumLit(node.value)
        is TypeNode.BoolLit -> Ty.BoolLit(node.value)
        is TypeNode.Union -> Ty.union(node.members.map { resolve(it) })
        is TypeNode.ArrayOf -> Ty.Arr(resolve(node.element))
        is TypeNode.Tuple -> Ty.Tuple(node.elements.map { resolve(it) })
        is TypeNode.FuncType -> {
            val saved = typeParams
            typeParams = typeParams + node.typeParams
            try {
                fnTypeOf(node.params, node.ret)
            } finally {
                typeParams = saved
            }
        }
        is TypeNode.ObjectType -> {
            val info = ObjInfo(null)
            for (m in node.members) addMember(info, m)
            Ty.Obj(info)
        }
        is TypeNode.Named -> resolveNamed(node)
    }

    private fun resolveNamed(node: TypeNode.Named): Ty {
        val name = node.name
        if (name in typeParams) return Ty.Any
        when (val def = types[name]) {
            is IfaceDef -> {
                resolveInterface(def)
                return Ty.Obj(def.info)
            }
            is AliasDef -> return aliasType(def)
            is ClassDef -> return Ty.Obj(def.info.instance)
            null -> {}
        }
        return when (name) {
            "Array", "ReadonlyArray" -> if (node.args.size == 1) Ty.Arr(resolve(node.args[0])) else Ty.Arr(Ty.Any)
            "Record" -> {
                val info = ObjInfo(null)
                if (node.args.size == 2) {
                    val key = resolve(node.args[0])
                    val value = resolve(node.args[1])
                    if (key is Ty.Union && key.members.all { it is Ty.StrLit }) {
                        for (m in key.members) info.props[(m as Ty.StrLit).s] = Prop(m.s, value)
                    } else if (key is Ty.StrLit) {
                        info.props[key.s] = Prop(key.s, value)
                    } else {
                        info.index = value
                    }
                } else {
                    info.index = Ty.Any
                }
                Ty.Obj(info)
            }
            "Error", "TypeError", "RangeError", "ReferenceError", "SyntaxError", "EvalError", "URIError" -> Ty.Err(name)
            "Function", "Object", "String", "Number", "Boolean" -> Ty.Any
            "Partial", "Required", "Readonly", "Pick", "Omit", "Exclude", "Extract", "NonNullable", "ReturnType", "Parameters", "InstanceType",
            "ConstructorParameters", "Awaited", "Uppercase", "Lowercase", "Capitalize", "Uncapitalize", "ThisType",
            -> {
                unsupported(Features.UTILITY_TYPES, node.span)
                Ty.Any
            }
            "Promise", "PromiseLike" -> Ty.Prom(if (node.args.size == 1) resolve(node.args[0]) else Ty.Unknown)
            in Features.UNMODELLED_GLOBALS, "Map", "Set", "Date", "RegExp", "WeakMap", "WeakSet" -> {
                unsupported(Features.UNMODELLED_GLOBALS[name] ?: name, node.span)
                Ty.Any
            }
            else -> {
                report(Messages.typeNotFound(name, node.span))
                Ty.Any
            }
        }
    }

    // ---- Classes: members ----

    private fun resolveClass(def: ClassDef) {
        if (def.done || def.busy) return
        def.busy = true
        val info = def.info
        val decl = info.decl
        val saved = typeParams
        typeParams = typeParams + decl.typeParams
        try {
            val superName = decl.superName
            if (superName != null) {
                val parentDef = types[superName.name]
                if (parentDef is ClassDef) {
                    resolveClass(parentDef)
                    info.parent = parentDef.info
                    info.instance.parents = listOf(parentDef.info.instance)
                    info.statics.parents = listOf(parentDef.info.statics)
                    decl.parent = parentDef.info.decl
                } else if (parentDef == null && superName.name in Features.UNMODELLED_GLOBALS) {
                    unsupported(Features.EXTEND_BUILTIN, superName.span)
                } else if (superName.name in Builtins.ERROR_NAMES || parentDef == null) {
                    if (superName.name in Builtins.ERROR_NAMES) unsupported(Features.EXTEND_BUILTIN, superName.span)
                    else report(Messages.cannotFind(superName.name, superName.span, null))
                } else {
                    unsupported(Features.EXTEND_BUILTIN, superName.span)
                }
            }
            // Parameter properties come first, then the fields in the order written (the order a class makes its object).
            for (p in decl.paramProps) {
                val t = p.type?.let { resolve(it) } ?: Ty.Any
                info.instance.props[p.name] = Prop(p.name, if (p.optional) Ty.union(listOf(t, Ty.Undef)) else t, p.optional, p.readonly, p.access ?: "public", info)
            }
            for (f in decl.fields) {
                val t = f.type?.let { resolve(it) } ?: f.init?.let { simpleType(it) } ?: Ty.Any
                val target = if (f.isStatic) info.statics else info.instance
                target.props[f.name] = Prop(f.name, if (f.optional) Ty.union(listOf(t, Ty.Undef)) else t, f.optional, f.readonly, f.access, info)
            }
            for (m in decl.methods) {
                val saved2 = typeParams
                typeParams = typeParams + m.typeParams
                val fn = fnTypeOf(m.params, m.retType)
                typeParams = saved2
                methodTypes[m] = fn
                val target = if (m.isStatic) info.statics else info.instance
                target.props[m.name!!] = Prop(m.name, fn, false, false, decl.methodAccess[m] ?: "public", info, true)
            }
            val ctor = decl.ctor
            info.ctorParams = if (ctor != null) {
                fnTypeOf(ctor.params, null).params
            } else {
                info.parent?.ctorParams ?: emptyList()
            }
        } finally {
            typeParams = saved
            def.busy = false
            def.done = true
        }
    }

    /** The type of a starting value that is plain enough to read without checking it: numbers, text, booleans. */
    private fun simpleType(e: Expr): Ty? = when (e) {
        is Expr.Num -> Ty.Num
        is Expr.Str -> Ty.Str
        is Expr.Bool -> Ty.Bool
        is Expr.Template -> Ty.Str
        is Expr.Paren -> simpleType(e.inner)
        is Expr.Unary -> if (e.op == "-" || e.op == "+") simpleType(e.operand)?.takeIf { it == Ty.Num } else if (e.op == "!") Ty.Bool else null
        is Expr.ArrayLit -> if (e.elements.isEmpty()) Ty.Arr(Ty.Any) else null
        else -> null
    }

    // ---- Declarations and scopes ----

    private fun newSym(name: String, kind: VarKind, span: Span, d: Declarator?): Sym {
        val sym = Sym(name, kind, span, span.startLine * 100_000 + span.startCol, nextSlot++)
        sym.declarator = d
        sym.owner = currentFunc
        sym.moduleLevel = scope === top && currentFunc == null
        return sym
    }

    private fun boundNames(pat: Pat, out: MutableList<Pat.Name>) {
        when (pat) {
            is Pat.Name -> out.add(pat)
            is Pat.Target -> {}
            is Pat.ObjectPat -> {
                pat.props.forEach { boundNames(it.target, out) }
                pat.rest?.let { boundNames(it, out) }
            }
            is Pat.ArrayPat -> {
                pat.elements.forEach { if (it != null) boundNames(it.target, out) }
                pat.rest?.let { boundNames(it, out) }
            }
        }
    }

    /** `var` is function scoped: every one of them is the function's (or the script's), wherever it is written. */
    private fun hoistVars(stmts: List<Stmt>, into: Scope, reuseFrom: Scope? = null) {
        val vars = ArrayList<Pair<Declarator, Pat.Name>>()
        collectVars(stmts, vars)
        for ((d, name) in vars) {
            val existing = into.syms[name.name] ?: reuseFrom?.syms?.get(name.name)
            if (existing == null) {
                val sym = newSym(name.name, VarKind.VAR, name.span, d)
                into.syms[name.name] = sym
                name.sym = sym
            } else {
                name.sym = existing
            }
        }
    }

    private fun collectVars(stmts: List<Stmt>, out: MutableList<Pair<Declarator, Pat.Name>>) {
        fun decl(d: Declarator) {
            val names = ArrayList<Pat.Name>()
            boundNames(d.pat, names)
            names.forEach { out.add(d to it) }
        }
        fun one(s: Stmt?) {
            when (s) {
                is Stmt.VarDecl -> if (s.kind == VarKind.VAR) s.decls.forEach { decl(it) }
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
                    if (s.kind == VarKind.VAR) decl(s.decl)
                    one(s.body)
                }
                is Stmt.Switch -> s.cases.forEach { collectVars(it.body, out) }
                is Stmt.Labeled -> one(s.body)
                is Stmt.Try -> {
                    one(s.block)
                    one(s.handler)
                    one(s.finalizer)
                }
                else -> {}
            }
        }
        stmts.forEach { one(it) }
    }

    private fun hoistTop() {
        hoistVars(program.stmts, top)
        declareLexical(program.stmts, top)
        hoistSignatures(program.stmts)
    }

    /** The `let`, `const`, function and class names written directly in [stmts] belong to [into]: they exist from the start of the block. */
    private fun declareLexical(stmts: List<Stmt>, into: Scope): List<Sym> {
        val made = ArrayList<Sym>()
        fun declare(name: String, kind: VarKind, span: Span, d: Declarator?): Sym? {
            val existing = into.syms[name]
            if (existing != null) {
                report(Messages.redeclared(name, span, existing.line))
                return null
            }
            val sym = newSym(name, kind, span, d)
            into.syms[name] = sym
            made.add(sym)
            return sym
        }
        for (s in stmts) {
            when (s) {
                is Stmt.VarDecl -> if (s.kind != VarKind.VAR) {
                    for (d in s.decls) {
                        val names = ArrayList<Pat.Name>()
                        boundNames(d.pat, names)
                        for (n in names) {
                            val sym = declare(n.name, s.kind, n.span, d)
                            if (sym != null) n.sym = sym else n.sym = into.syms[n.name]
                        }
                    }
                }
                is Stmt.FuncDeclaration -> {
                    val f = s.func
                    val sym = declare(f.name!!, VarKind.VAR, f.nameSpan, null)
                    if (sym != null) {
                        sym.isFunction = true
                        f.sym = sym
                    } else {
                        f.sym = into.syms[f.name]
                    }
                }
                is Stmt.ClassDeclaration -> {
                    val c = s.decl
                    val sym = declare(c.name, VarKind.LET, c.nameSpan, null)
                    if (sym != null) {
                        sym.isClass = true
                        c.sym = sym
                    } else {
                        c.sym = into.syms[c.name]
                    }
                }
                else -> {}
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

    /** After the names of a scope are made: functions are usable from the first line; classes from their declaration. */
    private fun hoistSignatures(stmts: List<Stmt>) {
        for (s in stmts) {
            when (s) {
                is Stmt.FuncDeclaration -> {
                    val f = s.func
                    val sym = f.sym ?: continue
                    if (sym.type != null) continue
                    val saved = typeParams
                    typeParams = typeParams + f.typeParams
                    val fn = fnTypeOf(f.params, f.retType)
                    typeParams = saved
                    if (f.retType == null) fn.ret = Ty.Any
                    methodTypes[f] = fn
                    sym.type = fn
                    sym.display = "function"
                    sym.declared = true
                }
                is Stmt.ClassDeclaration -> {
                    val sym = s.decl.sym ?: continue
                    val info = classInfos[s.decl] ?: continue
                    sym.type = Ty.ClassRef(info)
                    sym.display = "class"
                }
                else -> {}
            }
        }
    }

    // ---- Statements ----

    private fun stmt(s: Stmt) {
        when (s) {
            is Stmt.VarDecl -> varDecl(s)
            is Stmt.ExprStmt -> expr(s.expr)
            is Stmt.Block -> inScope { sc ->
                s.declared = declareLexical(s.stmts, sc)
                hoistSignatures(s.stmts)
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
            is Stmt.Try -> tryStmt(s)
            is Stmt.Return -> returnStmt(s)
            is Stmt.Empty -> {}
            is Stmt.FuncDeclaration -> functionDeclaration(s.func)
            is Stmt.ClassDeclaration -> classDeclaration(s.decl)
            is Stmt.Interface, is Stmt.TypeAlias -> {}
        }
    }

    private fun isTrue(e: Expr?): Boolean = e == null || (e is Expr.Bool && e.value) || (e is Expr.Paren && isTrue(e.inner))

    private fun condition(e: Expr) {
        val t = expr(e)
        if (t is Ty.Prom && unwrap(e) is Expr.Call) report(Messages.promiseCondition(t.describe(), e.span))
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
            iterable is Ty.Arr -> iterable.elem
            iterable is Ty.Tuple -> Ty.union(iterable.elems)
            iterable.isLoose -> Ty.Any
            else -> {
                report(Messages.notIterable(iterable, s.iterable.span))
                Ty.Any
            }
        }
        inScope { sc ->
            val names = ArrayList<Pat.Name>()
            boundNames(s.decl.pat, names)
            if (s.kind == VarKind.VAR) {
                for (n in names) n.sym = varScope.syms[n.name]
            } else {
                val made = ArrayList<Sym>()
                for (n in names) {
                    val sym = newSym(n.name, s.kind, n.span, s.decl)
                    sc.syms[sym.name] = sym
                    n.sym = sym
                    made.add(sym)
                }
                s.declared = made
            }
            bindPattern(s.decl.pat, if (s.decl.pat is Pat.Name) element else element, s.kind, false)
            val entry = flow
            if (s.kind == VarKind.VAR) for (n in names) n.sym?.let { flow = flow.without(it) }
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
            val all = s.cases.flatMap { it.body }
            s.declared = declareLexical(all, sc)
            hoistSignatures(all)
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
        val t = expr(e)
        if (!(t is Ty.Err || t.isLoose)) unsupported(Features.THROW_OTHER, e.span)
    }

    /** `try`, `catch` and `finally`: the handler can start from anywhere in the block, the code after it from the end of either. */
    private fun tryStmt(s: Stmt.Try) {
        val before = flow
        stmt(s.block)
        var after = flow
        var entry = Flow.merge(before, after)
        if (s.handler != null) {
            flow = entry
            inScope { sc ->
                val param = s.param
                if (param != null) {
                    val sym = newSym(param.name, VarKind.LET, param.span, null)
                    sym.isParam = true
                    sym.declared = true
                    sc.syms[param.name] = sym
                    param.sym = sym
                    s.paramSym = sym
                    val written = s.paramType?.let { resolve(it) }
                    val ty = written ?: Ty.Unknown
                    sym.type = ty
                    sym.annotation = written
                    sym.display = ty.display()
                    sym.opaque = ty == Ty.Any || (ty == Ty.Unknown && narrowsInside(s.handler, param.name))
                    sym.catchUnknown = ty == Ty.Unknown && !sym.opaque
                }
                stmt(s.handler)
            }
            after = Flow.merge(after, flow)
            entry = Flow.merge(entry, flow)
        }
        if (s.finalizer != null) {
            val post = after
            flow = if (entry.dead) Flow() else entry
            stmt(s.finalizer)
            flow = if (post.dead || flow.dead) Flow.DEAD else Flow(post.un.intersect(flow.un))
        } else {
            flow = after
        }
    }

    /**
     * Does the handler do anything that could narrow the unknown catch variable ([name]): a `typeof`, a comparison, a test? Then
     * the checker leaves the variable alone (`tsc` follows the narrowing, the checker does not). Only plain uses
     * (`e.message`, `String(e)`, a template, a cast) are known not to narrow.
     */
    private fun narrowsInside(handler: Stmt.Block, name: String): Boolean {
        val safe = java.util.IdentityHashMap<Expr.Ident, Boolean>()
        val all = ArrayList<Expr.Ident>()
        var assigned = false
        AstWalk.stmt(handler, true) { e ->
            when (e) {
                is Expr.Ident -> if (e.name == name) all.add(e)
                is Expr.Member -> (unwrap(e.obj) as? Expr.Ident)?.let { safe[it] = true }
                is Expr.Call -> e.args.forEach { a -> (unwrap(a) as? Expr.Ident)?.let { safe[it] = true } }
                is Expr.Template -> e.exprs.forEach { a -> (unwrap(a) as? Expr.Ident)?.let { safe[it] = true } }
                is Expr.As -> (unwrap(e.inner) as? Expr.Ident)?.let { safe[it] = true }
                is Expr.Assign -> if ((unwrap(e.target) as? Expr.Ident)?.name == name) assigned = true
                else -> {}
            }
        }
        return assigned || all.any { it !in safe }
    }

    private fun unwrap(e: Expr): Expr = if (e is Expr.Paren) unwrap(e.inner) else e

    private val PROMISE_STATICS = setOf("resolve", "reject", "all", "allSettled", "race")

    private fun returnStmt(s: Stmt.Return) {
        val ctx = fctx
        if (ctx == null) {
            s.value?.let { expr(it) }
            flow = Flow.DEAD
            return
        }
        val expected = ctx.declaredRet
        val value = s.value
        if (value != null) {
            ctx.sawReturnValue = true
            val t = expr(value, expected)
            if (expected != null && (expected != Ty.Void || ctx.func.retType != null)) {
                checkAssignable(value, if (ctx.func.isAsync) Builtins.awaited(t) else t, expected, value.span, Ctx.RETURN)
            }
            ctx.returns.add(t)
        } else {
            ctx.returns.add(Ty.Undef)
        }
        flow = Flow.DEAD
    }

    // ---- Variable declarations ----

    private fun varDecl(s: Stmt.VarDecl) {
        for (d in s.decls) {
            val pat = d.pat
            val annotation = d.type?.let { resolve(it) }
            val init = d.init
            if (pat is Pat.Name) {
                val sym = pat.sym ?: (if (s.kind == VarKind.VAR) varScope.syms[pat.name] else null)
                    ?: newSym(pat.name, s.kind, pat.span, d).also { scope.syms[pat.name] = it }
                pat.sym = sym
                val initTy = if (init != null) expr(init, annotation ?: Ty.NoCtx) else null
                if (init == null && s.kind == VarKind.CONST) report(Messages.constNeedsValue(pat.name, pat.span))
                if (annotation != null && initTy != null && init != null) checkAssignable(init, initTy, annotation, pat.span, Ctx.INIT)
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
            } else {
                val initTy = if (init != null) expr(init, annotation) else Ty.Any
                if (annotation != null && init != null) checkAssignable(init, initTy, annotation, pat.span, Ctx.INIT)
                bindPattern(pat, annotation ?: initTy.widen(), s.kind, true)
            }
        }
    }

    /** Gives the names of a binding pattern their types, from the type of the value taken apart. */
    private fun bindPattern(pat: Pat, type: Ty, kind: VarKind?, isDeclaration: Boolean) {
        when (pat) {
            is Pat.Name -> {
                val sym = pat.sym ?: return
                val t = if (kind == VarKind.CONST) type else type.widen()
                sym.type = t
                sym.display = t.display()
                sym.opaque = t.isLoose
                sym.declared = true
                flow = flow.without(sym)
            }
            is Pat.Target -> {}
            is Pat.ObjectPat -> {
                val used = ArrayList<String>()
                for (p in pat.props) {
                    val key = p.key
                    used.add(key)
                    p.computed?.let { expr(it) }
                    var t = propTypeForPattern(type, key, p.keySpan)
                    p.default?.let { d ->
                        val dt = expr(d, t)
                        t = Ty.union(listOf(removeUndefined(t), dt.widen()))
                    }
                    bindPattern(p.target, t, kind, isDeclaration)
                }
                pat.rest?.let { r ->
                    val info = ObjInfo(null)
                    if (type is Ty.Obj) for ((n, pr) in type.info.allProps()) if (n !in used) info.props[n] = pr
                    bindPattern(r, if (type is Ty.Obj) Ty.Obj(info) else Ty.Any, kind, isDeclaration)
                }
            }
            is Pat.ArrayPat -> {
                if (type == Ty.Num || type == Ty.Bool || type is Ty.NumLit || type is Ty.BoolLit || type is Ty.Obj) report(Messages.notIterable(type, pat.span))
                for ((i, el) in pat.elements.withIndex()) {
                    if (el == null) continue
                    var t = when {
                        type is Ty.Arr -> type.elem
                        type is Ty.Tuple -> type.elems.getOrNull(i) ?: Ty.Any
                        type.isStringLike -> Ty.Str
                        else -> Ty.Any
                    }
                    el.default?.let { d ->
                        val dt = expr(d, t)
                        t = Ty.union(listOf(removeUndefined(t), dt.widen()))
                    }
                    bindPattern(el.target, t, kind, isDeclaration)
                }
                pat.rest?.let { r ->
                    bindPattern(r, if (type is Ty.Arr) type else if (type is Ty.Tuple) Ty.Arr(Ty.union(type.elems)) else Ty.Arr(Ty.Any), kind, isDeclaration)
                }
            }
        }
    }

    private fun removeUndefined(t: Ty): Ty = when (t) {
        is Ty.Union -> Ty.union(t.members.filter { it != Ty.Undef })
        Ty.Undef -> Ty.Never
        else -> t
    }

    private fun propTypeForPattern(type: Ty, key: String, span: Span): Ty {
        if (type is Ty.Obj) {
            val p = type.info.find(key)
            if (p != null) return if (p.optional) Ty.union(listOf(p.ty, Ty.Undef)) else p.ty
            val idx = type.info.index
            if (idx != null) return idx
            report(Messages.noProperty(key, type, span, Spelling.suggest(key, type.info.allProps().keys.toList())))
        }
        return Ty.Any
    }

    private fun declaredType(kind: VarKind, annotation: Ty?, init: Ty?): Ty = when {
        annotation != null -> annotation
        init == null -> Ty.Any
        init == Ty.NoCtx -> Ty.Any
        kind == VarKind.CONST -> init.widenObjects()
        init == Ty.Null || init == Ty.Undef -> Ty.Any
        else -> init.widen()
    }

    /** The type of a variable whose declaration the walk has not reached (a `var` used above its line). */
    private fun ensureType(sym: Sym): Ty {
        sym.type?.let { return it }
        sym.type = Ty.Any
        val d = sym.declarator
        if (d != null && d.pat is Pat.Name && d.init != null && isPlain(d.init)) {
            quiet++
            val saved = flow
            try {
                val annotation = d.type?.let { resolve(it) }
                val initTy = d.init.let { expr(it) }
                val type = declaredType(sym.kind, annotation, initTy)
                sym.type = type
                sym.display = type.display()
                sym.opaque = type.isLoose
            } finally {
                flow = saved
                quiet--
            }
        } else if (d?.type != null) {
            val t = resolve(d.type)
            sym.type = t
            sym.display = t.display()
            sym.opaque = t.isLoose
        }
        return sym.type!!
    }

    /** An initializer with no function, class or object in it: safe to check a second time. */
    private fun isPlain(e: Expr): Boolean {
        var plain = true
        AstWalk.expr(e, true) { if (it is Expr.FuncExpr || it is Expr.ObjectLit || it is Expr.ArrayLit || it is Expr.New) plain = false }
        return plain
    }

    // ---- Functions ----

    private enum class Ctx { INIT, ASSIGN, RETURN, ARG, PROP }

    private fun functionDeclaration(f: Func) {
        val fn = methodTypes[f] ?: Ty.Fn(emptyList(), Ty.Any)
        checkFunction(f, fn, null, reportImplicitAny = true, cls = null, isStatic = false)
    }

    /** Gives a function expression the name JavaScript gives it: the variable or property it is assigned to. */
    private fun nameFunction(e: Expr, name: String) {
        val inner = unwrap(e)
        if (inner is Expr.FuncExpr && inner.func.name == null && inner.func.inferredName == null) inner.func.inferredName = name
    }

    /**
     * Checks a function's parameters and body in a scope of its own and gives back its type. [declared] is the type its signature
     * has already (declarations and methods); [expected] is the type the place it appears in asks for (it gives untyped
     * parameters their types).
     */
    private fun checkFunction(
        func: Func,
        declared: Ty.Fn?,
        expected: Ty.Fn?,
        reportImplicitAny: Boolean,
        cls: ClassInfo?,
        isStatic: Boolean,
    ): Ty.Fn {
        val savedScope = scope
        val savedVarScope = varScope
        val savedCtx = fctx
        val savedFlow = flow
        val savedTargets = ArrayList(targets)
        val savedClass = currentClass
        val savedTypeParams = typeParams
        val savedLabel = pendingLabel
        val outer = fctx
        val thisClass = if (func.kind == FuncKind.ARROW) outer?.cls else cls
        val staticMember = if (func.kind == FuncKind.ARROW) outer?.isStaticMember ?: false else isStatic
        val ctx = FuncCtx(func, outer, thisClass, staticMember)
        if (cls != null) currentClass = cls
        typeParams = typeParams + func.typeParams
        fctx = ctx
        targets.clear()
        pendingLabel = null
        try {
            val paramScope = Scope(scope)
            scope = paramScope
            flow = Flow()
            val paramTypes = ArrayList<FnParam>()
            val allSyms = ArrayList<Sym>()
            var declaredRet = func.retType?.let { resolve(it) }
            if (func.isAsync) program.usesAsync = true
            if (func.isAsync && declaredRet != null) {
                // The written type is the promise; the `return`s are checked against what it holds.
                declaredRet = when {
                    declaredRet is Ty.Prom -> declaredRet.elem
                    declaredRet == Ty.Any -> Ty.Any
                    else -> {
                        report(Messages.asyncReturnType(func.retType!!.span))
                        null
                    }
                }
            }
            ctx.declaredRet = declaredRet
            for ((i, p) in func.params.withIndex()) {
                val given = expected?.params?.getOrNull(i)
                var type: Ty = when {
                    p.type != null -> resolve(p.type)
                    p.default != null -> Ty.Any
                    given != null && !given.rest -> given.ty
                    declared != null && declared.params.getOrNull(i) != null && func.kind != FuncKind.ARROW && func.kind != FuncKind.EXPRESSION -> declared.params[i].ty
                    else -> Ty.Any
                }
                val names = ArrayList<Pat.Name>()
                boundNames(p.pat, names)
                for (n in names) {
                    val sym = newSym(n.name, VarKind.LET, n.span, null)
                    sym.isParam = true
                    sym.declared = true
                    if (paramScope.syms[n.name] != null) report(Messages.redeclared(n.name, n.span, paramScope.syms[n.name]!!.line))
                    paramScope.syms[n.name] = sym
                    n.sym = sym
                    allSyms.add(sym)
                }
                if (p.default != null) {
                    val dt = expr(p.default, if (p.type != null) type else Ty.NoCtx)
                    if (p.type != null) checkAssignable(p.default, dt, type, p.default.span, Ctx.INIT)
                    else type = given?.ty ?: dt.widen()
                }
                if (p.type == null && p.default == null && (given == null || given.rest) && reportImplicitAny && p.pat is Pat.Name && !p.rest) {
                    report(Messages.implicitAny(p.name, p.pat.span))
                }
                if (p.rest) type = (type as? Ty.Arr) ?: Ty.Arr(Ty.Any)
                val symType = if (p.optional && p.default == null) Ty.union(listOf(type, Ty.Undef)) else type
                bindPattern(p.pat, symType, VarKind.LET, true)
                for (n in names) n.sym?.let { it.annotation = if (p.type != null) symType else null }
                if (p.isProperty && func.kind != FuncKind.CONSTRUCTOR) report(Messages.unexpectedModifier(p.span))
                paramTypes.add(FnParam(p.name.ifEmpty { "arg$i" }, type, p.optional || p.default != null, p.rest))
            }
            func.paramSyms = allSyms
            // The body.
            val bodyScope = Scope(paramScope)
            scope = bodyScope
            varScope = bodyScope
            val body = func.body
            var endReachable = false
            if (body != null) {
                hoistVars(body.stmts, bodyScope, paramScope)
                declareLexical(body.stmts, bodyScope)
                hoistSignatures(body.stmts)
                func.bodyDeclared = bodyScope.syms.values.filter { it.owner === func && !it.isParam }
                    .sortedWith(compareBy({ it.declSpan.startLine }, { it.declSpan.startCol }))
                flow = Flow(bodyScope.syms.values.filter { it.kind == VarKind.VAR && !it.isFunction && !it.isParam }.toSet())
                for (s in body.stmts) stmt(s)
                endReachable = !flow.dead
            } else {
                val e = func.exprBody!!
                val t = expr(e, declaredRet ?: expected?.ret?.takeIf { it != Ty.Any })
                if (declaredRet != null && declaredRet != Ty.Void) checkAssignable(e, if (func.isAsync) Builtins.awaited(t) else t, declaredRet, e.span, Ctx.RETURN)
                ctx.returns.add(t)
                ctx.sawReturnValue = true
            }
            // The type it returns.
            val retTy: Ty = when {
                declaredRet != null -> declaredRet
                else -> {
                    val values = ctx.returns.filter { it != Ty.Undef || ctx.sawReturnValue }
                    when {
                        ctx.returns.isEmpty() -> if (body != null) Ty.Void else Ty.Any
                        !ctx.sawReturnValue -> Ty.Void
                        else -> {
                            val widened = values.map { it.widen() }.toMutableList()
                            if (endReachable) widened.add(Ty.Undef)
                            Ty.union(widened)
                        }
                    }
                }
            }
            if (declaredRet != null && body != null && func.kind != FuncKind.CONSTRUCTOR) {
                val needsValue = !declaredRet.allowsUndefined && declaredRet != Ty.Never
                if (needsValue) {
                    if (!ctx.sawReturnValue && endReachable) report(Messages.mustReturn(func.retType!!.span))
                    else if (endReachable && !hasSwitch(body)) report(Messages.lacksReturn(func.retType!!.span))
                }
            }
            val callRet = if (func.isAsync) Ty.Prom(Builtins.awaited(retTy)) else retTy
            func.returnTy = retTy
            func.captures = ctx.captures.toList()
            val fn = declared?.also { it.ret = callRet.takeIf { _ -> func.retType == null } ?: it.ret } ?: Ty.Fn(paramTypes, callRet)
            if (declared != null && func.retType == null) declared.ret = callRet
            if (func.kind == FuncKind.CONSTRUCTOR && cls != null && cls.parent != null && !ctx.superCalled) {
                report(Messages.superMissing(func.nameSpan))
            }
            return fn
        } finally {
            scope = savedScope
            varScope = savedVarScope
            fctx = savedCtx
            flow = savedFlow
            targets.clear()
            targets.addAll(savedTargets)
            currentClass = savedClass
            typeParams = savedTypeParams
            pendingLabel = savedLabel
        }
    }

    private fun hasSwitch(body: Stmt.Block): Boolean {
        var found = false
        fun visit(s: Stmt?) {
            when (s) {
                is Stmt.Switch -> found = true
                is Stmt.Block -> s.stmts.forEach { visit(it) }
                is Stmt.If -> {
                    visit(s.then)
                    visit(s.orElse)
                }
                is Stmt.While -> visit(s.body)
                is Stmt.DoWhile -> visit(s.body)
                is Stmt.For -> visit(s.body)
                is Stmt.ForOf -> visit(s.body)
                is Stmt.Labeled -> visit(s.body)
                else -> {}
            }
        }
        visit(body)
        return found
    }

    // ---- Classes ----

    private fun classDeclaration(decl: ClassDecl) {
        val info = classInfos[decl] ?: return
        val sym = decl.sym
        sym?.declared = true
        val def = types[decl.name] as? ClassDef
        if (def != null) resolveClass(def)
        val savedClass = currentClass
        currentClass = info
        try {
            decl.superName?.let { sn -> if (lookup(sn.name) != null && types[sn.name] is ClassDef) ident(sn) }
            // implements
            for (node in decl.implements) {
                val t = resolve(node)
                if (t is Ty.Obj) {
                    var bad = false
                    for ((name, want) in t.info.allProps()) {
                        val have = info.instance.find(name)
                        if (have == null) {
                            if (!want.optional) bad = true
                        } else if (!Ty.assignable(have.ty, want.ty) && !(have.ty is Ty.Fn && want.ty is Ty.Fn)) {
                            bad = true
                        }
                    }
                    if (bad) report(Messages.badImplements(decl.name, t.info.name ?: "the interface", decl.nameSpan))
                }
            }
            // Fields that never get a value.
            val ctorBody = decl.ctor?.body
            for (f in decl.fields) {
                if (f.isStatic || f.init != null || f.optional || f.definite) continue
                val t = f.type?.let { resolve(it) } ?: Ty.Any
                if (t.allowsUndefined || t == Ty.Any) continue
                if (ctorBody != null && assignsThisField(ctorBody, f.name)) continue
                if (decl.paramProps.any { it.name == f.name }) continue
                report(Messages.notInitialized(f.name, f.nameSpan))
            }
            // Field initializers run in a context of their own: `this` is the new object, there is no frame.
            val initFunc = Func(FuncKind.METHOD, "<init>", decl.nameSpan, emptyList(), emptyList(), null, null, null, decl.span)
            for (isStaticPass in listOf(false, true)) {
                val savedCtx = fctx
                val savedFlow = flow
                fctx = FuncCtx(initFunc, savedCtx, info, isStaticPass)
                try {
                    for (f in decl.fields) {
                        if (f.isStatic != isStaticPass) continue
                        val init = f.init ?: continue
                        val want = (if (isStaticPass) info.statics else info.instance).props[f.name]?.ty
                        val t = expr(init, want)
                        nameFunction(init, f.name)
                        if (f.type != null && want != null) checkAssignable(init, t, want, f.nameSpan, Ctx.INIT)
                    }
                } finally {
                    fctx = savedCtx
                    flow = savedFlow
                }
            }
            decl.ctor?.let { c ->
                checkFunction(c, Ty.Fn(info.ctorParams, Ty.Void), null, reportImplicitAny = true, cls = info, isStatic = false)
            }
            if (decl.ctor == null && decl.superName != null) {
                // A derived class with no constructor passes everything to its parent.
            }
            for (m in decl.methods) {
                val fn = methodTypes[m] ?: continue
                checkFunction(m, fn, null, reportImplicitAny = true, cls = info, isStatic = m.isStatic)
            }
        } finally {
            currentClass = savedClass
        }
    }

    private fun assignsThisField(body: Stmt.Block, name: String): Boolean {
        var found = false
        AstWalk.stmt(body, true) { e ->
            if (e is Expr.Assign) {
                val t = unwrap(e.target)
                if (t is Expr.Member && t.obj is Expr.This && t.name == name) found = true
            }
            if (e is Expr.AssignPattern) found = true
        }
        return found
    }

    // ---- Expressions ----

    /**
     * The type of [e]. [expected] is the type the place asks for (it gives untyped parameters of functions and the members of
     * literals their types); [Ty.NoCtx] says there is no place to ask. A built-in object such as `Math` may only be the left
     * of a dot or a call: [allowNs] says this is such a place.
     */
    private fun expr(e: Expr, expected: Ty? = null, allowNs: Boolean = false): Ty {
        val t = exprInner(e, expected, allowNs)
        if (t is Ty.Ns && !allowNs) {
            unsupported(Features.FUNCTIONS_AS_VALUES, e.span)
            e.ty = Ty.Any
            return Ty.Any
        }
        e.ty = t
        return t
    }

    private fun exprInner(e: Expr, expected: Ty?, allowNs: Boolean): Ty = when (e) {
        is Expr.Num -> Ty.NumLit(e.value)
        is Expr.Str -> Ty.StrLit(e.value)
        is Expr.Bool -> Ty.BoolLit(e.value)
        is Expr.Null -> Ty.Null
        is Expr.Template -> {
            e.exprs.forEach { expr(it) }
            if (e.exprs.isEmpty()) Ty.StrLit(e.quasis[0]) else Ty.Str
        }
        is Expr.Ident -> ident(e)
        is Expr.Paren -> expr(e.inner, expected, allowNs)
        is Expr.Unary -> unary(e)
        is Expr.Update -> update(e)
        is Expr.Binary -> binary(e)
        is Expr.Cond -> {
            condition(e.test)
            val before = flow
            val a = expr(e.then, expected)
            val afterThen = flow
            flow = before
            val b = expr(e.orElse, expected)
            flow = Flow.merge(afterThen, flow)
            Ty.union(listOf(a, b))
        }
        is Expr.Assign -> assign(e)
        is Expr.AssignPattern -> assignPattern(e)
        is Expr.Comma -> {
            var last: Ty = Ty.Undef
            for (p in e.parts) last = expr(p)
            last
        }
        is Expr.Call -> call(e, expected)
        is Expr.Member -> member(e)
        is Expr.Index -> index(e)
        is Expr.OptChain -> expr(e.inner)
        is Expr.As -> asExpr(e)
        is Expr.NonNull -> {
            val t = expr(e.inner)
            removeNullish(t)
        }
        is Expr.New -> newExpr(e, expected)
        is Expr.Await -> awaitExpr(e)
        is Expr.ArrayLit -> arrayLit(e, expected)
        is Expr.ObjectLit -> objectLit(e, expected)
        is Expr.Spread -> {
            expr(e.inner)
            Ty.Any
        }
        is Expr.FuncExpr -> funcExpr(e, expected)
        is Expr.This -> thisExpr(e)
        is Expr.Super -> Ty.Any
    }

    private fun awaitExpr(e: Expr.Await): Ty {
        program.usesAsync = true
        if (e.misplaced) report(Messages.awaitMisplaced(fctx == null, e.span))
        return Builtins.awaited(expr(e.operand))
    }

    private fun removeNullish(t: Ty): Ty = when (t) {
        is Ty.Union -> Ty.union(t.members.filter { it != Ty.Null && it != Ty.Undef })
        Ty.Null, Ty.Undef -> Ty.Never
        else -> t
    }

    private fun thisExpr(e: Expr.This): Ty {
        val ctx = fctx
        val cls = ctx?.cls
        if (ctx == null || cls == null) {
            unsupported(Features.THIS_OUTSIDE_CLASS, e.span)
            return Ty.Any
        }
        if (ctx.isCtor && cls.parent != null && !ctx.superCalled) report(Messages.thisBeforeSuper(e.span))
        return if (ctx.isStaticMember) Ty.ClassRef(cls) else Ty.Obj(cls.instance)
    }

    private fun ident(e: Expr.Ident, forWrite: Boolean = false): Ty {
        val sym = lookup(e.name)
        if (sym != null) {
            e.sym = sym
            val deferred = sym.owner !== currentFunc
            if (deferred && !sym.moduleLevel) {
                var c = fctx
                while (c != null && c.func !== sym.owner) {
                    c.captures.add(sym)
                    c = c.parent
                }
            }
            if (sym.kind != VarKind.VAR && !sym.declared && !sym.isParam) {
                if (!deferred) {
                    report(if (sym.isClass) Messages.classUsedBeforeDeclared(e.name, e.span) else Messages.usedBeforeDeclared(e.name, e.span, sym.line))
                }
                return Ty.Any
            }
            val type = if (sym.type == null && !sym.declared && sym.kind == VarKind.VAR && !sym.isFunction) ensureType(sym) else sym.type ?: Ty.Any
            if (!forWrite && !flow.dead && sym in flow.un && !type.allowsUndefined) report(Messages.usedBeforeAssigned(e.name, e.span))
            return if (sym.opaque) Ty.Any else type
        }
        return when (e.name) {
            "undefined" -> Ty.Undef
            "NaN", "Infinity" -> Ty.Num
            "Math", "Number", "String", "Boolean", "console", "Array", "Object", "JSON", "Promise" -> Ty.Ns(e.name)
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
        val target = e.target
        if (target is Expr.Ident) {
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
        val t = placeType(target, write = true)
        if (!t.isLoose && !t.isNumberLike) report(Messages.updateOperand(target.span))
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

    // ---- Assignment ----

    private fun assign(e: Expr.Assign): Ty {
        val target = e.target
        if (target !is Expr.Ident) return assignToPlace(e)
        val sym = lookup(target.name)
        if (sym == null) {
            ident(target, forWrite = true)
            expr(e.value)
            return Ty.Any
        }
        target.sym = sym
        ident(target, forWrite = true)
        if (sym.kind != VarKind.VAR && !sym.declared && sym.owner === currentFunc) report(Messages.usedBeforeDeclared(sym.name, target.span, sym.line))
        if (sym.isConst) report(Messages.constantAssigned(sym.name, target.span))
        val declared = if (sym.type == null) ensureType(sym) else sym.type!!
        val op = e.op
        val resultTy: Ty
        when (op) {
            "=" -> {
                val v = expr(e.value, if (sym.annotation != null) declared else null)
                nameFunction(e.value, sym.name)
                checkAssignable(e.value, v, declared, target.span, Ctx.ASSIGN)
                flow = flow.without(sym)
                resultTy = v
            }
            "&&=", "||=", "??=" -> {
                val current = ident(target)
                val before = flow
                val v = expr(e.value)
                flow = Flow.merge(before, flow)
                checkAssignable(e.value, v, declared, target.span, Ctx.ASSIGN)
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

    /** `obj.name = value` and `arr[i] = value`. */
    private fun assignToPlace(e: Expr.Assign): Ty {
        val target = e.target
        val placeTy = placeType(target, write = true)
        val op = e.op
        return when (op) {
            "=" -> {
                val v = expr(e.value, placeTy.takeIf { !it.isLoose })
                (target as? Expr.Member)?.let { nameFunction(e.value, it.name) }
                checkAssignable(e.value, v, placeTy, target.span, Ctx.ASSIGN)
                v
            }
            "&&=", "||=", "??=" -> {
                val v = expr(e.value)
                checkAssignable(e.value, v, placeTy, target.span, Ctx.ASSIGN)
                if (placeTy.isLoose || v.isLoose) Ty.Any else v
            }
            else -> {
                val v = expr(e.value)
                val result = binaryResult(op.dropLast(1), placeTy, v, target, e.value, e.span)
                if (!result.isLoose && !placeTy.isLoose && !Ty.assignable(result, placeTy)) report(Messages.notAssignable(result, placeTy, target.span))
                result
            }
        }
    }

    /** The type of a member or element that is being read and written. Reports a read-only or private member. */
    private fun placeType(target: Expr, write: Boolean): Ty {
        val inner = unwrap(target)
        when (inner) {
            is Expr.NonNull -> return placeType(inner.inner, write)
            is Expr.Member -> {
                val receiver = expr(inner.obj, allowNs = true)
                val m = memberOf(receiver, inner.obj, inner.name, inner.nameSpan, write = write, viaThis = inner.obj is Expr.This)
                val t = when (m) {
                    is Member.Const -> m.ty
                    is Member.Fn -> Ty.Any
                    null -> Ty.Any
                }
                inner.ty = t
                return if (t is Ty.Union && t.allowsUndefined) Ty.Any else t
            }
            is Expr.Index -> {
                val t = index(inner, write = true)
                inner.ty = t
                return t
            }
            else -> {
                val t = expr(inner)
                return t
            }
        }
    }

    private fun assignPattern(e: Expr.AssignPattern): Ty {
        val v = expr(e.value)
        targetPattern(e.pat, v)
        return v
    }

    private fun targetPattern(pat: Pat, type: Ty) {
        when (pat) {
            is Pat.Target -> {
                val t = unwrap(pat.expr)
                if (t is Expr.Ident) {
                    val sym = lookup(t.name)
                    ident(t, forWrite = true)
                    if (sym != null) {
                        if (sym.isConst) report(Messages.constantAssigned(sym.name, t.span))
                        flow = flow.without(sym)
                    }
                } else {
                    placeType(t, write = true)
                }
            }
            is Pat.Name -> {}
            is Pat.ObjectPat -> {
                for (p in pat.props) {
                    p.computed?.let { expr(it) }
                    targetPattern(p.target, propTypeForPatternQuiet(type, p.key))
                    p.default?.let { expr(it) }
                }
                pat.rest?.let { targetPattern(it, Ty.Any) }
            }
            is Pat.ArrayPat -> {
                for ((i, el) in pat.elements.withIndex()) {
                    if (el == null) continue
                    val t = when {
                        type is Ty.Arr -> type.elem
                        type is Ty.Tuple -> type.elems.getOrNull(i) ?: Ty.Any
                        else -> Ty.Any
                    }
                    targetPattern(el.target, t)
                    el.default?.let { expr(it) }
                }
                pat.rest?.let { targetPattern(it, Ty.Any) }
            }
        }
    }

    private fun propTypeForPatternQuiet(type: Ty, key: String): Ty =
        if (type is Ty.Obj) type.info.find(key)?.ty ?: type.info.index ?: Ty.Any else Ty.Any

    private fun asExpr(e: Expr.As): Ty {
        val from = expr(e.inner)
        val to = resolve(e.type)
        val prim = { t: Ty -> t.isNumberLike || t.isStringLike || t.isBooleanLike }
        if (!from.isLoose && !to.isLoose && prim(from) && prim(to)) {
            val ok = Ty.comparable(from.widen(), to) || Ty.comparable(to, from.widen()) || Ty.comparable(from, to)
            if (!ok) report(Messages.badAssertion(from.widen(), to, e.span))
        }
        return to
    }

    // ---- Literals ----

    private fun arrayLit(e: Expr.ArrayLit, expected: Ty?): Ty {
        val expElem = (expected as? Ty.Arr)?.elem
        val tuple = expected as? Ty.Tuple
        val types = ArrayList<Ty>()
        for ((i, el) in e.elements.withIndex()) {
            if (el is Expr.Spread) {
                val t = expr(el.inner)
                when {
                    t is Ty.Arr -> types.add(t.elem)
                    t is Ty.Tuple -> types.addAll(t.elems)
                    t.isStringLike -> types.add(Ty.Str)
                    t.isLoose -> types.add(Ty.Any)
                    else -> {
                        report(Messages.badSpread(el.inner.span))
                        types.add(Ty.Any)
                    }
                }
            } else {
                types.add(expr(el, expElem ?: tuple?.elems?.getOrNull(i)))
            }
        }
        if (tuple != null && e.elements.none { it is Expr.Spread } && tuple.elems.size == types.size) return Ty.Tuple(types.map { it.widen() })
        if (types.isEmpty()) return Ty.Arr(expElem ?: Ty.Any)
        return Ty.Arr(Ty.union(types.map { it.widen() }))
    }

    private fun objectLit(e: Expr.ObjectLit, expected: Ty?): Ty {
        val info = ObjInfo(null)
        val expectedInfo = (expected as? Ty.Obj)?.info
        // Fields written by name so far, which a later spread with the same required field would overwrite (TS2783).
        val written = HashMap<String, ObjProp>()
        for (p in e.props) {
            when (p.kind) {
                ObjProp.Kind.SPREAD -> {
                    val t = expr(p.value!!)
                    when {
                        t is Ty.Obj -> for ((n, pr) in t.info.allProps()) {
                            val early = written[n]
                            if (early != null && !pr.optional && !pr.isMethod) {
                                report(Messages.overwrittenBySpread(n, early.keySpan))
                                written.remove(n)
                            }
                            info.props[n] = Prop(n, pr.ty, pr.optional, false)
                        }
                        t is Ty.Arr || t is Ty.Tuple || t.isStringLike -> info.index = Ty.Any
                        t.isLoose || t == Ty.Null || t == Ty.Undef -> info.index = Ty.Any
                        else -> {}
                    }
                }
                else -> {
                    var key: String? = p.key
                    if (p.computed != null) {
                        val kt = expr(p.computed)
                        key = when (kt) {
                            is Ty.StrLit -> kt.s
                            is Ty.NumLit -> com.javavisual.interp.ts.eval.JsNumber.toString(kt.v)
                            else -> null
                        }
                    }
                    val want = key?.let { expectedInfo?.find(it)?.ty } ?: expectedInfo?.index
                    val vt = expr(p.value!!, want)
                    if (key != null) {
                        if (p.computed == null) written[key] = p
                        nameFunction(p.value, key)
                        info.props[key] = Prop(key, vt, isMethod = p.kind == ObjProp.Kind.METHOD)
                    } else {
                        info.index = Ty.Any
                    }
                }
            }
        }
        return Ty.Obj(info, fresh = true)
    }

    private fun funcExpr(e: Expr.FuncExpr, expected: Ty?): Ty {
        val func = e.func
        val exp = when (expected) {
            is Ty.Fn -> expected
            is Ty.Union -> expected.members.filterIsInstance<Ty.Fn>().singleOrNull()
            else -> null
        }
        val noContext = expected == Ty.NoCtx
        val name = func.name
        if (func.kind == FuncKind.EXPRESSION && name != null) {
            return inScope { sc ->
                val sym = newSym(name, VarKind.CONST, func.nameSpan, null)
                sym.declared = true
                sym.type = Ty.Fn(emptyList(), Ty.Any)
                sym.display = "function"
                sc.syms[name] = sym
                func.selfSym = sym
                val fn = checkFunction(func, null, exp, reportImplicitAny = noContext, cls = null, isStatic = false)
                sym.type = fn
                fn
            }
        }
        return checkFunction(func, null, exp, reportImplicitAny = noContext, cls = null, isStatic = false)
    }

    private fun newExpr(e: Expr.New, expected: Ty? = null): Ty {
        val callee = e.callee as Expr.Ident
        val sym = lookup(callee.name)
        if (sym == null) {
            when {
                callee.name in Builtins.ERROR_NAMES -> {
                    val args = e.args
                    args.forEach { expr(if (it is Expr.Spread) it.inner else it) }
                    if (args.size > 1 || args.any { it is Expr.Spread }) unsupported(Features.NEW_UNSUPPORTED, e.span)
                    if (args.size == 1 && args[0] !is Expr.Spread) {
                        val t = args[0].ty ?: Ty.Any
                        if (!t.isLoose && !Ty.assignable(t, Ty.Union(listOf(Ty.Str, Ty.Undef)))) report(Messages.badArgument(t, Ty.Str, args[0].span))
                    }
                    return Ty.Err(callee.name)
                }
                callee.name == "Promise" -> return newPromise(e, expected)
            }
            e.args.forEach { expr(if (it is Expr.Spread) it.inner else it) }
            when {
                callee.name == "Array" -> unsupported(Features.NEW_ARRAY, e.span)
                callee.name == "Object" -> unsupported(Features.NEW_UNSUPPORTED, e.span)
                callee.name in Builtins.GLOBAL_NAMES -> unsupported(Features.NEW_UNSUPPORTED, e.span)
                else -> ident(callee)
            }
            return Ty.Any
        }
        val t = ident(callee)
        if (t is Ty.ClassRef) {
            return checkArgs(e.args, t.cls.ctorParams, Ty.Obj(t.cls.instance), null, e.span)
        }
        e.args.forEach { expr(if (it is Expr.Spread) it.inner else it) }
        if (!t.isLoose) report(Messages.notConstructable(callee.span))
        return Ty.Any
    }

    /** `new Promise<T>((resolve, reject) => { ... })`. T is written, or comes from the place the promise goes to, or is unknown. */
    private fun newPromise(e: Expr.New, expected: Ty?): Ty {
        program.usesAsync = true
        val elem = e.typeArgs.firstOrNull()?.let { resolve(it) } ?: (expected as? Ty.Prom)?.elem ?: Ty.Unknown
        val optional = elem.allowsUndefined
        val resolveFn = Ty.Fn(listOf(FnParam("value", Ty.union(listOf(elem, Ty.Prom(elem))), optional)), Ty.Void)
        val rejectFn = Ty.Fn(listOf(FnParam("reason", Ty.Any, optional = true)), Ty.Void)
        val executor = Ty.Fn(listOf(FnParam("resolve", resolveFn), FnParam("reject", rejectFn)), Ty.Void)
        val args = e.args
        if (args.isEmpty()) report(Messages.argumentCount("1 argument", 0, e.span))
        for ((i, a) in args.withIndex()) {
            if (a is Expr.Spread) {
                expr(a.inner)
                continue
            }
            val t = expr(a, if (i == 0) executor else null)
            if (i == 0) checkAssignable(a, t, executor, a.span, Ctx.ARG)
        }
        if (args.size > 1) report(Messages.argumentCount("1 argument", args.size, args[1].span))
        return Ty.Prom(elem)
    }

    // ---- Members and calls ----

    /** `e.message` where `e` is the unknown variable of a `catch`: the compiler refuses it. */
    private fun unknownCatchUse(obj: Expr) {
        val id = unwrap(obj) as? Expr.Ident ?: return
        if (id.sym?.catchUnknown == true) report(Messages.unknownValue(id.name, id.span))
    }

    private fun member(e: Expr.Member): Ty {
        val receiver = expr(e.obj, allowNs = true)
        unknownCatchUse(e.obj)
        return when (val m = memberOf(receiver, e.obj, e.name, e.nameSpan, write = false, viaThis = e.obj is Expr.This)) {
            is Member.Const -> m.ty
            is Member.Fn -> {
                unsupported(Features.FUNCTIONS_AS_VALUES, e.span)
                Ty.Any
            }
            null -> Ty.Any
        }
    }

    private fun nullishPart(t: Ty): Boolean = t == Ty.Null || t == Ty.Undef

    /** Looks [name] up on a value of type [receiver]; reports the compiler's complaint when there is none. Null: nothing to use. */
    private fun memberOf(receiver: Ty, obj: Expr, name: String, nameSpan: Span, write: Boolean, viaThis: Boolean): Member? {
        if (receiver.isLoose) return null
        if (nullishPart(receiver)) {
            nonNull(receiver, obj)
            return null
        }
        if (receiver is Ty.Err || receiver is Ty.Prom) {
            val found = if (receiver is Ty.Err) Builtins.errorMember(name) else Builtins.promiseMember((receiver as Ty.Prom).elem, name)
            if (found != null) return if (write) null else found
            if (Builtins.isRealMember(receiver, name)) {
                unsupported(if (receiver is Ty.Err && name == "stack") Features.ERROR_STACK else "${if (receiver is Ty.Err) "Error" else "Promise"}.$name", nameSpan)
                return null
            }
            report(Messages.noProperty(name, receiver, nameSpan, Spelling.suggest(name, Builtins.memberNames(receiver).toList())))
            return null
        }
        when (receiver) {
            is Ty.Obj -> {
                val p = receiver.info.find(name)
                if (p != null) {
                    checkAccess(p, name, nameSpan)
                    if (write && p.readonly && !(viaThis && fctx?.isCtor == true && fctx?.cls?.instance?.let { it === receiver.info || receiver.info.parents.contains(it) } == true)) {
                        report(Messages.readonlyProperty(name, nameSpan))
                    }
                    val t = if (p.optional) Ty.union(listOf(p.ty, Ty.Undef)) else p.ty
                    return Member.Const(t)
                }
                val idx = receiver.info.index
                if (idx != null) return Member.Const(idx)
                report(Messages.noProperty(name, receiver, nameSpan, Spelling.suggest(name, receiver.info.allProps().keys.toList())))
                return null
            }
            is Ty.ClassRef -> {
                val p = receiver.cls.statics.find(name)
                if (p != null) {
                    checkAccess(p, name, nameSpan)
                    if (write && p.readonly) report(Messages.readonlyProperty(name, nameSpan))
                    return Member.Const(p.ty)
                }
                if (name == "name") return Member.Const(Ty.Str)
                if (name == "length") return Member.Const(Ty.Num)
                if (Builtins.isRealMember(receiver, name)) {
                    unsupported(Features.FUNCTION_METHODS, nameSpan)
                    return null
                }
                report(Messages.noProperty(name, receiver, nameSpan, Spelling.suggest(name, receiver.cls.statics.allProps().keys.toList())))
                return null
            }
            is Ty.Fn -> {
                if (name == "name") return Member.Const(Ty.Str)
                if (name == "length") return Member.Const(Ty.Num)
                if (Builtins.isRealMember(receiver, name)) {
                    unsupported(Features.FUNCTION_METHODS, nameSpan)
                    return null
                }
                report(Messages.noProperty(name, receiver, nameSpan, null))
                return null
            }
            is Ty.Arr, is Ty.Tuple -> {
                val elem = if (receiver is Ty.Arr) receiver.elem else Ty.union((receiver as Ty.Tuple).elems)
                val found = Builtins.arrayMember(elem, name)
                if (found != null) {
                    if (write) {
                        if (name == "length") unsupported("assigning the length of an array", nameSpan)
                        return null
                    }
                    return found
                }
                if (Builtins.isRealMember(receiver, name)) {
                    unsupported(if (name in setOf("keys", "values", "entries")) Features.ARRAY_ITERATORS else "array.$name", nameSpan)
                    return null
                }
                report(Messages.noProperty(name, receiver, nameSpan, Spelling.suggest(name, Builtins.memberNames(receiver).toList())))
                return null
            }
            else -> {}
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

    private fun checkAccess(p: Prop, name: String, span: Span) {
        if (p.access == "public" || p.owner == null) return
        val here = currentClass
        val ok = when (p.access) {
            "private" -> here === p.owner
            else -> here != null && here.isSubclassOf(p.owner)
        }
        if (!ok) report(Messages.privateMember(name, p.owner.name, p.access == "protected", span))
    }

    private fun call(e: Expr.Call, expected: Ty?): Ty {
        val callee = unwrap(e.callee)
        when (callee) {
            is Expr.Super -> return superCall(e, callee)
            is Expr.Ident -> {
                val sym = lookup(callee.name)
                if (sym == null) {
                    if (callee.name == "setTimeout" || callee.name == "queueMicrotask") program.usesAsync = true
                    val sig = Builtins.globalFunction(callee.name)
                    if (sig != null) {
                        overloaded = callee.name == "setTimeout"
                        try {
                            return applySig(e, sig)
                        } finally {
                            overloaded = false
                        }
                    }
                    if (callee.name in Builtins.ERROR_NAMES) {
                        unsupported(Features.NEW_UNSUPPORTED, callee.span)
                        e.args.forEach { expr(if (it is Expr.Spread) it.inner else it) }
                        return Ty.Any
                    }
                    val t = ident(callee)
                    e.args.forEach { expr(if (it is Expr.Spread) it.inner else it) }
                    return notCallable(t, e)
                }
                val t = ident(callee)
                return callValue(e, t)
            }
            is Expr.Member -> {
                if (unwrap(callee.obj) is Expr.Super) return superMethodCall(e, callee)
                val receiver = expr(callee.obj, allowNs = true)
                callee.ty = Ty.Any
                unknownCatchUse(callee.obj)
                if (receiver is Ty.Ns && receiver.name == "Promise" && callee.name in PROMISE_STATICS) return promiseStatic(e, callee.name)
                val m = memberOf(receiver, callee.obj, callee.name, callee.nameSpan, write = false, viaThis = false)
                return when (m) {
                    is Member.Fn -> applySig(e, m.sig).also {
                        // Node prints an Error with its stack trace, which has paths and line numbers of Node's own.
                        if (receiver is Ty.Ns && receiver.name == "console") {
                            for (a in e.args) if (a !is Expr.Spread && a.ty is Ty.Err) unsupported(Features.PRINT_ERROR, a.span)
                        }
                    }
                    is Member.Const -> {
                        callee.ty = m.ty
                        callValue(e, m.ty)
                    }
                    null -> {
                        e.args.forEach { expr(if (it is Expr.Spread) it.inner else it) }
                        Ty.Any
                    }
                }
            }
            else -> {
                val t = expr(callee)
                return callValue(e, t)
            }
        }
    }

    /** `Promise.resolve`, `reject`, `all`, `allSettled` and `race`: the type of the result follows the types of the arguments. */
    private fun promiseStatic(e: Expr.Call, name: String): Ty {
        program.usesAsync = true
        val args = e.args
        when (name) {
            "resolve" -> {
                val t = if (args.isEmpty()) Ty.Void else expr(args[0])
                for (a in args.drop(1)) expr(a)
                if (args.size > 1) report(Messages.argumentCount("0 to 1 arguments", args.size, args[1].span))
                return Ty.Prom(Builtins.awaited(t.widen()))
            }
            "reject" -> {
                for (a in args) expr(a)
                if (args.size > 1) report(Messages.argumentCount("0 to 1 arguments", args.size, args[1].span))
                return Ty.Prom(Ty.Never)
            }
        }
        val first = args.firstOrNull()
        if (first == null) {
            report(Messages.argumentCount("1 argument", 0, e.span))
            return Ty.Prom(Ty.Any)
        }
        for (a in args.drop(1)) expr(a)
        if (args.size > 1) report(Messages.argumentCount("1 argument", args.size, args[1].span))
        val lit = unwrap(first) as? Expr.ArrayLit
        val t = if (lit != null && lit.elements.none { it is Expr.Spread }) expr(first, Ty.Tuple(lit.elements.map { Ty.Any })) else expr(first)
        val parts: List<Ty> = when (t) {
            is Ty.Tuple -> t.elems
            is Ty.Arr -> listOf(t.elem)
            else -> {
                if (!t.isLoose) report(Messages.notIterable(t, first.span))
                return Ty.Prom(if (name == "race") Ty.Any else Ty.Arr(Ty.Any))
            }
        }
        return when (name) {
            "all" -> Ty.Prom(if (t is Ty.Tuple) Ty.Tuple(parts.map { Builtins.awaited(it) }) else Ty.Arr(Builtins.awaited(parts[0])))
            "race" -> Ty.Prom(Ty.union(parts.map { Builtins.awaited(it) }))
            else -> Ty.Prom(Ty.Arr(Ty.Any))
        }
    }

    /** A call of a value that is not a built-in function: its type says what the arguments must be. */
    private fun callValue(e: Expr.Call, t: Ty): Ty {
        if (t is Ty.Fn) return checkArgs(e.args, t.params, t.ret, null, e.span)
        e.args.forEach { expr(if (it is Expr.Spread) it.inner else it) }
        if (t is Ty.ClassRef) {
            report(Messages.classNeedsNew(e.callee.span))
            return Ty.Any
        }
        return notCallable(t, e)
    }

    private fun superCall(e: Expr.Call, callee: Expr.Super): Ty {
        val ctx = fctx
        val cls = ctx?.cls
        if (ctx == null || cls == null || !ctx.isCtor || cls.parent == null) {
            e.args.forEach { expr(if (it is Expr.Spread) it.inner else it) }
            unsupported(Features.SUPER_ELSEWHERE, callee.span)
            return Ty.Any
        }
        ctx.superCalled = true
        checkArgs(e.args, cls.parent!!.ctorParams, Ty.Void, null, e.span)
        return Ty.Void
    }

    private fun superMethodCall(e: Expr.Call, callee: Expr.Member): Ty {
        val cls = fctx?.cls
        val parent = cls?.parent
        e.args.forEach { }
        if (parent == null) {
            e.args.forEach { expr(if (it is Expr.Spread) it.inner else it) }
            unsupported(Features.SUPER_ELSEWHERE, callee.span)
            return Ty.Any
        }
        val p = parent.instance.find(callee.name)
        if (p == null) {
            e.args.forEach { expr(if (it is Expr.Spread) it.inner else it) }
            report(Messages.noProperty(callee.name, Ty.Obj(parent.instance), callee.nameSpan, null))
            return Ty.Any
        }
        val t = p.ty
        return if (t is Ty.Fn) checkArgs(e.args, t.params, t.ret, null, e.span) else {
            e.args.forEach { expr(if (it is Expr.Spread) it.inner else it) }
            Ty.Any
        }
    }

    private fun notCallable(t: Ty, e: Expr.Call): Ty {
        if (!t.isLoose && t != Ty.Null && t != Ty.Undef) report(Messages.notCallable(t.widen(), e.span))
        return Ty.Any
    }

    /** Set while the arguments of `setTimeout` are checked: the compiler knows several signatures for it and says so (TS2769). */
    private var overloaded = false

    private fun applySig(e: Expr.Call, sig: Sig): Ty {
        val params = ArrayList<FnParam>()
        for ((i, t) in sig.params.withIndex()) params.add(FnParam("arg$i", t, i >= sig.required))
        sig.rest?.let { params.add(FnParam("args", Ty.Arr(it), rest = true)) }
        return checkArgs(e.args, params, sig.ret, sig.retFn, e.span)
    }

    /**
     * Checks the arguments of a call against the parameters: how many, and what each is. A spread argument switches the count off
     * (the compiler wants a rest parameter there; this checker leaves it to the run).
     */
    private fun checkArgs(args: List<Expr>, params: List<FnParam>, ret: Ty, retFn: ((List<Ty>) -> Ty)?, callSpan: Span): Ty {
        val hasRest = params.lastOrNull()?.rest == true
        val fixed = if (hasRest) params.size - 1 else params.size
        val required = params.indexOfLast { !it.optional && !it.rest } + 1
        val spread = args.any { it is Expr.Spread }
        val types = ArrayList<Ty>()
        for ((i, a) in args.withIndex()) {
            val p = if (i < fixed) params[i] else if (hasRest) params.last() else null
            val want = p?.let { if (it.rest) (it.ty as? Ty.Arr)?.elem ?: Ty.Any else it.ty }
            types.add(if (a is Expr.Spread) expr(a.inner) else expr(a, want))
        }
        if (!spread) {
            if (args.size < required) {
                report(Messages.argumentCount(countText(required, fixed, hasRest), args.size, callSpan, atLeast = hasRest || (required < fixed && false)))
            } else if (!hasRest && args.size > params.size) {
                report(Messages.argumentCount(countText(required, fixed, hasRest), args.size, args[params.size].span))
            } else {
                for ((i, a) in args.withIndex()) {
                    val p = if (i < fixed) params[i] else if (hasRest) params.last() else continue
                    val want = if (p.rest) (p.ty as? Ty.Arr)?.elem ?: Ty.Any else p.ty
                    checkAssignable(a, types[i], if (p.optional && !p.rest) Ty.union(listOf(want, Ty.Undef)) else want, a.span, Ctx.ARG)
                }
            }
        }
        return retFn?.invoke(types) ?: ret
    }

    private fun countText(required: Int, fixed: Int, hasRest: Boolean): String = when {
        hasRest -> "at least $required argument${if (required == 1) "" else "s"}"
        required == fixed -> "$required argument${if (required == 1) "" else "s"}"
        else -> "$required to $fixed arguments"
    }

    private fun index(e: Expr.Index, write: Boolean = false): Ty {
        val receiver = expr(e.obj)
        val idx = expr(e.index)
        return when {
            receiver.isLoose -> Ty.Any
            receiver.isStringLike -> {
                if (!idx.isLoose && !idx.isNumberLike && !idx.isStringLike) report(Messages.cannotIndex(receiver.widen(), e.span))
                if (write) report(Messages.readonlyIndex(e.span))
                if (idx.isStringLike) Ty.Any else Ty.Str
            }
            receiver is Ty.Arr -> {
                if (!idx.isLoose && !idx.isNumberLike && !idx.isStringLike) report(Messages.cannotIndex(receiver.widen(), e.span))
                val key = (idx as? Ty.StrLit)?.s
                if (idx.isStringLike && (key == null || (key !in Builtins.memberNames(receiver) && key.toDoubleOrNull() == null))) {
                    report(Messages.implicitAnyIndex(e.index.span))
                }
                if (idx.isStringLike) Ty.Any else receiver.elem
            }
            receiver is Ty.Tuple -> {
                val i = (idx as? Ty.NumLit)?.v
                if (i != null && i >= 0 && i < receiver.elems.size && i == Math.floor(i)) receiver.elems[i.toInt()] else Ty.union(receiver.elems)
            }
            receiver is Ty.Obj -> {
                val key = (idx as? Ty.StrLit)?.s ?: (idx as? Ty.NumLit)?.let { com.javavisual.interp.ts.eval.JsNumber.toString(it.v) }
                val p = key?.let { receiver.info.find(it) }
                when {
                    p != null -> {
                        checkAccess(p, key, e.index.span)
                        if (p.optional) Ty.union(listOf(p.ty, Ty.Undef)) else p.ty
                    }
                    receiver.info.index != null -> receiver.info.index!!
                    idx.isLoose -> Ty.Any
                    else -> {
                        report(Messages.cannotIndex(receiver, e.span))
                        Ty.Any
                    }
                }
            }
            receiver == Ty.Null || receiver == Ty.Undef -> {
                nonNull(receiver, e.obj)
                Ty.Any
            }
            receiver is Ty.Fn || receiver is Ty.ClassRef -> Ty.Any
            else -> {
                report(Messages.cannotIndex(receiver.widen(), e.span))
                Ty.Any
            }
        }
    }

    // ---- Assignability, with the compiler's choice of what to report ----

    /**
     * Reports what the compiler reports when a value of type [vt] is stored where [target] is wanted: for an object literal
     * the excess, wrong or missing member (naming the member), for an array literal the element, otherwise the whole value.
     */
    private fun checkAssignable(e: Expr?, vt: Ty, target: Ty, at: Span, ctx: Ctx) {
        if (vt.isLoose) return
        if (target.isLoose && target !is Ty.Union) return
        if (vt == Ty.NoCtx || target == Ty.NoCtx) return
        val inner = e?.let { unwrap(it) }
        if (inner is Expr.ObjectLit && target is Ty.Obj && vt is Ty.Obj) {
            if (elaborateObject(inner, vt, target, at, ctx)) return
        }
        if (inner is Expr.ArrayLit && target is Ty.Arr && vt is Ty.Arr) {
            var reported = false
            for (el in inner.elements) {
                if (el is Expr.Spread) continue
                val et = el.ty ?: continue
                if (!et.isLoose && !Ty.assignable(et, target.elem)) {
                    checkAssignable(el, et, target.elem, el.span, Ctx.PROP)
                    reported = true
                } else if (!et.isLoose) {
                    val before = diags.size
                    checkAssignable(el, et, target.elem, el.span, Ctx.PROP)
                    if (diags.size > before) reported = true
                }
            }
            if (reported) return
        }
        if (Ty.assignable(vt, target)) return
        report(if (ctx == Ctx.ARG) Messages.badArgument(vt.widen(), target, at, overloaded) else Messages.notAssignable(vt.widen(), target, at))
    }

    /** Returns true when it reported something. */
    private fun elaborateObject(lit: Expr.ObjectLit, vt: Ty.Obj, target: Ty.Obj, at: Span, ctx: Ctx): Boolean {
        val tinfo = target.info
        val hasSpread = lit.props.any { it.kind == ObjProp.Kind.SPREAD || it.computed != null }
        var reported = false
        for (p in lit.props) {
            if (p.kind == ObjProp.Kind.SPREAD || p.computed != null) continue
            val want = tinfo.find(p.key)
            if (want == null) {
                if (tinfo.index == null && !hasSpread) {
                    report(Messages.excessProperty(p.key, target, p.keySpan))
                    reported = true
                }
                continue
            }
            val given = vt.info.props[p.key]?.ty ?: continue
            val wantTy = if (want.optional) Ty.union(listOf(want.ty, Ty.Undef)) else want.ty
            if (!given.isLoose && !Ty.assignable(given, wantTy)) {
                checkAssignable(p.value, given, wantTy, p.keySpan, Ctx.PROP)
                reported = true
            } else if (!given.isLoose && p.value != null) {
                val before = diags.size
                checkAssignable(p.value, given, wantTy, p.keySpan, Ctx.PROP)
                if (diags.size > before) reported = true
            }
        }
        if (reported) return true
        if (!hasSpread && vt.info.index == null) {
            val missing = tinfo.allProps().filter { (n, pr) -> !pr.optional && vt.info.find(n) == null }.keys.toList()
            if (missing.isNotEmpty()) {
                report(Messages.missingProperties(missing, vt, target, at, argument = ctx == Ctx.ARG))
                return true
            }
        }
        return false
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
