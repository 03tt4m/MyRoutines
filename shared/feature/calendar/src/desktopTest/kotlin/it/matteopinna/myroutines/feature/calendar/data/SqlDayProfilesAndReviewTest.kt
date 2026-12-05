package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.database.ledger.LedgerEntry
import it.matteopinna.myroutines.database.task.TaskSync
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.review.DayReview
import it.matteopinna.myroutines.feature.calendar.domain.review.EstimateCheck
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class SqlDayProfilesAndReviewTest : SqlCalendarRepositoriesFixture() {
    @Test
    fun profilesAndAvailabilityHaveDefaultsAndCanChange() =
        runTest {
            val source =
                SqlPlannerSource(
                    database,
                    FakeSettings(),
                    dispatchers,
                    TaskSync(database, outbox, clock),
                    object : it.matteopinna.myroutines.core.task.DependencyBlocker {
                        override fun observeBlocked() = kotlinx.coroutines.flow.flowOf(emptySet<String>())
                    },
                )
            assertEquals(DayProfile.NORMAL, source.observeProfile(monday).first())
            assertEquals(DayProfile.STUDY.defaults, source.observeAvailability(DayProfile.STUDY).first())

            source.setProfile(monday, DayProfile.STUDY)
            val shorter = DayProfile.STUDY.defaults.copy(end = LocalTime(17, 0))
            source.setAvailability(DayProfile.STUDY, shorter)
            assertEquals(DayProfile.STUDY, source.observeProfile(monday).first())
            assertEquals(shorter, source.observeAvailability(DayProfile.STUDY).first())
        }

    @Test
    fun routineVariantChoicesPersistPerDayAndCanBeCleared() =
        runTest {
            val source =
                SqlPlannerSource(
                    database,
                    FakeSettings(),
                    dispatchers,
                    TaskSync(database, outbox, clock),
                    object : it.matteopinna.myroutines.core.task.DependencyBlocker {
                        override fun observeBlocked() = kotlinx.coroutines.flow.flowOf(emptySet<String>())
                    },
                )
            assertEquals(emptyMap(), source.observeRoutineVariants(monday).first())

            source.setRoutineVariant(monday, "r1", RoutineVariant.SHORT)
            source.setRoutineVariant(monday, "r2", RoutineVariant.FULL)
            assertEquals(
                mapOf("r1" to RoutineVariant.SHORT, "r2" to RoutineVariant.FULL),
                source.observeRoutineVariants(monday).first(),
            )

            source.setRoutineVariant(monday, "r1", null)
            assertEquals(mapOf("r2" to RoutineVariant.FULL), source.observeRoutineVariants(monday).first())
        }

    @Test
    fun reviewSeesPlannedDoneMissedAndSpontaneousWork() =
        runTest {
            val start = clock.now().toEpochMilliseconds()

            fun insert(id: String, planned: String? = null, due: String? = null, estimate: Long? = null) =
                database.taskQueries.insert(
                    id,
                    null,
                    id,
                    "",
                    "TODO",
                    0,
                    0,
                    due,
                    0,
                    planned,
                    estimate,
                    0,
                    null,
                    start,
                    start,
                    null,
                    null,
                    "TARGET",
                    null,
                    null,
                )

            fun complete(id: String) =
                database.taskQueries.updateState(
                    state = "COMPLETED",
                    completedAt = start + 10 * HOUR_MS,
                    updatedAt = start,
                    id = id,
                )
            insert("planned", planned = "2026-11-02")
            insert("done", planned = "2026-11-02", estimate = 30)
            insert("blocked")
            insert("due", due = "2026-11-02")
            insert("extra")
            insert("later", planned = "2026-11-03")
            complete("done")
            complete("extra")
            events.replacePlannerBlocks(
                monday,
                0,
                listOf(
                    CalendarEvent(
                        id = "",
                        title = "blocked",
                        startDate = monday,
                        startTime = LocalTime(9, 0),
                        endTime = LocalTime(10, 0),
                        kind = EventKind.BLOCK,
                        timeZone = rome,
                        taskId = "blocked",
                    ),
                ),
            )
            val ledger = ActivityLedger(database, outbox, ids, clock)

            fun log(title: String, task: String?, minutes: Int, source: String) =
                ledger.insert(
                    LedgerEntry(
                        source = source,
                        title = title,
                        startedAt = Instant.fromEpochMilliseconds(start + 9 * HOUR_MS),
                        endedAt = Instant.fromEpochMilliseconds(start + 9 * HOUR_MS + minutes * MINUTE_MS),
                        duration = minutes.minutes,
                        pause = 0.minutes,
                        outcome = "COMPLETED",
                        taskId = task,
                        interruptions = 1,
                    ),
                )
            log("done", "done", 45, "TIMER")
            log("Telefonata", null, 20, "MANUAL")
            val reviews =
                SqlReviewRepository(database, outbox, TaskSync(database, outbox, clock), ids, clock, dispatchers)

            val summary =
                DayReview.summarize(
                    day = monday,
                    tasks = reviews.observeTasks(monday, rome).first(),
                    activity = reviews.observeActivity(monday, rome).first(),
                    plannedMinutes = reviews.observePlannedMinutes(monday).first(),
                    routinesDone = 0,
                    routinesExpected = 0,
                )

            assertEquals(setOf("planned", "done", "blocked"), summary.planned.mapTo(mutableSetOf()) { it.id })
            assertEquals(setOf("planned", "blocked", "due"), summary.missed.mapTo(mutableSetOf()) { it.id })
            assertEquals(listOf("extra"), summary.unplannedDone.map { it.id })
            assertEquals(listOf("Telefonata"), summary.spontaneous.map { it.title })
            assertEquals(listOf(EstimateCheck("done", 30, 45)), summary.estimates)
            assertEquals(60, summary.plannedMinutes)
            assertEquals(65, summary.trackedMinutes)
            assertEquals(45, summary.focusMinutes)
            assertEquals(2, summary.interruptions)
        }
}
