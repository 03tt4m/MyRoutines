package it.matteopinna.myroutines.sync.tasks

/** Google Tasks duplicate identity: a due day is required, notes do not distinguish tasks. */
internal data class TaskIdentityKey(
    val title: String,
    val due: String,
)

internal fun taskIdentityKey(title: String, due: String?): TaskIdentityKey? {
    if (due == null) return null
    val normalized =
        title
            .trim()
            .split(Regex("\\s+"))
            .filter(String::isNotEmpty)
            .joinToString(" ")
            .lowercase()
    if (normalized.isEmpty()) return null
    return TaskIdentityKey(normalized, due)
}
