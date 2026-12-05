package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

class SeriesEditTest {
    // A Tuesday.
    private val original =
        CalendarEvent(
            id = "e",
            title = "Riunione",
            startDate = LocalDate(2026, 12, 1),
            startTime = LocalTime(9, 0),
            endTime = LocalTime(10, 0),
            timeZone = TimeZone.UTC,
            recurrence = Recurrence(Frequency.WEEKLY, days = setOf(DayOfWeek.TUESDAY)),
        )

    private fun scopes(edited: CalendarEvent, ruleKnown: Boolean = true) =
        seriesEditScopes(original, edited, ruleKnown)

    @Test
    fun aNewTitleOrTimeMayGoToAnyScope() {
        val edited = original.copy(title = "Altro", startTime = LocalTime(8, 0))

        assertEquals(listOf(EditScope.THIS, EditScope.FOLLOWING, EditScope.ALL), scopes(edited))
    }

    @Test
    fun aNewRuleCannotGoToOneEventOnly() {
        val edited = original.copy(recurrence = Recurrence(Frequency.DAILY))

        assertEquals(listOf(EditScope.FOLLOWING, EditScope.ALL), scopes(edited))
    }

    @Test
    fun allDayAndAnUnknownRuleLimitTheChangeToThisEvent() {
        assertEquals(listOf(EditScope.THIS), scopes(original.withAllDay(true)))
        val moved = original.withStart(LocalDate(2026, 12, 2), original.startTime)
        assertEquals(listOf(EditScope.THIS), scopes(moved, ruleKnown = false))
    }

    @Test
    fun aNewRuleTogetherWithAllDayFitsNoChoice() {
        val edited = original.withAllDay(true).copy(recurrence = Recurrence(Frequency.DAILY))

        assertEquals(emptyList(), scopes(edited))
    }

    @Test
    fun movingTheDayMovesTheWeekdaysOfTheSeries() {
        val edited = original.withStart(LocalDate(2026, 12, 3), original.startTime)

        val series = edited.asSeriesEdit(original)

        assertEquals(setOf(DayOfWeek.THURSDAY), series.recurrence.days)
        assertEquals(edited.startDate, series.startDate)
    }

    @Test
    fun aRuleChosenByTheUserIsKeptEvenIfTheDayMoved() {
        val chosen = Recurrence(Frequency.WEEKLY, days = setOf(DayOfWeek.FRIDAY))
        val edited = original.withStart(LocalDate(2026, 12, 3), original.startTime).copy(recurrence = chosen)

        assertEquals(chosen, edited.asSeriesEdit(original).recurrence)
    }
}
