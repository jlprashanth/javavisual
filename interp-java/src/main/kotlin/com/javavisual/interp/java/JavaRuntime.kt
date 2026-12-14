package com.javavisual.interp.java

import com.javavisual.interp.java.ast.CompilationUnit
import com.javavisual.interp.java.check.Checker
import com.javavisual.interp.java.check.Messages
import com.javavisual.interp.java.eval.Evaluator
import com.javavisual.interp.java.feature.FeatureScanner
import com.javavisual.interp.java.harness.Assembler
import com.javavisual.interp.java.harness.InputOverrides
import com.javavisual.interp.java.lex.JavaToken
import com.javavisual.interp.java.lex.JavaWords
import com.javavisual.interp.java.lex.Lexer
import com.javavisual.interp.java.lex.TokType
import com.javavisual.interp.java.parse.Braces
import com.javavisual.interp.java.parse.ParseResult
import com.javavisual.interp.java.parse.Parser
import com.javavisual.interp.java.parse.SyntaxError
import com.javavisual.trace.Assembled
import com.javavisual.trace.Diagnostic
import com.javavisual.trace.EditorProfile
import com.javavisual.trace.LanguageId
import com.javavisual.trace.LanguageRuntime
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.SnippetKey
import com.javavisual.trace.Token
import com.javavisual.trace.TokenKind
import com.javavisual.trace.WriteMode

/** The Java interpreter. The only public class of this module; it wires the phases together. */
class JavaRuntime : LanguageRuntime {
    override val language: LanguageId = LanguageId.JAVA

    override val editorProfile: EditorProfile = EditorProfile(
        symbolKeys = listOf(
            "{", "}", "(", ")", "[", "]", ";", "\"", "<", ">", "=", "+", "-", "*", "/", "%", "!", "&", "|", "'", ".", ",", ":",
        ),
        indentUnit = "    ",
        blockOpen = '{',
        blockClose = '}',
        starterFile = "public class Main {\n    public static void main(String[] args) {\n        \n    }\n}\n",
        // The two lines every Fix and Write types (M18): the cursor lands between the brackets.
        snippetKeys = listOf(
            SnippetKey("println", "System.out.println();", cursor = "System.out.println(".length),
            SnippetKey("print", "System.out.print();", cursor = "System.out.print(".length),
        ),
    )

    override fun tokenize(source: String): List<Token> = try {
        val tokens = Lexer(source).lex()
        val out = ArrayList<Token>(tokens.size)
        for (token in tokens) {
            if (token.type != TokType.EOF) out.add(Token(kindOf(token), token.start, token.end))
        }
        out
    } catch (e: Exception) {
        emptyList()
    }

    override fun assemble(mode: WriteMode, code: List<String>, given: List<String>, driver: List<String>): Assembled =
        Assembler.assemble(mode, code, given, driver).also { if (mode == WriteMode.FUNCTIONS) remember(it.source) }

    /**
     * Programs assembled in functions mode, which has no place for an `import`: a program that
     * uses `Arrays` there is told so instead of being told to add an import. Bounded, newest kept.
     */
    private val functionsSources: MutableSet<String> = java.util.Collections.newSetFromMap(
        object : java.util.LinkedHashMap<String, Boolean>() {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?): Boolean = size > MAX_REMEMBERED
        },
    )

    private fun remember(source: String) {
        synchronized(functionsSources) { functionsSources.add(source) }
    }

    private fun inFunctionsMode(source: String): Boolean = synchronized(functionsSources) { source in functionsSources }

    override fun check(source: String): List<Diagnostic> = guarded { analyze(source).diagnostics }

    override fun run(request: RunRequest): RunResult = try {
        val program = withInputs(request)
        val analysis = program.analysis
        val unit = analysis.unit
        if (unit == null || analysis.diagnostics.isNotEmpty()) {
            RunResult.Rejected(analysis.diagnostics)
        } else {
            RunResult.Ran(onBigStack { Evaluator(unit, program.text, request.limits, request.options).run() })
        }
    } catch (e: Exception) {
        RunResult.Rejected(listOf(Messages.couldNotRead()))
    } catch (e: StackOverflowError) {
        RunResult.Rejected(listOf(Messages.couldNotRead()))
    }

    /**
     * A method call is a few dozen calls of the evaluator, and a program may nest 200 of them
     * (`Limits.maxCallDepth`), so the run gets a stack of its own that is big enough, whatever thread called.
     */
    private fun <T> onBigStack(block: () -> T): T {
        var outcome: Result<T>? = null
        val worker = Thread(null, { outcome = runCatching(block) }, "javavisual-run", RUN_STACK_BYTES)
        worker.start()
        worker.join()
        return outcome!!.getOrThrow()
    }

    /** The checked tree, or the reasons the program cannot run. */
    private class Analysis(val unit: CompilationUnit?, val diagnostics: List<Diagnostic>)

    /** The program that runs: the request's, with the inputs of a test in place. */
    private class Program(val text: String, val analysis: Analysis)

    /**
     * Puts `inputOverrides` in place before the static checks. What the learner's own text
     * cannot be read for (an unsupported feature, a syntax error) is reported first; a
     * missing input variable is `H001`.
     */
    private fun withInputs(request: RunRequest): Program {
        val source = request.source
        if (request.inputOverrides.isEmpty()) return Program(source, analyze(source))
        val tokens = Lexer(source).lex()
        if (FeatureScanner.scan(tokens).isNotEmpty()) return Program(source, analyze(source))
        val parsed = Parser(tokens).parse() as? ParseResult.Ok ?: return Program(source, analyze(source))
        // The replaced text keeps the mode of the source it came from.
        return when (val result = InputOverrides.apply(source, parsed.unit, request.inputOverrides)) {
            is InputOverrides.Result.Missing -> Program(source, Analysis(null, listOf(result.diagnostic)))
            is InputOverrides.Result.Replaced -> {
                if (source in functionsSources) remember(result.source)
                Program(result.source, analyze(result.source))
            }
        }
    }

    /**
     * Feature scan first, because UNSUPPORTED wins over everything; then the one syntax error,
     * if any; then the static checks.
     */
    private fun analyze(source: String): Analysis {
        val tokens = Lexer(source).lex()
        val unsupported = FeatureScanner.scan(tokens)
        if (unsupported.isNotEmpty()) return Analysis(null, unsupported)
        return when (val result = Parser(tokens).parse()) {
            is ParseResult.Ok -> Analysis(result.unit, Checker(result.unit, noImportPlace = inFunctionsMode(source)).check())
            is ParseResult.Failed -> Analysis(null, listOf(syntaxDiagnostic(result.error, tokens)))
        }
    }

    /** Unbalanced braces explain a parse error better than the place where the parser gave up. */
    private fun syntaxDiagnostic(error: SyntaxError, tokens: List<JavaToken>): Diagnostic =
        when (val problem = Braces.check(tokens)) {
            is Braces.Problem.Stray ->
                if (error.offset >= problem.token.start) Messages.braceWithoutOpen(problem.token.span) else error.diagnostic
            is Braces.Problem.Unclosed ->
                if (error.atEof) Messages.braceNeverClosed(problem.token.span) else error.diagnostic
            null -> error.diagnostic
        }

    private companion object {
        const val RUN_STACK_BYTES = 64L * 1024 * 1024
        const val MAX_REMEMBERED = 64
    }

    /** No input may crash the app: any internal failure becomes one diagnostic. */
    private fun guarded(block: () -> List<Diagnostic>): List<Diagnostic> = try {
        block()
    } catch (e: Exception) {
        listOf(Messages.couldNotRead())
    } catch (e: StackOverflowError) {
        listOf(Messages.couldNotRead())
    }

    private fun kindOf(token: JavaToken): TokenKind = when (token.type) {
        TokType.KEYWORD -> if (token.text in JavaWords.PRIMITIVE_TYPES || token.text == "void") TokenKind.TYPE else TokenKind.KEYWORD
        // By convention a capitalized name with lower-case letters is a type; LIMIT is a constant.
        TokType.IDENT -> if (token.text[0].isUpperCase() && token.text.any { it.isLowerCase() }) TokenKind.TYPE else TokenKind.IDENTIFIER
        TokType.INT, TokType.LONG, TokType.FLOAT, TokType.DOUBLE -> TokenKind.NUMBER
        TokType.STRING, TokType.TEXT_BLOCK -> TokenKind.STRING
        TokType.CHAR -> TokenKind.CHAR
        TokType.COMMENT -> TokenKind.COMMENT
        TokType.OP -> if (token.text in JavaWords.PUNCTUATION) TokenKind.PUNCTUATION else TokenKind.OPERATOR
        TokType.ERROR, TokType.EOF -> TokenKind.ERROR
    }
}
