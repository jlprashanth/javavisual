package com.javavisual.app.ui.viz

import com.javavisual.trace.Event
import com.javavisual.trace.HashPhase
import com.javavisual.trace.RunOptions
import com.javavisual.trace.Trace
import com.javavisual.trace.viz.VizSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The index behind the buckets (VISUALIZERS section 12), on real runs: catalog cases TC-K04 and TC-K05 and a few small programs. */
class HashBucketsVizTest {
    private val spec = VizSpec.HashBuckets("m")
    private val hashSteps = RunOptions(hashSteps = true)

    private fun Trace.stepsOfLine(line: Int) = steps.filter { it.line == line }

    private fun Trace.hashStep(line: Int, phase: HashPhase, hit: Int = 1): Int =
        steps.filter { it.line == line && (it.event as? Event.Hash)?.phase == phase }[hit - 1].index

    private fun Trace.opStep(line: Int, hit: Int = 1): Int = steps.filter { it.line == line && it.event is Event.Op }[hit - 1].index

    private fun BucketsState.chain(bucket: Int) = rows[bucket].chain

    private fun BucketsState.keys(bucket: Int) = chain(bucket).map { it.key }

    private fun main(body: String, extra: String = "") =
        "import java.util.*;\n\npublic class Main {\n$extra    public static void main(String[] args) {\n$body\n    }\n}\n"

    private fun run(body: String, extra: String = "", options: RunOptions = RunOptions()) =
        VizTestPrograms.runFile(main(body, extra), options)

    // ---- TC-K04: "Aa" and "BB" share bucket 0 ----

    private val collide = VizTestPrograms.runCatalog("TC-K04", hashSteps)

    @Test
    fun theBannerWalksThroughHashIndexCompareAndPlace() {
        // The put of "BB" is line 9: hash, index, one compare, place.
        val hash = buildBuckets(collide, collide.hashStep(9, HashPhase.HASH), spec)
        assertEquals(listOf(HashStage.Hashed("\"BB\"", 2112, 2112)), hash.stages)
        assertEquals(0, hash.current)

        val index = buildBuckets(collide, collide.hashStep(9, HashPhase.INDEX), spec)
        assertEquals(HashStage.Indexed(spread = 2112, mask = 15, bucket = 0), index.stages.last())
        assertEquals(2, index.stages.size)

        val compare = buildBuckets(collide, collide.hashStep(9, HashPhase.COMPARE), spec)
        assertEquals(HashStage.Compared("\"BB\"", "\"Aa\"", sameHash = true, equal = false), compare.stages.last())
        assertEquals(2, compare.current)

        val place = buildBuckets(collide, collide.hashStep(9, HashPhase.PLACE), spec)
        assertEquals(HashStage.Placed("\"BB\"", bucket = 0, position = 1), place.stages.last())
        assertEquals(4, place.stages.size)
        assertEquals(3, place.current)
    }

    @Test
    fun bucketZeroLightsUpFromTheIndexStageOn() {
        val hash = buildBuckets(collide, collide.hashStep(9, HashPhase.HASH), spec)
        assertTrue(hash.rows.none { it.lit })
        for (phase in listOf(HashPhase.INDEX, HashPhase.COMPARE, HashPhase.PLACE)) {
            val state = buildBuckets(collide, collide.hashStep(9, phase), spec)
            assertEquals(phase.name, listOf(0), state.rows.filter { it.lit }.map { it.index })
        }
    }

    @Test
    fun theComparedChipIsMarkedAndTheNewKeyWaitsAsAGhostAtTheEndOfTheChain() {
        val compare = buildBuckets(collide, collide.hashStep(9, HashPhase.COMPARE), spec)
        assertEquals(listOf("\"Aa\""), compare.keys(0))
        assertEquals(ChipMark.COMPARING, compare.chain(0).single().mark)

        // The table does not change at a Hash step: "BB" is not in it yet, it is shown where it will go.
        val place = buildBuckets(collide, collide.hashStep(9, HashPhase.PLACE), spec)
        assertEquals(listOf("\"Aa\"", "\"BB\""), place.keys(0))
        assertEquals(listOf(ChipMark.NONE, ChipMark.GHOST), place.chain(0).map { it.mark })
        assertEquals("2", place.chain(0)[1].value)
        assertEquals(1, place.size)
    }

    @Test
    fun theOpStepPutsTheKeyInAndShowsTheWholeOperation() {
        val op = buildBuckets(collide, collide.opStep(9), spec)
        assertEquals(listOf("\"Aa\" → 1", "\"BB\" → 2"), op.chain(0).map { "${it.key} → ${it.value}" })
        assertEquals(listOf(ChipMark.NONE, ChipMark.CHANGED), op.chain(0).map { it.mark })
        assertEquals(2, op.size)
        assertEquals(
            listOf(
                HashStage.Hashed("\"BB\"", 2112, 2112),
                HashStage.Indexed(2112, 15, 0),
                HashStage.Compared("\"BB\"", "\"Aa\"", sameHash = true, equal = false),
                HashStage.Placed("\"BB\"", 0, 1),
            ),
            op.stages,
        )
        assertEquals(op.stages.lastIndex, op.current)
        assertTrue(op.rows[0].lit)
    }

    @Test
    fun aKeyThatIsThereGetsItsValueReplaced() {
        // Line 10: put("Aa", 3). One compare finds it: equal.
        val compare = buildBuckets(collide, collide.hashStep(10, HashPhase.COMPARE), spec)
        assertEquals(HashStage.Compared("\"Aa\"", "\"Aa\"", sameHash = true, equal = true), compare.stages.last())
        val replace = buildBuckets(collide, collide.hashStep(10, HashPhase.REPLACE), spec)
        assertEquals(HashStage.Replaced("\"Aa\"", 0, setLike = false), replace.stages.last())
        assertEquals(ChipMark.CHANGED, replace.chain(0)[0].mark)
        val op = buildBuckets(collide, collide.opStep(10), spec)
        assertEquals("3", op.chain(0)[0].value)
        assertEquals(ChipMark.CHANGED, op.chain(0)[0].mark)
        assertEquals(2, op.size)
    }

    @Test
    fun theStripHasSixteenBucketsAndTheFooterNumbers() {
        val state = buildBuckets(collide, collide.opStep(9), spec)
        assertEquals(16, state.rows.size)
        assertEquals(16, state.capacity)
        assertEquals(12, state.resizeAt)
        assertNull(state.growingTo)
    }

    @Test
    fun aGetGivesNoStagesAndStaysQuiet() {
        // Line 11 reads with get; the rule is that a read has no Hash steps.
        val read = collide.stepsOfLine(11).first()
        val state = buildBuckets(collide, read.index, spec)
        assertTrue(state.stages.isEmpty())
        assertEquals(-1, state.current)
        assertTrue(state.rows.none { it.lit })
        assertEquals(listOf("\"Aa\"", "\"BB\""), state.keys(0))
    }

    @Test
    fun withoutHashStepsTheOpStepShowsTheSameStages() {
        val plain = VizTestPrograms.runCatalog("TC-K04")
        val op = buildBuckets(plain, plain.opStep(9), spec)
        val withSteps = buildBuckets(collide, collide.opStep(9), spec)
        assertEquals(withSteps.stages, op.stages)
        assertEquals(withSteps.rows, op.rows)
        val replace = buildBuckets(plain, plain.opStep(10), spec)
        assertEquals(buildBuckets(collide, collide.opStep(10), spec).stages, replace.stages)
    }

    @Test
    fun beforeTheVariableExistsThereIsNothingToShow() {
        val state = buildBuckets(collide, 0, spec)
        assertEquals(BucketsNote.NOTHING_YET, state.note)
        assertFalse(state.hasTable)
        // After its declaration the table is there, empty, with its 16 buckets.
        val declared = buildBuckets(collide, collide.stepsOfLine(6).last().index, spec)
        assertNull(declared.note)
        assertEquals(16, declared.rows.size)
        assertTrue(declared.rows.all { it.chain.isEmpty() })
    }

    // ---- TC-K05: the table doubles when the 13th entry goes in ----

    private val growth = VizTestPrograms.runCatalog("TC-K05", hashSteps)

    @Test
    fun theThirteenthPutDoublesTheTable() {
        val resize = growth.steps.first { (it.event as? Event.Hash)?.phase == HashPhase.RESIZE }.index
        val at = buildBuckets(growth, resize, spec)
        // At the Resize stage the table has not changed yet: 12 entries in 16 buckets, and the footer says where it is going.
        assertEquals(16, at.capacity)
        assertEquals(12, at.size)
        assertEquals(32, at.growingTo)
        assertEquals(HashStage.Resized(size = 13, limit = 12, from = 16, to = 32), at.stages.last())

        val op = buildBuckets(growth, resize + 1, spec)
        assertEquals(32, op.capacity)
        assertEquals(32, op.rows.size)
        assertEquals(13, op.size)
        assertEquals(24, op.resizeAt)
        assertNull(op.growingTo)
        assertEquals(HashStage.Resized(13, 12, 16, 32), op.stages.last())
        // A step later the strip is the same, with nothing marked.
        val after = buildBuckets(growth, resize + 2, spec)
        assertEquals(32, after.capacity)
        assertTrue(after.rows.all { row -> row.chain.all { it.movedFrom == null && it.mark == ChipMark.NONE } })
    }

    @Test
    fun theStripKeepsGrowingByDoubling() {
        val sizes = growth.steps.map { buildBuckets(growth, it.index, spec).capacity }.filter { it > 0 }.distinct()
        assertEquals(listOf(16, 32), sizes)
    }

    @Test
    fun entriesThatMoveWhenTheTableDoublesFlyFromTheirOldBucket() {
        // 0 and 16 share bucket 0 of 16. The 13th entry doubles the table; 16 goes to bucket 16 of 32.
        val trace = run(
            "        Map<Integer, String> m = new HashMap<>();\n" +
                "        m.put(0, \"a\");\n        m.put(16, \"b\");\n" +
                "        for (int i = 1; i <= 10; i++) {\n            m.put(i, \"v\");\n        }\n" +
                "        m.put(11, \"z\");",
            options = hashSteps,
        )
        val last = trace.steps.last { it.event is Event.Op }.index
        val before = buildBuckets(trace, last - 1, spec)
        assertEquals(listOf("0", "16"), before.keys(0))
        val after = buildBuckets(trace, last, spec)
        assertEquals(32, after.capacity)
        assertEquals(listOf("0"), after.keys(0))
        assertEquals(listOf("16"), after.keys(16))
        assertEquals(0, after.chain(16).single().movedFrom)
        assertTrue(after.chain(0).single().movedFrom == null)
        // Only that entry moved, and the new key is the changed one.
        assertEquals(1, after.rows.sumOf { row -> row.chain.count { it.movedFrom != null } })
        assertEquals(listOf("11"), after.rows.flatMap { row -> row.chain.filter { it.mark == ChipMark.CHANGED }.map { it.key } })
    }

    // ---- Other tables, other keys ----

    @Test
    fun aSetShowsKeysOnlyAndASecondAddReplacesNothing() {
        val trace = run(
            "        Set<Integer> m = new HashSet<>();\n        m.add(3);\n        m.add(19);\n        m.add(3);",
            options = hashSteps,
        )
        val twice = trace.hashStep(8, HashPhase.REPLACE)
        val state = buildBuckets(trace, twice, spec)
        assertTrue(state.setLike)
        assertEquals(listOf("3", "19"), state.keys(3))
        assertTrue(state.chain(3).all { it.value == null })
        assertEquals(HashStage.Replaced("3", 3, setLike = true), state.stages.last())
        // The first add of 19 compared with 3 (the same bucket), found a different key, and went second.
        val place = buildBuckets(trace, trace.hashStep(7, HashPhase.PLACE), spec)
        assertEquals(listOf(ChipMark.NONE, ChipMark.GHOST), place.chain(3).map { it.mark })
        assertNull(place.chain(3)[1].value)
    }

    @Test
    fun aRemoveShowsTheKeyBeingFoundOrMissing() {
        val trace = run(
            "        Map<Integer, String> m = new HashMap<>();\n        m.put(1, \"a\");\n        m.put(17, \"b\");\n" +
                "        m.remove(17);\n        m.remove(33);",
            options = hashSteps,
        )
        val found = buildBuckets(trace, trace.opStep(8), spec)
        assertEquals(
            listOf(
                HashStage.Hashed("17", 17, 17),
                HashStage.Indexed(17, 15, 1),
                HashStage.Compared("17", "1", sameHash = false, equal = false),
                HashStage.Compared("17", "17", sameHash = true, equal = true),
                HashStage.Removed("17", 1, found = true),
            ),
            found.stages,
        )
        assertEquals(listOf("1"), found.keys(1))
        // The compare step before it knows the key was found: the table is one entry smaller at the next step.
        val compare = buildBuckets(trace, trace.hashStep(8, HashPhase.COMPARE, hit = 2), spec)
        assertTrue((compare.stages.last() as HashStage.Compared).equal)

        val missing = buildBuckets(trace, trace.opStep(9), spec)
        assertEquals(HashStage.Removed("33", 1, found = false), missing.stages.last())
        assertEquals(1, missing.size)
        assertEquals(1, missing.stages.count { it is HashStage.Compared })
    }

    @Test
    fun aLongKeyShowsItsOwnHashCodeNotTheMixedOne() {
        val trace = run("        Map<String, Integer> m = new HashMap<>();\n        m.put(\"hello\", 1);", options = hashSteps)
        val hashed = buildBuckets(trace, trace.hashStep(6, HashPhase.HASH), spec).stages.single() as HashStage.Hashed
        assertEquals("hello".hashCode(), hashed.raw)
        val spread = "hello".hashCode().let { it xor (it ushr 16) }
        assertEquals(spread, hashed.spread)
        assertTrue("the banner says that the top bits changed it", hashed.mixed)
        // A short key's top bits are 0, so there is nothing to say.
        assertFalse(HashStage.Hashed("\"BB\"", 2112, 2112).mixed)
        assertTrue(HashStage.Hashed("\"ann\"", 96737, "ann".hashCode() xor ("ann".hashCode() ushr 16)).mixed)
        val index = buildBuckets(trace, trace.hashStep(6, HashPhase.INDEX), spec).stages.last() as HashStage.Indexed
        assertEquals(spread and 15, index.bucket)
    }

    @Test
    fun unspreadUndoesTheMixing() {
        for (h in listOf(0, 1, 2112, -1, 99162322, Int.MIN_VALUE, Int.MAX_VALUE, "BB".hashCode(), 65536, 0x7fff0001)) {
            assertEquals(h, unspread(h xor (h ushr 16)))
        }
    }

    @Test
    fun aKeyClassWithItsOwnHashCodeAndEqualsComparesThroughTheirCalls() {
        val source = "import java.util.*;\n\nclass Seat {\n    int row;\n    Seat(int row) { this.row = row; }\n" +
            "    public int hashCode() { return row % 4; }\n" +
            "    public boolean equals(Object o) { return o instanceof Seat && ((Seat) o).row == row; }\n}\n\n" +
            "public class Main {\n    public static void main(String[] args) {\n        Set<Seat> m = new HashSet<>();\n" +
            "        m.add(new Seat(1));\n        m.add(new Seat(5));\n        m.add(new Seat(1));\n    }\n}\n"
        val trace = VizTestPrograms.runFile(source, hashSteps)
        // Seat 5 (line 14) has the hash of seat 1: same bucket, same hash, and equals says no.
        val stage = buildBuckets(trace, trace.hashStep(14, HashPhase.COMPARE), spec).stages.last() as HashStage.Compared
        assertTrue(stage.sameHash)
        assertFalse(stage.equal)
        // A second Seat 1 (line 15) is equal to the first entry of the chain.
        val again = buildBuckets(trace, trace.hashStep(15, HashPhase.COMPARE), spec).stages.last() as HashStage.Compared
        assertTrue(again.equal)
        // The learner's own calls stand between the Hash steps; each step of the line still builds.
        val between = trace.steps.subList(trace.hashStep(14, HashPhase.HASH), trace.hashStep(14, HashPhase.COMPARE))
        assertTrue(between.any { it.event is Event.Call })
        for (step in between) buildBuckets(trace, step.index, spec)
        // The Hash steps of the operation still collect their stages across those calls.
        assertEquals(3, buildBuckets(trace, trace.hashStep(14, HashPhase.COMPARE), spec).stages.size)
    }

    @Test
    fun otherThingsThanTablesGetANote() {
        val tree = run("        Map<Integer, String> m = new TreeMap<>();\n        m.put(1, \"a\");")
        assertEquals(BucketsNote.NOT_A_TABLE, buildBuckets(tree, tree.opStep(6), spec).note)
        val none = run("        Map<Integer, String> m = null;")
        assertEquals(BucketsNote.NULL, buildBuckets(none, none.stepsOfLine(5).last().index, spec).note)
        val number = run("        int m = 3;")
        assertEquals(BucketsNote.NOT_A_TABLE, buildBuckets(number, number.stepsOfLine(5).last().index, spec).note)
    }

    @Test
    fun theVariableIsFoundInAMethodThatReceivesIt() {
        val trace = run(
            "        Map<String, Integer> m = new HashMap<>();\n        m.put(\"x\", 1);\n        System.out.println(size(m));",
            "    static int size(Map<String, Integer> map) {\n        return map.size();\n    }\n",
        )
        val inside = trace.steps.first { it.frames.size == 2 }.index
        // Inside `size` the table is `map` there, and `m` in the caller: both names find it.
        assertEquals(1, buildBuckets(trace, inside, spec).size)
        assertEquals(1, buildBuckets(trace, inside, VizSpec.HashBuckets("map")).size)
    }

    @Test
    fun everyStepOfEveryRunBuilds() {
        val traces = listOf(collide, growth, VizTestPrograms.runCatalog("TC-K05"), VizTestPrograms.runCatalog("TC-K07"))
        for (trace in traces) for (step in trace.steps) {
            for (name in listOf("m", "s", "nothing")) buildBuckets(trace, step.index, VizSpec.HashBuckets(name))
        }
    }

    @Test
    fun theViewIsRegistered() {
        assertTrue(hasView(VizSpec.HashBuckets("m")))
    }
}
