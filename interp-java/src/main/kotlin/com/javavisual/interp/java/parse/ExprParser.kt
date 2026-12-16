package com.javavisual.interp.java.parse

import com.javavisual.interp.java.ast.ClassDecl
import com.javavisual.interp.java.ast.Expr
import com.javavisual.interp.java.ast.LambdaParam
import com.javavisual.interp.java.ast.LiteralKind
import com.javavisual.interp.java.ast.Stmt
import com.javavisual.interp.java.ast.TypeNode
import com.javavisual.interp.java.lex.JavaToken
import com.javavisual.interp.java.lex.JavaWords
import com.javavisual.interp.java.lex.TokType

/** Expressions, by precedence climbing. Also parses written types, which casts need. */
internal class ExprParser(private val ts: TokenStream) {
    /** Parses a `{ ... }` block (the statement parser's): the body of a lambda. */
    lateinit var blockHook: () -> Stmt.Block

    /** Parses the `{ ... }` body of `new Rule() { ... }` (J11a) into a class of its own: given the type written after `new`. */
    lateinit var anonymousHook: (TypeNode) -> ClassDecl

    fun expression(): Expr = assignment()

    /** An expression that is not an assignment: what a `case` label holds. */
    fun conditional(): Expr {
        val condition = binary(0)
        if (!ts.accept("?")) return condition
        val whenTrue = expression()
        ts.expect(":")
        val whenFalse = conditional()
        return Expr.Conditional(condition, whenTrue, whenFalse, spanOf(condition.span, whenFalse.span))
    }

    /** What follows `=` in a declaration: an expression, or the `{...}` list of an array (J6). */
    fun initializer(): Expr = if (ts.at("{")) arrayInit() else expression()

    /** `{1, 2, 3}`, with lists inside for an array of arrays. A comma after the last element is allowed. */
    fun arrayInit(): Expr.ArrayInit {
        val open = ts.expect("{")
        val elements = ArrayList<Expr>()
        while (!ts.at("}")) {
            elements.add(initializer())
            if (!ts.accept(",")) break
        }
        val close = ts.expect("}")
        return Expr.ArrayInit(elements, spanOf(open, close))
    }

    fun type(allowVoid: Boolean): TypeNode {
        val first = ts.peek()
        val name = when {
            first.type == TokType.KEYWORD && first.text in JavaWords.PRIMITIVE_TYPES -> ts.next().text
            first.type == TokType.KEYWORD && first.text == "void" && allowVoid -> ts.next().text
            first.type == TokType.IDENT -> {
                val sb = StringBuilder(ts.next().text)
                while (ts.at(".") && ts.peek(1).type == TokType.IDENT) {
                    ts.next()
                    sb.append('.').append(ts.next().text)
                }
                sb.toString()
            }
            else -> ts.fail("a type")
        }
        // `List<Integer>`, `Map.Entry<String, List<Integer>>`: type arguments (J9a). `<>` is the diamond of a `new`.
        var args = emptyList<TypeNode>()
        var diamond = false
        if (first.type == TokType.IDENT && ts.at("<") && ts.skipTypeArgs(0) != null) {
            val parsed = typeArguments()
            args = parsed.first
            diamond = parsed.second
        }
        var dims = 0
        while (ts.at("[") && ts.peek(1).isSym("]")) {
            ts.next()
            ts.next()
            dims++
        }
        return TypeNode(name, dims, spanOf(first, ts.previous), args, diamond)
    }

    /** `<Integer>`, `<String, List<Integer>>` or `<>`: the arguments, and whether it was the diamond. */
    private fun typeArguments(): Pair<List<TypeNode>, Boolean> {
        ts.expect("<")
        if (ts.at(">")) {
            ts.next()
            return emptyList<TypeNode>() to true
        }
        val args = ArrayList<TypeNode>()
        do {
            // `?`, `? extends X` and `? super X` are kept as the name `?`: the checker says they are not supported yet.
            if (ts.at("?")) {
                val q = ts.next()
                if (ts.at("extends") || ts.at("super")) {
                    ts.next()
                    type(allowVoid = false)
                }
                args.add(TypeNode("?", 0, spanOf(q, ts.previous)))
            } else {
                args.add(type(allowVoid = false))
            }
        } while (ts.accept(","))
        ts.expectCloseAngle()
        return args to false
    }

    private fun assignment(): Expr {
        val target = conditional()
        val op = ts.peek()
        if (op.type != TokType.OP || op.text !in ASSIGN_OPS) return target
        ts.next()
        val value = assignment()
        return Expr.Assign(op.text, target, value, op.span, spanOf(target.span, value.span))
    }

    private fun binary(minPrecedence: Int): Expr {
        var left = unary()
        while (true) {
            val op = ts.peek()
            if (op.type == TokType.KEYWORD && op.text == "instanceof") {
                if (RELATIONAL < minPrecedence) break
                ts.next()
                val type = type(allowVoid = false)
                left = Expr.InstanceOf(left, type, spanOf(left.span, type.span))
                continue
            }
            val precedence = (if (op.type == TokType.OP) PRECEDENCE[op.text] else null) ?: break
            if (precedence < minPrecedence) break
            ts.next()
            val right = binary(precedence + 1)
            left = Expr.Binary(op.text, left, right, op.span, spanOf(left.span, right.span))
        }
        return left
    }

    private fun unary(): Expr {
        val token = ts.peek()
        if (token.type == TokType.OP) {
            when (token.text) {
                "+", "-", "!", "~" -> {
                    ts.next()
                    val operand = unary()
                    return Expr.Unary(token.text, operand, spanOf(token, operand.span))
                }
                "++", "--" -> {
                    ts.next()
                    val target = unary()
                    return Expr.IncDec(token.text, prefix = true, target, spanOf(token, target.span))
                }
                "(" -> if (!startsLambda() && startsCast()) {
                    ts.next()
                    val type = type(allowVoid = false)
                    ts.expect(")")
                    val operand = unary()
                    return Expr.Cast(type, operand, spanOf(token, operand.span))
                }
            }
        }
        return postfix()
    }

    /** At `(`: is this `(type) value` rather than a parenthesized expression? */
    private fun startsCast(): Boolean {
        val inside = ts.peek(1)
        if (inside.type == TokType.KEYWORD && inside.text in JavaWords.PRIMITIVE_TYPES) return true
        if (inside.type != TokType.IDENT) return false
        // `(List<Integer>) x`: type arguments in a cast (the checker says casts to a collection are not supported yet).
        val close = if (ts.peek(2).isSym("<")) ts.skipTypeArgs(2) ?: return false else 2
        if (!ts.peek(close).isSym(")")) return false
        // `(Name) x` is a cast only when what follows could not continue an expression.
        val after = ts.peek(close + 1)
        return when (after.type) {
            TokType.IDENT, TokType.INT, TokType.LONG, TokType.FLOAT, TokType.DOUBLE,
            TokType.CHAR, TokType.STRING, TokType.TEXT_BLOCK -> true
            TokType.KEYWORD -> after.text in CAST_FOLLOW_KEYWORDS
            TokType.OP -> after.text == "(" || after.text == "!" || after.text == "~"
            else -> false
        }
    }

    private fun postfix(): Expr {
        var expr = primary()
        while (true) {
            val token = ts.peek()
            if (token.type != TokType.OP) break
            when (token.text) {
                "." -> {
                    ts.next()
                    // `Shape.super.describe()`: the default method of a named interface.
                    if (ts.at("super") && expr is Expr.Name) {
                        val keyword = ts.next()
                        expr = Expr.Super(expr.name, spanOf(expr.span, keyword))
                        continue
                    }
                    val name = ts.expectIdent()
                    expr = if (ts.at("(")) {
                        val args = arguments()
                        Expr.Call(expr, name.text, name.span, args, spanOf(expr.span, ts.previous))
                    } else {
                        Expr.Select(expr, name.text, name.span, spanOf(expr.span, name))
                    }
                }
                "[" -> {
                    ts.next()
                    val index = expression()
                    val close = ts.expect("]")
                    expr = Expr.Index(expr, index, spanOf(expr.span, close))
                }
                "++", "--" -> {
                    ts.next()
                    expr = Expr.IncDec(token.text, prefix = false, expr, spanOf(expr.span, token))
                }
                "::" -> {
                    ts.next()
                    val name = if (ts.at("new")) ts.next() else ts.expectIdent()
                    expr = Expr.MethodRef(expr, name.text, spanOf(expr.span, name))
                }
                else -> break
            }
        }
        return expr
    }

    private fun primary(): Expr {
        val token = ts.peek()
        return when (token.type) {
            TokType.INT -> literal(LiteralKind.INT)
            TokType.LONG -> literal(LiteralKind.LONG)
            TokType.FLOAT -> literal(LiteralKind.FLOAT)
            TokType.DOUBLE -> literal(LiteralKind.DOUBLE)
            TokType.CHAR -> literal(LiteralKind.CHAR)
            TokType.STRING -> literal(LiteralKind.STRING)
            TokType.KEYWORD -> when (token.text) {
                "true", "false" -> literal(LiteralKind.BOOLEAN)
                "null" -> literal(LiteralKind.NULL)
                "this" -> Expr.This(ts.next().span)
                "super" -> Expr.Super(null, ts.next().span)
                "new" -> if (isObjectCreation()) newObject() else newArray()
                else -> ts.fail("a value")
            }
            TokType.IDENT -> {
                if (ts.peek(1).isSym("->")) return lambda()
                ts.next()
                if (ts.at("(")) {
                    val args = arguments()
                    Expr.Call(null, token.text, token.span, args, spanOf(token, ts.previous))
                } else {
                    Expr.Name(token.text, token.span)
                }
            }
            TokType.OP -> {
                if (token.text != "(") ts.fail("a value")
                if (startsLambda()) return lambda()
                ts.next()
                val inner = expression()
                val close = ts.expect(")")
                Expr.Paren(inner, spanOf(token, close))
            }
            else -> ts.fail("a value")
        }
    }

    /** At `(`: does the matching `)` come before `->`? Then this is the parameter list of a lambda. */
    private fun startsLambda(): Boolean {
        if (!ts.at("(")) return false
        var depth = 0
        var k = 0
        while (true) {
            val t = ts.peek(k)
            if (t.type == TokType.EOF) return false
            if (t.isSym("(")) depth++
            if (t.isSym(")")) {
                depth--
                if (depth == 0) return ts.peek(k + 1).isSym("->")
            }
            k++
        }
    }

    /** `n -> body`, `(a, b) -> body`, `() -> body`, `(int a, int b) -> body`: the body is an expression or a block (J11a). */
    private fun lambda(): Expr {
        val first = ts.peek()
        val params = ArrayList<LambdaParam>()
        if (first.type == TokType.IDENT) {
            ts.next()
            params.add(LambdaParam(null, first.text, first.span))
        } else {
            ts.expect("(")
            if (!ts.at(")")) {
                do {
                    val start = ts.peek()
                    // `(a, b)` names only; `(int a, String b)` gives the type first.
                    if (start.type == TokType.IDENT && (ts.peek(1).isSym(",") || ts.peek(1).isSym(")"))) {
                        ts.next()
                        params.add(LambdaParam(null, start.text, start.span))
                    } else {
                        ts.accept("final")
                        val type = type(allowVoid = false)
                        val name = ts.expectIdent()
                        params.add(LambdaParam(type, name.text, spanOf(start, name)))
                    }
                } while (ts.accept(","))
            }
            ts.expect(")")
        }
        val paramsSpan = spanOf(first, ts.previous)
        ts.expect("->")
        return if (ts.at("{")) {
            val block = blockHook()
            Expr.Lambda(params, null, block, paramsSpan, spanOf(first, block.span))
        } else {
            val body = expression()
            Expr.Lambda(params, body, null, paramsSpan, spanOf(first, body.span))
        }
    }

    /** At `new`: is this `new Name(` (a library class) rather than an array? */
    private fun isObjectCreation(): Boolean {
        var i = 1
        if (ts.peek(i).type != TokType.IDENT) return false
        while (ts.peek(i + 1).isSym(".") && ts.peek(i + 2).type == TokType.IDENT) i += 2
        val after = if (ts.peek(i + 1).isSym("<")) ts.skipTypeArgs(i + 1) ?: return false else i + 1
        return ts.peek(after).isSym("(")
    }

    /** `new String("hi")`, `new StringBuilder()`: the checker decides which classes exist. */
    private fun newObject(): Expr {
        val newToken = ts.next()
        val first = ts.next()
        val sb = StringBuilder(first.text)
        while (ts.at(".") && ts.peek(1).type == TokType.IDENT) {
            ts.next()
            sb.append('.').append(ts.next().text)
        }
        val nameSpan = spanOf(first, ts.previous)
        // `new ArrayList<Integer>()` and `new ArrayList<>()` (J9a).
        var typeArgs = emptyList<TypeNode>()
        var diamond = false
        if (ts.at("<") && ts.skipTypeArgs(0) != null) {
            val parsed = typeArguments()
            typeArgs = parsed.first
            diamond = parsed.second
        }
        val args = arguments()
        // `new Rule() { ... }`: a class with no name, written where the object is made (J11a).
        val body = if (ts.at("{")) anonymousHook(TypeNode(sb.toString(), 0, nameSpan, typeArgs, diamond)) else null
        return Expr.NewObject(sb.toString(), nameSpan, args, spanOf(newToken, ts.previous), typeArgs, diamond, body)
    }

    /**
     * `new int[3]`, `new int[2][3]`, `new int[2][]` and `new int[]{1, 2}`. The feature scan has
     * already turned away `new` of anything that is not an array, so the type here is an element type.
     */
    private fun newArray(): Expr {
        val newToken = ts.next()
        val first = ts.peek()
        val name = when {
            first.type == TokType.KEYWORD && first.text in JavaWords.PRIMITIVE_TYPES -> ts.next().text
            first.type == TokType.IDENT -> {
                val sb = StringBuilder(ts.next().text)
                while (ts.at(".") && ts.peek(1).type == TokType.IDENT) {
                    ts.next()
                    sb.append('.').append(ts.next().text)
                }
                sb.toString()
            }
            else -> ts.fail("a type")
        }
        val type = TypeNode(name, 0, spanOf(first, ts.previous))
        if (!ts.at("[")) ts.fail("'['")
        val dims = ArrayList<Expr>()
        var open = 0
        while (ts.at("[")) {
            if (ts.peek(1).isSym("]")) {
                ts.next()
                ts.next()
                open++
            } else {
                // `new int[][3]` is not Java: a size cannot follow a `[]`.
                if (open > 0) ts.fail("']'")
                ts.next()
                dims.add(expression())
                ts.expect("]")
            }
        }
        var init: Expr.ArrayInit? = null
        if (dims.isEmpty()) {
            if (!ts.at("{")) ts.fail("a size or '{'")
            init = arrayInit()
        } else if (ts.at("{")) {
            ts.fail(null)
        }
        return Expr.NewArray(type, dims, open, init, spanOf(newToken, ts.previous))
    }

    private fun literal(kind: LiteralKind): Expr {
        val token: JavaToken = ts.next()
        return Expr.Literal(kind, token.text, token.value, token.span)
    }

    private fun arguments(): List<Expr> {
        ts.expect("(")
        val args = ArrayList<Expr>()
        if (!ts.at(")")) {
            do {
                args.add(expression())
            } while (ts.accept(","))
        }
        ts.expect(")")
        return args
    }

    private companion object {
        val ASSIGN_OPS = setOf("=", "+=", "-=", "*=", "/=", "%=", "&=", "|=", "^=", "<<=", ">>=", ">>>=")

        /** Binary operators, loosest first. All are left-associative. */
        val PRECEDENCE: Map<String, Int> = listOf(
            listOf("||"),
            listOf("&&"),
            listOf("|"),
            listOf("^"),
            listOf("&"),
            listOf("==", "!="),
            listOf("<", ">", "<=", ">="),
            listOf("<<", ">>", ">>>"),
            listOf("+", "-"),
            listOf("*", "/", "%"),
        ).flatMapIndexed { level, ops -> ops.map { it to level } }.toMap()

        /** The level of `<`, `>`, `<=`, `>=`: `instanceof` binds as tightly. */
        const val RELATIONAL = 6

        val CAST_FOLLOW_KEYWORDS = setOf("true", "false", "null", "this", "new", "super")
    }
}
