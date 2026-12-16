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

    /** `Collections.sort(people)` where `Person` does not implement `Comparable`: javac says no suitable method; this says what is missing. */
    fun notComparable(span: Span, list: String, element: String) = compile(
        "E047", span, "$list cannot be put in order: $element has no order of its own.",
        "Make $element implement Comparable<$element>, or pass a Comparator as a second value.",
    )

    /** E022: a checked exception that the code neither catches nor declares. */
    fun unreported(span: Span, exception: String) = compile(
        "E022", span, "$exception is a checked exception.", "Catch it, or add throws $exception to the method.",
    )

    /** E023: a `catch` that an earlier `catch` already covers. */
    fun alreadyCaught(span: Span, parent: String, child: String) =
        compile("E023", span, "This catch can never run: $parent above already catches $child.")

    /** E048: `catch (IOException e)` around code that cannot throw it (javac: exception X is never thrown in body of corresponding try statement). */
    fun neverThrown(span: Span, exception: String) = compile(
        "E048", span, "$exception is a checked exception, but nothing in this try can throw it.",
        "Put the code that throws it inside the try, or take this catch away.",
    )

    /** E049: `catch (A | B e)` where one type is a kind of the other (javac: alternatives in a multi-catch cannot be related by subclassing). */
    fun relatedAlternatives(span: Span, child: String, parent: String) = compile(
        "E049", span, "$child is a kind of $parent, so they cannot be listed together.", "Keep only $parent.",
    )

    fun alreadyDeclared(span: Span, name: String, line: Int) =
        compile("E004", span, "$name is already declared on line $line.")

    fun mightNotHaveValue(span: Span, name: String) =
        compile("E005", span, "$name might not have a value yet when this line runs.")

    fun missingReturn(span: Span, type: String) =
        compile("E006", span, if (type == "?") "This lambda must give a value back on every path." else "This method must return $type on every path.")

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
        if (type == "?") compile("E012", span, "This lambda must give a value back, so write return and a value.") else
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

    /** `this(...)` or `super(...)` anywhere but first in a constructor. */
    fun thisCallNotFirst(span: Span, keyword: String = "this") =
        compile("E033", span, "$keyword(...) can only be the first statement of a constructor.")

    /** `Counter() { this(); }` */
    fun constructorCallsItself(span: Span) =
        compile("E034", span, "A constructor cannot call itself.", "Follow the this(...) calls: they must end at a constructor that does not call another.")

    /** `String toString()` without `public`: it replaces a method of `Object`, which is public (javac: attempting to assign weaker access privileges). */
    fun weakerAccess(span: Span, signature: String) =
        compile("E035", span, "$signature replaces a method of Object, so it must be public.", "Write public in front of it.")

    /** The same for a method that replaces one of a parent class or an interface, whose access was [was] (`public`, `protected` or `package`). */
    fun weakerAccess(span: Span, signature: String, owner: String, was: String) = when (was) {
        "public" -> compile("E035", span, "$signature replaces a public method of $owner, so it must be public.", "Write public in front of it.")
        "protected" -> compile("E035", span, "$signature replaces a protected method of $owner, so it must be protected or public.", "Write protected or public in front of it.")
        else -> compile("E035", span, "$signature replaces a method of $owner, so it cannot be private.", "Take private away.")
    }

    // ---- Inheritance and interfaces (J8b) ----

    /** `new Animal()` where Animal is abstract, or an interface. */
    fun abstractNew(span: Span, name: String, isInterface: Boolean) = compile(
        "E020", span, if (isInterface) "$name is an interface. It cannot be created with new." else "$name is abstract. It cannot be created with new.",
        "Make an object of a class that extends or implements it.",
    )

    /** A class that is not abstract and lacks a body for a method it inherits without one. [from] is the class or interface that declares it. */
    fun mustImplement(span: Span, name: String, method: String, from: String) =
        compile("E021", span, "$name must implement $method from $from.", "Write $method in $name, or declare $name abstract.")

    /** `class Dog { abstract void bark(); }`: the class has an abstract method of its own and is not abstract. */
    fun mustBeAbstract(span: Span, name: String, method: String) =
        compile("E021", span, "$name has the abstract method $method, so $name must be declared abstract.", "Write abstract in front of class $name.")

    /** A value of a parent type put into a variable of a child type with no cast: `Dog d = animal;`. */
    fun needsDowncast(span: Span, from: String, to: String) =
        compile("E027", span, "$from is not always a $to.", "Add a cast: ($to).")

    /** `class A extends B` and `class B extends A`. */
    fun cyclicInheritance(span: Span, name: String) =
        compile("E036", span, "$name cannot extend itself, even through other classes.", "Follow the extends and implements: they must never lead back to $name.")

    /** `class Dog extends Animal` where Animal is final. */
    fun finalClass(span: Span, name: String) =
        compile("E037", span, "$name is final. No class can extend it.", "Take final away from $name, or do not extend it.")

    /** `class A extends Shape` where Shape is an interface. */
    fun useImplements(span: Span, name: String) =
        compile("E038", span, "$name is an interface, so a class cannot extend it.", "Write implements $name instead of extends $name.")

    /** `class A implements Animal` where Animal is a class, and `interface A extends Animal` the same. */
    fun useExtends(span: Span, name: String, fromInterface: Boolean) = compile(
        "E038", span, "$name is a class, so it cannot be " + if (fromInterface) "extended by an interface." else "implemented.",
        if (fromInterface) "An interface can only extend interfaces." else "Write extends $name, and a class can extend only one.",
    )

    /** A method that replaces another with a different return type: `int speak()` where the parent's `speak` gives a String. */
    fun badOverrideReturn(span: Span, signature: String, owner: String, parentType: String, ownType: String) = compile(
        "E039", span, "$signature must give back $parentType, as the $signature of $owner does, not $ownType.", "Use the same return type as the method it replaces.",
    )

    /** A method that replaces a `final` one. */
    fun overridesFinal(span: Span, signature: String, owner: String) =
        compile("E040", span, "$signature is final in $owner, so it cannot be replaced.", "Take final away in $owner, or use another name.")

    /** `@Override` on a method that replaces nothing. */
    fun nothingToOverride(span: Span, signature: String) = compile(
        "E041", span, "$signature has @Override, but no parent class or interface has a method like it.",
        "Check the name and the parameter types against the parent's method.",
    )

    /** A method with no body that is not abstract, or an abstract one with a body, or an interface method with a body and no default. */
    fun bodyProblem(span: Span, signature: String, what: BodyProblem) = compile(
        "E042", span,
        when (what) {
            BodyProblem.MISSING -> "$signature has no body."
            BodyProblem.ABSTRACT_HAS_BODY -> "$signature is abstract, so it cannot have a body."
            BodyProblem.INTERFACE_HAS_BODY -> "$signature is in an interface, so it needs default to have a body."
            BodyProblem.DEFAULT_NO_BODY -> "$signature is a default method, so it needs a body."
        },
        when (what) {
            BodyProblem.MISSING -> "Give it { }, or write abstract in front of it."
            BodyProblem.ABSTRACT_HAS_BODY -> "Take the { } away and end it with ;, or take abstract away."
            BodyProblem.INTERFACE_HAS_BODY -> "Write default in front of it."
            BodyProblem.DEFAULT_NO_BODY -> "Give it { }, or take default away."
        },
    )

    /** `super.area()` where the parent's `area()` is abstract. */
    fun abstractViaSuper(span: Span, signature: String, owner: String) =
        compile("E043", span, "$signature is abstract in $owner, so super cannot run it.", "Only a method with a body can be called with super.")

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
        compile("E032", span, "A for-each loop needs an array or a collection to go through, but this is $type.")

    // ---- Collections (J9a) ----

    /** `List<int>`: a collection holds objects. */
    fun primitiveTypeArgument(span: Span, type: String, wrapper: String) =
        compile("E044", span, "A collection holds objects, so $type cannot be its type argument.", "Write $wrapper instead of $type.")

    /** `Map<String>` or `List<String, Integer>`. */
    fun wrongTypeArgumentCount(span: Span, name: String, needed: Int, given: Int) =
        compile(
            "E045", span, "$name takes $needed type ${if (needed == 1) "argument" else "arguments"}, but $given ${if (given == 1) "was" else "were"} given.",
            if (needed == 1) "Write $name<Integer>, with one type between the brackets." else "Write $name<String, Integer>, with a type for the key and one for the value.",
        )

    /** `List<> list = ...`: the diamond is for `new`. */
    fun diamondOutsideNew(span: Span) =
        compile("E046", span, "<> can only be written after new, as in new ArrayList<>().", "Write the type between the brackets here: List<Integer>.")

    // ---- Lambdas (J11a) ----

    /** E024: a lambda uses a local variable of the method around it that changes (javac: local variables referenced from a lambda expression must be final or effectively final). */
    fun capturedChanges(span: Span, name: String, line: Int) = compile(
        "E024", span, "A lambda can only use local variables that never change.", "$name changes on line $line.",
    )

    /** E050: `(a, b) -> ...` where the interface's method takes another number of values (javac: incompatible parameter types in lambda expression). */
    fun lambdaValues(span: Span, given: Int, needed: Int, type: String) = compile(
        "E050", span, "This lambda has ${plural(given, "name")}, but $type's method takes ${plural(needed, "value")}.",
        if (needed == 0) "Write () -> ... when there is nothing to take." else "Write ${plural(needed, "name")} before the arrow, as in " + (if (needed == 1) "n -> ..." else "(a, b) -> ...") + ".",
    )

    /** E051: a lambda that starts a `Comparator.comparing(...)` chain has no type for its value yet (javac: cannot find symbol / bad operand types on Object). */
    fun lambdaNeedsType(span: Span, name: String) = compile(
        "E051", span, "Java cannot tell what kind of value $name is here.",
        "Write its type, as in (Integer $name) -> ..., or use a method reference such as Integer::intValue.",
    )

    /** E052: a lambda or a method reference where the type is not an interface with one method to write (javac: incompatible types: X is not a functional interface). */
    fun notFunctional(span: Span, type: String) = compile(
        "E052", span, "$type is not an interface with one method to write, so a lambda cannot stand for it.",
        "A lambda goes where Runnable, Predicate, Function, Comparator or an interface of yours with one method is wanted.",
    )

    /** E053: a lambda with nothing to give back whose body is a value, not a statement (javac: bad return type in lambda expression). */
    fun lambdaNotStatement(span: Span, method: String) = compile(
        "E053", span, "$method gives nothing back, so this lambda must do something, not work out a value.",
        "Write a call or an assignment after the arrow, or use { } with a statement.",
    )

    /** E054: `Type::name` where the type has no method that fits the interface (javac: invalid method reference). */
    fun badMethodReference(span: Span, text: String, type: String) = compile(
        "E054", span, "$text does not fit $type.", "Check the name, and how many values the method takes.",
    )

    private fun plural(n: Int, word: String) = "$n $word" + if (n == 1) "" else "s"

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

/** What is wrong with the body of a method (E042). */
internal enum class BodyProblem { MISSING, ABSTRACT_HAS_BODY, INTERFACE_HAS_BODY, DEFAULT_NO_BODY }
