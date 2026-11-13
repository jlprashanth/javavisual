package com.javavisual.trace

/*
 * The trace model. Frozen from milestone M1: only additive changes are allowed
 * (a new nullable field with a default, a new sealed subclass, a new enum constant),
 * and each one is recorded in docs/PROGRESS.md.
 */

data class Trace(
    val schema: Int = 1,
    val language: LanguageId,
    val source: String,
    /** Never empty. */
    val steps: List<Step>,
    /** Complete output of the run. */
    val stdout: String,
    val outcome: Outcome,
)

sealed interface Outcome {
    data object Normal : Outcome
    data class Uncaught(val typeName: String, val message: String?, val error: HeapId) : Outcome
    data class LimitHit(val limit: LimitKind) : Outcome
}

/** TEXT was added after M3 (additive): one String grew past `Limits.maxTextChars`. */
enum class LimitKind { STEPS, OUTPUT, HEAP, TEXT }

/** One finished action. The snapshot shows the state immediately after it. */
data class Step(
    val index: Int,
    /** 1-based line in Trace.source. */
    val line: Int,
    /** The exact expression or statement this step is about. */
    val span: Span,
    val event: Event,
    /** Call stack; first = entry frame, last = executing frame. */
    val frames: List<Frame>,
    /** Static fields, grouped by class. */
    val statics: List<StaticScope>,
    val heap: Map<HeapId, HeapObject>,
    /** Output so far = trace.stdout.substring(0, outLen). */
    val outLen: Int,
    val narration: String,
    /** Elements and fields read by this step (not locals). */
    val reads: List<Loc> = emptyList(),
    /** Reserved for TypeScript; always null in Java traces. */
    val async: AsyncState? = null,
)

/** 1-based lines and columns; the end is exclusive. */
data class Span(val startLine: Int, val startCol: Int, val endLine: Int, val endCol: Int)

data class Frame(
    /** Unique per call, in call order; the entry frame is 0. */
    val id: Int,
    /** The calling frame. */
    val parentId: Int?,
    val name: String,
    /** Line this frame is currently at. */
    val line: Int,
    /** `this`; null in static code. */
    val receiver: HeapId?,
    /** Outermost first; scopes[0] holds the parameters. */
    val scopes: List<Scope>,
    /** Loops this frame is currently inside, outermost first. */
    val loops: List<LoopPos>,
    /** Try blocks this frame is currently inside, outermost first. */
    val handlers: List<Handler>,
    val state: FrameState,
    /** Set on the Return step. */
    val returnValue: Value? = null,
)

enum class FrameState { RUNNING, WAITING, RETURNING, UNWINDING, SUSPENDED }

data class Scope(val id: Int, val kind: ScopeKind, val variables: List<Variable>)

enum class ScopeKind { PARAMETERS, BLOCK, LOOP, CATCH, LAMBDA, CLOSURE, MODULE }

data class Variable(
    val name: String,
    /** "int", "String", "int[]", "Counter", "number". */
    val typeName: String,
    val value: Value,
    val declLine: Int,
    val isFinal: Boolean = false,
)

data class StaticScope(val owner: String, val variables: List<Variable>)

/**
 * `run` counts, per trace and per `loopLine`, how many times that loop statement has been
 * entered (1-based). `iteration` is 1-based; INIT steps carry iteration 0.
 */
data class LoopPos(val loopLine: Int, val run: Int, val iteration: Int, val part: LoopPart)

enum class LoopPart { INIT, CONDITION, BODY, UPDATE }

data class Handler(val tryLine: Int, val catches: List<String>, val hasFinally: Boolean)
