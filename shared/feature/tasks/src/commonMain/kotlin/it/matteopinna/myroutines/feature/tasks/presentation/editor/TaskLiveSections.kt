package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.ItemCalendarPicker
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

/**
 * What is added to, changed or removed from a task besides its fields: calendar, reminders, repeat, checklist,
 * prerequisites and subtasks. It belongs to "Modifica": the page of the task only shows them.
 */
@Composable
internal fun TaskLiveSections(viewModel: TaskEditorViewModel, task: Task) {
    val checklist by viewModel.checklist.collectAsStateWithLifecycle()
    val subtasks by viewModel.subtasks.collectAsStateWithLifecycle()
    val rule by viewModel.rule.collectAsStateWithLifecycle()
    val links by viewModel.links.collectAsStateWithLifecycle()
    val tree by viewModel.tree.collectAsStateWithLifecycle()
    val customFields by viewModel.customFields.collectAsStateWithLifecycle()
    val candidates by viewModel.prerequisiteCandidates.collectAsStateWithLifecycle()
    val current = task.details()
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
                TaskDependenciesBlock(viewModel, links, candidates, tree, customFields) {}
            }

            PageSection.SUBTASKS -> {
                SubtasksSection(
                    subtasks = subtasks,
                    today = viewModel.today,
                    onAdd = viewModel::addSubtask,
                    onToggle = viewModel::toggleSubtask,
                    onOpen = {},
                )
            }
        }
    }
}
