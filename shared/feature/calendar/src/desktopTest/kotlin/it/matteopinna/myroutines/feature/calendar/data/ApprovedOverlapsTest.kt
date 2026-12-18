package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.feature.calendar.domain.planner.TripAlert
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ApprovedOverlapsTest {
    private val today = LocalDate(2026, 12, 18)
    private val overTrip = TripAlert.OverTrip("Dentista", "Tragitto per Jesi")
    private val notice = TripNotice(overTrip)

    @Test
    fun anApprovedOverlapIsHiddenOnItsDayOnly() =
        runTest {
            val approved = ApprovedOverlaps(FakeSettings())
            approved.approve(ApprovedOverlaps.keyOf(today, overTrip), today)

            val set = approved.observe().first()
            assertEquals(emptyList(), listOf(notice).notApproved(today, set))
            assertEquals(listOf(notice), listOf(notice).notApproved(today.plusDays(1), set))
        }

    @Test
    fun restoringBringsTheWarningBack() =
        runTest {
            val approved = ApprovedOverlaps(FakeSettings())
            val key = ApprovedOverlaps.keyOf(today, overTrip)
            approved.approve(key, today)
            approved.approve(key, today)
            approved.restore(key)

            assertEquals(listOf(notice), listOf(notice).notApproved(today, approved.observe().first()))
        }

    @Test
    fun approvalsOfDaysLongPastAreDroppedWhenANewOneIsSaved() =
        runTest {
            val approved = ApprovedOverlaps(FakeSettings())
            val old = ApprovedOverlaps.keyOf(today.plusDays(-30), overTrip)
            val recent = ApprovedOverlaps.keyOf(today.plusDays(-3), overTrip)
            approved.approve(old, today.plusDays(-30))
            approved.approve(recent, today.plusDays(-3))
            approved.approve(ApprovedOverlaps.keyOf(today, overTrip), today)

            val kept = approved.observe().first()
            assertTrue(old !in kept && recent in kept)
        }

    @Test
    fun titlesWithTheSeparatorDoNotBreakTheKey() {
        val first = ApprovedOverlaps.keyOf(today, TripAlert.OverWay("A|B", "C"))
        val second = ApprovedOverlaps.keyOf(today, TripAlert.OverWay("A", "B|C"))
        assertNotEquals(first, second)
    }

    private fun LocalDate.plusDays(days: Int) = LocalDate.fromEpochDays(toEpochDays() + days)
}
