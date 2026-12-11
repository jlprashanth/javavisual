package com.javavisual.interp.java.check

import com.javavisual.interp.java.ast.Builtin
import com.javavisual.interp.java.ast.ClassDecl
import com.javavisual.interp.java.ast.CompilationUnit
import com.javavisual.interp.java.ast.Expr
import com.javavisual.interp.java.ast.LiteralKind
import com.javavisual.interp.java.ast.MethodDecl
import com.javavisual.interp.java.ast.Stmt
import com.javavisual.interp.java.ast.TypeNode
import com.javavisual.interp.java.check.JType.BOOLEAN
import com.javavisual.interp.java.check.JType.CHAR
import com.javavisual.interp.java.check.JType.ERROR
import com.javavisual.interp.java.check.JType.INT
import com.javavisual.interp.java.check.JType.NULL
import com.javavisual.interp.java.check.JType.STRING
import com.javavisual.interp.java.check.JType.VOID
import com.javavisual.interp.java.eval.Arith
import com.javavisual.interp.java.eval.DivideByZero
import com.javavisual.interp.java.eval.RValue
import com.javavisual.interp.java.feature.Features
import com.javavisual.interp.java.feature.JdkNames
import com.javavisual.interp.java.lex.JavaWords
import com.javavisual.interp.java.lib.Format
import com.javavisual.interp.java.lib.Library
import com.javavisual.trace.Diagnostic
import com.javavisual.trace.Span

/**
 * Static checks for levels J1a to J5: types, scopes, definite assignment, where `break` and
 * `continue` may stand, which method a call runs, what `return` may give, which code can run.
 * Writes what it learns onto the tree (types, constants, which variable a name means, which
 * method a call runs) so the evaluator does not ask again.
 */
internal class Checker(private val unit: CompilationUnit) {
    private val errors = ArrayList<Diagnostic>()
    private val unsupported = ArrayList<Diagnostic>()
    private val syntax = ArrayList<Diagnostic>()
    private val scopes = Scopes()
    private var flow = FlowState()
    private var nextSlot = 0

    /** The name of the class that holds `main`: `Main.count` and `Main.add(1, 2)` name its members. */
    private var className = ""

    /** The methods of the program by name, for calls. `main` itself cannot be called. */
    private val methodTable = LinkedHashMap<String, MutableList<MethodSym>>()

    /** The static fields. While their initializers are checked only the ones declared above are in scope. */
    private val fields = LinkedHashMap<String, VarSymbol>()
    private val fieldsInScope = HashSet<String>()
    private var allFieldsInScope = false
    private var inFieldInitializer = false

    /** The method being checked: what `return` may give, and whether instance members are out of reach. */
    private var currentReturn: JType = VOID
    private var inStatic = true

    /** A switch or loop being checked: what `break` and `continue` inside it can leave. */
    private class Target(val isLoop: Boolean, val label: String? = null, val labelLine: Int = 0) {
        /** The states at each `break` that leaves it, and at each `continue` that starts its next round. */
        val breaks = ArrayList<FlowState>()
        val continues = ArrayList<FlowState>()

        // For a loop: what was true when it was entered. Used for `final` variables (see closeLoop).
        var visible: Set<VarSymbol> = emptySet()
        var maybeAtEntry: Set<VarSymbol> = emptySet()
        var writesFrom: Int = 0
    }

    /** Innermost last. */
    private val targets = ArrayList<Target>()

    /** A first assignment to a `final` variable. Inside a loop it could run again. */
    private class FinalWrite(val symbol: VarSymbol, val span: Span, var reported: Boolean = false)

    private val finalWrites = ArrayList<FinalWrite>()

    /** Empty when the program can run. */
    fun check(): List<Diagnostic> {
        val first = unit.classes.first()
        className = first.name
        if (unit.classes.size > 1) unsupported(unit.classes[1].nameSpan, Features.CLASSES.name)
        val main = first.methods.firstOrNull { it.name == "main" }
        val entry = main?.takeIf { isEntryPoint(it) }
        if (main == null) {
            errors.add(Messages.unknownMethod(first.nameSpan, "main", MAIN_SIGNATURE))
        } else if (entry == null) {
            errors.add(Messages.unknownMethod(main.nameSpan, "main", MAIN_SIGNATURE))
        }
        declareMethods(first, entry)
        declareFields(first)
        for (method in first.methods) {
            if (method === entry || method !== main) method(method, isEntry = method === entry)
        }
        return when {
            // UNSUPPORTED wins over everything; a syntax error stands alone.
            unsupported.isNotEmpty() -> unsupported.distinctBy { it.feature }.take(MAX_UNSUPPORTED)
            syntax.isNotEmpty() -> listOf(syntax.first())
            else -> errors.sortedWith(compareBy({ it.span.startLine }, { it.span.startCol })).take(MAX_ERRORS)
        }
    }

    private fun isEntryPoint(main: MethodDecl): Boolean {
        val param = main.params.singleOrNull() ?: return false
        return "static" in main.modifiers && main.returnType.name == "void" && main.returnType.dims == 0 &&
            param.type.name == "String" && param.type.dims == 1
    }

    /** Works out what each method takes and gives back, so a call can be checked before the method's own body is. */
    private fun declareMethods(first: ClassDecl, entry: MethodDecl?) {
        for (method in first.methods) {
            val isVoid = method.returnType.name == "void" && method.returnType.dims == 0
            method.returns = if (isVoid) VOID else resolveType(method.returnType)
            if (method === entry) {
                // The only parameter `main` has is `String[] args`, which cannot be used yet.
                val param = method.params.single()
                val symbol = VarSymbol(param.name, ERROR, param.span.startLine, param.isFinal, 0)
                symbol.isArrayParam = true
                method.paramSymbols = listOf(symbol)
                continue
            }
            val symbols = ArrayList<VarSymbol>()
            for (param in method.params) {
                val type = resolveType(param.type)
                val earlier = symbols.firstOrNull { it.name == param.name }
                if (earlier != null) errors.add(Messages.alreadyDeclared(param.span, param.name, earlier.declLine))
                symbols.add(VarSymbol(param.name, type, param.span.startLine, param.isFinal, symbols.size))
            }
            method.paramSymbols = symbols
            method.paramTypes = symbols.map { it.type }
            val isStatic = "static" in method.modifiers
            val sym = MethodSym(method, isStatic)
            val same = methodTable.getOrPut(method.name) { ArrayList() }
            val twin = same.firstOrNull { it.params == sym.params && ERROR !in sym.params }
            if (twin != null) errors.add(Messages.alreadyDeclared(method.nameSpan, sym.signature, twin.decl.nameSpan.startLine))
            same.add(sym)
        }
    }

    /** The static fields, then their initializers in order (each sees only the fields above it). */
    private fun declareFields(first: ClassDecl) {
        var slot = 0
        for (field in first.fields) {
            val isStatic = "static" in field.modifiers
            val type = resolveType(field.type)
            for (d in field.declarators) {
                if (!isStatic) {
                    unsupported(d.nameSpan, Features.CLASSES.name)
                    continue
                }
                val earlier = fields[d.name]
                if (earlier != null) {
                    errors.add(Messages.alreadyDeclared(d.nameSpan, d.name, earlier.declLine))
                    continue
                }
                val symbol = VarSymbol(d.name, type, d.nameSpan.startLine, "final" in field.modifiers, slot++)
                symbol.isStatic = true
                fields[d.name] = symbol
                d.symbol = symbol
            }
        }
        inFieldInitializer = true
        inStatic = true
        flow = FlowState()
        scopes.push()
        for (field in first.fields) {
            for (d in field.declarators) {
                val symbol = d.symbol
                val init = d.init
                if (symbol != null && init != null) {
                    value(init)
                    if (assignable(init, symbol.type) && symbol.isFinal && !symbol.type.isBox) {
                        symbol.constant = init.constant?.let { Arith.cast(it, symbol.type) }
                    }
                } else if (init != null) {
                    value(init)
                }
                if (symbol != null) fieldsInScope.add(symbol.name)
            }
        }
        scopes.pop(first.span.endLine)
        inFieldInitializer = false
        allFieldsInScope = true
    }

    private fun method(method: MethodDecl, isEntry: Boolean) {
        flow = FlowState()
        nextSlot = 0
        finalWrites.clear()
        targets.clear()
        currentReturn = method.returns
        inStatic = "static" in method.modifiers
        val errorsBefore = errors.size
        scopes.push()
        for (symbol in method.paramSymbols) {
            // A parameter whose name is already taken was reported once, in declareMethods.
            if (scopes.lookup(symbol.name) == null) scopes.declare(symbol)
            flow.assign(symbol)
            nextSlot++
        }
        block(method.body)
        scopes.pop(method.body.span.endLine)
        method.slotCount = nextSlot
        // What is reachable is judged after the types are known (a constant `while (true)`), and
        // only for a method whose body made sense; javac does the same.
        if (errors.size == errorsBefore || isEntry) Reachability(errors).method(method)
    }

    // ---- Statements ----

    private fun block(block: Stmt.Block) {
        scopes.push()
        statements(block.statements)
        scopes.pop(block.span.endLine)
    }

    private fun statements(list: List<Stmt>) {
        for (s in list) statement(s)
    }

    private fun statement(s: Stmt) {
        when (s) {
            is Stmt.Block -> block(s)
            is Stmt.LocalVar -> localVar(s)
            is Stmt.ExprStmt -> expr(s.expr)
            is Stmt.If -> ifStatement(s)
            is Stmt.Switch -> switchStatement(s)
            is Stmt.While -> whileStatement(s, null, 0)
            is Stmt.DoWhile -> doWhileStatement(s, null, 0)
            is Stmt.For -> forStatement(s, null, 0)
            is Stmt.Labeled -> labeledStatement(s)
            is Stmt.Break -> breakStatement(s)
            is Stmt.Continue -> continueStatement(s)
            is Stmt.Return -> returnStatement(s)
            is Stmt.Empty -> {}
        }
    }

    private fun localVar(s: Stmt.LocalVar) {
        val type = resolveType(s.type)
        for (d in s.declarators) {
            val existing = scopes.lookup(d.name)
            if (existing != null) {
                errors.add(Messages.alreadyDeclared(d.nameSpan, d.name, existing.declLine))
                d.init?.let { value(it) }
                continue
            }
            // In scope from here on, also inside its own initializer, where it has no value yet.
            val symbol = VarSymbol(d.name, type, d.nameSpan.startLine, s.isFinal, nextSlot++)
            scopes.declare(symbol)
            d.symbol = symbol
            val init = d.init ?: continue
            value(init)
            if (assignable(init, type) && s.isFinal && !type.isBox) symbol.constant = init.constant?.let { Arith.cast(it, type) }
            flow.assign(symbol)
        }
    }

    private fun ifStatement(s: Stmt.If) {
        val (whenTrue, whenFalse) = condition(s.condition)
        flow = whenTrue
        branch(s.thenBranch)
        val afterThen = flow
        flow = whenFalse
        s.elseBranch?.let { branch(it) }
        flow = FlowState.join(afterThen, flow)
    }

    /** The statement an `if` or a loop controls. Java allows a declaration there only inside a block. */
    private fun branch(s: Stmt) {
        if (s is Stmt.LocalVar) syntax.add(Messages.declarationNotAllowed(s.span))
        statement(s)
    }

    /** Checks an expression that must be boolean and gives the states for when it is true and when it is false. */
    private fun condition(e: Expr): Pair<FlowState, FlowState> {
        val states = cond(e)
        if (e.jtype.prim != BOOLEAN && e.jtype != ERROR) {
            val core = strip(e)
            errors.add(Messages.conditionNotBoolean(e.span, e.jtype.display, core is Expr.Assign && core.op == "="))
        }
        return states
    }

    private fun switchStatement(s: Stmt.Switch) {
        val shown = value(s.selector)
        // A wrapper is unboxed. Java accepts a byte or short selector as well.
        val selector = shown.prim
        val allowed = selector == INT || selector == CHAR || selector == STRING || selector == JType.BYTE || selector == JType.SHORT
        if (!allowed && selector != ERROR) {
            errors.add(Messages.wrongType(s.selector.span, shown.display, "int, char or String"))
        }
        val entry = flow.copy()
        val target = Target(isLoop = false)
        targets.add(target)
        scopes.push()
        val seen = HashSet<Any>()
        var hasDefault = false
        var fallIn = FlowState.dead()
        for (group in s.groups) {
            for (label in group.labels) {
                val v = label.value
                if (v == null) {
                    if (hasDefault) errors.add(Messages.appearsTwice(label.span, "default"))
                    hasDefault = true
                    continue
                }
                val key = caseKey(v, selector) ?: continue
                if (!seen.add(key)) errors.add(Messages.appearsTwice(label.span, "case " + Format.show(v.constant!!)))
            }
            flow = FlowState.join(entry, fallIn)
            statements(group.body)
            fallIn = flow
        }
        scopes.pop(s.span.endLine)
        targets.removeAt(targets.lastIndex)
        var after = joinAll(fallIn, target.breaks)
        if (!hasDefault) after = FlowState.join(after, entry)
        flow = after
    }

    /** Checks one `case` value against the selector's type. The key is what makes two labels the same. */
    private fun caseKey(v: Expr, selector: JType): Any? {
        val type = value(v)
        if (type == ERROR || selector == ERROR) return null
        val constant = v.constant
        if (constant == null) {
            errors.add(Messages.wrongType(v.span, "A value that can change", "a fixed value"))
            return null
        }
        val code = when (constant) {
            is RValue.IntV -> constant.v
            is RValue.CharV -> constant.v.code
            is RValue.ShortV -> constant.v.toInt()
            is RValue.ByteV -> constant.v.toInt()
            else -> null
        }
        return when {
            selector == STRING && constant is RValue.StrV -> constant.text
            selector == INT && code != null -> code
            selector == CHAR && constant is RValue.CharV -> code
            selector == CHAR && code != null && Types.constantFits(constant, CHAR) -> code
            (selector == JType.BYTE || selector == JType.SHORT) && code != null && Types.constantFits(constant, selector) -> code
            selector == STRING || selector.isNumeric -> {
                val lossy = type.isNumeric && selector.isNumeric
                errors.add(
                    if (lossy) Messages.needsCast(v.span, type.display, selector.display)
                    else Messages.wrongType(v.span, type.display, selector.display),
                )
                null
            }
            else -> null
        }
    }

    // ---- Loops, break, continue ----

    private fun whileStatement(s: Stmt.While, label: String?, labelLine: Int) {
        val target = openLoop(label, labelLine)
        val (whenTrue, whenFalse) = condition(s.condition)
        flow = whenTrue
        branch(s.body)
        closeLoop(target, joinAll(flow, target.continues))
        flow = joinAll(whenFalse, target.breaks)
    }

    private fun doWhileStatement(s: Stmt.DoWhile, label: String?, labelLine: Int) {
        val target = openLoop(label, labelLine)
        branch(s.body)
        flow = joinAll(flow, target.continues)
        val (whenTrue, whenFalse) = condition(s.condition)
        closeLoop(target, whenTrue)
        flow = joinAll(whenFalse, target.breaks)
    }

    private fun forStatement(s: Stmt.For, label: String?, labelLine: Int) {
        // The variables of the init part are in scope for the whole loop and gone after it.
        scopes.push()
        statements(s.init)
        val target = openLoop(label, labelLine)
        val test = s.condition
        // No condition is the same as `true`: only a break ends the loop.
        val (whenTrue, whenFalse) = if (test == null) flow.copy() to FlowState.dead() else condition(test)
        flow = whenTrue
        branch(s.body)
        flow = joinAll(flow, target.continues)
        for (update in s.update) expr(update)
        closeLoop(target, flow)
        flow = joinAll(whenFalse, target.breaks)
        scopes.pop(s.span.endLine)
    }

    /** From here on `break` and `continue` have this loop to leave. */
    private fun openLoop(label: String?, labelLine: Int): Target {
        val target = Target(isLoop = true, label = label, labelLine = labelLine)
        target.visible = scopes.visibleSymbols().toHashSet()
        target.maybeAtEntry = HashSet(flow.maybe)
        target.writesFrom = finalWrites.size
        targets.add(target)
        return target
    }

    /**
     * [back] is the state in which the loop goes round again. A `final` variable from outside
     * the loop that got its value inside it would get a second one in the next round.
     */
    private fun closeLoop(target: Target, back: FlowState) {
        targets.removeAt(targets.lastIndex)
        if (back.dead) return
        for (i in target.writesFrom until finalWrites.size) {
            val write = finalWrites[i]
            val symbol = write.symbol
            if (write.reported || symbol !in target.visible || symbol in target.maybeAtEntry || symbol !in back.maybe) continue
            errors.add(Messages.finalCannotChange(write.span, symbol.name))
            write.reported = true
        }
    }

    private fun joinAll(first: FlowState, others: List<FlowState>): FlowState {
        var joined = first
        for (state in others) joined = FlowState.join(joined, state)
        return joined
    }

    /** `name:` in front of a statement. Level J2 has labels on loops only. */
    private fun labeledStatement(s: Stmt.Labeled) {
        val line = s.labelSpan.startLine
        targets.firstOrNull { it.label == s.label }?.let {
            errors.add(Messages.alreadyDeclared(s.labelSpan, s.label, it.labelLine))
        }
        when (val body = s.body) {
            is Stmt.While -> whileStatement(body, s.label, line)
            is Stmt.DoWhile -> doWhileStatement(body, s.label, line)
            is Stmt.For -> forStatement(body, s.label, line)
            else -> {
                unsupported(s.labelSpan, LABEL_NOT_ON_LOOP)
                statement(body)
            }
        }
    }

    private fun breakStatement(s: Stmt.Break) {
        val label = s.label
        val target = if (label == null) targets.lastOrNull() else targets.lastOrNull { it.label == label }
        when {
            target != null -> {
                target.breaks.add(flow.copy())
                flow = FlowState.dead()
            }
            label == null -> errors.add(Messages.breakOutside(s.span))
            else -> errors.add(Messages.noSuchLabel(s.span, "break", label))
        }
    }

    private fun continueStatement(s: Stmt.Continue) {
        val label = s.label
        val target = if (label == null) targets.lastOrNull { it.isLoop } else targets.lastOrNull { it.label == label }
        when {
            target != null -> {
                target.continues.add(flow.copy())
                flow = FlowState.dead()
            }
            label == null -> errors.add(Messages.continueOutside(s.span))
            else -> errors.add(Messages.noSuchLabel(s.span, "continue", label))
        }
    }

    /** `return;` and `return value;`: what the method gives back must be what its header says. */
    private fun returnStatement(s: Stmt.Return) {
        val expected = currentReturn
        val value = s.value
        when {
            value == null -> if (expected != VOID && expected != ERROR) errors.add(Messages.mustReturnValue(s.span, expected.display))
            expected == VOID -> {
                expr(value)
                errors.add(Messages.voidReturnsValue(s.span))
            }
            else -> {
                value(value)
                assignable(value, expected)
            }
        }
        flow = FlowState.dead()
    }

    // ---- Expressions ----

    /** Checks an expression whose value is used. A void call has none. */
    private fun value(e: Expr): JType {
        val type = expr(e)
        if (type != VOID) return type
        val core = strip(e)
        errors.add(Messages.voidHasNoValue(e.span, (core as? Expr.Call)?.name ?: "This"))
        e.jtype = ERROR
        return ERROR
    }

    private fun expr(e: Expr): JType {
        if (isLogical(e)) {
            val (whenTrue, whenFalse) = cond(e)
            flow = FlowState.join(whenTrue, whenFalse)
            return e.jtype
        }
        val type = when (e) {
            is Expr.Literal -> literal(e, negated = false)
            is Expr.Name -> name(e)
            is Expr.Paren -> expr(e.inner).also { e.constant = e.inner.constant }
            is Expr.Unary -> unary(e)
            is Expr.IncDec -> incDec(e)
            is Expr.Binary -> binary(e)
            is Expr.Assign -> assign(e)
            is Expr.Conditional -> conditional(e)
            is Expr.Cast -> cast(e)
            is Expr.Select -> select(e)
            is Expr.Call -> call(e)
        }
        e.jtype = type
        return type
    }

    private fun isLogical(e: Expr): Boolean =
        (e is Expr.Binary && (e.op == "&&" || e.op == "||")) || (e is Expr.Unary && e.op == "!")

    /**
     * Checks an expression and gives two states: what is known when it is true, and when it is
     * false. `a && b` only runs `b` when `a` is true, so the two can differ.
     */
    private fun cond(e: Expr): Pair<FlowState, FlowState> {
        when {
            e is Expr.Paren -> {
                val states = cond(e.inner)
                e.jtype = e.inner.jtype
                e.constant = e.inner.constant
                return states
            }
            e is Expr.Unary && e.op == "!" -> {
                val (whenTrue, whenFalse) = cond(e.operand)
                val operand = notVoid(e.operand)
                e.jtype = when (operand.prim) {
                    BOOLEAN, ERROR -> operand.prim
                    else -> {
                        errors.add(Messages.badOperand(e.span, "!", operand.display))
                        ERROR
                    }
                }
                e.constant = (e.operand.constant as? RValue.BoolV)?.let { RValue.BoolV(!it.v) }
                return whenFalse to whenTrue
            }
            e is Expr.Binary && (e.op == "&&" || e.op == "||") -> {
                val and = e.op == "&&"
                val (leftTrue, leftFalse) = cond(e.left)
                val left = notVoid(e.left)
                flow = if (and) leftTrue else leftFalse
                val (rightTrue, rightFalse) = cond(e.right)
                val right = notVoid(e.right)
                e.jtype = binaryType(e.op, left, right, e.span)
                val l = e.left.constant as? RValue.BoolV
                val r = e.right.constant as? RValue.BoolV
                e.constant = if (l != null && r != null) RValue.BoolV(if (and) l.v && r.v else l.v || r.v) else null
                return if (and) rightTrue to FlowState.join(leftFalse, rightFalse) else FlowState.join(leftTrue, rightTrue) to rightFalse
            }
            else -> {
                value(e)
                val constant = e.constant as? RValue.BoolV
                return when (constant?.v) {
                    true -> flow.copy() to FlowState.dead()
                    false -> FlowState.dead() to flow.copy()
                    null -> flow.copy() to flow.copy()
                }
            }
        }
    }

    /** The type of an operand that [cond] has already checked, with a void call reported. */
    private fun notVoid(e: Expr): JType {
        if (e.jtype != VOID) return e.jtype
        errors.add(Messages.voidHasNoValue(e.span, (strip(e) as? Expr.Call)?.name ?: "This"))
        e.jtype = ERROR
        return ERROR
    }

    private fun literal(e: Expr.Literal, negated: Boolean): JType = when (e.kind) {
        LiteralKind.INT -> {
            val v = e.text.toLongOrNull()
            when {
                v != null && v <= Int.MAX_VALUE -> typed(e, RValue.IntV(v.toInt()))
                // 2147483648 is allowed only as -2147483648.
                v == 2147483648L && negated -> typed(e, RValue.IntV(Int.MIN_VALUE))
                else -> {
                    errors.add(Messages.tooLargeForInt(e.span))
                    ERROR
                }
            }
        }
        LiteralKind.LONG -> {
            val digits = e.text.dropLast(1)
            val v = digits.toLongOrNull()
            when {
                v != null -> typed(e, RValue.LongV(v))
                digits == "9223372036854775808" && negated -> typed(e, RValue.LongV(Long.MIN_VALUE))
                else -> {
                    errors.add(Messages.tooLargeForLong(e.span))
                    ERROR
                }
            }
        }
        LiteralKind.FLOAT -> typed(e, RValue.FloatV(e.text.trimEnd('f', 'F').toFloatOrNull() ?: 0f))
        LiteralKind.DOUBLE -> typed(e, RValue.DoubleV(e.text.trimEnd('d', 'D').toDoubleOrNull() ?: 0.0))
        LiteralKind.CHAR -> typed(e, RValue.CharV(e.value?.firstOrNull() ?: ' '))
        LiteralKind.STRING -> typed(e, RValue.StrV(e.value ?: "", interned = true))
        LiteralKind.BOOLEAN -> typed(e, RValue.BoolV(e.text == "true"))
        LiteralKind.NULL -> NULL
    }

    private fun typed(e: Expr, constant: RValue): JType {
        e.constant = constant
        return constant.jtype
    }

    private fun name(e: Expr.Name): JType {
        val symbol = lookup(e.name)
        if (symbol == null) {
            errors.add(Messages.unknownVariable(e.span, e.name, scopes.endedOn(e.name), Similar.to(e.name, scopes.visibleNames() + fieldNamesInScope())))
            return ERROR
        }
        if (symbol.isArrayParam) {
            unsupported(e.span, Features.ARRAYS.name)
            return ERROR
        }
        e.symbol = symbol
        requireValue(symbol, e.span)
        e.constant = symbol.constant
        return symbol.type
    }

    /** A local variable or parameter, else a static field. A local hides a field of the same name (TC-D14). */
    private fun lookup(name: String): VarSymbol? = scopes.lookup(name) ?: fields[name]?.takeIf { allFieldsInScope || name in fieldsInScope }

    private fun fieldNamesInScope(): List<String> = fields.keys.filter { allFieldsInScope || it in fieldsInScope }

    /** Reading a variable that might have no value yet is E005. Said once per variable. A static field always has one. */
    private fun requireValue(symbol: VarSymbol, span: Span) {
        if (symbol.isStatic || flow.has(symbol)) return
        errors.add(Messages.mightNotHaveValue(span, symbol.name))
        flow.assigned.add(symbol)
    }

    private fun unary(e: Expr.Unary): JType {
        val operand = e.operand
        val type = if (e.op == "-" && operand is Expr.Literal && (operand.kind == LiteralKind.INT || operand.kind == LiteralKind.LONG)) {
            literal(operand, negated = true).also { operand.jtype = it }
        } else {
            value(operand)
        }
        if (type == ERROR) return ERROR
        val ok = if (e.op == "~") type.prim.isIntegral else type.prim.isNumeric
        if (!ok) {
            errors.add(Messages.badOperand(e.span, e.op, type.display))
            return ERROR
        }
        e.constant = operand.constant?.let { Arith.unary(e.op, it) }
        return Types.unaryPromote(type.prim)
    }

    private fun incDec(e: Expr.IncDec): JType {
        if (inFieldInitializer) unsupported(e.span, FIELD_INITIALIZER_EFFECT)
        val symbol = targetVariable(e.target, e.op, e.span) ?: return ERROR
        requireValue(symbol, e.target.span)
        if (symbol.type == ERROR) return ERROR
        if (!symbol.type.prim.isNumeric) {
            errors.add(Messages.badOperand(e.span, e.op, symbol.type.display))
            return ERROR
        }
        if (symbol.isFinal) errors.add(Messages.finalCannotChange(e.target.span, symbol.name))
        return symbol.type
    }

    /** The variable an assignment or `++` writes to, or null after reporting why there is none. */
    private fun targetVariable(target: Expr, op: String, span: Span): VarSymbol? {
        // `Main.count = 1;` names a static field of this class.
        if (target is Expr.Select) {
            val field = if (classNameOf(target.target) == className) fields[target.name] else null
            if (field != null) {
                target.symbol = field
                target.jtype = field.type
                return field
            }
        }
        if (target !is Expr.Name) {
            value(target)
            errors.add(Messages.needsVariable(span, op))
            return null
        }
        val symbol = lookup(target.name)
        if (symbol == null || symbol.isArrayParam) {
            target.jtype = name(target)
            return null
        }
        target.symbol = symbol
        target.jtype = symbol.type
        return symbol
    }

    private fun binary(e: Expr.Binary): JType {
        val left = value(e.left)
        val right = value(e.right)
        val type = binaryType(e.op, left, right, e.span)
        val l = e.left.constant
        val r = e.right.constant
        if (type != ERROR && l != null && r != null) {
            e.constant = when {
                type == STRING -> RValue.StrV(Format.text(l) + Format.text(r), interned = true)
                // Constant text is interned, so two constants are the same object when their text is equal.
                l is RValue.StrV && r is RValue.StrV -> RValue.BoolV((l.text == r.text) == (e.op == "=="))
                else -> try {
                    Arith.binary(e.op, l, r)
                } catch (zero: DivideByZero) {
                    null // not a constant: it fails when the program runs
                }
            }
        }
        return type
    }

    /** The result type of `left op right`, or ERROR after reporting E014. [shown] is the operator named in the message. */
    private fun binaryType(op: String, leftType: JType, rightType: JType, span: Span, shown: String = op): JType {
        if (leftType == ERROR || rightType == ERROR) return ERROR
        // A wrapper takes part in arithmetic as the primitive it holds.
        val left = leftType.prim
        val right = rightType.prim
        val bothNumeric = left.isNumeric && right.isNumeric
        val bothIntegral = left.isIntegral && right.isIntegral
        val bothBoolean = left == BOOLEAN && right == BOOLEAN
        val result = when (op) {
            "+" -> when {
                leftType == STRING || rightType == STRING -> STRING
                bothNumeric -> Types.promote(left, right)
                else -> null
            }
            "-", "*", "/", "%" -> if (bothNumeric) Types.promote(left, right) else null
            "<", "<=", ">", ">=" -> if (bothNumeric) BOOLEAN else null
            // Two wrappers (or a wrapper and null) are compared as objects; a wrapper and a primitive by value.
            "==", "!=" -> when {
                leftType.isReference && rightType.isReference ->
                    if (leftType.isBox && rightType.isBox && leftType != rightType) null else BOOLEAN
                bothNumeric || bothBoolean -> BOOLEAN
                else -> null
            }
            "&", "|", "^" -> when {
                bothBoolean -> BOOLEAN
                bothIntegral -> Types.promote(left, right)
                else -> null
            }
            "<<", ">>", ">>>" -> if (bothIntegral) Types.unaryPromote(left) else null
            "&&", "||" -> if (bothBoolean) BOOLEAN else null
            else -> null
        }
        if (result == null) {
            errors.add(Messages.badOperands(span, shown, leftType.display, rightType.display))
            return ERROR
        }
        return result
    }

    private fun assign(e: Expr.Assign): JType {
        if (inFieldInitializer) unsupported(e.span, FIELD_INITIALIZER_EFFECT)
        val symbol = targetVariable(e.target, e.op, e.span)
        if (symbol == null) {
            value(e.value)
            return ERROR
        }
        if (e.op == "=") {
            value(e.value)
            assignable(e.value, symbol.type)
            if (symbol.isFinal) {
                // A static field already has its value from its declaration.
                if (symbol.isStatic || (!flow.dead && symbol in flow.maybe)) {
                    errors.add(Messages.finalCannotChange(e.target.span, symbol.name))
                } else {
                    finalWrites.add(FinalWrite(symbol, e.target.span))
                }
            }
            flow.assign(symbol)
            return symbol.type
        }
        requireValue(symbol, e.target.span)
        val value = value(e.value)
        if (symbol.isFinal) errors.add(Messages.finalCannotChange(e.target.span, symbol.name))
        val op = e.op.dropLast(1)
        when {
            symbol.type == ERROR || value == ERROR -> {}
            symbol.type == STRING -> if (op != "+") errors.add(Messages.badOperands(e.span, e.op, STRING.display, value.display))
            // The result is cast back to the variable's type, and text cannot be cast to a number.
            value == STRING && op == "+" -> errors.add(Messages.wrongType(e.value.span, STRING.display, symbol.type.display))
            else -> {
                val result = binaryType(op, symbol.type, value, e.span, shown = e.op)
                // `Integer n; n += 1.5` would need a cast to Integer, which Java does not do by itself.
                if (symbol.type.isBox && result != ERROR && result != symbol.type.prim && result != BOOLEAN) {
                    errors.add(Messages.wrongType(e.value.span, result.display, symbol.type.display))
                }
            }
        }
        flow.assign(symbol)
        return symbol.type
    }

    /** Reports E002 or E003 when the value of [e] cannot be stored in a variable of type [to]. */
    private fun assignable(e: Expr, to: JType): Boolean {
        val from = e.jtype
        val ok = when {
            from == ERROR || to == ERROR -> return false
            from == to -> true
            to == STRING -> from == NULL
            // null goes into any wrapper; a primitive is boxed when it is exactly the wrapper's primitive.
            to.isBox -> from == NULL || from == to.unboxed || (to == JType.CHARACTER && Types.constantFits(e.constant, CHAR))
            from.isBox && to.isNumeric -> from.unboxed == to || Types.widens(from.unboxed!!, to)
            from.isBox && to == BOOLEAN -> from.unboxed == to
            from.isNumeric && to.isNumeric -> {
                if (Types.widens(from, to) || Types.constantFits(e.constant, to)) return true
                errors.add(Messages.needsCast(e.span, from.display, to.display))
                return false
            }
            else -> false
        }
        if (!ok) errors.add(Messages.wrongType(e.span, from.display, to.display))
        return ok
    }

    private fun conditional(e: Expr.Conditional): JType {
        val (whenTrue, whenFalse) = condition(e.condition)
        flow = whenTrue
        val a = value(e.whenTrue)
        val afterTrue = flow
        flow = whenFalse
        val b = value(e.whenFalse)
        flow = FlowState.join(afterTrue, flow)
        if (a == ERROR || b == ERROR) return ERROR
        val type = when {
            a == b -> a
            // A wrapper next to a primitive is unboxed first, as Java does.
            a.prim.isNumeric && b.prim.isNumeric -> when {
                a == CHAR && Types.constantFits(e.whenFalse.constant, CHAR) -> CHAR
                b == CHAR && Types.constantFits(e.whenTrue.constant, CHAR) -> CHAR
                else -> Types.promote(a.prim, b.prim)
            }
            a.prim == BOOLEAN && b.prim == BOOLEAN -> BOOLEAN
            a.isBox && b == NULL -> a
            b.isBox && a == NULL -> b
            (a == STRING || a == NULL) && (b == STRING || b == NULL) -> STRING
            else -> {
                // Java allows this by wrapping both values into objects, which arrives much later.
                unsupported(e.span, MIXED_CONDITIONAL)
                return ERROR
            }
        }
        val chosen = (e.condition.constant as? RValue.BoolV)?.let { if (it.v) e.whenTrue.constant else e.whenFalse.constant }
        e.constant = chosen?.let { Arith.cast(it, type) }
        return type
    }

    private fun cast(e: Expr.Cast): JType {
        val to = resolveType(e.type)
        val from = value(e.operand)
        if (to == ERROR || from == ERROR) return ERROR
        val ok = from == to || (from.isNumeric && to.isNumeric) || (to == STRING && from == NULL) ||
            (from.isBox && to.isNumeric && (from.unboxed == to || Types.widens(from.unboxed!!, to))) ||
            (to.isBox && (from == to.unboxed || from == NULL))
        if (!ok) {
            errors.add(Messages.wrongType(e.operand.span, from.display, to.display))
            return ERROR
        }
        if (!to.isBox) e.constant = e.operand.constant?.let { Arith.cast(it, to) }
        return to
    }

    /** `target.name` used as a value. The only one level J1a has, `System.out`, is not a value a program may keep. */
    private fun select(e: Expr.Select): JType {
        val className = classNameOf(e.target)
        when {
            className == this.className -> {
                val field = fields[e.name]
                if (field == null) {
                    errors.add(Messages.noSuchMember(e.nameSpan, className, "field", e.name, Similar.to(e.name, fields.keys)))
                    return ERROR
                }
                e.symbol = field
                e.constant = field.constant
                return field.type
            }
            className == "System" && e.name == "out" -> unsupported(e.span, SYSTEM_OUT_AS_VALUE)
            className != null -> {
                // `Integer.MAX_VALUE` and the like are constants of the program.
                val constant = Library.field(className, e.name)
                if (constant != null) {
                    e.constant = constant
                    return constant.jtype
                }
                staticMember(className, e.target.span, e.name, e.nameSpan, isCall = false)
            }
            else -> when (val type = value(e.target)) {
                ERROR -> {}
                STRING -> {
                    // String has no fields; a method name without () is the usual slip.
                    val method = if ("String.${e.name}" in JdkNames.members) "${e.name}()" else null
                    errors.add(Messages.noSuchMember(e.nameSpan, STRING.display, "field", e.name, method ?: similarMember("String", e.name)))
                }
                else -> errors.add(Messages.noSuchMember(e.nameSpan, type.display, "field", e.name, null))
            }
        }
        return ERROR
    }

    private fun call(e: Expr.Call): JType {
        val target = e.target
        if (target == null) return userCall(e)
        if (isSystemOut(target)) return printCall(e)
        val className = classNameOf(target)
        if (className == this.className) return userCall(e)
        if (className != null) {
            val types = e.args.map { value(it) }
            if (className in Library.staticOwners) return libCall(e, className, isStatic = true, types)
            staticMember(className, target.span, e.name, e.nameSpan, isCall = true)
            return ERROR
        }
        val type = value(target)
        val types = e.args.map { value(it) }
        val owner = Library.ownerOf(type)
        when {
            type == ERROR -> {}
            owner != null -> return libCall(e, owner, isStatic = false, types)
            else -> errors.add(Messages.noSuchMember(e.nameSpan, type.display, "method", e.name, null))
        }
        return ERROR
    }

    /** A call of a method of the program, as `add(1, 2)` or `Main.add(1, 2)`: the overloads decide which one runs (rule 7.15). */
    private fun userCall(e: Expr.Call): JType {
        val args = e.args.map { value(it) }
        if (inFieldInitializer) unsupported(e.span, FIELD_INITIALIZER_EFFECT)
        val candidates = methodTable[e.name]
        if (candidates == null) {
            errors.add(Messages.unknownMethod(e.nameSpan, e.name, Similar.to(e.name, methodTable.keys)))
            return ERROR
        }
        if (args.any { it == ERROR }) return ERROR
        val method = Overloads.resolve(candidates, args)
        if (method == null) {
            val given = args.joinToString(", ") { it.display }
            errors.add(Messages.noSuchVersion(e.span, e.name, given, candidates.joinToString(", ") { it.signature }))
            return ERROR
        }
        if (!method.isStatic && inStatic) errors.add(Messages.notStatic(e.nameSpan, e.name))
        e.method = method.decl
        return method.decl.returns
    }

    /** A call of a built-in method: `Math.max(a, b)`, `Integer.parseInt(s)`, `s.length()`. */
    private fun libCall(e: Expr.Call, owner: String, isStatic: Boolean, args: List<JType>): JType {
        val candidates = Library.candidates(owner, e.name, isStatic)
        if (candidates.isEmpty()) {
            // A real member the interpreter lacks is UNSUPPORTED; one the JDK lacks too is a typo.
            val similar = similarMember(owner, e.name)
            if ("$owner.${e.name}" in JdkNames.members) unsupported(e.nameSpan, "$owner.${e.name}()")
            else errors.add(Messages.noSuchMember(e.nameSpan, owner, "method", e.name, similar))
            return ERROR
        }
        if (args.any { it == ERROR }) return ERROR
        val method = Overloads.resolve(candidates, args)
        if (method == null) {
            val given = args.joinToString(", ") { it.display }
            errors.add(Messages.noSuchVersion(e.span, e.name, given, candidates.joinToString(", ") { it.signature }))
            return ERROR
        }
        e.lib = method
        return method.returns
    }

    private fun printCall(e: Expr.Call): JType {
        val newline = e.name == "println"
        if (e.name != "print" && !newline) {
            e.args.forEach { value(it) }
            if ("PrintStream.${e.name}" in JdkNames.members) {
                unsupported(e.nameSpan, "PrintStream.${e.name}()")
            } else {
                errors.add(Messages.noSuchMember(e.nameSpan, "System.out", "method", e.name, Similar.to(e.name, PRINT_METHODS)))
            }
            return ERROR
        }
        val types = e.args.map { value(it) }
        val countOk = if (newline) types.size <= 1 else types.size == 1
        if (!countOk || NULL in types) {
            val available = if (newline) "println(), println(value)" else "print(value)"
            errors.add(Messages.noSuchVersion(e.span, e.name, types.joinToString(", ") { it.display }, available))
            return ERROR
        }
        e.builtin = if (newline) Builtin.PRINTLN else Builtin.PRINT
        return VOID
    }

    private fun isSystemOut(target: Expr): Boolean =
        target is Expr.Select && target.name == "out" && classNameOf(target.target) == "System"

    /** A capitalized name that is not a variable stands for a class. */
    private fun classNameOf(target: Expr): String? =
        if (target is Expr.Name && target.name[0].isUpperCase() && lookup(target.name) == null) target.name else null

    /** `Type.member`, where Type is not a variable. */
    private fun staticMember(className: String, classSpan: Span, member: String, memberSpan: Span, isCall: Boolean) {
        if (className in Features.MODELLED_CLASSES) {
            jdkMember(className, className, member, memberSpan, isCall)
        } else if (className in JdkNames.classes) {
            unsupported(classSpan, "class $className")
        } else {
            errors.add(Messages.unknownType(classSpan, className, Similar.to(className, KNOWN_CLASSES)))
        }
    }

    /**
     * A member of a modelled JDK class that level J1a does not have. A real one is named as
     * unsupported; one the JDK does not have either is a typo.
     */
    private fun jdkMember(jdkType: String, shown: String, member: String, span: Span, isCall: Boolean) {
        if ("$jdkType.$member" in JdkNames.members) {
            unsupported(span, "$jdkType.$member" + if (isCall) "()" else "")
        } else {
            errors.add(Messages.noSuchMember(span, shown, if (isCall) "method" else "field", member, similarMember(jdkType, member)))
        }
    }

    private fun similarMember(jdkType: String, member: String): String? {
        val prefix = "$jdkType."
        return Similar.to(member, JdkNames.members.filter { it.startsWith(prefix) }.map { it.substring(prefix.length) }.sorted())
    }

    /** The type a learner wrote, or ERROR after reporting what is wrong with it. */
    private fun resolveType(node: TypeNode): JType {
        if (node.dims > 0) {
            unsupported(node.span, Features.ARRAYS.name)
            return ERROR
        }
        Types.WRITABLE[node.name]?.let { return it }
        val simple = node.name.substringAfterLast('.')
        when {
            node.name in JavaWords.PRIMITIVE_TYPES -> unsupported(node.span, node.name)
            simple in Features.MODELLED_CLASSES || simple in JdkNames.classes -> unsupported(node.span, "class $simple")
            else -> errors.add(Messages.unknownType(node.span, node.name, Similar.to(node.name, Types.WRITABLE.keys)))
        }
        return ERROR
    }

    private fun unsupported(span: Span, feature: String) {
        unsupported.add(Messages.unsupported(span, feature))
    }

    private fun strip(e: Expr): Expr {
        var core = e
        while (core is Expr.Paren) core = core.inner
        return core
    }

    companion object {
        const val MAX_ERRORS = 10
        const val MAX_UNSUPPORTED = 5

        /** Valid Java that the checker, not the feature scan, has to turn away. */
        const val MIXED_CONDITIONAL = "?: with two different kinds of value"
        const val SYSTEM_OUT_AS_VALUE = "System.out used as a value"
        const val LABEL_NOT_ON_LOOP = "labels on statements that are not loops"
        const val FIELD_INITIALIZER_EFFECT = "a call or an assignment in the initializer of a static field"

        private const val MAIN_SIGNATURE = "public static void main(String[] args)"
        private val PRINT_METHODS = listOf("print", "println")
        private val KNOWN_CLASSES = listOf("String", "System", "Math", "Integer", "Long", "Double", "Boolean", "Character")
    }
}
