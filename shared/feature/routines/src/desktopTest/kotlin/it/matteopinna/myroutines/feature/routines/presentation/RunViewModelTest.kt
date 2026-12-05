package it.matteopinna.myroutines.feature.routines.presentation

import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.StepState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@OptIn(ExperimentalCoroutinesApi::class)
class RunViewModelTest {
    private val fixture = RoutineViewModelFixture()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun runViewModel() =
        RunViewModel(fixture.startedRun(fixture.savedRoutine()), fixture.runs, fixture.routines, fixture.clock)

    @Test
    fun aTapMarksTheStepDoneAndASecondTapUndoesIt() =
        runTest {
            val viewModel = runViewModel()
            viewModel.state.launchIn(backgroundScope)
            val first = assertNotNull(viewModel.state.first { it != null }).run.steps.first { !it.isPhase }

            viewModel.toggle(first)
            val done =
                viewModel.state.first { s ->
                    s?.run?.steps?.any { it.id == first.id && it.state == StepState.DONE } ==
                        true
                }
            assertNotNull(done)

            viewModel.toggle(done.run.steps.first { it.id == first.id })
            viewModel.state.first { s ->
                s?.run?.steps?.any { it.id == first.id && it.state == StepState.PENDING } ==
                    true
            }
        }

    @Test
    fun addedStepsShowUpAndFinishingReportsTheFinalState() =
        runTest {
            val viewModel = runViewModel()
            viewModel.state.launchIn(backgroundScope)
            viewModel.addStep("Caffè")
            val withCoffee = viewModel.state.first { s -> s?.run?.steps?.any { it.title == "Caffè" } == true }
            assertNotNull(withCoffee)

            var finished: RunState? = null
            viewModel.finish("") { finished = it }.join()
            assertNotNull(finished)
            assertEquals(false, finished!!.isActive)
        }
}
