package com.javavisual.lesson.model

import com.javavisual.trace.WriteMode
import com.javavisual.trace.viz.VizSpec
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

/*
 * One lesson file, field for field as LESSON_FORMAT.md defines it. A lesson never states an
 * answer the interpreter can compute: correct answers, table cells and expected outputs come
 * from running the programs (engine/Derive.kt, engine/Grader.kt).
 */

@Serializable
data class Lesson(
    val schema: Int,
    val id: String,
    val language: String,
    val stage: Int,
    val day: Int,
    val title: String,
    val goal: String,
    val minutes: Int,
    /** Missing only in the first lesson of the course. */
    val warmup: WarmupRef? = null,
    val watch: List<WatchSegment>,
    val takeaways: List<String>,
    val predict: List<PredictItem>,
    val trace: List<TraceItem>,
    val fix: FixPhase,
    val write: WritePhase,
)

/** A predict item of an earlier lesson, asked once at the start of this one. */
@Serializable
data class WarmupRef(val lesson: String, val item: String)

@Serializable
enum class ProgramFrame(val mode: WriteMode) {
    /** The code is the inside of `main`; the app adds the wrapper. */
    @SerialName("body")
    BODY(WriteMode.BODY),

    /** The code is a complete file. */
    @SerialName("file")
    FILE(WriteMode.FILE),
}

@Serializable
data class Program(
    val frame: ProgramFrame,
    /** Lines, written without the wrapper's indentation. */
    val code: List<String>,
    /** `normal`, `crash:<ExceptionType>` or `limit`. */
    val ends: String = ENDS_NORMAL,
) {
    companion object {
        const val ENDS_NORMAL = "normal"
        const val ENDS_LIMIT = "limit"
        const val ENDS_CRASH = "crash:"
    }
}

/** Which occurrence of the matching steps a [StepRef] means. */
@Serializable(with = HitSerializer::class)
sealed interface Hit {
    /** Counted from 1. */
    data class Nth(val n: Int) : Hit

    data object Last : Hit
}

/** In JSON a hit is a number, or the word `last`. */
object HitSerializer : KSerializer<Hit> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("Hit", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): Hit {
        val json = decoder as? JsonDecoder ?: throw SerializationException("A hit is read from JSON only")
        val element = json.decodeJsonElement()
        if (element is JsonPrimitive) {
            if (element.isString && element.content == "last") return Hit.Last
            val n = if (element.isString) null else element.intOrNull
            if (n != null) return Hit.Nth(n)
        }
        throw SerializationException("\"hit\" must be a whole number or \"last\", found $element")
    }

    override fun serialize(encoder: Encoder, value: Hit) {
        val json = encoder as? JsonEncoder ?: throw SerializationException("A hit is written to JSON only")
        json.encodeJsonElement(
            when (value) {
                is Hit.Nth -> JsonPrimitive(value.n)
                Hit.Last -> JsonPrimitive("last")
            },
        )
    }
}

/**
 * Points at steps of a program's trace: every step on [line] (or on one of [lines]) whose
 * event is [event], if one is named; [hit] picks one of them. `{ "step": "first" }` and
 * `{ "step": "last" }` name the first and the last step of the run.
 */
@Serializable
data class StepRef(
    /** Line of the assembled program, the one the learner sees. */
    val line: Int? = null,
    /** Instead of [line], in `trace.rows` only. */
    val lines: List<Int>? = null,
    /** `Declare`, `Assign`, `Condition`, ... */
    val event: String? = null,
    val hit: Hit? = null,
    val step: String? = null,
) {
    companion object {
        const val FIRST = "first"
        const val LAST = "last"

        /** The event names a lesson file may use. */
        val EVENTS = setOf(
            "Declare", "Assign", "Condition", "Switch", "Jump", "Print", "Call", "Return",
            "New", "Op", "Hash", "Pipe", "Throw", "Unwind", "Catch", "Finally",
        )
    }
}

@Serializable
data class Note(
    /** Names exactly one step. */
    val at: StepRef,
    val text: String,
)

@Serializable
data class WatchSegment(
    val id: String,
    val title: String,
    val program: Program,
    val viz: List<VizSpec>,
    val notes: List<Note>,
    /** Run options. The only value is `hash`. */
    val detail: List<String> = emptyList(),
) {
    companion object {
        const val DETAIL_HASH = "hash"
    }
}

@Serializable
enum class AskKind {
    /** The program's whole output. */
    @SerialName("output")
    OUTPUT,

    /** A variable's displayed value after a step. */
    @SerialName("variable")
    VARIABLE,

    /** How many steps match. */
    @SerialName("count")
    COUNT,
}

@Serializable
data class Ask(
    val kind: AskKind,
    /** [AskKind.VARIABLE]: the variable. */
    val name: String? = null,
    /** [AskKind.VARIABLE]: after which step. Default: the last step. */
    val at: StepRef? = null,
    /** [AskKind.COUNT]: the line whose steps are counted. */
    val line: Int? = null,
    /** [AskKind.COUNT]: only steps with this event. */
    val event: String? = null,
)

@Serializable
enum class InputKind {
    @SerialName("choice")
    CHOICE,

    @SerialName("text")
    TEXT,

    @SerialName("grid")
    GRID,
}

@Serializable
data class WrongAnswer(
    /** A wrong answer the learner is likely to give. */
    val answer: String,
    /** The misconception behind it. */
    val why: String,
    /** The one step that shows where that thinking breaks. */
    val replay: StepRef,
)

@Serializable
data class PredictItem(
    val id: String,
    val prompt: String,
    val program: Program,
    val ask: Ask,
    val input: InputKind,
    val wrong: List<WrongAnswer>,
    val viz: List<VizSpec>,
    /** The watch segment of this lesson that teaches this item. */
    val review: String,
    /** Whether later lessons may reuse this item as a warm-up. */
    val warmupOk: Boolean,
)

/** One column of a trace table: a variable, or the output. Exactly one of the two is set. */
@Serializable
data class Column(
    /** A variable's value after the row's step. */
    val `var`: String? = null,
    /** `line`: the current output line after the row's step. `all`: the whole output so far. */
    val out: String? = null,
) {
    /** What the column is called on screen and in feedback. */
    val label: String get() = `var` ?: KEY_OUT

    /** The key of this column in `columnWhy`. */
    val key: String get() = `var` ?: KEY_OUT

    companion object {
        const val KEY_OUT = "out"
        const val OUT_LINE = "line"
        const val OUT_ALL = "all"
    }
}

@Serializable
data class TraceItem(
    val id: String,
    val prompt: String,
    val program: Program,
    /** Every matching step is one row, in execution order. */
    val rows: StepRef,
    val columns: List<Column>,
    /** Cells shown already filled, as `[row, column]` counted from 0. */
    val given: List<List<Int>>,
    /** Per column key: a reminder shown when the first wrong cell is in that column. */
    val columnWhy: Map<String, String> = emptyMap(),
    val viz: List<VizSpec>,
)

@Serializable
data class TestCase(
    val id: String,
    /** `body` mode: lines declaring the inputs. */
    val given: List<String> = emptyList(),
    /** `functions` and `types` modes: lines for the body of `main`. */
    val driver: List<String> = emptyList(),
    /** `file` mode: variable name to initializer text. */
    val inputs: Map<String, String> = emptyMap(),
    /** How the test is named in the list. */
    val show: String? = null,
    /** True on exactly one test of a write phase: shown inside the problem statement. */
    val example: Boolean = false,
    /** An edge test is listed by this label only, until it fails. */
    val edge: String? = null,
)

@Serializable
data class FixPhase(
    val story: String,
    @Serializable(with = WriteModeSerializer::class) val mode: WriteMode,
    /** The buggy code. The learner edits this. */
    val code: List<String>,
    /** The corrected code. It defines the expected output of each test. */
    val fixed: List<String>,
    val tests: List<TestCase>,
    val bugWhy: String,
    val viz: List<VizSpec>,
    val strictWhitespace: Boolean = false,
    /** This lesson's own words for the ways a run of the buggy code can go wrong, in place of the shared text. Optional. */
    val feedback: List<FixFeedback> = emptyList(),
)

/**
 * What a Fix tells the learner, in the lesson's words, when a failed run is of the kind generic rule [rule] names
 * (LESSON_FORMAT section 10): [why] replaces the shared text, and [replay], when given, is the step of the
 * learner's own run the replay opens on, in place of the step where the output first differs.
 */
@Serializable
data class FixFeedback(
    /** An id of the generic feedback file: `output-too-long`, `case-only`, `crash-index`, ... */
    val rule: String,
    val why: String,
    val replay: StepRef? = null,
)

/**
 * The reference solution with one realistic mistake: [find] on line [line] becomes [replace].
 * A mistake that is one thought and needs two edits (two limits swapped, a statement moved)
 * has its second edit in [also].
 */
@Serializable
data class Mutant(
    val id: String,
    /** 1-based index into `solution`. */
    val line: Int,
    val find: String,
    val replace: String,
    /** The second edit of a two-line mutant, on a different line of `solution`. */
    val also: MutantEdit? = null,
    val why: String,
)

/** One edit of a mutant: [find] on line [line] of the unchanged `solution` becomes [replace]. */
@Serializable
data class MutantEdit(
    /** 1-based index into `solution`. */
    val line: Int,
    val find: String,
    val replace: String,
)

@Serializable
data class WritePhase(
    @Serializable(with = WriteModeSerializer::class) val mode: WriteMode,
    val prompt: List<String>,
    val tests: List<TestCase>,
    /** Defines every expected output. Never shown before the lesson is passed. */
    val solution: List<String>,
    val mutants: List<Mutant>,
    val hints: List<String>,
    val viz: List<VizSpec>,
    val strictWhitespace: Boolean = false,
)

/** In JSON a write mode is `body`, `functions`, `types` or `file`. */
object WriteModeSerializer : KSerializer<WriteMode> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("WriteMode", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): WriteMode {
        val text = decoder.decodeString()
        return WriteMode.entries.firstOrNull { it.name.lowercase() == text }
            ?: throw SerializationException("\"mode\" must be body, functions, types or file, found \"$text\"")
    }

    override fun serialize(encoder: Encoder, value: WriteMode) = encoder.encodeString(value.name.lowercase())
}
