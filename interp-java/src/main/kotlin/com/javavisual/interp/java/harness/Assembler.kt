package com.javavisual.interp.java.harness

import com.javavisual.trace.Assembled
import com.javavisual.trace.WriteMode

/** Builds a complete program from lesson pieces (INTERPRETER_SPEC section 10.1). */
internal object Assembler {
    private const val BODY_INDENT = 8

    fun assemble(mode: WriteMode, code: List<String>, given: List<String>, driver: List<String>): Assembled {
        val codeLines = lines(code)
        return when (mode) {
            WriteMode.BODY -> {
                val givenLines = lines(given)
                val all = ArrayList<String>()
                all.add("public class Main {")
                all.add("    public static void main(String[] args) {")
                givenLines.mapTo(all) { indent(it, BODY_INDENT) }
                codeLines.mapTo(all) { indent(it, BODY_INDENT) }
                all.add("    }")
                all.add("}")
                Assembled(
                    source = all.joinToString("\n", postfix = "\n"),
                    editableFromLine = 3 + givenLines.size,
                    editableLineCount = codeLines.size,
                    indent = BODY_INDENT,
                )
            }
            WriteMode.FILE -> {
                require(given.isEmpty() && driver.isEmpty()) { "FILE mode takes code only" }
                Assembled(
                    source = codeLines.joinToString("\n", postfix = "\n"),
                    editableFromLine = 1,
                    editableLineCount = codeLines.size,
                    indent = 0,
                )
            }
            WriteMode.FUNCTIONS, WriteMode.TYPES ->
                throw UnsupportedOperationException("assemble does not build $mode programs yet")
        }
    }

    /** One entry per line, whether the caller passed lines or whole pieces of text. */
    private fun lines(pieces: List<String>): List<String> = pieces.flatMap { it.split("\n") }.map { it.trimEnd('\r') }

    /** Empty lines stay empty, so no line ends in blanks. */
    private fun indent(line: String, by: Int): String = if (line.isBlank()) "" else " ".repeat(by) + line
}
