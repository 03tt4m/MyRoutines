package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.SummaryCard
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.presentation.fields.filled
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.label
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_category
import it.matteopinna.myroutines.feature.tasks.resources.editor_due
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate
import it.matteopinna.myroutines.feature.tasks.resources.editor_notes
import it.matteopinna.myroutines.feature.tasks.resources.editor_place
import it.matteopinna.myroutines.feature.tasks.resources.editor_planned
import it.matteopinna.myroutines.feature.tasks.resources.editor_priority
import it.matteopinna.myroutines.feature.tasks.resources.editor_project
import it.matteopinna.myroutines.feature.tasks.resources.editor_tags
import org.jetbrains.compose.resources.stringResource

private const val MINUTES_PER_HOUR = 60

/** What has been filled in, read only. Empty fields are left out. */
@Composable
internal fun TaskSummary(viewModel: TaskEditorViewModel, task: Task) {
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val places by viewModel.places.collectAsStateWithLifecycle()
    val fields by viewModel.customValues.state.collectAsStateWithLifecycle()
    val today = viewModel.today
    val rows =
        listOf(
            Res.string.editor_priority to
                task.priority.takeIf { it != Priority.NONE }?.let { stringResource(it.label()) },
            Res.string.editor_due to
                task.dueDate?.let { shortDateLabel(it, today) + task.dueMinute.clockSuffix() },
            Res.string.editor_planned to
                task.plannedDate?.let { shortDateLabel(it, today) + task.plannedMinute.clockSuffix() },
            Res.string.editor_estimate to task.estimateMinutes?.let(::hoursAndMinutes),
            Res.string.editor_place to places.firstOrNull { it.id == task.placeId }?.title,
            Res.string.editor_project to projects.firstOrNull { it.id == task.projectId }?.name,
            Res.string.editor_category to categories.firstOrNull { it.id == task.categoryId }?.name,
            Res.string.editor_tags to task.tags.joinToString { it.name }.ifEmpty { null },
            Res.string.editor_notes to task.notes.ifBlank { null },
        ).mapNotNull { (label, value) -> value?.let { stringResource(label) to it } } + fields.filled()
    SummaryCard(rows)
}

private fun Int?.clockSuffix(): String =
    this
        ?.let {
            " ${(it / MINUTES_PER_HOUR).toString().padStart(
                2,
                '0',
            )}:${(it % MINUTES_PER_HOUR).toString().padStart(2, '0')}"
        }.orEmpty()

internal fun hoursAndMinutes(total: Int): String =
    "${total / MINUTES_PER_HOUR}:" +
        (total % MINUTES_PER_HOUR).toString().padStart(2, '0') + " h"
