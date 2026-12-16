package com.javavisual.interp.java.parse

import com.javavisual.interp.java.ast.CatchClause
import com.javavisual.interp.java.ast.ClassDecl
import com.javavisual.interp.java.ast.CompilationUnit
import com.javavisual.interp.java.ast.Declarator
import com.javavisual.interp.java.ast.Expr
import com.javavisual.interp.java.ast.FieldDecl
import com.javavisual.interp.java.ast.ImportDecl
import com.javavisual.interp.java.ast.MethodDecl
import com.javavisual.interp.java.ast.Param
import com.javavisual.interp.java.ast.Stmt
import com.javavisual.interp.java.ast.SwitchGroup
import com.javavisual.interp.java.ast.SwitchLabel
import com.javavisual.interp.java.ast.TypeNode
import com.javavisual.interp.java.check.Messages
import com.javavisual.interp.java.lex.JavaToken
import com.javavisual.interp.java.lex.JavaWords
import com.javavisual.interp.java.lex.TokType
import com.javavisual.trace.Span

internal sealed interface ParseResult {
    class Ok(val unit: CompilationUnit) : ParseResult
    class Failed(val error: SyntaxError) : ParseResult
}

/**
 * Recursive descent for declarations and statements of levels J1a to J5.
 * Stops at the first error. The feature scanner has already rejected everything outside
 * the supported subset, so anything unexpected here is a real syntax error.
 */
internal class Parser(tokens: List<JavaToken>) {
    private val ts = TokenStream(tokens)
    private val exprs = ExprParser(ts).also {
        it.blockHook = { block() }
        it.anonymousHook = { type -> anonymousClass(type) }
    }

    /** The names of the classes being parsed, outermost first: an anonymous class is named for the first (`Main$1`). */
    private val classNames = ArrayList<String>()

    /** How many anonymous classes each outermost class has so far. */
    private val anonymousCounts = HashMap<String, Int>()

    /** The anonymous classes found, in the order their bodies end: they join the program's classes (J11a). */
    private val anonymous = ArrayList<ClassDecl>()

    fun parse(): ParseResult = try {
        ParseResult.Ok(compilationUnit())
    } catch (e: SyntaxError) {
        ParseResult.Failed(e)
    }

    // ---- Declarations ----

    private fun compilationUnit(): CompilationUnit {
        val first = ts.peek()
        val imports = ArrayList<ImportDecl>()
        while (ts.at("import")) imports.add(importDecl())
        val classes = ArrayList<ClassDecl>()
        while (!ts.atEnd) {
            if (ts.accept(";")) continue
            classes.add(classDecl())
        }
        if (classes.isEmpty()) ts.fail("'class'")
        classes.addAll(anonymous.sortedBy { it.span.startLine * 10000 + it.span.startCol })
        return CompilationUnit(imports, classes, spanOf(first, ts.previous))
    }

    private fun importDecl(): ImportDecl {
        val start = ts.next()
        val isStatic = ts.accept("static")
        val name = StringBuilder(ts.expectIdent().text)
        var onDemand = false
        while (ts.accept(".")) {
            if (ts.accept("*")) {
                onDemand = true
                break
            }
            name.append('.').append(ts.expectIdent().text)
        }
        ts.expect(";")
        return ImportDecl(name.toString(), isStatic, onDemand, spanOf(start, ts.previous))
    }

    private fun classDecl(): ClassDecl {
        val start = ts.peek()
        val modifiers = modifiers()
        val isInterface = ts.at("interface")
        if (isInterface) ts.next() else ts.expect("class")
        val name = ts.expectIdent()
        var superclass: TypeNode? = null
        val interfaces = ArrayList<TypeNode>()
        if (ts.accept("extends")) {
            // A class has one parent; an interface may extend several interfaces.
            if (isInterface) {
                do {
                    interfaces.add(exprs.type(allowVoid = false))
                } while (ts.accept(","))
            } else {
                superclass = exprs.type(allowVoid = false)
            }
        }
        if (!isInterface && ts.accept("implements")) {
            do {
                interfaces.add(exprs.type(allowVoid = false))
            } while (ts.accept(","))
        }
        classNames.add(name.text)
        ts.expect("{")
        val methods = ArrayList<MethodDecl>()
        val fields = ArrayList<FieldDecl>()
        val constructors = ArrayList<MethodDecl>()
        while (!ts.at("}")) {
            if (ts.atEnd) ts.fail("'}'")
            if (ts.accept(";")) continue
            member(name.text, isInterface, methods, fields, constructors)
        }
        ts.next()
        classNames.removeAt(classNames.lastIndex)
        return ClassDecl(name.text, name.span, modifiers, methods, fields, constructors, spanOf(start, ts.previous), isInterface, superclass, interfaces)
    }

    /** `{ ... }` after `new Rule()`: a class named `Main$1`, `Main$2`, ... in the order they are written; [type] is the interface (or class) it is made from. */
    private fun anonymousClass(type: TypeNode): ClassDecl {
        val outer = classNames.firstOrNull() ?: "Main"
        val number = (anonymousCounts[outer] ?: 0) + 1
        anonymousCounts[outer] = number
        val name = "$outer$$number"
        val start = ts.expect("{")
        classNames.add(name)
        val methods = ArrayList<MethodDecl>()
        val fields = ArrayList<FieldDecl>()
        val constructors = ArrayList<MethodDecl>()
        while (!ts.at("}")) {
            if (ts.atEnd) ts.fail("'}'")
            if (ts.accept(";")) continue
            member(name, false, methods, fields, constructors)
        }
        val close = ts.next()
        classNames.removeAt(classNames.lastIndex)
        val decl = ClassDecl(name, type.span, emptySet(), methods, fields, constructors, spanOf(start, close), false, null, listOf(type), isAnonymous = true)
        anonymous.add(decl)
        return decl
    }

    /** A method, a constructor, or a field: all start with modifiers; a constructor has the class's name and a `(`, the others a type and a name. */
    private fun member(className: String, inInterface: Boolean, methods: MutableList<MethodDecl>, fields: MutableList<FieldDecl>, constructors: MutableList<MethodDecl>) {
        val start = ts.peek()
        override = null
        var modifiers = modifiers()
        val overrideSpan = override
        val first = ts.peek()
        if (first.type == TokType.IDENT && first.text == className && ts.peek(1).isSym("(") && !inInterface) {
            ts.next()
            val noType = TypeNode("void", 0, first.span)
            constructors.add(methodRest(start, modifiers, noType, first, isConstructor = true))
            return
        }
        val type = exprs.type(allowVoid = true)
        val name = ts.expectIdent()
        if (ts.at("(")) {
            // Everything in an interface is public; one with no body (and no `static`) is abstract.
            if (inInterface) modifiers = modifiers + "public"
            methods.add(methodRest(start, modifiers, type, name, overrideSpan = overrideSpan))
            return
        }
        if (type.name == "void") ts.fail("'('")
        // A field of an interface is a constant.
        if (inInterface) modifiers = modifiers + setOf("public", "static", "final")
        val declarators = ArrayList<Declarator>()
        var current = name
        while (true) {
            val dims = extraDims()
            val init = if (ts.accept("=")) exprs.initializer() else null
            declarators.add(Declarator(current.text, current.span, init, spanOf(current, ts.previous), dims))
            if (!ts.accept(",")) break
            current = ts.expectIdent()
        }
        ts.expect(";")
        fields.add(FieldDecl(modifiers, type, declarators, spanOf(start, ts.previous)))
    }

    private fun methodRest(start: JavaToken, modifiers: Set<String>, returnType: TypeNode, name: JavaToken, isConstructor: Boolean = false, overrideSpan: Span? = null): MethodDecl {
        ts.expect("(")
        val params = ArrayList<Param>()
        if (!ts.at(")")) {
            do {
                params.add(param())
            } while (ts.accept(","))
        }
        ts.expect(")")
        // `throws IOException, NumberFormatException` (J10).
        val throwsTypes = ArrayList<TypeNode>()
        if (ts.accept("throws")) {
            do {
                throwsTypes.add(exprs.type(allowVoid = false))
            } while (ts.accept(","))
        }
        // `abstract void f();`: no body.
        if (!isConstructor && ts.at(";")) {
            val semicolon = ts.next()
            return MethodDecl(
                name.text, name.span, modifiers, returnType, params, Stmt.Block(emptyList(), semicolon.span), spanOf(start, semicolon),
                isConstructor, hasBody = false, overrideSpan = overrideSpan, throwsTypes = throwsTypes,
            )
        }
        val body = block()
        return MethodDecl(name.text, name.span, modifiers, returnType, params, body, spanOf(start, ts.previous), isConstructor, overrideSpan = overrideSpan, throwsTypes = throwsTypes)
    }

    private fun param(): Param {
        val start = ts.peek()
        val isFinal = ts.accept("final")
        var type = exprs.type(allowVoid = false)
        val name = ts.expectIdent()
        // The old `String args[]` form.
        var extraDims = 0
        while (ts.at("[") && ts.peek(1).isSym("]")) {
            ts.next()
            ts.next()
            extraDims++
        }
        if (extraDims > 0) type = TypeNode(type.name, type.dims + extraDims, type.span, type.args, type.diamond)
        return Param(type, name.text, isFinal, spanOf(start, ts.previous))
    }

    /** Where `@Override` stood in the modifiers just read (J8b). */
    private var override: Span? = null

    /** Modifier words, and annotations, which are accepted and ignored (`@Override` is remembered: the checker looks for what it overrides). */
    private fun modifiers(): Set<String> {
        val found = LinkedHashSet<String>()
        while (true) {
            val token = ts.peek()
            if (token.isSym("@")) {
                ts.next()
                val annotation = ts.expectIdent()
                if (annotation.text == "Override") override = spanOf(token, annotation)
                while (ts.accept(".")) ts.expectIdent()
                if (ts.at("(")) skipParens()
            } else if (token.type == TokType.KEYWORD && token.text in JavaWords.MODIFIERS) {
                found.add(ts.next().text)
            } else {
                return found
            }
        }
    }

    private fun skipParens() {
        var depth = 0
        do {
            if (ts.atEnd) ts.fail("')'")
            val token = ts.next()
            if (token.isSym("(")) depth++ else if (token.isSym(")")) depth--
        } while (depth > 0)
    }

    // ---- Statements ----

    private fun block(): Stmt.Block {
        val open = ts.expect("{")
        val statements = ArrayList<Stmt>()
        while (!ts.at("}")) {
            if (ts.atEnd) ts.fail("'}'")
            statements.add(statement())
        }
        val close = ts.next()
        return Stmt.Block(statements, spanOf(open, close))
    }

    private fun statement(): Stmt {
        val token = ts.peek()
        if (token.type == TokType.OP) {
            when (token.text) {
                "{" -> return block()
                ";" -> return Stmt.Empty(ts.next().span)
            }
        } else if (token.type == TokType.KEYWORD) {
            when (token.text) {
                "if" -> return ifStatement()
                "switch" -> return switchStatement()
                "while" -> return whileStatement()
                "do" -> return doWhileStatement()
                "for" -> return forStatement()
                "break", "continue" -> return jumpStatement()
                "return" -> return returnStatement()
                "try" -> return tryStatement()
                "throw" -> return throwStatement()
            }
        } else if (token.type == TokType.IDENT && ts.peek(1).isSym(":")) {
            ts.next()
            ts.next()
            val body = statement()
            return Stmt.Labeled(token.text, token.span, body, spanOf(token, body.span))
        }
        if (token.type == TokType.KEYWORD && (token.text == "this" || token.text == "super") && ts.peek(1).isSym("(")) return thisCall()
        if (startsLocalVar()) {
            val decl = localVar()
            val end = ts.expect(";")
            return Stmt.LocalVar(decl.type, decl.isFinal, decl.declarators, spanOf(decl.span, end))
        }
        if (!canStartExpression(token)) ts.fail("a statement")
        val expr = statementExpression()
        ts.expect(";")
        return Stmt.ExprStmt(expr, spanOf(expr.span, ts.previous))
    }

    /** `this(a, b);`: another constructor of the same class, or `super(a, b);`: one of the parent's. Whether it stands first in a constructor is the checker's business. */
    private fun thisCall(): Stmt {
        val keyword = ts.next()
        ts.expect("(")
        val args = ArrayList<Expr>()
        if (!ts.at(")")) {
            do {
                args.add(exprs.expression())
            } while (ts.accept(","))
        }
        ts.expect(")")
        ts.expect(";")
        return Stmt.CtorCall(args, keyword.span, spanOf(keyword, ts.previous), isSuper = keyword.text == "super")
    }

    private fun canStartExpression(token: JavaToken): Boolean = when (token.type) {
        TokType.KEYWORD -> token.text == "true" || token.text == "false" || token.text == "null" || token.text == "new" || token.text == "this" || token.text == "super"
        TokType.OP -> token.text in EXPRESSION_START_OPS
        TokType.EOF -> false
        // Literals and names start one; an ERROR token reports its own message.
        else -> true
    }

    /** A type followed by a name starts a declaration; anything else is an expression. */
    private fun startsLocalVar(): Boolean {
        val token = ts.peek()
        if (token.isSym("final")) return true
        if (token.type == TokType.KEYWORD) return token.text in JavaWords.PRIMITIVE_TYPES
        if (token.type != TokType.IDENT) return false
        var k = 1
        while (ts.peek(k).isSym(".") && ts.peek(k + 1).type == TokType.IDENT) k += 2
        // `List<Integer> list`: type arguments (J9a).
        ts.skipTypeArgs(k)?.let { k = it }
        while (ts.peek(k).isSym(".") && ts.peek(k + 1).type == TokType.IDENT) k += 2
        while (ts.peek(k).isSym("[") && ts.peek(k + 1).isSym("]")) k += 2
        return ts.peek(k).type == TokType.IDENT
    }

    /** Parses `int a = 1, b` without the closing `;`. */
    private fun localVar(): Stmt.LocalVar {
        val start = ts.peek()
        val isFinal = ts.accept("final")
        val type = exprs.type(allowVoid = false)
        val declarators = ArrayList<Declarator>()
        do {
            val name = ts.expectIdent()
            val dims = extraDims()
            val init = if (ts.accept("=")) exprs.initializer() else null
            declarators.add(Declarator(name.text, name.span, init, spanOf(name, ts.previous), dims))
        } while (ts.accept(","))
        return Stmt.LocalVar(type, isFinal, declarators, spanOf(start, ts.previous))
    }

    /** The `[]` pairs written after a variable's name, as in `int a[]`. */
    private fun extraDims(): Int {
        var dims = 0
        while (ts.at("[") && ts.peek(1).isSym("]")) {
            ts.next()
            ts.next()
            dims++
        }
        return dims
    }

    /** Only assignments, `++`/`--`, calls and `new X(...)` may stand alone as a statement. */
    private fun statementExpression(): Expr {
        val first = ts.peek()
        val expr = exprs.expression()
        if (expr is Expr.Assign || expr is Expr.IncDec || expr is Expr.Call || expr is Expr.NewObject) return expr
        throw SyntaxError(
            Messages.unexpected(expr.span, TokenStream.display(first), "a statement"),
            first.start,
            atEof = false,
        )
    }

    private fun condition(): Expr {
        ts.expect("(")
        val expr = exprs.expression()
        ts.expect(")")
        return expr
    }

    private fun ifStatement(): Stmt {
        val start = ts.next()
        val condition = condition()
        val thenBranch = statement()
        val elseBranch = if (ts.accept("else")) statement() else null
        return Stmt.If(condition, thenBranch, elseBranch, spanOf(start, ts.previous))
    }

    private fun switchStatement(): Stmt {
        val start = ts.next()
        val selector = condition()
        ts.expect("{")
        val groups = ArrayList<SwitchGroup>()
        while (!ts.at("}")) {
            if (ts.atEnd) ts.fail("'}'")
            if (!ts.at("case") && !ts.at("default")) ts.fail("'case'")
            val groupStart = ts.peek()
            val labels = ArrayList<SwitchLabel>()
            while (ts.at("case") || ts.at("default")) {
                val labelStart = ts.next()
                if (labelStart.text == "default") {
                    ts.expect(":")
                    labels.add(SwitchLabel(null, spanOf(labelStart, ts.previous)))
                } else {
                    // `case 1, 2:` means the same as two labels.
                    do {
                        val value = exprs.conditional()
                        labels.add(SwitchLabel(value, spanOf(labelStart, value.span)))
                    } while (ts.accept(","))
                    ts.expect(":")
                }
            }
            val body = ArrayList<Stmt>()
            while (!ts.at("case") && !ts.at("default") && !ts.at("}")) {
                if (ts.atEnd) ts.fail("'}'")
                body.add(statement())
            }
            groups.add(SwitchGroup(labels, body, spanOf(groupStart, ts.previous)))
        }
        val close = ts.next()
        return Stmt.Switch(selector, groups, spanOf(start, close))
    }

    private fun whileStatement(): Stmt {
        val start = ts.next()
        val condition = condition()
        val body = statement()
        return Stmt.While(condition, body, spanOf(start, body.span))
    }

    private fun doWhileStatement(): Stmt {
        val start = ts.next()
        val body = statement()
        ts.expect("while")
        val condition = condition()
        ts.expect(";")
        return Stmt.DoWhile(body, condition, spanOf(start, ts.previous))
    }

    /** At the token after `for (`: is this `Type name : values`? */
    private fun startsForEach(): Boolean {
        var k = 0
        if (ts.peek(k).isSym("final")) k++
        val first = ts.peek(k)
        if (first.type == TokType.KEYWORD && first.text in JavaWords.PRIMITIVE_TYPES) {
            k++
        } else if (first.type == TokType.IDENT) {
            k++
            while (ts.peek(k).isSym(".") && ts.peek(k + 1).type == TokType.IDENT) k += 2
            ts.skipTypeArgs(k)?.let { k = it }
            while (ts.peek(k).isSym(".") && ts.peek(k + 1).type == TokType.IDENT) k += 2
        } else {
            return false
        }
        while (ts.peek(k).isSym("[") && ts.peek(k + 1).isSym("]")) k += 2
        return ts.peek(k).type == TokType.IDENT && ts.peek(k + 1).isSym(":")
    }

    private fun forEachStatement(start: JavaToken): Stmt {
        val isFinal = ts.accept("final")
        val type = exprs.type(allowVoid = false)
        val name = ts.expectIdent()
        ts.expect(":")
        val iterable = exprs.expression()
        ts.expect(")")
        val body = statement()
        return Stmt.ForEach(isFinal, type, name.text, name.span, iterable, body, spanOf(start, body.span))
    }

    private fun forStatement(): Stmt {
        val start = ts.next()
        ts.expect("(")
        if (startsForEach()) return forEachStatement(start)
        val init = ArrayList<Stmt>()
        if (!ts.at(";")) {
            if (startsLocalVar()) {
                init.add(localVar())
            } else {
                do {
                    val expr = statementExpression()
                    init.add(Stmt.ExprStmt(expr, expr.span))
                } while (ts.accept(","))
            }
        }
        ts.expect(";")
        val condition = if (ts.at(";")) null else exprs.expression()
        ts.expect(";")
        val update = ArrayList<Expr>()
        if (!ts.at(")")) {
            do {
                update.add(statementExpression())
            } while (ts.accept(","))
        }
        ts.expect(")")
        val body = statement()
        return Stmt.For(init, condition, update, body, spanOf(start, body.span))
    }

    private fun throwStatement(): Stmt {
        val start = ts.next()
        val value = exprs.expression()
        ts.expect(";")
        return Stmt.Throw(value, spanOf(start, ts.previous))
    }

    /** `try { } catch (A | B e) { } finally { }`: at least one `catch` or a `finally` (try-with-resources is never supported). */
    private fun tryStatement(): Stmt {
        val start = ts.next()
        val block = block()
        val catches = ArrayList<CatchClause>()
        while (ts.at("catch")) {
            val keyword = ts.next()
            ts.expect("(")
            ts.accept("final")
            val types = ArrayList<TypeNode>()
            do {
                types.add(exprs.type(allowVoid = false))
            } while (ts.accept("|"))
            val name = ts.expectIdent()
            ts.expect(")")
            val body = block()
            catches.add(CatchClause(types, name.text, name.span, body, keyword.span, spanOf(keyword, ts.previous)))
        }
        var finallyBlock: Stmt.Block? = null
        var finallyKeyword: Span? = null
        if (ts.at("finally")) {
            finallyKeyword = ts.next().span
            finallyBlock = block()
        }
        // A `try` with neither part is not a statement: javac says "'try' without 'catch', 'finally' or resource declarations".
        if (catches.isEmpty() && finallyBlock == null) ts.fail("'catch' or 'finally'")
        return Stmt.Try(block, catches, finallyBlock, start.span, finallyKeyword, spanOf(start, ts.previous))
    }

    private fun returnStatement(): Stmt {
        val start = ts.next()
        val value = if (ts.at(";")) null else exprs.expression()
        ts.expect(";")
        return Stmt.Return(value, spanOf(start, ts.previous))
    }

    private fun jumpStatement(): Stmt {
        val start = ts.next()
        val label = if (ts.peek().type == TokType.IDENT) ts.next().text else null
        ts.expect(";")
        val span = spanOf(start, ts.previous)
        return if (start.text == "break") Stmt.Break(label, span) else Stmt.Continue(label, span)
    }

    private companion object {
        val EXPRESSION_START_OPS = setOf("(", "+", "-", "!", "~", "++", "--")
    }
}
