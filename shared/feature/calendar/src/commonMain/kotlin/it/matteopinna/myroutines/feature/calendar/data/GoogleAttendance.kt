package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.Presence
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Whether the user takes part in a Google event. Chosen in the app only: nothing of it is read from or written
 * to Google, so every event is attended until said otherwise. Shared across synced devices.
 */
class GoogleAttendance(
    private val settings: KeyValueStore?,
) {
    /** The events that are not simply attended, by encoded reference. */
    fun observe(): Flow<Map<String, Presence>> = settings?.observe(KEY)?.map { it.choices() } ?: flowOf(emptyMap())

    suspend fun set(event: ProjectCalendarEventReference, presence: Presence) {
        val store = settings ?: return
        val choices = store.observe(KEY).first().choices() - event.encode()
        val next = if (presence == Presence.PRESENT) choices else choices + (event.encode() to presence)
        store.put(KEY, next.entries.joinToString("\n") { "${it.key}\t${it.value.name}" })
    }

    private fun String?.choices(): Map<String, Presence> =
        this
            ?.lines()
            ?.filter { '\t' in it }
            ?.associate { it.substringBeforeLast('\t') to Presence.fromStorage(it.substringAfterLast('\t')) }
            .orEmpty()

    companion object {
        const val KEY = "calendar.google_attendance"
    }
}

internal fun CalendarItem.attended(choices: Map<String, Presence>): CalendarItem =
    choices[projectReference?.encode()]?.let { copy(presence = it) } ?: this
