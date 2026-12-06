package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.due_original
import it.matteopinna.myroutines.feature.tasks.resources.editor_asap
import it.matteopinna.myroutines.feature.tasks.resources.editor_asap_hint
import it.matteopinna.myroutines.feature.tasks.resources.editor_due
import it.matteopinna.myroutines.feature.tasks.resources.editor_hard_deadline
import it.matteopinna.myroutines.feature.tasks.resources.editor_milestone
import it.matteopinna.myroutines.feature.tasks.resources.editor_no_milestone
import it.matteopinna.myroutines.feature.tasks.resources.editor_notes
import it.matteopinna.myroutines.feature.tasks.resources.editor_planned
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import it.matteopinna.myroutines.notifications.presentation.LiveRemindersField
import org.jetbrains.compose.resources.stringResource

/** How far the task is and how much it matters. */
@Composable
internal fun StateAndPriorityCard(
    state: TaskState,
    current: TaskDetails,
    onState: (TaskState) -> Unit,
    update: (TaskDetails) -> Unit,
) {
    EditorCard {
        StateSelector(state, onSelected = onState)
        PrioritySelector(current.priority, onSelected = { update(current.copy(priority = it)) })
        TierSelector(current.tier, onSelected = { update(current.copy(tier = it)) })
        SwitchRow(
            title = stringResource(Res.string.editor_asap),
            hint = stringResource(Res.string.editor_asap_hint),
            checked = current.asap,
            onCheckedChange = { update(current.copy(asap = it)) },
        )
    }
}

/** Context and energy the task asks for. */
@Composable
internal fun WorkFitCard(
    current: TaskDetails,
    update: (TaskDetails) -> Unit,
) {
    EditorCard {
        WorkFitSelectors(
            context = current.context,
            energy = current.energy,
            onContext = { update(current.copy(context = it)) },
            onEnergy = { update(current.copy(energy = it)) },
        )
    }
}

/** Where the task happens and where the user goes next. */
@Composable
internal fun PlaceCard(
    places: List<Place>,
    current: TaskDetails,
    update: (TaskDetails) -> Unit,
) {
    EditorCard {
        PlaceSelector(
            places = places,
            placeId = current.placeId,
            nextPlaceId = current.nextPlaceId,
            onPlaceChanged = { update(current.copy(placeId = it)) },
            onNextPlaceChanged = { update(current.copy(nextPlaceId = it)) },
        )
    }
}

/** Dates, estimate and reminders. */
@Composable
internal fun SchedulingCard(
    viewModel: TaskEditorViewModel,
    task: Task,
    current: TaskDetails,
    update: (TaskDetails) -> Unit,
) {
    EditorCard {
        DateRow(
            label = stringResource(Res.string.editor_due),
            date = current.dueDate,
            today = viewModel.today,
            onDateChange = {
                update(
                    current.copy(dueDate = it, hardDeadline = it != null && current.hardDeadline),
                )
            },
        )
        val original = task.originalDueDate
        if (original != null && original != current.dueDate) {
            Text(
                stringResource(Res.string.due_original, shortDateLabel(original, viewModel.today)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (current.startsAfterDue) StartAfterDueText()
        if (current.dueDate != null) {
            SwitchRow(
                title = stringResource(Res.string.editor_hard_deadline),
                hint = null,
                checked = current.hardDeadline,
                onCheckedChange = { update(current.copy(hardDeadline = it)) },
            )
        }
        DateRow(
            label = stringResource(Res.string.editor_planned),
            date = current.plannedDate,
            today = viewModel.today,
            onDateChange = { update(current.copy(plannedDate = it)) },
        )
        val suggested by viewModel.suggestedEstimateMinutes.collectAsStateWithLifecycle()
        EstimateBlock(viewModel.taskId, current, suggested, onChange = viewModel::update)
        TimeLeftBlock(task, current, update)
        LiveRemindersField(
            target = ReminderTarget(ReminderTargetType.TASK, viewModel.taskId),
            anchors =
                listOfNotNull(
                    ReminderAnchor.DUE.takeIf { current.dueDate != null },
                    ReminderAnchor.PLANNED.takeIf { current.plannedDate != null },
                ),
            // Task dates are days: reminders are "the day before at 9:00", never "10 minutes before".
            timed = { false },
        )
    }
}

/** Project, category, milestone and tags. */
@Composable
internal fun OrganisationCard(
    viewModel: TaskEditorViewModel,
    task: Task,
    current: TaskDetails,
    update: (TaskDetails) -> Unit,
) {
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    EditorCard {
        ProjectAndCategory(
            projects = projects,
            categories = categories,
            projectId = current.projectId,
            categoryId = current.categoryId,
            onProject = { update(current.copy(projectId = it, milestoneId = null)) },
            onCategory = { update(current.copy(categoryId = it)) },
        )
        val milestones by viewModel.milestones.collectAsStateWithLifecycle()
        if (milestones.isNotEmpty()) {
            LinkPicker(
                label = stringResource(Res.string.editor_milestone),
                items = milestones,
                selected = milestones.firstOrNull { it.id == current.milestoneId },
                noneLabel = stringResource(Res.string.editor_no_milestone),
                name = { it.title },
                color = null,
                onSelected = { update(current.copy(milestoneId = it?.id)) },
            )
        }
        TagsEditor(linked = task.tags, all = tags, onToggle = viewModel::toggleTag, onAdd = viewModel::addTag)
    }
}

@Composable
internal fun NotesSection(
    notes: String,
    onChange: (String) -> Unit,
) {
    SectionHeader(stringResource(Res.string.editor_notes))
    OutlinedTextField(
        value = notes,
        onValueChange = onChange,
        minLines = 4,
        modifier = Modifier.fillMaxWidth(),
    )
}
