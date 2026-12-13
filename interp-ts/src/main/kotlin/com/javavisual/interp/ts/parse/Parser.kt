package com.javavisual.interp.ts.parse

import com.javavisual.interp.ts.ast.Declarator
import com.javavisual.interp.ts.ast.Expr
import com.javavisual.interp.ts.ast.Program
import com.javavisual.interp.ts.ast.Stmt
import com.javavisual.interp.ts.ast.TypeNode
import com.javavisual.interp.ts.ast.VarKind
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
    private val toks: List<TsToken> = allTokens.filter { it.type != TokType.COMMENT }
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
                "return" -> error(Messages.returnOutsideFunction(t.span))
                "function" -> unsupported(Features.FUNCTIONS)
                "class" -> unsupported(Features.CLASSES)
                "enum" -> unsupported(Features.ENUMS)
                "import", "export" -> unsupported(Features.MODULES)
                "try" -> unsupported(Features.TRY)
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
                word == "async" && !following.nlBefore && (following.isKeyword("function") || following.type == TokType.IDENT || following.isOp("(")) ->
                    unsupported(Features.ASYNC)
                word == "await" -> unsupported(Features.ASYNC)
                word == "interface" && following.type == TokType.IDENT && !following.nlBefore -> unsupported(Features.INTERFACES)
                word == "type" && following.type == TokType.IDENT && !following.nlBefore -> unsupported(Features.TYPE_ALIASES)
                word == "declare" && following.type != TokType.OP -> unsupported(Features.DECLARE)
                (word == "namespace" || word == "module") && following.type == TokType.IDENT && !following.nlBefore -> unsupported(Features.NAMESPACES)
                word == "abstract" && following.isKeyword("class") -> unsupported(Features.CLASSES)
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
        if (atOp("[") || atOp("{")) unsupported(Features.DESTRUCTURING)
        if (t.type == TokType.OP) error(Messages.declarationExpected(describe(t), t.span))
        val name = identName()
        val type = if (eatOp(":")) typeNode() else null
        val init = if (eatOp("=")) assignment() else null
        return Declarator(name.text, name.span, type, init, spanFrom(start))
    }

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
            if (atOp("[") || atOp("{")) unsupported(Features.DESTRUCTURING)
            val nameTok = identName()
            if (atWord("of")) {
                next()
                val iterable = assignment()
                expectOp(")")
                val body = statement()
                return Stmt.ForOf(kind, Declarator(nameTok.text, nameTok.span, null, null, nameTok.span), iterable, body, spanFrom(start))
            }
            if (atKeyword("in")) unsupported(Features.FOR_IN)
            // An ordinary declaration: read the first declarator again from its name.
            i--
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

    // ---- Types ----

    private fun typeNode(): TypeNode {
        val start = t
        eatOp("|")
        var first = typeAtom()
        if (!atOp("|")) return first
        val members = arrayListOf(first)
        while (eatOp("|")) members.add(typeAtom())
        return TypeNode.Union(members, spanFrom(start))
    }

    private fun typeAtom(): TypeNode {
        val start = t
        val atom: TypeNode = when {
            t.type == TokType.IDENT -> {
                val name = t.text
                when (name) {
                    "number", "string", "boolean", "any", "unknown", "never", "undefined" -> {
                        next()
                        TypeNode.Keyword(name, spanFrom(start))
                    }
                    "bigint" -> unsupported(Features.BIGINT)
                    "symbol" -> unsupported(Features.SYMBOL)
                    "object" -> unsupported(Features.OBJECTS)
                    "keyof", "readonly", "unique" -> unsupported(Features.TYPE_OPERATORS)
                    else -> unsupported(Features.TYPE_NAMES)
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
                "new", "function" -> unsupported(Features.FUNCTION_TYPES)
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
                if (toks.getOrNull(j + 1)?.isOp("=>") == true) unsupported(Features.FUNCTION_TYPES)
                next()
                val inner = typeNode()
                expectOp(")")
                inner
            }
            atOp("[") -> unsupported(Features.ARRAYS)
            atOp("{") -> unsupported(Features.OBJECTS)
            t.type == TokType.TEMPLATE -> unsupported(Features.TYPE_OPERATORS)
            else -> error(Messages.unexpected(describe(t), "a type", t.span))
        }
        if (atOp("[") && !t.nlBefore) unsupported(Features.ARRAYS)
        if (atOp("&")) unsupported(Features.TYPE_OPERATORS)
        if (atOp("<")) unsupported(Features.GENERICS)
        return atom
    }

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
        if (isArrowAhead()) unsupported(Features.ARROWS)
        val left = conditional()
        if (t.type == TokType.OP && t.text in assignOps) {
            val op = t.text
            val target = unwrap(left)
            when (target) {
                is Expr.Ident -> {}
                is Expr.Member, is Expr.Index -> unsupported(Features.PROPERTY_ASSIGN, left.span)
                else -> error(Messages.assignToValue(left.span))
            }
            next()
            val value = assignment()
            return Expr.Assign(op, target, value, join(left.span, value.span))
        }
        return left
    }

    private fun unwrap(e: Expr): Expr = if (e is Expr.Paren) unwrap(e.inner) else e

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
        return after.isOp("=>") || (after.isOp(":") && toks.getOrNull(j + 2)?.let { it.type == TokType.IDENT || it.type == TokType.KEYWORD } == true && lookForArrow(j + 2))
    }

    private fun lookForArrow(from: Int): Boolean {
        var j = from
        while (j < toks.size && toks[j].type != TokType.EOF && !toks[j].isOp(";") && !toks[j].isOp("{") && !toks[j].isOp("}")) {
            if (toks[j].isOp("=>")) return true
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
        if (token.type == TokType.IDENT && token.text == "as" && !token.nlBefore) return 8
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
                "++", "--" -> {
                    next()
                    val operand = unary()
                    val target = unwrap(operand)
                    if (target is Expr.Member || target is Expr.Index) unsupported(Features.PROPERTY_ASSIGN, operand.span)
                    if (target !is Expr.Ident) error(Messages.assignToValue(operand.span))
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
        } else if (atWord("await")) {
            unsupported(Features.ASYNC)
        } else if (atOp("<")) {
            unsupported(Features.GENERICS)
        }
        return postfix()
    }

    private fun postfix(): Expr {
        val expr = callChain()
        if ((atOp("++") || atOp("--")) && !t.nlBefore) {
            val target = unwrap(expr)
            if (target is Expr.Member || target is Expr.Index) unsupported(Features.PROPERTY_ASSIGN, expr.span)
            if (target !is Expr.Ident) error(Messages.assignToValue(expr.span))
            val op = next()
            return Expr.Update(op.text, false, target, join(expr.span, op.span))
        }
        return expr
    }

    private fun callChain(): Expr {
        var expr = primary()
        while (true) {
            when {
                atOp(".") -> {
                    next()
                    if (atOp("#")) unsupported(Features.PRIVATE_NAMES)
                    if (t.type != TokType.IDENT && t.type != TokType.KEYWORD) error(Messages.identifierExpected(describe(t), t.span))
                    val name = next()
                    expr = Expr.Member(expr, name.text, name.span, join(expr.span, name.span))
                }
                atOp("?.") -> unsupported(Features.OPTIONAL_CHAINING)
                atOp("[") -> {
                    next()
                    val index = expression()
                    val close = expectOp("]")
                    expr = Expr.Index(expr, index, join(expr.span, close.span))
                }
                atOp("(") -> {
                    next()
                    val args = ArrayList<Expr>()
                    if (!atOp(")")) {
                        do {
                            if (atOp("...")) unsupported(Features.SPREAD)
                            if (atOp(")")) break
                            args.add(assignment())
                        } while (eatOp(","))
                    }
                    val close = expectOp(")")
                    expr = Expr.Call(expr, args, join(expr.span, close.span))
                }
                t.type == TokType.TEMPLATE && (t.template == TemplatePart.FULL || t.template == TemplatePart.HEAD) && !t.nlBefore ->
                    unsupported(Features.TAGGED_TEMPLATES)
                atOp("!") && !t.nlBefore -> unsupported(Features.NON_NULL)
                else -> return expr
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
                if (token.text == "async" && (peekTok().isKeyword("function") || peekTok().isOp("(") && isArrowAheadFrom(1))) unsupported(Features.ASYNC)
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
                "function" -> unsupported(Features.FUNCTIONS)
                "class" -> unsupported(Features.CLASSES)
                "this" -> unsupported(Features.THIS)
                "super" -> unsupported(Features.CLASSES)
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
                "[" -> unsupported(Features.ARRAYS)
                "{" -> unsupported(Features.OBJECTS)
                "@" -> unsupported(Features.DECORATORS)
                "..." -> unsupported(Features.SPREAD)
                else -> error(Messages.expressionExpected(describe(token), token.span))
            }
            else -> error(Messages.expressionExpected(describe(token), token.span))
        }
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
        if (t.type != TokType.IDENT) unsupported(Features.NEW)
        val name = next()
        if (!atOp("(")) {
            // `new Error` with no brackets is allowed in JavaScript; keep it plain.
            return Expr.New(name.text, emptyList(), spanFrom(start))
        }
        next()
        val args = ArrayList<Expr>()
        if (!atOp(")")) {
            do {
                if (atOp("...")) unsupported(Features.SPREAD)
                if (atOp(")")) break
                args.add(assignment())
            } while (eatOp(","))
        }
        expectOp(")")
        return Expr.New(name.text, args, spanFrom(start))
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
}
