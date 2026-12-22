package com.javavisual.lesson

import com.javavisual.interp.ts.NodeOracle
import com.javavisual.interp.ts.TsRuntime
import com.javavisual.lesson.engine.GenericFeedback
import com.javavisual.lesson.engine.Grader
import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.Programs
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.traceTable
import com.javavisual.lesson.load.LessonJson
import com.javavisual.lesson.model.Lesson
import com.javavisual.lesson.model.Program
import com.javavisual.lesson.validate.LessonValidator
import com.javavisual.trace.LanguageId
import com.javavisual.trace.Outcome
import com.javavisual.trace.RunResult
import com.javavisual.trace.RuntimeRegistry
import com.javavisual.trace.Trace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** The files of the TypeScript course and the interpreter that runs them. No lesson is retyped here. */
internal object TsLessons {
    private val assetsDir = File(System.getProperty("javavisual.assetsDir") ?: error("javavisual.assetsDir is not set; run the tests with Gradle"))
    val registry = RuntimeRegistry(listOf(TsRuntime()))
    val programs = Programs(registry)
    val courseText: String = File(assetsDir, "lessons/typescript/course.json").readText()
    val genericText: String = File(assetsDir, "feedback/generic_typescript.json").readText()
    val generic: GenericFeedback = LessonJson.parseGenericFeedback(genericText)
    val grader = Grader(programs, generic)

    fun lessonText(id: String): String? {
        val parts = id.split('-')
        if (parts.size != 3) return null
        return File(assetsDir, "lessons/${parts[0]}/${parts[1]}/$id.json").takeIf { it.isFile }?.readText()
    }

    fun lesson(id: String): Lesson = LessonJson.parseLesson(lessonText(id) ?: error("no lesson file for $id"))

    fun trace(program: Program): Trace = when (val ran = programs.run(LanguageId.TYPESCRIPT, program)) {
        is RunResult.Ran -> ran.trace
        is RunResult.Rejected -> throw AssertionError("rejected: ${ran.diagnostics}")
    }
}

/**
 * The TypeScript course (TS3 onward). The validator checks the form of every lesson against the rules of
 * LESSON_FORMAT section 11. In place of the JDK of rule V13, real Node.js runs every program and the real
 * TypeScript compiler checks it (ARCHITECTURE section 15.2): a program must be clean in tsc, and print and end
 * under Node as it does here, error name and message included.
 */
class TypeScriptLessonsTest {
    private val result = LessonValidator(TsLessons.programs).validate(TsLessons.courseText, TsLessons::lessonText, TsLessons.genericText)
    private val t1 = TsLessons.lesson("typescript-s01-l01")

    @Test
    fun theTooLongSentenceNamesALoopOnlyWhenTheProgramHasOne() {
        val rule = TsLessons.generic.rules.first { it.id == "output-too-long" }
        assertTrue("loop" !in rule.text)
        assertTrue(rule.loopText!!.endsWith("A loop runs too long."))
        fun hasLoop(vararg code: String) = TsLessons.programs.hasLoop(LanguageId.TYPESCRIPT, code.toList())
        assertTrue(hasLoop("for (const x of [1, 2]) {", "  console.log(x);", "}"))
        assertTrue(hasLoop("let i = 0;", "do { i++; } while (i < 3);"))
        assertFalse(hasLoop("// a loop for later", "console.log(\"while you wait\");", "[1].forEach((x) => console.log(x));"))
    }

    @Test
    fun everyLessonPassesEveryValidatorRule() {
        val problems = result.problems
        if (problems.isNotEmpty()) fail(problems.joinToString("\n", prefix = "${problems.size} problems in the TypeScript lesson files:\n"))
    }

    /** The oracle replaces rule V13; where Node.js or the compiler is not installed the test says so. */
    @Test
    fun everyProgramIsCleanInTscAndRunsUnderNodeAsItDoesHere() {
        assumeTrue("Node.js and TypeScript are not installed (npm ci in scripts/ts-tools)", NodeOracle.available)
        // A `file` Write's test gives its inputs to the runtime (RunRequest.inputOverrides); Node gets the same text with them in place.
        val sources = result.programs.associateWith { withInputs(it.source, it.request.inputOverrides) }
        val distinct = result.programs.distinctBy { sources.getValue(it) }
        assertTrue("the lessons have programs to check", distinct.size >= 20)
        val answers = NodeOracle.ask(distinct.mapIndexed { i, p -> "p$i" to sources.getValue(p) }.toMap())
        val failures = distinct.mapIndexedNotNull { i, program ->
            val node = answers.getValue("p$i")
            val outcome = program.trace.outcome
            val thrown = outcome as? Outcome.Uncaught
            when {
                node.diagnostics.isNotEmpty() -> "${program.where}: tsc reports ${node.diagnostics.joinToString { "TS${it.code} line ${it.line}" }}"
                node.timedOut -> "${program.where}: Node timed out"
                node.stdout != program.trace.stdout -> "${program.where}: Node prints ${node.stdout.quoted()}, here it prints ${program.trace.stdout.quoted()}"
                node.errorName != thrown?.typeName -> "${program.where}: Node ends with ${node.errorName}, here with ${thrown?.typeName}"
                thrown != null && node.errorMessage != thrown.message -> "${program.where}: Node's message is ${node.errorMessage}, here ${thrown.message}"
                else -> null
            }
        }
        if (failures.isNotEmpty()) fail(failures.joinToString("\n", prefix = "${failures.size} programs differ from Node or tsc:\n"))
    }

    /**
     * The program with the inputs of a test in place: the initializer of the first top-level `const` or `let` of each
     * name is replaced by the test's text, as `InputOverrides` of the runtime does (T17, the first `file` Write of the course).
     */
    private fun withInputs(source: String, inputs: Map<String, String>): String {
        var text = source
        for ((name, value) in inputs) {
            val declaration = Regex("(?m)^((?:const|let) ${Regex.escape(name)}\\b[^=\n]*= ).*;$")
            assertTrue("a top-level declaration of $name", declaration.containsMatchIn(text))
            val found = declaration.find(text)!!
            text = text.substring(0, found.range.first) + found.groupValues[1] + value + ";" + text.substring(found.range.last + 1)
        }
        return text
    }

    /** T17's six tests each run the file with their own steps and broken: six different programs, which Node gets with the inputs in place. */
    @Test
    fun aFileWritesInputsAreAppliedBeforeNodeSeesTheProgram() {
        val t17 = TsLessons.lesson("typescript-s01-l17")
        val runs = result.programs.filter { it.where.startsWith("typescript-s01-l17.json write") && "mutant" !in it.where }
        assertTrue("the solution's six tests are among the checked programs", runs.size >= 6)
        val texts = t17.write.tests.map { test -> withInputs(t17.write.solution.joinToString("\n"), test.inputs) }
        assertEquals(6, texts.toSet().size)
        for (test in t17.write.tests) {
            assertTrue(test.inputs.getValue("steps") in texts[t17.write.tests.indexOf(test)])
        }
    }

    private fun String.quoted() = "\"" + replace("\n", "\\n") + "\""

    @Test
    fun theCourseListsDayOneAndItsLessonHasNoWarmUp() {
        val course = LessonJson.parseCourse(TsLessons.courseText)
        assertEquals("typescript", course.language)
        assertEquals((1..17).map { "typescript-s01-l%02d".format(it) }, course.lessonIds)
        assertEquals(1, t1.day)
        assertEquals(null, t1.warmup)
    }

    @Test
    fun thePredictAnswersAreTheOnesTheWrongAnswersAreWrongAbout() {
        val answers = t1.predict.map { predictAnswer(it, TsLessons.trace(it.program)).lines().joinToString("\n") { l -> l.trimEnd() }.trimEnd('\n') }
        assertEquals(listOf("3", "2\n1", "undefined\n5"), answers)
    }

    @Test
    fun theTraceTableHoldsTheValuesItsColumnNotesTalkAbout() {
        val item = t1.trace[0]
        val cells = traceTable(item, TsLessons.trace(item.program)).cells.map { row -> row.map { it.trim() } }
        assertEquals(listOf(listOf("1", "1", "1"), listOf("2", "4", "5"), listOf("3", "9", "14"), listOf("4", "16", "30")), cells)
    }

    @Test
    fun theWatchSegmentsShowWhatTheNotesSay() {
        val outputs = t1.watch.map { TsLessons.trace(it.program) }
        assertEquals(listOf("12\n", "4\n12\n", ""), outputs.map { it.stdout })
        val crash = outputs[2].outcome as Outcome.Uncaught
        assertEquals("ReferenceError", crash.typeName)
        assertEquals("Cannot access 'limit' before initialization", crash.message)
    }

    /** Quality bar item 3: the second segment is the first with the keyword changed. */
    @Test
    fun theSecondWatchIsTheFirstWithVarInPlaceOfLetAndConst() {
        val a = t1.watch[0].program.code
        val b = t1.watch[1].program.code
        assertTrue(a.take(5).zip(b.take(5)).all { (x, y) -> x.replace(Regex("\\b(let|const|var)\\b"), "_") == y.replace(Regex("\\b(let|const|var)\\b"), "_") })
    }

    @Test
    fun theBuggyCodeOfTheFixFailsAndTheFixedCodePasses() {
        val fix = t1.fix
        val buggy = TsLessons.grader.runTests(t1, fix.mode, fix.code, fix.tests, fix.fixed)
        val fixed = TsLessons.grader.runTests(t1, fix.mode, fix.fixed, fix.tests, fix.fixed)
        assertTrue("the fixed code passes every test", fixed.results.all { it.passed })
        assertTrue("the buggy code fails a test", buggy.results.any { !it.passed })
    }

    @Test
    fun theReferenceSolutionPassesAndEveryMutantIsRecognisedAndReturnsItsWhy() {
        val write = t1.write
        assertTrue(TsLessons.grader.runTests(t1, write.mode, write.solution, write.tests, write.solution).passed)
        for (mutant in write.mutants) {
            val code = Misconceptions.mutate(write.solution, mutant)!!
            val report = TsLessons.grader.runTests(t1, write.mode, code, write.tests, write.solution)
            assertTrue("${mutant.id}: it fails a test", !report.passed)
            assertTrue("${mutant.id}: it compiles", report.rejected.isEmpty())
            val feedback = TsLessons.grader.explain(t1, report, write.mutants, write.solution, write.tests)
            assertEquals(mutant.id, mutant.why, feedback.why)
            assertEquals(mutant.id, mutant.id, feedback.misconceptionId)
        }
    }

    @Test
    fun theWriteHasTheExpectedAnswersForItsTests() {
        val write = t1.write
        val outputs = write.tests.map { test ->
            TsLessons.trace(Program(com.javavisual.lesson.model.ProgramFrame.BODY, test.given + write.solution)).stdout.trim()
        }
        assertEquals(listOf("9", "25", "1", "0", "100"), outputs)
    }
}
