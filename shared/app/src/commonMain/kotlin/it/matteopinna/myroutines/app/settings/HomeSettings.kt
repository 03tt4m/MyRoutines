package it.matteopinna.myroutines.app.settings

import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.core.layout.SectionLayout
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

/** How Oggi is laid out: a schedule by time of day, or separate blocks. */
enum class TodayView { TIMELINE, BLOCKS }

/** Order of all Today blocks plus the ones the user switched off. */
data class TodayLayout(
    val sections: SectionLayout<TodaySection> = SectionLayout(TodaySection.default),
) {
    val order: List<TodaySection> get() = sections.order
    val hidden: Set<TodaySection> get() = sections.hidden
    val visible: List<TodaySection> get() = sections.visible

    fun toggled(section: TodaySection): TodayLayout =
        copy(sections = sections.toggled(section))

    /** Moves [section] one place up ([delta] < 0) or down; stays put at the edges. */
    fun moved(section: TodaySection, delta: Int): TodayLayout = copy(sections = sections.moved(section, delta))

    internal fun encodeOrder(): String = sections.encodeOrder()

    internal fun encodeHidden(): String = sections.encodeHidden()

    internal companion object {
        /** Unknown names are ignored and sections missing from the stored order (added later) go last. */
        fun decode(order: String?, hidden: String?): TodayLayout =
            TodayLayout(SectionLayout.decode(TodaySection.entries, order, hidden))
    }
}

data class HomeSettings(
    val startPage: StartPage = StartPage.TODAY,
    val today: TodayLayout = TodayLayout(),
    val todayView: TodayView = TodayView.TIMELINE,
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
            store.observe(SettingKeys.todayView.key),
        ) { page, order, hidden, view ->
            HomeSettings(
                startPage = StartPage.entries.firstOrNull { it.name == page } ?: StartPage.TODAY,
                today = TodayLayout.decode(order, hidden),
                todayView = TodayView.entries.firstOrNull { it.name == view } ?: TodayView.TIMELINE,
            )
        }

    suspend fun setStartPage(page: StartPage) = store.put(SettingKeys.startPage.key, page.name)

    suspend fun setTodayView(view: TodayView) = store.put(SettingKeys.todayView.key, view.name)

    suspend fun setTodayLayout(layout: TodayLayout) {
        store.put(SettingKeys.todayOrder.key, layout.encodeOrder())
        store.put(SettingKeys.todayHidden.key, layout.encodeHidden())
    }

    suspend fun reset() {
        val defaults = HomeSettings()
        setStartPage(defaults.startPage)
        setTodayLayout(defaults.today)
        setTodayView(defaults.todayView)
    }
}
