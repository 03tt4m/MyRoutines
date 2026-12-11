package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.repeat_end
import it.matteopinna.myroutines.feature.tasks.resources.repeat_end_count
import it.matteopinna.myroutines.feature.tasks.resources.repeat_end_count_suffix
import it.matteopinna.myroutines.feature.tasks.resources.repeat_end_date
import it.matteopinna.myroutines.feature.tasks.resources.repeat_end_never
import it.matteopinna.myroutines.feature.tasks.resources.repeat_on_days
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WeekdaysSection(
    rule: RecurrenceRule,
    start: LocalDate,
    onRule: (RecurrenceRule) -> Unit,
) {
    Labeled(stringResource(Res.string.repeat_on_days)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
            DayOfWeek.entries.forEach { day ->
                val selected = day in rule.effectiveDays(start)
                FilterChip(
                    shape = MaterialTheme.shapes.small,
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
internal fun EndSection(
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
