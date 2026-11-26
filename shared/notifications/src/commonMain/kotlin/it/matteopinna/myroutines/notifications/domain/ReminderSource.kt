package it.matteopinna.myroutines.notifications.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/**
 * Implemented by each feature for its own items (tasks, events, routines): the reminders engine
 * asks it when the anchors fall, without knowing how the items are stored or how series repeat.
 */
interface ReminderSource {
    val type: ReminderTargetType

    /** Emits whenever the items may have changed, so the engine plans again. */
    fun observeChanges(): Flow<Unit>

    /**
     * Anchors of [ids] that fall from [from] to [to] (local days, inclusive). Items that are done,
     * deleted or no longer have that date give nothing: their reminders simply do not ring.
     */
    suspend fun occurrences(ids: Set<String>, from: LocalDate, to: LocalDate): List<AnchorOccurrence>

    /** Whether "Completa" makes sense from a notification. */
    val canComplete: Boolean get() = false

    /** Completes the item; false when it cannot be done here. */
    suspend fun complete(id: String): Boolean = false
}
