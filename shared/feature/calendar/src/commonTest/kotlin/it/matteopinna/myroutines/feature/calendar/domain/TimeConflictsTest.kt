package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TimeConflictsTest {
    private val day = LocalDate(2026, 12, 3)
    private val next = LocalDate(2026, 12, 4)
    private val window: (LocalDate) -> DayWindow = { DayWindow(LocalTime(8, 0), LocalTime(20, 0)) }

    private fun at(date: LocalDate, hour: Int, minute: Int = 0) = LocalDateTime(date, LocalTime(hour, minute))

    private fun item(
        title: String,
        type: ItemType,
        start: LocalDateTime,
        end: LocalDateTime,
        allDay: Boolean = false,
    ) = CalendarItem("$title-$start", ItemRef.Activity(title), type, title, start, end, allDay)

    @Test
    fun nothingAroundMeansNoConflictAndNoProposal() {
        val check = TimeConflicts.check(at(day, 10), at(day, 11), emptyList(), window)
        assertEquals(ConflictCheck.NONE, check)
    }

    @Test
    fun anAppointmentIsSeriousABlockOrARoutineIsLight() {
        val items =
            listOf(
                item("Dentista", ItemType.GOOGLE, at(day, 10), at(day, 11)),
                item("Studio", ItemType.BLOCK, at(day, 10, 30), at(day, 12)),
                item("Corsa", ItemType.ROUTINE, at(day, 9, 30), at(day, 10, 15)),
            )
        val check = TimeConflicts.check(at(day, 10), at(day, 11), items, window)
        assertTrue(check.serious)
        assertEquals(listOf("Dentista", "Corsa", "Studio"), check.conflicts.map { it.title })
        assertEquals(
            listOf(ConflictSeverity.SERIOUS, ConflictSeverity.LIGHT, ConflictSeverity.LIGHT),
            check.conflicts.map { it.severity },
        )
    }

    @Test
    fun aShortOverlapWithAnAppointmentIsLight() {
        val items = listOf(item("Riunione", ItemType.EVENT, at(day, 9), at(day, 10, 15)))
        val check = TimeConflicts.check(at(day, 10), at(day, 11), items, window)
        assertFalse(check.serious)
        assertEquals(ConflictSeverity.LIGHT, check.conflicts.single().severity)
    }

    @Test
    fun anEventTheUserSkipsTakesNoTimeWhileAnUnsureOneDoes() {
        val meeting = item("Riunione", ItemType.EVENT, at(day, 10), at(day, 11))
        val skipped = listOf(meeting.copy(presence = Presence.ABSENT))
        assertEquals(ConflictCheck.NONE, TimeConflicts.check(at(day, 10), at(day, 11), skipped, window))
        val unsure = listOf(meeting.copy(presence = Presence.UNSURE))
        assertTrue(TimeConflicts.check(at(day, 10), at(day, 11), unsure, window).serious)
    }

    @Test
    fun deadlinesActivityAndAllDayItemsNeverClash() {
        val items =
            listOf(
                item("Consegna", ItemType.DEADLINE, at(day, 0), at(day, 0), allDay = true),
                item("Ferie", ItemType.EVENT, at(day, 0), at(day, 0), allDay = true),
                item("Registrato", ItemType.ACTIVITY, at(day, 10), at(day, 11)),
                item("Libero", ItemType.GOOGLE_FREE, at(day, 10), at(day, 11)),
            )
        assertEquals(ConflictCheck.NONE, TimeConflicts.check(at(day, 10), at(day, 11), items, window))
    }

    @Test
    fun aQuickTaskWithoutAPlaceSitsOverAnEventWithoutClashing() {
        val quick = item("Chiama", ItemType.PLANNED_TASK, at(day, 10), at(day, 10, 5)).copy(overlapsFreely = true)
        assertEquals(ConflictCheck.NONE, TimeConflicts.check(at(day, 10), at(day, 11), listOf(quick), window))
    }

    @Test
    fun anyOtherTimedTaskStillClashes() {
        val task = item("Chiama", ItemType.PLANNED_TASK, at(day, 10), at(day, 10, 30))
        val check = TimeConflicts.check(at(day, 10), at(day, 11), listOf(task), window)
        assertEquals(listOf("Chiama"), check.conflicts.map { it.title })
    }

    @Test
    fun onlyQuickTasksOverAnAppointmentAreDrawnOnTop() {
        fun quick(title: String, hour: Int) =
            item(title, ItemType.PLANNED_TASK, at(day, hour), at(day, hour, 5)).copy(overlapsFreely = true)
        val items =
            listOf(
                item("Dentista", ItemType.GOOGLE, at(day, 10), at(day, 11)),
                item("Studio", ItemType.BLOCK, at(day, 14), at(day, 15)),
                quick("sopra", 10),
                quick("dopo", 11),
                quick("sul blocco", 14),
            )
        assertEquals(setOf("sopra-${at(day, 10)}"), overEvents(items, day))
    }

    @Test
    fun proposesLaterEarlierAndTheSameTimeTomorrow() {
        val items =
            listOf(
                item("Riunione", ItemType.EVENT, at(day, 9, 45), at(day, 11, 10)),
                item("Pranzo", ItemType.EVENT, at(day, 12, 30), at(day, 13, 30)),
            )
        val check = TimeConflicts.check(at(day, 10), at(day, 11), items, window)
        assertEquals(
            listOf(
                TimeSlot(at(day, 11, 10), at(day, 12, 10)),
                TimeSlot(at(day, 8, 45), at(day, 9, 45)),
                TimeSlot(at(next, 10), at(next, 11)),
            ),
            check.alternatives,
        )
    }

    @Test
    fun laterTimesRoundUpToFiveMinutesAndSkipGapsTooShort() {
        val items =
            listOf(
                item("A", ItemType.EVENT, at(day, 8), at(day, 10, 2)),
                item("B", ItemType.EVENT, at(day, 10, 40), at(day, 11, 3)),
            )
        val check = TimeConflicts.check(at(day, 9), at(day, 9, 30), items, window)
        // 10:02-10:40 rounds to 10:05; 30 minutes fit until 10:35. Nothing is free earlier in the window.
        assertEquals(
            listOf(TimeSlot(at(day, 10, 5), at(day, 10, 35)), TimeSlot(at(next, 9), at(next, 9, 30))),
            check.alternatives,
        )
    }

    @Test
    fun tomorrowFallsBackToItsFirstFreeTime() {
        val items =
            listOf(
                item("Oggi", ItemType.EVENT, at(day, 8), at(day, 20)),
                item("Domani", ItemType.GOOGLE, at(next, 9), at(next, 12)),
            )
        val check = TimeConflicts.check(at(day, 10), at(day, 11), items, window)
        assertEquals(listOf(TimeSlot(at(next, 8), at(next, 9))), check.alternatives)
    }

    @Test
    fun theDraftsOwnHoursStayUsableOutsideTheWindow() {
        val items = listOf(item("Cena", ItemType.EVENT, at(day, 21), at(day, 22)))
        val check = TimeConflicts.check(at(day, 21, 30), at(day, 22, 30), items, window)
        assertEquals(
            listOf(TimeSlot(at(day, 20), at(day, 21)), TimeSlot(at(next, 21, 30), at(next, 22, 30))),
            check.alternatives,
        )
    }

    @Test
    fun aDraftOverMidnightGetsNoProposals() {
        val items = listOf(item("Turno", ItemType.EVENT, at(day, 22), at(next, 2)))
        val check = TimeConflicts.check(at(day, 23), at(next, 1), items, window)
        assertTrue(check.serious)
        assertTrue(check.alternatives.isEmpty())
    }
}
