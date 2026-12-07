package it.matteopinna.myroutines.database.sync

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

class FieldMergeTest {
    private fun task(
        title: String,
        state: String,
        done: Long?,
        version: Long,
    ) = JsonObject(
        mapOf(
            "title" to JsonPrimitive(title),
            "state" to JsonPrimitive(state),
            "completed_at" to JsonPrimitive(done),
            "version" to JsonPrimitive(version),
        ),
    )

    @Test
    fun coupledColumnsMoveTogether() {
        val base = task("a", "TODO", null, 1)
        // The winner cancelled it, the other completed it and renamed it.
        val merged = FieldMerge.merge("task", base, task("a", "CANCELLED", null, 2), task("b", "DONE", 9, 3))
        assertEquals(task("b", "CANCELLED", null, 4), merged.row)
        assertEquals(true, merged.overlapped)
    }
}
