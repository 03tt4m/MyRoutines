package it.matteopinna.myroutines.notifications.engine

import it.matteopinna.myroutines.notifications.domain.NotificationEntry
import kotlin.time.Instant

/** What one pass delivered, and when the next one is due. */
data class Tick(
    val delivered: List<NotificationEntry>,
    val nextAt: Instant?,
)
