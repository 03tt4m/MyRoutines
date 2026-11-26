package it.matteopinna.myroutines.feature.routines.data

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
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus

/**
 * The days a routine is planned on, at its preferred time. A day that already has a run (done,
 * running or skipped) does not ring: there is nothing left to remind.
 */
internal class RoutineReminderSource(
    private val routines: RoutineRepository,
    private val runs: RunRepository,
) : ReminderSource {
    override val type = ReminderTargetType.ROUTINE

    override fun observeChanges(): Flow<Unit> = merge(routines.observeAll().map { }, runs.observeActive().map { })

    override suspend fun occurrences(ids: Set<String>, from: LocalDate, to: LocalDate): List<AnchorOccurrence> {
        val zone = TimeZone.currentSystemDefault()
        val wanted = routines.observeAll().first().filter { it.id in ids && it.days.isNotEmpty() }
        if (wanted.isEmpty()) return emptyList()
        val handled = runs.observeSince(from).first().mapTo(mutableSetOf()) { it.routineId to it.day }
        return generateSequence(from) { it.plus(1, DateTimeUnit.DAY) }
            .takeWhile { it <= to }
            .flatMap { day ->
                wanted
                    .asSequence()
                    .filter { it.isPlannedOn(day.dayOfWeek) && (it.id to day) !in handled }
                    .map { AnchorOccurrence(it.id, ReminderAnchor.START, day, it.preferredTime, zone, it.title) }
            }.toList()
    }
}
