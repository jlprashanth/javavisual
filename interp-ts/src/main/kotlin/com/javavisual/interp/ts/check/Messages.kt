package com.javavisual.interp.ts.check

import com.javavisual.trace.Diagnostic
import com.javavisual.trace.DiagnosticKind
import com.javavisual.trace.Span

/**
 * Every message the TypeScript interpreter shows for a program that cannot run. One plain sentence each, in the voice of
 * `INTERPRETER_SPEC.md` section 8. A diagnostic's `code` is the TypeScript compiler's own (`TS2322`), so the real compiler can
 * be the judge: the differential test asks it for the same code on the same line.
 */
internal object Messages {
    // ---- Syntax (one per program) ----

    fun missing(op: String, span: Span): Diagnostic = when (op) {
        ";" -> syntax("TS1005", span, "Missing ';' at the end of this statement.")
        ")" -> syntax("TS1005", span, "A ')' is missing here.", "Every '(' needs its ')'.")
        "}" -> syntax("TS1005", span, "A '}' is missing here.")
        ":" -> syntax("TS1005", span, "A ':' is missing here.")
        "(" -> syntax("TS1005", span, "A '(' is missing here.")
        else -> syntax("TS1005", span, "TypeScript expected '$op' here.")
    }

    /** tsc's own codes: `'x' expected` is TS1005, `Type expected` TS1110, anything else TS1109. */
    fun unexpected(found: String, expected: String?, span: Span): Diagnostic = syntax(
        when {
            expected != null && expected.startsWith("'") -> "TS1005"
            expected == "a type" -> "TS1110"
            else -> "TS1109"
        },
        span,
        "TypeScript did not expect $found here.",
        expected?.let { "Expected $it." },
    )

    fun declarationExpected(found: String, span: Span): Diagnostic =
        syntax("TS1134", span, "TypeScript expected a variable name here, but found $found.")

    fun expressionExpected(found: String, span: Span): Diagnostic =
        syntax("TS1109", span, "TypeScript expected a value here, but found $found.")

    fun identifierExpected(found: String, span: Span): Diagnostic =
        syntax("TS1003", span, "TypeScript expected a name here, but found $found.")

    fun unclosedString(span: Span): Diagnostic = syntax("TS1002", span, "This text is missing its closing quote.")

    fun unclosedTemplate(span: Span): Diagnostic = syntax("TS1160", span, "This template text is missing its closing backtick.")

    fun unclosedComment(span: Span): Diagnostic = syntax("TS1010", span, "This comment is never closed.", "Close it with */.")

    fun unclosedRegex(span: Span): Diagnostic = syntax("TS1161", span, "This pattern is missing its closing '/'.")

    fun badEscape(span: Span): Diagnostic = syntax("TS1488", span, "This text has a backslash that does not make a valid escape.")

    fun badNumber(span: Span): Diagnostic = syntax("TS1351", span, "This is not a valid number.")

    fun illegalChar(c: String, span: Span): Diagnostic = syntax("TS1127", span, "$c is not a character TypeScript can read here.")

    fun braceNeverClosed(span: Span): Diagnostic = syntax("TS1005", span, "A '{' is never closed.", "Add a matching '}'.")

    fun catchOrFinally(span: Span): Diagnostic = syntax("TS1472", span, "A try block needs a catch or a finally after it.")

    fun braceWithoutOpen(span: Span): Diagnostic = syntax("TS1128", span, "This '}' has no matching '{'.")

    fun returnOutsideFunction(span: Span): Diagnostic =
        syntax("TS1108", span, "A return statement only works inside a function.")

    fun exponentOfUnary(span: Span): Diagnostic =
        syntax("TS17006", span, "A number with a sign in front cannot be the left side of **.", "Write brackets around it.")

    fun couldNotRead(): Diagnostic =
        Diagnostic(DiagnosticKind.SYNTAX, "TS1005", Span(1, 1, 1, 1), "JavaVisual could not read this program.")

    private fun syntax(code: String, span: Span, message: String, hint: String? = null) =
        Diagnostic(DiagnosticKind.SYNTAX, code, span, message, hint = hint)

    // ---- Unsupported ----

    fun unsupported(feature: String, span: Span): Diagnostic =
        Diagnostic(DiagnosticKind.UNSUPPORTED, "U", span, "Not supported yet: $feature.", feature = feature)

    // ---- Compile errors ----

    fun cannotFind(name: String, span: Span, similar: String?): Diagnostic =
        compile("TS2304", span, "There is no variable named $name here.", similar?.let { "Did you mean $it?" })

    fun notAssignable(from: Ty, to: Ty, span: Span): Diagnostic =
        compile("TS2322", span, "A value of type ${from.describe()} cannot go where ${to.describe()} is expected.")

    fun constantAssigned(name: String, span: Span): Diagnostic =
        compile("TS2588", span, "$name is a constant (const). It cannot be changed.", "Use let if the value must change.")

    fun redeclared(name: String, span: Span, first: Int): Diagnostic =
        compile("TS2451", span, "$name is already declared (line $first).")

    fun usedBeforeDeclared(name: String, span: Span, declLine: Int): Diagnostic =
        compile("TS2448", span, "$name is used before its declaration on line $declLine.", "A let or const name cannot be used above its line.")

    fun usedBeforeAssigned(name: String, span: Span): Diagnostic =
        compile("TS2454", span, "$name has no value yet when this line runs.", "Give it a value first.")

    fun constNeedsValue(name: String, span: Span): Diagnostic =
        compile("TS1155", span, "$name is const, so it needs a value where it is declared.")

    fun noOverlap(left: Ty, right: Ty, span: Span): Diagnostic =
        compile("TS2367", span, "A ${left.describe()} and a ${right.describe()} can never be equal, so this comparison is always the same.")

    fun caseNotComparable(case: Ty, subject: Ty, span: Span): Diagnostic =
        compile("TS2678", span, "${case.describe()} can never match a value of type ${subject.describe()}.")

    fun arithmeticOperand(left: Boolean, span: Span): Diagnostic = compile(
        if (left) "TS2362" else "TS2363",
        span,
        "The ${if (left) "left" else "right"} side of this arithmetic must be a number.",
    )

    fun updateOperand(span: Span): Diagnostic = compile("TS2356", span, "++ and -- only work on a number.")

    fun noOperator(op: String, left: Ty, right: Ty, span: Span): Diagnostic =
        compile("TS2365", span, "$op does not work on ${left.describe()} and ${right.describe()}.")

    fun noProperty(name: String, on: Ty, span: Span, similar: String?): Diagnostic =
        compile(if (similar != null) "TS2551" else "TS2339", span, "${on.describe()} has no property named $name.", similar?.let { "Did you mean $it?" })

    fun badArgument(from: Ty, to: Ty, span: Span, overloaded: Boolean = false): Diagnostic =
        compile(if (overloaded) "TS2769" else "TS2345", span, "${from.describe()} does not fit where ${to.describe()} is needed.")

    fun argumentCount(expected: String, got: Int, span: Span, atLeast: Boolean = false): Diagnostic =
        compile(if (atLeast) "TS2555" else "TS2554", span, "This call needs $expected, but it was given $got.")

    fun notCallable(on: Ty, span: Span): Diagnostic = compile("TS2349", span, "${on.describe()} is not something you can call.")

    fun possiblyUndefined(name: String, what: String, span: Span): Diagnostic =
        compile("TS18048", span, "$name might be $what here.")

    fun badAssertion(from: Ty, to: Ty, span: Span): Diagnostic =
        compile("TS2352", span, "${from.describe()} cannot be turned into ${to.describe()} with as.", "The two types do not overlap.")

    fun notIterable(on: Ty, span: Span): Diagnostic =
        compile("TS2488", span, "${on.describe()} cannot be used in for...of. Only arrays and text can.")

    fun breakOutside(isContinue: Boolean, span: Span): Diagnostic = compile(
        if (isContinue) "TS1104" else "TS1105",
        span,
        if (isContinue) "continue only works inside a loop." else "break only works inside a loop or switch.",
    )

    fun noLabel(label: String, isContinue: Boolean, span: Span): Diagnostic = compile(
        if (isContinue) "TS1115" else "TS1116",
        span,
        if (isContinue) "continue can only jump to the label of a loop around it, and there is none named $label." else "There is no label named $label around this break.",
    )

    fun duplicateLabel(label: String, span: Span): Diagnostic = compile("TS1114", span, "The label $label is already used.")

    fun twoDefaults(span: Span): Diagnostic = compile("TS1113", span, "A switch can have only one default.")

    fun alwaysTruthy(what: String, span: Span): Diagnostic =
        compile("TS2872", span, "$what is always true, so this condition never changes.")

    fun alwaysFalsy(what: String, span: Span): Diagnostic =
        compile("TS2873", span, "$what is always false, so this condition never changes.")

    fun cannotUse(what: String, span: Span): Diagnostic =
        compile("TS18050", span, "The value $what cannot be used here.")

    fun cannotIndex(on: Ty, span: Span): Diagnostic =
        compile("TS7053", span, "A value of type ${on.describe()} cannot be looked up with [ ].")

    fun assignToValue(span: Span): Diagnostic = compile("TS2364", span, "Only a variable can be assigned to.")

    fun notVoidValue(span: Span): Diagnostic = compile("TS1345", span, "A value of type void cannot be tested.")

    fun missingProperties(missing: List<String>, from: Ty, to: Ty, span: Span, argument: Boolean = false): Diagnostic = when {
        argument -> compile("TS2345", span, "${from.describe()} is missing ${missing.joinToString(", ")}, which ${to.describe()} needs.")
        missing.size == 1 -> compile("TS2741", span, "${missing[0]} is missing, but ${to.describe()} needs it.")
        missing.size <= 4 -> compile("TS2739", span, "${missing.joinToString(", ")} are missing, but ${to.describe()} needs them.")
        else -> compile("TS2740", span, "${missing.take(4).joinToString(", ")} and ${missing.size - 4} more are missing, but ${to.describe()} needs them.")
    }

    fun overwrittenBySpread(name: String, span: Span): Diagnostic =
        compile("TS2783", span, "'$name' is specified more than once, so this usage will be overwritten.", "Put the spread first, or remove the field.")

    fun excessProperty(name: String, to: Ty, span: Span): Diagnostic =
        compile("TS2353", span, "$name is not a known property of ${to.describe()}.", "Remove it, or add it to the type.")

    fun privateMember(name: String, cls: String, protectedMember: Boolean, span: Span): Diagnostic =
        compile(if (protectedMember) "TS2445" else "TS2341", span, "$name is ${if (protectedMember) "protected" else "private"}: only code in class $cls can use it.")

    fun readonlyProperty(name: String, span: Span): Diagnostic =
        compile("TS2540", span, "$name is read-only. It cannot be changed.", "Remove readonly, or do not change it.")

    fun notInitialized(name: String, span: Span): Diagnostic =
        compile("TS2564", span, "$name has no starting value and is not set in the constructor.", "Give it a value, or allow undefined.")

    fun lacksReturn(span: Span): Diagnostic =
        compile("TS2366", span, "Some paths through this function end without returning a value.", "Return a value at the end too.")

    fun mustReturn(span: Span): Diagnostic =
        compile("TS2355", span, "This function says it gives back a value, but it never returns one.")

    fun implicitAnyIndex(span: Span): Diagnostic =
        compile("TS7015", span, "An array is indexed by numbers, so this index gives an untyped value.", "Use a number to pick an element.")

    fun implicitAny(name: String, span: Span): Diagnostic =
        compile("TS7006", span, "The parameter $name has no type, so it is any.", "Write its type after a colon.")

    fun classUsedBeforeDeclared(name: String, span: Span): Diagnostic =
        compile("TS2449", span, "The class $name is used before its declaration.")

    fun thisBeforeSuper(span: Span): Diagnostic =
        compile("TS17009", span, "this cannot be used before super(...) is called.")

    fun superMissing(span: Span): Diagnostic =
        compile("TS2377", span, "A class that extends another must call super(...) in its constructor.")

    fun badImplements(cls: String, iface: String, span: Span): Diagnostic =
        compile("TS2420", span, "Class $cls does not match the interface $iface it implements.")

    fun classNeedsNew(span: Span): Diagnostic = compile("TS2348", span, "A class must be created with new.")

    fun readonlyIndex(span: Span): Diagnostic = compile("TS2542", span, "Text is read-only. Its characters cannot be changed.")

    fun unexpectedModifier(span: Span): Diagnostic = compile("TS2369", span, "Only a constructor can turn a parameter into a field.")

    fun notConstructable(span: Span): Diagnostic = compile("TS2351", span, "Only a class can be used with new.")

    fun redeclaredType(name: String, span: Span): Diagnostic = compile("TS2300", span, "$name is declared twice.")

    fun typeNotFound(name: String, span: Span): Diagnostic = compile("TS2304", span, "There is no type named $name here.")

    fun badSpread(span: Span): Diagnostic = compile("TS2488", span, "Only an array or text can be spread here.")

    fun notVariableMember(span: Span): Diagnostic = compile("TS2339", span, "That member does not exist.")

    // ---- Async code ----

    fun awaitMisplaced(topLevel: Boolean, span: Span): Diagnostic =
        if (topLevel) {
            compile("TS1378", span, "await can only be used inside an async function here, not at the top of the file.", "Put the code in an async function and call it.")
        } else {
            compile("TS1308", span, "await can only be used inside an async function.", "Add async before the function that contains it.")
        }

    fun asyncReturnType(span: Span): Diagnostic =
        compile("TS1064", span, "The return type of an async function must be Promise<...>.", "A call of an async function always gives back a Promise.")

    fun promiseCondition(what: String, span: Span): Diagnostic =
        compile("TS2801", span, "This condition is always true, because a Promise is always defined ($what).", "Did you forget await?")

    fun unknownValue(name: String, span: Span): Diagnostic =
        compile("TS18046", span, "$name is of type unknown, so TypeScript does not know what it has.", "Check it first, or write (e as Error).")

    private fun compile(code: String, span: Span, message: String, hint: String? = null) =
        Diagnostic(DiagnosticKind.COMPILE, code, span, message, hint = hint)
}
