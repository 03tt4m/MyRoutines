package it.matteopinna.myroutines.app.suggestions

import it.matteopinna.myroutines.app.features.Feature

/** A setting the way the app is used speaks for. Nothing changes until the user accepts (spec §12). */
sealed interface SettingSuggestion {
    /** Stable name, remembered when the user says no. */
    val id: String

    data object AssistedPlanner : SettingSuggestion {
        override val id = "planner.assisted"
    }

    data class HideArea(
        val feature: Feature,
    ) : SettingSuggestion {
        override val id = "hide.${feature.name}"
    }
}

/** What the suggestions look at. */
data class Usage(
    /** Days in the last two weeks with blocks the user took from the Planner. */
    val plannedDays: Int,
    val plannerIsManual: Boolean,
    /** Enough time and tasks to say that an empty area is not just not tried yet. */
    val settledIn: Boolean,
    /** Areas that are on and have never held anything. */
    val unused: Set<Feature>,
)

object Suggestions {
    const val PLANNED_DAYS = 5

    fun of(usage: Usage, dismissed: Set<String>): List<SettingSuggestion> =
        buildList {
            if (usage.plannerIsManual && usage.plannedDays >= PLANNED_DAYS) add(SettingSuggestion.AssistedPlanner)
            if (usage.settledIn) addAll(usage.unused.map { SettingSuggestion.HideArea(it) })
        }.filterNot { it.id in dismissed }
}
