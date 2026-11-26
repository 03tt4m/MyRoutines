package it.matteopinna.myroutines.feature.analytics.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.TimeZone

/** Reads the data of a period from the shared schema. Read only: Statistics never writes other areas' data. */
interface AnalyticsSource {
    fun observe(period: Period, zone: TimeZone): Flow<AnalyticsData>
}

/** What the user chose about insights. Device-local, like the other display preferences. */
data class InsightSettings(
    val enabled: Boolean = true,
    val mutedTypes: Set<InsightType> = emptySet(),
    val dismissed: Set<String> = emptySet(),
) {
    fun visible(insights: List<Insight>, period: Period): List<Insight> =
        if (!enabled) {
            emptyList()
        } else {
            insights.filter { it.type !in mutedTypes && dismissKey(it, period) !in dismissed }
        }

    companion object {
        /** A dismissal hides one insight for one period: next week it may come back with new numbers. */
        fun dismissKey(insight: Insight, period: Period): String =
            "${insight.type.name}|${insight.subject.orEmpty()}|${period.kind.name}|${period.start}"
    }
}

interface InsightPreferences {
    fun observe(): Flow<InsightSettings>

    suspend fun setEnabled(enabled: Boolean)

    suspend fun setMuted(type: InsightType, muted: Boolean)

    suspend fun dismiss(key: String)
}
