package com.javavisual.trace

import com.javavisual.trace.viz.VizSpec
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelTest {
    private class FakeRuntime(override val language: LanguageId) : LanguageRuntime {
        override val editorProfile = EditorProfile(emptyList(), "    ", '{', '}', "")
        override fun tokenize(source: String): List<Token> = emptyList()
        override fun assemble(mode: WriteMode, code: List<String>, given: List<String>, driver: List<String>) =
            Assembled(code.joinToString("\n"), 1, code.size, 0)
        override fun check(source: String): List<Diagnostic> = emptyList()
        override fun run(request: RunRequest): RunResult = RunResult.Rejected(emptyList())
    }

    @Test
    fun registryFindsRuntimesByLanguage() {
        val java = FakeRuntime(LanguageId.JAVA)
        val registry = RuntimeRegistry(listOf(java))
        assertTrue(registry.has(LanguageId.JAVA))
        assertFalse(registry.has(LanguageId.TYPESCRIPT))
        assertSame(java, registry.get(LanguageId.JAVA))
        assertThrows(IllegalStateException::class.java) { registry.get(LanguageId.TYPESCRIPT) }
    }

    @Test
    fun defaultLimits() {
        val limits = RunRequest("x").limits
        assertEquals(20_000, limits.maxSteps)
        assertEquals(200, limits.maxCallDepth)
        assertEquals(20_000, limits.maxOutputChars)
        assertEquals(5_000, limits.maxHeapObjects)
        assertEquals(10_000, limits.maxTextChars)
    }

    @Test
    fun vizSpecsUseTheTypeDiscriminator() {
        val json = Json
        val text = """
            [
              {"type": "iterationTable", "loopLine": 4, "columns": ["i", "sum"]},
              {"type": "counterGrid", "outerLine": 3, "innerLine": 4},
              {"type": "charGrid"},
              {"type": "digitPeel", "numberVar": "n"},
              {"type": "stackFrames"},
              {"type": "callTree", "function": "fib"},
              {"type": "indexedBoxes", "vars": ["a"], "pointers": ["lo", "hi"]},
              {"type": "heapGraph"},
              {"type": "hashBuckets", "variable": "m"},
              {"type": "exceptionUnwind"},
              {"type": "streamPipeline"},
              {"type": "eventLoop"}
            ]
        """.trimIndent()
        val specs = json.decodeFromString(ListSerializer(VizSpec.serializer()), text)
        assertEquals(
            listOf(
                VizSpec.IterationTable(4, listOf("i", "sum")),
                VizSpec.CounterGrid(3, 4),
                VizSpec.CharGrid,
                VizSpec.DigitPeel("n"),
                VizSpec.StackFrames,
                VizSpec.CallTree("fib"),
                VizSpec.IndexedBoxes(listOf("a"), listOf("lo", "hi")),
                VizSpec.HeapGraph(),
                VizSpec.HashBuckets("m"),
                VizSpec.ExceptionUnwind,
                VizSpec.StreamPipeline,
                VizSpec.EventLoop,
            ),
            specs,
        )
        val again = json.decodeFromString(ListSerializer(VizSpec.serializer()), json.encodeToString(ListSerializer(VizSpec.serializer()), specs))
        assertEquals(specs, again)
    }
}
