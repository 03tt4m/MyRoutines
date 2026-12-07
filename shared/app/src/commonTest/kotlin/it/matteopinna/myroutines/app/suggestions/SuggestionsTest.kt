package it.matteopinna.myroutines.app.suggestions

import it.matteopinna.myroutines.app.features.Feature
import kotlin.test.Test
import kotlin.test.assertEquals

class SuggestionsTest {
    private val usage =
        Usage(plannedDays = 5, plannerIsManual = true, settledIn = true, unused = setOf(Feature.GOALS))

    @Test
    fun usageSpeaksForEachSuggestion() {
        assertEquals(
            listOf("planner.assisted", "hide.GOALS"),
            Suggestions.of(usage, emptySet()).map { it.id },
        )
    }

    @Test
    fun aNewUserAndARefusedSuggestionAreLeftAlone() {
        val newcomer = usage.copy(plannedDays = 4, settledIn = false)
        assertEquals(emptyList(), Suggestions.of(newcomer, emptySet()))
        assertEquals(emptyList(), Suggestions.of(usage, setOf("planner.assisted", "hide.GOALS")))
    }
}
