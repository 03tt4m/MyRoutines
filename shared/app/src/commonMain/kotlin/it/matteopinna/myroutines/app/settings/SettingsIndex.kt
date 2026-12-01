package it.matteopinna.myroutines.app.settings

/** Groups of the settings hub, in display order. */
internal enum class SettingsSection {
    SYNC,
    CALENDAR,
    APPEARANCE,
    HOME,
    TASKS,
    PLANNER,
    REMINDERS,
    WINDOWS,
    LABELS,
    TEMPLATES,
    BACKUP,
    TRASH,
    DIAGNOSTICS,
    ABOUT,
}

/** One searchable item of the hub. [advanced] items are hidden until the user asks for them or searches. */
internal data class SettingsEntry(
    val id: String,
    val section: SettingsSection,
    val title: String,
    val keywords: String,
    val advanced: Boolean = false,
)

/** Entries matching [query] (every word must appear, accents and case ignored). A search also reaches advanced ones. */
internal fun filterEntries(entries: List<SettingsEntry>, query: String, showAdvanced: Boolean): List<SettingsEntry> {
    val words = normalize(query).split(' ').filter { it.isNotEmpty() }
    if (words.isEmpty()) return entries.filter { showAdvanced || !it.advanced }
    return entries.filter { entry ->
        val haystack = normalize(entry.title + " " + entry.keywords)
        words.all { it in haystack }
    }
}

private fun normalize(text: String): String =
    buildString(text.length) {
        for (char in text.lowercase()) {
            append(
                when (char) {
                    'à', 'á', 'â', 'ä' -> 'a'
                    'è', 'é', 'ê', 'ë' -> 'e'
                    'ì', 'í', 'î', 'ï' -> 'i'
                    'ò', 'ó', 'ô', 'ö' -> 'o'
                    'ù', 'ú', 'û', 'ü' -> 'u'
                    else -> char
                },
            )
        }
    }
