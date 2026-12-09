package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.LinkType
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.cancel
import it.matteopinna.myroutines.feature.goals.resources.confirm
import it.matteopinna.myroutines.feature.goals.resources.log_end
import it.matteopinna.myroutines.feature.goals.resources.log_entry_prefix
import it.matteopinna.myroutines.feature.goals.resources.log_hint
import it.matteopinna.myroutines.feature.goals.resources.log_once
import it.matteopinna.myroutines.feature.goals.resources.log_start
import it.matteopinna.myroutines.feature.goals.resources.log_time
import it.matteopinna.myroutines.feature.goals.resources.log_title
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

/** The two quick ways to record progress: time from–to, and "once" for goals made of conditions. */
@Composable
internal fun LogButtons(
    goal: Goal,
    today: LocalDate,
    viewModel: GoalDetailViewModel,
) {
    if (!goal.state.isOpen || (goal.kind != GoalKind.TIME && goal.kind != GoalKind.RULES)) return
    var asking by remember { mutableStateOf(false) }
    val prefix = stringResource(Res.string.log_entry_prefix, goal.title)
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        if (viewModel.canLogTime) {
            Button(onClick = { asking = true }) { Text(stringResource(Res.string.log_time)) }
        }
        if (goal.kind == GoalKind.RULES) {
            OutlinedButton(onClick = { viewModel.addOnce(today) }) { Text(stringResource(Res.string.log_once)) }
        }
    }
    if (asking) {
        TimeLogDialog(today, onDismiss = { asking = false }) { day, start, end, duration ->
            asking = false
            viewModel.logTime(day, start, end, "$prefix – $duration")
        }
    }
}

@Composable
private fun TimeLogDialog(
    today: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate, LocalTime, LocalTime, String) -> Unit,
) {
    var day by remember { mutableStateOf(today) }
    var startText by remember { mutableStateOf("") }
    var endText by remember { mutableStateOf("") }
    val start = parseTimeOfDay(startText)
    val end = parseTimeOfDay(endText)
    val minutes = if (start != null && end != null) minutesBetween(start, end) else 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.log_time)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                DateField(
                    label = stringResource(Res.string.log_title),
                    date = day,
                    today = today,
                    noneLabel = "",
                    onChange = { picked -> day = picked ?: today },
                    clearable = false,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                    ClockField(stringResource(Res.string.log_start), startText, Modifier.weight(1f)) { startText = it }
                    ClockField(stringResource(Res.string.log_end), endText, Modifier.weight(1f)) { endText = it }
                }
                Hint(
                    if (minutes > 0) formatClock(minutes.toDouble()) else stringResource(Res.string.log_hint),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = minutes > 0,
                onClick = {
                    if (start != null && end != null) onConfirm(day, start, end, formatClock(minutes.toDouble()))
                },
            ) { Text(stringResource(Res.string.confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun ClockField(
    label: String,
    text: String,
    modifier: Modifier,
    onText: (String) -> Unit,
) {
    OutlinedTextField(
        value = text,
        onValueChange = onText,
        label = { Text(label) },
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
    )
}

private const val MINUTES_PER_HOUR = 60
private const val MINUTES_PER_DAY = 1440

/** "18:30" or "18.30"; null while it is not a time of day. */
internal fun parseTimeOfDay(text: String): LocalTime? {
    val match = Regex("""([01]?\d|2[0-3])[:.]([0-5]\d)""").matchEntire(text.trim()) ?: return null
    val (hour, minute) = match.destructured
    return LocalTime(hour.toInt(), minute.toInt())
}

/** An end earlier than the start is the next day; the same time is nothing. */
internal fun minutesBetween(start: LocalTime, end: LocalTime): Int {
    val difference = (end.hour * MINUTES_PER_HOUR + end.minute) - (start.hour * MINUTES_PER_HOUR + start.minute)
    return if (difference < 0) difference + MINUTES_PER_DAY else difference
}

/** Whether time from–to can be recorded: it needs the tasks and the calendar of the app. */
internal val GoalDetailViewModel.canLogTime: Boolean get() = host != null

internal fun GoalDetailViewModel.logTime(day: LocalDate, start: LocalTime, end: LocalTime, title: String) {
    val goal = status.value?.goal ?: return
    val host = host ?: return
    save { host.logTime(goal, day, start, end, title) }
}

/** One more time, without a duration. */
internal fun GoalDetailViewModel.addOnce(day: LocalDate) = save { repository.addEntry(goalId, day, 0.0, "") }

internal fun GoalDetailViewModel.linkNewTag(name: String) {
    val host = host ?: return
    viewModelScope.launch {
        when (val tag = host.createTag(name)) {
            is Outcome.Success -> addLink(LinkType.TAG, tag.value)
            is Outcome.Failure -> queue.reportFailure(tag)
        }
    }
}
