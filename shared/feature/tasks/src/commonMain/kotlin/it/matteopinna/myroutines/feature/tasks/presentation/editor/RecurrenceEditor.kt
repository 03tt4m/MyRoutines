package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.DatePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.MissedOccurrences
import it.matteopinna.myroutines.feature.tasks.domain.MonthlyBy
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatAnchor
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.repeat_anchor
import it.matteopinna.myroutines.feature.tasks.resources.repeat_anchor_completion
import it.matteopinna.myroutines.feature.tasks.resources.repeat_anchor_hint_completion
import it.matteopinna.myroutines.feature.tasks.resources.repeat_anchor_hint_schedule
import it.matteopinna.myroutines.feature.tasks.resources.repeat_anchor_schedule
import it.matteopinna.myroutines.feature.tasks.resources.repeat_dialog_title
import it.matteopinna.myroutines.feature.tasks.resources.repeat_edit
import it.matteopinna.myroutines.feature.tasks.resources.repeat_end
import it.matteopinna.myroutines.feature.tasks.resources.repeat_end_count
import it.matteopinna.myroutines.feature.tasks.resources.repeat_end_count_suffix
import it.matteopinna.myroutines.feature.tasks.resources.repeat_end_date
import it.matteopinna.myroutines.feature.tasks.resources.repeat_end_never
import it.matteopinna.myroutines.feature.tasks.resources.repeat_every
import it.matteopinna.myroutines.feature.tasks.resources.repeat_horizon
import it.matteopinna.myroutines.feature.tasks.resources.repeat_horizon_days
import it.matteopinna.myroutines.feature.tasks.resources.repeat_horizon_hint
import it.matteopinna.myroutines.feature.tasks.resources.repeat_horizon_none
import it.matteopinna.myroutines.feature.tasks.resources.repeat_keep
import it.matteopinna.myroutines.feature.tasks.resources.repeat_keep_all
import it.matteopinna.myroutines.feature.tasks.resources.repeat_missed
import it.matteopinna.myroutines.feature.tasks.resources.repeat_missed_hint
import it.matteopinna.myroutines.feature.tasks.resources.repeat_missed_keep
import it.matteopinna.myroutines.feature.tasks.resources.repeat_missed_skip
import it.matteopinna.myroutines.feature.tasks.resources.repeat_monthly_day
import it.matteopinna.myroutines.feature.tasks.resources.repeat_monthly_last
import it.matteopinna.myroutines.feature.tasks.resources.repeat_monthly_last_f
import it.matteopinna.myroutines.feature.tasks.resources.repeat_monthly_on
import it.matteopinna.myroutines.feature.tasks.resources.repeat_monthly_weekday
import it.matteopinna.myroutines.feature.tasks.resources.repeat_monthly_weekday_f
import it.matteopinna.myroutines.feature.tasks.resources.repeat_more
import it.matteopinna.myroutines.feature.tasks.resources.repeat_none
import it.matteopinna.myroutines.feature.tasks.resources.repeat_on_days
import it.matteopinna.myroutines.feature.tasks.resources.repeat_ordinal_1
import it.matteopinna.myroutines.feature.tasks.resources.repeat_ordinal_2
import it.matteopinna.myroutines.feature.tasks.resources.repeat_ordinal_3
import it.matteopinna.myroutines.feature.tasks.resources.repeat_ordinal_4
import it.matteopinna.myroutines.feature.tasks.resources.repeat_ordinal_f_1
import it.matteopinna.myroutines.feature.tasks.resources.repeat_ordinal_f_2
import it.matteopinna.myroutines.feature.tasks.resources.repeat_ordinal_f_3
import it.matteopinna.myroutines.feature.tasks.resources.repeat_ordinal_f_4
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
import it.matteopinna.myroutines.feature.tasks.resources.repeat_unit_days
import it.matteopinna.myroutines.feature.tasks.resources.repeat_unit_months
import it.matteopinna.myroutines.feature.tasks.resources.repeat_unit_weeks
import it.matteopinna.myroutines.feature.tasks.resources.repeat_unit_years
import it.matteopinna.myroutines.feature.tasks.resources.save
import it.matteopinna.myroutines.feature.tasks.resources.weekday_1
import it.matteopinna.myroutines.feature.tasks.resources.weekday_2
import it.matteopinna.myroutines.feature.tasks.resources.weekday_3
import it.matteopinna.myroutines.feature.tasks.resources.weekday_4
import it.matteopinna.myroutines.feature.tasks.resources.weekday_5
import it.matteopinna.myroutines.feature.tasks.resources.weekday_6
import it.matteopinna.myroutines.feature.tasks.resources.weekday_7
import it.matteopinna.myroutines.feature.tasks.resources.weekday_short_1
import it.matteopinna.myroutines.feature.tasks.resources.weekday_short_2
import it.matteopinna.myroutines.feature.tasks.resources.weekday_short_3
import it.matteopinna.myroutines.feature.tasks.resources.weekday_short_4
import it.matteopinna.myroutines.feature.tasks.resources.weekday_short_5
import it.matteopinna.myroutines.feature.tasks.resources.weekday_short_6
import it.matteopinna.myroutines.feature.tasks.resources.weekday_short_7
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import org.jetbrains.compose.resources.StringResource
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

private enum class EndKind { NEVER, DATE, COUNT }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecurrenceDialog(
    initial: RecurrenceRule,
    start: LocalDate,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (RecurrenceRule) -> Unit,
) {
    var rule by remember { mutableStateOf(initial) }
    var intervalText by remember { mutableStateOf(initial.interval.toString()) }
    var countText by remember { mutableStateOf(initial.maxCount?.toString() ?: "10") }
    var end by remember {
        mutableStateOf(
            when {
                initial.until != null -> EndKind.DATE
                initial.maxCount != null -> EndKind.COUNT
                else -> EndKind.NEVER
            },
        )
    }
    var pickingUntil by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }

    fun result(): RecurrenceRule =
        rule.copy(
            interval = intervalText.toIntOrNull() ?: 0,
            until = rule.until.takeIf { end == EndKind.DATE },
            // The weekday choices are shown only for calendar rules and only those [start] allows.
            monthlyBy =
                rule.monthlyBy.takeIf {
                    rule.frequency == RepeatFrequency.MONTHLY &&
                        rule.anchor == RepeatAnchor.SCHEDULE &&
                        it in monthlyChoices(start)
                } ?: MonthlyBy.DAY,
            maxCount = countText.toIntOrNull().takeIf { end == EndKind.COUNT } ?: if (end == EndKind.COUNT) 0 else null,
        )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.repeat_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
                ) {
                    Text(stringResource(Res.string.repeat_every))
                    OutlinedTextField(
                        value = intervalText,
                        onValueChange = { text -> intervalText = text.filter(Char::isDigit).take(2) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(72.dp),
                    )
                }
                Segmented(
                    options = RepeatFrequency.entries,
                    selected = rule.frequency,
                    label = { stringResource(UNIT_NAMES.getValue(it)) },
                    onSelected = { rule = rule.copy(frequency = it) },
                )

                Labeled(stringResource(Res.string.repeat_anchor)) {
                    Segmented(
                        options = RepeatAnchor.entries,
                        selected = rule.anchor,
                        label = {
                            stringResource(
                                if (it ==
                                    RepeatAnchor.SCHEDULE
                                ) {
                                    Res.string.repeat_anchor_schedule
                                } else {
                                    Res.string.repeat_anchor_completion
                                },
                            )
                        },
                        onSelected = { rule = rule.copy(anchor = it) },
                    )
                    Hint(
                        stringResource(
                            if (rule.anchor == RepeatAnchor.SCHEDULE) {
                                Res.string.repeat_anchor_hint_schedule
                            } else {
                                Res.string.repeat_anchor_hint_completion
                            },
                        ),
                    )
                }

                if (rule.frequency == RepeatFrequency.WEEKLY && rule.anchor == RepeatAnchor.SCHEDULE) {
                    Labeled(stringResource(Res.string.repeat_on_days)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
                            DayOfWeek.entries.forEach { day ->
                                val selected = day in rule.effectiveDays(start)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val current = rule.effectiveDays(start)
                                        val next = if (selected) current - day else current + day
                                        // At least one day stays selected: an empty set would mean "the start weekday".
                                        if (next.isNotEmpty()) rule = rule.copy(days = next)
                                    },
                                    label = { Text(stringResource(WEEKDAY_SHORT.getValue(day))) },
                                )
                            }
                        }
                    }
                }

                if (rule.frequency == RepeatFrequency.MONTHLY && rule.anchor == RepeatAnchor.SCHEDULE) {
                    Labeled(stringResource(Res.string.repeat_monthly_on)) {
                        ChipChoice(
                            options = monthlyChoices(start),
                            selected = rule.monthlyBy,
                            label = { monthlyLabel(it, start) },
                            onSelected = { rule = rule.copy(monthlyBy = it) },
                        )
                    }
                }

                Labeled(stringResource(Res.string.repeat_end)) {
                    Segmented(
                        options = EndKind.entries,
                        selected = end,
                        label = {
                            stringResource(
                                when (it) {
                                    EndKind.NEVER -> Res.string.repeat_end_never
                                    EndKind.DATE -> Res.string.repeat_end_date
                                    EndKind.COUNT -> Res.string.repeat_end_count
                                },
                            )
                        },
                        onSelected = {
                            end = it
                            if (it == EndKind.DATE && rule.until == null) pickingUntil = true
                        },
                    )
                    when (end) {
                        EndKind.DATE -> {
                            TextButton(onClick = { pickingUntil = true }) {
                                Text(
                                    rule.until?.let { shortDateLabel(it, today) }
                                        ?: stringResource(Res.string.repeat_end_date),
                                )
                            }
                        }

                        EndKind.COUNT -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
                            ) {
                                OutlinedTextField(
                                    value = countText,
                                    onValueChange = { text -> countText = text.filter(Char::isDigit).take(3) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.width(88.dp),
                                )
                                Text(stringResource(Res.string.repeat_end_count_suffix))
                            }
                        }

                        EndKind.NEVER -> {}
                    }
                }

                TextButton(onClick = { showMore = !showMore }) {
                    Text(stringResource(Res.string.repeat_more))
                    Icon(
                        if (showMore) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                    )
                }
                if (showMore) {
                    if (rule.anchor == RepeatAnchor.SCHEDULE) {
                        Labeled(stringResource(Res.string.repeat_horizon)) {
                            ChipChoice(
                                options = HORIZON_CHOICES,
                                selected = rule.horizonDays,
                                label = {
                                    if (it ==
                                        0
                                    ) {
                                        stringResource(Res.string.repeat_horizon_none)
                                    } else {
                                        stringResource(Res.string.repeat_horizon_days, it)
                                    }
                                },
                                onSelected = { rule = rule.copy(horizonDays = it) },
                            )
                            Hint(stringResource(Res.string.repeat_horizon_hint))
                        }
                        Labeled(stringResource(Res.string.repeat_missed)) {
                            Segmented(
                                options = MissedOccurrences.entries,
                                selected = rule.missed,
                                label = {
                                    stringResource(
                                        if (it ==
                                            MissedOccurrences.KEEP
                                        ) {
                                            Res.string.repeat_missed_keep
                                        } else {
                                            Res.string.repeat_missed_skip
                                        },
                                    )
                                },
                                onSelected = { rule = rule.copy(missed = it) },
                            )
                            Hint(stringResource(Res.string.repeat_missed_hint))
                        }
                    }
                    Labeled(stringResource(Res.string.repeat_keep)) {
                        ChipChoice(
                            options = KEEP_CHOICES,
                            selected = rule.keepDays,
                            label = {
                                if (it ==
                                    null
                                ) {
                                    stringResource(Res.string.repeat_keep_all)
                                } else {
                                    stringResource(Res.string.repeat_horizon_days, it)
                                }
                            },
                            onSelected = { rule = rule.copy(keepDays = it) },
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(result()) }) { Text(stringResource(Res.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )

    if (pickingUntil) {
        DatePickDialog(
            initial = rule.until ?: maxOf(start, today),
            onDismiss = {
                pickingUntil = false
                if (rule.until == null) end = EndKind.NEVER
            },
            onConfirm = {
                rule = rule.copy(until = it)
                pickingUntil = false
            },
        )
    }
}

@Composable
private fun Labeled(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        content()
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun <T> Segmented(options: List<T>, selected: T, label: @Composable (T) -> String, onSelected: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelected(option) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                label = { Text(label(option), maxLines = 1) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipChoice(options: List<T>, selected: T, label: @Composable (T) -> String, onSelected: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        options.forEach { option ->
            FilterChip(selected = option == selected, onClick = { onSelected(option) }, label = { Text(label(option)) })
        }
    }
}

/** The day number, the same weekday of the same week (up to the fourth) and, in the last week, the last one. */
private fun monthlyChoices(start: LocalDate): List<MonthlyBy> =
    buildList {
        add(MonthlyBy.DAY)
        if (RecurrenceRule.weekOfMonth(start) <= ORDINALS.size) add(MonthlyBy.WEEKDAY)
        if (RecurrenceRule.isLastWeekOfMonth(start)) add(MonthlyBy.LAST_WEEKDAY)
    }

/** "Il giorno 14", "Il secondo giovedì", "L'ultima domenica": domenica is the only feminine weekday. */
@Composable
private fun monthlyLabel(by: MonthlyBy, start: LocalDate): String {
    val day = stringResource(WEEKDAY_NAMES.getValue(start.dayOfWeek))
    val feminine = start.dayOfWeek == DayOfWeek.SUNDAY
    return when (by) {
        MonthlyBy.DAY -> {
            stringResource(Res.string.repeat_monthly_day, start.day)
        }

        MonthlyBy.WEEKDAY -> {
            val index = (RecurrenceRule.weekOfMonth(start) - 1).coerceAtMost(ORDINALS.lastIndex)
            val ordinal = stringResource(if (feminine) ORDINALS_F[index] else ORDINALS[index])
            stringResource(
                if (feminine) Res.string.repeat_monthly_weekday_f else Res.string.repeat_monthly_weekday,
                ordinal,
                day,
            )
        }

        MonthlyBy.LAST_WEEKDAY -> {
            stringResource(if (feminine) Res.string.repeat_monthly_last_f else Res.string.repeat_monthly_last, day)
        }
    }
}

private val ORDINALS =
    listOf(
        Res.string.repeat_ordinal_1,
        Res.string.repeat_ordinal_2,
        Res.string.repeat_ordinal_3,
        Res.string.repeat_ordinal_4,
    )
private val ORDINALS_F =
    listOf(
        Res.string.repeat_ordinal_f_1,
        Res.string.repeat_ordinal_f_2,
        Res.string.repeat_ordinal_f_3,
        Res.string.repeat_ordinal_f_4,
    )

private val HORIZON_CHOICES = listOf(0, 7, 14, 30)
private val KEEP_CHOICES = listOf(null, 30, 90, 365)

private val UNIT_NAMES: Map<RepeatFrequency, StringResource> =
    mapOf(
        RepeatFrequency.DAILY to Res.string.repeat_unit_days,
        RepeatFrequency.WEEKLY to Res.string.repeat_unit_weeks,
        RepeatFrequency.MONTHLY to Res.string.repeat_unit_months,
        RepeatFrequency.YEARLY to Res.string.repeat_unit_years,
    )

private val WEEKDAY_SHORT: Map<DayOfWeek, StringResource> =
    mapOf(
        DayOfWeek.MONDAY to Res.string.weekday_short_1,
        DayOfWeek.TUESDAY to Res.string.weekday_short_2,
        DayOfWeek.WEDNESDAY to Res.string.weekday_short_3,
        DayOfWeek.THURSDAY to Res.string.weekday_short_4,
        DayOfWeek.FRIDAY to Res.string.weekday_short_5,
        DayOfWeek.SATURDAY to Res.string.weekday_short_6,
        DayOfWeek.SUNDAY to Res.string.weekday_short_7,
    )

private val WEEKDAY_NAMES: Map<DayOfWeek, StringResource> =
    mapOf(
        DayOfWeek.MONDAY to Res.string.weekday_1,
        DayOfWeek.TUESDAY to Res.string.weekday_2,
        DayOfWeek.WEDNESDAY to Res.string.weekday_3,
        DayOfWeek.THURSDAY to Res.string.weekday_4,
        DayOfWeek.FRIDAY to Res.string.weekday_5,
        DayOfWeek.SATURDAY to Res.string.weekday_6,
        DayOfWeek.SUNDAY to Res.string.weekday_7,
    )
