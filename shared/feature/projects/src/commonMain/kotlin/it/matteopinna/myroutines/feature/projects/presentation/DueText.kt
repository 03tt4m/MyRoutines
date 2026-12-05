package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.feature.projects.domain.HealthReason
import it.matteopinna.myroutines.feature.projects.domain.ProjectHealth
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.project_due_ago
import it.matteopinna.myroutines.feature.projects.resources.project_due_in
import it.matteopinna.myroutines.feature.projects.resources.project_due_today
import it.matteopinna.myroutines.feature.projects.resources.project_due_tomorrow
import it.matteopinna.myroutines.feature.projects.resources.project_duration_h
import it.matteopinna.myroutines.feature.projects.resources.project_duration_hm
import it.matteopinna.myroutines.feature.projects.resources.project_duration_min
import it.matteopinna.myroutines.feature.projects.resources.project_reason_after_deadline
import it.matteopinna.myroutines.feature.projects.resources.project_reason_behind
import it.matteopinna.myroutines.feature.projects.resources.project_reason_overdue
import it.matteopinna.myroutines.feature.projects.resources.project_reason_past_due
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun reasonText(reason: HealthReason, overdue: Int): String =
    when (reason) {
        HealthReason.PROJECT_PAST_DUE -> stringResource(Res.string.project_reason_past_due)
        HealthReason.TASKS_OVERDUE -> stringResource(Res.string.project_reason_overdue, overdue)
        HealthReason.TASK_AFTER_DEADLINE -> stringResource(Res.string.project_reason_after_deadline)
        HealthReason.BEHIND_SCHEDULE -> stringResource(Res.string.project_reason_behind)
    }

@Composable
internal fun dueText(days: Int?, health: ProjectHealth): String? {
    if (days == null || health == ProjectHealth.CLOSED || health == ProjectHealth.DONE) return null
    return when {
        days < 0 -> stringResource(Res.string.project_due_ago, -days)
        days == 0 -> stringResource(Res.string.project_due_today)
        days == 1 -> stringResource(Res.string.project_due_tomorrow)
        else -> stringResource(Res.string.project_due_in, days)
    }
}

private const val MINUTES_PER_HOUR = 60

@Composable
internal fun minutesText(minutes: Int): String =
    when {
        minutes < MINUTES_PER_HOUR -> stringResource(Res.string.project_duration_min, minutes)
        minutes % MINUTES_PER_HOUR == 0 -> stringResource(Res.string.project_duration_h, minutes / MINUTES_PER_HOUR)
        else -> stringResource(Res.string.project_duration_hm, minutes / MINUTES_PER_HOUR, minutes % MINUTES_PER_HOUR)
    }
