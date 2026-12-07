package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.feature.tasks.domain.MissedOccurrences
import it.matteopinna.myroutines.feature.tasks.domain.MonthlyBy
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatAnchor
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import kotlinx.datetime.DayOfWeek
import kotlinx.serialization.Serializable

@Serializable
internal data class RuleBlueprint(
    val frequency: String,
    val interval: Int = 1,
    val days: List<String> = emptyList(),
    val anchor: String = RepeatAnchor.SCHEDULE.name,
    val maxCount: Int? = null,
    val horizonDays: Int = 0,
    val missed: String = MissedOccurrences.KEEP.name,
    val keepDays: Int? = null,
    val monthlyBy: String = MonthlyBy.DAY.name,
) {
    /** The end date is not kept: a template used later would end before it starts. */
    fun toRule(): RecurrenceRule =
        RecurrenceRule(
            frequency = RepeatFrequency.fromStorage(frequency),
            interval = interval,
            days = days.mapNotNull { day -> DayOfWeek.entries.firstOrNull { it.name == day } }.toSet(),
            anchor = RepeatAnchor.fromStorage(anchor),
            maxCount = maxCount,
            horizonDays = horizonDays,
            missed = MissedOccurrences.fromStorage(missed),
            keepDays = keepDays,
            monthlyBy = MonthlyBy.entries.firstOrNull { it.name == monthlyBy } ?: MonthlyBy.DAY,
        )

    companion object {
        fun of(rule: RecurrenceRule) =
            RuleBlueprint(
                frequency = rule.frequency.name,
                interval = rule.interval,
                days = rule.days.map { it.name }.sorted(),
                anchor = rule.anchor.name,
                maxCount = rule.maxCount,
                horizonDays = rule.horizonDays,
                missed = rule.missed.name,
                keepDays = rule.keepDays,
                monthlyBy = rule.monthlyBy.name,
            )
    }
}
