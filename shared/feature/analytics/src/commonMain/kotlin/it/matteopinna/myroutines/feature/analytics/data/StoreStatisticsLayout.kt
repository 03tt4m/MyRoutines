package it.matteopinna.myroutines.feature.analytics.data

import it.matteopinna.myroutines.core.layout.SectionLayout
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.analytics.domain.StatisticsLayoutStore
import it.matteopinna.myroutines.feature.analytics.domain.StatisticsSection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** Keeps the Statistics layout in the settings table; the keys are shared (see the app's SettingKeys). */
class StoreStatisticsLayout(
    private val store: KeyValueStore,
) : StatisticsLayoutStore {
    override fun observe(): Flow<SectionLayout<StatisticsSection>> =
        combine(store.observe(ORDER), store.observe(HIDDEN)) { order, hidden ->
            SectionLayout.decode(StatisticsSection.entries, order, hidden)
        }

    override suspend fun save(layout: SectionLayout<StatisticsSection>) {
        store.put(ORDER, layout.encodeOrder())
        store.put(HIDDEN, layout.encodeHidden())
    }

    override fun observeCountOnce(): Flow<Boolean> = store.observe(COUNT_ONCE).map { it == "true" }

    override suspend fun setCountOnce(value: Boolean) = store.put(COUNT_ONCE, value.toString())

    override fun observeGamification(): Flow<Boolean> = store.observe(GAMIFICATION).map { it == "true" }

    companion object {
        const val GAMIFICATION = "features.gamification"
        const val COUNT_ONCE = "analytics.overlap.once"
        const val ORDER = "analytics.layout.order"
        const val HIDDEN = "analytics.layout.hidden"
    }
}
