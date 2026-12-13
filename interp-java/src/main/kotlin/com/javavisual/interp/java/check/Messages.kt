package com.javavisual.interp.java.check

import com.javavisual.trace.Diagnostic
import com.javavisual.trace.DiagnosticKind
import com.javavisual.trace.Span

/** The message templates of INTERPRETER_SPEC section 8.2, for the codes that exist up to level J5. */
internal object Messages {
    // ---- Syntax ----

    fun missingSemicolon(span: Span) =
        syntax("S001", span, "Missing ';' at the end of this statement.")

    fun braceNeverClosed(span: Span) =
        syntax("S002", span, "A '{' is never closed.")

    fun braceWithoutOpen(span: Span) =
        syntax("S002", span, "This '}' has no matching '{'.")

    /** [found] and [expected] are already in display form, for example `'x'` and `'('`. */
    fun unexpected(span: Span, found: String, expected: String?) =
        syntax("S003", span, "Java did not expect $found here.", expected?.let { "Expected $it." })

    fun unclosedString(span: Span) =
        syntax("S004", span, "This text is missing its closing \".")

    fun badChar(span: Span) =
        syntax("S005", span, "A char holds exactly one character.", "Use double quotes for text.")

    /** The catch-all for an internal failure, so the app never crashes on input. */
    fun couldNotRead() =
        syntax("S003", Span(1, 1, 1, 2), "JavaVisual could not read this program.")

    /** `if (x) int y = 1;`: Java wants a block around a declaration. */
    fun declarationNotAllowed(span: Span) =
        syntax("S003", span, "Java did not expect a declaration here.", "Put it inside { }.")

    // ---- Unsupported ----

    fun unsupported(span: Span, feature: String) =
        Diagnostic(DiagnosticKind.UNSUPPORTED, "U", span, "Not supported yet: $feature.", feature = feature)

    // ---- Compile errors ----

    fun unknownVariable(span: Span, name: String, endedOnLine: Int?, similar: String?) = compile(
        "E001", span, "There is no variable named $name here.",
        when {
            endedOnLine != null -> "$name was declared in a block that ended on line $endedOnLine."
            similar != null -> "Did you mean $similar?"
            else -> null
        },
    )

    fun needsCast(span: Span, from: String, to: String) =
        compile("E002", span, "$from does not fit into $to without a cast.", "Write ($to) in front if losing data is fine.")

    fun wrongType(span: Span, from: String, to: String) =
        compile("E003", span, "$from cannot be used where $to is needed.")

    fun alreadyDeclared(span: Span, name: String, line: Int) =
        compile("E004", span, "$name is already declared on line $line.")

    fun mightNotHaveValue(span: Span, name: String) =
        compile("E005", span, "$name might not have a value yet when this line runs.")

    fun missingReturn(span: Span, type: String) =
        compile("E006", span, "This method must return $type on every path.")

    fun neverRuns(span: Span) =
        compile("E007", span, "This line can never run.")

    fun voidHasNoValue(span: Span, name: String) =
        compile("E008", span, "$name is void: it gives nothing back, so there is no value to use here.")

    fun noSuchVersion(span: Span, name: String, argTypes: String, signatures: String) =
        compile("E009", span, "No version of $name takes ($argTypes).", "Available: $signatures.")

    fun unknownMethod(span: Span, name: String, similar: String?) =
        compile("E010", span, "There is no method named $name.", similar?.let { "Did you mean $it?" })

    fun notStatic(span: Span, name: String) =
        compile("E011", span, "$name is not static, so static code cannot use it without an object.")

    fun voidReturnsValue(span: Span) =
        compile("E012", span, "A void method cannot return a value.")

    fun mustReturnValue(span: Span, type: String) =
        compile("E012", span, "This method must return $type.")

    fun finalCannotChange(span: Span, name: String) =
        compile("E013", span, "$name is final. It cannot be changed.")

    fun badOperands(span: Span, op: String, left: String, right: String) =
        compile("E014", span, "$op does not work on $left and $right.")

    fun badOperand(span: Span, op: String, type: String) =
        compile("E014", span, "$op does not work on $type.")

    fun needsVariable(span: Span, op: String) =
        compile("E014", span, "$op does not work here: it needs a variable.")

    fun conditionNotBoolean(span: Span, type: String, isAssignment: Boolean) = compile(
        "E015", span, "A condition must be true or false, but this is $type.",
        if (isAssignment) "= stores a value. Use == to compare." else null,
    )

    fun breakOutside(span: Span) =
        compile("E016", span, "break only works inside a loop or switch.")

    fun continueOutside(span: Span) =
        compile("E016", span, "continue only works inside a loop.")

    /** `break outer;` with no loop labeled `outer` around it. [keyword] is `break` or `continue`. */
    fun noSuchLabel(span: Span, keyword: String, label: String) =
        compile("E016", span, "$keyword $label only works inside a loop labeled $label.")

    fun appearsTwice(span: Span, thing: String) =
        compile("E017", span, "$thing appears twice.")

    /** [kind] is `method` or `field`. */
    fun noSuchMember(span: Span, type: String, kind: String, name: String, similar: String?) =
        compile("E018", span, "$type has no $kind named $name.", similar?.let { "Did you mean $it?" })

    // ---- Classes and objects (J8a) ----

    /** `a.balance` from another class. [what] is the field's name or the method's signature. */
    fun privateMember(span: Span, what: String, owner: String) =
        compile("E019", span, "$what is private in $owner.")

    /** `return value;` in a constructor. */
    fun constructorReturnsValue(span: Span) =
        compile("E012", span, "A constructor cannot return a value.")

    /** `this(...)` anywhere but first in a constructor. */
    fun thisCallNotFirst(span: Span) =
        compile("E033", span, "this(...) can only be the first statement of a constructor.")

    /** `Counter() { this(); }` */
    fun constructorCallsItself(span: Span) =
        compile("E034", span, "A constructor cannot call itself.", "Follow the this(...) calls: they must end at a constructor that does not call another.")

    /** `String toString()` without `public`: it replaces a method of `Object`, which is public (javac: attempting to assign weaker access privileges). */
    fun weakerAccess(span: Span, signature: String) =
        compile("E035", span, "$signature replaces a method of Object, so it must be public.", "Write public in front of it.")

    /** `final int x;` that a constructor leaves without a value. */
    fun finalFieldNotSet(span: Span, name: String) =
        compile("E005", span, "$name is final and might not have a value when the object is made.", "Give it a value in every constructor, or where it is declared.")

    /** `(Dog) cat`, `cat instanceof Dog`: two classes that can never meet. */
    fun neverTheSame(span: Span, from: String, to: String) =
        compile("E003", span, "$from cannot be used where $to is needed.", "$from and $to can never be the same object.")

    fun unknownType(span: Span, name: String, similar: String?) =
        compile("E026", span, "There is no type named $name.", similar?.let { "Did you mean $it?" })

    fun tooLargeForInt(span: Span) =
        compile("E028", span, "This number is too large for int.", "Add L to make it a long.")

    fun tooLargeForLong(span: Span) =
        compile("E028", span, "This number is too large for long.")

    // ---- Arrays (J6) ----

    /** `Arrays` used without `import java.util.Arrays;`. [noPlace]: the program is one of an exercise that has no place for an import. */
    fun needsImport(span: Span, name: String, qualified: String, noPlace: Boolean) =
        if (noPlace) {
            compile("E029", span, "$name needs an import, and this exercise has no place for one.", "Write $qualified in full where you use it, or use a loop instead.")
        } else {
            compile("E029", span, "$name needs an import.", "Add import $qualified; above the class.")
        }

    /** `n[0]` where `n` is not an array. */
    fun notAnArray(span: Span, type: String) =
        compile("E030", span, "$type is not an array, so [ ] does not work on it.")

    /** `int x = {1, 2};` */
    fun listNeedsArray(span: Span, type: String) =
        compile("E031", span, "A { } list can only fill an array, but this is $type.")

    /** `for (int x : 5)` */
    fun forEachNeedsArray(span: Span, type: String) =
        compile("E032", span, "A for-each loop needs an array to go through, but this is $type.")

    /** `a.length()` */
    fun lengthIsNotAMethod(span: Span, type: String) =
        compile("E018", span, "$type has no method named length.", "An array's length is a field: write length without ( ).")

    // ---- The test harness ----

    /** A FILE-mode test gives [name] a value, and `main` does not declare it with one. */
    fun inputMissing(span: Span, name: String) =
        Diagnostic(DiagnosticKind.HARNESS, "H001", span, "The tests need a variable named $name declared in main.")

    private fun syntax(code: String, span: Span, message: String, hint: String? = null) =
        Diagnostic(DiagnosticKind.SYNTAX, code, span, message, hint = hint)

    private fun compile(code: String, span: Span, message: String, hint: String? = null) =
        Diagnostic(DiagnosticKind.COMPILE, code, span, message, hint = hint)
}
