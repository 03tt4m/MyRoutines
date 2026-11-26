package it.matteopinna.myroutines.feature.analytics.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.analytics.domain.InsightPreferences
import it.matteopinna.myroutines.feature.analytics.domain.InsightSettings
import it.matteopinna.myroutines.feature.analytics.domain.InsightType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

/** Keeps insight choices in the local settings table: no schema change, nothing to sync. */
internal class StoreInsightPreferences(
    private val store: KeyValueStore,
) : InsightPreferences {
    override fun observe(): Flow<InsightSettings> =
        combine(store.observe(ENABLED), store.observe(MUTED), store.observe(DISMISSED)) { enabled, muted, dismissed ->
            InsightSettings(
                enabled = enabled != false.toString(),
                mutedTypes =
                    split(muted).mapNotNullTo(mutableSetOf()) { name ->
                        InsightType.entries.find {
                            it.name ==
                                name
                        }
                    },
                dismissed = split(dismissed).toSet(),
            )
        }

    override suspend fun setEnabled(enabled: Boolean) = store.put(ENABLED, enabled.toString())

    override suspend fun setMuted(type: InsightType, muted: Boolean) {
        val current = split(store.observe(MUTED).first()).toMutableSet()
        if (muted) current += type.name else current -= type.name
        store.put(MUTED, current.sorted().joinToString(SEPARATOR))
    }

    override suspend fun dismiss(key: String) {
        // Only the most recent dismissals matter: old periods are rarely reopened.
        val current = split(store.observe(DISMISSED).first()).filter { it != key }.takeLast(MAX_DISMISSED - 1)
        store.put(DISMISSED, (current + key).joinToString(SEPARATOR))
    }

    private fun split(value: String?): List<String> = value?.split(SEPARATOR)?.filter { it.isNotBlank() }.orEmpty()

    private companion object {
        const val ENABLED = "analytics.insights.enabled"
        const val MUTED = "analytics.insights.muted"
        const val DISMISSED = "analytics.insights.dismissed"
        const val SEPARATOR = "\n"
        const val MAX_DISMISSED = 200
    }
}
