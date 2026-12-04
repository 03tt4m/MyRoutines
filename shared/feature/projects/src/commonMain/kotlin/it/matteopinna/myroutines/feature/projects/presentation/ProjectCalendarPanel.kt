package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.project.ProjectCalendarEventSource
import it.matteopinna.myroutines.core.project.ProjectCalendarLink
import it.matteopinna.myroutines.core.project.ProjectCalendarSource
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.projects.domain.ProjectDay
import it.matteopinna.myroutines.feature.projects.domain.projectMonth
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.calendar_all_day
import it.matteopinna.myroutines.feature.projects.resources.calendar_day_count
import it.matteopinna.myroutines.feature.projects.resources.calendar_day_empty
import it.matteopinna.myroutines.feature.projects.resources.calendar_due
import it.matteopinna.myroutines.feature.projects.resources.calendar_event_unlink
import it.matteopinna.myroutines.feature.projects.resources.calendar_events
import it.matteopinna.myroutines.feature.projects.resources.calendar_events_link
import it.matteopinna.myroutines.feature.projects.resources.calendar_events_none
import it.matteopinna.myroutines.feature.projects.resources.calendar_milestone
import it.matteopinna.myroutines.feature.projects.resources.calendar_next_month
import it.matteopinna.myroutines.feature.projects.resources.calendar_planned
import it.matteopinna.myroutines.feature.projects.resources.calendar_previous_month
import it.matteopinna.myroutines.feature.projects.resources.calendar_source_google
import it.matteopinna.myroutines.feature.projects.resources.calendar_this_month
import it.matteopinna.myroutines.feature.projects.resources.close
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskRow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private val MONTHS =
    listOf(
        "gennaio",
        "febbraio",
        "marzo",
        "aprile",
        "maggio",
        "giugno",
        "luglio",
        "agosto",
        "settembre",
        "ottobre",
        "novembre",
        "dicembre",
    )
private val WEEKDAYS = listOf("lun", "mar", "mer", "gio", "ven", "sab", "dom")
private const val MAX_DOTS = 3

/** The month of the project: tasks on their planned and due days, milestones on their dates. */
@Composable
internal fun ProjectCalendarPanel(
    tasks: List<Task>,
    milestones: List<ProjectMilestone>,
    eventLinks: List<ProjectCalendarLink>,
    today: LocalDate,
    onToggle: (Task) -> Unit,
    onOpenTask: (String) -> Unit,
    onLinkEvent: (ProjectCalendarEventReference) -> Unit,
    onUnlinkEvent: (ProjectCalendarEventReference) -> Unit,
) {
    var shownText by rememberSaveable { mutableStateOf(today.toString()) }
    var selectedText by rememberSaveable { mutableStateOf(today.toString()) }
    var addingEvent by rememberSaveable { mutableStateOf(false) }
    val shown = LocalDate.parse(shownText)
    val selected = LocalDate.parse(selectedText)
    val first = LocalDate(shown.year, shown.month, 1)
    val last = first.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
    val eventSource = koinInject<ProjectCalendarEventSource>()
    val zone = koinInject<ZoneProvider>().current()
    val availableEvents by remember(shown, zone) {
        eventSource.observeBetween(first, last, zone)
    }.collectAsStateWithLifecycle(emptyList())
    val linkedReferences = eventLinks.map { it.reference }.toSet()
    val linkedEvents = availableEvents.filter { it.reference in linkedReferences }
    val candidates = availableEvents.distinctBy { it.reference }.filterNot { it.reference in linkedReferences }
    val weeks = projectMonth(tasks, milestones, shown, linkedEvents)

    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { shownText = shown.minus(1, DateTimeUnit.MONTH).toString() }) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(Res.string.calendar_previous_month),
            )
        }
        Text(
            "${MONTHS[shown.month.ordinal].replaceFirstChar { it.uppercase() }} ${shown.year}",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
        )
        IconButton(onClick = { shownText = shown.plus(1, DateTimeUnit.MONTH).toString() }) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(Res.string.calendar_next_month),
            )
        }
    }
    if (shown.year != today.year || shown.month != today.month) {
        TextButton(onClick = {
            shownText = today.toString()
            selectedText = today.toString()
        }) { Text(stringResource(Res.string.calendar_this_month)) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
        Row(Modifier.fillMaxWidth()) {
            WEEKDAYS.forEach {
                Text(
                    it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        weeks.forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
                week.forEach { day ->
                    DayCell(
                        day = day,
                        inMonth = day.date.month == shown.month,
                        isToday = day.date == today,
                        isSelected = day.date == selected,
                        onClick = { selectedText = day.date.toString() },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
    TextButton(onClick = { addingEvent = true }) { Text(stringResource(Res.string.calendar_events_link)) }
    val day = weeks.flatten().firstOrNull { it.date == selected }
    SectionHeader(shortDateLabel(selected, today).replaceFirstChar { it.uppercase() })
    if (day == null || day.isEmpty) {
        EmptyState(stringResource(Res.string.calendar_day_empty))
    } else {
        if (day.calendarEvents.isNotEmpty()) SectionHeader(stringResource(Res.string.calendar_events))
        day.calendarEvents.forEach { event ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(event.title, style = MaterialTheme.typography.bodyLarge)
                    if (event.reference.source == ProjectCalendarSource.GOOGLE) {
                        Text(
                            stringResource(Res.string.calendar_source_google),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                TextButton(onClick = { onUnlinkEvent(event.reference) }) {
                    Text(stringResource(Res.string.calendar_event_unlink))
                }
            }
        }
        day.milestones.forEach { milestone ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            ) {
                Icon(ProjectIcons.Flag, contentDescription = null, tint = milestone.status(today).color())
                Text(
                    "${stringResource(Res.string.calendar_milestone)}: ${milestone.title}",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        if (day.due.isNotEmpty()) SectionHeader(stringResource(Res.string.calendar_due))
        day.due.forEach { task ->
            TaskRow(task = task, today = today, onToggle = { onToggle(task) }, onOpen = { onOpenTask(task.id) })
        }
        if (day.planned.isNotEmpty()) SectionHeader(stringResource(Res.string.calendar_planned))
        day.planned.forEach { task ->
            TaskRow(task = task, today = today, onToggle = { onToggle(task) }, onOpen = { onOpenTask(task.id) })
        }
    }

    if (addingEvent) {
        AlertDialog(
            onDismissRequest = { addingEvent = false },
            title = { Text(stringResource(Res.string.calendar_events_link)) },
            text = {
                if (candidates.isEmpty()) {
                    Text(stringResource(Res.string.calendar_events_none))
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
                        candidates.forEach { event ->
                            TextButton(
                                onClick = {
                                    onLinkEvent(event.reference)
                                    addingEvent = false
                                },
                            ) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(event.title)
                                    val detail =
                                        if (event.allDay) {
                                            "${event.start.date} · ${stringResource(Res.string.calendar_all_day)}"
                                        } else {
                                            "${event.start.date} · ${
                                                event.start.hour.toString().padStart(2, '0')
                                            }:${event.start.minute.toString().padStart(2, '0')}"
                                        }
                                    Text(detail, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { addingEvent = false }) { Text(stringResource(Res.string.close)) }
            },
        )
    }
}

@Composable
private fun DayCell(
    day: ProjectDay,
    inMonth: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val description =
        if (day.isEmpty) {
            day.date.day.toString()
        } else {
            "${day.date.day}, " +
                stringResource(Res.string.calendar_day_count, day.count)
        }
    Box(
        modifier
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.small)
            .background(if (isSelected) colors.secondaryContainer else colors.surfaceContainerLow)
            .then(if (isToday) Modifier.border(1.dp, colors.primary, MaterialTheme.shapes.small) else Modifier)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                day.date.day.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = if (inMonth) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.5f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(minOf(day.count, MAX_DOTS)) { index ->
                    val isMilestone = index < day.milestones.size
                    Box(
                        Modifier
                            .padding(top = 1.dp)
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (isMilestone) colors.tertiary else colors.primary),
                    )
                }
            }
        }
    }
}
