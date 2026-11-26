package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import kotlinx.coroutines.flow.first

/** A new occurrence rings like the one it was copied from. */
internal fun interface ReminderCopier {
    suspend fun copy(fromTaskId: String, toTaskId: String)
}

internal class RepositoryReminderCopier(
    private val reminders: ReminderRepository,
) : ReminderCopier {
    override suspend fun copy(fromTaskId: String, toTaskId: String) {
        val specs = reminders.observe(ReminderTarget(ReminderTargetType.TASK, fromTaskId)).first()
        // Reminders have their own transaction: a failure here leaves the occurrence without them, nothing worse.
        if (specs.isNotEmpty()) reminders.replace(ReminderTarget(ReminderTargetType.TASK, toTaskId), specs)
    }
}
