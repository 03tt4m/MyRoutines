package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.calendar.domain.PlannerOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/** Kept in the shared settings, so the order made on one device is found on the others (ADR 0053). */
internal class SettingsPlannerOrder(
    private val settings: KeyValueStore,
) : PlannerOrder {
    override fun observeOrder(day: LocalDate): Flow<List<String>> =
        settings.observe(PlannerKeys.order(day)).map { stored ->
            stored.orEmpty().split(',').filter { it.isNotEmpty() }
        }

    override suspend fun setOrder(day: LocalDate, ids: List<String>) =
        settings.put(PlannerKeys.order(day), ids.joinToString(","))
}
