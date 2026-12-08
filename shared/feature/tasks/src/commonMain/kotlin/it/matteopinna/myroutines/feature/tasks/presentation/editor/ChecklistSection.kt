package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.core.checklist.ChecklistPlace
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.ChecklistItem
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.presentation.checklists.ChecklistEditor
import it.matteopinna.myroutines.feature.tasks.presentation.checklists.ChecklistEntry
import it.matteopinna.myroutines.feature.tasks.presentation.checklists.ChecklistEvents
import it.matteopinna.myroutines.feature.tasks.presentation.common.CaptureField
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskRow
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_checklist
import it.matteopinna.myroutines.feature.tasks.resources.editor_subtask_add
import it.matteopinna.myroutines.feature.tasks.resources.editor_subtasks
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ChecklistSection(
    items: List<ChecklistItem>,
    events: ChecklistEvents,
) {
    SectionHeader(stringResource(Res.string.editor_checklist))
    EditorCard {
        ChecklistEditor(
            entries = items.map { ChecklistEntry(ChecklistPlace(it.id, it.parentId, it.section), it.title, it.done) },
            events = events,
        )
    }
}

@Composable
internal fun SubtasksSection(
    subtasks: List<Task>,
    today: LocalDate,
    onAdd: (String) -> Unit,
    onToggle: (Task) -> Unit,
    onOpen: (Task) -> Unit,
) {
    SectionHeader(stringResource(Res.string.editor_subtasks))
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap)) {
        subtasks.forEach { subtask ->
            TaskRow(task = subtask, today = today, onToggle = { onToggle(subtask) }, onOpen = { onOpen(subtask) })
        }
        CaptureField(
            placeholder = stringResource(Res.string.editor_subtask_add),
            actionLabel = stringResource(Res.string.editor_subtask_add),
            onSubmit = onAdd,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun LabeledRow(label: String, content: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        content()
    }
}
