package it.matteopinna.myroutines.sync.calendar

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/** The fields of an internal event (calendar_event) that its Google copy carries. */
internal data class CopySource(
    val id: String,
    val title: String,
    val notes: String,
    val location: String,
    val kind: String,
    val startDate: String,
    val startMinute: Long?,
    val endDate: String,
    val endMinute: Long?,
    val timeZone: String,
    val recurrence: String,
    val interval: Long,
    val days: Long,
    val until: String?,
    val excludedDates: String,
    val projectIds: Set<String> = emptySet(),
    val categoryIds: Set<String> = emptySet(),
)

@Serializable
internal data class CopyRulePreferences(
    val categories: Map<String, Boolean> = emptyMap(),
    val projects: Map<String, Boolean> = emptyMap(),
) {
    fun shouldCopy(source: CopySource, fallback: Boolean = true): Boolean {
        val projectRules = source.projectIds.mapNotNull(projects::get)
        if (projectRules.isNotEmpty()) return projectRules.all { it }

        val categoryRules = source.categoryIds.mapNotNull(categories::get)
        if (categoryRules.isNotEmpty()) return categoryRules.all { it }
        return fallback
    }

    fun encode(): String =
        RULES_JSON.encodeToString(
            serializer(),
            copy(categories = categories.toSortedMap(), projects = projects.toSortedMap()),
        )

    companion object {
        private val RULES_JSON = Json { ignoreUnknownKeys = true }

        fun decode(value: String?): CopyRulePreferences =
            if (value.isNullOrBlank()) {
                CopyRulePreferences()
            } else {
                RULES_JSON.decodeFromString(serializer(), value)
            }
    }
}

/** What goes to Google for one internal event (ADR 0008, step 22e): the body and a hash to skip unchanged ones. */
internal data class EventCopy(
    val googleId: String,
    val body: JsonObject,
    val hash: String,
)
