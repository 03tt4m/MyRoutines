package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.storage.KeyValueStore
import kotlinx.coroutines.flow.first

/** The events that give a time on Calendar to the short tasks, as chosen in the settings (ADR 0048). */
internal data class TaskEvents(
    val calendar: String,
    val prefix: String,
    val color: String?,
) {
    companion object {
        /** Without a calendar of their own the events go where the other copies go: [fallback]. */
        suspend fun load(settings: KeyValueStore, fallback: String = "") =
            TaskEvents(
                settings
                    .observe(CopySettings.TASK_CALENDAR)
                    .first()
                    .orEmpty()
                    .ifBlank { fallback },
                settings.observe(CopySettings.TASK_PREFIX).first() ?: CopySettings.DEFAULT_TASK_PREFIX,
                settings.observe(CopySettings.TASK_COLOR).first()?.ifBlank { null },
            )
    }
}
