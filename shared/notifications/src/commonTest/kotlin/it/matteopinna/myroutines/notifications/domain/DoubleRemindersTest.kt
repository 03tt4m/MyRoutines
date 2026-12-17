package it.matteopinna.myroutines.notifications.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

class DoubleRemindersTest {
    private val day = LocalDate(2026, 12, 16)
    private val half = LocalTime(9, 30)

    private fun occurrence(
        id: String,
        anchor: ReminderAnchor,
        time: LocalTime? = null,
        title: String = "Parrucchiere",
    ) = AnchorOccurrence(id, anchor, day, time, TimeZone.UTC, title)

    private fun reminder(
        id: String,
        type: ReminderTargetType,
        target: String,
        anchor: ReminderAnchor,
        offset: Int = 0,
    ) =
        Reminder(id, ReminderTarget(type, target), ReminderSpec(anchor, offset))

    private fun auto(target: String, anchor: ReminderAnchor, type: ReminderTargetType = ReminderTargetType.TASK) =
        reminder("auto:$target:$anchor:0", type, target, anchor)

    private fun rung(reminders: List<Reminder>, vararg occurrences: Pair<ReminderTargetType, AnchorOccurrence>) =
        schedule(reminders, occurrences.groupBy({ it.first }, { it.second }), 9 * 60).map { it.reminder.id }

    @Test
    fun aTaskDueAndPlannedTheSameDayRingsOnceAtItsTime() {
        val rung =
            rung(
                listOf(auto("t", ReminderAnchor.DUE), auto("t", ReminderAnchor.PLANNED)),
                ReminderTargetType.TASK to occurrence("t", ReminderAnchor.DUE),
                ReminderTargetType.TASK to occurrence("t", ReminderAnchor.PLANNED, half),
            )

        assertEquals(listOf("auto:t:PLANNED:0"), rung)
    }

    @Test
    fun aTaskAndAnEventWithTheSameNameRingOnce() {
        val rung =
            rung(
                listOf(auto("t", ReminderAnchor.DUE), auto("e", ReminderAnchor.START, ReminderTargetType.EVENT)),
                ReminderTargetType.TASK to occurrence("t", ReminderAnchor.DUE, title = "parrucchiere "),
                ReminderTargetType.EVENT to occurrence("e", ReminderAnchor.START, half),
            )

        assertEquals(listOf("auto:e:START:0"), rung)
    }

    @Test
    fun twoTimesOfTheSameDayBothRing() {
        val rung =
            rung(
                listOf(auto("t", ReminderAnchor.PLANNED), auto("e", ReminderAnchor.START, ReminderTargetType.EVENT)),
                ReminderTargetType.TASK to occurrence("t", ReminderAnchor.PLANNED, LocalTime(21, 0)),
                ReminderTargetType.EVENT to occurrence("e", ReminderAnchor.START, half),
            )

        assertEquals(2, rung.size)
    }

    @Test
    fun handSetRemindersAtDifferentMomentsAllStay() {
        val rung =
            rung(
                listOf(
                    reminder("before", ReminderTargetType.TASK, "t", ReminderAnchor.DUE, offset = 24 * 60),
                    reminder("day", ReminderTargetType.TASK, "t", ReminderAnchor.PLANNED),
                    reminder("same", ReminderTargetType.TASK, "t", ReminderAnchor.DUE),
                ),
                ReminderTargetType.TASK to occurrence("t", ReminderAnchor.DUE),
                ReminderTargetType.TASK to occurrence("t", ReminderAnchor.PLANNED),
            )

        assertEquals(listOf("before", "same"), rung)
    }

    @Test
    fun differentNamesAreNotTouched() {
        val rung =
            rung(
                listOf(auto("t", ReminderAnchor.DUE), auto("e", ReminderAnchor.START, ReminderTargetType.EVENT)),
                ReminderTargetType.TASK to occurrence("t", ReminderAnchor.DUE),
                ReminderTargetType.EVENT to occurrence("e", ReminderAnchor.START, half, title = "Dentista"),
            )

        assertEquals(2, rung.size)
    }
}
