package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.projects.domain.ProjectHealth
import it.matteopinna.myroutines.feature.projects.domain.ProjectOverview
import it.matteopinna.myroutines.feature.projects.domain.ProjectTime
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.progress_of
import it.matteopinna.myroutines.feature.projects.resources.project_health_at_risk
import it.matteopinna.myroutines.feature.projects.resources.project_health_closed
import it.matteopinna.myroutines.feature.projects.resources.project_health_done
import it.matteopinna.myroutines.feature.projects.resources.project_health_late
import it.matteopinna.myroutines.feature.projects.resources.project_health_no_deadline
import it.matteopinna.myroutines.feature.projects.resources.project_health_on_track
import it.matteopinna.myroutines.feature.projects.resources.project_next_action
import it.matteopinna.myroutines.feature.projects.resources.project_next_deadlines
import it.matteopinna.myroutines.feature.projects.resources.project_overview
import it.matteopinna.myroutines.feature.projects.resources.project_stat_done
import it.matteopinna.myroutines.feature.projects.resources.project_stat_open
import it.matteopinna.myroutines.feature.projects.resources.project_stat_overdue
import it.matteopinna.myroutines.feature.projects.resources.project_stat_stalled
import it.matteopinna.myroutines.feature.projects.resources.project_time_logged
import it.matteopinna.myroutines.feature.projects.resources.project_time_remaining
import it.matteopinna.myroutines.feature.projects.resources.project_time_remaining_partial
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.presentation.editor.EditorCard
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Spec §3 Projects "overview": health with its reasons, counts, time, next deadlines and where to start. */
@Composable
internal fun ProjectOverviewCard(
    overview: ProjectOverview,
    time: ProjectTime,
    today: LocalDate,
    onOpenTask: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    SectionHeader(stringResource(Res.string.project_overview))
    EditorCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
        ) {
            Text(
                stringResource(overview.health.label()),
                style = MaterialTheme.typography.titleMedium,
                color = overview.health.color(),
                modifier = Modifier.weight(1f),
            )
            dueText(overview.daysToDue, overview.health)?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        }
        overview.reasons.forEach { reason ->
            Text(reasonText(reason, overview.overdue), style = MaterialTheme.typography.bodyMedium)
        }
        val total = overview.open + overview.done
        if (total > 0) {
            Text(
                stringResource(Res.string.progress_of, overview.done, total),
                style = MaterialTheme.typography.bodyMedium,
            )
            LinearProgressIndicator(progress = { overview.done.toFloat() / total }, modifier = Modifier.fillMaxWidth())
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Stat(Res.string.project_stat_open, overview.open)
            Stat(Res.string.project_stat_done, overview.done)
            Stat(Res.string.project_stat_overdue, overview.overdue, alert = overview.overdue > 0)
            Stat(Res.string.project_stat_stalled, overview.stalled)
        }
        if (time.totalMinutes > 0) {
            Text(
                stringResource(
                    Res.string.project_time_logged,
                    minutesText(time.totalMinutes),
                    minutesText(time.recentMinutes),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (overview.remainingMinutes > 0) {
            val remaining = minutesText(overview.remainingMinutes)
            Text(
                if (overview.withoutEstimate > 0) {
                    stringResource(Res.string.project_time_remaining_partial, remaining, overview.withoutEstimate)
                } else {
                    stringResource(Res.string.project_time_remaining, remaining)
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        overview.nextAction?.let { task ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(Res.string.project_next_action),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
                TaskLine(task, today, onOpenTask)
            }
        }
        if (overview.nextDeadlines.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(Res.string.project_next_deadlines),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
                overview.nextDeadlines.forEach { TaskLine(it, today, onOpenTask) }
            }
        }
    }
}

@Composable
private fun TaskLine(task: Task, today: LocalDate, onOpenTask: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button) {
                onOpenTask(task.id)
            }.padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            task.title,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        task.dueDate?.let {
            Text(
                shortDateLabel(it, today),
                style = MaterialTheme.typography.bodySmall,
                color = if (it < today) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Stat(label: StringResource, value: Int, alert: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value.toString(),
            style = MaterialTheme.typography.titleLarge,
            color = if (alert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
        Text(
            stringResource(label),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun ProjectHealth.label(): StringResource =
    when (this) {
        ProjectHealth.CLOSED -> Res.string.project_health_closed
        ProjectHealth.DONE -> Res.string.project_health_done
        ProjectHealth.NO_DEADLINE -> Res.string.project_health_no_deadline
        ProjectHealth.ON_TRACK -> Res.string.project_health_on_track
        ProjectHealth.AT_RISK -> Res.string.project_health_at_risk
        ProjectHealth.LATE -> Res.string.project_health_late
    }

@Composable
private fun ProjectHealth.color(): Color =
    when (this) {
        ProjectHealth.LATE -> MaterialTheme.colorScheme.error
        ProjectHealth.AT_RISK -> MaterialTheme.colorScheme.tertiary
        ProjectHealth.ON_TRACK, ProjectHealth.DONE -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
