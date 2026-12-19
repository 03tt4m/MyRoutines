package it.matteopinna.myroutines.sync.calendar

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val CALENDAR = "calendar-owner@example.com"

/** The text and colour that set the tasks apart on Calendar: off unless the user turns them on (decision 9a). */
class GoogleCopierTaskLookTest : GoogleCopierFixture() {
    private fun copied(): JsonObject = google.events.getValue(CALENDAR to googleId)

    private fun JsonObject.text(name: String): String? = this[name]?.jsonPrimitive?.content

    @Test
    fun withoutTheSettingATaskLooksLikeAnyEvent() =
        runTest {
            calendar(CALENDAR)
            task(minutes = 30, minute = 540)
            enable(CALENDAR)

            copier.run()

            assertEquals("Studio", copied().text("summary"))
            assertNull(copied().text("colorId"))
        }

    @Test
    fun theTextAndTheColourGoOnTheCopy() =
        runTest {
            calendar(CALENDAR)
            task(minutes = 30, minute = 540)
            enable(CALENDAR)
            settings.put(CopySettings.TASK_PREFIX, CopySettings.DEFAULT_TASK_PREFIX)
            settings.put(CopySettings.TASK_COLOR, "5")

            copier.run()

            assertEquals("Attività: Studio", copied().text("summary"))
            assertEquals("5", copied().text("colorId"))
        }

    @Test
    fun turningTheTextOffLaterUpdatesTheCopy() =
        runTest {
            calendar(CALENDAR)
            task(minutes = 30, minute = 540)
            enable(CALENDAR)
            settings.put(CopySettings.TASK_PREFIX, CopySettings.DEFAULT_TASK_PREFIX)
            copier.run()

            settings.put(CopySettings.TASK_PREFIX, "")
            copier.run()

            assertEquals("Studio", copied().text("summary"))
        }
}
