package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.ItemCalendarPicker
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.details
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_google_calendar
import it.matteopinna.myroutines.feature.tasks.resources.editor_google_calendar_auto
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import it.matteopinna.myroutines.notifications.presentation.LiveRemindersField
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** The task as it is. Its fields change only through "Modifica"; what is done with it happens here. */
@Composable
internal fun TaskPage(
    viewModel: TaskEditorViewModel,
    task: Task,
    onClose: () -> Unit,
    onOpenSubtask: (String) -> Unit,
    onStartTimer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val checklist by viewModel.checklist.collectAsStateWithLifecycle()
    val subtasks by viewModel.subtasks.collectAsStateWithLifecycle()
    val rule by viewModel.rule.collectAsStateWithLifecycle()
    val links by viewModel.links.collectAsStateWithLifecycle()
    val tree by viewModel.tree.collectAsStateWithLifecycle()
    val customFields by viewModel.customFields.collectAsStateWithLifecycle()
    val candidates by viewModel.prerequisiteCandidates.collectAsStateWithLifecycle()
    val stateHistory by viewModel.stateHistory.collectAsStateWithLifecycle()
    val current = task.details()
    val spacing = AppTheme.spacing

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.pageHorizontal, vertical = spacing.pageTop)
                .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        TaskEditorHeader(viewModel, task, task.title, subtasks.isEmpty(), onClose, onStartTimer)
        Text(task.title, style = MaterialTheme.typography.titleLarge)
        EditorCard { StateSelector(task.state, viewModel::setState) }
        TaskSummary(viewModel, task)
        DoneAtRow(viewModel, task)
        if (task.plannedMinute != null && task.originEvent == null) {
            ItemCalendarPicker(
                viewModel.taskId,
                koinInject(),
                stringResource(Res.string.editor_google_calendar),
                stringResource(Res.string.editor_google_calendar_auto),
            )
        }
        EditorCard {
            LiveRemindersField(
                target = ReminderTarget(ReminderTargetType.TASK, viewModel.taskId),
                anchors =
                    listOfNotNull(
                        ReminderAnchor.DUE.takeIf { task.dueDate != null },
                        ReminderAnchor.PLANNED.takeIf { task.plannedDate != null },
                    ),
                // Task dates are days: reminders are "the day before at 9:00", never "10 minutes before".
                timed = { false },
            )
        }
        TaskRepeatBlock(viewModel, rule, task, current)
        val used =
            setOfNotNull(
                PageSection.CHECKLIST.takeIf { checklist.isNotEmpty() },
                PageSection.PREREQUISITES.takeIf {
                    links.prerequisites.isNotEmpty() || links.dependents.isNotEmpty() || tree != null
                },
                PageSection.SUBTASKS.takeIf { subtasks.isNotEmpty() },
            )
        OnDemandSections(viewModel.taskId, used) { section ->
            when (section) {
                PageSection.CHECKLIST -> {
                    TaskChecklistBlock(viewModel, checklist)
                }

                PageSection.PREREQUISITES -> {
                    TaskDependenciesBlock(viewModel, links, candidates, tree, customFields, onOpenSubtask)
                }

                PageSection.SUBTASKS -> {
                    SubtasksSection(
                        subtasks = subtasks,
                        today = viewModel.today,
                        onAdd = viewModel::addSubtask,
                        onToggle = viewModel::toggleSubtask,
                        onOpen = { onOpenSubtask(it.id) },
                    )
                }
            }
        }
        StateHistorySection(history = stateHistory)
    }
}
