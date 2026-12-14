package com.javavisual.interp.ts

import com.javavisual.interp.ts.ast.Program
import com.javavisual.interp.ts.check.Checker
import com.javavisual.interp.ts.check.Messages
import com.javavisual.interp.ts.eval.Evaluator
import com.javavisual.interp.ts.eval.UnsupportedAtRun
import com.javavisual.interp.ts.feature.FeatureScanner
import com.javavisual.interp.ts.harness.Assembler
import com.javavisual.interp.ts.harness.InputOverrides
import com.javavisual.interp.ts.lex.Lexer
import com.javavisual.interp.ts.lex.TokType
import com.javavisual.interp.ts.lex.TsToken
import com.javavisual.interp.ts.lex.TsWords
import com.javavisual.interp.ts.parse.Braces
import com.javavisual.interp.ts.parse.ParseResult
import com.javavisual.interp.ts.parse.Parser
import com.javavisual.interp.ts.parse.SyntaxError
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

/** The TypeScript interpreter. The only public class of this module; it wires the phases together. */
class TsRuntime : LanguageRuntime {
    override val language: LanguageId = LanguageId.TYPESCRIPT

    override val editorProfile: EditorProfile = EditorProfile(
        symbolKeys = listOf(
            "{", "}", "(", ")", "[", "]", ";", "\"", "'", "`", "<", ">", "=", "+", "-", "*", "/", "%", "!", "&", "|", "?", ".", ",", ":", "$",
        ),
        indentUnit = "  ",
        blockOpen = '{',
        blockClose = '}',
        starterFile = "let message: string = \"Hello\";\nconsole.log(message);\n",
        snippetKeys = listOf(SnippetKey("log", "console.log();", cursor = "console.log(".length)),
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
        Assembler.assemble(mode, code, given, driver)

    override fun check(source: String): List<Diagnostic> = guarded { analyze(source).diagnostics }

    override fun run(request: RunRequest): RunResult = try {
        val program = withInputs(request)
        val analysis = program.analysis
        val unit = analysis.program
        if (unit == null || analysis.diagnostics.isNotEmpty()) {
            RunResult.Rejected(analysis.diagnostics)
        } else {
            RunResult.Ran(onBigStack { Evaluator(unit, program.text, request.limits).run() })
        }
    } catch (e: UnsupportedAtRun) {
        RunResult.Rejected(listOf(Messages.unsupported(e.feature, e.span)))
    } catch (e: Exception) {
        RunResult.Rejected(listOf(Messages.couldNotRead()))
    } catch (e: StackOverflowError) {
        RunResult.Rejected(listOf(Messages.couldNotRead()))
    }

    /** A deep expression is a deep tree walk, so the run gets a stack of its own that is big enough, whatever thread called. */
    private fun <T> onBigStack(block: () -> T): T {
        var outcome: Result<T>? = null
        val worker = Thread(null, { outcome = runCatching(block) }, "javavisual-ts-run", RUN_STACK_BYTES)
        worker.start()
        worker.join()
        return outcome!!.getOrThrow()
    }

    /** The checked tree, or the reasons the program cannot run. */
    private class Analysis(val program: Program?, val diagnostics: List<Diagnostic>)

    /** The program that runs: the request's, with the inputs of a test in place. */
    private class Prepared(val text: String, val analysis: Analysis)

    private fun withInputs(request: RunRequest): Prepared {
        val source = request.source
        if (request.inputOverrides.isEmpty()) return Prepared(source, analyze(source))
        val tokens = Lexer(source).lex()
        if (FeatureScanner.scan(tokens).isNotEmpty()) return Prepared(source, analyze(source))
        val parsed = Parser(tokens).parse() as? ParseResult.Ok ?: return Prepared(source, analyze(source))
        return when (val result = InputOverrides.apply(source, parsed.program, request.inputOverrides)) {
            is InputOverrides.Result.Missing -> Prepared(source, Analysis(null, listOf(result.diagnostic)))
            is InputOverrides.Result.Replaced -> Prepared(result.source, analyze(result.source))
        }
    }

    /**
     * Feature scan first, because UNSUPPORTED wins over everything; then the one syntax error, if any; then the static checks
     * (which may find an unsupported library feature of their own, and that wins over the mistakes they found).
     */
    private fun analyze(source: String): Analysis {
        val tokens = Lexer(source).lex()
        val unsupported = FeatureScanner.scan(tokens)
        if (unsupported.isNotEmpty()) return Analysis(null, unsupported)
        return when (val result = Parser(tokens).parse()) {
            is ParseResult.Ok -> {
                val checked = Checker(result.program).check()
                when {
                    checked.unsupported.isNotEmpty() -> Analysis(null, checked.unsupported)
                    else -> Analysis(result.program, checked.compile)
                }
            }
            is ParseResult.Failed -> Analysis(null, listOf(syntaxDiagnostic(result.error, tokens)))
            is ParseResult.Unsupported -> Analysis(null, listOf(result.diagnostic))
        }
    }

    private fun syntaxDiagnostic(error: SyntaxError, tokens: List<TsToken>): Diagnostic =
        when (val problem = Braces.check(tokens)) {
            is Braces.Problem.Stray -> if (error.offset >= problem.token.start) Messages.braceWithoutOpen(problem.token.span) else error.diagnostic
            is Braces.Problem.Unclosed -> if (error.atEof) Messages.braceNeverClosed(problem.token.span) else error.diagnostic
            null -> error.diagnostic
        }

    /** No input may crash the app: any internal failure becomes one diagnostic. */
    private fun guarded(block: () -> List<Diagnostic>): List<Diagnostic> = try {
        block()
    } catch (e: Exception) {
        listOf(Messages.couldNotRead())
    } catch (e: StackOverflowError) {
        listOf(Messages.couldNotRead())
    }

    private fun kindOf(token: TsToken): TokenKind = when (token.type) {
        TokType.KEYWORD -> TokenKind.KEYWORD
        TokType.IDENT -> when {
            token.text in VALUE_WORDS || token.text in HIGHLIGHTED_WORDS -> TokenKind.KEYWORD
            token.text in TsWords.TYPE_NAMES -> TokenKind.TYPE
            // By convention a capitalized name with lower-case letters is a type or a built-in object; LIMIT is a constant.
            token.text[0].isUpperCase() && token.text.any { it.isLowerCase() } -> TokenKind.TYPE
            else -> TokenKind.IDENTIFIER
        }
        TokType.NUMBER, TokType.BIGINT -> TokenKind.NUMBER
        TokType.STRING, TokType.TEMPLATE -> TokenKind.STRING
        TokType.REGEX -> TokenKind.STRING
        TokType.COMMENT -> TokenKind.COMMENT
        TokType.OP -> if (token.text in TsWords.PUNCTUATION) TokenKind.PUNCTUATION else TokenKind.OPERATOR
        TokType.ERROR, TokType.EOF -> TokenKind.ERROR
    }

    private companion object {
        const val RUN_STACK_BYTES = 64L * 1024 * 1024
        val VALUE_WORDS = setOf("undefined", "NaN", "Infinity")
        val HIGHLIGHTED_WORDS = setOf(
            "let", "of", "as", "async", "await", "yield", "interface", "readonly", "declare", "namespace", "abstract", "implements",
            "private", "protected", "public", "static", "keyof", "satisfies",
        )
    }
}
