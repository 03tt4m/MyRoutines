package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.core.rule.RuleContext
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.feature.routines.domain.RoutineRepository
import it.matteopinna.myroutines.feature.routines.domain.RunRepository
import it.matteopinna.myroutines.notifications.domain.AnchorOccurrence
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderSource
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * The days a routine is due (schedule or a firing trigger), at its preferred time. A day that already has
 * a run (done, running or skipped) does not ring: there is nothing left to remind.
 */
internal class RoutineReminderSource(
    private val routines: RoutineRepository,
    private val runs: RunRepository,
    private val clock: Clock,
    private val zones: ZoneProvider,
) : ReminderSource {
    override val type = ReminderTargetType.ROUTINE

    override fun observeChanges(): Flow<Unit> = merge(routines.observeAll().map { }, runs.observeActive().map { })

    override suspend fun occurrences(ids: Set<String>, from: LocalDate, to: LocalDate): List<AnchorOccurrence> {
        val zone = zones.current()
        val wanted = routines.observeAll().first().filter { it.id in ids }
        if (wanted.isEmpty()) return emptyList()
        val handled = runs.observeSince(from).first().mapTo(mutableSetOf()) { it.routineId to it.day }
        val now = clock.now().toLocalDateTime(zone).time
        return generateSequence(from) { it.plus(1, DateTimeUnit.DAY) }
            .takeWhile { it <= to }
            .flatMap { day ->
                val completed =
                    handled.mapNotNullTo(mutableSetOf()) { (id, runDay) ->
                        id.takeIf {
                            runDay ==
                                day
                        }
                    }
                val context = RuleContext(now = now, completed = completed)
                wanted
                    .asSequence()
                    .filter { routine ->
                        routine.isDueOn(day, context) && (routine.id to day) !in handled
                    }.map { AnchorOccurrence(it.id, ReminderAnchor.START, day, it.preferredTime, zone, it.title) }
            }.toList()
    }
}
