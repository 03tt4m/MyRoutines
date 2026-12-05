package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.rule.RuleNodeCodec
import it.matteopinna.myroutines.database.Task_recurrence
import it.matteopinna.myroutines.feature.tasks.domain.MissedOccurrences
import it.matteopinna.myroutines.feature.tasks.domain.MonthlyBy
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatAnchor
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.domain.daysFromMask
import it.matteopinna.myroutines.feature.tasks.domain.toMask
import kotlinx.datetime.LocalDate

internal fun Task_recurrence.toRule(): RecurrenceRule =
    RecurrenceRule(
        frequency = RepeatFrequency.fromStorage(frequency),
        interval = interval.toInt(),
        days = daysFromMask(days and WEEKDAY_BITS),
        anchor = RepeatAnchor.fromStorage(anchor),
        until = until_date?.let(LocalDate::parse),
        maxCount = max_count?.toInt(),
        horizonDays = horizon_days.toInt(),
        missed = MissedOccurrences.fromStorage(missed),
        keepDays = keep_days?.toInt(),
        monthlyBy =
            when {
                frequency != RepeatFrequency.MONTHLY.name -> MonthlyBy.DAY
                days and MONTHLY_LAST_WEEKDAY != 0L -> MonthlyBy.LAST_WEEKDAY
                days and MONTHLY_WEEKDAY != 0L -> MonthlyBy.WEEKDAY
                else -> MonthlyBy.DAY
            },
        condition = RuleNodeCodec.decode(condition),
    )

// task_recurrence.days keeps the weekday bitmask in its low 7 bits; monthly rules mark how they pick the day
// with two higher bits, so no column was needed (older rows never set them).
private const val WEEKDAY_BITS = 0x7FL

private const val MONTHLY_WEEKDAY = 0x80L

private const val MONTHLY_LAST_WEEKDAY = 0x100L

internal fun RecurrenceRule.storedDays(): Long =
    days.toMask() or
        when {
            frequency != RepeatFrequency.MONTHLY -> 0L
            monthlyBy == MonthlyBy.WEEKDAY -> MONTHLY_WEEKDAY
            monthlyBy == MonthlyBy.LAST_WEEKDAY -> MONTHLY_LAST_WEEKDAY
            else -> 0L
        }
