package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.calendar.domain.planner.TripAlert
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/**
 * The overlaps the user said are fine, so the Planner and the Calendar stop warning about them. Each one is
 * remembered for its day, by the titles involved, and is shared across synced devices. Days that are over
 * by [KEEP_DAYS] are dropped when a new approval is saved.
 */
class ApprovedOverlaps(
    private val store: KeyValueStore,
) {
    fun observe(): Flow<Set<String>> = store.observe(KEY).map(::decode)

    suspend fun approve(key: String, today: LocalDate) {
        val kept = decode(store.observe(KEY).first()).filter { isRecent(it, today) }
        store.put(KEY, encode(kept + key))
    }

    suspend fun restore(key: String) {
        store.put(KEY, encode(decode(store.observe(KEY).first()) - key))
    }

    private fun isRecent(key: String, today: LocalDate): Boolean {
        val day = key.substringBefore(SEPARATOR).let { runCatching { LocalDate.parse(it) }.getOrNull() }
        return day != null && day.toEpochDays() >= today.toEpochDays() - KEEP_DAYS
    }

    companion object {
        const val KEY = "calendar.approved_overlaps"
        private const val SEPARATOR = '|'
        private const val ENTRY_SEPARATOR = '\n'
        private const val KEEP_DAYS = 14

        private fun decode(text: String?): Set<String> =
            text?.split(ENTRY_SEPARATOR)?.filterTo(linkedSetOf()) { it.isNotBlank() } ?: emptySet()

        private fun encode(keys: Collection<String>): String = keys.joinToString(ENTRY_SEPARATOR.toString())

        /** The key of [alert] on [day]: the same two things overlapping on the same day. */
        fun keyOf(day: LocalDate, alert: TripAlert): String {
            val parts =
                when (alert) {
                    is TripAlert.NoTime -> listOf("time", alert.from, alert.to)
                    is TripAlert.OverTrip -> listOf("trip", alert.title, alert.trip)
                    is TripAlert.OverWay -> listOf("way", alert.title, alert.destination)
                }
            return (listOf(day.toString()) + parts.map { it.replace(SEPARATOR, ' ').replace(ENTRY_SEPARATOR, ' ') })
                .joinToString(SEPARATOR.toString())
        }
    }
}

/** The alerts the user has not approved. */
fun List<TripNotice>.notApproved(day: LocalDate, approved: Set<String>): List<TripNotice> =
    filterNot { ApprovedOverlaps.keyOf(day, it.alert) in approved }
