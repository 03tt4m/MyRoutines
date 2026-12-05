package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.error_end
import it.matteopinna.myroutines.feature.calendar.resources.error_title
import it.matteopinna.myroutines.feature.calendar.resources.event_deleted
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class EventEditorViewModelTest : EventEditorViewModelFixture() {
    @Test
    fun aNewEventLastsAnHourFromNine() =
        runTest {
            val draft = editor().draft.value!!

            assertEquals(day, draft.startDate)
            assertEquals(LocalTime(9, 0), draft.startTime)
            assertEquals(LocalTime(10, 0), draft.endTime)
        }

    @Test
    fun aSuggestionFromTheInboxFillsTitleAndTime() =
        runTest {
            val prefill =
                InboxDraft("item", ConversionType.EVENT, "Dentista", "", date = day, time = LocalTime(15, 0))

            val draft = editor(prefill = prefill).draft.value!!

            assertEquals("Dentista", draft.title)
            assertEquals(LocalTime(15, 0), draft.startTime)
            assertEquals(LocalTime(16, 0), draft.endTime)
        }

    @Test
    fun movingTheStartKeepsTheLengthEvenAcrossMidnight() =
        runTest {
            val viewModel = editor()

            viewModel.setStart(day, LocalTime(23, 30))
            val draft = viewModel.draft.value!!

            assertEquals(LocalDate(2027, 1, 16), draft.endDate)
            assertEquals(LocalTime(0, 30), draft.endTime)
        }

    @Test
    fun savingWithoutATitleOrWithAnEndBeforeTheStartSaysWhy() =
        runTest {
            val viewModel = editor()

            viewModel.save(EditScope.ALL) { error("not saved") }
            assertEquals(Res.string.error_title, viewModel.messages.first().text)
            viewModel.update { it.copy(title = "Visita") }
            viewModel.setEnd(day, LocalTime(8, 0))
            viewModel.save(EditScope.ALL) { error("not saved") }

            assertEquals(Res.string.error_end, viewModel.messages.first().text)
        }

    @Test
    fun savingStoresTheEventAndItsProject() =
        runTest {
            val viewModel = editor()
            viewModel.update { it.copy(title = "Visita") }
            viewModel.setProject("thesis")

            val id = viewModel.saved()

            assertEquals("Visita", events.observe(id).first()!!.title)
            assertEquals("thesis", links.links.value[ProjectCalendarEventReference.internal(id)])
        }

    @Test
    fun aDeletedEventComesBackWithUndo() =
        runTest {
            val id = create()
            val viewModel = editor(id)
            val closed = MutableStateFlow(false)

            viewModel.delete(EditScope.ALL) { closed.value = true }
            closed.first { it }
            assertNull(events.observe(id).first())
            val message = viewModel.messages.first()
            assertEquals(Res.string.event_deleted, message.text)
            message.undo!!.invoke()

            assertNotNull(events.observe(id).first { it != null })
        }
}
