package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.error.map
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.localDate
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.tasks.domain.OverduePolicy
import kotlinx.coroutines.delay
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Daily upkeep of tasks, at app start and after each midnight: repeating tasks get their new occurrences,
 * missed ones are skipped where the series says so, and with [OverduePolicy.AUTO] flexible deadlines move to today.
 */
class TaskMaintenance internal constructor(
    private val database: MyRoutinesDatabase,
    private val recurrences: TaskRecurrences,
    private val tasks: SqlTaskRepository,
    private val settings: OverdueSettings,
    private val reminders: ReminderCopier,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val dispatchers: AppDispatchers,
) {
    suspend fun run(): Outcome<Unit> {
        val policy = settings.current()
        val today = clock.today(zones.current())
        val outcome =
            database.write(dispatchers) {
                val created = recurrences.maintainAll(today)
                if (policy == OverduePolicy.AUTO) {
                    database.taskQueries
                        .selectOverdue(today.toString())
                        .executeAsList()
                        .filter { it.hard_deadline == 0L }
                        .forEach { rescheduleWithin(database, tasks, it.id, today, clock) }
                }
                created
            }
        return outcome.map { created -> created.forEach { reminders.copy(it.templateId, it.id) } }
    }

    /** Runs now and then shortly after every local midnight, for as long as the caller's scope lives. */
    suspend fun runDaily() {
        while (true) {
            run()
            delay(untilNextRun(clock.now(), zones.current()))
        }
    }
}

private val AFTER_MIDNIGHT = 1.minutes

/** From [now] to shortly after the next midnight of [zone]; a day of daylight saving change lasts 23 or 25 hours. */
internal fun untilNextRun(
    now: Instant,
    zone: TimeZone,
): Duration = now.localDate(zone).plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone) - now + AFTER_MIDNIGHT
