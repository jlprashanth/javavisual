package com.javavisual.lesson

import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.predictOptions
import com.javavisual.lesson.engine.testName
import com.javavisual.lesson.engine.traceTable
import com.javavisual.lesson.model.Ask
import com.javavisual.lesson.model.AskKind
import com.javavisual.lesson.model.Column
import com.javavisual.lesson.model.Hit
import com.javavisual.lesson.model.InputKind
import com.javavisual.lesson.model.PredictItem
import com.javavisual.lesson.model.Program
import com.javavisual.lesson.model.ProgramFrame
import com.javavisual.lesson.model.StepRef
import com.javavisual.lesson.model.TestCase
import com.javavisual.lesson.model.TraceItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** The derived answers LESSON_FORMAT section 13 lists for the example lesson, and the other kinds of question. */
class DeriveTest {
    private val example = TestLessons.example

    private fun answer(item: PredictItem) = predictAnswer(item, TestLessons.trace(item.program))

    @Test
    fun aTestIsNamedByItsInputs() {
        // The tests of the real lessons: one input, and two.
        assertEquals(listOf("n = 3", "n = 5", "n = 1", "n = 0", "n = 10"), example.write.tests.map(::testName))
        assertEquals("rows = 3, cols = 4", testName(TestLessons.day24.write.tests[0]))
        // The type may be anything, and the value may hold an equals sign.
        assertEquals("name = \"a=b\"", testName(TestCase(id = "t", given = listOf("  String name = \"a=b\";"))))
        assertEquals("ok = n == 3", testName(TestCase(id = "t", given = listOf("final boolean ok = n == 3;"))))
        // A line that declares nothing stays as it is.
        assertEquals("int n", testName(TestCase(id = "t", given = listOf("int n;"))))
        // TypeScript: the name before `:`, a type with spaces, and the `=>` of a function type.
        assertEquals("marks = [7, null, 0, 9]", testName(TestCase(id = "t", given = listOf("const marks: (number | null)[] = [7, null, 0, 9];"))))
        assertEquals("rooms = []", testName(TestCase(id = "t", given = listOf("interface Room { name: string; }", "const rooms: Room[] = [];"))))
        assertEquals("f = (x) => x + 1",testName(TestCase(id = "t", given = listOf("const f: (x: number) => number = (x) => x + 1;"))))
        // File mode: the inputs. Functions and types: what the lesson says to show.
        assertEquals("n = 5, name = \"Ada\"", testName(TestCase(id = "t", inputs = linkedMapOf("n" to "5", "name" to "\"Ada\""))))
        assertEquals("isPrime(7)", testName(TestCase(id = "t", driver = listOf("System.out.println(isPrime(7));"), show = "isPrime(7)")))
        assertEquals("t9", testName(TestCase(id = "t9")))
    }

    @Test
    fun theOutputQuestionGivesTheWholeOutput() {
        assertEquals("1\n22\n333\n", answer(example.predict[0]))
        // An empty line, then *, **, ***.
        assertEquals("\n*\n**\n***\n", answer(example.predict[2]))
    }

    @Test
    fun aChoiceOffersTheWrongAnswersAndTheRightOneInAnOrderThatNeverChanges() {
        val item = example.predict[0]
        val trace = TestLessons.trace(item.program)
        val options = predictOptions(example.id, item, trace)
        // The right answer is shown without its last line break, like the others.
        assertEquals(setOf("1\n12\n123", "111\n222\n333", "123\n123\n123", "1\n22\n333"), options.toSet())
        assertEquals(4, options.size)
        assertEquals(options, predictOptions(example.id, item, trace))
        // The same item id in another lesson does not have to give the same order.
        val orders = (1..20).map { predictOptions("lesson-$it", item, trace).indexOf("1\n22\n333") }.toSet()
        assertEquals(true, orders.size > 1)
    }

    @Test
    fun theCountQuestionCountsTheStepsOnTheLine() {
        assertEquals("10", answer(example.predict[1]))
    }

    @Test
    fun theVariableQuestionGivesTheValueAtTheEnd() {
        // Day 24, p2: count after 5 rounds of 3.
        assertEquals("15", answer(TestLessons.day24.predict[1]))
    }

    private fun ask(ask: Ask, vararg code: String) = PredictItem(
        id = "p9",
        prompt = "",
        program = Program(ProgramFrame.BODY, code.toList()),
        ask = ask,
        input = InputKind.TEXT,
        wrong = emptyList(),
        viz = emptyList(),
        review = "w1",
        warmupOk = false,
    )

    @Test
    fun aVariableCanBeAskedForAfterAnyStep() {
        val code = arrayOf("int x = 1;", "x = x + 4;", "x = x * 2;")
        assertEquals("10", answer(ask(Ask(AskKind.VARIABLE, name = "x"), *code)))
        assertEquals("5", answer(ask(Ask(AskKind.VARIABLE, name = "x", at = StepRef(line = 4)), *code)))
        assertEquals("1", answer(ask(Ask(AskKind.VARIABLE, name = "x", at = StepRef(line = 3)), *code)))
    }

    @Test
    fun valuesAreShownAsThePlayerShowsThem() {
        val code = arrayOf("String s = \"hi\";", "char c = 'a';", "double d = 7 / 2.0;", "boolean b = d > 3;")
        assertEquals("\"hi\"", answer(ask(Ask(AskKind.VARIABLE, name = "s"), *code)))
        assertEquals("'a'", answer(ask(Ask(AskKind.VARIABLE, name = "c"), *code)))
        assertEquals("3.5", answer(ask(Ask(AskKind.VARIABLE, name = "d"), *code)))
        assertEquals("true", answer(ask(Ask(AskKind.VARIABLE, name = "b"), *code)))
    }

    @Test
    fun theInnermostVariableOfThatNameIsMeant() {
        // At the last check of the loop its counter can still be seen; at the end it is gone.
        val code = arrayOf("int total = 0;", "for (int i = 1; i <= 3; i++) {", "    total += i;", "}")
        val lastCheck = StepRef(line = 4, event = "Condition", hit = Hit.Last)
        assertEquals("4", answer(ask(Ask(AskKind.VARIABLE, name = "i", at = lastCheck), *code)))
        assertThrows(IllegalArgumentException::class.java) { answer(ask(Ask(AskKind.VARIABLE, name = "i"), *code)) }
        assertThrows(IllegalArgumentException::class.java) { answer(ask(Ask(AskKind.VARIABLE, name = "nothing"), *code)) }
    }

    @Test
    fun aCountCanBeLimitedToOneEvent() {
        val code = arrayOf("for (int i = 1; i <= 3; i++) {", "}")
        assertEquals("4", answer(ask(Ask(AskKind.COUNT, line = 3, event = "Condition"), *code)))
        assertEquals("3", answer(ask(Ask(AskKind.COUNT, line = 3, event = "Assign"), *code)))
        assertEquals("8", answer(ask(Ask(AskKind.COUNT, line = 3), *code)))
        assertEquals("0", answer(ask(Ask(AskKind.COUNT, line = 9), *code)))
    }

    @Test
    fun theTableOfTheExampleHasSixRows() {
        val item = example.trace[0]
        val trace = TestLessons.trace(item.program)
        val key = traceTable(item, trace)
        assertEquals(
            listOf(
                listOf("1", "1", "1"),
                listOf("2", "1", "2"),
                listOf("2", "2", "3"),
                listOf("3", "1", "4"),
                listOf("3", "2", "5"),
                listOf("3", "3", "6"),
            ),
            key.cells,
        )
        assertEquals(6, key.rowSteps.size)
        // Every row is a run of line 6, count++, in the order they ran.
        assertEquals(key.rowSteps.sorted(), key.rowSteps)
        for (index in key.rowSteps) assertEquals(6, trace.steps[index].line)
    }

    @Test
    fun theTableOfDay24HasOneRowPerInnerStep() {
        val item = TestLessons.day24.trace[0]
        val key = traceTable(item, TestLessons.trace(item.program))
        assertEquals(listOf("1" to "1", "1" to "2", "2" to "1", "2" to "2", "3" to "1", "3" to "2"), key.cells.map { it[0] to it[1] })
    }

    @Test
    fun anOutputColumnShowsTheCurrentLineOrEverythingSoFar() {
        val item = TraceItem(
            id = "t9",
            prompt = "",
            program = Program(
                ProgramFrame.BODY,
                listOf("for (int i = 1; i <= 2; i++) {", "    for (int j = 1; j <= 2; j++) {", "        System.out.print(j);", "    }", "    System.out.println();", "}"),
            ),
            rows = StepRef(line = 5),
            columns = listOf(Column(`var` = "j"), Column(out = "line"), Column(out = "all")),
            given = emptyList(),
            viz = emptyList(),
        )
        val key = traceTable(item, TestLessons.trace(item.program))
        assertEquals(
            listOf(listOf("1", "1", "1"), listOf("2", "12", "12"), listOf("1", "1", "12\n1"), listOf("2", "12", "12\n12")),
            key.cells,
        )
    }

    @Test
    fun rowsOverSeveralLinesAreInTheOrderTheyRan() {
        val item = TraceItem(
            id = "t9",
            prompt = "",
            program = Program(ProgramFrame.BODY, listOf("int a = 5;", "int b = a / 2;", "a = a - b;")),
            rows = StepRef(lines = listOf(3, 4, 5)),
            columns = listOf(Column(`var` = "a")),
            given = emptyList(),
            viz = emptyList(),
        )
        val key = traceTable(item, TestLessons.trace(item.program))
        assertEquals(listOf(listOf("5"), listOf("5"), listOf("3")), key.cells)
        // b does not exist yet at the first row.
        val withB = item.copy(columns = listOf(Column(`var` = "b")))
        assertThrows(IllegalArgumentException::class.java) { traceTable(withB, TestLessons.trace(item.program)) }
    }
}
