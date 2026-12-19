package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.storage.KeyValueStore
import kotlinx.coroutines.flow.first

/**
 * How the tasks go on Calendar, as chosen in the settings (ADR 0048): their calendar, and the text and colour that
 * set them apart from the other events, both empty unless the user turns them on (decision 9a of 2026-12-19).
 */
internal data class TaskEvents(
    val calendar: String,
    val prefix: String = "",
    val color: String? = null,
) {
    /** The title on Calendar: the completed mark first, then the prefix. */
    fun titleOf(title: String, done: Boolean): String = (if (done) DONE_PREFIX else "") + prefix + title

    companion object {
        /** Without a calendar of their own the events go where the other copies go: [fallback]. */
        suspend fun load(settings: KeyValueStore, fallback: String = "") =
            TaskEvents(
                calendar =
                    settings
                        .observe(CopySettings.TASK_CALENDAR)
                        .first()
                        .orEmpty()
                        .ifBlank { fallback },
                prefix = settings.observe(CopySettings.TASK_PREFIX).first().orEmpty(),
                color = settings.observe(CopySettings.TASK_COLOR).first()?.ifBlank { null },
            )
    }
}
