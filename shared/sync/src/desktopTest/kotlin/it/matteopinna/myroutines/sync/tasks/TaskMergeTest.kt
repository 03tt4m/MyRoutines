package it.matteopinna.myroutines.sync.tasks

import kotlinx.serialization.json.JsonNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TaskMergeTest {
    @Test
    fun theSameChangeOnBothSidesIsNoClash() {
        val changed = TaskSnapshot("b")

        val merged = mergeTask(TaskSnapshot("a"), changed, changed, appNewer = true)

        assertEquals(changed, merged.result)
        assertNull(merged.lost)
    }

    @Test
    fun aClearedDeadlineIsAChange() {
        val base = TaskSnapshot("a", due = "2026-12-01")

        val merged = mergeTask(base, base, base.copy(due = null), appNewer = true)

        assertNull(merged.result.due)
    }

    @Test
    fun theBodyClearsWhatTheAppNoLongerHas() {
        val body = taskBody(TaskSnapshot("t".repeat(TITLE_LIMIT + 1)))

        assertEquals(TITLE_LIMIT, body.text("title")!!.length)
        assertEquals(JsonNull, body["due"])
        assertEquals(JsonNull, body["completed"])
    }

    @Test
    fun theListOfTheProjectWinsAndDisabledOnesDoNotCount() {
        val bindings =
            listOf(
                ListBinding("d", enabled = true, isDefault = true),
                ListBinding("p", enabled = true, projectId = "p1"),
                ListBinding("c", enabled = false, categoryId = "c1"),
            )
        val present = setOf("d", "p", "c")

        assertEquals("p", chooseList(bindings, present, "p1", "c1"))
        assertEquals("d", chooseList(bindings, present, null, "c1"))
        assertNull(chooseList(bindings, setOf("c"), "p1", "c1"))
    }
}
