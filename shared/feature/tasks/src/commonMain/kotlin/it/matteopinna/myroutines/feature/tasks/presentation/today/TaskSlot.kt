package it.matteopinna.myroutines.feature.tasks.presentation.today

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.SlotSummary
import it.matteopinna.myroutines.designsystem.component.TimelineSlot
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.due_on
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** A timed task as an entry of the day schedule, with what the overview says about it. */
@Composable
internal fun taskSlot(
    task: Task,
    today: LocalDate,
    onOpenTask: (String) -> Unit,
    row: @Composable (Task, () -> Unit) -> Unit,
): TimelineSlot {
    val start = task.plannedMinute
    val summary =
        SlotSummary(
            title = task.title,
            startMinute = start,
            endMinute = start?.let { from -> task.estimateMinutes?.let { from + it } },
            details =
                listOfNotNull(
                    task.dueDate?.let { stringResource(Res.string.due_on, shortDateLabel(it, today)) },
                    task.notes.takeIf { it.isNotBlank() },
                ),
            open = { onOpenTask(task.id) },
        )
    return TimelineSlot("task-${task.id}", start, summary = summary) { onTap -> row(task, onTap) }
}
