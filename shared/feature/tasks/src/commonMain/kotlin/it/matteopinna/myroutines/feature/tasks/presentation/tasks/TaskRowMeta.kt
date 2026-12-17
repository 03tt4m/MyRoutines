package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.CustomAccessibilityAction
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.formatMinuteOfDay
import it.matteopinna.myroutines.designsystem.component.label
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.tasks.domain.DependencyOperator
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.presentation.editor.hoursAndMinutes
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.completed_when
import it.matteopinna.myroutines.feature.tasks.resources.deps_blocked_or_row
import it.matteopinna.myroutines.feature.tasks.resources.deps_blocked_row
import it.matteopinna.myroutines.feature.tasks.resources.deps_waiting_row
import it.matteopinna.myroutines.feature.tasks.resources.due_on
import it.matteopinna.myroutines.feature.tasks.resources.planned_on
import it.matteopinna.myroutines.feature.tasks.resources.priority_high
import it.matteopinna.myroutines.feature.tasks.resources.priority_medium
import it.matteopinna.myroutines.feature.tasks.resources.progress_of
import it.matteopinna.myroutines.feature.tasks.resources.repeat_row
import it.matteopinna.myroutines.feature.tasks.resources.row_estimate
import it.matteopinna.myroutines.feature.tasks.resources.row_tracked
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private typealias MetaEntry = Pair<String, Color>

/** The swipe actions, offered to screen readers too. */
internal fun taskRowActions(
    pickLabel: String,
    onPick: () -> Unit,
    deleteLabel: String,
    onDelete: (() -> Unit)?,
): List<CustomAccessibilityAction> =
    listOfNotNull(
        CustomAccessibilityAction(pickLabel) {
            onPick()
            true
        },
        onDelete?.let { delete ->
            CustomAccessibilityAction(deleteLabel) {
                delete()
                true
            }
        },
    )

/** Dates, progress, dependencies and labels under the title; once the task is done, only when it was. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskMetaLine(
    task: Task,
    today: LocalDate,
) {
    val meta =
        if (task.isCompleted) {
            listOfNotNull(completedEntry(task, today))
        } else {
            timeEntries(task) +
                dateEntries(task, today) +
                listOfNotNull(progressEntry(task), dependencyEntry(task)) + traitEntries(task)
        }
    if (meta.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
            meta.forEach { (text, color) ->
                Text(text, style = MaterialTheme.typography.bodySmall, color = color)
            }
        }
    }
}

@Composable
private fun completedEntry(task: Task, today: LocalDate): MetaEntry? {
    val zone = koinInject<ZoneProvider>().current()
    val at = task.completedAt?.toLocalDateTime(zone) ?: return null
    val moment = "${shortDateLabel(at.date, today)} ${formatMinuteOfDay(at.hour * 60 + at.minute)}"
    return stringResource(Res.string.completed_when, moment) to MaterialTheme.colorScheme.onSurfaceVariant
}

/** Estimated and tracked time, first so that they sit next to the title. */
@Composable
private fun timeEntries(task: Task): List<MetaEntry> {
    val plain = MaterialTheme.colorScheme.onSurface
    val estimate = task.expectedMinutes?.let { stringResource(Res.string.row_estimate, hoursAndMinutes(it)) }
    val tracked =
        task.timeLeft.trackedMinutes
            .takeIf { it > 0 }
            ?.let { stringResource(Res.string.row_tracked, hoursAndMinutes(it)) }
    return listOfNotNull(estimate, tracked).map { it to plain }
}

/**
 * The due date wins over the planned one, unless the task was planned at a fixed time: that time stays visible
 * (also once it has gone by and the task sits among those to reschedule).
 */
@Composable
private fun dateEntries(
    task: Task,
    today: LocalDate,
): List<MetaEntry> {
    val due =
        task.dueDate?.let {
            stringResource(Res.string.due_on, shortDateLabel(it, today)) to dueColor(task, today)
        }
    val timed = task.plannedMinute != null
    val planned =
        task.plannedDate?.takeIf { due == null || timed }?.let {
            val clock = task.plannedMinute?.let { minute -> " ${formatMinuteOfDay(minute)}" }.orEmpty()
            stringResource(Res.string.planned_on, shortDateLabel(it, today) + clock) to
                MaterialTheme.colorScheme.onSurface
        }
    return listOfNotNull(due, planned)
}

@Composable
private fun progressEntry(task: Task): MetaEntry? =
    if (task.progress.total > 0) {
        stringResource(Res.string.progress_of, task.progress.done, task.progress.total) to
            MaterialTheme.colorScheme.onSurface
    } else {
        null
    }

@Composable
private fun dependencyEntry(task: Task): MetaEntry? =
    if (task.isBlocked) {
        val text =
            if (task.dependencyOperator == DependencyOperator.OR) {
                Res.string.deps_blocked_or_row
            } else {
                Res.string.deps_blocked_row
            }
        stringResource(text, task.openStrict) to AppTheme.semanticColors.warning
    } else if (task.state.isOpen && task.openRecommended > 0) {
        stringResource(Res.string.deps_waiting_row, task.openRecommended) to MaterialTheme.colorScheme.onSurface
    } else {
        null
    }

@Composable
private fun traitEntries(task: Task): List<MetaEntry> {
    val plain = MaterialTheme.colorScheme.onSurface
    val repeats = if (task.isRecurring) stringResource(Res.string.repeat_row) else null
    val context = task.context?.label()
    val energy = task.energy?.label()
    return listOfNotNull(repeats, context, energy).map { it to plain } +
        task.tags.map { "#${it.name}" to labelColor(it.color) }
}

@Composable
private fun dueColor(
    task: Task,
    today: LocalDate,
): Color =
    when {
        task.dueDate == null -> MaterialTheme.colorScheme.onSurface
        task.dueDate < today -> AppTheme.semanticColors.negative
        task.dueDate == today -> AppTheme.semanticColors.warning
        else -> MaterialTheme.colorScheme.onSurface
    }

/** Shown only for medium and high priority. */
@Composable
internal fun PriorityTag(priority: Priority) {
    if (priority < Priority.MEDIUM) return
    val high = priority == Priority.HIGH
    Text(
        text = stringResource(if (high) Res.string.priority_high else Res.string.priority_medium),
        style = MaterialTheme.typography.labelMedium,
        color = if (high) AppTheme.semanticColors.warning else MaterialTheme.colorScheme.onSurface,
    )
}
