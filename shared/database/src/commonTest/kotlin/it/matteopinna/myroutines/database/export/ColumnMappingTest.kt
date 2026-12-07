package it.matteopinna.myroutines.database.export

import kotlin.test.Test
import kotlin.test.assertEquals

class ColumnMappingTest {
    @Test
    fun ownNamesCommonNamesAndTheUsersChoice() {
        val columns = listOf("titolo", "start", "ended_at", "cosa")
        assertEquals(
            mapOf("started_at" to "start", "ended_at" to "ended_at", "title" to "titolo"),
            columnMapping(columns, emptyMap()),
        )
        // A choice wins; one naming a column that is not there is ignored.
        val chosen = columnMapping(columns, mapOf("title" to "cosa", "notes" to "sparita"))
        assertEquals("cosa", chosen["title"])
        assertEquals(null, chosen["notes"])
    }
}
