package it.matteopinna.myroutines.app.settings

import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.tasks.presentation.today.TodaySection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Pages the app can open on at start. */
enum class StartPage(
    val destination: Destination,
) {
    TODAY(Destination.TODAY),
    PLANNER(Destination.PLANNER),
}

/** Order of all Today blocks plus the ones the user switched off. */
data class TodayLayout(
    val order: List<TodaySection> = TodaySection.default,
    val hidden: Set<TodaySection> = emptySet(),
) {
    val visible: List<TodaySection> get() = order.filter { it !in hidden }

    fun toggled(section: TodaySection): TodayLayout =
        copy(hidden = if (section in hidden) hidden - section else hidden + section)

    /** Moves [section] one place up ([delta] < 0) or down; stays put at the edges. */
    fun moved(section: TodaySection, delta: Int): TodayLayout {
        val from = order.indexOf(section)
        val to = (from + delta).coerceIn(0, order.lastIndex)
        if (from < 0 || from == to) return this
        val moved = order.toMutableList().apply { add(to, removeAt(from)) }
        return copy(order = moved)
    }

    internal fun encodeOrder(): String = order.joinToString(SEPARATOR) { it.name }

    internal fun encodeHidden(): String = hidden.joinToString(SEPARATOR) { it.name }

    internal companion object {
        private const val SEPARATOR = ","

        /** Unknown names are ignored and sections missing from the stored order (added later) go last. */
        fun decode(order: String?, hidden: String?): TodayLayout {
            val stored = order.names().mapNotNull { name -> TodaySection.entries.firstOrNull { it.name == name } }
            val full = (stored + TodaySection.entries).distinct()
            val hiddenSet = hidden.names().mapNotNull { name -> TodaySection.entries.firstOrNull { it.name == name } }
            return TodayLayout(order = full, hidden = hiddenSet.toSet())
        }

        private fun String?.names() = this?.split(SEPARATOR)?.filter { it.isNotBlank() }.orEmpty()
    }
}

data class HomeSettings(
    val startPage: StartPage = StartPage.TODAY,
    val today: TodayLayout = TodayLayout(),
)

/** Home layout is shared across devices ([SettingKeys.shared]). */
class HomeSettingsRepository(
    private val store: KeyValueStore,
) {
    fun observe(): Flow<HomeSettings> =
        combine(
            store.observe(SettingKeys.startPage.key),
            store.observe(SettingKeys.todayOrder.key),
            store.observe(SettingKeys.todayHidden.key),
        ) { page, order, hidden ->
            HomeSettings(
                startPage = StartPage.entries.firstOrNull { it.name == page } ?: StartPage.TODAY,
                today = TodayLayout.decode(order, hidden),
            )
        }

    suspend fun setStartPage(page: StartPage) = store.put(SettingKeys.startPage.key, page.name)

    suspend fun setTodayLayout(layout: TodayLayout) {
        store.put(SettingKeys.todayOrder.key, layout.encodeOrder())
        store.put(SettingKeys.todayHidden.key, layout.encodeHidden())
    }

    suspend fun reset() {
        val defaults = HomeSettings()
        setStartPage(defaults.startPage)
        setTodayLayout(defaults.today)
    }
}
