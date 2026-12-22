package com.javavisual.lesson

import com.javavisual.lesson.engine.Feedback
import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.TestReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * TS8: a wrong Write of a TypeScript lesson (`functions` and `types` mode) is told by the same rules as a Java one
 * (LESSON_FORMAT section 10), from the diagnostics of `:interp-ts`. Each case runs the learner's code against the lesson's
 * real tests through `Grader`, and expects the rule and the call the sentence names. The mapping from tsc's codes is
 * `TypeScriptDriverRules`; its per-code cases, checked against the real tsc, are in `MisconceptionsTest`.
 */
class TypeScriptDriverFeedbackTest {
    private val grader = TsLessons.grader

    private class Told(val feedback: Feedback, val report: TestReport)

    private fun told(lessonId: String, code: String): Told {
        val lesson = TsLessons.lesson(lessonId)
        val write = lesson.write
        val report = grader.runTests(lesson, write.mode, code.trimIndent().split('\n'), write.tests, write.solution)
        assertTrue("the program is rejected:\n$code", report.rejected.isNotEmpty())
        assertTrue(report.results.isEmpty())
        return Told(grader.explain(lesson, report, write.mutants, write.solution, write.tests), report)
    }

    private fun assertRule(rule: String, sentence: String, told: Told) {
        assertEquals(rule, told.feedback.misconceptionId)
        assertEquals(sentence, told.feedback.why)
        // The headline is the compiler's own sentence; there is nothing to replay for a program that did not run.
        assertEquals(told.report.rejected.first().message, told.feedback.headline)
        assertNull(told.feedback.replay)
    }

    private val item = "interface Item {\n  name: string;\n  price: number | string;\n}"

    // ---- T6: total(items) ----

    @Test
    fun t6AFunctionWithAnotherNameIsNotFound() {
        val told = told("typescript-s01-l06", "$item\nfunction sum(items: Item[]): number {\n  return 0;\n}")
        assertRule("no-such-function", "total([tea 2, cake \"3.5\"]) was not found. Check the name of your function.", told)
    }

    @Test
    fun t6AFunctionWithoutTheParameterDoesNotFit() {
        val told = told("typescript-s01-l06", "$item\nfunction total(): number {\n  return 0;\n}")
        assertRule("wrong-parameters", "total([tea 2, cake \"3.5\"]) does not fit the parameters of your function. Check how many there are and their types.", told)
    }

    @Test
    fun t6AFunctionWithAParameterOfAnotherTypeDoesNotFit() {
        val told = told("typescript-s01-l06", "$item\nfunction total(items: string): number {\n  return 0;\n}")
        assertEquals("wrong-parameters", told.feedback.misconceptionId)
    }

    @Test
    fun t6AFunctionThatLogsInPlaceOfReturningIsToldItNeedsToReturn() {
        val told = told("typescript-s01-l06", "$item\nfunction total(items: Item[]): number {\n  let sum = 0;\n  for (const item of items) {\n    sum = sum + Number(item.price);\n  }\n  console.log(sum);\n}")
        assertRule("prints-instead-of-returns", "total([tea 2, cake \"3.5\"]) needs a value back. Your function logs instead of returning.", told)
        // The error is on the learner's own function line; the headline is the compiler's.
        assertEquals("TS2355", told.report.rejected.first().code)
    }

    @Test
    fun aFunctionThatReturnsSomethingElseButRunsIsAWrongOutputNotARejection() {
        val lesson = TsLessons.lesson("typescript-s01-l06")
        val write = lesson.write
        val code = "$item\nfunction total(items: Item[]): string {\n  return \"x\";\n}".split('\n')
        val report = grader.runTests(lesson, write.mode, code, write.tests, write.solution)
        assertTrue(report.rejected.isEmpty())
        assertTrue(report.results.any { !it.passed })
    }

    // ---- T9: older(people, age) gives an array ----

    @Test
    fun t9AFunctionThatGivesBackANumberWhereAnArrayIsReadIsAWrongReturnType() {
        val told = told("typescript-s01-l09", "interface Person {\n  name: string;\n  age: number;\n}\nfunction older(people: Person[], age: number): number {\n  return 0;\n}")
        assertEquals("wrong-return-type", told.feedback.misconceptionId)
        assertEquals("TS7053", told.report.rejected.first().code)
    }

    // ---- T10: stockReport(items) ----

    @Test
    fun t10AFunctionWithAnotherNameIsNotFound() {
        val told = told("typescript-s01-l10", "interface Item {\n  name: string;\n  price: number;\n  inStock: boolean;\n}\nfunction report(items: Item[]): string {\n  return \"\";\n}")
        assertEquals("no-such-function", told.feedback.misconceptionId)
        assertTrue(told.feedback.why!!, told.feedback.why!!.startsWith("stockReport([pen 2 yes, ink 5 no, pad 3 yes]) was not found."))
    }

    @Test
    fun t10AnItemTypeWithoutTheFieldsTheTestGivesDoesNotFitTheParameters() {
        val told = told("typescript-s01-l10", "interface Item {\n  name: string;\n  price: number;\n}\nfunction stockReport(items: Item[]): string {\n  return \"\";\n}")
        assertEquals("TS2353", told.report.rejected.first().code)
        assertEquals("wrong-parameters", told.feedback.misconceptionId)
    }

    @Test
    fun t10AFunctionThatLogsInPlaceOfReturningIsToldItNeedsToReturn() {
        val told = told("typescript-s01-l10", "interface Item {\n  name: string;\n  price: number;\n  inStock: boolean;\n}\nfunction stockReport(items: Item[]): string {\n  console.log(\"in stock\");\n}")
        assertEquals("prints-instead-of-returns", told.feedback.misconceptionId)
        assertTrue(told.feedback.why!!, told.feedback.why!!.startsWith("stockReport([pen 2 yes, ink 5 no, pad 3 yes]) needs a value back."))
    }

    // ---- T11: class Playlist ----

    @Test
    fun t11AClassWithAnotherNameIsNotFound() {
        val told = told("typescript-s01-l11", "class Playlst {\n  add(song: string): void {}\n}")
        assertRule("no-such-class", "a, b; next 3 times needs a class that was not found. Check the name of your class.", told)
    }

    @Test
    fun t11AClassWithoutTheMethodTheTestCallsIsMissingAMethod() {
        val told = told("typescript-s01-l11", "class Playlist {\n  constructor(public name: string) {}\n  add(song: string): void {}\n}")
        assertRule("no-such-method", "a, b; next 3 times needs a method that your class does not have. Check the name of the method and which class it is in.", told)
    }

    @Test
    fun theSameCompilerSentenceOnTheTestsLinesIsListedOnce() {
        val told = told("typescript-s01-l11", "class Playlist {\n  constructor(public name: string) {}\n  add(song: string): void {}\n}")
        // The test calls next() three times on one line: the compiler says the same thing three times.
        assertEquals(3, told.report.rejected.size)
        val listed = Misconceptions.forLearner(told.report.rejected, told.report.rejectedIn)
        assertEquals(1, listed.size)
        assertEquals(told.report.rejected.first(), listed.single())
    }

    @Test
    fun theSameSentenceOnTheLearnersOwnLinesStaysOnEveryLine() {
        val told = told("typescript-s01-l11", "class Playlist {\n  constructor(public name: string) {}\n  add(song: string): void {\n    const a: number = song;\n    const b: number = song;\n  }\n  next(): string {\n    return \"\";\n  }\n}")
        val listed = Misconceptions.forLearner(told.report.rejected, told.report.rejectedIn)
        assertEquals(2, listed.size)
        assertEquals(listed[0].message, listed[1].message)
    }

    @Test
    fun t11AClassWithoutTheFieldTheTestReadsIsMissingAProperty() {
        val told = told(
            "typescript-s01-l11",
            "class Playlist {\n  constructor(title: string) {}\n  add(song: string): void {}\n  next(): string {\n    return \"\";\n  }\n}",
        )
        assertEquals("TS2339", told.report.rejected.first().code)
        assertRule("no-such-field", "a, b; next 3 times needs a property that your class does not have. Check the name of the property and which class it is in.", told)
    }

    @Test
    fun t11APrivateFieldTheTestReadsIsPrivate() {
        val told = told(
            "typescript-s01-l11",
            "class Playlist {\n  constructor(private name: string) {}\n  add(song: string): void {}\n  next(): string {\n    return \"\";\n  }\n}",
        )
        assertRule("private-member", "a, b; next 3 times uses something that is private. The test is outside your class, so it cannot reach it.", told)
    }

    @Test
    fun t11AConstructorThatTakesNothingIsAWrongConstructor() {
        val told = told("typescript-s01-l11", "class Playlist {\n  name = \"\";\n  add(song: string): void {}\n  next(): string {\n    return \"\";\n  }\n}")
        assertRule("wrong-constructor", "a, b; next 3 times makes an object with values that no constructor of yours takes. Check how many there are and their types.", told)
    }

    @Test
    fun t11AMethodThatTakesANumberWhereTheTestGivesTextDoesNotFit() {
        val told = told("typescript-s01-l11", "class Playlist {\n  constructor(public name: string) {}\n  add(song: number): void {}\n  next(): string {\n    return \"\";\n  }\n}")
        assertEquals("wrong-parameters", told.feedback.misconceptionId)
    }

    // ---- T13: check(n) gives a Promise ----

    @Test
    fun t13AFunctionThatGivesBackNoPromiseIsAWrongReturnType() {
        val told = told("typescript-s01-l13", "function check(n: number): number {\n  return n;\n}")
        assertEquals("TS2339", told.report.rejected.first().code)
        assertEquals("wrong-return-type", told.feedback.misconceptionId)
        assertNotNull(told.feedback.why)
    }
}
