package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.projects.domain.ProjectEntry
import it.matteopinna.myroutines.feature.projects.domain.ProjectTime
import it.matteopinna.myroutines.feature.projects.domain.ProjectWeek
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.analysis_done
import it.matteopinna.myroutines.feature.projects.resources.analysis_empty
import it.matteopinna.myroutines.feature.projects.resources.analysis_estimate
import it.matteopinna.myroutines.feature.projects.resources.analysis_time
import it.matteopinna.myroutines.feature.projects.resources.analysis_totals
import it.matteopinna.myroutines.feature.projects.resources.analysis_week
import it.matteopinna.myroutines.feature.projects.resources.log_empty
import it.matteopinna.myroutines.feature.projects.resources.log_entry_on
import it.matteopinna.myroutines.feature.projects.resources.log_shown_last
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.presentation.editor.EditorCard
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private val CHART_HEIGHT = 96.dp

/** The Ledger entries on the project's tasks, newest first (spec §3 Projects "activity"). */
@Composable
internal fun ProjectLogPanel(entries: List<ProjectEntry>, today: LocalDate, limit: Long) {
    if (entries.isEmpty()) {
        EmptyState(stringResource(Res.string.log_empty))
        return
    }
    val zone = koinInject<ZoneProvider>().current()
    entries.groupBy { it.startedAt.toLocalDateTime(zone).date }.forEach { (day, list) ->
        SectionHeader(
            "${shortDateLabel(
                day,
                today,
            ).replaceFirstChar { it.uppercase() }} · ${minutesText(list.sumOf { it.minutes })}",
        )
        list.forEach { entry -> EntryRow(entry, zone) }
    }
    if (entries.size >= limit) {
        Text(
            stringResource(Res.string.log_shown_last, limit.toInt()),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun EntryRow(entry: ProjectEntry, zone: TimeZone) {
    val time = entry.startedAt.toLocalDateTime(zone).time
    val clock = "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(entry.title, style = MaterialTheme.typography.bodyLarge)
            val detail =
                if (entry.title ==
                    entry.taskTitle
                ) {
                    clock
                } else {
                    stringResource(Res.string.log_entry_on, clock, entry.taskTitle)
                }
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(minutesText(entry.minutes), style = MaterialTheme.typography.bodyMedium)
    }
}

/** The last weeks of time and completed tasks, and how the estimates of the done tasks compare to the time. */
@Composable
internal fun ProjectAnalysisPanel(weeks: List<ProjectWeek>, tasks: List<Task>, time: ProjectTime, today: LocalDate) {
    val minutes = weeks.sumOf { it.minutes }
    val completed = weeks.sumOf { it.completed }
    if (minutes == 0 && completed == 0 && time.totalMinutes == 0) {
        EmptyState(stringResource(Res.string.analysis_empty))
        return
    }
    Text(
        stringResource(Res.string.analysis_totals, weeks.size, minutesText(minutes), completed),
        style = MaterialTheme.typography.bodyMedium,
    )
    val doneEstimate = tasks.filter { it.state == TaskState.COMPLETED }.sumOf { it.estimateMinutes ?: 0 }
    if (doneEstimate > 0) {
        Text(
            stringResource(Res.string.analysis_estimate, minutesText(doneEstimate), minutesText(time.totalMinutes)),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    SectionHeader(stringResource(Res.string.analysis_time))
    EditorCard {
        WeekBars(weeks, today, { it.minutes }, MaterialTheme.colorScheme.primary) { minutesText(it) }
    }
    SectionHeader(stringResource(Res.string.analysis_done))
    EditorCard {
        WeekBars(weeks, today, { it.completed }, MaterialTheme.colorScheme.tertiary) { it.toString() }
    }
}

@Composable
private fun WeekBars(
    weeks: List<ProjectWeek>,
    today: LocalDate,
    value: (ProjectWeek) -> Int,
    color: Color,
    format: @Composable (Int) -> String,
) {
    val max = weeks.maxOfOrNull(value)?.takeIf { it > 0 } ?: 1
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap)) {
        weeks.forEach { week ->
            val amount = value(week)
            val label = stringResource(Res.string.analysis_week, shortDateLabel(week.start, today))
            val text = format(amount)
            Column(
                Modifier.weight(1f).semantics { contentDescription = "$label: $text" },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
            ) {
                Text(
                    if (amount > 0) text else "",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
                Box(Modifier.fillMaxWidth().height(CHART_HEIGHT), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(amount.toFloat() / max)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(color),
                    )
                }
                Text(
                    "${week.start.day}/${week.start.month.ordinal + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}
