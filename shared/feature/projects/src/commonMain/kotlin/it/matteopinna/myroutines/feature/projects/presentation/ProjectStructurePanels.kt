package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.feature.projects.domain.ProjectEventKind
import it.matteopinna.myroutines.feature.projects.domain.ProjectHistoryItem
import it.matteopinna.myroutines.feature.projects.resources.Res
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
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** What happened to the project, newest first, grouped by day (spec §3 Projects "template/history"). */
@Composable
internal fun ProjectHistoryPanel(items: List<ProjectHistoryItem>, today: LocalDate) {
    if (items.isEmpty()) {
        EmptyState(stringResource(Res.string.history_empty))
        return
    }
    val zone = koinInject<ZoneProvider>().current()
    items.groupBy { it.at.toLocalDateTime(zone).date }.forEach { (day, list) ->
        SectionHeader(shortDateLabel(day, today).replaceFirstChar { it.uppercase() })
        list.forEach { item ->
            val time = item.at.toLocalDateTime(zone).time
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    historyText(item, today),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun historyText(item: ProjectHistoryItem, today: LocalDate): String {
    val old = item.oldValue
    val new = item.newValue
    return when (item.kind) {
        ProjectEventKind.CREATED -> {
            if (new.isNullOrBlank()) {
                stringResource(Res.string.history_created)
            } else {
                stringResource(Res.string.history_created_from, new)
            }
        }

        ProjectEventKind.RENAMED -> {
            stringResource(Res.string.history_renamed, old.orEmpty(), new.orEmpty())
        }

        ProjectEventKind.STATE -> {
            stringResource(Res.string.history_state, stateText(old), stateText(new))
        }

        ProjectEventKind.PRIORITY -> {
            stringResource(Res.string.history_priority, priorityText(old), priorityText(new))
        }

        ProjectEventKind.START -> {
            stringResource(Res.string.history_start, dayText(old, today), dayText(new, today))
        }

        ProjectEventKind.DUE -> {
            stringResource(Res.string.history_due, dayText(old, today), dayText(new, today))
        }

        ProjectEventKind.PARENT -> {
            val none = stringResource(Res.string.history_top_level)
            stringResource(Res.string.history_parent, old ?: none, new ?: none)
        }

        ProjectEventKind.MILESTONE_ADDED -> {
            stringResource(Res.string.history_milestone_added, new.orEmpty())
        }

        ProjectEventKind.MILESTONE_REACHED -> {
            stringResource(Res.string.history_milestone_reached, new.orEmpty())
        }

        ProjectEventKind.MILESTONE_REOPENED -> {
            stringResource(Res.string.history_milestone_reopened, new.orEmpty())
        }

        ProjectEventKind.MILESTONE_REMOVED -> {
            stringResource(Res.string.history_milestone_removed, new.orEmpty())
        }

        ProjectEventKind.TASK_COMPLETED -> {
            stringResource(Res.string.history_task_completed, new.orEmpty())
        }
    }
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
