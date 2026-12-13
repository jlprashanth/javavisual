package com.javavisual.interp.java

import com.javavisual.trace.Diagnostic
import com.javavisual.trace.DiagnosticKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The message text of every compile error levels J1a and J2 can give: one example per code (section 8.2). */
class MessagesTest {
    private val runtime = JavaRuntime()

    private fun wrap(body: String): String =
        "public class Main {\n    public static void main(String[] args) {\n$body\n    }\n}\n"

    /** The diagnostics for [body] placed in main; its first line is line 3. */
    private fun check(body: String): List<Diagnostic> = runtime.check(wrap(body))

    private fun one(body: String): Diagnostic {
        val diagnostics = check(body)
        assertEquals("exactly one diagnostic for:\n$body\n$diagnostics", 1, diagnostics.size)
        return diagnostics[0]
    }

    private fun assertError(body: String, code: String, line: Int, message: String, hint: String? = null) {
        val d = one(body)
        assertEquals(body, DiagnosticKind.COMPILE, d.kind)
        assertEquals(body, code, d.code)
        assertEquals(body, line, d.span.startLine)
        assertEquals(body, message, d.message)
        assertEquals(body, hint, d.hint)
    }

    private fun assertRuns(body: String) = assertEquals(body, emptyList<Diagnostic>(), check(body))

    private fun assertUnsupported(body: String, feature: String) {
        val d = one(body)
        assertEquals(body, DiagnosticKind.UNSUPPORTED, d.kind)
        assertEquals(body, feature, d.feature)
        assertEquals(body, "Not supported yet: $feature.", d.message)
    }

    @Test
    fun e001UnknownVariable() {
        assertError("int total = 5;\nSystem.out.println(totl);", "E001", 4, "There is no variable named totl here.", "Did you mean total?")
        assertError(
            "int n = 3;\nif (n > 0) {\n    int inner = 1;\n}\nSystem.out.println(inner);", "E001", 7,
            "There is no variable named inner here.", "inner was declared in a block that ended on line 6.",
        )
        assertError("System.out.println(zebra);", "E001", 3, "There is no variable named zebra here.")
        // A one-letter name is never "similar" to another one.
        assertError("int i = 1;\nSystem.out.println(j);", "E001", 4, "There is no variable named j here.")
    }

    @Test
    fun e002LossyConversion() {
        assertError(
            "double d = 3.7;\nint n = d;", "E002", 4,
            "double does not fit into int without a cast.", "Write (int) in front if losing data is fine.",
        )
        assertError("int n = 5;\nchar c = n;", "E002", 4, "int does not fit into char without a cast.", "Write (char) in front if losing data is fine.")
        // A constant that fits is fine, and so is every widening.
        assertRuns("char c = 97;\nlong big = 5;\ndouble d = big;\nint code = c;\nfinal int K = 66;\nchar k = K;")
    }

    @Test
    fun e003WrongKindOfValue() {
        assertError("int n = \"5\";", "E003", 3, "String cannot be used where int is needed.")
        assertError("boolean ok = 1;", "E003", 3, "int cannot be used where boolean is needed.")
        assertError("String s = 'a';", "E003", 3, "char cannot be used where String is needed.")
        assertError("int n = (int) true;", "E003", 3, "boolean cannot be used where int is needed.")
        assertError("double d = 1.5;\nswitch (d) {\n}", "E003", 4, "double cannot be used where int, char or String is needed.")
        assertRuns("String s = null;\ns = \"a\";")
    }

    @Test
    fun e004AlreadyDeclared() {
        assertError("int x = 1;\nint x = 2;", "E004", 4, "x is already declared on line 3.")
        assertError("int x = 1;\nif (x > 0) {\n    int x = 2;\n}", "E004", 5, "x is already declared on line 3.")
        assertError("int args = 1;", "E004", 3, "args is already declared on line 2.")
        assertRuns("{\n    int x = 1;\n}\n{\n    int x = 2;\n}")
        // A loop counter is in scope in the body, and free again after the loop.
        assertError("for (int k = 0; k < 2; k++) {\n    int k = 3;\n}", "E004", 4, "k is already declared on line 3.")
        assertRuns("for (int k = 0; k < 2; k++) {\n}\nfor (int k = 5; k < 7; k++) {\n}\nint k = 9;")
        assertError(
            "outer:\nfor (int i = 0; i < 2; i++) {\n    outer:\n    for (int j = 0; j < 2; j++) {\n    }\n}", "E004", 5,
            "outer is already declared on line 3.",
        )
    }

    @Test
    fun e001LoopCounterIsGoneAfterTheLoop() {
        assertError(
            "for (int i = 0; i < 3; i++) {\n}\nSystem.out.println(i);", "E001", 5,
            "There is no variable named i here.", "i was declared in a block that ended on line 4.",
        )
    }

    @Test
    fun e005MightNotHaveAValue() {
        assertError("int x;\nSystem.out.println(x);", "E005", 4, "x might not have a value yet when this line runs.")
        assertError("int n = 3;\nint y;\nif (n > 2) {\n    y = 1;\n}\nSystem.out.println(y);", "E005", 8, "y might not have a value yet when this line runs.")
        assertError("int x;\nx++;", "E005", 4, "x might not have a value yet when this line runs.")
        assertError("int x = x + 1;", "E005", 3, "x might not have a value yet when this line runs.")
        assertError(
            "int n = 1;\nint y;\nswitch (n) {\n    case 1:\n        y = 1;\n        break;\n}\nSystem.out.println(y);", "E005", 10,
            "y might not have a value yet when this line runs.",
        )
    }

    @Test
    fun e005ALoopBodyMightNeverRun() {
        val message = "y might not have a value yet when this line runs."
        assertError("int n = 3;\nint y;\nwhile (n > 0) {\n    y = n;\n    n--;\n}\nSystem.out.println(y);", "E005", 9, message)
        assertError("int y;\nfor (int i = 0; i < 3; i++) {\n    y = i;\n}\nSystem.out.println(y);", "E005", 7, message)
        // The update runs after the body, but not after a `continue` that came before the assignment.
        assertError("int y;\nfor (int i = 0; i < 3; i += y) {\n    if (i == 1) continue;\n    y = 1;\n}", "E005", 4, message)
        // Leaving with `break` skips the rest of the body.
        assertError("int n = 3;\nint y;\nwhile (true) {\n    if (n > 2) break;\n    y = 1;\n    break;\n}\nSystem.out.println(y);", "E005", 10, message)
    }

    /** Programs real Java accepts must not be turned away as the learner's mistake. */
    @Test
    fun definiteAssignmentFollowsJava() {
        assertRuns("int n = 3;\nint y;\nif (n > 2) {\n    y = 1;\n} else {\n    y = 2;\n}\nSystem.out.println(y);")
        assertRuns("int n = 3;\nint y;\nif (n > 2 && (y = n) > 0) {\n    System.out.println(y);\n}")
        assertRuns("int n = 3;\nint y;\nif (n < 2 || (y = n) > 5) {\n} else {\n    System.out.println(y);\n}")
        assertRuns("int y;\nif (true) {\n    y = 1;\n}\nSystem.out.println(y);")
        assertRuns(
            "int n = 1;\nint y;\nswitch (n) {\n    case 1:\n        y = 1;\n        break;\n    default:\n        y = 2;\n}\nSystem.out.println(y);",
        )
        assertRuns("int n = 1;\nswitch (n) {\n    case 1:\n        int y = 1;\n        break;\n    case 2:\n        y = 2;\n        System.out.println(y);\n}")
        assertRuns("final int x;\nx = 5;\nSystem.out.println(x);")
        assertRuns("boolean b = true;\nint y;\nint z = b ? (y = 1) : (y = 2);\nSystem.out.println(y + z);")
    }

    @Test
    fun definiteAssignmentFollowsJavaThroughLoops() {
        // A do-while body always runs once.
        assertRuns("int n = 0;\nint y;\ndo {\n    y = n;\n    n++;\n} while (n < 3);\nSystem.out.println(y);")
        // `while (true)` and `for (;;)` end only at a break, so what is set before every break is set after.
        assertRuns("int y;\nwhile (true) {\n    y = 1;\n    break;\n}\nSystem.out.println(y);")
        assertRuns("int y;\nfor (;;) {\n    y = 1;\n    if (y > 0) break;\n}\nSystem.out.println(y);")
        // The condition itself can give the value.
        assertRuns("int n = 3;\nint y;\nwhile ((y = n) > 0) {\n    n--;\n}\nSystem.out.println(y);")
        // Set in the body, used in the update.
        assertRuns("int y;\nfor (int i = 0; i < 3; i += y) {\n    y = 1;\n}")
        assertRuns("int y;\nfor (int i = 0; i < 3; i++) {\n    y = i;\n    System.out.println(y);\n}")
        // A final variable declared in the body is a new one in every round.
        assertRuns("for (int i = 0; i < 3; i++) {\n    final int sq;\n    sq = i * i;\n    System.out.println(sq);\n}")
        assertRuns("final int x;\nwhile (true) {\n    x = 1;\n    break;\n}\nSystem.out.println(x);")
    }

    @Test
    fun e007NeverRuns() {
        assertError(
            "int n = 1;\nswitch (n) {\n    case 1:\n        break;\n        System.out.println(n);\n}", "E007", 7,
            "This line can never run.",
        )
        assertError("while (true) {\n    break;\n    System.out.println(1);\n}", "E007", 5, "This line can never run.")
        assertError("for (int i = 0; i < 3; i++) {\n    continue;\n    System.out.println(i);\n}", "E007", 5, "This line can never run.")
    }

    @Test
    fun e008VoidHasNoValue() {
        assertError(
            "int x = System.out.println(5);", "E008", 3,
            "println is void: it gives nothing back, so there is no value to use here.",
        )
    }

    @Test
    fun e009NoSuchVersion() {
        assertError(
            "System.out.println(1, 2);", "E009", 3,
            "No version of println takes (int, int).", "Available: println(), println(value).",
        )
        assertError("System.out.print();", "E009", 3, "No version of print takes ().", "Available: print(value).")
    }

    @Test
    fun e010UnknownMethod() {
        assertError("show(5);", "E010", 3, "There is no method named show.")
        val noMain = runtime.check("public class Main {\n}\n").single()
        assertEquals("E010", noMain.code)
        assertEquals("There is no method named main.", noMain.message)
        assertEquals("Did you mean public static void main(String[] args)?", noMain.hint)
    }

    @Test
    fun e013FinalCannotChange() {
        assertError("final int LIMIT = 10;\nLIMIT = 11;", "E013", 4, "LIMIT is final. It cannot be changed.")
        assertError("final int LIMIT = 10;\nLIMIT++;", "E013", 4, "LIMIT is final. It cannot be changed.")
        assertError("final int x;\nx = 1;\nx = 2;", "E013", 5, "x is final. It cannot be changed.")
        // In a loop the same line would give it a second value in the next round.
        assertError("final int x;\nfor (int i = 0; i < 3; i++) {\n    x = i;\n}", "E013", 5, "x is final. It cannot be changed.")
        assertError("final int x;\nint n = 0;\ndo {\n    while (n < 2) {\n        x = n;\n        n++;\n    }\n} while (n < 5);", "E013", 7, "x is final. It cannot be changed.")
    }

    @Test
    fun e014BadOperands() {
        assertError("boolean b = true;\nint n = b + 1;", "E014", 4, "+ does not work on boolean and int.")
        assertError("String s = \"a\" - 1;", "E014", 3, "- does not work on String and int.")
        assertError("boolean m = !5;", "E014", 3, "! does not work on int.")
        assertError("boolean b = true;\nb++;", "E014", 4, "++ does not work on boolean.")
        assertError("String s = \"a\";\ns -= 1;", "E014", 4, "-= does not work on String and int.")
        assertError("int x = 1;\nboolean b = x == true;", "E014", 4, "== does not work on int and boolean.")
        assertError("int x = 1;\n5 = x;", "E014", 4, "= does not work here: it needs a variable.")
        assertRuns("String s = \"a\";\nboolean same = s == \"a\";\nboolean none = s != null;\nint bits = 5 & 3;\nboolean both = true & false;")
    }

    @Test
    fun e015ConditionMustBeBoolean() {
        assertError("int x = 5;\nif (x) {\n}", "E015", 4, "A condition must be true or false, but this is int.")
        assertError(
            "int x = 5;\nif (x = 5) {\n}", "E015", 4,
            "A condition must be true or false, but this is int.", "= stores a value. Use == to compare.",
        )
        assertError("int x = 5;\nint y = x ? 1 : 2;", "E015", 4, "A condition must be true or false, but this is int.")
        assertError("int x = 5;\nwhile (x) {\n    x--;\n}", "E015", 4, "A condition must be true or false, but this is int.")
        assertError("int x = 5;\ndo {\n    x--;\n} while (x);", "E015", 6, "A condition must be true or false, but this is int.")
        assertError(
            "for (int i = 0; i = 3; i++) {\n}", "E015", 3,
            "A condition must be true or false, but this is int.", "= stores a value. Use == to compare.",
        )
    }

    @Test
    fun e016BreakAndContinueOutside() {
        assertError("break;", "E016", 3, "break only works inside a loop or switch.")
        assertError("continue;", "E016", 3, "continue only works inside a loop.")
        // A switch is something to break out of, but nothing to continue.
        assertError("int n = 1;\nswitch (n) {\n    case 1:\n        continue;\n}", "E016", 6, "continue only works inside a loop.")
        assertError("while (true) {\n    break outer;\n}", "E016", 4, "break outer only works inside a loop labeled outer.")
        assertError(
            "inner:\nfor (int i = 0; i < 3; i++) {\n}\nfor (int j = 0; j < 3; j++) {\n    continue inner;\n}", "E016", 7,
            "continue inner only works inside a loop labeled inner.",
        )
        assertRuns("int n = 1;\nouter:\nwhile (n < 5) {\n    switch (n) {\n        case 1:\n            n++;\n            continue outer;\n        default:\n            break outer;\n    }\n}")
    }

    @Test
    fun e017AppearsTwice() {
        assertError("int d = 1;\nswitch (d) {\n    case 1:\n        break;\n    case 1:\n        break;\n}", "E017", 7, "case 1 appears twice.")
        assertError("int d = 1;\nswitch (d) {\n    default:\n        break;\n    default:\n        break;\n}", "E017", 7, "default appears twice.")
        assertError("char c = 'a';\nswitch (c) {\n    case 'a':\n    case 97:\n        break;\n}", "E017", 6, "case 97 appears twice.")
    }

    @Test
    fun e018NoSuchMember() {
        assertError("System.out.printn(5);", "E018", 3, "System.out has no method named printn.", "Did you mean print?")
        assertError("String s = \"a\";\nint n = s.size();", "E018", 4, "String has no method named size.")
        assertError("String s = \"a\";\nint n = s.length;", "E018", 4, "String has no field named length.", "Did you mean length()?")
        assertError("int n = 5;\nn.show();", "E018", 4, "int has no method named show.")
    }

    @Test
    fun e026UnknownType() {
        assertError("Strng s = \"a\";", "E026", 3, "There is no type named Strng.", "Did you mean String?")
        assertError("int n = (integer) 5.0;", "E026", 3, "There is no type named integer.", "Did you mean Integer?")
        assertError("Sytem.out.println(5);", "E026", 3, "There is no type named Sytem.", "Did you mean System?")
    }

    @Test
    fun e028NumberTooLarge() {
        assertError("long big = 3000000000;", "E028", 3, "This number is too large for int.", "Add L to make it a long.")
        assertError("int n = 2147483648;", "E028", 3, "This number is too large for int.", "Add L to make it a long.")
        assertError("long big = 9223372036854775808L;", "E028", 3, "This number is too large for long.")
        assertRuns("int min = -2147483648;\nlong low = -9223372036854775808L;\nlong big = 3000000000L;")
    }

    // ---- Real Java that only the checker can see is outside the subset ----

    @Test
    fun aRealJdkMemberThatIsNotModelledIsNamedNotBlamed() {
        assertUnsupported("String s = \"abc\";\nSystem.out.println(s.codePointAt(0));", "String.codePointAt()")
        assertUnsupported("System.out.flush();", "PrintStream.flush()")
        assertUnsupported("System.out.println(args);", "the args parameter of main")
        assertUnsupported("boolean b = true;\nSystem.out.println(b ? 1 : \"one\");", "?: with two different kinds of value")
        // Java allows a label on any statement. Level J2 has labels on loops.
        assertUnsupported("int n = 1;\nblock:\n{\n    if (n > 0) break block;\n    n++;\n}", "labels on statements that are not loops")
    }

    @Test
    fun unsupportedWinsOverCompileErrors() {
        val diagnostics = check("String s = \"abc\";\nint n = s.codePointAt(0) + missing;")
        assertEquals(listOf("String.codePointAt()"), diagnostics.map { it.feature })
    }

    @Test
    fun declarationAsTheWholeBranchIsASyntaxError() {
        val d = one("int n = 1;\nif (n > 0)\n    int x = 5;")
        assertEquals(DiagnosticKind.SYNTAX, d.kind)
        assertEquals("S003", d.code)
        assertEquals(5, d.span.startLine)
        assertEquals("Java did not expect a declaration here.", d.message)
        assertEquals("Put it inside { }.", d.hint)
        val inLoop = one("int n = 1;\nwhile (n < 3)\n    int x = n++;")
        assertEquals("S003", inLoop.code)
        assertEquals(5, inLoop.span.startLine)
    }

    @Test
    fun errorsComeInSourceOrderAndStopAtTen() {
        val body = (1..12).joinToString("\n") { "int v$it = \"x\";" }
        val diagnostics = check(body)
        assertEquals(10, diagnostics.size)
        assertEquals((3..12).toList(), diagnostics.map { it.span.startLine })
        assertTrue(diagnostics.all { it.code == "E003" })
    }

    @Test
    fun oneMistakeGivesOneMessage() {
        // The unknown type is reported; what follows from it is not.
        assertError("Strng s = \"a\";\nSystem.out.println(s + 1);", "E026", 3, "There is no type named Strng.", "Did you mean String?")
        assertError("int n = missing + 1;\nint m = n * 2;", "E001", 3, "There is no variable named missing here.")
    }
}
