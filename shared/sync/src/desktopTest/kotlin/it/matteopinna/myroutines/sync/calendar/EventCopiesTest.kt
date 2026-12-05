package it.matteopinna.myroutines.sync.calendar

import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EventCopiesTest {
    private val source =
        CopySource(
            id = "0193a1b2-c3d4-7e5f-8a9b-0c1d2e3f4a5b",
            title = "Corsa",
            notes = "",
            location = "",
            kind = "EVENT",
            startDate = "2026-11-29",
            startMinute = null,
            endDate = "2026-11-29",
            endMinute = null,
            timeZone = "Europe/Rome",
            recurrence = "WEEKLY",
            interval = 2,
            days = 1 or 16,
            until = null,
            excludedDates = "",
        )

    @Test
    fun weeklySeriesStartsOnAChosenDayAndAllDayEndsTheNextDay() {
        // 29 November 2026 is a Sunday, not among Monday and Friday: Google would count it, so the copy starts Monday.
        val copy = EventCopies.copyOf(source, "calendar-owner@example.com", includeBlocks = false)!!
        assertEquals(
            "2026-11-30",
            copy.body["start"]!!
                .jsonObject["date"]!!
                .jsonPrimitive.content,
        )
        assertEquals(
            "2026-12-01",
            copy.body["end"]!!
                .jsonObject["date"]!!
                .jsonPrimitive.content,
        )
        assertEquals(
            "RRULE:FREQ=WEEKLY;INTERVAL=2;BYDAY=MO,FR;WKST=MO",
            copy.body["recurrence"]!!
                .jsonArray
                .single()
                .jsonPrimitive.content,
        )
    }

    @Test
    fun onlyEventsAndChosenBlocksAreCopied() {
        assertNull(EventCopies.copyOf(source.copy(kind = "BUFFER"), "c", includeBlocks = true))
        assertNull(EventCopies.copyOf(source.copy(kind = "BLOCK"), "c", includeBlocks = false))
        assertTrue(EventCopies.copyOf(source.copy(kind = "BLOCK"), "c", includeBlocks = true) != null)
    }

    @Test
    fun copiesAreRecognisedWithTheirOccurrences() {
        val id = EventCopies.googleId(source.id)
        assertTrue(EventCopies.isCopy(id))
        assertTrue(EventCopies.isCopy("${id}_20261130"))
        assertTrue(!EventCopies.isCopy("abc123def456ghi789jkl012mn"))
    }

    @Test
    fun theHashChangesWithTheContentAndTheCalendar() {
        val a = EventCopies.copyOf(source, "c1", false)!!.hash
        assertEquals(a, EventCopies.copyOf(source, "c1", false)!!.hash)
        assertTrue(a != EventCopies.copyOf(source, "c2", false)!!.hash)
        assertTrue(a != EventCopies.copyOf(source.copy(title = "Nuoto"), "c1", false)!!.hash)
    }

    @Test
    fun copyRulesUseProjectThenCategoryThenGlobalFallback() {
        val classified = source.copy(projectIds = setOf("project"), categoryIds = setOf("task", "project-category"))
        val categoryRules = mapOf("task" to true, "project-category" to false)

        assertTrue(CopyRulePreferences().shouldCopy(classified))
        assertTrue(
            CopyRulePreferences(
                categories = categoryRules,
                projects = mapOf("project" to true),
            ).shouldCopy(classified),
        )
        assertFalse(CopyRulePreferences(categories = categoryRules).shouldCopy(classified))
        assertFalse(
            CopyRulePreferences(projects = mapOf("included-project" to true, "excluded-project" to false))
                .shouldCopy(classified.copy(projectIds = setOf("included-project", "excluded-project"))),
        )
        assertFalse(
            CopyRulePreferences(
                categories = mapOf("task" to true),
                projects = mapOf("project" to false),
            ).shouldCopy(classified),
        )
        assertFalse(CopyRulePreferences().shouldCopy(classified.copy(projectIds = emptySet()), fallback = false))
        assertEquals(
            categoryRules,
            CopyRulePreferences.decode(CopyRulePreferences(categories = categoryRules).encode()).categories,
        )
    }
}

class CopyElectionTest {
    private fun device(id: String, ready: Boolean = true, seenAt: Long = 1_000, createdAt: Long = 0) =
        CopyDevice(id, ready, seenAt, createdAt)

    @Test
    fun primaryFirstThenTheSparesInOrder() {
        val devices = listOf(device("a"), device("b"), device("c", createdAt = 5), device("d", createdAt = 1))
        assertEquals("b", CopyElection.copier(listOf("b", "a"), devices, 1_000, 100))
        assertEquals(
            "a",
            CopyElection.copier(
                listOf("b", "a"),
                devices.map {
                    if (it.id ==
                        "b"
                    ) {
                        it.copy(seenAt = 0)
                    } else {
                        it
                    }
                },
                1_000,
                100,
            ),
        )
        assertEquals("d", CopyElection.copier(emptyList(), devices.filter { it.id in setOf("c", "d") }, 1_000, 100))
        assertNull(CopyElection.copier(listOf("a"), listOf(device("a", ready = false)), 1_000, 100))
    }
}
