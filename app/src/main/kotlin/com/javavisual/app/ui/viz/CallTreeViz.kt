package com.javavisual.app.ui.viz

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.app.ui.theme.CodeTextStyle
import com.javavisual.app.ui.theme.LocalCodeColors
import com.javavisual.trace.Event
import com.javavisual.trace.Trace
import com.javavisual.trace.show
import com.javavisual.trace.viz.VizSpec

// ---- Index ----

/** One call of the run. Calls are numbered in the order they were made, which is the order of a walk down the tree. */
internal class CallNode(
    /** Position in call order. */
    val number: Int,
    /** The frame the call made. */
    val frameId: Int,
    /** The call that made this one, or -1 for a call from outside the tree (from `main`). */
    val parent: Int,
    /** 0 for a call from outside the tree. */
    val depth: Int,
    /** `fib(3)`: the name and the arguments. */
    val label: String,
    val calledAt: Int,
) {
    /** The step of its `Return`, or null when it never returned. */
    var returnedAt: Int? = null

    /** What it gave back, as text. Null for `void`, and for a call that never returned. */
    var result: String? = null

    /** The step the call stopped being on the stack: its `Return`, or the `Unwind` that took it off. */
    var endedAt: Int? = null

    /** The number of the last call in this call's subtree. Equal to [number] for a call that calls nothing. */
    var lastInSubtree: Int = number

    /** Same tint as every call with this label, or -1 when no other call has it. */
    var tint: Int = -1
}

/** One line of the tree as shown. */
internal data class CallRow(
    val node: Int,
    val label: String,
    val depth: Int,
    /** The text after the arrow, when the call has finished and gave something back. */
    val result: String?,
    val finished: Boolean,
    /** The call is on the path from the first call to the one now executing. */
    val onPath: Boolean,
    /** The call is the one now executing. */
    val active: Boolean,
    /** -1 for no tint. */
    val tint: Int,
    val hasChildren: Boolean,
    /** Its subtree is folded away. */
    val collapsed: Boolean,
    /** How many calls the fold hides. */
    val hidden: Int,
)

/** The tree at one step. */
internal data class CallTreeState(
    /** The lines in order, a subtree's lines right below its root. */
    val rows: List<CallRow>,
    /** The calls made up to this step. */
    val callsSoFar: Int,
    /** The position in [rows] of the call now executing, or -1 when the step is outside the tree. */
    val activeRow: Int,
)

/**
 * Every call of the run, linked as the program made them. Built once per trace. A state at a
 * step is made from the calls made by then, which are the first ones in call order: nothing is
 * remembered from one step to the next.
 *
 * With [function], only calls of that name are nodes; a call made from inside one of them hangs
 * from the nearest node above it.
 */
internal class CallTreeIndex(trace: Trace, function: String?) {
    val nodes: List<CallNode>
    private val calledAt: IntArray

    /** The call a frame belongs to: its own for a frame that is a node, else the nearest node above it. -1 for none. */
    private val ownerOfFrame = HashMap<Int, Int>()
    private val steps = trace.steps

    init {
        val made = ArrayList<CallNode>()
        val nodeOfFrame = HashMap<Int, CallNode>()
        for (step in steps) {
            when (val event = step.event) {
                is Event.Call -> {
                    val parentFrame = step.frames.firstOrNull { it.id == event.frameId }?.parentId
                    val above = if (parentFrame == null) -1 else ownerOfFrame[parentFrame] ?: -1
                    if (function == null || event.name == function) {
                        val node = CallNode(
                            number = made.size,
                            frameId = event.frameId,
                            parent = above,
                            depth = if (above < 0) 0 else made[above].depth + 1,
                            label = event.name + event.args.joinToString(", ", "(", ")") { it.show(step.heap) },
                            calledAt = step.index,
                        )
                        made.add(node)
                        nodeOfFrame[event.frameId] = node
                        ownerOfFrame[event.frameId] = node.number
                    } else {
                        ownerOfFrame[event.frameId] = above
                    }
                }
                is Event.Return -> nodeOfFrame[event.frameId]?.let {
                    it.returnedAt = step.index
                    it.endedAt = step.index
                    it.result = event.value?.show(step.heap)
                }
                is Event.Unwind -> nodeOfFrame[event.frameId]?.let { it.endedAt = step.index }
                else -> {}
            }
        }
        // A subtree is a run of calls in call order: it ends where the next call that is not inside it starts.
        for (node in made.asReversed()) {
            if (node.parent >= 0 && made[node.parent].lastInSubtree < node.lastInSubtree) made[node.parent].lastInSubtree = node.lastInSubtree
        }
        // Calls with the same label share a tint, numbered in the order the repeated labels first appear.
        val count = HashMap<String, Int>()
        for (node in made) count[node.label] = (count[node.label] ?: 0) + 1
        val tints = HashMap<String, Int>()
        for (node in made) {
            if ((count[node.label] ?: 0) < 2) continue
            node.tint = tints.getOrPut(node.label) { tints.size % TINTS }
        }
        nodes = made
        calledAt = IntArray(made.size) { made[it].calledAt }
    }

    /**
     * The tree at [stepIndex]. [toggled] holds the calls the learner has tapped: a tap turns the
     * fold of a call over, whether the fold was made by the learner's earlier tap or by the rule
     * below.
     *
     * The rule: while a call is executing, a finished call that is not on the path to it and sits
     * more than two levels below the path is folded. Below the path means below the deepest call
     * of the path that it hangs from; a call that hangs from no call of the path counts from the
     * top of the tree. While no call is executing (before the first call, after the last one) nothing
     * is folded by the rule.
     */
    fun at(stepIndex: Int, toggled: Set<Int> = emptySet()): CallTreeState {
        val step = steps[stepIndex]
        // The calls made by now are the first `made` ones.
        val made = lastAtOrBefore(calledAt, stepIndex) + 1
        val executing = step.frames.lastOrNull()?.let { ownerOfFrame[it.id] } ?: -1
        val path = BooleanArray(made)
        var walk = if (executing in 0 until made) executing else -1
        while (walk >= 0) {
            path[walk] = true
            walk = nodes[walk].parent
        }
        // The depth of the path call each call hangs from; -1 for none. A call comes after its parent, so one pass is enough.
        val attach = IntArray(made)
        val children = BooleanArray(made)
        for (i in 0 until made) {
            val parent = nodes[i].parent
            if (parent >= 0) children[parent] = true
            attach[i] = when {
                path[i] -> nodes[i].depth
                parent >= 0 -> attach[parent]
                else -> -1
            }
        }
        val anyExecuting = executing >= 0
        val rows = ArrayList<CallRow>()
        var activeRow = -1
        var i = 0
        while (i < made) {
            val node = nodes[i]
            val finished = node.endedAt?.let { it <= stepIndex } == true
            val byRule = anyExecuting && finished && !path[i] && children[i] && node.depth - attach[i] > FOLD_BELOW
            val collapsed = children[i] && (byRule != (i in toggled))
            val last = minOf(node.lastInSubtree, made - 1)
            if (i == executing) activeRow = rows.size
            rows.add(
                CallRow(
                    node = i,
                    label = node.label,
                    depth = node.depth,
                    result = if (node.returnedAt?.let { it <= stepIndex } == true) node.result else null,
                    finished = finished,
                    onPath = path[i],
                    active = i == executing,
                    tint = node.tint,
                    hasChildren = children[i],
                    collapsed = collapsed,
                    hidden = if (collapsed) last - i else 0,
                ),
            )
            i = if (collapsed) last + 1 else i + 1
        }
        return CallTreeState(rows, made, activeRow)
    }

    companion object {
        /** Tints to tell repeated labels apart; with more repeated labels than this, tints are used again. */
        const val TINTS = 4

        /** A finished call more than this many levels below the path is folded. */
        const val FOLD_BELOW = 2
    }
}

internal fun buildCallTree(trace: Trace, spec: VizSpec.CallTree): CallTreeIndex = CallTreeIndex(trace, spec.function)

// ---- View ----

private val INDENT = 14.dp

/** The room a call's label (`fib(3) → 2`) needs to the right of its indent. */
private val LABEL_ROOM = 240.dp

/** Where the executing call is put from the left edge when the tree is scrolled sideways to it. */
private val SIDE_MARGIN = 40.dp

/**
 * The calls as a tree (VISUALIZERS section 9): one line per call, `fib(3)`, below the call that
 * made it. The path to the executing call is marked. A finished call shows what it gave back
 * (`fib(3) → 2`) and is dimmed. Calls with the same label share a tint, so repeated work stands
 * out. Tapping a call folds or unfolds its calls. A counter says how many calls have been made.
 */
@Composable
fun CallTreeViz(trace: Trace, stepIndex: Int, spec: VizSpec.CallTree, modifier: Modifier = Modifier) {
    val index = remember(trace, spec) { buildCallTree(trace, spec) }
    var toggled by remember(trace, spec) { mutableStateOf(emptySet<Int>()) }
    val state = index.at(stepIndex, toggled)
    val listState = rememberLazyListState()
    val sideways = rememberScrollState()
    val density = LocalDensity.current
    var viewport by remember { mutableStateOf(0.dp) }
    // Keep the executing call in view as the run goes on: down the list, and sideways in a deep tree,
    // where a call 180 levels down is thousands of pixels to the right of the first one.
    LaunchedEffect(stepIndex, state.activeRow) {
        val at = state.activeRow
        if (at < 0) return@LaunchedEffect
        val shown = listState.layoutInfo.visibleItemsInfo
        if (shown.isEmpty() || at < shown.first().index || at > shown.last().index) listState.scrollToItem((at - 2).coerceAtLeast(0))
        val depth = state.rows.getOrNull(at)?.depth ?: return@LaunchedEffect
        val (from, width, room, margin) = with(density) {
            listOf((INDENT * depth).roundToPx(), viewport.roundToPx(), LABEL_ROOM.roundToPx(), SIDE_MARGIN.roundToPx())
        }
        // The width of the list is fixed by the deepest call, but it is only known after a layout.
        withFrameNanos { }
        val left = sideways.value
        if (from < left || from + room > left + width) sideways.scrollTo((from - margin).coerceAtLeast(0))
    }
    Column(modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(
            stringResource(R.string.viz_calls_so_far, state.callsSoFar),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        if (state.rows.isEmpty()) {
            Text(
                stringResource(R.string.viz_calls_none),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        // A deep tree is wider than the screen: it scrolls sideways. The list is as wide as the deepest call
        // needs, so that the sideways scroll has its whole range from the first layout on.
        val widest = INDENT * (state.rows.maxOfOrNull { it.depth } ?: 0) + LABEL_ROOM + SIDE_MARGIN
        Box(
            Modifier
                .fillMaxSize()
                .onSizeChanged { viewport = with(density) { it.width.toDp() } }
                .horizontalScroll(sideways),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.width(widest).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                itemsIndexed(state.rows, key = { _, row -> row.node }) { _, row ->
                    CallLine(row) {
                        if (row.hasChildren) toggled = if (row.node in toggled) toggled - row.node else toggled + row.node
                    }
                }
            }
        }
    }
}

@Composable
private fun tintColor(tint: Int): Color {
    val colors = MaterialTheme.colorScheme
    return when (tint) {
        0 -> colors.primaryContainer
        1 -> colors.tertiaryContainer
        2 -> colors.secondaryContainer
        3 -> LocalCodeColors.current.readValue
        else -> colors.surfaceVariant
    }
}

@Composable
private fun tintInk(tint: Int): Color {
    val colors = MaterialTheme.colorScheme
    return when (tint) {
        0 -> colors.onPrimaryContainer
        1 -> colors.onTertiaryContainer
        2 -> colors.onSecondaryContainer
        3 -> LocalCodeColors.current.onReadValue
        else -> colors.onSurfaceVariant
    }
}

@Composable
private fun CallLine(row: CallRow, onTap: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)
    Row(Modifier.alpha(if (row.finished && !row.onPath) 0.62f else 1f)) {
        Box(Modifier.width(INDENT * row.depth))
        Surface(
            color = tintColor(row.tint),
            contentColor = tintInk(row.tint),
            shape = shape,
            modifier = Modifier
                .border(
                    width = if (row.active) 3.dp else if (row.onPath) 2.dp else 0.dp,
                    color = if (row.onPath) colors.primary else Color.Transparent,
                    shape = shape,
                )
                .clickable(enabled = row.hasChildren, onClick = onTap),
        ) {
            Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                if (row.hasChildren) {
                    Text(if (row.collapsed) "▸ " else "▾ ", style = CodeTextStyle)
                }
                Text(
                    row.label,
                    style = CodeTextStyle,
                    fontWeight = if (row.onPath) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                )
                row.result?.let { Text(" → $it", style = CodeTextStyle, fontWeight = FontWeight.Bold, maxLines = 1) }
                if (row.collapsed) Text("  +${row.hidden}", style = CodeTextStyle, maxLines = 1)
            }
        }
    }
}
