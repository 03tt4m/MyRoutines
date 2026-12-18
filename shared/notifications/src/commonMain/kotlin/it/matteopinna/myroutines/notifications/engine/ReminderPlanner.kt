package it.matteopinna.myroutines.notifications.engine

import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.notifications.data.ReminderSettings
import it.matteopinna.myroutines.notifications.domain.AutoReminderSource
import it.matteopinna.myroutines.notifications.domain.AutoRules
import it.matteopinna.myroutines.notifications.domain.DueReminder
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderSource
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import it.matteopinna.myroutines.notifications.domain.schedule
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Works out which reminders ring in a window, from the hand-set ones, the automatic rules and the items. */
internal class ReminderPlanner(
    private val reminders: ReminderRepository,
    private val sources: List<ReminderSource>,
    private val autoSources: List<AutoReminderSource>,
    private val settings: ReminderSettings,
    private val zones: ZoneProvider,
) {
    fun source(type: ReminderTargetType): ReminderSource? = sources.firstOrNull { it.type == type }

    suspend fun plan(from: Instant, to: Instant, defaultMinute: Int): List<DueReminder> {
        val zone = zones.current()
        val all = reminders.observeAll().first()
        // A repetition rings after its reminder: anchors that old still matter.
        val longestChain = all.maxOfOrNull { it.spec.repeat?.let { r -> r.everyMinutes * r.times } ?: 0 } ?: 0
        val firstDay = (from - longestChain.minutes).toLocalDateTime(zone).date.minus(1, DateTimeUnit.DAY)
        // A reminder rings up to a week before its anchor: look that far ahead for anchors.
        val lastDay =
            (to + ReminderSpec.MAX_OFFSET_MINUTES.minutes)
                .toLocalDateTime(zone)
                .date
                .plus(1, DateTimeUnit.DAY)
        val handSet = all.mapTo(mutableSetOf()) { it.target.id }
        val rules = settings.autoRules()
        val auto =
            if (rules.isEmpty()) {
                emptyList()
            } else {
                autoSources
                    .flatMap {
                        it.candidates(
                            firstDay,
                            lastDay,
                        )
                    }.filter { rules[it.group].orEmpty().isNotEmpty() }
            }
        val own =
            all.groupBy { it.target.type }.mapValues { (type, list) ->
                source(type)?.occurrences(list.mapTo(mutableSetOf()) { it.target.id }, firstDay, lastDay).orEmpty()
            }
        val occurrences =
            (own.keys + auto.map { it.type }).associateWith { type ->
                own[type].orEmpty() + auto.filter { it.type == type }.map { it.occurrence }
            }
        val automatic = AutoRules.remindersFor(rules, auto, handSet)
        return schedule(all + automatic, occurrences, defaultMinute).filter { it.dueAt >= from && it.dueAt <= to }
    }
}
