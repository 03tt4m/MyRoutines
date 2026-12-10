package it.matteopinna.myroutines.feature.calendar.presentation.planner

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
class PlannerMorningProposalTest : PlannerMorningProposalFixture() {
    @Test
    fun switchedOffNeverProposes() =
        runTest {
            insertTask()
            val viewModel = planner()
            viewModel.state.filterNotNull().first { it.plan.blocks.isNotEmpty() }
            runCurrent()
            assertFalse(viewModel.shouldProposeMorningPlan.value)
        }

    @Test
    fun nothingToPlanDoesNotPropose() =
        runTest {
            settings.put(ENABLED, "true")
            val viewModel = planner()
            viewModel.state.filterNotNull().first()
            runCurrent()
            assertFalse(viewModel.shouldProposeMorningPlan.value)
        }

    @Test
    fun anAnswerFromYesterdayOrAnUnreadableOneProposesAgain() =
        runTest {
            insertTask()
            settings.put(ENABLED, "true")
            settings.put(ANSWERED_ON, "2026-11-01")
            val viewModel = planner()
            viewModel.shouldProposeMorningPlan.first { it }
            settings.put(ANSWERED_ON, day.toString())
            viewModel.shouldProposeMorningPlan.first { !it }
            settings.put(ANSWERED_ON, "non una data")
            viewModel.shouldProposeMorningPlan.first { it }
        }

    @Test
    fun notNowHidesItWithoutWritingAnything() =
        runTest {
            insertTask()
            settings.put(ENABLED, "true")
            val viewModel = planner()
            viewModel.shouldProposeMorningPlan.first { it }

            viewModel.dismissMorningProposal()

            viewModel.shouldProposeMorningPlan.first { !it }
            assertEquals(day, source.observeLastProposeDate().first())
            assertEquals(emptyList(), events.observeBetween(day, day).first())
        }

    @Test
    fun applyingWritesTheBlocksAndAnswersForToday() =
        runTest {
            insertTask()
            settings.put(ENABLED, "true")
            val viewModel = planner()
            viewModel.shouldProposeMorningPlan.first { it }
            assertNull(source.observeLastProposeDate().first())

            viewModel.applyMorningProposal()

            viewModel.shouldProposeMorningPlan.first { !it }
            assertEquals(day, source.observeLastProposeDate().first())
            assertEquals(listOf("t1"), events.observeBetween(day, day).first().map { it.taskId })
        }

    @Test
    fun theAutomaticLevelWritesTheBlocksByItselfAndOffersNothing() =
        runTest {
            insertTask()
            settings.put("planner.automation", "AUTOMATIC")
            val viewModel = planner()
            backgroundScope.launch { viewModel.shouldProposeMorningPlan.collect {} }

            val written = events.observeBetween(day, day).first { it.isNotEmpty() }

            assertEquals(listOf("t1"), written.map { it.taskId })
            assertEquals(day, source.observeLastProposeDate().first { it != null })
            assertFalse(viewModel.shouldProposeMorningPlan.value)
        }

    @Test
    fun onlyTheAutomaticLevelRewritesTheAppliedBlocksAfterAChange() =
        runTest {
            insertTask()
            settings.put("planner.automation", "SEMI_AUTOMATIC")
            val viewModel = planner()
            val first = events.observeBetween(day, day).first { it.isNotEmpty() }

            viewModel.toggleExcluded("t1")
            runCurrent()
            assertEquals(first, events.observeBetween(day, day).first())

            settings.put("planner.automation", "AUTOMATIC")
            assertEquals(emptyList(), events.observeBetween(day, day).first { it.isEmpty() })
        }

    @Test
    fun afterMidnightTheOfferReturnsOnTheNewDay() =
        runTest {
            insertTask()
            settings.put(ENABLED, "true")
            val viewModel = planner()
            viewModel.shouldProposeMorningPlan.first { it }
            viewModel.dismissMorningProposal()
            viewModel.shouldProposeMorningPlan.first { !it }

            instant = nextDay.atStartOfDayIn(zone) + 5.minutes
            advanceTimeBy(10.minutes)
            runCurrent()
            // The screen still shows yesterday: no offer for a past day.
            assertFalse(viewModel.shouldProposeMorningPlan.value)

            viewModel.goToday()
            viewModel.shouldProposeMorningPlan.first { it }
        }
}
