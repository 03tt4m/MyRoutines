package it.matteopinna.myroutines.automation.engine

import it.matteopinna.myroutines.automation.domain.AutomationRule
import it.matteopinna.myroutines.automation.domain.TriggerType
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** Something that happened and can start a rule; [key] is the same however many times it is looked at. */
internal data class AutomationEvent(
    val key: String,
    val title: String,
)

/** Finds the events of a rule in a stretch of time, from the tables the features write (ADR 0023). */
internal class AutomationEvents(
    database: MyRoutinesDatabase,
    private val zones: ZoneProvider,
) {
    private val queries = database.automationEventQueries

    fun between(rule: AutomationRule, from: Instant, to: Instant): List<AutomationEvent> {
        val low = from.toEpochMilliseconds()
        val high = to.toEpochMilliseconds()
        return when (rule.trigger.type) {
            TriggerType.AT_TIME -> {
                timesBetween(
                    rule,
                    from,
                    to,
                ).map { AutomationEvent("time:${it.toLocalDateTime(zones.current()).date}", rule.name) }
            }

            TriggerType.TASK_COMPLETED -> {
                queries
                    .selectTasksCompleted(low, high)
                    .executeAsList()
                    .filter { rule.trigger.targetId.isEmpty() || it.template_id == rule.trigger.targetId }
                    .map { AutomationEvent("task:${it.id}@${it.completed_at}", it.title) }
            }

            TriggerType.ROUTINE_COMPLETED -> {
                queries
                    .selectRoutinesCompleted(low, high)
                    .executeAsList()
                    .filter { rule.trigger.targetId.isEmpty() || it.routine_id == rule.trigger.targetId }
                    .map { AutomationEvent("routine:${it.id}", it.title) }
            }

            TriggerType.TIMER_FINISHED -> {
                queries.selectTimersFinished(low, high).executeAsList().map {
                    AutomationEvent("timer:${it.id}", it.title)
                }
            }
        }
    }

    /** When an [TriggerType.AT_TIME] rule rings after [after], within a week. */
    fun nextTime(rule: AutomationRule, after: Instant): Instant? =
        timesBetween(rule, after, after.plusDays(WEEK_DAYS)).firstOrNull { it > after }

    private fun timesBetween(rule: AutomationRule, from: Instant, to: Instant): List<Instant> {
        val minute = rule.trigger.minute ?: return emptyList()
        val zone = zones.current()
        val time = LocalTime(minute / MINUTES_PER_HOUR, minute % MINUTES_PER_HOUR)
        var day: LocalDate = from.toLocalDateTime(zone).date
        val last = to.toLocalDateTime(zone).date
        val found = mutableListOf<Instant>()
        while (day <= last) {
            val at = LocalDateTime(day, time).toInstant(zone)
            if (day.dayOfWeek in rule.trigger.days && at > from && at <= to) found += at
            day = day.plus(1, DateTimeUnit.DAY)
        }
        return found
    }

    private fun Instant.plusDays(days: Int): Instant = this + (days * HOURS_PER_DAY).hours

    private companion object {
        const val MINUTES_PER_HOUR = 60
        const val HOURS_PER_DAY = 24
        const val WEEK_DAYS = 7
    }
}
