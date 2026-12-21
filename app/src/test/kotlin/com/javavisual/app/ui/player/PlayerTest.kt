package com.javavisual.app.ui.player

import androidx.compose.ui.graphics.Color
import com.javavisual.app.lang.buildRegistry
import com.javavisual.app.ui.theme.LightCodeColors
import com.javavisual.trace.Event
import com.javavisual.trace.HeapId
import com.javavisual.trace.LanguageId
import com.javavisual.trace.LimitKind
import com.javavisual.trace.Outcome
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.Span
import com.javavisual.trace.TextObj
import com.javavisual.trace.Token
import com.javavisual.trace.Trace
import com.javavisual.trace.Value
import com.javavisual.trace.WriteMode
import com.javavisual.trace.viz.VizSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The parts of the player that are plain functions of a trace. */
class PlayerTest {
    private val source = """
        public class Main {
            public static void main(String[] args) {
                int i = 5;
                String s = "a";
                {
                    int inner = i++;
                    System.out.println(inner);
                }
                System.out.print(s);
            }
        }
    """.trimIndent() + "\n"

    private fun run(program: String): Trace = (buildRegistry().get(LanguageId.JAVA).run(RunRequest(program)) as RunResult.Ran).trace

    private val trace: Trace = run(source)

    private fun inMain(body: String): String =
        "public class Main {\n    public static void main(String[] args) {\n$body\n    }\n}\n"

    // ---- PlayerState ----

    @Test
    fun startsAtTheFirstStepAndTheCounterReadsOneOfTotal() {
        val state = PlayerState(trace)
        assertEquals(0, state.stepIndex)
        assertTrue(state.atStart)
        assertFalse(state.atEnd)
        assertEquals(Event.Start, state.step.event)
        // Start, i, s, i++, inner, println, print, End.
        assertEquals(8, trace.steps.size)
        assertEquals(7, state.lastIndex)
    }

    @Test
    fun steppingStaysInsideTheTrace() {
        val state = PlayerState(trace)
        state.back()
        assertEquals(0, state.stepIndex)
        state.forward()
        state.forward()
        assertEquals(2, state.stepIndex)
        state.last()
        assertTrue(state.atEnd)
        state.forward()
        assertEquals(7, state.stepIndex)
        state.seek(-3)
        assertEquals(0, state.stepIndex)
        state.seek(99)
        assertEquals(7, state.stepIndex)
        state.first()
        assertTrue(state.atStart)
        assertEquals(5, PlayerState(trace, initialStep = 5).stepIndex)
    }

    @Test
    fun steppingBackShowsExactlyWhatWasThereBefore() {
        val state = PlayerState(trace)
        val forward = ArrayList<String>()
        repeat(trace.steps.size) {
            forward.add(snapshot(state))
            state.forward()
        }
        val backward = ArrayList<String>()
        repeat(trace.steps.size) {
            backward.add(snapshot(state))
            state.back()
        }
        assertEquals(forward, backward.reversed())
        assertEquals(trace.steps.size, forward.toSet().size)
    }

    private fun snapshot(state: PlayerState): String {
        val step = state.step
        val variables = shownScopes(step.frames.last()).joinToString(" | ") { scope ->
            scope.variables.joinToString { it.name + "=" + valueText(it.value, step.heap) }
        }
        return "${state.stepIndex}: line ${step.line}; $variables; out=${state.trace.stdout.substring(0, step.outLen)}; ${step.narration}"
    }

    // ---- Loops ----

    private val triangle = inMain(
        "int n = 3;\nfor (int i = 1; i <= n; i++) {\n    for (int j = 1; j <= i; j++) {\n        System.out.print(\"*\");\n    }\n    System.out.println();\n}",
    )

    @Test
    fun steppingBackThroughANestedLoopShowsExactlyWhatWasThereBefore() {
        val state = PlayerState(run(triangle))
        val forward = ArrayList<String>()
        repeat(state.trace.steps.size) {
            forward.add(snapshot(state))
            state.forward()
        }
        val backward = ArrayList<String>()
        repeat(state.trace.steps.size) {
            backward.add(snapshot(state))
            state.back()
        }
        assertEquals(forward, backward.reversed())
        assertEquals("*\n**\n***\n", state.trace.stdout)
    }

    @Test
    fun theInnerCounterSitsInABoxInsideTheOuterOneAndGoesWhenItsLoopEnds() {
        val nested = run(triangle)
        val print = nested.steps.first { it.event is Event.Print }
        assertEquals(
            listOf(listOf("n"), listOf("i"), listOf("j")),
            shownScopes(print.frames.last()).map { scope -> scope.variables.map { it.name } },
        )
        // `System.out.println();` runs after the inner loop: its box is gone.
        val afterInner = nested.steps.first { it.line == 8 }
        assertEquals(Event.Print("\n"), afterInner.event)
        assertEquals(listOf(listOf("n"), listOf("i")), shownScopes(afterInner.frames.last()).map { scope -> scope.variables.map { it.name } })
    }

    @Test
    fun aLoopThatNeverEndsGivesATraceThatStopsAtTheLimit() {
        val endless = run(inMain("int i = 0;\nwhile (i < 3) {\n}"))
        assertEquals(Outcome.LimitHit(LimitKind.STEPS), endless.outcome)
        assertEquals(20_000, endless.steps.size)
        assertEquals("20,000", countText(endless.steps.size))
        assertEquals("1,000", countText(1000))
        assertEquals("8", countText(8))
        val state = PlayerState(endless)
        state.last()
        assertTrue(state.atEnd)
        assertEquals(19_999, state.stepIndex)
    }

    @Test
    fun playingPausesByItselfAtTheLastStep() {
        val state = PlayerState(trace)
        state.playing = true
        state.seek(state.lastIndex - 1)
        assertTrue(state.playing)
        state.forward()
        assertFalse(state.playing)
    }

    // ---- Tabs ----

    @Test
    fun variablesIsFirstThenOneTabPerVisualizerAndOutputIsAlwaysThere() {
        // Nothing picked: Variables and the plain console.
        assertEquals(listOf(PlayerTab.Variables, PlayerTab.Console), playerTabs(emptyList()))
        // The character grid is the Output tab, so the console is not added.
        val grid = VizSpec.CounterGrid(4, 5)
        assertEquals(
            listOf(PlayerTab.Variables, PlayerTab.Viz(grid), PlayerTab.Viz(VizSpec.CharGrid)),
            playerTabs(listOf(grid, VizSpec.CharGrid)),
        )
        val table = VizSpec.IterationTable(5, listOf("i"))
        assertEquals(listOf(PlayerTab.Variables, PlayerTab.Viz(table), PlayerTab.Console), playerTabs(listOf(table)))
    }

    @Test
    fun thePlayerOpensOnTheFirstVisualizerThatIsBuilt() {
        assertEquals(0, initialTab(playerTabs(emptyList())))
        assertEquals(1, initialTab(playerTabs(listOf(VizSpec.CounterGrid(4, 5), VizSpec.CharGrid))))
        assertEquals(1, initialTab(playerTabs(listOf(VizSpec.CharGrid))))
        // The Pipeline view is built (M52): it opens first, ahead of the table. All twelve views are built, so no tab is a placeholder.
        assertEquals(1, initialTab(playerTabs(listOf(VizSpec.StreamPipeline))))
        assertEquals(1, initialTab(playerTabs(listOf(VizSpec.StreamPipeline, VizSpec.IterationTable(5, listOf("n"))))))
        // The Unwind view is built: it opens first.
        assertEquals(1, initialTab(playerTabs(listOf(VizSpec.ExceptionUnwind))))
        // The Digits view is built: it opens first, ahead of the table.
        assertEquals(1, initialTab(playerTabs(listOf(VizSpec.DigitPeel("n"), VizSpec.IterationTable(5, listOf("n"))))))
    }

    // ---- Variables panel ----

    @Test
    fun onlyScopesWithVariablesGetABoxAndABlockIsInsideItsParent() {
        assertTrue(shownScopes(trace.steps[0].frames.last()).isEmpty())
        val inBlock = trace.steps.first { (it.event as? Event.Declare)?.loc?.name == "inner" }
        val scopes = shownScopes(inBlock.frames.last())
        assertEquals(listOf(listOf("i", "s"), listOf("inner")), scopes.map { scope -> scope.variables.map { it.name } })
        // When the block has ended its box is gone.
        assertEquals(1, shownScopes(trace.steps.last().frames.last()).size)
    }

    @Test
    fun valuesAreWrittenAsShowDoesAndAReferenceGetsAnArrow() {
        val heap = mapOf(HeapId(1) to TextObj(HeapId(1), "String", "a", true))
        assertEquals("5", valueText(Value.Prim("int", "5"), heap))
        assertEquals("'x'", valueText(Value.Prim("char", "x"), heap))
        assertEquals("?", valueText(Value.Unset, heap))
        assertEquals("null", valueText(Value.Null, heap))
        assertEquals("→ \"a\"", valueText(Value.Ref(HeapId(1)), heap))
    }

    @Test
    fun theVariableAStepWroteIsKnownFromItsEvent() {
        assertNull(writtenBy(trace.steps[0].event))
        val declare = trace.steps[1]
        assertEquals("i", (writtenBy(declare.event) as com.javavisual.trace.Loc.Local).name)
        val increment = trace.steps[3]
        assertTrue(increment.event is Event.Assign)
        assertEquals("i", (writtenBy(increment.event) as com.javavisual.trace.Loc.Local).name)
    }

    // ---- Output pane ----

    @Test
    fun theOutputPaneKnowsWhatTheCurrentStepPrinted() {
        val println = trace.steps.first { it.event is Event.Print }
        assertEquals("5\n", trace.stdout.substring(0, println.outLen))
        assertEquals(2, printedBy(println))
        assertEquals(0, printedBy(trace.steps[1]))
        assertEquals("5\na", trace.stdout)
        assertEquals(1, printedBy(trace.steps[6]))
    }

    // ---- Code pane ----

    @Test
    fun aSpanBecomesACharacterRange() {
        val text = "ab\ncdef\n\ngh"
        val starts = lineStarts(text)
        assertEquals(listOf(0, 3, 8, 9), starts.toList())
        assertEquals(4 to 6, offsets(text, starts, Span(2, 2, 2, 4)))
        assertEquals(0 to 11, offsets(text, starts, Span(1, 1, 4, 3)))
        // Out of range never throws.
        assertEquals(11 to 11, offsets(text, starts, Span(9, 1, 9, 5)))
        assertEquals(9 to 11, offsets(text, starts, Span(4, 1, 4, 80)))
    }

    @Test
    fun theUnderlinedPartOfAStepIsTheCodeItIsAbout() {
        val text = source.trimEnd('\n')
        val starts = lineStarts(text)
        val increment = trace.steps[3]
        val (from, to) = offsets(text, starts, increment.span)
        assertEquals("i++", text.substring(from, to))
        val declare = trace.steps[1]
        val (a, b) = offsets(text, starts, declare.span)
        assertEquals("i = 5", text.substring(a, b))
    }

    // ---- Colors and dimmed wrapper lines (playerState, CodePane) ----

    private val registry = buildRegistry()
    private val runtime = registry.get(LanguageId.JAVA)

    @Test
    fun thePlayerOfTheLabHasTheTokensOfItsSourceAndDimsNothing() {
        val state = playerState(trace, registry)
        assertEquals(runtime.tokenize(trace.source), state.tokens)
        assertTrue(state.tokens.isNotEmpty())
        assertNull(state.editableLines)
        assertEquals(0, state.stepIndex)
        assertEquals(5, playerState(trace, registry, initialStep = 5).stepIndex)
        // Made by hand, a state has no colors and dims nothing.
        assertEquals(emptyList<Token>(), PlayerState(trace).tokens)
        assertNull(PlayerState(trace).editableLines)
    }

    @Test
    fun theEditableLinesOfABodyProgramAreItsCodeLines() {
        val code = listOf("int n = 2;", "for (int i = 1; i <= n; i++) {", "    System.out.println(i);", "}")
        val assembled = runtime.assemble(WriteMode.BODY, code)
        val ran = run(assembled.source)
        val state = playerState(ran, registry, assembled)
        assertEquals(3..6, state.editableLines)
        assertEquals(runtime.tokenize(ran.source), state.tokens)
        val lines = ran.source.trimEnd().split('\n')
        assertEquals(code.map { it.trim() }, state.editableLines!!.map { lines[it - 1].trim() })
        // Above the code: the class line and the main line. Below it: the two closing braces.
        assertEquals(listOf(1, 2, 7, 8), (1..lines.size).filter { it !in state.editableLines!! })
        // The lines a test adds in front of the code are not the learner's either.
        val given = runtime.assemble(WriteMode.BODY, code.drop(1), given = listOf("int n = 2;"))
        assertEquals(4..6, playerState(run(given.source), registry, given).editableLines)
    }

    @Test
    fun aWholeFileHasNoWrapperLines() {
        val assembled = runtime.assemble(WriteMode.FILE, source.trimEnd().split('\n'))
        val state = playerState(run(assembled.source), registry, assembled)
        assertEquals(1..11, state.editableLines)
    }

    private val colors = LightCodeColors
    private val dim = Color(0x11223344)

    /** The color of each character of [text] after [codeText]; null where it has the plain code color. */
    private fun colorsOf(text: String, tokens: List<Token>, editable: IntRange?): List<Color?> {
        val styled = codeText(text, lineStarts(text), tokens, editable, colors, dim)
        return text.indices.map { i -> styled.spanStyles.lastOrNull { i >= it.start && i < it.end }?.item?.color }
    }

    @Test
    fun codeIsColoredByTokenAndWrapperLinesAreDimmedWithoutColors() {
        val text = "class A {\nint x = 5;\n}"
        val tokens = runtime.tokenize(text)
        val all = colorsOf(text, tokens, null)
        assertEquals(colors.keyword, all[0])
        assertEquals("a name has the plain code color", null, all[6])
        assertEquals(colors.number, all[text.indexOf('5')])
        assertFalse(dim in all)

        val body = colorsOf(text, tokens, 2..2)
        val second = text.indexOf("int")
        assertTrue("line 1 is dimmed", body.subList(0, second).all { it == dim })
        assertEquals(colors.number, body[text.indexOf('5')])
        assertEquals("the name on the code line is not dimmed", null, body[text.indexOf('x')])
        assertEquals(dim, body[text.lastIndex])
        // The first code line starts where its own color starts, not where the line break before it is.
        assertTrue(body[second] != dim)
    }

    @Test
    fun theEditableRangeStaysInsideTheText() {
        val text = "a\nbb\nccc"
        val starts = lineStarts(text)
        assertEquals(0 to text.length, editableOffsets(text, starts, null))
        assertEquals(2 to 5, editableOffsets(text, starts, 2..2))
        assertEquals(2 to text.length, editableOffsets(text, starts, 2..3))
        assertEquals(2 to text.length, editableOffsets(text, starts, 2..9))
        assertEquals("no such line: everything is wrapper", 0 to 0, editableOffsets(text, starts, 7..9))
        assertEquals(0 to 0, editableOffsets(text, starts, IntRange.EMPTY))
    }

    // ---- Notes ----

    @Test
    fun aNoteShowsOnItsStepOnly() {
        val notes = listOf(ResolvedNote(2, "two"), ResolvedNote(5, "five"), ResolvedNote(5, "also five"))
        assertNull(noteAt(notes, 0))
        assertEquals("two", noteAt(notes, 2))
        assertNull(noteAt(notes, 3))
        assertEquals("five\nalso five", noteAt(notes, 5))
        assertNull(noteAt(emptyList(), 2))
    }
}
