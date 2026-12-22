package com.javavisual.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.app.ui.theme.CodeTextStyle
import com.javavisual.app.ui.theme.LocalCodeColors
import com.javavisual.app.ui.viz.scopeLabel
import com.javavisual.trace.Event
import com.javavisual.trace.Frame
import com.javavisual.trace.HeapId
import com.javavisual.trace.HeapObject
import com.javavisual.trace.Loc
import com.javavisual.trace.Scope
import com.javavisual.trace.ScopeKind
import com.javavisual.trace.Trace
import com.javavisual.trace.Value
import com.javavisual.trace.Variable
import com.javavisual.trace.show

/**
 * The variables of the executing frame, grouped by scope as nested boxes: a block's variables
 * sit inside the box of the block around it, and the box goes when the block ends.
 * Drawn only from `(trace, stepIndex)`.
 */
@Composable
fun VariablesPanel(trace: Trace, stepIndex: Int, modifier: Modifier = Modifier) {
    val step = trace.steps[stepIndex]
    val written = writtenBy(step.event)
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // After a script's last line the call stack is empty until the event loop starts a task (TypeScript).
        val executing = step.frames.lastOrNull()
        if (executing == null) {
            Card(stringResource(R.string.player_stack_empty)) {
                Text(stringResource(R.string.player_stack_empty_note), style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            Card(executing.name) { FrameScopes(executing, step.heap, written) }
        }

        if (step.statics.any { it.variables.isNotEmpty() }) {
            Card(stringResource(R.string.player_static)) {
                for (scope in step.statics) {
                    for (variable in scope.variables) {
                        val changed = written is Loc.Static && written.owner == scope.owner && written.name == variable.name
                        VariableRow(variable, step.heap, changed)
                    }
                }
            }
        }

        // The frames that are waiting for the executing one, nearest caller first. Tap to open.
        for (caller in step.frames.dropLast(1).asReversed()) {
            var open by rememberSaveable(caller.id) { mutableStateOf(false) }
            Card(caller.name, onClick = { open = !open }) {
                if (open) FrameScopes(caller, step.heap, written)
            }
        }
    }
}

@Composable
private fun Card(title: String, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun FrameScopes(frame: Frame, heap: Map<HeapId, HeapObject>, written: Loc?) {
    val scopes = shownScopes(frame)
    if (scopes.isEmpty()) {
        Text(stringResource(R.string.player_no_variables), style = MaterialTheme.typography.bodyMedium)
    } else {
        ScopeBox(frame.id, scopes, 0, heap, written)
    }
}

/** One scope's variables, with the next scope inward drawn inside it. */
@Composable
private fun ScopeBox(frameId: Int, scopes: List<Scope>, index: Int, heap: Map<HeapId, HeapObject>, written: Loc?) {
    val scope = scopes[index]
    val label = scopeLabel(scope.kind)
    Column(
        Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        label?.let { Text(stringResource(it), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        for (variable in scope.variables) {
            val changed = written is Loc.Local && written.frameId == frameId && written.scopeId == scope.id && written.name == variable.name
            VariableRow(variable, heap, changed)
        }
        if (label == null && index + 1 < scopes.size) ScopeBox(frameId, scopes, index + 1, heap, written)
    }
    // The box of captured variables holds only those: what comes after it stands beside it.
    if (label != null && index + 1 < scopes.size) ScopeBox(frameId, scopes, index + 1, heap, written)
}

/** `type name = value`. The value the current step wrote is drawn in the "changed" color. */
@Composable
private fun VariableRow(variable: Variable, heap: Map<HeapId, HeapObject>, changed: Boolean) {
    val colors = MaterialTheme.colorScheme
    Row {
        Text("${variable.typeName} ${variable.name} = ", style = CodeTextStyle)
        Text(
            valueText(variable.value, heap),
            style = CodeTextStyle,
            fontWeight = if (changed) FontWeight.Bold else FontWeight.Normal,
            color = if (changed) LocalCodeColors.current.onChangedValue else colors.onSurfaceVariant,
            modifier = Modifier
                .background(if (changed) LocalCodeColors.current.changedValue else colors.surfaceVariant, MaterialTheme.shapes.extraSmall)
                .padding(horizontal = 4.dp),
        )
    }
}

/** The scopes that get a box: those that hold a variable, outermost first. */
internal fun shownScopes(frame: Frame): List<Scope> = frame.scopes.filter { it.variables.isNotEmpty() }

/** A value as the panel writes it. A reference shows an arrow and what it points at. */
internal fun valueText(value: Value, heap: Map<HeapId, HeapObject>): String =
    if (value is Value.Ref) "→ " + value.show(heap) else value.show(heap)

/** The variable the step wrote, if it wrote one. */
internal fun writtenBy(event: Event): Loc? = when (event) {
    is Event.Declare -> event.loc
    is Event.Assign -> event.loc
    else -> null
}
