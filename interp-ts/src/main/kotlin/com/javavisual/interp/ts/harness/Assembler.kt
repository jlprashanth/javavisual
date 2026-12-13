package com.javavisual.interp.ts.harness

import com.javavisual.trace.Assembled
import com.javavisual.trace.WriteMode

/**
 * Builds a complete program from the pieces of a lesson (INTERPRETER_SPEC section 10.1, for a language whose programs are
 * plain scripts): there is no class or `main` to put the learner's lines in, so nothing is moved and nothing is wrapped.
 *
 *  - `BODY`: the given lines, then the learner's code.
 *  - `FUNCTIONS` and `TYPES`: the learner's code, a blank line, then the driver (the lines that call it).
 *  - `FILE`: the learner's code alone; `given` and `driver` must be empty.
 */
internal object Assembler {
    fun assemble(mode: WriteMode, code: List<String>, given: List<String>, driver: List<String>): Assembled {
        val lines = ArrayList<String>()
        val editableFrom: Int
        when (mode) {
            WriteMode.BODY -> {
                require(driver.isEmpty()) { "BODY mode takes no driver lines" }
                lines.addAll(given)
                editableFrom = lines.size + 1
                lines.addAll(code)
            }
            WriteMode.FUNCTIONS, WriteMode.TYPES -> {
                require(given.isEmpty()) { "$mode mode takes no given lines" }
                editableFrom = 1
                lines.addAll(code)
                lines.add("")
                lines.addAll(driver)
            }
            WriteMode.FILE -> {
                require(given.isEmpty() && driver.isEmpty()) { "FILE mode takes no given or driver lines" }
                editableFrom = 1
                lines.addAll(code)
            }
        }
        return Assembled(lines.joinToString("\n", postfix = "\n"), editableFrom, code.size, indent = 0)
    }
}
