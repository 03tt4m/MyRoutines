package it.matteopinna.myroutines.android.widget

import android.content.Context
import it.matteopinna.myroutines.feature.tasks.domain.AgendaFilter

/** How many days the calendar widget looks ahead, today included. */
internal val CALENDAR_DAY_CHOICES = listOf(1, 3, 7)

/**
 * What the user chose for each widget and for the Focus tile (ADR 0028). It describes this phone's home
 * screen, so it stays here: no sync, no backup. A widget never set up behaves as it always did.
 */
class WidgetOptions(
    context: Context,
) {
    private val preferences = context.getSharedPreferences("widget_options", Context.MODE_PRIVATE)

    fun agendaFilter(widgetId: Int): AgendaFilter {
        val stored = preferences.getString(key(widgetId, FILTER), null)
        return AgendaFilter.entries.firstOrNull { it.name == stored } ?: AgendaFilter.ALL
    }

    fun calendarDays(widgetId: Int): Int =
        preferences.getInt(key(widgetId, DAYS), CALENDAR_DAY_CHOICES.last()).coerceAtLeast(1)

    fun showDoneRoutines(widgetId: Int): Boolean = preferences.getBoolean(key(widgetId, DONE), false)

    /** The preset the Focus button of a timer widget starts; null means the one used last. */
    fun timerPreset(widgetId: Int): String? = preferences.getString(key(widgetId, PRESET), null)

    /** The same choice for the Focus tile. */
    fun tilePreset(): String? = preferences.getString(TILE_PRESET, null)

    fun setAgendaFilter(widgetId: Int, filter: AgendaFilter) =
        preferences.edit().putString(key(widgetId, FILTER), filter.name).apply()

    fun setCalendarDays(widgetId: Int, days: Int) = preferences.edit().putInt(key(widgetId, DAYS), days).apply()

    fun setShowDoneRoutines(widgetId: Int, show: Boolean) =
        preferences.edit().putBoolean(key(widgetId, DONE), show).apply()

    fun setTimerPreset(widgetId: Int, presetId: String?) =
        preferences.edit().putString(key(widgetId, PRESET), presetId).apply()

    fun setTilePreset(presetId: String?) = preferences.edit().putString(TILE_PRESET, presetId).apply()

    /** Widgets removed from the home screen take their choices with them. */
    fun forget(widgetIds: IntArray) {
        val editor = preferences.edit()
        for (id in widgetIds) listOf(FILTER, DAYS, DONE, PRESET).forEach { editor.remove(key(id, it)) }
        editor.apply()
    }

    private fun key(widgetId: Int, name: String) = "$widgetId.$name"

    private companion object {
        const val FILTER = "filter"
        const val DAYS = "days"
        const val DONE = "done"
        const val PRESET = "preset"
        const val TILE_PRESET = "tile.focus.preset"
    }
}
