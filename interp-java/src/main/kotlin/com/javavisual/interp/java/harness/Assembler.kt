package com.javavisual.interp.java.harness

import com.javavisual.trace.Assembled
import com.javavisual.trace.WriteMode

/** Builds a complete program from lesson pieces (INTERPRETER_SPEC section 10.1). */
internal object Assembler {
    private const val BODY_INDENT = 8
    private const val FUNCTIONS_INDENT = 4
    private const val DRIVER_INDENT = 8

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
            WriteMode.FUNCTIONS -> {
                // The learner's methods (and the static fields that may come before them) sit in the class;
                // the generated main below them is read-only, and its body is the test's driver.
                require(given.isEmpty()) { "FUNCTIONS mode takes a driver, not given lines" }
                val driverLines = lines(driver)
                val all = ArrayList<String>()
                all.add("public class Main {")
                codeLines.mapTo(all) { indent(it, FUNCTIONS_INDENT) }
                all.add("")
                all.add("    public static void main(String[] args) {")
                driverLines.mapTo(all) { indent(it, DRIVER_INDENT) }
                all.add("    }")
                all.add("}")
                Assembled(
                    source = all.joinToString("\n", postfix = "\n"),
                    editableFromLine = 2,
                    editableLineCount = codeLines.size,
                    indent = FUNCTIONS_INDENT,
                )
            }
            WriteMode.TYPES -> {
                // The learner's classes come first, from line 1, as they would in a file; the generated
                // `Main` below them is read-only, and its `main` body is the test's driver.
                require(given.isEmpty()) { "TYPES mode takes a driver, not given lines" }
                val driverLines = lines(driver)
                val all = ArrayList<String>()
                codeLines.mapTo(all) { it }
                all.add("")
                all.add("public class Main {")
                all.add("    public static void main(String[] args) {")
                driverLines.mapTo(all) { indent(it, DRIVER_INDENT) }
                all.add("    }")
                all.add("}")
                Assembled(
                    source = all.joinToString("\n", postfix = "\n"),
                    editableFromLine = 1,
                    editableLineCount = codeLines.size,
                    indent = 0,
                )
            }
        }
    }

    /** One entry per line, whether the caller passed lines or whole pieces of text. */
    private fun lines(pieces: List<String>): List<String> = pieces.flatMap { it.split("\n") }.map { it.trimEnd('\r') }

    /** Empty lines stay empty, so no line ends in blanks. */
    private fun indent(line: String, by: Int): String = if (line.isBlank()) "" else " ".repeat(by) + line
}
