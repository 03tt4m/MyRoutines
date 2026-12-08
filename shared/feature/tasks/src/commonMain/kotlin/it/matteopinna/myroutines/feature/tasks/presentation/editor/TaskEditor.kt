package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.ItemCalendarPicker
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.presentation.fields.CustomFieldsCard
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.BypassDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.ParentCompletionDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.StateReasonDialog
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_google_calendar
import it.matteopinna.myroutines.feature.tasks.resources.editor_google_calendar_auto
import it.matteopinna.myroutines.feature.tasks.resources.editor_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Full task editor. Every change is saved as it happens; there is no "Salva" button. */
@Composable
fun TaskEditor(
    taskId: String,
    onClose: () -> Unit,
    onOpenSubtask: (String) -> Unit,
    modifier: Modifier = Modifier,
    onStartTimer: (String) -> Unit = {},
) {
    val viewModel = koinViewModel<TaskEditorViewModel>(key = "task-editor-$taskId") { parametersOf(taskId) }
    val task by viewModel.task.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val places by viewModel.places.collectAsStateWithLifecycle()
    val checklist by viewModel.checklist.collectAsStateWithLifecycle()
    val subtasks by viewModel.subtasks.collectAsStateWithLifecycle()
    val rule by viewModel.rule.collectAsStateWithLifecycle()
    val links by viewModel.links.collectAsStateWithLifecycle()
    val tree by viewModel.tree.collectAsStateWithLifecycle()
    val customFields by viewModel.customFields.collectAsStateWithLifecycle()
    val candidates by viewModel.prerequisiteCandidates.collectAsStateWithLifecycle()
    val stateHistory by viewModel.stateHistory.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    BypassDialog(viewModel.actions)
    ParentCompletionDialog(viewModel.actions)
    StateReasonDialog(viewModel.actions)
    DisposableEffect(viewModel) { onDispose { viewModel.flush() } }

    val current = draft ?: return
    val loadedTask = task ?: return
    val spacing = AppTheme.spacing
    val update: (TaskDetails) -> Unit = { viewModel.update(it) }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.pageHorizontal, vertical = spacing.pageTop)
                .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        TaskEditorHeader(viewModel, loadedTask, current.title, subtasks.isEmpty(), onClose, onStartTimer)
        OutlinedTextField(
            value = current.title,
            onValueChange = { viewModel.update(current.copy(title = it), debounce = true) },
            label = { Text(stringResource(Res.string.editor_title)) },
            textStyle = MaterialTheme.typography.titleLarge,
            modifier = Modifier.fillMaxWidth(),
        )

        StateAndPriorityCard(loadedTask.state, current, viewModel::setState, update)
        WorkFitCard(current, update)
        PlaceCard(places, current, update)
        SchedulingCard(viewModel, loadedTask, current, update)
        if (current.plannedMinute != null && loadedTask.originEvent == null) {
            ItemCalendarPicker(
                taskId,
                koinInject(),
                stringResource(Res.string.editor_google_calendar),
                stringResource(Res.string.editor_google_calendar_auto),
            )
        }
        AdvancedSection(taskId, current, viewModel.today, update)

        TaskRepeatBlock(viewModel, rule, loadedTask, current)

        TaskChecklistBlock(viewModel, checklist)

        TaskDependenciesBlock(viewModel, links, candidates, tree, customFields, onOpenSubtask)

        OrganisationCard(viewModel, loadedTask, current, update)

        val fields by viewModel.customValues.state.collectAsStateWithLifecycle()
        CustomFieldsCard(fields, viewModel.today, viewModel.customValues::set)

        SubtasksSection(
            subtasks = subtasks,
            today = viewModel.today,
            onAdd = viewModel::addSubtask,
            onToggle = viewModel::toggleSubtask,
            onOpen = { onOpenSubtask(it.id) },
        )

        NotesSection(current.notes) { viewModel.update(current.copy(notes = it), debounce = true) }

        StateHistorySection(history = stateHistory)
    }
}
