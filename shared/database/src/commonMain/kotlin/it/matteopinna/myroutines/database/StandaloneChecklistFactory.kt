package it.matteopinna.myroutines.database

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.id.IdGenerator
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

/** Factory: creates a [StandaloneChecklistRepository] backed by SQLDelight. */
fun standaloneChecklistRepository(
    database: MyRoutinesDatabase,
    outbox: SyncOutbox,
    ids: IdGenerator,
    dispatchers: AppDispatchers,
    clock: Clock,
): StandaloneChecklistRepository =
    SqlStandaloneChecklistRepository(database, outbox, ids, dispatchers, clock)

/** First day of the period [today] belongs to: today itself, or the Monday of its week. */
internal fun periodStartDay(today: LocalDate, reset: ChecklistReset): Long =
    when (reset) {
        ChecklistReset.WEEKLY -> today.toEpochDays() - (today.dayOfWeek.ordinal)
        else -> today.toEpochDays()
    }
