package it.matteopinna.myroutines.notifications.engine

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.notifications.domain.AnchorOccurrence
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderSource
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

internal class FakeClock(
    var current: Instant,
) : Clock {
    override fun now(): Instant = current

    fun advance(by: Duration) {
        current += by
    }
}

internal class MemoryStore : KeyValueStore {
    private val values = MutableStateFlow<Map<String, String>>(emptyMap())

    override fun observe(key: String): Flow<String?> = values.map { it[key] }

    override suspend fun put(key: String, value: String) {
        values.value += key to value
    }
}

/** One event at 10:00 on the test day; completing it is not supported, as for real events. */
internal class FakeEvents(
    private val zone: TimeZone,
    private val day: LocalDate,
) : ReminderSource {
    override val type = ReminderTargetType.EVENT
    var exists = true

    override fun observeChanges(): Flow<Unit> = MutableStateFlow(Unit)

    override suspend fun occurrences(ids: Set<String>, from: LocalDate, to: LocalDate): List<AnchorOccurrence> =
        if (exists && "e1" in ids && day in from..to) {
            listOf(
                AnchorOccurrence(
                    "e1",
                    ReminderAnchor.START,
                    day,
                    LocalTime(10, 0),
                    zone,
                    "Dentista",
                    endsAt = LocalDateTime(day, LocalTime(11, 0)).toInstant(zone),
                ),
            )
        } else {
            emptyList()
        }
}
