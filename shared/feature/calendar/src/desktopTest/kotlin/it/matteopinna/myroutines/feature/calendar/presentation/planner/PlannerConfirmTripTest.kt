package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.goals.GoalPush
import it.matteopinna.myroutines.core.goals.GoalSignals
import it.matteopinna.myroutines.core.routine.RoutinePlanCandidate
import it.matteopinna.myroutines.core.routine.RoutineSignals
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.core.rule.RuleContext
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.Movement
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.database.TravelBook
import it.matteopinna.myroutines.database.placeRepository
import it.matteopinna.myroutines.feature.calendar.data.AutoTrips
import it.matteopinna.myroutines.feature.calendar.data.InsertedTrips
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class PlannerConfirmTripTest : PlannerViewModelFixture() {
    private val places = placeRepository(database, outbox, ids, dispatchers, clock)

    @Test
    fun confirmingATaskWritesItsTripWhichFollowsTheTask() =
        runTest {
            val home = save("Casa")
            val office = save("Sede")
            places.saveMovement(Movement("", home, office, 20, 0, 0, null, 1, "CAR"))
            insertTask("report", office)
            val inserted = InsertedTrips(settings)
            val trips = AutoTrips(events, places, TravelBook(places, null), inserted, SystemZoneProvider)
            val viewModel =
                PlannerViewModel(
                    events,
                    feed,
                    google,
                    source,
                    clock,
                    SystemZoneProvider,
                    NoGoals,
                    NoRoutineSignals,
                    places = places,
                    autoTrips = trips,
                )
            val collector = backgroundScope.launch { viewModel.state.collect {} }
            viewModel.state.filterNotNull().first { it.plan.blocks.isNotEmpty() }

            viewModel.schedule.placeAt("report", 600)

            assertEquals(listOf("10:00"), tripEnds())
            val placed =
                viewModel.state.filterNotNull().first { state ->
                    state.timeline.any { it.type == ItemType.PLANNED_TASK && !it.allDay }
                }
            assertEquals("Sede", placed.timeline.first { it.type == ItemType.PLANNED_TASK }.location)

            viewModel.schedule.move("report", 720)
            assertEquals(listOf("12:00"), tripEnds())

            viewModel.schedule.unschedule("report")
            assertEquals(emptyList(), tripEnds())
            assertEquals(emptyList(), inserted.observe().first())
            collector.cancel()
        }

    private suspend fun tripEnds() =
        events
            .observeBetween(day, day)
            .first()
            .filter { it.kind == EventKind.TRAVEL }
            .map { it.endTime.toString() }

    private suspend fun save(title: String): String =
        (places.savePlace(Place("", title, "", 0, 0, null, 1)) as Outcome.Success).value

    private fun insertTask(id: String, place: String) {
        val now = clock.now().toEpochMilliseconds()
        database.taskQueries.insert(
            id,
            null,
            id,
            "",
            "TODO",
            0,
            0,
            null,
            0,
            day.toString(),
            30,
            0,
            null,
            now,
            now,
            null,
            null,
            "TARGET",
            place,
            null,
        )
    }
}

private object NoGoals : GoalSignals {
    override fun observeTaskPushes() = flowOf(emptyMap<String, GoalPush>())

    override fun observeGoalsNeedingTime() = flowOf(emptyList<GoalPush>())
}

private object NoRoutineSignals : RoutineSignals {
    override fun observePlannedOn(day: LocalDate, context: RuleContext) = flowOf(emptyList<RoutinePlanCandidate>())

    override suspend fun start(routineId: String, variant: RoutineVariant) = Outcome.Success("")
}
