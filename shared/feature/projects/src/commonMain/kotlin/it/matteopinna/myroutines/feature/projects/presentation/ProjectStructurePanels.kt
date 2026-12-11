package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.historyStamp
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.HistoryDialog
import it.matteopinna.myroutines.designsystem.component.HistoryLine
import it.matteopinna.myroutines.feature.projects.domain.ProjectEventKind
import it.matteopinna.myroutines.feature.projects.domain.ProjectHistoryItem
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.close
import it.matteopinna.myroutines.feature.projects.resources.history_created
import it.matteopinna.myroutines.feature.projects.resources.history_created_from
import it.matteopinna.myroutines.feature.projects.resources.history_due
import it.matteopinna.myroutines.feature.projects.resources.history_empty
import it.matteopinna.myroutines.feature.projects.resources.history_milestone_added
import it.matteopinna.myroutines.feature.projects.resources.history_milestone_reached
import it.matteopinna.myroutines.feature.projects.resources.history_milestone_removed
import it.matteopinna.myroutines.feature.projects.resources.history_milestone_reopened
import it.matteopinna.myroutines.feature.projects.resources.history_no_date
import it.matteopinna.myroutines.feature.projects.resources.history_parent
import it.matteopinna.myroutines.feature.projects.resources.history_priority
import it.matteopinna.myroutines.feature.projects.resources.history_renamed
import it.matteopinna.myroutines.feature.projects.resources.history_start
import it.matteopinna.myroutines.feature.projects.resources.history_state
import it.matteopinna.myroutines.feature.projects.resources.history_task_completed
import it.matteopinna.myroutines.feature.projects.resources.history_top_level
import it.matteopinna.myroutines.feature.projects.resources.priority_high
import it.matteopinna.myroutines.feature.projects.resources.priority_low
import it.matteopinna.myroutines.feature.projects.resources.priority_medium
import it.matteopinna.myroutines.feature.projects.resources.priority_none
import it.matteopinna.myroutines.feature.projects.resources.project_section_history
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** What happened to the project, newest first (spec §3 Projects "template/history"). */
@Composable
internal fun ProjectHistoryDialog(items: List<ProjectHistoryItem>, today: LocalDate, onDismiss: () -> Unit) {
    val zone = koinInject<ZoneProvider>().current()
    val lines = items.map { HistoryLine(historyStamp(it.at, zone, today), historyText(it, today)) }
    HistoryDialog(
        title = stringResource(Res.string.project_section_history),
        lines = lines,
        emptyText = stringResource(Res.string.history_empty),
        closeLabel = stringResource(Res.string.close),
        onDismiss = onDismiss,
    )
}

@Composable
private fun historyText(item: ProjectHistoryItem, today: LocalDate): String {
    val old = item.oldValue
    val new = item.newValue
    return when (item.kind) {
        ProjectEventKind.CREATED -> createdText(new)
        ProjectEventKind.RENAMED -> stringResource(Res.string.history_renamed, old.orEmpty(), new.orEmpty())
        ProjectEventKind.STATE -> stringResource(Res.string.history_state, stateText(old), stateText(new))
        ProjectEventKind.PRIORITY -> stringResource(Res.string.history_priority, priorityText(old), priorityText(new))
        ProjectEventKind.START -> stringResource(Res.string.history_start, dayText(old, today), dayText(new, today))
        ProjectEventKind.DUE -> stringResource(Res.string.history_due, dayText(old, today), dayText(new, today))
        ProjectEventKind.PARENT -> parentText(old, new)
        else -> stringResource(NAMED_EVENTS.getValue(item.kind), new.orEmpty())
    }
}

/** The events whose sentence only names the milestone or task. */
private val NAMED_EVENTS =
    mapOf(
        ProjectEventKind.MILESTONE_ADDED to Res.string.history_milestone_added,
        ProjectEventKind.MILESTONE_REACHED to Res.string.history_milestone_reached,
        ProjectEventKind.MILESTONE_REOPENED to Res.string.history_milestone_reopened,
        ProjectEventKind.MILESTONE_REMOVED to Res.string.history_milestone_removed,
        ProjectEventKind.TASK_COMPLETED to Res.string.history_task_completed,
    )

@Composable
private fun createdText(from: String?): String =
    if (from.isNullOrBlank()) {
        stringResource(Res.string.history_created)
    } else {
        stringResource(Res.string.history_created_from, from)
    }

@Composable
private fun parentText(old: String?, new: String?): String {
    val none = stringResource(Res.string.history_top_level)
    return stringResource(Res.string.history_parent, old ?: none, new ?: none)
}

@Composable
private fun stateText(value: String?): String = stringResource(ProjectState.fromStorage(value.orEmpty()).label())

@Composable
private fun priorityText(value: String?): String =
    stringResource(
        when (Priority.fromLevel(value?.toLongOrNull() ?: 0L)) {
            Priority.NONE -> Res.string.priority_none
            Priority.LOW -> Res.string.priority_low
            Priority.MEDIUM -> Res.string.priority_medium
            Priority.HIGH -> Res.string.priority_high
        },
    )

@Composable
private fun dayText(value: String?, today: LocalDate): String =
    value?.let { runCatching { LocalDate.parse(it) }.getOrNull() }?.let { shortDateLabel(it, today) }
        ?: stringResource(Res.string.history_no_date)
