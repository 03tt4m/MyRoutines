package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.DatePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.MissedOccurrences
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
import it.matteopinna.myroutines.feature.tasks.resources.repeat_monthly_on
import it.matteopinna.myroutines.feature.tasks.resources.repeat_more
import it.matteopinna.myroutines.feature.tasks.resources.repeat_on_days
import it.matteopinna.myroutines.feature.tasks.resources.save
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RecurrenceDialog(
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.repeat_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                IntervalSection(rule, intervalText, onInterval = { intervalText = it }, onRule = { rule = it })

                AnchorSection(rule, onRule = { rule = it })

                if (rule.frequency == RepeatFrequency.WEEKLY && rule.anchor == RepeatAnchor.SCHEDULE) {
                    WeekdaysSection(rule, start, onRule = { rule = it })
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

                EndSection(
                    rule,
                    end,
                    countText,
                    today,
                    onEnd = { end = it },
                    onCount = { countText = it },
                    onPickUntil = { pickingUntil = true },
                )

                MoreSection(rule, showMore, onToggle = { showMore = !showMore }, onRule = { rule = it })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(ruleFromForm(rule, intervalText, countText, end, start))
            }) { Text(stringResource(Res.string.save)) }
        },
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

/** "Ogni N" and the unit. */
@Composable
private fun IntervalSection(
    rule: RecurrenceRule,
    intervalText: String,
    onInterval: (String) -> Unit,
    onRule: (RecurrenceRule) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
    ) {
        Text(stringResource(Res.string.repeat_every))
        OutlinedTextField(
            value = intervalText,
            onValueChange = { text -> onInterval(text.filter(Char::isDigit).take(2)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.width(72.dp),
        )
    }
    Segmented(
        options = RepeatFrequency.entries,
        selected = rule.frequency,
        label = { stringResource(UNIT_NAMES.getValue(it)) },
        onSelected = { onRule(rule.copy(frequency = it)) },
    )
}

@Composable
private fun AnchorSection(
    rule: RecurrenceRule,
    onRule: (RecurrenceRule) -> Unit,
) {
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
            onSelected = { onRule(rule.copy(anchor = it)) },
        )
        RecurrenceHint(
            stringResource(
                if (rule.anchor == RepeatAnchor.SCHEDULE) {
                    Res.string.repeat_anchor_hint_schedule
                } else {
                    Res.string.repeat_anchor_hint_completion
                },
            ),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeekdaysSection(
    rule: RecurrenceRule,
    start: LocalDate,
    onRule: (RecurrenceRule) -> Unit,
) {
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
                        if (next.isNotEmpty()) onRule(rule.copy(days = next))
                    },
                    label = { Text(stringResource(WEEKDAY_SHORT.getValue(day))) },
                )
            }
        }
    }
}

@Composable
private fun EndSection(
    rule: RecurrenceRule,
    end: EndKind,
    countText: String,
    today: LocalDate,
    onEnd: (EndKind) -> Unit,
    onCount: (String) -> Unit,
    onPickUntil: () -> Unit,
) {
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
                onEnd(it)
                if (it == EndKind.DATE && rule.until == null) onPickUntil()
            },
        )
        when (end) {
            EndKind.DATE -> {
                TextButton(onClick = onPickUntil) {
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
                        onValueChange = { text -> onCount(text.filter(Char::isDigit).take(3)) },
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
}

/** The less common choices, folded until asked for. */
@Composable
private fun MoreSection(
    rule: RecurrenceRule,
    showMore: Boolean,
    onToggle: () -> Unit,
    onRule: (RecurrenceRule) -> Unit,
) {
    TextButton(onClick = onToggle) {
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
                    onSelected = { onRule(rule.copy(horizonDays = it)) },
                )
                RecurrenceHint(stringResource(Res.string.repeat_horizon_hint))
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
                    onSelected = { onRule(rule.copy(missed = it)) },
                )
                RecurrenceHint(stringResource(Res.string.repeat_missed_hint))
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
                onSelected = { onRule(rule.copy(keepDays = it)) },
            )
        }
    }
}
