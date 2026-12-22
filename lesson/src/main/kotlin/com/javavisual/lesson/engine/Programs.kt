package com.javavisual.lesson.engine

import com.javavisual.lesson.model.Program
import com.javavisual.lesson.model.TestCase
import com.javavisual.lesson.model.WatchSegment
import com.javavisual.trace.Assembled
import com.javavisual.trace.LanguageId
import com.javavisual.trace.Limits
import com.javavisual.trace.RunOptions
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.RuntimeRegistry
import com.javavisual.trace.TokenKind
import com.javavisual.trace.WriteMode

/**
 * Builds and runs the programs of lessons. Everything a lesson shows or grades comes from a
 * run made here; the same program is run once and then remembered.
 */
class Programs(private val registry: RuntimeRegistry) {
    private data class Key(
        val language: LanguageId,
        val source: String,
        val limits: Limits,
        val options: RunOptions,
        val overrides: Map<String, String>,
    )

    /** The newest runs, oldest dropped first. A trace is immutable, so it is shared freely. */
    private val cache = object : LinkedHashMap<Key, RunResult>(CACHE_SIZE * 2, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Key, RunResult>): Boolean = size > CACHE_SIZE
    }

    /** A watch, predict or trace program as the learner sees it. */
    fun assemble(language: LanguageId, program: Program): Assembled =
        registry.get(language).assemble(program.frame.mode, program.code)

    /** Fix or write code together with what one test adds: its `given` lines or its `driver`. */
    fun assemble(language: LanguageId, mode: WriteMode, code: List<String>, test: TestCase): Assembled =
        registry.get(language).assemble(mode, code, test.given, test.driver)

    fun run(
        language: LanguageId,
        source: String,
        limits: Limits = Limits(),
        options: RunOptions = RunOptions(),
        overrides: Map<String, String> = emptyMap(),
    ): RunResult {
        val key = Key(language, source, limits, options, overrides)
        synchronized(cache) { cache[key] }?.let { return it }
        val result = registry.get(language).run(RunRequest(source, limits, options, overrides))
        synchronized(cache) { cache[key] = result }
        return result
    }

    /** Whether [code] has a loop of its own: a `for`, a `while` or a `do` (words in a text or a comment do not count). */
    fun hasLoop(language: LanguageId, code: List<String>): Boolean {
        val source = code.joinToString("\n")
        return registry.get(language).tokenize(source).any { it.kind == TokenKind.KEYWORD && source.substring(it.start, it.end) in LOOP_WORDS }
    }

    /** Assembles and runs a watch, predict or trace program under [LESSON_LIMITS]. */
    fun run(language: LanguageId, program: Program, detail: List<String> = emptyList()): RunResult =
        run(language, assemble(language, program).source, LESSON_LIMITS, optionsFor(detail))

    companion object {
        private const val CACHE_SIZE = 64
        private val LOOP_WORDS = setOf("for", "while", "do")

        /** A program a lesson shows takes at most 200 steps; `ends: "limit"` must reach them. */
        val LESSON_LIMITS = Limits(maxSteps = 200)

        /** A reference run (`fix.fixed`, `write.solution`) takes at most 2,000 steps. */
        val REFERENCE_LIMITS = Limits(maxSteps = 2_000)

        /** Learner code, buggy code and mutants: stopped late enough to tell "slow" from "never ends". */
        val LEARNER_LIMITS = Limits()

        /** The run options a watch segment's `detail` list asks for. */
        fun optionsFor(detail: List<String>): RunOptions = RunOptions(hashSteps = WatchSegment.DETAIL_HASH in detail)
    }
}
