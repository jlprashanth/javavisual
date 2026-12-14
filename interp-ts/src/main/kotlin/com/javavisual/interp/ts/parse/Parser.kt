package com.javavisual.interp.ts.parse

import com.javavisual.interp.ts.ast.ClassDecl
import com.javavisual.interp.ts.ast.ClassField
import com.javavisual.interp.ts.ast.Declarator
import com.javavisual.interp.ts.ast.Expr
import com.javavisual.interp.ts.ast.Func
import com.javavisual.interp.ts.ast.FuncKind
import com.javavisual.interp.ts.ast.ObjProp
import com.javavisual.interp.ts.ast.Param
import com.javavisual.interp.ts.ast.Pat
import com.javavisual.interp.ts.ast.PatElem
import com.javavisual.interp.ts.ast.PatProp
import com.javavisual.interp.ts.ast.Program
import com.javavisual.interp.ts.ast.Stmt
import com.javavisual.interp.ts.ast.TypeMember
import com.javavisual.interp.ts.ast.TypeNode
import com.javavisual.interp.ts.ast.VarKind
import com.javavisual.interp.ts.eval.JsNumber
import com.javavisual.interp.ts.check.Messages
import com.javavisual.interp.ts.feature.Features
import com.javavisual.interp.ts.lex.LexError
import com.javavisual.interp.ts.lex.TemplatePart
import com.javavisual.interp.ts.lex.TokType
import com.javavisual.interp.ts.lex.TsToken
import com.javavisual.trace.Diagnostic
import com.javavisual.trace.Span

/** The first thing wrong with the syntax. [offset] is where in the source; [atEof] when the parser ran out of text. */
internal class SyntaxError(val diagnostic: Diagnostic, val offset: Int, val atEof: Boolean) : Exception(null, null, false, false)

/** The parser met something real but not built yet. Thrown, not returned, because the parser cannot read on after it. */
internal class UnsupportedSyntax(val feature: String, val span: Span) : Exception(null, null, false, false)

internal sealed class ParseResult {
    class Ok(val program: Program) : ParseResult()
    class Failed(val error: SyntaxError) : ParseResult()
    class Unsupported(val diagnostic: Diagnostic) : ParseResult()
}

/** Recursive descent for statements, precedence climbing for expressions. Stops at the first problem. */
internal class Parser(allTokens: List<TsToken>) {
    private val toks: MutableList<TsToken> = allTokens.filter { it.type != TokType.COMMENT }.toMutableList()
    private var i = 0
    private var prevEndLine = 1
    private var prevEndCol = 1
    private var prevEnd = 0

    private val t: TsToken get() = toks[i]

    fun parse(): ParseResult = try {
        for (token in toks) if (token.type == TokType.ERROR) throw lexError(token)
        ParseResult.Ok(program())
    } catch (e: SyntaxError) {
        ParseResult.Failed(e)
    } catch (e: UnsupportedSyntax) {
        ParseResult.Unsupported(Messages.unsupported(e.feature, e.span))
    }

    // ---- Token helpers ----

    private fun peekTok(n: Int = 1): TsToken = toks[minOf(i + n, toks.lastIndex)]

    private fun next(): TsToken {
        val token = toks[i]
        if (token.type != TokType.EOF) i++
        prevEndLine = token.endLine
        prevEndCol = token.endCol
        prevEnd = token.end
        return token
    }

    private fun spanFrom(start: TsToken): Span = Span(start.line, start.col, prevEndLine, prevEndCol)

    private fun spanFrom(start: Span): Span = Span(start.startLine, start.startCol, prevEndLine, prevEndCol)

    private fun join(a: Span, b: Span): Span = Span(a.startLine, a.startCol, b.endLine, b.endCol)

    private fun atOp(op: String) = t.type == TokType.OP && t.text == op

    private fun atKeyword(word: String) = t.type == TokType.KEYWORD && t.text == word

    /** A contextual word such as `let` or `of`: an identifier with that text. */
    private fun atWord(word: String) = t.type == TokType.IDENT && t.text == word

    private fun eatOp(op: String): Boolean {
        if (!atOp(op)) return false
        next()
        return true
    }

    private fun describe(token: TsToken): String = when (token.type) {
        TokType.EOF -> "the end of the program"
        TokType.STRING, TokType.TEMPLATE -> "some text"
        TokType.NUMBER -> "the number ${token.text}"
        else -> "'${token.text}'"
    }

    private fun error(diagnostic: Diagnostic, at: TsToken = t): Nothing = throw SyntaxError(diagnostic, at.start, at.type == TokType.EOF)

    private fun unsupported(feature: String, span: Span = t.span): Nothing = throw UnsupportedSyntax(feature, span)

    private fun lexError(token: TsToken): SyntaxError {
        val span = token.span
        val diagnostic = when (token.error) {
            LexError.UNCLOSED_STRING -> Messages.unclosedString(span)
            LexError.UNCLOSED_TEMPLATE -> Messages.unclosedTemplate(span)
            LexError.UNCLOSED_COMMENT -> Messages.unclosedComment(span)
            LexError.UNCLOSED_REGEX -> Messages.unclosedRegex(span)
            LexError.BAD_ESCAPE -> Messages.badEscape(span)
            LexError.BAD_NUMBER -> Messages.badNumber(span)
            else -> Messages.illegalChar(token.text, span)
        }
        return SyntaxError(diagnostic, token.start, false)
    }

    /** A zero-width place just after the last token read, where tsc reports a missing `;` or `)`. */
    private fun afterPrev(): Span = Span(prevEndLine, prevEndCol, prevEndLine, prevEndCol)

    private fun expectOp(op: String): TsToken {
        if (atOp(op)) return next()
        throw SyntaxError(
            if (t.type == TokType.EOF || t.nlBefore || op == ";") Messages.missing(op, afterPrev()) else Messages.unexpected(describe(t), "'$op'", t.span),
            if (t.type == TokType.EOF || t.nlBefore || op == ";") prevEnd else t.start,
            t.type == TokType.EOF,
        )
    }

    private fun consumeSemicolon() {
        if (eatOp(";")) return
        if (atOp("}") || t.type == TokType.EOF || t.nlBefore) return
        throw SyntaxError(Messages.missing(";", afterPrev()), prevEnd, false)
    }

    private fun identName(): TsToken {
        if (t.type == TokType.IDENT) return next()
        if (t.type == TokType.KEYWORD && t.text !in setOf("true", "false", "null")) {
            // A reserved word where a name is wanted.
            error(Messages.identifierExpected(describe(t), t.span))
        }
        error(Messages.identifierExpected(describe(t), t.span))
    }

    // ---- Program and statements ----

    /** How many function bodies the parser is inside: `return` is only allowed in one. */
    private var functionDepth = 0

    private fun program(): Program {
        val stmts = ArrayList<Stmt>()
        while (t.type != TokType.EOF) stmts.add(statement())
        return Program(stmts, Span(1, 1, maxOf(prevEndLine, 1), prevEndCol))
    }

    private fun statement(): Stmt {
        val start = t
        if (t.type == TokType.OP) {
            when (t.text) {
                "{" -> return block()
                ";" -> {
                    next()
                    return Stmt.Empty(spanFrom(start))
                }
            }
        }
        if (t.type == TokType.KEYWORD) {
            when (t.text) {
                "var" -> return varStatement(VarKind.VAR)
                "const" -> {
                    if (peekTok().isKeyword("enum") || peekTok().text == "enum") unsupported(Features.ENUMS)
                    return varStatement(VarKind.CONST)
                }
                "if" -> return ifStatement()
                "while" -> return whileStatement()
                "do" -> return doWhileStatement()
                "for" -> return forStatement()
                "switch" -> return switchStatement()
                "break", "continue" -> return jump()
                "throw" -> return throwStatement()
                "return" -> return returnStatement()
                "function" -> return functionDeclaration()
                "class" -> return classDeclaration()
                "enum" -> unsupported(Features.ENUMS)
                "import", "export" -> unsupported(Features.MODULES)
                "try" -> return tryStatement()
                "debugger" -> unsupported(Features.DEBUGGER)
                "with" -> unsupported(Features.WITH)
            }
        }
        if (t.type == TokType.IDENT) {
            val word = t.text
            val following = peekTok()
            when {
                word == "let" && (following.type == TokType.IDENT || following.isOp("[") || following.isOp("{") ||
                    (following.type == TokType.KEYWORD && following.text !in setOf("in", "instanceof"))) -> return varStatement(VarKind.LET)
                word == "async" && !following.nlBefore && following.isKeyword("function") -> {
                    next()
                    return functionDeclaration(t)
                }
                word == "interface" && following.type == TokType.IDENT && !following.nlBefore -> return interfaceDeclaration()
                word == "type" && following.type == TokType.IDENT && !following.nlBefore -> return typeAlias()
                word == "declare" && following.type != TokType.OP -> unsupported(Features.DECLARE)
                (word == "namespace" || word == "module") && following.type == TokType.IDENT && !following.nlBefore -> unsupported(Features.NAMESPACES)
                word == "abstract" && following.isKeyword("class") -> unsupported(Features.ABSTRACT)
                following.isOp(":") -> return labeled()
            }
        }
        // An expression statement.
        val expr = expression()
        consumeSemicolon()
        return Stmt.ExprStmt(expr, spanFrom(start))
    }

    private fun block(): Stmt.Block {
        val open = expectOp("{")
        val stmts = ArrayList<Stmt>()
        while (!atOp("}")) {
            if (t.type == TokType.EOF) throw SyntaxError(Messages.braceNeverClosed(open.span), open.start, true)
            stmts.add(statement())
        }
        val close = next()
        return Stmt.Block(stmts, spanFrom(open), close.span)
    }

    private fun labeled(): Stmt {
        val start = t
        val label = next().text
        expectOp(":")
        val body = statement()
        return Stmt.Labeled(label, body, spanFrom(start))
    }

    /** `let`, `const` or `var` with its declarators and the closing `;`. */
    private fun varStatement(kind: VarKind): Stmt {
        val start = t
        next()
        val decls = declarators()
        consumeSemicolon()
        return Stmt.VarDecl(kind, decls, spanFrom(start))
    }

    private fun declarators(): List<Declarator> {
        val list = ArrayList<Declarator>()
        do {
            list.add(declarator())
        } while (eatOp(","))
        return list
    }

    private fun declarator(): Declarator {
        val start = t
        if (t.type == TokType.OP && !atOp("[") && !atOp("{")) error(Messages.declarationExpected(describe(t), t.span))
        val pat = bindingTarget()
        val type = if (eatOp(":")) typeNode() else null
        val init = if (eatOp("=")) assignment() else null
        return Declarator(pat, type, init, spanFrom(start))
    }

    // ---- Binding patterns ----

    /** A name, `{ ... }` or `[ ... ]` that declares variables. */
    private fun bindingTarget(): Pat {
        return when {
            atOp("{") -> objectBinding()
            atOp("[") -> arrayBinding()
            else -> {
                val name = identName()
                Pat.Name(name.text, name.span)
            }
        }
    }

    private fun objectBinding(): Pat {
        val open = next()
        val props = ArrayList<PatProp>()
        var rest: Pat? = null
        while (!atOp("}")) {
            if (t.type == TokType.EOF) throw SyntaxError(Messages.braceNeverClosed(open.span), open.start, true)
            if (atOp("...")) {
                next()
                val name = identName()
                rest = Pat.Name(name.text, name.span)
                eatOp(",")
                break
            }
            var computed: Expr? = null
            val key: TsToken
            if (atOp("[")) {
                next()
                computed = assignment()
                expectOp("]")
                key = toks[i - 1]
            } else if (t.type == TokType.STRING || t.type == TokType.NUMBER) {
                key = next()
            } else if (t.type == TokType.IDENT || t.type == TokType.KEYWORD) {
                key = next()
            } else {
                error(Messages.identifierExpected(describe(t), t.span))
            }
            val keyName = when (key.type) {
                TokType.STRING -> key.value!!
                TokType.NUMBER -> JsNumber.toString(key.number)
                else -> key.text
            }
            val target: Pat
            if (eatOp(":")) {
                target = bindingTarget()
            } else {
                if (key.type != TokType.IDENT) error(Messages.unexpected(describe(t), "':'", t.span))
                target = Pat.Name(key.text, key.span)
            }
            val default = if (eatOp("=")) assignment() else null
            props.add(PatProp(keyName, key.span, computed, target, default))
            if (!atOp("}")) expectOp(",")
        }
        expectOp("}")
        return Pat.ObjectPat(props, rest, spanFrom(open))
    }

    private fun arrayBinding(): Pat {
        val open = next()
        val elements = ArrayList<PatElem?>()
        var rest: Pat? = null
        while (!atOp("]")) {
            if (t.type == TokType.EOF) throw SyntaxError(Messages.missing("]", afterPrev()), prevEnd, true)
            if (atOp(",")) {
                next()
                elements.add(null)
                continue
            }
            if (atOp("...")) {
                next()
                rest = bindingTarget()
                eatOp(",")
                break
            }
            val target = bindingTarget()
            val default = if (eatOp("=")) assignment() else null
            elements.add(PatElem(target, default))
            if (!atOp("]")) expectOp(",")
        }
        expectOp("]")
        return Pat.ArrayPat(elements, rest, spanFrom(open))
    }

    // ---- Statements: control flow ----

    private fun ifStatement(): Stmt {
        val start = next()
        expectOp("(")
        val test = expression()
        expectOp(")")
        val then = statement()
        val orElse = if (atKeyword("else")) {
            next()
            statement()
        } else {
            null
        }
        return Stmt.If(test, then, orElse, spanFrom(start))
    }

    private fun whileStatement(): Stmt {
        val start = next()
        expectOp("(")
        val test = expression()
        expectOp(")")
        val body = statement()
        return Stmt.While(test, body, spanFrom(start))
    }

    private fun doWhileStatement(): Stmt {
        val start = next()
        val body = statement()
        if (!atKeyword("while")) error(Messages.unexpected(describe(t), "'while'", t.span))
        next()
        expectOp("(")
        val test = expression()
        expectOp(")")
        // The `;` after do-while is optional even without a line break.
        eatOp(";")
        return Stmt.DoWhile(body, test, spanFrom(start))
    }

    private fun forStatement(): Stmt {
        val start = next()
        expectOp("(")
        var init: Stmt? = null
        if (atOp(";")) {
            // no init
        } else if (atKeyword("var") || atKeyword("const") || (atWord("let") && peekTok().let { it.type == TokType.IDENT || it.isOp("[") || it.isOp("{") })) {
            val kind = when (t.text) {
                "var" -> VarKind.VAR
                "const" -> VarKind.CONST
                else -> VarKind.LET
            }
            val declStart = next()
            val save = i
            val pat = bindingTarget()
            if (atWord("of")) {
                next()
                val iterable = assignment()
                expectOp(")")
                val body = statement()
                return Stmt.ForOf(kind, Declarator(pat, null, null, pat.span), iterable, body, spanFrom(start))
            }
            if (atKeyword("in")) unsupported(Features.FOR_IN)
            // An ordinary declaration: read the first declarator again from its name.
            i = save
            prevEndLine = declStart.endLine
            prevEndCol = declStart.endCol
            prevEnd = declStart.end
            val decls = declarators()
            init = Stmt.VarDecl(kind, decls, spanFrom(declStart))
        } else {
            val exprStart = t
            val expr = expression()
            if (atWord("of")) unsupported(Features.FOR_OF_EXISTING)
            if (atKeyword("in")) unsupported(Features.FOR_IN)
            init = Stmt.ExprStmt(expr, spanFrom(exprStart))
        }
        expectOp(";")
        val test = if (atOp(";")) null else expression()
        expectOp(";")
        val update = ArrayList<Expr>()
        if (!atOp(")")) {
            do {
                update.add(assignment())
            } while (eatOp(","))
        }
        expectOp(")")
        val body = statement()
        return Stmt.For(init, test, update, body, spanFrom(start))
    }

    private fun switchStatement(): Stmt {
        val start = next()
        expectOp("(")
        val disc = expression()
        expectOp(")")
        val open = expectOp("{")
        val cases = ArrayList<Stmt.Case>()
        while (!atOp("}")) {
            if (t.type == TokType.EOF) throw SyntaxError(Messages.braceNeverClosed(open.span), open.start, true)
            val caseStart = t
            val test: Expr?
            if (atKeyword("case")) {
                next()
                test = expression()
            } else if (atKeyword("default")) {
                next()
                test = null
            } else {
                error(Messages.unexpected(describe(t), "'case' or 'default'", t.span))
            }
            expectOp(":")
            val body = ArrayList<Stmt>()
            while (!atOp("}") && !atKeyword("case") && !atKeyword("default")) {
                if (t.type == TokType.EOF) throw SyntaxError(Messages.braceNeverClosed(open.span), open.start, true)
                body.add(statement())
            }
            cases.add(Stmt.Case(test, body, spanFrom(caseStart)))
        }
        val close = next()
        return Stmt.Switch(disc, cases, spanFrom(start), close.span)
    }

    private fun jump(): Stmt {
        val start = next()
        val label = if (t.type == TokType.IDENT && !t.nlBefore) next().text else null
        consumeSemicolon()
        val span = spanFrom(start)
        return if (start.text == "break") Stmt.Break(label, span) else Stmt.Continue(label, span)
    }

    private fun throwStatement(): Stmt {
        val start = next()
        if (t.nlBefore) error(Messages.expressionExpected("a line break", t.span).let { it })
        val value = expression()
        consumeSemicolon()
        return Stmt.Throw(value, spanFrom(start))
    }

    /** `try { } catch (e) { } finally { }`: at least one of catch and finally. */
    private fun tryStatement(): Stmt {
        val start = next()
        val block = block()
        var param: Pat.Name? = null
        var paramType: TypeNode? = null
        var handler: Stmt.Block? = null
        var finalizer: Stmt.Block? = null
        if (atKeyword("catch")) {
            next()
            if (eatOp("(")) {
                val name = identName()
                param = Pat.Name(name.text, name.span)
                if (eatOp(":")) paramType = typeNode()
                expectOp(")")
            }
            handler = block()
        }
        if (atKeyword("finally")) {
            next()
            finalizer = block()
        }
        if (handler == null && finalizer == null) error(Messages.catchOrFinally(t.span))
        return Stmt.Try(block, param, paramType, handler, finalizer, spanFrom(start))
    }

    private fun returnStatement(): Stmt {
        val start = t
        if (functionDepth == 0) error(Messages.returnOutsideFunction(t.span))
        next()
        val value = if (atOp(";") || atOp("}") || t.type == TokType.EOF || t.nlBefore) null else expression()
        consumeSemicolon()
        return Stmt.Return(value, spanFrom(start))
    }

    // ---- Functions ----

    /** `<T, U extends V = W>`: the names; the constraints and defaults are read and dropped. */
    private fun typeParamsOpt(): List<String> {
        if (!atOp("<")) return emptyList()
        next()
        val names = ArrayList<String>()
        while (true) {
            names.add(identName().text)
            if (atKeyword("extends")) {
                next()
                typeNode()
            }
            if (atOp("=")) {
                next()
                typeNode()
            }
            if (!eatOp(",")) break
        }
        closeAngle()
        return names
    }

    /** `>` that may be the first half of `>>` or `>>>` (`Array<Array<number>>`). */
    private fun closeAngle() {
        when {
            atOp(">") -> next()
            atOp(">>") -> splitAngle(">")
            atOp(">>>") -> splitAngle(">>")
            atOp(">=") -> splitAngle("=")
            else -> error(Messages.unexpected(describe(t), "'>'", t.span))
        }
    }

    private val splits = ArrayList<Pair<Int, TsToken>>()

    private fun splitAngle(rest: String) {
        val token = t
        splits.add(i to token)
        toks[i] = TsToken(TokType.OP, rest, token.start + 1, token.end, token.line, token.col + 1, token.endLine, token.endCol, false)
        prevEndLine = token.line
        prevEndCol = token.col + 1
        prevEnd = token.start + 1
    }

    private fun paramList(): List<Param> {
        expectOp("(")
        val params = ArrayList<Param>()
        while (!atOp(")")) {
            if (t.type == TokType.EOF) throw SyntaxError(Messages.missing(")", afterPrev()), prevEnd, true)
            params.add(param())
            if (!atOp(")")) expectOp(",")
        }
        expectOp(")")
        return params
    }

    private fun param(): Param {
        val start = t
        var access: String? = null
        var readonly = false
        while (t.type == TokType.IDENT && t.text in MODIFIERS && peekTok().let { it.type == TokType.IDENT || it.isOp("{") || it.isOp("[") }) {
            if (t.text == "readonly") readonly = true else access = t.text
            next()
        }
        val rest = eatOp("...")
        if (atKeyword("this")) unsupported(Features.THIS_OUTSIDE_CLASS)
        val pat = bindingTarget()
        val optional = eatOp("?")
        val type = if (eatOp(":")) typeNode() else null
        val default = if (eatOp("=")) assignment() else null
        return Param(pat, type, optional, default, rest, access, readonly, spanFrom(start))
    }

    private fun returnTypeOpt(): TypeNode? {
        if (!atOp(":")) return null
        next()
        val type = typeNode()
        if (atWord("is")) unsupported(Features.TYPE_PREDICATES)
        return type
    }

    /** `{ statements }` of a function: `return` is allowed inside. */
    private fun functionBody(isAsync: Boolean = false): Stmt.Block {
        functionDepth++
        val savedAsync = inAsync
        inAsync = isAsync
        try {
            return block()
        } finally {
            functionDepth--
            inAsync = savedAsync
        }
    }

    /** True while the body of an async function is being read: `await` is an operator there. */
    private var inAsync = false

    private fun functionDeclaration(asyncToken: TsToken? = null): Stmt {
        val start = if (asyncToken != null) asyncToken else next()
        if (asyncToken != null) next()
        if (atOp("*")) unsupported(Features.GENERATORS)
        val name = identName()
        val typeParams = typeParamsOpt()
        val params = paramList()
        val ret = returnTypeOpt()
        if (!atOp("{")) {
            if (atOp(";") || t.nlBefore) unsupported(Features.OVERLOADS, spanFrom(start))
            expectOp("{")
        }
        val body = functionBody(asyncToken != null)
        val func = Func(FuncKind.DECLARATION, name.text, name.span, typeParams, params, ret, body, null, spanFrom(start))
        func.isAsync = asyncToken != null
        return Stmt.FuncDeclaration(func, func.span)
    }

    private fun functionExpression(asyncToken: TsToken? = null): Expr {
        val start = if (asyncToken != null) asyncToken else next()
        if (asyncToken != null) next()
        if (atOp("*")) unsupported(Features.GENERATORS)
        val name = if (t.type == TokType.IDENT) next() else null
        val typeParams = typeParamsOpt()
        val params = paramList()
        val ret = returnTypeOpt()
        val body = functionBody(asyncToken != null)
        val func = Func(FuncKind.EXPRESSION, name?.text, name?.span ?: start.span, typeParams, params, ret, body, null, spanFrom(start))
        func.isAsync = asyncToken != null
        return Expr.FuncExpr(func, func.span)
    }

    private fun arrowFunction(isAsync: Boolean = false): Expr {
        val start = if (isAsync) toks[i - 1] else t
        val params: List<Param>
        if (t.type == TokType.IDENT && peekTok().isOp("=>")) {
            val name = next()
            params = listOf(Param(Pat.Name(name.text, name.span), null, false, null, false, null, false, name.span))
        } else {
            params = paramList()
        }
        val ret = returnTypeOpt()
        val arrow = expectOp("=>")
        val nameSpan = Span(start.line, start.col, arrow.endLine, arrow.endCol)
        val func: Func
        if (atOp("{")) {
            val body = functionBody(isAsync)
            func = Func(FuncKind.ARROW, null, nameSpan, emptyList(), params, ret, body, null, spanFrom(start))
        } else {
            functionDepth++
            val savedAsync = inAsync
            inAsync = isAsync
            val body = try {
                assignment()
            } finally {
                functionDepth--
                inAsync = savedAsync
            }
            func = Func(FuncKind.ARROW, null, nameSpan, emptyList(), params, ret, null, body, spanFrom(start))
        }
        func.isAsync = isAsync
        return Expr.FuncExpr(func, func.span)
    }

    // ---- Interfaces, aliases, classes ----

    private fun interfaceDeclaration(): Stmt {
        val start = next()
        val name = identName()
        val typeParams = typeParamsOpt()
        val extends = ArrayList<TypeNode>()
        if (atKeyword("extends")) {
            next()
            do {
                extends.add(typeAtomWithArgs())
            } while (eatOp(","))
        }
        val members = typeMembers()
        return Stmt.Interface(name.text, name.span, typeParams, extends, members, spanFrom(start))
    }

    private fun typeAlias(): Stmt {
        val start = next()
        val name = identName()
        val typeParams = typeParamsOpt()
        expectOp("=")
        val type = typeNode()
        consumeSemicolon()
        return Stmt.TypeAlias(name.text, name.span, typeParams, type, spanFrom(start))
    }

    private fun classDeclaration(): Stmt {
        val start = next()
        val name = identName()
        val typeParams = typeParamsOpt()
        var superName: Expr.Ident? = null
        if (atKeyword("extends")) {
            next()
            if (t.type != TokType.IDENT) error(Messages.identifierExpected(describe(t), t.span))
            val sup = next()
            if (atOp(".") || atOp("(")) unsupported(Features.EXTEND_BUILTIN, sup.span)
            if (atOp("<")) {
                next()
                typeNode()
                while (eatOp(",")) typeNode()
                closeAngle()
            }
            superName = Expr.Ident(sup.text, sup.span)
        }
        val implements = ArrayList<TypeNode>()
        if (atWord("implements")) {
            next()
            do {
                implements.add(typeAtomWithArgs())
            } while (eatOp(","))
        }
        val open = expectOp("{")
        val fields = ArrayList<ClassField>()
        val methods = ArrayList<Func>()
        val access = HashMap<Func, String>()
        var ctor: Func? = null
        while (!atOp("}")) {
            if (t.type == TokType.EOF) throw SyntaxError(Messages.braceNeverClosed(open.span), open.start, true)
            if (eatOp(";")) continue
            val memberStart = t
            var isStatic = false
            var vis = "public"
            var readonly = false
            while (t.type == TokType.IDENT && t.text in CLASS_MODIFIERS && peekTok().let { n ->
                    !(n.isOp("(") || n.isOp("=") || n.isOp(":") || n.isOp(";") || n.isOp("}") || n.isOp("?") || n.isOp("!") || n.isOp("<")) && !n.nlBefore
                }) {
                when (t.text) {
                    "static" -> isStatic = true
                    "readonly" -> readonly = true
                    "public", "private", "protected" -> vis = t.text
                    "override" -> {}
                    "abstract" -> unsupported(Features.ABSTRACT)
                    "declare" -> unsupported(Features.DECLARE)
                    "accessor" -> unsupported(Features.ACCESSORS)
                }
                next()
            }
            if (atKeyword("static") || (t.type == TokType.IDENT && t.text == "static" && peekTok().isOp("{"))) unsupported(Features.STATIC_BLOCKS)
            if (atOp("@")) unsupported(Features.DECORATORS)
            if (atOp("#")) unsupported(Features.PRIVATE_NAMES)
            if (atOp("*")) unsupported(Features.GENERATORS)
            if (atOp("[")) {
                // `[key: string]: T` or a computed name
                unsupported(Features.COMPUTED_MEMBERS)
            }
            if (t.type == TokType.IDENT && (t.text == "get" || t.text == "set") && peekTok().let { it.type == TokType.IDENT || it.type == TokType.STRING || it.type == TokType.KEYWORD } && !peekTok().nlBefore) {
                unsupported(Features.ACCESSORS)
            }
            var asyncMethod = false
            if (t.type == TokType.IDENT && t.text == "async" && peekTok().let { !it.isOp("(") && !it.isOp("=") && !it.isOp(":") && !it.isOp(";") && !it.isOp("}") && !it.nlBefore }) {
                asyncMethod = true
                next()
                if (atOp("*")) unsupported(Features.GENERATORS)
            }
            val key: TsToken = when (t.type) {
                TokType.IDENT, TokType.KEYWORD, TokType.STRING, TokType.NUMBER -> next()
                else -> error(Messages.unexpected(describe(t), "a member name", t.span))
            }
            val keyName = when (key.type) {
                TokType.STRING -> key.value!!
                TokType.NUMBER -> JsNumber.toString(key.number)
                else -> key.text
            }
            if (atOp("(") || atOp("<")) {
                val typeParamsM = typeParamsOpt()
                val params = paramList()
                val ret = returnTypeOpt()
                if (!atOp("{")) {
                    if (atOp(";") || t.nlBefore) unsupported(Features.OVERLOADS, spanFrom(memberStart))
                    expectOp("{")
                }
                val body = functionBody(asyncMethod)
                val isCtor = !isStatic && key.type == TokType.IDENT && keyName == "constructor"
                val func = Func(if (isCtor) FuncKind.CONSTRUCTOR else FuncKind.METHOD, keyName, key.span, typeParamsM, params, ret, body, null, spanFrom(memberStart))
                func.isStatic = isStatic
                func.isAsync = asyncMethod
                if (isCtor) {
                    if (ctor != null) error(Messages.unexpected("a second constructor", null, key.span))
                    ctor = func
                } else {
                    methods.add(func)
                    access[func] = vis
                }
            } else {
                val optional = eatOp("?")
                val definite = atOp("!") && next().let { true }
                val type = if (eatOp(":")) typeNode() else null
                val init = if (eatOp("=")) assignment() else null
                consumeSemicolon()
                fields.add(ClassField(keyName, key.span, type, init, isStatic, vis, readonly, optional, spanFrom(memberStart), definite))
            }
        }
        val close = next()
        val decl = ClassDecl(name.text, name.span, typeParams, superName, implements, fields, ctor, methods, access, spanFrom(start), close.span)
        ctor?.owner = decl
        methods.forEach { it.owner = decl }
        return Stmt.ClassDeclaration(decl, decl.span)
    }

    // ---- Types ----

    private fun typeNode(): TypeNode {
        val start = t
        eatOp("|")
        val first = typeAtomWithArgs()
        if (!atOp("|")) return first
        val members = arrayListOf(first)
        while (eatOp("|")) members.add(typeAtomWithArgs())
        return TypeNode.Union(members, spanFrom(start))
    }

    /** One type with its postfix `[]` and the checks for the forms that are not built. */
    private fun typeAtomWithArgs(): TypeNode {
        var atom = typeAtom()
        while (atOp("[") && !t.nlBefore) {
            if (!peekTok().isOp("]")) unsupported(Features.TYPE_OPERATORS)
            next()
            next()
            atom = TypeNode.ArrayOf(atom, Span(atom.span.startLine, atom.span.startCol, prevEndLine, prevEndCol))
        }
        if (atOp("&")) unsupported(Features.INTERSECTION)
        if (atKeyword("extends") && false) unsupported(Features.TYPE_OPERATORS)
        return atom
    }

    private fun typeAtom(): TypeNode {
        val start = t
        return when {
            t.type == TokType.IDENT -> {
                val name = t.text
                when (name) {
                    "number", "string", "boolean", "any", "unknown", "never", "undefined", "object" -> {
                        next()
                        TypeNode.Keyword(name, spanFrom(start))
                    }
                    "bigint" -> unsupported(Features.BIGINT)
                    "symbol", "unique" -> unsupported(Features.SYMBOL)
                    "keyof", "infer" -> unsupported(Features.TYPE_OPERATORS)
                    "readonly" -> unsupported(Features.TYPE_OPERATORS)
                    "asserts" -> unsupported(Features.TYPE_PREDICATES)
                    else -> {
                        next()
                        if (atOp(".")) unsupported(Features.NAMESPACES, spanFrom(start))
                        var args: List<TypeNode> = emptyList()
                        if (atOp("<") && !t.nlBefore) {
                            next()
                            val list = ArrayList<TypeNode>()
                            do {
                                list.add(typeNode())
                            } while (eatOp(","))
                            closeAngle()
                            args = list
                        }
                        TypeNode.Named(name, args, spanFrom(start))
                    }
                }
            }
            t.type == TokType.KEYWORD -> when (t.text) {
                "null", "void" -> {
                    next()
                    TypeNode.Keyword(start.text, spanFrom(start))
                }
                "true", "false" -> {
                    next()
                    TypeNode.BoolLit(start.text == "true", spanFrom(start))
                }
                "typeof" -> unsupported(Features.TYPE_OPERATORS)
                "new" -> unsupported(Features.FUNCTION_TYPES)
                "this" -> unsupported(Features.THIS_TYPE)
                else -> error(Messages.unexpected(describe(t), "a type", t.span))
            }
            t.type == TokType.STRING -> {
                next()
                TypeNode.StrLit(start.value!!, spanFrom(start))
            }
            t.type == TokType.NUMBER -> {
                next()
                TypeNode.NumLit(start.number, spanFrom(start))
            }
            atOp("-") && peekTok().type == TokType.NUMBER -> {
                next()
                val n = next()
                TypeNode.NumLit(-n.number, spanFrom(start))
            }
            atOp("<") -> {
                val typeParams = typeParamsOpt()
                funcType(start, typeParams)
            }
            atOp("(") -> {
                // A function type `(a: number) => void`, or a type in brackets.
                var depth = 0
                var j = i
                while (j < toks.size) {
                    if (toks[j].isOp("(")) depth++
                    if (toks[j].isOp(")")) {
                        depth--
                        if (depth == 0) break
                    }
                    if (toks[j].type == TokType.EOF) break
                    j++
                }
                if (toks.getOrNull(j + 1)?.isOp("=>") == true) {
                    funcType(start, emptyList())
                } else {
                    next()
                    val inner = typeNode()
                    expectOp(")")
                    inner
                }
            }
            atOp("[") -> {
                next()
                val elements = ArrayList<TypeNode>()
                while (!atOp("]")) {
                    if (atOp("...")) unsupported(Features.TYPE_OPERATORS)
                    elements.add(typeNode())
                    if (atOp("?")) unsupported(Features.TYPE_OPERATORS)
                    if (atOp(":")) unsupported(Features.TYPE_OPERATORS)
                    if (!atOp("]")) expectOp(",")
                }
                expectOp("]")
                TypeNode.Tuple(elements, spanFrom(start))
            }
            atOp("{") -> {
                val members = typeMembers()
                TypeNode.ObjectType(members, spanFrom(start))
            }
            t.type == TokType.TEMPLATE -> unsupported(Features.TEMPLATE_TYPES)
            else -> error(Messages.unexpected(describe(t), "a type", t.span))
        }
    }

    private fun funcType(start: TsToken, typeParams: List<String>): TypeNode {
        val params = paramList()
        expectOp("=>")
        val ret = typeNode()
        return TypeNode.FuncType(typeParams, params, ret, spanFrom(start))
    }

    /** `{ a: number; b?: string; m(x: number): void; [k: string]: number }` with `;`, `,` or a line break between members. */
    private fun typeMembers(): List<TypeMember> {
        val open = expectOp("{")
        val members = ArrayList<TypeMember>()
        while (!atOp("}")) {
            if (t.type == TokType.EOF) throw SyntaxError(Messages.braceNeverClosed(open.span), open.start, true)
            val start = t
            var readonly = false
            if (atWord("readonly") && peekTok().let { it.type == TokType.IDENT || it.type == TokType.STRING || it.isOp("[") }) {
                readonly = true
                next()
            }
            if (atOp("(") || atOp("<")) unsupported(Features.CALL_SIGNATURES)
            if (atKeyword("new")) unsupported(Features.CALL_SIGNATURES)
            if (atOp("[")) {
                next()
                val keyName = identName()
                expectOp(":")
                val keyType = typeNode()
                expectOp("]")
                expectOp(":")
                val valueType = typeNode()
                members.add(TypeMember(keyName.text, keyName.span, false, readonly, valueType, null, emptyList(), keyType, spanFrom(start)))
            } else {
                val key: TsToken = when (t.type) {
                    TokType.IDENT, TokType.KEYWORD, TokType.STRING, TokType.NUMBER -> next()
                    else -> error(Messages.unexpected(describe(t), "a member name", t.span))
                }
                val keyName = when (key.type) {
                    TokType.STRING -> key.value!!
                    TokType.NUMBER -> JsNumber.toString(key.number)
                    else -> key.text
                }
                val optional = eatOp("?")
                if (atOp("(") || atOp("<")) {
                    val typeParams = typeParamsOpt()
                    val params = paramList()
                    val ret = if (eatOp(":")) typeNode() else TypeNode.Keyword("any", prevSpan())
                    members.add(TypeMember(keyName, key.span, optional, readonly, ret, params, typeParams, null, spanFrom(start)))
                } else {
                    expectOp(":")
                    val type = typeNode()
                    members.add(TypeMember(keyName, key.span, optional, readonly, type, null, emptyList(), null, spanFrom(start)))
                }
            }
            if (!eatOp(";") && !eatOp(",")) {
                if (!atOp("}") && !t.nlBefore) expectOp(";")
            }
        }
        expectOp("}")
        return members
    }

    private fun prevSpan(): Span = Span(prevEndLine, prevEndCol, prevEndLine, prevEndCol)

    // ---- Expressions ----

    /** A full expression, with the comma operator. */
    fun expression(): Expr {
        val first = assignment()
        if (!atOp(",")) return first
        val parts = arrayListOf(first)
        while (eatOp(",")) parts.add(assignment())
        return Expr.Comma(parts, join(first.span, parts.last().span))
    }

    private val assignOps = setOf("=", "+=", "-=", "*=", "/=", "%=", "**=", "<<=", ">>=", ">>>=", "&=", "|=", "^=", "&&=", "||=", "??=")

    private fun assignment(): Expr {
        if (atWord("async") && !peekTok().nlBefore &&
            ((peekTok().type == TokType.IDENT && peekTok(2).isOp("=>")) || (peekTok().isOp("(") && isArrowAheadFrom(1)))
        ) {
            next()
            return arrowFunction(true)
        }
        if (isArrowAhead()) return arrowFunction()
        val left = conditional()
        if (t.type == TokType.OP && t.text in assignOps) {
            val op = t.text
            val target = unwrap(left)
            if ((left is Expr.ArrayLit || left is Expr.ObjectLit) && op == "=") {
                val pat = toPattern(left)
                next()
                val value = assignment()
                return Expr.AssignPattern(pat, value, join(left.span, value.span))
            }
            when (target) {
                is Expr.Ident, is Expr.Member, is Expr.Index -> {}
                is Expr.NonNull -> {}
                else -> error(Messages.assignToValue(left.span))
            }
            next()
            val value = assignment()
            return Expr.Assign(op, target, value, join(left.span, value.span))
        }
        return left
    }

    private fun unwrap(e: Expr): Expr = if (e is Expr.Paren) unwrap(e.inner) else e

    /** Reads an array or object literal as the left side of `=` (destructuring assignment). */
    private fun toPattern(e: Expr): Pat = when (e) {
        is Expr.ArrayLit -> {
            val elements = ArrayList<PatElem?>()
            var rest: Pat? = null
            for ((k, el) in e.elements.withIndex()) {
                if (el is Expr.Spread) {
                    if (k != e.elements.lastIndex) error(Messages.assignToValue(el.span))
                    rest = toPattern(el.inner)
                } else if (el is Expr.Assign && el.op == "=") {
                    elements.add(PatElem(toPattern(el.target), el.value))
                } else {
                    elements.add(PatElem(toPattern(el), null))
                }
            }
            Pat.ArrayPat(elements, rest, e.span)
        }
        is Expr.ObjectLit -> {
            val props = ArrayList<PatProp>()
            var rest: Pat? = null
            for (p in e.props) {
                when (p.kind) {
                    ObjProp.Kind.SPREAD -> rest = toPattern(p.value!!)
                    ObjProp.Kind.SHORTHAND -> props.add(PatProp(p.key, p.keySpan, null, Pat.Target(Expr.Ident(p.key, p.keySpan), p.keySpan), null))
                    ObjProp.Kind.VALUE -> {
                        val v = p.value!!
                        if (v is Expr.Assign && v.op == "=") props.add(PatProp(p.key, p.keySpan, p.computed, toPattern(v.target), v.value))
                        else props.add(PatProp(p.key, p.keySpan, p.computed, toPattern(v), null))
                    }
                    ObjProp.Kind.METHOD -> error(Messages.assignToValue(p.span))
                }
            }
            Pat.ObjectPat(props, rest, e.span)
        }
        is Expr.Paren -> error(Messages.assignToValue(e.span))
        is Expr.Ident, is Expr.Member, is Expr.Index -> Pat.Target(e, e.span)
        else -> error(Messages.assignToValue(e.span))
    }

    /** `(a, b) =>`, `(a): number =>` or `x =>` starts an arrow function. */
    private fun isArrowAhead(): Boolean {
        if (t.type == TokType.IDENT && peekTok().isOp("=>")) return true
        if (!atOp("(")) return false
        var depth = 0
        var j = i
        while (j < toks.size) {
            val token = toks[j]
            if (token.isOp("(") || token.isOp("[") || token.isOp("{")) depth++
            if (token.isOp(")") || token.isOp("]") || token.isOp("}")) {
                depth--
                if (depth == 0) break
            }
            if (token.type == TokType.EOF) return false
            j++
        }
        val after = toks.getOrNull(j + 1) ?: return false
        return after.isOp("=>") || (after.isOp(":") && toks.getOrNull(j + 2)?.let { it.type == TokType.IDENT || it.type == TokType.KEYWORD || it.isOp("{") || it.isOp("[") || it.isOp("(") } == true && lookForArrow(j + 2))
    }

    private fun lookForArrow(from: Int): Boolean {
        var j = from
        var depth = 0
        while (j < toks.size && toks[j].type != TokType.EOF && !toks[j].isOp(";")) {
            val token = toks[j]
            if (token.isOp("{") || token.isOp("(") || token.isOp("[")) depth++
            if (token.isOp("}") || token.isOp(")") || token.isOp("]")) {
                depth--
                if (depth < 0) return false
            }
            if (token.isOp("=>") && depth == 0) return true
            if (token.isOp("{") && depth == 1 && toks[j - 1].isOp(")")) return false
            j++
        }
        return false
    }

    private fun conditional(): Expr {
        val test = binary(0)
        if (!atOp("?")) return test
        next()
        val then = assignment()
        expectOp(":")
        val orElse = assignment()
        return Expr.Cond(test, then, orElse, join(test.span, orElse.span))
    }

    private fun precedence(token: TsToken): Int {
        if (token.type == TokType.KEYWORD) return if (token.text == "instanceof" || token.text == "in") 8 else -1
        if (token.type == TokType.IDENT && (token.text == "as" || token.text == "satisfies") && !token.nlBefore) return 8
        if (token.type != TokType.OP) return -1
        return when (token.text) {
            "??" -> 1
            "||" -> 2
            "&&" -> 3
            "|" -> 4
            "^" -> 5
            "&" -> 6
            "==", "!=", "===", "!==" -> 7
            "<", ">", "<=", ">=" -> 8
            "<<", ">>", ">>>" -> 9
            "+", "-" -> 10
            "*", "/", "%" -> 11
            "**" -> 12
            else -> -1
        }
    }

    private fun binary(minPrec: Int): Expr {
        var left = unary()
        while (true) {
            val prec = precedence(t)
            if (prec < 0 || prec < minPrec || prec == 0) return left
            val opTok = t
            if (opTok.type == TokType.KEYWORD) unsupported(if (opTok.text == "in") Features.IN_OPERATOR else Features.INSTANCEOF)
            if (opTok.type == TokType.IDENT) {
                if (opTok.text == "satisfies") unsupported(Features.SATISFIES)
                // `expr as type`
                next()
                if (atKeyword("const") || atWord("const")) unsupported(Features.AS_CONST)
                val type = typeNode()
                left = Expr.As(left, type, join(left.span, type.span))
                continue
            }
            next()
            // `**` is right associative; everything else is left associative.
            val right = if (opTok.text == "**") binary(prec) else binary(prec + 1)
            if (opTok.text == "**" && left is Expr.Unary) error(Messages.exponentOfUnary(left.span))
            left = Expr.Binary(opTok.text, left, right, opTok.span, join(left.span, right.span))
        }
    }

    private fun unary(): Expr {
        val start = t
        if (t.type == TokType.OP) {
            when (t.text) {
                "!", "~", "+", "-" -> {
                    next()
                    val operand = unary()
                    return Expr.Unary(start.text, operand, spanFrom(start))
                }
                "<" -> unsupported(Features.GENERICS)
                "++", "--" -> {
                    next()
                    val operand = unary()
                    val target = unwrap(operand)
                    if (target !is Expr.Ident && target !is Expr.Member && target !is Expr.Index) error(Messages.assignToValue(operand.span))
                    return Expr.Update(start.text, true, target, spanFrom(start))
                }
            }
        } else if (t.type == TokType.KEYWORD) {
            when (t.text) {
                "typeof", "void" -> {
                    next()
                    val operand = unary()
                    return Expr.Unary(start.text, operand, spanFrom(start))
                }
                "delete" -> unsupported(Features.DELETE)
            }
        } else if (atWord("await") && (inAsync || awaitOperatorFollows())) {
            next()
            val operand = unary()
            val node = Expr.Await(operand, spanFrom(start))
            node.misplaced = !inAsync
            return node
        } else if (atOp("<")) {
            unsupported(Features.GENERICS)
        }
        return postfix()
    }

    /** Outside an async function `await` is a name, unless an expression follows on the same line (then it is a misplaced `await`). */
    private fun awaitOperatorFollows(): Boolean {
        val n = peekTok()
        if (n.nlBefore) return false
        return when (n.type) {
            TokType.IDENT, TokType.NUMBER, TokType.STRING, TokType.TEMPLATE -> true
            TokType.KEYWORD -> n.text in setOf("new", "this", "true", "false", "null", "function", "typeof", "void", "super")
            TokType.OP -> n.text == "(" || n.text == "[" || n.text == "!" || n.text == "-" && false
            else -> false
        }
    }

    private fun postfix(): Expr {
        val expr = callChain()
        if ((atOp("++") || atOp("--")) && !t.nlBefore) {
            val target = unwrap(expr)
            if (target !is Expr.Ident && target !is Expr.Member && target !is Expr.Index) error(Messages.assignToValue(expr.span))
            val op = next()
            return Expr.Update(op.text, false, target, join(expr.span, op.span))
        }
        return expr
    }

    /** Arguments of a call or `new`: `(a, ...b, c)`; the opening bracket is already read. */
    private fun arguments(): List<Expr> {
        val args = ArrayList<Expr>()
        if (!atOp(")")) {
            do {
                if (atOp(")")) break
                args.add(if (atOp("...")) spread() else assignment())
            } while (eatOp(","))
        }
        return args
    }

    private fun spread(): Expr {
        val start = next()
        val inner = assignment()
        return Expr.Spread(inner, spanFrom(start))
    }

    /** Tries `<Type, Type>` followed by `(`: type arguments of a call. Puts the tokens back when it does not fit. */
    private fun tryTypeArguments(): Boolean = tryTypeArgumentList() != null

    private fun tryTypeArgumentList(): List<TypeNode>? {
        if (!atOp("<")) return null
        val save = i
        val mark = splits.size
        val pl = prevEndLine
        val pc = prevEndCol
        val pe = prevEnd
        try {
            next()
            val found = ArrayList<TypeNode>()
            do {
                found.add(typeNode())
            } while (eatOp(","))
            closeAngle()
            if (atOp("(")) return found
        } catch (e: SyntaxError) {
        } catch (e: UnsupportedSyntax) {
        }
        while (splits.size > mark) {
            val (index, token) = splits.removeAt(splits.lastIndex)
            toks[index] = token
        }
        i = save
        prevEndLine = pl
        prevEndCol = pc
        prevEnd = pe
        return null
    }

    private fun callChain(): Expr {
        var expr = primary()
        var optionalSeen = false
        while (true) {
            when {
                atOp(".") -> {
                    next()
                    if (atOp("#")) unsupported(Features.PRIVATE_NAMES)
                    if (t.type != TokType.IDENT && t.type != TokType.KEYWORD) error(Messages.identifierExpected(describe(t), t.span))
                    val name = next()
                    expr = Expr.Member(expr, name.text, name.span, false, join(expr.span, name.span))
                }
                atOp("?.") -> {
                    next()
                    optionalSeen = true
                    when {
                        atOp("(") -> {
                            next()
                            val args = arguments()
                            val close = expectOp(")")
                            expr = Expr.Call(expr, args, true, join(expr.span, close.span))
                        }
                        atOp("[") -> {
                            next()
                            val index = expression()
                            val close = expectOp("]")
                            expr = Expr.Index(expr, index, true, join(expr.span, close.span))
                        }
                        else -> {
                            if (atOp("#")) unsupported(Features.PRIVATE_NAMES)
                            if (t.type != TokType.IDENT && t.type != TokType.KEYWORD) error(Messages.identifierExpected(describe(t), t.span))
                            val name = next()
                            expr = Expr.Member(expr, name.text, name.span, true, join(expr.span, name.span))
                        }
                    }
                }
                atOp("[") -> {
                    next()
                    val index = expression()
                    val close = expectOp("]")
                    expr = Expr.Index(expr, index, false, join(expr.span, close.span))
                }
                atOp("(") -> {
                    next()
                    val args = arguments()
                    val close = expectOp(")")
                    expr = Expr.Call(expr, args, false, join(expr.span, close.span))
                }
                atOp("<") && (expr is Expr.Ident || expr is Expr.Member) && tryTypeArguments() -> {}
                t.type == TokType.TEMPLATE && (t.template == TemplatePart.FULL || t.template == TemplatePart.HEAD) && !t.nlBefore ->
                    unsupported(Features.TAGGED_TEMPLATES)
                atOp("!") && !t.nlBefore -> {
                    val bang = next()
                    expr = Expr.NonNull(expr, join(expr.span, bang.span))
                }
                else -> return if (optionalSeen) Expr.OptChain(expr, expr.span) else expr
            }
        }
    }

    private fun primary(): Expr {
        val token = t
        when (token.type) {
            TokType.NUMBER -> {
                next()
                return Expr.Num(token.number, token.span)
            }
            TokType.STRING -> {
                next()
                return Expr.Str(token.value!!, token.span)
            }
            TokType.TEMPLATE -> return template()
            TokType.BIGINT -> unsupported(Features.BIGINT)
            TokType.REGEX -> unsupported(Features.REGEX)
            TokType.IDENT -> {
                if (token.text == "async" && peekTok().isKeyword("function") && !peekTok().nlBefore) return functionExpression(token)
                next()
                return Expr.Ident(token.text, token.span)
            }
            TokType.KEYWORD -> when (token.text) {
                "true", "false" -> {
                    next()
                    return Expr.Bool(token.text == "true", token.span)
                }
                "null" -> {
                    next()
                    return Expr.Null(token.span)
                }
                "new" -> return newExpression()
                "function" -> return functionExpression()
                "class" -> unsupported(Features.CLASS_EXPRESSIONS)
                "this" -> {
                    next()
                    return Expr.This(token.span)
                }
                "super" -> {
                    next()
                    if (!atOp("(") && !atOp(".")) error(Messages.unexpected(describe(t), "'.' or '('", t.span))
                    return Expr.Super(token.span)
                }
                "import" -> unsupported(Features.MODULES)
                else -> error(Messages.expressionExpected(describe(token), token.span))
            }
            TokType.OP -> when (token.text) {
                "(" -> {
                    next()
                    val inner = expression()
                    expectOp(")")
                    return Expr.Paren(inner, spanFrom(token))
                }
                "[" -> return arrayLiteral()
                "{" -> return objectLiteral()
                "@" -> unsupported(Features.DECORATORS)
                "..." -> error(Messages.expressionExpected(describe(token), token.span))
                else -> error(Messages.expressionExpected(describe(token), token.span))
            }
            else -> error(Messages.expressionExpected(describe(token), token.span))
        }
    }

    private fun arrayLiteral(): Expr {
        val open = next()
        val elements = ArrayList<Expr>()
        while (!atOp("]")) {
            if (t.type == TokType.EOF) throw SyntaxError(Messages.missing("]", afterPrev()), prevEnd, true)
            if (atOp(",")) unsupported(Features.ARRAY_HOLES)
            elements.add(if (atOp("...")) spread() else assignment())
            if (!atOp("]")) expectOp(",")
        }
        expectOp("]")
        return Expr.ArrayLit(elements, spanFrom(open))
    }

    private fun objectLiteral(): Expr {
        val open = next()
        val props = ArrayList<ObjProp>()
        while (!atOp("}")) {
            if (t.type == TokType.EOF) throw SyntaxError(Messages.braceNeverClosed(open.span), open.start, true)
            val start = t
            if (atOp("...")) {
                next()
                val inner = assignment()
                props.add(ObjProp(ObjProp.Kind.SPREAD, "", start.span, null, inner, spanFrom(start)))
            } else {
                if (atOp("*")) unsupported(Features.GENERATORS)
                if (t.type == TokType.IDENT && (t.text == "get" || t.text == "set") && peekTok().let { it.type == TokType.IDENT || it.type == TokType.STRING || it.type == TokType.KEYWORD || it.type == TokType.NUMBER } && !peekTok().nlBefore) {
                    unsupported(Features.ACCESSORS)
                }
                var asyncMethod = false
                if (t.type == TokType.IDENT && t.text == "async" && peekTok().let { !it.isOp("(") && !it.isOp(":") && !it.isOp(",") && !it.isOp("}") && !it.nlBefore }) {
                    asyncMethod = true
                    next()
                    if (atOp("*")) unsupported(Features.GENERATORS)
                }
                var computed: Expr? = null
                val key: TsToken
                if (atOp("[")) {
                    next()
                    computed = assignment()
                    expectOp("]")
                    key = toks[i - 1]
                } else if (t.type == TokType.IDENT || t.type == TokType.KEYWORD || t.type == TokType.STRING || t.type == TokType.NUMBER) {
                    key = next()
                } else {
                    error(Messages.unexpected(describe(t), "a property name", t.span))
                }
                val keyName = when (key.type) {
                    TokType.STRING -> key.value!!
                    TokType.NUMBER -> JsNumber.toString(key.number)
                    else -> key.text
                }
                when {
                    atOp("(") || atOp("<") -> {
                        val typeParams = typeParamsOpt()
                        val params = paramList()
                        val ret = returnTypeOpt()
                        val body = functionBody(asyncMethod)
                        val func = Func(FuncKind.METHOD, keyName, key.span, typeParams, params, ret, body, null, spanFrom(start))
                        func.isAsync = asyncMethod
                        props.add(ObjProp(ObjProp.Kind.METHOD, keyName, key.span, computed, Expr.FuncExpr(func, func.span), spanFrom(start)))
                    }
                    atOp(":") -> {
                        next()
                        val value = assignment()
                        props.add(ObjProp(ObjProp.Kind.VALUE, keyName, key.span, computed, value, spanFrom(start)))
                    }
                    key.type == TokType.IDENT && computed == null -> {
                        props.add(ObjProp(ObjProp.Kind.SHORTHAND, keyName, key.span, null, Expr.Ident(key.text, key.span), spanFrom(start)))
                    }
                    else -> error(Messages.unexpected(describe(t), "':'", t.span))
                }
            }
            if (!atOp("}")) expectOp(",")
        }
        expectOp("}")
        return Expr.ObjectLit(props, spanFrom(open))
    }

    private fun isArrowAheadFrom(offset: Int): Boolean {
        val save = i
        i += offset
        val result = isArrowAhead()
        i = save
        return result
    }

    private fun newExpression(): Expr {
        val start = next()
        if (t.type != TokType.IDENT) unsupported(Features.NEW_UNSUPPORTED)
        val name = next()
        if (atOp(".")) unsupported(Features.NAMESPACED_NEW)
        val callee = Expr.Ident(name.text, name.span)
        var typeArgs: List<TypeNode> = emptyList()
        if (atOp("<")) {
            // `new Box<number>(1)`: the type arguments are kept for the checker and erased.
            val found = tryTypeArgumentList()
            if (found == null) unsupported(Features.GENERICS)
            typeArgs = found
        }
        if (!atOp("(")) {
            // `new Error` with no brackets is allowed in JavaScript; keep it plain.
            return Expr.New(callee, emptyList(), spanFrom(start)).also { it.typeArgs = typeArgs }
        }
        next()
        val args = arguments()
        expectOp(")")
        return Expr.New(callee, args, spanFrom(start)).also { it.typeArgs = typeArgs }
    }

    private fun template(): Expr {
        val start = t
        val quasis = ArrayList<String>()
        val exprs = ArrayList<Expr>()
        if (t.template == TemplatePart.FULL) {
            next()
            quasis.add(start.value!!)
            return Expr.Template(quasis, exprs, spanFrom(start))
        }
        quasis.add(next().value!!)
        while (true) {
            exprs.add(expression())
            if (t.type != TokType.TEMPLATE || (t.template != TemplatePart.MIDDLE && t.template != TemplatePart.TAIL)) {
                error(Messages.unexpected(describe(t), "'}'", t.span))
            }
            val piece = next()
            quasis.add(piece.value!!)
            if (piece.template == TemplatePart.TAIL) break
        }
        return Expr.Template(quasis, exprs, spanFrom(start))
    }

    private companion object {
        val MODIFIERS = setOf("public", "private", "protected", "readonly")
        val CLASS_MODIFIERS = setOf("public", "private", "protected", "readonly", "static", "override", "abstract", "declare", "accessor")
    }
}
