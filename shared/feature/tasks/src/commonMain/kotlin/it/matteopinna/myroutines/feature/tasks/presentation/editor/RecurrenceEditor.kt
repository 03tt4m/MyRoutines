package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.MonthlyBy
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatAnchor
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.repeat_edit
import it.matteopinna.myroutines.feature.tasks.resources.repeat_none
import it.matteopinna.myroutines.feature.tasks.resources.repeat_set
import it.matteopinna.myroutines.feature.tasks.resources.repeat_skip
import it.matteopinna.myroutines.feature.tasks.resources.repeat_stop
import it.matteopinna.myroutines.feature.tasks.resources.repeat_subtasks_hint
import it.matteopinna.myroutines.feature.tasks.resources.repeat_summary_after_completion
import it.matteopinna.myroutines.feature.tasks.resources.repeat_summary_count
import it.matteopinna.myroutines.feature.tasks.resources.repeat_summary_daily
import it.matteopinna.myroutines.feature.tasks.resources.repeat_summary_days
import it.matteopinna.myroutines.feature.tasks.resources.repeat_summary_monthly
import it.matteopinna.myroutines.feature.tasks.resources.repeat_summary_months
import it.matteopinna.myroutines.feature.tasks.resources.repeat_summary_until
import it.matteopinna.myroutines.feature.tasks.resources.repeat_summary_weekly
import it.matteopinna.myroutines.feature.tasks.resources.repeat_summary_weeks
import it.matteopinna.myroutines.feature.tasks.resources.repeat_summary_yearly
import it.matteopinna.myroutines.feature.tasks.resources.repeat_summary_years
import it.matteopinna.myroutines.feature.tasks.resources.repeat_title
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import org.jetbrains.compose.resources.stringResource

/** The "Ripetizione" card of the editor: what the rule is, and the actions on this occurrence. */
@Composable
internal fun RepeatSection(
    rule: RecurrenceRule?,
    isSubtask: Boolean,
    isOpen: Boolean,
    today: LocalDate,
    start: LocalDate,
    onSave: (RecurrenceRule, onSaved: () -> Unit) -> Unit,
    onSkip: () -> Unit,
    onStop: () -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    EditorCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(stringResource(Res.string.repeat_title), style = MaterialTheme.typography.bodyLarge)
                Text(
                    if (isSubtask) {
                        stringResource(
                            Res.string.repeat_subtasks_hint,
                        )
                    } else {
                        recurrenceSummary(rule, start, today)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!isSubtask) {
                TextButton(onClick = { editing = true }) {
                    Text(stringResource(if (rule == null) Res.string.repeat_set else Res.string.repeat_edit))
                }
            }
        }
        if (rule != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                if (isOpen) OutlinedButton(onClick = onSkip) { Text(stringResource(Res.string.repeat_skip)) }
                TextButton(onClick = onStop) { Text(stringResource(Res.string.repeat_stop)) }
            }
        }
    }
    if (editing) {
        RecurrenceDialog(
            initial = rule ?: RecurrenceRule(days = setOf(start.dayOfWeek)),
            start = start,
            today = today,
            onDismiss = { editing = false },
            onSave = { onSave(it) { editing = false } },
        )
    }
}

@Composable
internal fun recurrenceSummary(rule: RecurrenceRule?, start: LocalDate, today: LocalDate): String {
    if (rule == null) return stringResource(Res.string.repeat_none)
    val n = rule.interval
    val base =
        when (rule.frequency) {
            RepeatFrequency.DAILY -> {
                if (n ==
                    1
                ) {
                    stringResource(Res.string.repeat_summary_daily)
                } else {
                    stringResource(Res.string.repeat_summary_days, n)
                }
            }

            RepeatFrequency.WEEKLY -> {
                if (n ==
                    1
                ) {
                    stringResource(Res.string.repeat_summary_weekly)
                } else {
                    stringResource(Res.string.repeat_summary_weeks, n)
                }
            }

            RepeatFrequency.MONTHLY -> {
                if (n ==
                    1
                ) {
                    stringResource(Res.string.repeat_summary_monthly)
                } else {
                    stringResource(Res.string.repeat_summary_months, n)
                }
            }

            RepeatFrequency.YEARLY -> {
                if (n ==
                    1
                ) {
                    stringResource(Res.string.repeat_summary_yearly)
                } else {
                    stringResource(Res.string.repeat_summary_years, n)
                }
            }
        }
    val parts = mutableListOf(base)
    if (rule.frequency == RepeatFrequency.WEEKLY && rule.anchor == RepeatAnchor.SCHEDULE && rule.days.isNotEmpty()) {
        parts +=
            rule.days
                .sortedBy { it.isoDayNumber }
                .map { stringResource(WEEKDAY_NAMES.getValue(it)) }
                .joinToString(", ")
    }
    if (rule.frequency == RepeatFrequency.MONTHLY && rule.monthlyBy != MonthlyBy.DAY) {
        parts += monthlyLabel(rule.monthlyBy, start).replaceFirstChar(Char::lowercase)
    }
    if (rule.anchor == RepeatAnchor.COMPLETION) parts += stringResource(Res.string.repeat_summary_after_completion)
    rule.until?.let { parts += stringResource(Res.string.repeat_summary_until, shortDateLabel(it, today)) }
    rule.maxCount?.let { parts += stringResource(Res.string.repeat_summary_count, it) }
    return parts.joinToString(", ")
}
