package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.feature.tasks.domain.BatchAction
import it.matteopinna.myroutines.feature.tasks.domain.FitFilter
import it.matteopinna.myroutines.feature.tasks.domain.TaskGrouping
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.domain.TaskView
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.saved_view_deleted
import it.matteopinna.myroutines.feature.tasks.resources.saved_view_saved
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TasksViewModelTest : TasksViewModelFixture() {
    @Test
    fun anEmptyListSaysSo() =
        runTest {
            val state = viewModel().await { true }

            assertTrue(state.isEmpty)
            assertEquals(false, state.hasTasks)
            assertEquals(today, state.today)
        }

    @Test
    fun viewProjectAndFitFiltersNarrowTheList() =
        runTest {
            seed()
            val viewModel = viewModel()
            viewModel.await { it.titles.size == 3 }

            viewModel.setView(TaskView.WAITING)
            assertEquals(setOf("Risposta"), viewModel.await { it.view == TaskView.WAITING }.titles)
            viewModel.setView(TaskView.ALL)
            viewModel.setFilter(TaskFilter.ByProject("thesis"))
            assertEquals(setOf("Capitolo"), viewModel.await { it.filter != null }.titles)
            viewModel.setFilter(null)
            viewModel.setFit(FitFilter(context = WorkContext.entries.first()))
            val fitted = viewModel.await { it.fit.isActive }

            assertEquals(setOf("Capitolo"), fitted.titles)
            assertTrue(fitted.hasTasks)
        }

    @Test
    fun aFilterOnSomethingMissingShowsEverything() =
        runTest {
            seed()
            val viewModel = viewModel()
            viewModel.await { it.titles.size == 3 }

            viewModel.setFilter(TaskFilter.ByTag("gone"))
            runCurrent()

            val state = viewModel.state.value!!
            assertNull(state.filter)
            assertEquals(3, state.titles.size)
        }

    @Test
    fun groupingAndLayoutAreRemembered() =
        runTest {
            seed()
            val viewModel = viewModel()

            viewModel.setGrouping(TaskGrouping.PRIORITY)
            viewModel.setLayout(TaskLayout.BOARD)
            viewModel.await { it.grouping == TaskGrouping.PRIORITY && it.layout == TaskLayout.BOARD }

            val reopened = viewModel().await { it.layout == TaskLayout.BOARD }
            assertEquals(TaskGrouping.PRIORITY, reopened.grouping)
        }

    @Test
    fun aMissingCustomFieldGroupingFallsBackToDates() =
        runTest {
            seed()
            val viewModel = viewModel()

            viewModel.setCustomFieldGrouping("gone")
            runCurrent()

            val state = viewModel.state.value!!
            assertEquals(TaskGrouping.DATE, state.grouping)
            assertNull(state.customFieldGroupingId)
        }

    @Test
    fun theTimelineMovesByWholeWindowsAndGoesBackToToday() =
        runTest {
            seed()
            val viewModel = viewModel()
            assertNull(viewModel.state.value!!.timeline)
            viewModel.setLayout(TaskLayout.TIMELINE)
            viewModel.await { it.timeline != null }
            viewModel.setTimelineDays(10)
            viewModel.setTimelineDays(0)
            assertEquals(
                10,
                viewModel
                    .await { it.timeline?.window?.days == 10 }
                    .timeline!!
                    .window.days,
            )

            viewModel.shiftTimeline(1)
            viewModel.await { it.timeline?.window?.start == today.plus(DatePeriod(days = 10)) }
            viewModel.timelineToday()

            viewModel.await { it.timeline?.window?.start == today }
            viewModel.startSelecting()
            viewModel.selectAll()
            runCurrent()
            assertTrue(
                viewModel.state.value!!
                    .selectedTasks
                    .isEmpty(),
                "no selection on the timeline",
            )
        }

    @Test
    fun aSavedViewIsRecognisedAppliedDeletedAndRestored() =
        runTest {
            seed()
            val viewModel = viewModel()
            viewModel.setView(TaskView.WAITING)
            viewModel.await { it.view == TaskView.WAITING }

            viewModel.saveCurrentView(" In sospeso ")
            val saved = viewModel.await { it.activeSavedView != null }.activeSavedView!!
            assertEquals("In sospeso", saved.name)
            assertEquals(Res.string.saved_view_saved, viewModel.messages.first().text)

            viewModel.setView(TaskView.ALL)
            viewModel.await { it.activeSavedView == null }
            viewModel.applySavedView(saved)
            viewModel.await { it.view == TaskView.WAITING && it.activeSavedView?.id == saved.id }

            viewModel.deleteSavedView(saved)
            viewModel.await { it.savedViews.isEmpty() }
            val message = viewModel.messages.first()
            assertEquals(Res.string.saved_view_deleted, message.text)
            assertNotNull(message.undo).invoke()

            viewModel.await { it.savedViews.map { view -> view.id } == listOf(saved.id) }
        }

    @Test
    fun aBatchWaitsForConfirmationAndThenClearsTheSelection() =
        runTest {
            seed()
            val viewModel = viewModel()
            viewModel.await { it.titles.size == 3 }
            viewModel.startSelecting()
            viewModel.selectAll()
            viewModel.await { it.selectedTasks.size == 3 }

            viewModel.requestBatch(BatchAction.Delete)
            viewModel.await { it.preview != null }
            viewModel.dismissPreview()
            assertEquals(3, viewModel.await { it.preview == null }.titles.size)

            viewModel.requestBatch(BatchAction.Delete)
            viewModel.await { it.preview != null }
            viewModel.confirmBatch()

            val after = viewModel.await { it.isEmpty }
            assertTrue(after.selectedTasks.isEmpty())
            assertNull(after.preview)
        }
}
