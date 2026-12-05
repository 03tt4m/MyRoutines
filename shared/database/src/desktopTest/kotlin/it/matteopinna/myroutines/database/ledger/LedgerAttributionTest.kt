package it.matteopinna.myroutines.database.ledger

import it.matteopinna.myroutines.core.ledger.Attribution
import it.matteopinna.myroutines.core.ledger.AttributionTarget
import it.matteopinna.myroutines.core.ledger.equalWeights
import it.matteopinna.myroutines.core.ledger.validAttributions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LedgerAttributionTest : LedgerAttributionFixture() {
    private fun shares(entry: String) =
        database.analyticsQueries
            .sharesInRange(0, Long.MAX_VALUE)
            .executeAsList()
            .filter { it.activity_id == entry }

    @Test
    fun weightsMustBeAWholeWithoutRepeats() {
        val a = Attribution(AttributionTarget.TASK, "a", 100)
        assertTrue(validAttributions(emptyList()))
        assertTrue(validAttributions(listOf(a)))
        assertFalse(validAttributions(listOf(a.copy(weight = 99))))
        assertFalse(validAttributions(listOf(a.copy(weight = 0), a.copy(targetId = "b"))))
        assertFalse(validAttributions(listOf(a.copy(weight = 50), a.copy(weight = 50))))
        assertEquals(listOf(34, 33, 33), equalWeights(3))
        assertEquals(emptyList(), equalWeights(0))
    }

    @Test
    fun sharesAlwaysAddUpToTheDuration() {
        task("a")
        task("b")
        task("c")
        val id = entry(1_000, task = "a")
        ledger.setAttributions(id, listOf(onTask("a", 34), onTask("b", 33), onTask("c", 33)))

        assertEquals(1_000, shares(id).sumOf { it.duration_ms ?: 0 })
        assertEquals(340, trackedOn("a"))
        assertEquals(330, trackedOn("b"))
    }

    @Test
    fun rowsFromTwoDevicesNeverCountMoreThanTheEntry() {
        task("a")
        task("b")
        val id = entry(999)
        // Two devices each attributed the whole entry: both rows survive the sync.
        listOf("a", "b").forEach {
            database.activityAttributionQueries.insert("$id:TASK:$it", id, "TASK", it, 100, 1, 1)
        }

        assertEquals(999, trackedOn("a") + trackedOn("b"))
        assertEquals(500, trackedOn("a"))
    }

    @Test
    fun withAttributionsOnlyTheyCountAndRemovingThemGoesBack() {
        task("a", project = "p")
        task("b")
        val id = entry(600, task = "a")
        assertEquals(600, projectTime("p"))

        ledger.setAttributions(id, listOf(onTask("b", 100)))
        assertEquals(0, trackedOn("a"))
        assertEquals(0, projectTime("p"))

        ledger.setAttributions(id, listOf(onProject("p", 50), onTask("b", 50)))
        assertEquals(300, projectTime("p"))
        assertEquals(
            1,
            database.projectQueries
                .selectEntries(projectId = "p", limit = 10)
                .executeAsList()
                .size,
        )

        ledger.setAttributions(id, emptyList())
        assertEquals(600, trackedOn("a"))
        assertEquals(0, trackedOn("b"))
    }

    @Test
    fun savingTheSameAttributionsQueuesNothingNew() {
        task("a")
        val id = entry(600)
        ledger.setAttributions(id, listOf(onTask("a", 100)))
        val queued = queued(ActivityLedger.ATTRIBUTION)

        ledger.setAttributions(id, listOf(onTask("a", 100)))

        assertEquals(queued, queued(ActivityLedger.ATTRIBUTION))
    }

    @Test
    fun aGoalCountsAnEntryOnceWithItsShare() {
        task("a", project = "p")
        task("b", project = "p")
        val id = entry(1_000)
        ledger.setAttributions(
            id,
            listOf(onTask("a", 25), onTask("b", 25), Attribution(AttributionTarget.GOAL, "g", 50)),
        )

        val direct =
            database.goalQueries
                .selectLinkedActivity(0)
                .executeAsList()
                .single { it.goal_id == "g" }

        assertEquals(500, direct.duration_ms)
    }

    @Test
    fun aDeletedEntryHasNoShares() {
        task("a")
        val id = entry(600)
        ledger.setAttributions(id, listOf(onTask("a", 100)))

        database.activityEntryQueries.setDeleted(deletedAt = 5, updatedAt = 5, id = id)

        assertEquals(0, trackedOn("a"))
        assertTrue(shares(id).isEmpty())
    }
}
