package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.notifications.domain.Reminder
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

internal object NoReminders : ReminderRepository {
    override fun observeAll(): Flow<List<Reminder>> = flowOf(emptyList())

    override fun observe(target: ReminderTarget): Flow<List<ReminderSpec>> = flowOf(emptyList())

    override suspend fun replace(target: ReminderTarget, specs: List<ReminderSpec>): Outcome<Unit> =
        Outcome.Success(Unit)
}
