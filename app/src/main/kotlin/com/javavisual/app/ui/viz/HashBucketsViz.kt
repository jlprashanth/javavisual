package com.javavisual.app.ui.viz

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.javavisual.app.R
import com.javavisual.app.ui.theme.CodeTextStyle
import com.javavisual.app.ui.theme.LocalCodeColors
import com.javavisual.trace.Event
import com.javavisual.trace.HashObj
import com.javavisual.trace.HashPhase
import com.javavisual.trace.HeapId
import com.javavisual.trace.HeapObject
import com.javavisual.trace.Trace
import com.javavisual.trace.Value
import com.javavisual.trace.show
import com.javavisual.trace.viz.VizSpec

// ---- Index ----

/** How a chip is drawn at the current step. */
internal enum class ChipMark {
    NONE,

    /** The current step put this entry in the table or replaced its value. */
    CHANGED,

    /** The key the step is comparing with. */
    COMPARING,

    /** Not in the table yet: where the step is about to put the key. */
    GHOST,
}

/**
 * One entry of a chain. [value] is null for a set. [movedFrom] is the bucket the entry stood in before
 * the table doubled at this step; the chip flies from there.
 */
internal data class Chip(val key: String, val value: String?, val mark: ChipMark, val movedFrom: Int? = null)

/** One bucket of the strip. [lit] when the current step is working in it. */
internal data class BucketRow(val index: Int, val chain: List<Chip>, val lit: Boolean)

/** One line of the operation banner, in the order a table works: hash, bucket, compare, place or replace, grow. */
internal sealed interface HashStage {
    /** The key's own hash code ([raw]) and the number the table works with ([spread], the top bits mixed in). */
    data class Hashed(val key: String, val raw: Int, val spread: Int) : HashStage {
        /** True when mixing in the top bits gave another number: the banner then says so. */
        val mixed: Boolean get() = raw != spread
    }

    /** `spread & mask` is [bucket]; [mask] is the number of buckets minus one. */
    data class Indexed(val spread: Int, val mask: Int, val bucket: Int) : HashStage

    /** The looked-for [key] against the [stored] key at the same spot of the chain. Equals is asked only when [sameHash]. */
    data class Compared(val key: String, val stored: String, val sameHash: Boolean, val equal: Boolean) : HashStage

    /** A new entry: at the end of a chain that already had [position] entries, or alone in an empty bucket. */
    data class Placed(val key: String, val bucket: Int, val position: Int) : HashStage

    data class Replaced(val key: String, val bucket: Int, val setLike: Boolean) : HashStage

    data class Removed(val key: String, val bucket: Int, val found: Boolean) : HashStage

    /**
     * The table of [from] buckets doubles to [to]: it has [size] entries, more than [limit] (3/4 of [from]), or, when [size] is not
     * over the limit, one chain grew too long (the JDK's ninth entry in a bucket of a small table).
     */
    data class Resized(val size: Int, val limit: Int, val from: Int, val to: Int) : HashStage
}

/** What the strip says in place of buckets. */
internal enum class BucketsNote {
    /** The variable does not exist yet. */
    NOTHING_YET,

    /** The variable is `null`. */
    NULL,

    /** The variable holds something that is not a hash table (a `TreeMap`, a `LinkedHashMap`, a list). */
    NOT_A_TABLE,
}

/**
 * Everything the buckets show at one step. [stages] is the banner; [current] is the stage this step is at: the last one
 * on a Hash step, and on an `Op` step too (the whole operation is listed, the last stage is its result). -1: no operation.
 */
internal data class BucketsState(
    val name: String,
    val typeName: String,
    val setLike: Boolean,
    val rows: List<BucketRow>,
    val size: Int,
    val capacity: Int,
    val resizeAt: Int,
    /** The capacity after the doubling, while a Resize stage is the current one: the table has not changed yet. */
    val growingTo: Int?,
    val stages: List<HashStage>,
    val current: Int,
    val note: BucketsNote?,
) {
    val hasTable: Boolean get() = note == null
}

/** The number of entries at which a table of [capacity] buckets doubles: 3/4 of it. */
internal fun resizeAt(capacity: Int): Int = capacity * 3 / 4

/** The hash code a key had before the table mixed in its top bits; `spread` is `h ^ (h >>> 16)`, which is its own inverse for this. */
internal fun unspread(spread: Int): Int = spread xor (spread ushr 16)

/** Everything the buckets show at [stepIndex] for [spec]. A pure function of the trace. */
internal fun buildBuckets(trace: Trace, stepIndex: Int, spec: VizSpec.HashBuckets): BucketsState {
    val step = trace.steps[stepIndex]
    val heap = step.heap
    val value = lookup(step, spec.variable)
    val emptyTable = { note: BucketsNote, type: String ->
        BucketsState(spec.variable, type, false, emptyList(), 0, 0, 0, null, emptyList(), -1, note)
    }
    val id = when (value) {
        null -> return emptyTable(BucketsNote.NOTHING_YET, "")
        Value.Null -> return emptyTable(BucketsNote.NULL, "")
        is Value.Ref -> value.id
        else -> return emptyTable(BucketsNote.NOT_A_TABLE, "")
    }
    val table = heap[id] as? HashObj ?: return emptyTable(BucketsNote.NOT_A_TABLE, heap[id]?.typeName ?: "")

    val operation = operationAt(trace, stepIndex, id, table)
    val previous = trace.steps.getOrNull(stepIndex - 1)?.heap?.get(id) as? HashObj
    val capacity = table.buckets.size

    // Which chip the step is about, and which bucket is lit.
    val marks = HashMap<Pair<Int, Int>, ChipMark>()
    var lit: Int? = null
    var ghost: Triple<Int, Int, Chip>? = null
    var movedFrom: Map<String, Int> = emptyMap()
    when (val event = step.event) {
        is Event.Hash -> {
            when (event.phase) {
                HashPhase.HASH, HashPhase.RESIZE -> Unit
                HashPhase.INDEX -> lit = event.bucket
                HashPhase.COMPARE -> {
                    lit = event.bucket
                    event.chainPos?.let { marks[event.bucket to it] = ChipMark.COMPARING }
                }
                HashPhase.PLACE -> {
                    lit = event.bucket
                    val at = event.chainPos ?: table.buckets.getOrNull(event.bucket)?.size ?: 0
                    ghost = Triple(event.bucket, at, Chip(event.key.show(heap), ghostValue(trace, stepIndex, id), ChipMark.GHOST))
                }
                HashPhase.REPLACE -> {
                    lit = event.bucket
                    event.chainPos?.let { marks[event.bucket to it] = ChipMark.CHANGED }
                }
            }
        }
        is Event.Op -> if (event.target == id) {
            val info = event.hash
            if (info != null) {
                val key = info.key.show(heap)
                val at = chipOf(table, key, info.hash, heap)
                if (at != null) {
                    if (event.name != "remove") marks[at] = ChipMark.CHANGED
                    lit = at.first
                } else {
                    lit = info.bucket.takeIf { it < capacity }
                }
                if (previous != null && previous.buckets.size != capacity) movedFrom = bucketsOf(previous, trace.steps[stepIndex - 1].heap)
            }
        }
        else -> Unit
    }

    val rows = table.buckets.mapIndexed { index, chain ->
        val chips = ArrayList<Chip>(chain.size + 1)
        for ((position, entry) in chain.withIndex()) {
            val text = entry.key.show(heap)
            chips.add(
                Chip(
                    key = text,
                    value = entry.value?.show(heap).takeUnless { table.setLike },
                    mark = marks[index to position] ?: ChipMark.NONE,
                    movedFrom = movedFrom[chipId(text, entry.hash)]?.takeIf { it != index },
                ),
            )
        }
        val g = ghost
        if (g != null && g.first == index) chips.add(minOf(g.second, chips.size), g.third)
        BucketRow(index, chips, lit == index)
    }
    return BucketsState(
        name = spec.variable,
        typeName = table.typeName,
        setLike = table.setLike,
        rows = rows,
        size = table.size,
        capacity = capacity,
        resizeAt = resizeAt(capacity),
        growingTo = if (step.event is Event.Hash) (operation.stages.getOrNull(operation.current) as? HashStage.Resized)?.to else null,
        stages = operation.stages,
        current = operation.current,
        note = null,
    )
}

/** The place of the entry with [key] (its text) and spread [hash] in the table: bucket and position in the chain. */
private fun chipOf(table: HashObj, key: String, hash: Int, heap: Map<HeapId, HeapObject>): Pair<Int, Int>? {
    for ((b, chain) in table.buckets.withIndex()) {
        for ((p, entry) in chain.withIndex()) {
            if (entry.hash == hash && entry.key.show(heap) == key) return b to p
        }
    }
    return null
}

/** Where every entry of [table] stood: key text and hash to its bucket. */
private fun bucketsOf(table: HashObj, heap: Map<HeapId, HeapObject>): Map<String, Int> {
    val out = HashMap<String, Int>()
    for ((b, chain) in table.buckets.withIndex()) for (entry in chain) out[chipId(entry.key.show(heap), entry.hash)] = b
    return out
}

private fun chipId(key: String, hash: Int): String = "$hash:$key"

/** The value the `put` that is about to happen will store, from the `Op` step that follows the Hash steps. A set has none. */
private fun ghostValue(trace: Trace, stepIndex: Int, id: HeapId): String? {
    for (i in stepIndex + 1 until minOf(trace.steps.size, stepIndex + 12)) {
        val next = trace.steps[i]
        val event = next.event
        if (event is Event.Op && event.target == id) {
            return event.args.getOrNull(1)?.show(next.heap)
        }
    }
    return null
}

private class Operation(val stages: List<HashStage>, val current: Int)

private val NO_OPERATION = Operation(emptyList(), -1)

/** The banner of the step: the Hash steps of its operation up to this one, or the whole operation at its `Op` step. */
private fun operationAt(trace: Trace, stepIndex: Int, id: HeapId, table: HashObj): Operation {
    val step = trace.steps[stepIndex]
    return when (val event = step.event) {
        is Event.Hash -> if (event.obj == id) hashSteps(trace, stepIndex, id) else NO_OPERATION
        is Event.Op -> if (event.target == id && event.hash != null) opStages(trace, stepIndex, id, event) else NO_OPERATION
        else -> NO_OPERATION
    }
}

/** The stages of the operation the Hash step [stepIndex] belongs to, from its HASH step to this one. */
private fun hashSteps(trace: Trace, stepIndex: Int, id: HeapId): Operation {
    val steps = ArrayList<Int>()
    var i = stepIndex
    while (i >= 0) {
        val event = trace.steps[i].event
        if (event is Event.Op) break
        if (event is Event.Hash && event.obj == id) {
            steps.add(i)
            if (event.phase == HashPhase.HASH) break
        }
        i--
    }
    steps.reverse()
    val stages = steps.mapNotNull { stageOfHashStep(trace, it, id) }
    return Operation(stages, stages.lastIndex)
}

private fun stageOfHashStep(trace: Trace, index: Int, id: HeapId): HashStage? {
    val step = trace.steps[index]
    val event = step.event as? Event.Hash ?: return null
    val heap = step.heap
    val table = heap[id] as? HashObj ?: return null
    val key = event.key.show(heap)
    return when (event.phase) {
        HashPhase.HASH -> HashStage.Hashed(key, unspread(event.hash), event.hash)
        HashPhase.INDEX -> HashStage.Indexed(event.hash, table.buckets.size - 1, event.bucket)
        HashPhase.COMPARE -> {
            val at = event.chainPos ?: 0
            val stored = table.buckets.getOrNull(event.bucket)?.getOrNull(at)
            val storedKey = stored?.key?.show(heap) ?: "?"
            HashStage.Compared(key, storedKey, stored?.hash == event.hash, equal = compareWasEqual(trace, index, id))
        }
        HashPhase.PLACE -> HashStage.Placed(key, event.bucket, event.chainPos ?: 0)
        HashPhase.REPLACE -> HashStage.Replaced(key, event.bucket, table.setLike)
        HashPhase.RESIZE -> HashStage.Resized(table.size + 1, resizeAt(table.buckets.size), table.buckets.size, event.bucket)
    }
}

/**
 * Whether the comparison at [index] found the key. Only the last comparison of an operation can: the step after it is then
 * a REPLACE, or the `Op` step of a `remove` that made the table smaller.
 */
private fun compareWasEqual(trace: Trace, index: Int, id: HeapId): Boolean {
    val next = trace.steps.getOrNull(index + 1) ?: return false
    val event = next.event
    return when {
        event is Event.Hash && event.obj == id -> event.phase == HashPhase.REPLACE
        event is Event.Op && event.target == id && event.name.startsWith("remove") -> {
            val before = (trace.steps[index].heap[id] as? HashObj)?.size ?: return false
            val after = (next.heap[id] as? HashObj)?.size ?: return false
            after < before
        }
        else -> false
    }
}

/** The whole operation of an `Op` step: what [HashInfo] and the table before the step tell. */
private fun opStages(trace: Trace, stepIndex: Int, id: HeapId, op: Event.Op): Operation {
    val info = op.hash ?: return NO_OPERATION
    val step = trace.steps[stepIndex]
    val heap = step.heap
    val after = heap[id] as? HashObj ?: return NO_OPERATION
    // The heap changes at the Op step; the step before it still holds the table as the operation found it.
    val beforeStep = trace.steps.getOrNull(stepIndex - 1)
    val before = beforeStep?.heap?.get(id) as? HashObj ?: after
    val beforeHeap = beforeStep?.heap ?: heap
    val key = info.key.show(heap)
    val stages = ArrayList<HashStage>()
    stages.add(HashStage.Hashed(key, unspread(info.hash), info.hash))
    stages.add(HashStage.Indexed(info.hash, before.buckets.size - 1, info.bucket))
    val chain = before.buckets.getOrNull(info.bucket).orEmpty()
    val remove = op.name == "remove"
    val found = if (remove) after.size < before.size else info.replaced
    // The keys the operation looked at: the chain up to where it stopped.
    val looked = if (found) info.chainPos + 1 else if (remove) chain.size else info.chainPos
    for (position in 0 until minOf(looked, chain.size)) {
        val stored = chain[position]
        stages.add(
            HashStage.Compared(key, stored.key.show(beforeHeap), stored.hash == info.hash, equal = found && position == looked - 1),
        )
    }
    when {
        remove -> stages.add(HashStage.Removed(key, info.bucket, found))
        info.replaced -> stages.add(HashStage.Replaced(key, info.bucket, after.setLike))
        else -> stages.add(HashStage.Placed(key, info.bucket, info.chainPos))
    }
    info.resizedTo?.let { stages.add(HashStage.Resized(after.size, resizeAt(before.buckets.size), before.buckets.size, it)) }
    return Operation(stages, stages.lastIndex)
}

// ---- View ----

private val ROW_HEIGHT = 36.dp
private val ROW_GAP = 4.dp
private val CHIP_HEIGHT = 28.dp
private val CHIP_PADDING = 10.dp
private val CHIP_GAP = 22.dp
private val GUTTER = 44.dp
private val EDGE = 12.dp
private val GLYPH_SIZE = 15.sp
private val SMALL_SIZE = 12.sp

/**
 * A hash table as a strip of numbered buckets with a chain of entries in each (VISUALIZERS section 12). A banner above it
 * says what the table is doing, stage by stage; a footer says how full it is.
 */
@Composable
fun HashBucketsViz(
    trace: Trace,
    stepIndex: Int,
    spec: VizSpec.HashBuckets,
    modifier: Modifier = Modifier,
) {
    val state = remember(trace, stepIndex, spec) { buildBuckets(trace, stepIndex, spec) }
    if (!state.hasTable) {
        val text = when (state.note) {
            BucketsNote.NULL -> stringResource(R.string.viz_buckets_null, spec.variable)
            BucketsNote.NOT_A_TABLE -> stringResource(R.string.viz_buckets_not_table, spec.variable)
            else -> stringResource(R.string.viz_boxes_empty)
        }
        Box(modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    var binary by remember { mutableStateOf(false) }
    // The card is as tall as its buckets need and scrolls when the area is shorter, so that a chain is never cut off by the
    // bottom edge. The banner and the footer scroll with the strip; a line says so while there is more below.
    val scroll = rememberScrollState()
    val density = LocalDensity.current.density
    var bannerHeight by remember { mutableIntStateOf(0) }
    var viewHeight by remember { mutableIntStateOf(0) }
    val stripHeight = EDGE * 2 + (ROW_HEIGHT + ROW_GAP) * state.rows.size
    val lit = state.rows.indexOfFirst { it.lit }
    LaunchedEffect(stepIndex, lit, bannerHeight, viewHeight) {
        if (lit < 0 || viewHeight <= 0) return@LaunchedEffect
        val top = bannerHeight + (EDGE + (ROW_HEIGHT + ROW_GAP) * lit).value * density
        val bottom = top + ROW_HEIGHT.value * density
        val edge = EDGE.value * density
        when {
            top - edge < scroll.value -> scroll.animateScrollTo((top - edge).toInt().coerceAtLeast(0))
            bottom + edge > scroll.value + viewHeight -> scroll.animateScrollTo((bottom + edge - viewHeight).toInt())
        }
    }
    Column(modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).fillMaxWidth().onSizeChanged { viewHeight = it.height }.verticalScroll(scroll)) {
            Box(Modifier.onSizeChanged { bannerHeight = it.height }) {
                Banner(state, binary, onToggleBinary = { binary = !binary })
            }
            Strip(state, stepIndex, Modifier.fillMaxWidth().height(stripHeight))
            Footer(state)
        }
        if (scroll.canScrollForward) {
            Text(
                stringResource(R.string.viz_buckets_more),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun Banner(state: BucketsState, binary: Boolean, onToggleBinary: () -> Unit) {
    val lines = state.stages.takeLast(MAX_BANNER_LINES)
    val offset = state.stages.size - lines.size
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (lines.isEmpty()) {
            Text(
                stringResource(R.string.viz_buckets_idle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        for ((i, stage) in lines.withIndex()) {
            val isCurrent = offset + i == state.current
            val toggles = stage is HashStage.Indexed
            Text(
                stageText(stage, binary),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                color = if (isCurrent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = if (toggles) Modifier.clickable(onClick = onToggleBinary) else Modifier,
            )
        }
    }
}

private const val MAX_BANNER_LINES = 5

@Composable
private fun stageText(stage: HashStage, binary: Boolean): String = when (stage) {
    is HashStage.Hashed -> {
        val own = if (stage.key.startsWith("\"")) stringResource(R.string.viz_buckets_hashed_text, stage.key, stage.raw)
        else stringResource(R.string.viz_buckets_hashed, stage.key, stage.raw)
        if (stage.mixed) own + "\n" + stringResource(R.string.viz_buckets_mixed, stage.raw, stage.spread) else own
    }
    is HashStage.Indexed ->
        if (binary) stringResource(
            R.string.viz_buckets_indexed_binary,
            Integer.toBinaryString(stage.spread), Integer.toBinaryString(stage.mask), stage.bucket,
        ) else stringResource(R.string.viz_buckets_indexed, stage.spread, stage.mask, stage.bucket)
    is HashStage.Compared ->
        if (stage.sameHash) stringResource(
            if (stage.equal) R.string.viz_buckets_compared_same else R.string.viz_buckets_compared_not,
            stage.key, stage.stored,
        ) else stringResource(R.string.viz_buckets_compared_hash, stage.stored)
    is HashStage.Placed ->
        if (stage.position == 0) stringResource(R.string.viz_buckets_placed_first, stage.key, stage.bucket)
        else stringResource(R.string.viz_buckets_placed_chain, stage.key, stage.bucket, stage.position + 1)
    is HashStage.Replaced ->
        if (stage.setLike) stringResource(R.string.viz_buckets_replaced_set, stage.key)
        else stringResource(R.string.viz_buckets_replaced, stage.key)
    is HashStage.Removed ->
        if (stage.found) stringResource(R.string.viz_buckets_removed, stage.key, stage.bucket)
        else stringResource(R.string.viz_buckets_not_found, stage.key, stage.bucket)
    is HashStage.Resized ->
        if (stage.size > stage.limit) stringResource(R.string.viz_buckets_resized, stage.size, stage.limit, stage.to)
        else stringResource(R.string.viz_buckets_resized_chain, stage.to)
}

@Composable
private fun Footer(state: BucketsState) {
    val text = if (state.growingTo != null) {
        stringResource(R.string.viz_buckets_footer_growing, state.size, state.capacity, state.growingTo)
    } else {
        stringResource(R.string.viz_buckets_footer, state.size, state.capacity, state.resizeAt)
    }
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

private class StripPalette(
    val ink: Color, val faint: Color, val border: Color, val fill: Color, val rowFill: Color, val litFill: Color,
    val fresh: Color, val onFresh: Color, val flash: Color, val read: Color,
)

private class StripUnits(val d: Float) {
    val rowH = ROW_HEIGHT.value * d
    val rowGap = ROW_GAP.value * d
    val chipH = CHIP_HEIGHT.value * d
    val chipPad = CHIP_PADDING.value * d
    val chipGap = CHIP_GAP.value * d
    val gutter = GUTTER.value * d
    val edge = EDGE.value * d
    val step get() = rowH + rowGap
}

private class StripLayout(
    /** For each row, the left edge of each of its chips and the chip's width. */
    val chips: List<List<Pair<Float, Float>>>,
    val width: Float,
    val height: Float,
    val focus: Rect?,
)

private fun layoutOf(state: BucketsState, u: StripUnits, glyphs: GlyphCache): StripLayout {
    var widest = 0f
    val chips = state.rows.map { row ->
        var x = u.gutter
        val placed = row.chain.map { chip ->
            val w = glyphs[chipText(chip)].size.width + 2 * u.chipPad
            val at = x to w
            x += w + u.chipGap
            at
        }
        widest = maxOf(widest, x)
        placed
    }
    val height = u.edge + state.rows.size * u.step + u.edge
    val litRow = state.rows.indexOfFirst { it.lit }
    val focus = if (litRow >= 0) {
        val top = u.edge + litRow * u.step
        Rect(0f, top, minOf(widest, u.gutter + 240 * u.d), top + u.rowH)
    } else {
        null
    }
    return StripLayout(chips, widest + u.edge, height, focus)
}

private fun chipText(chip: Chip): String = if (chip.value == null) chip.key else "${chip.key} → ${chip.value}"

@Composable
private fun Strip(state: BucketsState, stepIndex: Int, modifier: Modifier) {
    val pulse = rememberStepPulse(stepIndex)
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val glyphs = remember(measurer) { GlyphCache(measurer, CodeTextStyle.copy(fontSize = GLYPH_SIZE)) }
    val small = remember(measurer) { GlyphCache(measurer, CodeTextStyle.copy(fontSize = SMALL_SIZE)) }
    val bold = remember(measurer) { GlyphCache(measurer, CodeTextStyle.copy(fontSize = SMALL_SIZE, fontWeight = FontWeight.Bold)) }
    val colors = MaterialTheme.colorScheme
    val code = LocalCodeColors.current
    val palette = StripPalette(
        ink = colors.onSurface, faint = colors.onSurfaceVariant, border = colors.outline,
        fill = colors.surfaceVariant.copy(alpha = 0.5f), rowFill = colors.surfaceVariant.copy(alpha = 0.18f),
        litFill = colors.primary.copy(alpha = 0.16f),
        fresh = code.changedValue, onFresh = code.onChangedValue, flash = code.changedFlash, read = colors.primary,
    )
    val u = remember(density) { StripUnits(density.density) }
    val layout = remember(state, u) { layoutOf(state, u, glyphs) }
    PanCanvas(
        contentWidth = layout.width,
        contentHeight = layout.height,
        focus = layout.focus,
        focusKey = stepIndex,
        modifier = modifier,
    ) { visible ->
        drawStrip(state, layout, visible, palette, glyphs, small, bold, u, pulse.value)
    }
}

private fun DrawScope.drawStrip(
    state: BucketsState,
    layout: StripLayout,
    visible: Rect,
    p: StripPalette,
    glyphs: GlyphCache,
    small: GlyphCache,
    bold: GlyphCache,
    u: StripUnits,
    pulse: Float,
) {
    val thin = 1.dp.toPx()
    val thick = 2.dp.toPx()
    val round = CornerRadius(6.dp.toPx())
    val first = ((visible.top - u.edge) / u.step).toInt().coerceIn(0, state.rows.size)
    val last = (((visible.bottom - u.edge) / u.step).toInt() + 1).coerceIn(0, state.rows.size)
    // Entries that came from another bucket when the table doubled fly from where they were, so their old rows are drawn too.
    val flying = ArrayList<Triple<Int, Int, Chip>>()
    for (r in first until last) {
        val row = state.rows[r]
        val top = u.edge + r * u.step
        val band = Size(maxOf(layout.width, visible.right) - u.edge, u.rowH)
        drawRoundRect(if (row.lit) p.litFill else p.rowFill, Offset(u.edge, top), band, round)
        if (row.lit) drawRoundRect(p.read, Offset(u.edge, top), band, round, style = Stroke(thick))
        val number = bold[row.index.toString()]
        text(number, if (row.lit) p.ink else p.faint, u.edge + (u.gutter - u.edge - number.size.width) / 2f, top + (u.rowH - number.size.height) / 2f)
        for ((c, chip) in row.chain.withIndex()) {
            val (left, width) = layout.chips[r][c]
            if (c > 0) {
                val (prevLeft, prevWidth) = layout.chips[r][c - 1]
                arrow(p.faint, prevLeft + prevWidth, left, top + u.rowH / 2f, thin)
            }
            if (chip.movedFrom != null && pulse > 0f) {
                flying.add(Triple(r, c, chip))
                continue
            }
            drawChip(chip, left, top + (u.rowH - u.chipH) / 2f, width, u, p, glyphs, pulse, thin, thick, round)
        }
    }
    for ((r, c, chip) in flying) {
        val from = chip.movedFrom ?: continue
        val (left, width) = layout.chips[r][c]
        val targetTop = u.edge + r * u.step + (u.rowH - u.chipH) / 2f
        val sourceTop = u.edge + from * u.step + (u.rowH - u.chipH) / 2f
        drawChip(chip, left, targetTop + (sourceTop - targetTop) * pulse, width, u, p, glyphs, 0f, thin, thick, round)
    }
}

private fun DrawScope.drawChip(
    chip: Chip,
    left: Float,
    top: Float,
    width: Float,
    u: StripUnits,
    p: StripPalette,
    glyphs: GlyphCache,
    pulse: Float,
    thin: Float,
    thick: Float,
    round: CornerRadius,
) {
    val size = Size(width, u.chipH)
    val label = glyphs[chipText(chip)]
    when (chip.mark) {
        ChipMark.GHOST -> {
            val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
            drawRoundRect(p.read, Offset(left, top), size, round, style = Stroke(thick, pathEffect = dash))
            text(label, p.faint, left + (width - label.size.width) / 2f, top + (u.chipH - label.size.height) / 2f)
        }
        else -> {
            val changed = chip.mark == ChipMark.CHANGED
            drawRoundRect(if (changed) p.fresh else p.fill, Offset(left, top), size, round)
            if (changed) drawRoundRect(p.flash.copy(alpha = pulse * 0.8f), Offset(left, top), size, round)
            drawRoundRect(p.border, Offset(left, top), size, round, style = Stroke(thin))
            if (chip.mark == ChipMark.COMPARING) drawRoundRect(p.read, Offset(left, top), size, round, style = Stroke(thick))
            text(label, if (changed) p.onFresh else p.ink, left + (width - label.size.width) / 2f, top + (u.chipH - label.size.height) / 2f)
        }
    }
}

/** The link between two chips of a chain: a short line with an arrow head. */
private fun DrawScope.arrow(color: Color, from: Float, to: Float, y: Float, width: Float) {
    val head = 4.dp.toPx()
    drawLine(color, Offset(from + 2.dp.toPx(), y), Offset(to - 2.dp.toPx(), y), width * 1.5f)
    drawLine(color, Offset(to - 2.dp.toPx(), y), Offset(to - 2.dp.toPx() - head, y - head), width * 1.5f)
    drawLine(color, Offset(to - 2.dp.toPx(), y), Offset(to - 2.dp.toPx() - head, y + head), width * 1.5f)
}

private fun DrawScope.text(layout: TextLayoutResult, color: Color, x: Float, y: Float) {
    drawText(layout, color, Offset(x, y))
}
