package it.matteopinna.myroutines.feature.tasks.presentation.checklists

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import it.matteopinna.myroutines.core.checklist.ChecklistTree
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.tasks.presentation.common.CaptureField
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.checklist_add_in_section
import it.matteopinna.myroutines.feature.tasks.resources.checklist_add_under
import it.matteopinna.myroutines.feature.tasks.resources.checklist_cancel_target
import it.matteopinna.myroutines.feature.tasks.resources.checklist_new_section
import it.matteopinna.myroutines.feature.tasks.resources.checklist_new_section_title
import it.matteopinna.myroutines.feature.tasks.resources.checklist_rename_section
import it.matteopinna.myroutines.feature.tasks.resources.checklist_reset
import it.matteopinna.myroutines.feature.tasks.resources.checklist_reset_text
import it.matteopinna.myroutines.feature.tasks.resources.checklist_reset_title
import it.matteopinna.myroutines.feature.tasks.resources.editor_checklist_add
import org.jetbrains.compose.resources.stringResource

/** The entries with their levels and sections, reordered by dragging the handle or from the menu. */
@Composable
internal fun ChecklistEditor(
    entries: List<ChecklistEntry>,
    events: ChecklistEvents,
) {
    val tree = remember(entries) { ChecklistTree(entries.map { it.place }) }
    val byId = entries.associateBy { it.place.id }
    val drag = remember { ChecklistDrag(mutableStateMapOf()) }
    var parentId by remember { mutableStateOf<String?>(null) }
    var section by remember { mutableStateOf("") }
    var naming by remember { mutableStateOf<SectionName?>(null) }
    var resetting by remember { mutableStateOf(false) }
    val target = { under: String?, name: String ->
        parentId = under
        section = name
    }

    Column(Modifier.fillMaxWidth()) {
        var shown = ""
        tree.rows.forEach { row ->
            val entry = byId[row.place.id] ?: return@forEach
            if (row.place.section != shown) {
                shown = row.place.section
                val name = shown
                ChecklistSectionHeader(name, { target(null, name) }) { naming = SectionName(name) }
            }
            ChecklistEntryRow(
                entry = entry,
                depth = row.depth,
                tree = tree,
                events = events,
                drag = drag,
                onAddUnder = { target(entry.place.id, entry.place.section) },
                onMoveToSection = { naming = SectionName(entry.place.section, entry.place.id) },
                modifier =
                    Modifier.onGloballyPositioned {
                        drag.bounds[entry.place.id] = it.positionInParent().y to it.size.height
                    },
            )
        }
    }

    val parent = parentId?.let(byId::get)
    val placeholder =
        when {
            parent != null -> stringResource(Res.string.checklist_add_under, parent.title)
            section.isNotEmpty() -> stringResource(Res.string.checklist_add_in_section, section)
            else -> stringResource(Res.string.editor_checklist_add)
        }
    CaptureField(
        placeholder = placeholder,
        actionLabel = stringResource(Res.string.editor_checklist_add),
        onSubmit = { events.onAdd(it, parent?.place?.id, parent?.place?.section ?: section) },
        modifier = Modifier.fillMaxWidth(),
    )
    ChecklistButtons(
        hasTarget = parent != null || section.isNotEmpty(),
        hasTicks = entries.any { it.done },
        onClearTarget = { target(null, "") },
        onNewSection = { naming = SectionName("", isNew = true) },
        onReset = { resetting = true },
    )

    naming?.let { pending ->
        SectionNameDialog(pending, tree, onDismiss = { naming = null }) { name ->
            naming = null
            when {
                pending.isNew -> target(null, name)
                pending.entryId != null -> tree.moveToSection(pending.entryId, name)?.let(events.onArrange)
                else -> events.onArrange(tree.renameSection(pending.current, name))
            }
        }
    }
    if (resetting) {
        ChecklistConfirmDialog(
            title = stringResource(Res.string.checklist_reset_title),
            text = stringResource(Res.string.checklist_reset_text),
            onDismiss = { resetting = false },
        ) {
            resetting = false
            events.onReset()
        }
    }
}

/** The section being named: a new one, the one for [entryId], or the rename of [current]. */
private data class SectionName(
    val current: String,
    val entryId: String? = null,
    val isNew: Boolean = false,
)

@Composable
private fun SectionNameDialog(
    pending: SectionName,
    tree: ChecklistTree,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val renaming = pending.entryId == null && !pending.isNew
    ChecklistNameDialog(
        title =
            stringResource(
                if (renaming) Res.string.checklist_rename_section else Res.string.checklist_new_section_title,
            ),
        initial = if (renaming) pending.current else "",
        suggestions = if (pending.entryId != null) tree.sections.filter { it != pending.current } else emptyList(),
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}

@Composable
private fun ChecklistSectionHeader(
    name: String,
    onAddHere: () -> Unit,
    onRename: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            name,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        if (name.isNotEmpty()) {
            TextButton(onClick = onAddHere) { Text(stringResource(Res.string.editor_checklist_add)) }
            TextButton(onClick = onRename) { Text(stringResource(Res.string.checklist_rename_section)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChecklistButtons(
    hasTarget: Boolean,
    hasTicks: Boolean,
    onClearTarget: () -> Unit,
    onNewSection: () -> Unit,
    onReset: () -> Unit,
) {
    FlowRow(Modifier.fillMaxWidth()) {
        TextButton(onClick = onNewSection) { Text(stringResource(Res.string.checklist_new_section)) }
        if (hasTarget) {
            TextButton(onClick = onClearTarget) { Text(stringResource(Res.string.checklist_cancel_target)) }
        }
        if (hasTicks) {
            TextButton(onClick = onReset) { Text(stringResource(Res.string.checklist_reset)) }
        }
    }
}
