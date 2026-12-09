package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Google events taken out of the app only: they stay on Google Calendar and are no longer shown here. Kept on
 * this device, by the local id of the event.
 */
internal class HiddenGoogleEvents(
    private val settings: KeyValueStore?,
) {
    fun observe(): Flow<Set<String>> = settings?.observe(KEY)?.map { it.ids() } ?: flowOf(emptySet())

    suspend fun set(id: String, hidden: Boolean) {
        val store = settings ?: return
        val ids = store.observe(KEY).first().ids()
        store.put(KEY, (if (hidden) ids + id else ids - id).joinToString(SEPARATOR))
    }

    private fun String?.ids(): Set<String> =
        this
            ?.split(SEPARATOR)
            ?.filter { it.isNotBlank() }
            ?.toSet()
            .orEmpty()

    private companion object {
        const val KEY = "calendar.hidden_google_events"
        const val SEPARATOR = ","
    }
}
