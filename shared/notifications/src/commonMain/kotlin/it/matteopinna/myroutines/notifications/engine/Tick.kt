package it.matteopinna.myroutines.notifications.engine

import it.matteopinna.myroutines.notifications.domain.NotificationEntry
import kotlin.time.Instant

/** What one pass delivered, and when the next one is due. */
data class Tick(
    val delivered: List<NotificationEntry>,
    val nextAt: Instant?,
    /** Ids of the notifications taken back: their item was done, moved, deleted or is over. */
    val withdrawn: List<String> = emptyList(),
)
