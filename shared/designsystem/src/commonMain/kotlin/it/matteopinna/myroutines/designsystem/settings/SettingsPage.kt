package it.matteopinna.myroutines.designsystem.settings

import androidx.compose.runtime.Composable

/** Groups of the settings hub, in display order. */
enum class SettingsSection {
    SYNC,
    CALENDAR,
    GOOGLE_TASKS,
    WHERE_THINGS_GO,
    APPEARANCE,
    HOME,
    FEATURES,
    TASKS,
    PLANNER,
    REMINDERS,
    TIMER_SOUND,
    WINDOWS,
    SHORTCUTS,
    PERMISSIONS,
    SECURITY,
    PRIVACY,
    LABELS,
    TEMPLATES,
    BACKUP,
    TRASH,
    DIAGNOSTICS,
    ABOUT,
}

/** Name and one line of explanation of a category in the hub. */
data class SettingsHeader(
    val title: String,
    val description: String,
)

/** One searchable row of a page. [advanced] rows are hidden until the user asks for them or searches. */
data class SettingsItem(
    val id: String,
    val title: String,
    val keywords: String,
    val advanced: Boolean = false,
)

/**
 * What a module adds to the settings. Modules register their pages in Koin as [SettingsPage] and the hub lists
 * them. Several pages may share a [section]: they are shown one after the other by [position], and exactly one
 * of them gives the [header].
 */
interface SettingsPage {
    val section: SettingsSection
    val position: Int get() = 0

    @Composable
    fun header(): SettingsHeader?

    @Composable
    fun items(): List<SettingsItem>

    /** [visibleIds] are the items the search, or the advanced toggle, currently allows. */
    @Composable
    fun Content(visibleIds: Set<String>)
}
