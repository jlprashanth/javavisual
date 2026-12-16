package com.javavisual.interp.java

import com.javavisual.interp.java.ast.Expr
import com.javavisual.interp.java.ast.Stmt

/** Prints a syntax tree as one line with every grouping made explicit, for assertions. */
internal object AstDump {
    fun expr(e: Expr): String = when (e) {
        is Expr.Literal -> e.text
        is Expr.Name -> e.name
        is Expr.This -> "this"
        is Expr.Super -> (e.qualifier?.let { "$it." } ?: "") + "super"
        is Expr.InstanceOf -> "(${expr(e.operand)} instanceof ${e.type.name})"
        is Expr.Unary -> "(${e.op}${expr(e.operand)})"
        is Expr.IncDec -> if (e.prefix) "(${e.op}${expr(e.target)})" else "(${expr(e.target)}${e.op})"
        is Expr.Binary -> "(${expr(e.left)} ${e.op} ${expr(e.right)})"
        is Expr.Assign -> "(${expr(e.target)} ${e.op} ${expr(e.value)})"
        is Expr.Conditional -> "(${expr(e.condition)} ? ${expr(e.whenTrue)} : ${expr(e.whenFalse)})"
        is Expr.Cast -> "<${e.type.name}>${expr(e.operand)}"
        is Expr.Paren -> "[${expr(e.inner)}]"
        is Expr.Select -> "${expr(e.target)}.${e.name}"
        is Expr.Index -> "${expr(e.array)}[${expr(e.index)}]"
        is Expr.ArrayInit -> e.elements.joinToString(", ", "{", "}") { expr(it) }
        is Expr.NewArray -> "new ${e.type.name}" + e.dims.joinToString("") { "[${expr(it)}]" } + "[]".repeat(e.openDims) +
            (e.init?.let { expr(it) } ?: "")
        is Expr.NewObject -> "new ${e.name}" + e.args.joinToString(", ", "(", ")") { expr(it) }
        is Expr.Call -> (e.target?.let { expr(it) + "." } ?: "") + e.name + e.args.joinToString(", ", "(", ")") { expr(it) }
        is Expr.Lambda -> e.params.joinToString(", ", "(", ")") { it.name } + " -> " + (e.bodyExpr?.let { expr(it) } ?: stmt(e.bodyBlock!!))
        is Expr.MethodRef -> expr(e.qualifier) + "::" + e.name
    }

    fun stmt(s: Stmt): String = when (s) {
        is Stmt.Block -> braces(s.statements.map { stmt(it) })
        is Stmt.LocalVar -> (if (s.isFinal) "final " else "") + s.type.name + "[]".repeat(s.type.dims) + " " +
            s.declarators.joinToString(", ") { d -> d.name + (d.init?.let { " = " + expr(it) } ?: "") } + ";"
        is Stmt.ExprStmt -> expr(s.expr) + ";"
        is Stmt.If -> "if ${expr(s.condition)} ${stmt(s.thenBranch)}" + (s.elseBranch?.let { " else " + stmt(it) } ?: "")
        is Stmt.Switch -> "switch ${expr(s.selector)} " + braces(
            s.groups.flatMap { g -> g.labels.map { l -> l.value?.let { "case ${expr(it)}:" } ?: "default:" } + g.body.map { stmt(it) } },
        )
        is Stmt.While -> "while ${expr(s.condition)} ${stmt(s.body)}"
        is Stmt.DoWhile -> "do ${stmt(s.body)} while ${expr(s.condition)};"
        is Stmt.For -> "for (" + s.init.joinToString(", ") { stmt(it).removeSuffix(";") } + "; " +
            (s.condition?.let { expr(it) } ?: "") + "; " + s.update.joinToString(", ") { expr(it) } + ") " + stmt(s.body)
        is Stmt.ForEach -> "for (${s.type.name + "[]".repeat(s.type.dims)} ${s.name} : ${expr(s.iterable)}) ${stmt(s.body)}"
        is Stmt.Return -> "return" + (s.value?.let { " " + expr(it) } ?: "") + ";"
        is Stmt.Break -> "break" + (s.label?.let { " $it" } ?: "") + ";"
        is Stmt.Continue -> "continue" + (s.label?.let { " $it" } ?: "") + ";"
        is Stmt.Labeled -> "${s.label}: ${stmt(s.body)}"
        is Stmt.Empty -> ";"
        is Stmt.Throw -> "throw ${expr(s.value)};"
        is Stmt.Try -> "try ${stmt(s.block)}" +
            s.catches.joinToString("") { c -> " catch (${c.types.joinToString(" | ") { it.name }} ${c.name}) ${stmt(c.body)}" } +
            (s.finallyBlock?.let { " finally " + stmt(it) } ?: "")
        is Stmt.CtorCall -> "this" + s.args.joinToString(", ", "(", ")") { expr(it) } + ";"
    }

    private fun braces(parts: List<String>): String = if (parts.isEmpty()) "{ }" else parts.joinToString(" ", "{ ", " }")
}
