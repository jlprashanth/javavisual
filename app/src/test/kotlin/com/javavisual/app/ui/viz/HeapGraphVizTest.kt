package com.javavisual.app.ui.viz

import com.javavisual.trace.Trace
import com.javavisual.trace.viz.VizSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The graph builder behind the heap graph (VISUALIZERS section 11), on real runs. The first body line is line 3. */
class HeapGraphVizTest {
    private val strings = VizSpec.HeapGraph(showStrings = true)
    private val plain = VizSpec.HeapGraph()

    private fun Trace.last(): Int = steps.last().index

    private fun Trace.stepOfLine(line: Int, hit: Int = 1): Int = steps.filter { it.line == line }[hit - 1].index

    /** The slots of the `main` frame (the only frame in these programs). */
    private fun HeapGraphState.main(): Map<String, HeapSlot> = frames.first { it.title == "main" }.slots.associateBy { it.label }

    private fun HeapGraphState.card(id: com.javavisual.trace.HeapId): HeapCard = cards.first { it.id == id }

    // ---- TC-H01: String identity ----

    private val identity = VizTestPrograms.runCatalog("TC-H01")

    @Test
    fun theSameLiteralTwiceIsOneCardAndNewStringIsAnother() {
        val graph = buildHeapGraph(identity, identity.last(), strings)
        val slots = graph.main()
        val a = slots.getValue("a").target
        assertTrue(a != null)
        assertEquals("b is the same object as a", a, slots.getValue("b").target)
        assertNotEquals("new String(...) is another object", a, slots.getValue("c").target)
        assertNotEquals("text joined at run time is another object", a, slots.getValue("e").target)
        assertEquals("\"h\" + \"i\" is folded into the literal", a, slots.getValue("f").target)
        // The cards: "hi" (literal), "h" (literal), the new String, the joined String. Equal text, different objects.
        val hi = graph.cards.filter { it.slots.single().text == "\"hi\"" }
        assertEquals(3, hi.size)
        assertEquals(listOf(true, false, false), hi.map { it.tag == TAG_LITERAL })
        assertEquals(setOf(a), hi.filter { it.tag == TAG_LITERAL }.map { it.id }.toSet())
        assertEquals("String", graph.card(a!!).type)
    }

    @Test
    fun withoutShowStringsAStringIsAValueWrittenInlineWithNoCard() {
        val graph = buildHeapGraph(identity, identity.last(), plain)
        assertEquals(emptyList<HeapCard>(), graph.cards)
        assertEquals("\"hi\"", graph.main().getValue("c").text)
        assertNull(graph.main().getValue("c").target)
    }

    @Test
    fun aCardOnlyExistsFromTheStepThatMadeIt() {
        // After `String a = "hi";` there is one card; after `new String("hi")` a second one with the same text.
        val afterA = buildHeapGraph(identity, identity.stepOfLine(3), strings)
        assertEquals(listOf("\"hi\""), afterA.cards.map { it.slots.single().text })
        val afterC = buildHeapGraph(identity, identity.stepOfLine(5), strings)
        assertEquals(listOf("\"hi\"", "\"hi\""), afterC.cards.map { it.slots.single().text })
        assertEquals("only the new String is fresh", listOf(false, true), afterC.cards.map { it.fresh })
    }

    // ---- Integer: == on two objects ----

    @Test
    fun twoIntegersOf128AreTwoCardsAndOneOf127IsShared() {
        val trace = VizTestPrograms.run(
            "Integer x = 127;\nInteger y = 127;\nInteger p = 128;\nInteger q = 128;\nboolean same = p == q;\nboolean eq = p.equals(q);",
        )
        val graph = buildHeapGraph(trace, trace.last(), strings)
        val slots = graph.main()
        assertEquals("127 is shared", slots.getValue("x").target, slots.getValue("y").target)
        assertNotEquals("each 128 is made new", slots.getValue("p").target, slots.getValue("q").target)
        assertEquals(3, graph.cards.size)
        val p = graph.card(slots.getValue("p").target!!)
        val q = graph.card(slots.getValue("q").target!!)
        assertEquals("Integer", p.type)
        assertEquals("equals compares the values inside: the two cards hold the same number", p.slots.single().text, q.slots.single().text)
        assertEquals("128", p.slots.single().text)
        // The same trace without showStrings writes the number inline.
        val inline = buildHeapGraph(trace, trace.last(), plain)
        assertEquals(emptyList<HeapCard>(), inline.cards)
        assertEquals("128", inline.main().getValue("p").text)
    }

    @Test
    fun aStringMethodThatChangesNothingGivesBackTheSameObjectSoThereIsOneCard() {
        val trace = VizTestPrograms.run("String s = \"OK\";\nString t = s.toUpperCase();\nString u = s.substring(0);\nString v = s.trim();")
        val graph = buildHeapGraph(trace, trace.last(), strings)
        val slots = graph.main()
        val target = slots.getValue("s").target
        assertEquals(target, slots.getValue("t").target)
        assertEquals(target, slots.getValue("u").target)
        assertEquals(target, slots.getValue("v").target)
        assertEquals(1, graph.cards.size)
    }

    @Test
    fun aStringMethodThatChangesTheTextMakesANewCard() {
        val trace = VizTestPrograms.run("String s = \"ok\";\nString t = s.toUpperCase();")
        val graph = buildHeapGraph(trace, trace.last(), strings)
        assertEquals(2, graph.cards.size)
        assertNotEquals(graph.main().getValue("s").target, graph.main().getValue("t").target)
        assertEquals(listOf("\"ok\"", "\"OK\""), graph.cards.map { it.slots.single().text })
    }

    // ---- Reachability ----

    @Test
    fun anObjectNothingPointsAtAnyMoreIsGreyed() {
        val trace = VizTestPrograms.run("String s = \"first\";\ns = \"second\";")
        val before = buildHeapGraph(trace, trace.stepOfLine(3), strings)
        assertEquals(listOf(false), before.cards.map { it.greyed })
        val after = buildHeapGraph(trace, trace.last(), strings)
        assertEquals(listOf("\"first\"" to true, "\"second\"" to false), after.cards.map { it.slots.single().text to it.greyed })
    }

    @Test
    fun aResultThatIsThrownAwayMakesNoCardAndAnOldStringBecomesGrey() {
        // TC-H02: line 4 `s.toUpperCase();` keeps nothing, so the graph still has one card and `s` still points at it.
        val trace = VizTestPrograms.runCatalog("TC-H02")
        val thrown = buildHeapGraph(trace, trace.stepOfLine(4), strings)
        assertEquals(listOf("\"java\""), thrown.cards.map { it.slots.single().text })
        assertEquals(listOf(false), thrown.cards.map { it.greyed })
        // Line 11 `s = s + "!";`: s now points at the new "java!", and "java" is kept by nothing.
        val joined = buildHeapGraph(trace, trace.stepOfLine(11), strings)
        assertEquals(
            listOf("\"java\"" to true, "\"JAVA\"" to false, "\"java!\"" to false),
            joined.cards.map { it.slots.single().text to it.greyed },
        )
        assertTrue(joined.cards.last().fresh)
    }

    @Test
    fun anObjectThatAnArrayHoldsIsReachedThroughTheArray() {
        val trace = VizTestPrograms.run("String[] w = {\"a\", \"b\"};\nString first = w[0];\nw = null;")
        val held = buildHeapGraph(trace, trace.stepOfLine(4), strings)
        assertEquals("the array and both strings are reachable", listOf(false, false, false), held.cards.map { it.greyed })
        val array = held.cards.first { it.type == "String[]" }
        assertEquals(listOf("[0]", "[1]"), array.slots.map { it.label })
        assertTrue(array.slots.all { it.target != null })
        assertEquals(held.main().getValue("first").target, array.slots[0].target)
        val dropped = buildHeapGraph(trace, trace.last(), strings)
        // `first` keeps "a"; the array and "b" are greyed.
        assertEquals(
            mapOf("String[]" to true, "\"a\"" to false, "\"b\"" to true),
            dropped.cards.associate { (if (it.type == "String[]") it.type else it.slots.single().text) to it.greyed },
        )
        assertTrue(dropped.main().getValue("w").isNull)
    }

    @Test
    fun reachabilityFollowsAFrameThatCalledThisOne() {
        // `box` lives in main while `touch` runs: it is still pointed at.
        val trace = VizTestPrograms.runFile(
            "public class Main {\n    static void touch(int[] x) {\n        x[0] = 9;\n    }\n\n" +
                "    public static void main(String[] args) {\n        int[] box = {1, 2};\n        touch(box);\n    }\n}\n",
        )
        val inside = buildHeapGraph(trace, trace.stepOfLine(3), plain)
        assertEquals(listOf("touch", "main"), inside.frames.map { it.title })
        assertEquals("the running frame is not dimmed, the one that called it is", listOf(false, true), inside.frames.map { it.waiting })
        assertEquals(listOf(false), inside.cards.map { it.greyed })
        // x and box point at one card.
        val x = inside.frames[0].slots.single { it.label == "x" }.target
        assertEquals(x, inside.frames[1].slots.single { it.label == "box" }.target)
    }

    // ---- Arrays, builders, null, what the step wrote ----

    @Test
    fun twoVariablesOfOneArrayPointAtOneCardAndAWriteMarksItsElement() {
        val trace = VizTestPrograms.run("int[] a = {1, 2, 3};\nint[] b = a;\nb[1] = 20;")
        val graph = buildHeapGraph(trace, trace.stepOfLine(5), plain)
        assertEquals(1, graph.cards.size)
        val card = graph.cards.single()
        assertEquals("int[]", card.type)
        assertEquals(listOf("1", "20", "3"), card.slots.map { it.text })
        assertEquals(listOf(false, true, false), card.slots.map { it.changed })
        assertEquals(card.id, graph.main().getValue("a").target)
        assertEquals(card.id, graph.main().getValue("b").target)
    }

    @Test
    fun aLongArrayShowsTenElementsAndHowManyMore() {
        val trace = VizTestPrograms.run("int[] a = new int[14];")
        val card = buildHeapGraph(trace, trace.last(), plain).cards.single()
        assertEquals(MAX_CARD_SLOTS, card.slots.size)
        assertEquals(4, card.more)
    }

    @Test
    fun nullIsACrossedCircleWithNoArrow() {
        val trace = VizTestPrograms.run("String s = null;\nint[] a = null;")
        val graph = buildHeapGraph(trace, trace.last(), strings)
        assertEquals(emptyList<HeapCard>(), graph.cards)
        assertTrue(graph.main().getValue("s").isNull)
        assertNull(graph.main().getValue("s").target)
        assertEquals(emptySet<com.javavisual.trace.HeapId>(), graph.targets)
    }

    @Test
    fun theVariableTheStepWroteIsMarked() {
        val trace = VizTestPrograms.run("int n = 1;\nint m = 2;\nn = 5;")
        val declared = buildHeapGraph(trace, trace.stepOfLine(4), plain).main()
        assertEquals(mapOf("n" to false, "m" to true), declared.mapValues { it.value.changed })
        val assigned = buildHeapGraph(trace, trace.stepOfLine(5), plain).main()
        assertEquals(mapOf("n" to true, "m" to false), assigned.mapValues { it.value.changed })
        assertEquals("5", assigned.getValue("n").text)
    }

    @Test
    fun aBuilderIsACardWhoseTextChangesInPlace() {
        val trace = VizTestPrograms.run("StringBuilder sb = new StringBuilder(\"ab\");\nStringBuilder same = sb;\nsb.append(\"c\");")
        val graph = buildHeapGraph(trace, trace.last(), plain)
        val card = graph.cards.single()
        assertEquals("StringBuilder", card.type)
        assertEquals("\"abc\"", card.slots.single().text)
        assertEquals(card.id, graph.main().getValue("same").target)
    }

    @Test
    fun staticFieldsComeAfterTheFrames() {
        val trace = VizTestPrograms.runCatalog("TC-D14")
        val graph = buildHeapGraph(trace, trace.last(), plain)
        assertEquals("main", graph.frames.first().title)
        assertEquals("Main", graph.frames.last().title)
        assertTrue(graph.frames.last().slots.isNotEmpty())
    }

    @Test
    fun theStartOfARunShowsTheEmptyMainFrame() {
        val trace = VizTestPrograms.run("int n = 1;")
        val graph = buildHeapGraph(trace, 0, strings)
        assertEquals(listOf("main"), graph.frames.map { it.title })
        assertEquals(emptyList<HeapCard>(), graph.cards)
    }

    @Test
    fun aLongTextIsCutWithADots() {
        val trace = VizTestPrograms.run("String s = \"abcdefghijklmnopqrstuvwxyz0123456789\";")
        val text = buildHeapGraph(trace, trace.last(), plain).main().getValue("s").text
        assertEquals(MAX_SLOT_TEXT, text.length)
        assertTrue(text.endsWith("…"))
    }

    @Test
    fun aStreamCardListsItsStagesAndTheLastStepOnlyWhenItRuns() {
        val trace = VizTestPrograms.runCatalog("TC-L10")
        fun stages(step: Int) = buildHeapGraph(trace, step, plain).cards.first { it.type == "Stream" }.slots.map { it.text }
        assertEquals(listOf("filter"), stages(trace.steps.indexOfFirst { it.outLen > 0 }))
        assertEquals(listOf("filter", "count"), stages(trace.last()))
    }

    @Test
    fun anEmptyOptionalReadsEmptyAndNotNull() {
        val trace = VizTestPrograms.run("java.util.Optional<String> none = java.util.Optional.empty();\njava.util.Optional<String> some = java.util.Optional.of(\"hi\");")
        val graph = buildHeapGraph(trace, trace.last(), plain)
        val slots = graph.main()
        val none = graph.card(slots.getValue("none").target!!).slots.single()
        assertEquals(EMPTY_OPTIONAL, none.text)
        assertFalse(none.isNull)
        assertEquals("\"hi\"", graph.card(slots.getValue("some").target!!).slots.single().text)
    }
}
