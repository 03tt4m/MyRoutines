package it.matteopinna.myroutines.database.sync

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlin.time.Clock

private const val KEY = "sync.reset_seen"

/** Device-local memory of the last deletion of the cloud data, so each one warns this device once (ADR 0034). */
class CloudResetNotice internal constructor(
    private val database: MyRoutinesDatabase,
    private val clock: Clock,
) {
    fun seen(): Long? =
        database.appSettingQueries
            .selectValue(KEY)
            .executeAsOneOrNull()
            ?.toLongOrNull()

    fun mark(reset: Long) {
        database.appSettingQueries.upsert(KEY, reset.toString(), clock.now().toEpochMilliseconds())
    }
}
