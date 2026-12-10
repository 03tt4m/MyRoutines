package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.monthLabel
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.schedule_calendar_cancel
import it.matteopinna.myroutines.feature.routines.resources.schedule_calendar_done
import it.matteopinna.myroutines.feature.routines.resources.schedule_exceptions
import it.matteopinna.myroutines.feature.routines.resources.schedule_next_month
import it.matteopinna.myroutines.feature.routines.resources.schedule_previous_month
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringResource

private const val DAYS_IN_WEEK = 7

/** A month at a time: a touched day turns red and the routine skips it; touched again it comes back. */
@Composable
internal fun ExcludedDaysDialog(
    excluded: Set<LocalDate>,
    today: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (Set<LocalDate>) -> Unit,
) {
    var chosen by remember { mutableStateOf(excluded) }
    var month by remember { mutableStateOf(LocalDate(today.year, today.month, 1)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.schedule_exceptions)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                MonthHeader(month) { month = month.plus(it, DateTimeUnit.MONTH) }
                Row(Modifier.fillMaxWidth()) {
                    DayOfWeek.entries.forEach {
                        Text(
                            it.shortLabel(),
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                monthCells(month).chunked(DAYS_IN_WEEK).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { day ->
                            if (day == null) {
                                Box(Modifier.weight(1f))
                            } else {
                                DayCell(day, day in chosen, day == today, shortDateLabel(day, today)) {
                                    chosen = if (day in chosen) chosen - day else chosen + day
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(chosen) }) { Text(stringResource(Res.string.schedule_calendar_done)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.schedule_calendar_cancel)) }
        },
    )
}

@Composable
private fun MonthHeader(month: LocalDate, onShift: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onShift(-1) }) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(Res.string.schedule_previous_month),
            )
        }
        Text(
            monthLabel(month),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { onShift(1) }) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(Res.string.schedule_next_month),
            )
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.DayCell(
    day: LocalDate,
    excluded: Boolean,
    isToday: Boolean,
    label: String,
    onToggle: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .weight(1f)
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(CircleShape)
            .background(if (excluded) AppTheme.semanticColors.negative else Color.Transparent)
            .border(1.dp, if (isToday) colors.primary else Color.Transparent, CircleShape)
            .toggleable(value = excluded, role = Role.Checkbox, onValueChange = { onToggle() })
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            day.day.toString(),
            style = MaterialTheme.typography.bodyMedium,
            color = if (excluded) colors.surface else colors.onSurface,
        )
    }
}
