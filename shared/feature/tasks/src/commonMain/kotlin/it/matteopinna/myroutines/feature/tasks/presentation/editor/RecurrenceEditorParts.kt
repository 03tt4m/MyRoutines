package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.MonthlyBy
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.repeat_monthly_day
import it.matteopinna.myroutines.feature.tasks.resources.repeat_monthly_last
import it.matteopinna.myroutines.feature.tasks.resources.repeat_monthly_last_f
import it.matteopinna.myroutines.feature.tasks.resources.repeat_monthly_weekday
import it.matteopinna.myroutines.feature.tasks.resources.repeat_monthly_weekday_f
import it.matteopinna.myroutines.feature.tasks.resources.repeat_ordinal_1
import it.matteopinna.myroutines.feature.tasks.resources.repeat_ordinal_2
import it.matteopinna.myroutines.feature.tasks.resources.repeat_ordinal_3
import it.matteopinna.myroutines.feature.tasks.resources.repeat_ordinal_4
import it.matteopinna.myroutines.feature.tasks.resources.repeat_ordinal_f_1
import it.matteopinna.myroutines.feature.tasks.resources.repeat_ordinal_f_2
import it.matteopinna.myroutines.feature.tasks.resources.repeat_ordinal_f_3
import it.matteopinna.myroutines.feature.tasks.resources.repeat_ordinal_f_4
import it.matteopinna.myroutines.feature.tasks.resources.repeat_unit_days
import it.matteopinna.myroutines.feature.tasks.resources.repeat_unit_months
import it.matteopinna.myroutines.feature.tasks.resources.repeat_unit_weeks
import it.matteopinna.myroutines.feature.tasks.resources.repeat_unit_years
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
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// Small parts and labels shared by the repetition dialog.

@Composable
internal fun Labeled(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        content()
    }
}

@Composable
internal fun RecurrenceHint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun <T> Segmented(options: List<T>, selected: T, label: @Composable (T) -> String, onSelected: (T) -> Unit) {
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
internal fun <T> ChipChoice(options: List<T>, selected: T, label: @Composable (T) -> String, onSelected: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        options.forEach { option ->
            FilterChip(selected = option == selected, onClick = { onSelected(option) }, label = { Text(label(option)) })
        }
    }
}

/** The day number, the same weekday of the same week (up to the fourth) and, in the last week, the last one. */
internal fun monthlyChoices(start: LocalDate): List<MonthlyBy> =
    buildList {
        add(MonthlyBy.DAY)
        if (RecurrenceRule.weekOfMonth(start) <= ORDINALS.size) add(MonthlyBy.WEEKDAY)
        if (RecurrenceRule.isLastWeekOfMonth(start)) add(MonthlyBy.LAST_WEEKDAY)
    }

/** "Il giorno 14", "Il secondo giovedì", "L'ultima domenica": domenica is the only feminine weekday. */
@Composable
internal fun monthlyLabel(by: MonthlyBy, start: LocalDate): String {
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

internal val HORIZON_CHOICES = listOf(0, 7, 14, 30)
internal val KEEP_CHOICES = listOf(null, 30, 90, 365)

internal val UNIT_NAMES: Map<RepeatFrequency, StringResource> =
    mapOf(
        RepeatFrequency.DAILY to Res.string.repeat_unit_days,
        RepeatFrequency.WEEKLY to Res.string.repeat_unit_weeks,
        RepeatFrequency.MONTHLY to Res.string.repeat_unit_months,
        RepeatFrequency.YEARLY to Res.string.repeat_unit_years,
    )

internal val WEEKDAY_SHORT: Map<DayOfWeek, StringResource> =
    mapOf(
        DayOfWeek.MONDAY to Res.string.weekday_short_1,
        DayOfWeek.TUESDAY to Res.string.weekday_short_2,
        DayOfWeek.WEDNESDAY to Res.string.weekday_short_3,
        DayOfWeek.THURSDAY to Res.string.weekday_short_4,
        DayOfWeek.FRIDAY to Res.string.weekday_short_5,
        DayOfWeek.SATURDAY to Res.string.weekday_short_6,
        DayOfWeek.SUNDAY to Res.string.weekday_short_7,
    )

internal val WEEKDAY_NAMES: Map<DayOfWeek, StringResource> =
    mapOf(
        DayOfWeek.MONDAY to Res.string.weekday_1,
        DayOfWeek.TUESDAY to Res.string.weekday_2,
        DayOfWeek.WEDNESDAY to Res.string.weekday_3,
        DayOfWeek.THURSDAY to Res.string.weekday_4,
        DayOfWeek.FRIDAY to Res.string.weekday_5,
        DayOfWeek.SATURDAY to Res.string.weekday_6,
        DayOfWeek.SUNDAY to Res.string.weekday_7,
    )
