package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.calendar.ProjectLabels
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ProjectLabelPassTest : GoogleCopierFixture() {
    @Test
    fun aLinkedGoogleEventWithoutAColourTakesItsProjectsLabel() =
        runTest {
            database.googleCalendarQueries.insertCalendar("c1", "work", "Lavoro", 0, "owner", 0, 1, 1, 0, 0)
            database.googleLabelQueries.insertLabel("c1", "red", "Scadenze", 0, 0)
            database.projectQueries.insert("p1", "Tesi", "", "", "ACTIVE", 0, null, null, null, 0, 0, 0, 0)
            database.projectLinkQueries.insert("l1", "p1", "CALENDAR_EVENT", "", null, "v1|google|work|g1", 0, 0, 0)
            database.googleCalendarQueries.insertEvent(
                "e1",
                "c1",
                "g1",
                null,
                "Consegna",
                "",
                "",
                0,
                1,
                null,
                null,
                null,
                1,
                null,
                0,
                1,
                null,
                null,
                0,
                0,
            )
            val labels = ProjectLabels(settings)
            labels.assign("work", "red", setOf("p1"))

            ProjectLabelPass(database, labels, clock).run()

            val event = database.googleCalendarQueries.selectGoogleEvent("e1").executeAsOne()
            assertEquals("red", event.label_id)
            assertEquals("UPDATE", event.pending)
        }
}
