package it.matteopinna.myroutines.feature.routines.presentation

import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.StepState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days

@OptIn(ExperimentalCoroutinesApi::class)
class RoutineHistoryViewModelTest {
    private val fixture = RoutineViewModelFixture()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(routineId: String) =
        RoutineHistoryViewModel(routineId, fixture.routines, fixture.runs, fixture.clock, SystemZoneProvider)

    private suspend fun history(routineId: String) = viewModel(routineId).state.filterNotNull().first()

    private suspend fun finishedRun(routineId: String): String =
        fixture.startedRun(routineId).also { fixture.runs.finish(it, "") }

    @Test
    fun aRoutineNeverRunHasAnEmptyHistory() =
        runTest {
            val state = history(fixture.savedRoutine("Vuota"))

            assertEquals("Vuota", state.routine.title)
            assertTrue(state.runs.isEmpty())
        }

    @Test
    fun aRunStillOpenIsListedWithoutAnEnd() =
        runTest {
            val routineId = fixture.savedRoutine()
            val runId = fixture.startedRun(routineId)
            val step =
                fixture.runs
                    .observe(runId)
                    .first()!!
                    .steps
                    .first { !it.isPhase }
            fixture.runs.setStep(runId, step.id, StepState.DONE)

            val run = history(routineId).runs.single()

            assertNull(run.endedAt)
            assertEquals(RunState.RUNNING, run.state)
        }

    @Test
    fun runsOfFollowingDaysAreListedNewestFirst() =
        runTest {
            val routineId = fixture.savedRoutine()
            val first = finishedRun(routineId)
            fixture.now += 1.days
            val second = finishedRun(routineId)

            val runs = history(routineId).runs

            assertEquals(listOf(second, first), runs.map { it.id })
            assertEquals(runs.last().day.plus(1, DateTimeUnit.DAY), runs.first().day)
        }

    @Test
    fun theRunsOfOtherRoutinesAreLeftOut() =
        runTest {
            val routineId = fixture.savedRoutine("Mia")
            finishedRun(fixture.savedRoutine("Altra"))

            assertTrue(history(routineId).runs.isEmpty())
        }

    @Test
    fun anUnknownRoutineLoadsNothing() =
        runTest {
            val viewModel = viewModel("missing")

            assertNull(withTimeoutOrNull(WAIT_MS) { viewModel.state.filterNotNull().first() })
        }

    private companion object {
        const val WAIT_MS = 1_000L
    }
}
