package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.database.ledger.LedgerEntry
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlin.time.Duration

/** A done goal block counts once for its goal in the Activity Ledger. Runs inside the caller's transaction. */
internal class GoalBlockLogger(
    private val database: MyRoutinesDatabase,
    private val ledger: ActivityLedger,
    private val zones: ZoneProvider,
) {
    fun log(id: String, occurrence: LocalDate) {
        val events = database.calendarEventQueries
        val event = events.selectById(id).executeAsOneOrNull()?.toDomain(zones) ?: error("Event $id not found")
        val goalId = event.goalId ?: error("Event $id is not a goal block")
        val startTime = event.startTime ?: error("Event $id has no time")
        val endTime = event.endTime ?: error("Event $id has no time")
        val start = occurrence.atTime(startTime).toInstant(event.timeZone)
        val end = occurrence.plus(event.spanDays, DateTimeUnit.DAY).atTime(endTime).toInstant(event.timeZone)
        if (end <= start) return
        if (database.activityEntryQueries.countForGoalAt(goalId, start.toEpochMilliseconds()).executeAsOne() > 0) {
            return
        }
        ledger.insert(
            LedgerEntry(
                source = "MANUAL",
                title = event.title,
                startedAt = start,
                endedAt = end,
                duration = end - start,
                pause = Duration.ZERO,
                outcome = "COMPLETED",
                goalId = goalId,
            ),
        )
    }
}
