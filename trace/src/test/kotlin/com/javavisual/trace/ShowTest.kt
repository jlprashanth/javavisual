package com.javavisual.trace

import org.junit.Assert.assertEquals
import org.junit.Test

class ShowTest {
    private fun int(n: Int): Value = Value.Prim("int", n.toString())
    private fun ref(n: Int): Value = Value.Ref(HeapId(n))
    private fun heapOf(vararg objects: HeapObject): Map<HeapId, HeapObject> = objects.associateBy { it.id }
    private val empty = emptyMap<HeapId, HeapObject>()

    // ---- Value.show ----

    @Test
    fun primitivesShowTheirText() {
        assertEquals("5", int(5).show(empty))
        assertEquals("2.5", Value.Prim("double", "2.5").show(empty))
        assertEquals("true", Value.Prim("boolean", "true").show(empty))
    }

    @Test
    fun charGetsSingleQuotes() {
        assertEquals("'a'", Value.Prim("char", "a").show(empty))
        assertEquals("'\\n'", Value.Prim("char", "\n").show(empty))
        assertEquals("'\\''", Value.Prim("char", "'").show(empty))
    }

    @Test
    fun nullUnsetUndefined() {
        assertEquals("null", Value.Null.show(empty))
        assertEquals("?", Value.Unset.show(empty))
        assertEquals("undefined", Value.Undefined.show(empty))
    }

    @Test
    fun textIsQuotedAndEscaped() {
        val heap = heapOf(
            TextObj(HeapId(1), "String", "hi", interned = true),
            TextObj(HeapId(2), "String", "a\n\tb \"q\" \\", interned = false),
            BuilderObj(HeapId(3), "StringBuilder", "abc"),
        )
        assertEquals("\"hi\"", ref(1).show(heap))
        assertEquals("\"a\\n\\tb \\\"q\\\" \\\\\"", ref(2).show(heap))
        assertEquals("\"abc\"", ref(3).show(heap))
    }

    @Test
    fun arraysAndListsShowElements() {
        val heap = heapOf(
            ArrayObj(HeapId(1), "int[]", listOf(int(1), int(2), int(3))),
            SeqObj(HeapId(2), "ArrayList", SeqKind.LIST, listOf(int(10), int(20))),
            ArrayObj(HeapId(3), "int[]", emptyList()),
        )
        assertEquals("[1, 2, 3]", ref(1).show(heap))
        assertEquals("[10, 20]", ref(2).show(heap))
        assertEquals("[]", ref(3).show(heap))
    }

    @Test
    fun nestedArraysStopAtDepthThree() {
        val heap = heapOf(
            ArrayObj(HeapId(1), "int[][][][]", listOf(ref(2))),
            ArrayObj(HeapId(2), "int[][][]", listOf(ref(3))),
            ArrayObj(HeapId(3), "int[][]", listOf(ref(4))),
            ArrayObj(HeapId(4), "int[]", listOf(int(7))),
        )
        assertEquals("[[7]]", ref(3).show(heap))
        assertEquals("[[[7]]]", ref(2).show(heap))
        assertEquals("[[[[...]]]]", ref(1).show(heap))
    }

    @Test
    fun anArrayThatContainsItselfTerminates() {
        val heap = heapOf(ArrayObj(HeapId(1), "Object[]", listOf(ref(1))))
        assertEquals("[[[[...]]]]", ref(1).show(heap))
    }

    @Test
    fun boxesShowTheInnerValue() {
        val heap = heapOf(
            BoxObj(HeapId(1), "Integer", int(5)),
            BoxObj(HeapId(2), "Optional", int(5)),
            BoxObj(HeapId(3), "Optional", null),
        )
        assertEquals("5", ref(1).show(heap))
        assertEquals("Optional[5]", ref(2).show(heap))
        assertEquals("Optional.empty", ref(3).show(heap))
    }

    @Test
    fun mapsAndSets() {
        val heap = heapOf(
            TextObj(HeapId(1), "String", "a", interned = true),
            TextObj(HeapId(2), "String", "b", interned = true),
            MapObj(HeapId(3), "TreeMap", listOf(MapEntry(ref(1), int(1)), MapEntry(ref(2), int(2))), setLike = false),
            MapObj(HeapId(4), "TreeSet", listOf(MapEntry(int(3), null), MapEntry(int(9), null)), setLike = true),
            HashObj(
                HeapId(5), "HashMap",
                buckets = listOf(listOf(HashEntry(0, int(16), int(1))), emptyList(), listOf(HashEntry(2, int(2), int(5)), HashEntry(2, int(18), int(6)))),
                size = 3, setLike = false,
            ),
            HashObj(HeapId(6), "HashSet", buckets = listOf(emptyList(), listOf(HashEntry(1, int(1), null), HashEntry(1, int(17), null))), size = 2, setLike = true),
        )
        assertEquals("{\"a\"=1, \"b\"=2}", ref(3).show(heap))
        assertEquals("[3, 9]", ref(4).show(heap))
        assertEquals("{16=1, 2=5, 18=6}", ref(5).show(heap))
        assertEquals("[1, 17]", ref(6).show(heap))
    }

    @Test
    fun recordsAndFunctionsShowAnId() {
        val heap = heapOf(
            RecordObj(HeapId(3), "Counter", emptyList()),
            FuncObj(HeapId(4), "Runnable", "() -> ...", emptyList()),
            PipeObj(HeapId(5), "Stream", emptyList(), emptyList(), done = false),
            PromiseObj(HeapId(6), "Promise", PromiseState.PENDING, null),
        )
        assertEquals("Counter#3", ref(3).show(heap))
        assertEquals("lambda#4", ref(4).show(heap))
        assertEquals("Stream#5", ref(5).show(heap))
        assertEquals("Promise#6", ref(6).show(heap))
    }

    @Test
    fun aReferenceToNothingDoesNotThrow() {
        assertEquals("?#9", ref(9).show(empty))
    }

    // ---- Event.brief ----

    private val local = Loc.Local(frameId = 0, scopeId = 0, name = "i")

    @Test
    fun simpleEvents() {
        assertEquals("Start", Event.Start.brief(empty))
        assertEquals("End", Event.End.brief(empty))
        assertEquals("Finally", Event.Finally.brief(empty))
    }

    @Test
    fun declare() {
        assertEquals("Declare(x=5)", Event.Declare(Loc.Local(0, 0, "x"), int(5)).brief(empty))
        assertEquals("Declare(x=?)", Event.Declare(Loc.Local(0, 0, "x"), Value.Unset).brief(empty))
    }

    @Test
    fun assignNamesTheTarget() {
        val heap = heapOf(TextObj(HeapId(1), "String", "clicks", interned = true))
        assertEquals("Assign(i 5->6 ++)", Event.Assign(local, int(5), int(6), "++").brief(empty))
        assertEquals("Assign(i ?->0 =)", Event.Assign(local, Value.Unset, int(0), "=").brief(empty))
        assertEquals("Assign(count 1->2 +=)", Event.Assign(Loc.Static("Main", "count"), int(1), int(2), "+=").brief(empty))
        assertEquals(
            "Assign(.label null->\"clicks\" =)",
            Event.Assign(Loc.Field(HeapId(2), "label"), Value.Null, ref(1), "=").brief(heap),
        )
        assertEquals("Assign([1] 0->1 ++)", Event.Assign(Loc.Element(HeapId(2), 1), int(0), int(1), "++").brief(empty))
    }

    @Test
    fun conditionSwitchJump() {
        assertEquals("Condition(true)", Event.Condition(Construct.FOR, "i <= n", "3 <= 5", true).brief(empty))
        assertEquals("Switch(case 2)", Event.Switch(int(2), "case 2").brief(empty))
        assertEquals("Switch(default)", Event.Switch(int(9), "default").brief(empty))
        assertEquals("Switch(none)", Event.Switch(int(9), "none").brief(empty))
        assertEquals("Jump(break)", Event.Jump(JumpKind.BREAK, null).brief(empty))
        assertEquals("Jump(continue)", Event.Jump(JumpKind.CONTINUE, null).brief(empty))
        assertEquals("Jump(break outer)", Event.Jump(JumpKind.BREAK, "outer").brief(empty))
    }

    @Test
    fun printIsQuoted() {
        assertEquals("Print(\"11 \\n\")", Event.Print("11 \n").brief(empty))
    }

    @Test
    fun callsAndReturns() {
        assertEquals("Call(square)", Event.Call(1, "square", listOf(int(3))).brief(empty))
        assertEquals("Return(9)", Event.Return(1, "square", int(9)).brief(empty))
        assertEquals("Return()", Event.Return(1, "show", null).brief(empty))
    }

    @Test
    fun objectsAndLibraryEvents() {
        assertEquals("New(Counter)", Event.New(HeapId(1), "Counter").brief(empty))
        assertEquals("Op(add)", Event.Op(HeapId(1), "add", listOf(int(1)), null).brief(empty))
        assertEquals("Hash(INDEX)", Event.Hash(HeapId(1), HashPhase.INDEX, int(1), 1, 1, null).brief(empty))
        assertEquals("Pipe(DROP)", Event.Pipe(HeapId(1), 0, PipeAction.DROP, int(1), null).brief(empty))
    }

    @Test
    fun exceptions() {
        assertEquals("Throw(ArithmeticException)", Event.Throw(HeapId(1), "ArithmeticException", "/ by zero").brief(empty))
        assertEquals("Catch(ArithmeticException)", Event.Catch(HeapId(1), "ArithmeticException").brief(empty))
        assertEquals("Unwind(divide)", Event.Unwind(2, "divide").brief(empty))
    }
}
