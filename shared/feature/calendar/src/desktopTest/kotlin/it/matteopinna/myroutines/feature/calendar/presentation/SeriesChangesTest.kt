package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.calendar.data.SqlCalendarRepositoriesFixture
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.movedBy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class SeriesChangesTest : SqlCalendarRepositoriesFixture() {
    @Test
    fun aChangeToASeriesWaitsForTheAnswer() =
        runTest {
            val id = save(weekly)
            val changes =
                SeriesChanges(events, google, null, null, MessageQueue(), CoroutineScope(Dispatchers.Unconfined))

            changes.event(events.observe(id).first()!!, monday) { it.movedBy(0, 60) }

            val question = checkNotNull(changes.question.value)
            assertEquals(EditScope.entries, question.scopes)
            // Nothing is written until the answer.
            assertEquals(LocalTime(9, 0), events.observe(id).first()!!.startTime)
            question.onScope(EditScope.ALL)
            assertEquals(LocalTime(10, 0), events.observe(id).first()!!.startTime)
            assertEquals(null, changes.question.value)
        }
}
