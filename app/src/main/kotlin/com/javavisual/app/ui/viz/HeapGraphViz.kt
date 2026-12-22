package com.javavisual.app.ui.viz

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.javavisual.trace.ArrayObj
import com.javavisual.trace.BoxObj
import com.javavisual.trace.BuilderObj
import com.javavisual.trace.Event
import com.javavisual.trace.FuncObj
import com.javavisual.trace.HashObj
import com.javavisual.trace.HeapId
import com.javavisual.trace.HeapObject
import com.javavisual.trace.Loc
import com.javavisual.trace.MapObj
import com.javavisual.trace.PipeObj
import com.javavisual.trace.PromiseObj
import com.javavisual.trace.RecordObj
import com.javavisual.trace.SeqObj
import com.javavisual.trace.Step
import com.javavisual.trace.TextObj
import com.javavisual.trace.Trace
import com.javavisual.trace.Value
import com.javavisual.trace.show
import com.javavisual.trace.viz.VizSpec

// ---- Index ----

/**
 * One line of a frame or of a card: a variable, a field or an element. Either [text] (a value drawn inline), or [target] (a
 * reference: an arrow runs to that card), or [isNull] (a crossed circle, no arrow).
 */
internal data class HeapSlot(
    val label: String,
    val text: String,
    val target: HeapId?,
    val isNull: Boolean,
    /** The current step wrote it. */
    val changed: Boolean,
)

/** The variables of one stack frame, or the static fields of one class ([waiting]: a frame that is not the executing one). */
internal data class HeapFrame(val title: String, val waiting: Boolean, val slots: List<HeapSlot>)

/**
 * One heap object. [greyed]: nothing points at it any more. [fresh]: it was made by this step (it fades in).
 * [more]: how many elements were left out because a card shows at most [MAX_CARD_SLOTS].
 */
internal data class HeapCard(
    val id: HeapId,
    val type: String,
    val tag: String?,
    val slots: List<HeapSlot>,
    val more: Int,
    val greyed: Boolean,
    val fresh: Boolean,
)

internal data class HeapGraphState(val frames: List<HeapFrame>, val cards: List<HeapCard>) {
    /** The ids of the cards some variable or field points at. */
    val targets: Set<HeapId>
        get() = (frames.flatMap { it.slots } + cards.flatMap { it.slots }).mapNotNull { it.target }.toSet()
}

/** A card shows at most this many fields or elements. */
internal const val MAX_CARD_SLOTS = 10

/** A text longer than this is cut and ends with `…`. */
internal const val MAX_SLOT_TEXT = 22

/**
 * What the heap graph shows at [stepIndex] for [spec] (VISUALIZERS section 11). A pure function of the trace.
 *
 * Without `showStrings` a `String` and a wrapper object (`Integer`, `Character`, ...) is a value written inline, with no card and
 * no arrow. With it each is a card, so two variables that hold the same object get arrows to one card and two equal objects
 * are two cards.
 */
internal fun buildHeapGraph(trace: Trace, stepIndex: Int, spec: VizSpec.HeapGraph): HeapGraphState {
    val step = trace.steps[stepIndex]
    val previous = trace.steps.getOrNull(stepIndex - 1)
    val heap = step.heap
    val reachable = reachableIds(step)
    val event = step.event
    val writtenLocal = (when (event) {
        is Event.Declare -> event.loc
        is Event.Assign -> event.loc as? Loc.Local
        else -> null
    })
    val writtenStatic = (event as? Event.Assign)?.loc as? Loc.Static
    val writtenField = (event as? Event.Assign)?.loc as? Loc.Field
    val writtenElement = (event as? Event.Assign)?.loc as? Loc.Element

    fun slot(label: String, value: Value, changed: Boolean): HeapSlot {
        return when (value) {
            Value.Null -> HeapSlot(label, "null", null, true, changed)
            is Value.Ref -> {
                val obj = heap[value.id]
                when {
                    obj == null -> HeapSlot(label, "?", null, false, changed)
                    !spec.showStrings && isValueObject(obj) -> HeapSlot(label, clip(value.show(heap)), null, false, changed)
                    else -> HeapSlot(label, "", value.id, false, changed)
                }
            }
            else -> HeapSlot(label, clip(value.show(heap)), null, false, changed)
        }
    }

    // Newest frame first, as on the Stack tab; the static fields last.
    val executing = step.frames.lastOrNull()?.id
    val frames = ArrayList<HeapFrame>()
    for (frame in step.frames.asReversed()) {
        val slots = ArrayList<HeapSlot>()
        frame.receiver?.let { slots.add(slot("this", Value.Ref(it), false)) }
        for (scope in frame.scopes) {
            for (v in scope.variables) {
                val changed = writtenLocal != null && writtenLocal.frameId == frame.id && writtenLocal.scopeId == scope.id && writtenLocal.name == v.name
                slots.add(slot(v.name, v.value, changed))
            }
        }
        frames.add(HeapFrame(frame.name, frame.id != executing, slots))
    }
    for (scope in step.statics) {
        if (scope.variables.isEmpty()) continue
        frames.add(
            HeapFrame(
                scope.owner, true,
                scope.variables.map { v -> slot(v.name, v.value, writtenStatic != null && writtenStatic.owner == scope.owner && writtenStatic.name == v.name) },
            ),
        )
    }

    val before = previous?.heap
    val newObject = (event as? Event.New)?.obj
    val cards = ArrayList<HeapCard>()
    for (id in heap.keys.sortedBy { it.n }) {
        val obj = heap[id] ?: continue
        if (!spec.showStrings && isValueObject(obj)) continue
        val rows: List<Pair<String, Value>> = when (obj) {
            is RecordObj -> obj.fields.map { it.name to it.value }
            is ArrayObj -> obj.elements.mapIndexed { i, v -> "[$i]" to v }
            is SeqObj -> obj.elements.mapIndexed { i, v -> "[$i]" to v }
            is FuncObj -> obj.captured.map { it.name to it.value }
            is MapObj -> obj.entries.map { it.key.show(heap) to (it.value ?: Value.Null) }
            is HashObj -> obj.buckets.flatten().map { it.key.show(heap) to (it.value ?: Value.Null) }
            is BoxObj -> listOf("" to (obj.value ?: Value.Null))
            else -> emptyList()
        }
        val slots = ArrayList<HeapSlot>()
        when (obj) {
            is TextObj -> slots.add(HeapSlot("", clip(Value.Ref(id).show(heap)), null, false, false))
            is BuilderObj -> slots.add(HeapSlot("", clip(Value.Ref(id).show(heap)), null, false, false))
            is BoxObj -> if (!obj.typeName.startsWith("Optional")) {
                slots.add(HeapSlot("", clip(obj.value?.show(heap) ?: "null"), null, false, false))
            } else if (obj.value == null) {
                // An empty Optional holds nothing: that is not the same as holding `null`.
                slots.add(HeapSlot("", EMPTY_OPTIONAL, null, false, false))
            } else {
                slots.addAll(rows.take(MAX_CARD_SLOTS).map { (label, v) -> slot(label, v, false) })
            }
            // A stream has no fields; its card says what it is made of. The last step's name joins when it runs.
            is PipeObj -> obj.stages.forEach { slots.add(HeapSlot("", it, null, false, false)) }
            is PromiseObj -> {}
            else -> for (row in rows.take(MAX_CARD_SLOTS)) {
                val changed = (writtenField != null && writtenField.obj == id && writtenField.name == row.first) ||
                    (writtenElement != null && writtenElement.obj == id && "[${writtenElement.index}]" == row.first)
                slots.add(slot(row.first, row.second, changed))
            }
        }
        val more = if (obj is TextObj || obj is BuilderObj || obj is BoxObj) 0 else (rows.size - MAX_CARD_SLOTS).coerceAtLeast(0)
        val fresh = (before != null && id !in before) || newObject == id
        cards.add(HeapCard(id, obj.typeName, tagOf(obj), slots, more, id !in reachable, fresh && stepIndex > 0))
    }
    return HeapGraphState(frames, cards)
}

/** A `String` or a wrapper object: drawn inline unless `showStrings` is on. An `Optional` is a box that is a real object. */
private fun isValueObject(obj: HeapObject): Boolean = obj is TextObj || (obj is BoxObj && !obj.typeName.startsWith("Optional"))

private fun tagOf(obj: HeapObject): String? = if (obj is TextObj && obj.interned) TAG_LITERAL else null

/** The small note on a String card that the compiler made when it read the program: one object for one literal text. */
internal const val TAG_LITERAL = "literal"

/** What the card of an empty `Optional` says, in place of a value. */
internal const val EMPTY_OPTIONAL = "empty"

private fun clip(text: String): String = if (text.length <= MAX_SLOT_TEXT) text else text.take(MAX_SLOT_TEXT - 1) + "…"

/**
 * The objects some variable still reaches: from the variables of every frame (and `this`), the static fields, the value a
 * frame is returning and the exception in flight, through every field, element and entry. The cards of all others are greyed.
 */
internal fun reachableIds(step: Step): Set<HeapId> {
    val seen = HashSet<HeapId>()
    val queue = ArrayDeque<HeapId>()
    fun add(value: Value?) {
        if (value is Value.Ref && seen.add(value.id)) queue.add(value.id)
    }
    for (frame in step.frames) {
        frame.receiver?.let { add(Value.Ref(it)) }
        for (scope in frame.scopes) for (v in scope.variables) add(v.value)
        add(frame.returnValue)
    }
    for (scope in step.statics) for (v in scope.variables) add(v.value)
    when (val e = step.event) {
        is Event.Throw -> add(Value.Ref(e.error))
        is Event.Catch -> add(Value.Ref(e.error))
        else -> {}
    }
    while (queue.isNotEmpty()) {
        when (val obj = step.heap[queue.removeFirst()] ?: continue) {
            is RecordObj -> obj.fields.forEach { add(it.value) }
            is ArrayObj -> obj.elements.forEach { add(it) }
            is SeqObj -> obj.elements.forEach { add(it) }
            is BoxObj -> add(obj.value)
            is MapObj -> obj.entries.forEach { add(it.key); add(it.value) }
            is HashObj -> obj.buckets.forEach { b -> b.forEach { add(it.key); add(it.value) } }
            is FuncObj -> obj.captured.forEach { add(it.value) }
            is PipeObj -> obj.source.forEach { add(it) }
            is PromiseObj -> add(obj.result)
            is TextObj, is BuilderObj -> {}
        }
    }
    return seen
}

// ---- View ----

private val EDGE = 12.dp
private val ROW_HEIGHT = 26.dp
private val TITLE_HEIGHT = 26.dp
private val PAD = 8.dp
private val BOX_GAP = 10.dp
private val COLUMN_GAP = 72.dp
private val DOT_SPACE = 22.dp
private val MIN_BOX_WIDTH = 96.dp
private val TEXT_SIZE = 14.sp
private val SMALL_SIZE = 11.sp
private const val GREY = 0.4f

/**
 * Objects and the variables that point at them (VISUALIZERS section 11): the variables of the stack frames on the left, one card per
 * heap object on the right, an arrow from every reference to its object. The card made by the step fades in, the field written by
 * the step is marked, and a card nothing points at is greyed.
 */
@Composable
fun HeapGraphViz(
    trace: Trace,
    stepIndex: Int,
    spec: VizSpec.HeapGraph,
    modifier: Modifier = Modifier,
) {
    val state = remember(trace, stepIndex, spec) { buildHeapGraph(trace, stepIndex, spec) }
    if (state.frames.isEmpty() && state.cards.isEmpty()) {
        Box(modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.viz_heap_empty), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val pulse = rememberStepPulse(stepIndex)
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val plain = remember(measurer) { GlyphCache(measurer, CodeTextStyle.copy(fontSize = TEXT_SIZE)) }
    val bold = remember(measurer) { GlyphCache(measurer, CodeTextStyle.copy(fontSize = TEXT_SIZE, fontWeight = FontWeight.Bold)) }
    val small = remember(measurer) { GlyphCache(measurer, CodeTextStyle.copy(fontSize = SMALL_SIZE)) }
    val colors = MaterialTheme.colorScheme
    val code = LocalCodeColors.current
    val palette = HeapPalette(
        ink = colors.onSurface, faint = colors.onSurfaceVariant, border = colors.outline, fill = colors.surfaceVariant.copy(alpha = 0.4f),
        fresh = code.changedValue, onFresh = code.onChangedValue, flash = code.changedFlash, arrow = colors.primary,
    )
    val layout = remember(state, density) { heapLayout(state, density.density, plain, bold, small) }
    PanCanvas(
        contentWidth = layout.width,
        contentHeight = layout.height,
        focus = layout.focus,
        focusKey = stepIndex,
        modifier = modifier,
    ) { _ ->
        val u = HeapUnits(density.density)
        // Arrows first, so the boxes cover their ends.
        for (arrow in layout.arrows) drawArrow(arrow, palette, u)
        for (frame in layout.frames) drawFrame(frame, palette, plain, bold, u)
        for (card in layout.cards) drawCard(card, palette, plain, bold, small, u, pulse.value)
    }
}

private class HeapPalette(
    val ink: Color, val faint: Color, val border: Color, val fill: Color, val fresh: Color, val onFresh: Color, val flash: Color, val arrow: Color,
)

private class HeapUnits(val d: Float) {
    val edge = EDGE.value * d
    val rowH = ROW_HEIGHT.value * d
    val titleH = TITLE_HEIGHT.value * d
    val pad = PAD.value * d
    val boxGap = BOX_GAP.value * d
    val columnGap = COLUMN_GAP.value * d
    val dotSpace = DOT_SPACE.value * d
    val minWidth = MIN_BOX_WIDTH.value * d
}

private class FrameLayout(val frame: HeapFrame, val rect: Rect, val rows: List<Rect>)

private class CardLayout(val card: HeapCard, val rect: Rect, val title: Rect, val rows: List<Rect>, val moreRect: Rect?)

private class Arrow(val from: Offset, val to: Offset, val changed: Boolean, val greyed: Boolean)

private class HeapLayout(
    val frames: List<FrameLayout>,
    val cards: List<CardLayout>,
    val arrows: List<Arrow>,
    val width: Float,
    val height: Float,
    val focus: Rect?,
)

private fun slotWidth(slot: HeapSlot, plain: GlyphCache, bold: GlyphCache, u: HeapUnits): Float {
    var w = 0f
    if (slot.label.isNotEmpty()) w += bold[slot.label].size.width + u.pad
    if (slot.text.isNotEmpty()) w += plain[slot.text].size.width
    if (slot.target != null || slot.isNull) w += u.dotSpace
    return w
}

private fun heapLayout(state: HeapGraphState, density: Float, plain: GlyphCache, bold: GlyphCache, small: GlyphCache): HeapLayout {
    val u = HeapUnits(density)
    // Left column: one box per frame.
    var frameWidth = u.minWidth
    for (f in state.frames) {
        frameWidth = maxOf(frameWidth, bold[f.title].size.width + 2 * u.pad, (f.slots.maxOfOrNull { slotWidth(it, plain, bold, u) } ?: 0f) + 2 * u.pad)
    }
    var y = u.edge
    val frames = ArrayList<FrameLayout>()
    for (f in state.frames) {
        val height = u.titleH + f.slots.size * u.rowH
        val rect = Rect(u.edge, y, u.edge + frameWidth, y + height)
        val rows = f.slots.indices.map { i -> Rect(rect.left, rect.top + u.titleH + i * u.rowH, rect.right, rect.top + u.titleH + (i + 1) * u.rowH) }
        frames.add(FrameLayout(f, rect, rows))
        y += height + u.boxGap
    }
    val frameBottom = y

    // Right column: one card per object, in HeapId order.
    val cardLeft = u.edge + frameWidth + u.columnGap
    var cardWidth = u.minWidth
    for (c in state.cards) {
        val header = bold[c.type].size.width + (c.tag?.let { small[it].size.width + u.pad } ?: 0f)
        cardWidth = maxOf(cardWidth, header + 2 * u.pad, (c.slots.maxOfOrNull { slotWidth(it, plain, bold, u) } ?: 0f) + 2 * u.pad)
    }
    var cy = u.edge
    val cards = ArrayList<CardLayout>()
    for (c in state.cards) {
        val extra = if (c.more > 0) 1 else 0
        val height = u.titleH + (c.slots.size + extra) * u.rowH
        val rect = Rect(cardLeft, cy, cardLeft + cardWidth, cy + height)
        val title = Rect(rect.left, rect.top, rect.right, rect.top + u.titleH)
        val rows = c.slots.indices.map { i -> Rect(rect.left, title.bottom + i * u.rowH, rect.right, title.bottom + (i + 1) * u.rowH) }
        val moreRect = if (extra == 1) Rect(rect.left, title.bottom + c.slots.size * u.rowH, rect.right, rect.bottom) else null
        cards.add(CardLayout(c, rect, title, rows, moreRect))
        cy += height + u.boxGap
    }
    val byId = cards.associateBy { it.card.id }

    // One arrow from the dot of each reference to the left edge of its card.
    val arrows = ArrayList<Arrow>()
    fun dot(row: Rect) = Offset(row.right - u.dotSpace / 2f, row.center.y)
    for (f in frames) {
        for ((i, s) in f.frame.slots.withIndex()) {
            val target = s.target?.let { byId[it] } ?: continue
            arrows.add(Arrow(dot(f.rows[i]), Offset(target.rect.left, target.title.center.y), s.changed, target.card.greyed))
        }
    }
    for (c in cards) {
        for ((i, s) in c.card.slots.withIndex()) {
            val target = s.target?.let { byId[it] } ?: continue
            arrows.add(Arrow(dot(c.rows[i]), Offset(target.rect.left, target.title.center.y), s.changed, target.card.greyed || c.card.greyed))
        }
    }

    // The pan follows what the step is about: a changed slot, else the card that is new.
    var focus: Rect? = null
    for (f in frames) f.frame.slots.indexOfFirst { it.changed }.takeIf { it >= 0 }?.let { if (focus == null) focus = f.rows[it].inflate(u.edge) }
    for (c in cards) c.card.slots.indexOfFirst { it.changed }.takeIf { it >= 0 }?.let { if (focus == null) focus = c.rows[it].inflate(u.edge) }
    if (focus == null) cards.firstOrNull { it.card.fresh }?.let { focus = it.rect.inflate(u.edge) }

    val width = (cards.maxOfOrNull { it.rect.right } ?: (u.edge + frameWidth)) + u.edge
    return HeapLayout(frames, cards, arrows, width, maxOf(frameBottom, cy) + u.edge, focus)
}

private fun DrawScope.drawFrame(f: FrameLayout, p: HeapPalette, plain: GlyphCache, bold: GlyphCache, u: HeapUnits) {
    val alpha = if (f.frame.waiting) 0.7f else 1f
    val thin = 1.dp.toPx()
    drawRect(p.fill, f.rect.topLeft, f.rect.size)
    drawRect(p.border, f.rect.topLeft, f.rect.size, style = Stroke(thin))
    val title = bold[f.frame.title]
    text(title, p.ink.copy(alpha = alpha), f.rect.left + u.pad, f.rect.top + (u.titleH - title.size.height) / 2f)
    drawLine(p.border, Offset(f.rect.left, f.rect.top + u.titleH), Offset(f.rect.right, f.rect.top + u.titleH), thin)
    for ((i, s) in f.frame.slots.withIndex()) drawSlot(s, f.rows[i], p, plain, bold, u, alpha, 1f)
}

private fun DrawScope.drawCard(c: CardLayout, p: HeapPalette, plain: GlyphCache, bold: GlyphCache, small: GlyphCache, u: HeapUnits, pulse: Float) {
    val grey = if (c.card.greyed) GREY else 1f
    // A new card fades in during the move to its step.
    val alpha = grey * if (c.card.fresh) 1f - pulse else 1f
    val thin = 1.dp.toPx()
    drawRect(p.fill.copy(alpha = p.fill.alpha * alpha), c.rect.topLeft, c.rect.size)
    drawRect(p.border.copy(alpha = alpha), c.rect.topLeft, c.rect.size, style = Stroke(thin))
    val title = bold[c.card.type]
    text(title, p.ink.copy(alpha = alpha), c.rect.left + u.pad, c.title.top + (u.titleH - title.size.height) / 2f)
    c.card.tag?.let { tag ->
        val glyph = small[tag]
        text(glyph, p.faint.copy(alpha = alpha), c.rect.right - u.pad - glyph.size.width, c.title.top + (u.titleH - glyph.size.height) / 2f)
    }
    if (c.card.slots.isNotEmpty() || c.card.more > 0) {
        drawLine(p.border.copy(alpha = alpha), Offset(c.rect.left, c.title.bottom), Offset(c.rect.right, c.title.bottom), thin)
    }
    for ((i, s) in c.card.slots.withIndex()) drawSlot(s, c.rows[i], p, plain, bold, u, alpha, pulse)
    c.moreRect?.let { rect ->
        val glyph = small["+${c.card.more}"]
        text(glyph, p.faint.copy(alpha = alpha), rect.left + u.pad, rect.top + (rect.height - glyph.size.height) / 2f)
    }
}

private fun DrawScope.drawSlot(s: HeapSlot, row: Rect, p: HeapPalette, plain: GlyphCache, bold: GlyphCache, u: HeapUnits, alpha: Float, pulse: Float) {
    if (s.changed) {
        drawRect(p.fresh.copy(alpha = alpha), row.topLeft, Size(row.width, row.height))
        drawRect(p.flash.copy(alpha = pulse * 0.8f * alpha), row.topLeft, Size(row.width, row.height))
    }
    val ink = (if (s.changed) p.onFresh else p.ink).copy(alpha = alpha)
    var x = row.left + u.pad
    if (s.label.isNotEmpty()) {
        val label = bold[s.label]
        text(label, ink, x, row.top + (row.height - label.size.height) / 2f)
        x += label.size.width + u.pad
    }
    if (s.text.isNotEmpty()) {
        val value = plain[s.text]
        text(value, ink, x, row.top + (row.height - value.size.height) / 2f)
    }
    val dot = Offset(row.right - u.dotSpace / 2f, row.center.y)
    if (s.target != null) {
        drawCircle(p.arrow.copy(alpha = alpha), 3.5.dp.toPx(), dot)
    } else if (s.isNull) {
        // A small crossed circle: no object, no arrow.
        val r = 5.dp.toPx()
        val c = p.faint.copy(alpha = alpha)
        drawCircle(c, r, dot, style = Stroke(1.dp.toPx()))
        val k = r * 0.6f
        drawLine(c, Offset(dot.x - k, dot.y - k), Offset(dot.x + k, dot.y + k), 1.dp.toPx())
        drawLine(c, Offset(dot.x - k, dot.y + k), Offset(dot.x + k, dot.y - k), 1.dp.toPx())
    }
}

private fun DrawScope.drawArrow(a: Arrow, p: HeapPalette, u: HeapUnits) {
    val color = (if (a.changed) p.flash else p.arrow).copy(alpha = if (a.greyed) GREY else 0.9f)
    val reach = maxOf(40.dp.toPx(), kotlin.math.abs(a.to.x - a.from.x) / 2f)
    val path = Path().apply {
        moveTo(a.from.x, a.from.y)
        cubicTo(a.from.x + reach, a.from.y, a.to.x - reach, a.to.y, a.to.x - 6.dp.toPx(), a.to.y)
    }
    drawPath(path, color, style = Stroke(if (a.changed) 2.5.dp.toPx() else 1.5.dp.toPx()))
    // The head touches the card's edge.
    val head = Path().apply {
        moveTo(a.to.x, a.to.y)
        lineTo(a.to.x - 8.dp.toPx(), a.to.y - 4.dp.toPx())
        lineTo(a.to.x - 8.dp.toPx(), a.to.y + 4.dp.toPx())
        close()
    }
    drawPath(head, color, style = Fill)
}

private fun DrawScope.text(layout: TextLayoutResult, color: Color, x: Float, y: Float) {
    drawText(layout, color, Offset(x, y))
}
