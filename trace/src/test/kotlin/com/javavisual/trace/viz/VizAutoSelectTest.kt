package com.javavisual.trace.viz

import com.javavisual.trace.ArrayObj
import com.javavisual.trace.AsyncState
import com.javavisual.trace.Construct
import com.javavisual.trace.Event
import com.javavisual.trace.Frame
import com.javavisual.trace.FrameState
import com.javavisual.trace.HashObj
import com.javavisual.trace.HeapId
import com.javavisual.trace.HeapObject
import com.javavisual.trace.LanguageId
import com.javavisual.trace.Loc
import com.javavisual.trace.LoopPart
import com.javavisual.trace.LoopPhase
import com.javavisual.trace.LoopPos
import com.javavisual.trace.Outcome
import com.javavisual.trace.PipeAction
import com.javavisual.trace.RecordObj
import com.javavisual.trace.Scope
import com.javavisual.trace.ScopeKind
import com.javavisual.trace.Span
import com.javavisual.trace.Step
import com.javavisual.trace.TextObj
import com.javavisual.trace.Trace
import com.javavisual.trace.Value
import com.javavisual.trace.Variable
import org.junit.Assert.assertEquals
import org.junit.Test

/** The twelve rules of VISUALIZERS section 17, each on the smallest trace that shows it. */
class VizAutoSelectTest {
    private val nowhere = Span(1, 1, 1, 1)

    private fun int(name: String, value: Int) = Variable(name, "int", Value.Prim("int", value.toString()), 1)

    private fun ref(name: String, id: Int, type: String = "Object") = Variable(name, type, Value.Ref(HeapId(id)), 1)

    private fun frame(
        name: String = "main",
        id: Int = 0,
        variables: List<Variable> = emptyList(),
        loops: List<LoopPos> = emptyList(),
    ) = Frame(
        id = id,
        parentId = if (id == 0) null else id - 1,
        name = name,
        line = 1,
        receiver = null,
        scopes = listOf(Scope(id * 2, ScopeKind.PARAMETERS, emptyList()), Scope(id * 2 + 1, ScopeKind.BLOCK, variables)),
        loops = loops,
        handlers = emptyList(),
        state = FrameState.RUNNING,
    )

    private fun step(
        event: Event = Event.Start,
        frames: List<Frame> = listOf(frame()),
        heap: Map<HeapId, HeapObject> = emptyMap(),
        span: Span = nowhere,
        reads: List<Loc> = emptyList(),
        async: AsyncState? = null,
    ) = Step(0, span.startLine, span, event, frames, emptyList(), heap, 0, "", reads, async)

    private fun trace(vararg steps: Step, source: String = "", stdout: String = "") = Trace(
        language = LanguageId.JAVA,
        source = source,
        steps = steps.mapIndexed { i, s -> s.copy(index = i) },
        stdout = stdout,
        outcome = Outcome.Normal,
    )

    private fun heapOf(vararg objects: HeapObject): Map<HeapId, HeapObject> = objects.associateBy { it.id }

    private fun local(name: String) = Loc.Local(0, 1, name)

    private fun declare(name: String, value: Int) = Event.Declare(local(name), Value.Prim("int", value.toString()))

    private fun assign(name: String, old: Int, new: Int, op: String = "=") =
        Event.Assign(local(name), Value.Prim("int", old.toString()), Value.Prim("int", new.toString()), op)

    private fun check(result: Boolean) = Event.Condition(Construct.FOR, "i < n", "0 < 3", result)

    /** One step inside the loop on [line], and optionally inside an inner loop too. */
    private fun inLoop(event: Event, line: Int, round: Int, part: LoopPart, run: Int = 1, inner: LoopPos? = null) =
        step(event, listOf(frame(loops = listOfNotNull(LoopPos(line, run, round, part), inner))))

    @Test
    fun aTraceWithNothingSpecialGetsNoVisualizer() {
        assertEquals(emptyList<VizSpec>(), VizAutoSelect.select(trace(step(), step(Event.End))))
    }

    @Test
    fun rule1AnAsyncStateSelectsTheEventLoop() {
        val state = AsyncState(LoopPhase.RUN_SCRIPT, emptyList(), emptyList(), emptyList())
        assertEquals(listOf(VizSpec.EventLoop), VizAutoSelect.select(trace(step(), step(async = state))))
    }

    @Test
    fun rule2APipeEventSelectsTheStreamPipeline() {
        val pipe = Event.Pipe(HeapId(1), 0, PipeAction.PASS, Value.Prim("int", "2"), null)
        assertEquals(listOf(VizSpec.StreamPipeline), VizAutoSelect.select(trace(step(), step(pipe))))
    }

    @Test
    fun rule3AThrowSelectsExceptionUnwindAndItsObjectIsNoReasonForTheHeapGraph() {
        val error = RecordObj(HeapId(1), "Oops", emptyList())
        val thrown = step(Event.Throw(HeapId(1), "Oops", null), heap = heapOf(error))
        assertEquals(listOf(VizSpec.ExceptionUnwind), VizAutoSelect.select(trace(step(), thrown)))
    }

    @Test
    fun rule4AHashTableSelectsBucketsForTheFirstVariableThatHoldsOne() {
        val table = HashObj(HeapId(1), "HashMap", emptyList(), 0, setLike = false)
        val held = step(frames = listOf(frame(variables = listOf(int("n", 1), ref("m", 1), ref("other", 1)))), heap = heapOf(table))
        assertEquals(listOf(VizSpec.HashBuckets("m")), VizAutoSelect.select(trace(step(), held)))
        // A table no variable points at cannot be named in a spec.
        assertEquals(emptyList<VizSpec>(), VizAutoSelect.select(trace(step(heap = heapOf(table)))))
    }

    @Test
    fun rules5And6CallsSelectTheStackAndRecursionAlsoTheCallTree() {
        val call = Event.Call(1, "square", emptyList())
        val twoFrames = step(call, listOf(frame(), frame("square", 1)))
        assertEquals(listOf(VizSpec.StackFrames), VizAutoSelect.select(trace(step(), twoFrames)))

        val recursive = step(Event.Call(2, "fib", emptyList()), listOf(frame(), frame("fib", 1), frame("fib", 2)))
        assertEquals(listOf(VizSpec.CallTree(), VizSpec.StackFrames), VizAutoSelect.select(trace(step(), twoFrames, recursive)))
    }

    @Test
    fun rule7AnObjectOfTheProgramsOwnClassSelectsTheHeapGraph() {
        val counter = RecordObj(HeapId(1), "Counter", emptyList())
        assertEquals(listOf(VizSpec.HeapGraph()), VizAutoSelect.select(trace(step(), step(heap = heapOf(counter)))))
        // Exceptions and iterators are records too, and do not count.
        val others = heapOf(
            RecordObj(HeapId(1), "ArithmeticException", emptyList()),
            RecordObj(HeapId(2), "StackOverflowError", emptyList()),
            RecordObj(HeapId(3), "ListIterator", emptyList()),
            TextObj(HeapId(4), "String", "x", true),
        )
        assertEquals(emptyList<VizSpec>(), VizAutoSelect.select(trace(step(), step(heap = others))))
    }

    @Test
    fun rule8ArraysSelectIndexedBoxesWithUpToTwoVariablesAndTheIndexesUsed() {
        val heap = heapOf(
            ArrayObj(HeapId(1), "int[]", emptyList()),
            ArrayObj(HeapId(2), "int[]", emptyList()),
            ArrayObj(HeapId(3), "int[]", emptyList()),
        )
        val variables = listOf(ref("a", 1), ref("b", 2), ref("c", 3), int("i", 2), int("n", 9))
        val held = step(frames = listOf(frame(variables = variables)), heap = heap)
        assertEquals(listOf(VizSpec.IndexedBoxes(listOf("a", "b"))), VizAutoSelect.select(trace(step(), held)))

        // `i` stands in the subscript of the line that read; `n` does not, and `sum` merely holds the same number as the index.
        val source = "int x = a[i] + n + sum;\ns[n] = 1;\n"
        val readSpan = Span(1, 1, 1, 24)
        val withSum = listOf(ref("a", 1), ref("b", 2), ref("c", 3), int("i", 2), int("n", 9), int("sum", 2))
        val held2 = step(frames = listOf(frame(variables = withSum)), heap = heap)
        val read = held2.copy(reads = listOf(Loc.Element(HeapId(1), 2)), span = readSpan)
        assertEquals(listOf(VizSpec.IndexedBoxes(listOf("a", "b"), listOf("i"))), VizAutoSelect.select(trace(step(), held2, read, source = source)))

        // A written element counts the same way, and so does an element of text.
        val text = heapOf(TextObj(HeapId(1), "String", "word", true))
        val write = step(
            Event.Assign(Loc.Element(HeapId(1), 9), Value.Null, Value.Null, "="),
            listOf(frame(variables = listOf(ref("s", 1, "String"), int("n", 9)))),
            text,
            span = Span(2, 1, 2, 11),
        )
        assertEquals(listOf(VizSpec.IndexedBoxes(listOf("s"), listOf("n"))), VizAutoSelect.select(trace(step(), write, source = source)))
    }

    @Test
    fun rule9NestedLoopsSelectTheGridForThePairWithTheMostInnerBodySteps() {
        fun body(outer: Int, inner: Int) = inLoop(Event.Print("*"), outer, 1, LoopPart.BODY, inner = LoopPos(inner, 1, 1, LoopPart.BODY))
        val innerCheck = inLoop(check(true), 4, 1, LoopPart.BODY, inner = LoopPos(5, 1, 1, LoopPart.CONDITION))
        val steps = arrayOf(step(), innerCheck, body(4, 5), body(4, 8), body(4, 8))
        // Rule 11 does not fire as well.
        assertEquals(listOf(VizSpec.CounterGrid(4, 8)), VizAutoSelect.select(trace(*steps)))
        // A tie goes to the pair met first; an inner loop whose body never ran still counts as nested.
        assertEquals(listOf(VizSpec.CounterGrid(4, 5)), VizAutoSelect.select(trace(step(), innerCheck, body(4, 5), body(4, 8))))
        assertEquals(listOf(VizSpec.CounterGrid(4, 5)), VizAutoSelect.select(trace(step(), innerCheck)))
    }

    @Test
    fun rule10DigitPeelingNeedsModTenAndADivisionByTenOfTheSameVariable() {
        val source = "int d = n % 10;\nn = n / 10;\nm /= 10;\nint e = m % 100;\nsum += m % 10;\n"
        val takeDigit = step(declare("d", 4), span = Span(1, 5, 1, 15))
        val shorten = step(assign("n", 1234, 123), span = Span(2, 1, 2, 11))
        val shortenM = step(assign("m", 50, 5, "/="), span = Span(3, 1, 3, 8))
        val modHundred = step(declare("e", 5), span = Span(4, 5, 4, 16))
        val addDigit = step(assign("sum", 0, 5, "+="), span = Span(5, 1, 5, 14))
        val source2 = "sum += n % 10;\nn = n / 10;\n"
        val addDigitOfN = step(assign("sum", 0, 4, "+="), span = Span(1, 1, 1, 14))

        // The digit is named when a variable is given `n % 10`.
        assertEquals(listOf(VizSpec.DigitPeel("n", "d")), VizAutoSelect.select(trace(step(), takeDigit, shorten, source = source)))
        // Without a variable for it, only the number is named.
        assertEquals(listOf(VizSpec.DigitPeel("n")), VizAutoSelect.select(trace(step(), addDigitOfN, shorten, source = source2)))
        // One without the other is not digit peeling, and `% 100` is not `% 10`.
        assertEquals(emptyList<VizSpec>(), VizAutoSelect.select(trace(step(), takeDigit, source = source)))
        assertEquals(emptyList<VizSpec>(), VizAutoSelect.select(trace(step(), shorten, source = source)))
        assertEquals(emptyList<VizSpec>(), VizAutoSelect.select(trace(step(), modHundred, shortenM, source = source)))
        // `/=` divides too, and the digit may be used without a variable of its own.
        assertEquals(listOf(VizSpec.DigitPeel("m")), VizAutoSelect.select(trace(step(), shortenM, addDigit, source = source)))
    }

    @Test
    fun rule10NamesTheDigitVariableAndTheVariableThatGathersTheDigits() {
        val source = "int d = n % 10;\nrev = rev * 10 + d;\nn /= 10;\ntotal = total * 10 + e;\n"
        val takeDigit = step(declare("d", 4), span = Span(1, 5, 1, 15))
        val join = step(assign("rev", 0, 4), span = Span(2, 1, 2, 19))
        val shorten = step(assign("n", 1234, 123, "/="), span = Span(3, 1, 3, 8))
        val joinOther = step(assign("total", 0, 5), span = Span(4, 1, 4, 23))

        assertEquals(
            listOf(VizSpec.DigitPeel("n", "d", "rev")),
            VizAutoSelect.select(trace(step(), takeDigit, join, shorten, source = source)),
        )
        // A result is only the one that gathers this digit.
        assertEquals(
            listOf(VizSpec.DigitPeel("n", "d")),
            VizAutoSelect.select(trace(step(), takeDigit, joinOther, shorten, source = source)),
        )
    }

    @Test
    fun rule11ASingleLoopSelectsTheTableForTheLoopWithTheMostRounds() {
        val short = arrayOf(
            inLoop(check(true), 3, 1, LoopPart.CONDITION),
            inLoop(assign("a", 0, 1), 3, 1, LoopPart.BODY),
            inLoop(check(false), 3, 2, LoopPart.CONDITION),
        )
        val long = arrayOf(
            inLoop(declare("i", 0), 7, 0, LoopPart.INIT),
            inLoop(check(true), 7, 1, LoopPart.CONDITION),
            inLoop(assign("sum", 0, 1, "+="), 7, 1, LoopPart.BODY),
            inLoop(assign("i", 0, 1, "++"), 7, 1, LoopPart.UPDATE),
            inLoop(check(true), 7, 2, LoopPart.CONDITION),
            inLoop(assign("sum", 1, 3, "+="), 7, 2, LoopPart.BODY),
            inLoop(check(false), 7, 3, LoopPart.CONDITION),
        )
        assertEquals(listOf(VizSpec.IterationTable(7, listOf("i", "sum"))), VizAutoSelect.select(trace(step(), *short, *long)))
        assertEquals(listOf(VizSpec.IterationTable(3, listOf("a"))), VizAutoSelect.select(trace(step(), *short)))
    }

    @Test
    fun rule11ListsAtMostFourVariablesAndSkipsOneDeclaredWithoutAValue() {
        val unset = inLoop(Event.Declare(local("later"), Value.Unset), 3, 1, LoopPart.BODY)
        val assigned = listOf("a", "b", "c", "d", "e").map { inLoop(assign(it, 0, 1), 3, 1, LoopPart.BODY) }
        val picked = VizAutoSelect.select(trace(step(), unset, *assigned.toTypedArray()))
        assertEquals(listOf(VizSpec.IterationTable(3, listOf("a", "b", "c", "d"))), picked)
    }

    @Test
    fun rule12OutputOfMoreThanOneLineSelectsTheCharacterGrid() {
        assertEquals(listOf(VizSpec.CharGrid), VizAutoSelect.select(trace(step(), stdout = "*\n**\n")))
        assertEquals(listOf(VizSpec.CharGrid), VizAutoSelect.select(trace(step(), stdout = "a\nb")))
        assertEquals(emptyList<VizSpec>(), VizAutoSelect.select(trace(step(), stdout = "10\n")))
        assertEquals(emptyList<VizSpec>(), VizAutoSelect.select(trace(step(), stdout = "")))
    }

    @Test
    fun theRulesApplyInOrderAndTheResultIsCutToFour() {
        val counter = RecordObj(HeapId(1), "Counter", emptyList())
        val error = RecordObj(HeapId(2), "ArithmeticException", emptyList())
        val nested = listOf(LoopPos(4, 1, 1, LoopPart.BODY), LoopPos(5, 1, 1, LoopPart.BODY))
        val call = step(Event.Call(1, "helper", emptyList()), listOf(frame(loops = nested), frame("helper", 1)), heapOf(counter))
        val thrown = step(Event.Throw(HeapId(2), "ArithmeticException", "/ by zero"), listOf(frame(loops = nested)), heapOf(counter, error))
        val picked = VizAutoSelect.select(trace(step(), call, thrown, stdout = "a\nb\n"))
        // Rules 3, 6, 7 and 9 fire before rule 12, so the character grid is the one left out.
        assertEquals(listOf(VizSpec.ExceptionUnwind, VizSpec.StackFrames, VizSpec.HeapGraph(), VizSpec.CounterGrid(4, 5)), picked)
        assertEquals(VizAutoSelect.MAX_SPECS, picked.size)
    }
}
