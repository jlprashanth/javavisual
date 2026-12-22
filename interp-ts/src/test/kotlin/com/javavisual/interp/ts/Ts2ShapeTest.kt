package com.javavisual.interp.ts

import com.javavisual.trace.Event
import com.javavisual.trace.FrameState
import com.javavisual.trace.FuncObj
import com.javavisual.trace.Loc
import com.javavisual.trace.Outcome
import com.javavisual.trace.RecordObj
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.ScopeKind
import com.javavisual.trace.Step
import com.javavisual.trace.Trace
import com.javavisual.trace.Value
import com.javavisual.trace.show
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The shape of TS2 traces: what the model holds for closures, objects, classes and calls (INTERPRETER_SPEC 3.7 and 4.4 to 4.7). */
class Ts2ShapeTest {
    private fun run(source: String): Trace = when (val r = TsRuntime().run(RunRequest(source))) {
        is RunResult.Ran -> r.trace
        is RunResult.Rejected -> throw AssertionError("rejected: ${r.diagnostics}")
    }

    private val counter = """
        function makeCounter() {
          let count: number = 0;
          return function (): number {
            count = count + 1;
            return count;
          };
        }
        const next = makeCounter();
        next();
        next();
    """.trimIndent() + "\n"

    @Test
    fun aClosureFrameShowsTheVariablesItHoldsInAClosureScope() {
        val trace = run(counter)
        val calls = trace.steps.filter { it.event is Event.Call && it.line == 3 }
        assertEquals(2, calls.size)
        val frame = calls[1].frames.last()
        val closure = frame.scopes.single { it.kind == ScopeKind.CLOSURE }
        assertEquals(listOf("count=1"), closure.variables.map { it.name + "=" + it.value.show(calls[1].heap) })
        assertEquals("parameters come first", ScopeKind.PARAMETERS, frame.scopes[0].kind)
    }

    @Test
    fun aFunctionObjectListsWhatItCaptured() {
        val trace = run(counter)
        val last = trace.steps.last()
        val fn = last.heap.values.filterIsInstance<FuncObj>().single { it.captured.isNotEmpty() }
        assertEquals(listOf("count"), fn.captured.map { it.name })
        assertEquals("2", fn.captured[0].value.show(last.heap))
    }

    @Test
    fun theTopLevelOfTheScriptIsNotCaptured() {
        val trace = run("let a: number = 1;\nconst f = () => a + 1;\nconsole.log(f());\n")
        val fn = trace.steps.last().heap.values.filterIsInstance<FuncObj>().single()
        assertEquals(emptyList<String>(), fn.captured.map { it.name })
    }

    @Test
    fun eachRoundOfALetLoopHasItsOwnVariable() {
        val trace = run(
            """
            const fs: (() => number)[] = [];
            for (let i = 0; i < 3; i++) {
              fs.push(() => i);
            }
            console.log(fs[0](), fs[1](), fs[2]());
            """.trimIndent() + "\n",
        )
        val last = trace.steps.last()
        val captured = last.heap.values.filterIsInstance<FuncObj>().map { it.captured.single { v -> v.name == "i" }.value.show(last.heap) }
        assertEquals(listOf("0", "1", "2"), captured)
        assertEquals("0 1 2\n", trace.stdout)
    }

    @Test
    fun staticFieldsAreShownPerClassAndWrittenThroughAStaticLocation() {
        val trace = run(
            """
            class Id {
              static next: number = 1;
              static bump(): void { Id.next = Id.next + 1; }
            }
            Id.bump();
            console.log(Id.next);
            """.trimIndent() + "\n",
        )
        val written = trace.steps.single { (it.event as? Event.Assign)?.loc is Loc.Static }
        assertEquals(listOf("2"), written.statics.single { it.owner == "Id" }.variables.map { it.value.show(written.heap) })
        assertEquals("2\n", trace.stdout)
    }

    @Test
    fun anObjectIsOnTheHeapWithEveryFieldUndefinedBeforeTheConstructorRuns() {
        val trace = run(
            """
            class P {
              z: number = 5;
              constructor(public x: number, public y: number) {}
            }
            const p = new P(1, 2);
            console.log(p);
            """.trimIndent() + "\n",
        )
        val created = trace.steps.single { it.event is Event.New }
        val obj = created.heap.values.filterIsInstance<RecordObj>().single()
        assertEquals("P", obj.typeName)
        assertEquals(listOf("x", "y", "z"), obj.fields.map { it.name })
        assertTrue(obj.fields.all { it.value.show(created.heap) == "undefined" })
        assertEquals("P { x: 1, y: 2, z: 5 }\n", trace.stdout)
    }

    @Test
    fun aReturnStepHasTheReturningFrameAndItsValue() {
        val trace = run("function f(): number {\n  return 7;\n}\nconsole.log(f());\n")
        val ret: Step = trace.steps.single { it.event is Event.Return }
        val frame = ret.frames.last()
        assertEquals(FrameState.RETURNING, frame.state)
        assertEquals("7", frame.returnValue?.show(ret.heap))
        assertEquals("f", frame.name)
        assertEquals(2, ret.line)
    }

    @Test
    fun aMethodCallsFrameHasTheObjectAsItsReceiver() {
        val trace = run("class A {\n  n: number = 1;\n  get1(): number {\n    return this.n;\n  }\n}\nconst a = new A();\nconsole.log(a.get1());\n")
        val call = trace.steps.last { it.event is Event.Call }
        val frame = call.frames.last()
        assertEquals("A.get1", frame.name)
        assertNotNull(frame.receiver)
        assertTrue(call.heap[frame.receiver!!] is RecordObj)
    }

    @Test
    fun readingAnArrayElementIsAReadOfThatElement() {
        val trace = run("const xs: number[] = [4, 5, 6];\nconst y = xs[1] + xs[2];\nconsole.log(y);\n")
        val step = trace.steps.single { it.line == 2 && it.event is Event.Declare }
        val elements = step.reads.filterIsInstance<Loc.Element>().map { it.index }
        assertEquals(listOf(1, 2), elements)
    }

    @Test
    fun readingABoxThatIsNotThereIsAReadOfThatBoxToo() {
        val trace = run("const xs: number[] = [4, 5, 6];\nconst y = xs[3];\nconst z = xs[-1];\nconsole.log(y, z);\n")
        fun reads(line: Int) = trace.steps.single { it.line == line && it.event is Event.Declare }.reads.filterIsInstance<Loc.Element>().map { it.index }
        assertEquals(listOf(3), reads(2))
        assertEquals(listOf(-1), reads(3))
        assertEquals("undefined undefined\n", trace.stdout)
    }

    @Test
    fun theCallDepthLimitIsARangeErrorAndTheStackNeverGrowsPastIt() {
        val trace = run("function f(n: number): number {\n  return f(n + 1);\n}\nf(0);\n")
        val outcome = trace.outcome as Outcome.Uncaught
        assertEquals("RangeError", outcome.typeName)
        assertEquals("Maximum call stack size exceeded", outcome.message)
        assertEquals(200, trace.steps.maxOf { it.frames.size })
        assertEquals("every function frame is unwound", 199, trace.steps.count { it.event is Event.Unwind } - 1)
    }

    @Test
    fun aMutatingArrayMethodIsOneOpStepAndAReadingOneIsNone() {
        val trace = run("const xs: number[] = [1];\nxs.push(2);\nconst n = xs.indexOf(2);\nconst s = xs.slice(0, 1);\nconsole.log(n, s);\n")
        assertEquals(1, trace.steps.count { it.event is Event.Op })
    }

    @Test
    fun anUncaughtErrorThrownTwoCallsDeepUnwindsEachFrameOnItsOwnLine() {
        val trace = run("function a(): void {\n  throw new Error(\"x\");\n}\nfunction b(): void {\n  a();\n}\nb();\n")
        val unwinds = trace.steps.filter { it.event is Event.Unwind }
        assertEquals(listOf(2, 5, 7), unwinds.map { it.line })
        assertEquals(listOf("a", "b", "script"), unwinds.map { it.frames.last().name })
        assertTrue(unwinds.all { it.frames.last().state == FrameState.UNWINDING })
    }

    @Test
    fun anUnknownValueKindIsNeverInTheTrace() {
        val trace = run("const o = { a: [1, { b: null }], f: (x: number) => x };\nconsole.log(o);\n")
        val value: Value = trace.steps.last().frames.last().scopes.last().variables.single { it.name == "o" }.value
        assertTrue(value is Value.Ref)
    }
}
