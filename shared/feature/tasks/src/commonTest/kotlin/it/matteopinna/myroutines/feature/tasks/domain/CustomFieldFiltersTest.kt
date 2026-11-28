package it.matteopinna.myroutines.feature.tasks.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CustomFieldFiltersTest {
    @Test
    fun noSelectionIncludesEveryTask() {
        val filters = CustomFieldFilters()
        assertFalse(filters.isActive)
        assertTrue(filters.includes(emptyMap()))
    }

    @Test
    fun selectionsAcrossFieldsCombineWithAnd() {
        val filters = CustomFieldFilters(mapOf("status" to "Ready", "hours" to "2"))
        assertTrue(filters.includes(mapOf("status" to "Ready", "hours" to "2", "other" to "x")))
        assertFalse(filters.includes(mapOf("status" to "Ready", "hours" to "3")))
        assertFalse(filters.includes(mapOf("status" to "Ready")))
    }

    @Test
    fun selectingReplacesOrClearsOneFieldAndStaleValuesAreDropped() {
        val filters = CustomFieldFilters(mapOf("status" to "Ready", "hours" to "2"))
        assertEquals(
            CustomFieldFilters(mapOf("status" to "Done", "hours" to "2")),
            filters.select("status", "Done"),
        )
        assertEquals(CustomFieldFilters(mapOf("hours" to "2")), filters.select("status", null))
        assertEquals(
            CustomFieldFilters(mapOf("status" to "Ready")),
            filters.validFor(mapOf("status" to setOf("Ready", "Done"), "hours" to setOf("3"))),
        )
    }
}
