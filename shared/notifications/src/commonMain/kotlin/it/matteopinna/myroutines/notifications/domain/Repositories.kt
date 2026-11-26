package it.matteopinna.myroutines.notifications.domain

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.Flow

interface ReminderRepository {
    fun observeAll(): Flow<List<Reminder>>

    fun observe(target: ReminderTarget): Flow<List<ReminderSpec>>

    /** The reminders of [target] become exactly [specs], in one transaction. */
    suspend fun replace(target: ReminderTarget, specs: List<ReminderSpec>): Outcome<Unit>
}

interface QuietHoursRepository {
    fun observe(): Flow<List<QuietPeriod>>

    /** Creates the period when its id is blank. */
    suspend fun save(period: QuietPeriod): Outcome<Unit>

    suspend fun delete(id: String): Outcome<Unit>
}
