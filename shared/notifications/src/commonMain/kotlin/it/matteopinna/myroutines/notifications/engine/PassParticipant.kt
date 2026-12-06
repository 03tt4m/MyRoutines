package it.matteopinna.myroutines.notifications.engine

import it.matteopinna.myroutines.notifications.data.NewNotification
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/** What a participant did in a pass: notifications to show, and when it wants to be asked again. */
data class PassOutcome(
    val notifications: List<NewNotification> = emptyList(),
    val nextAt: Instant? = null,
)

/**
 * Something that runs in the passes of the reminder engine (ADR 0023): it shares the wake-ups of the
 * platform and the quiet hours. The automations are one.
 */
interface PassParticipant {
    /** Emits whenever a new pass could have something to do. */
    fun observeChanges(): Flow<Unit>

    suspend fun pass(now: Instant): PassOutcome
}
