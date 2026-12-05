package it.matteopinna.myroutines.feature.projects.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.notifications.domain.Reminder
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Reminders kept in memory, enough for templates and the occurrence copier. */
internal class MemoryReminders : ReminderRepository {
    private val specs = MutableStateFlow<Map<ReminderTarget, List<ReminderSpec>>>(emptyMap())

    override fun observeAll(): Flow<List<Reminder>> = flowOf(emptyList())

    override fun observe(target: ReminderTarget): Flow<List<ReminderSpec>> = specs.map { it[target].orEmpty() }

    override suspend fun replace(target: ReminderTarget, specs: List<ReminderSpec>): Outcome<Unit> {
        this.specs.value += (target to specs)
        return Outcome.Success(Unit)
    }
}
