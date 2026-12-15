package it.matteopinna.myroutines.notifications.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AutoRulesTest {
    private val zone = TimeZone.of("Europe/Rome")

    private fun candidate(group: String, id: String) =
        AutoCandidate(
            group,
            ReminderTargetType.EVENT,
            AnchorOccurrence(id, ReminderAnchor.START, LocalDate(2026, 12, 16), null, zone, "Titolo"),
        )

    @Test
    fun rulesSurviveTheirTextForm() {
        val rules = mapOf("event:g:1" to listOf(60, 10), "task:none" to listOf(0), "off" to emptyList())
        assertEquals(
            mapOf("event:g:1" to listOf(10, 60), "task:none" to listOf(0)),
            AutoRules.parse(AutoRules.format(rules)),
        )
        assertTrue(AutoRules.parse(null).isEmpty())
        assertTrue(AutoRules.parse("garbage\nkey\tx,-5").isEmpty())
    }

    @Test
    fun oneReminderPerOffsetForTheItemsOfTheGroupOnly() {
        val made =
            AutoRules.remindersFor(
                mapOf("a" to listOf(10, 60)),
                listOf(candidate("a", "e1"), candidate("b", "e2")),
                handSet = emptySet(),
            )
        assertEquals(listOf(10, 60), made.map { it.spec.offsetMinutes })
        assertEquals(setOf("e1"), made.map { it.target.id }.toSet())
    }

    @Test
    fun anItemWithAReminderSetByHandKeepsOnlyThat() {
        val made = AutoRules.remindersFor(mapOf("a" to listOf(10)), listOf(candidate("a", "e1")), handSet = setOf("e1"))
        assertTrue(made.isEmpty())
    }
}
