package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.database.ledger.LedgerEntry
import it.matteopinna.myroutines.database.task.TaskSync
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.observeAvailabilityOn
import it.matteopinna.myroutines.feature.calendar.domain.planner.BlockedScope
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayHours
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.Rest
import it.matteopinna.myroutines.feature.calendar.domain.review.DayReview
import it.matteopinna.myroutines.feature.calendar.domain.review.EstimateCheck
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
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
            val normal = DayProfile.NORMAL.defaults
            assertEquals(normal, source.observeAvailabilityOn(monday).first())

            // The day has no type any more, even where one was stored before.
            source.setProfile(monday, DayProfile.STUDY)
            assertEquals(DayProfile.NORMAL, source.observeProfile(monday).first())

            val hours = DayHours(LocalTime(10, 0), LocalTime(17, 0))
            source.setDayHours(monday, hours)
            assertEquals(hours, source.observeDayHours(monday).first())
            // A day not asked yet takes the hours chosen last.
            val tuesday = monday.plus(1, DateTimeUnit.DAY)
            assertEquals(null, source.observeDayHours(tuesday).first())
            assertEquals(
                normal.copy(start = hours.start, end = hours.end),
                source.observeAvailabilityOn(tuesday).first(),
            )

            val rest = Rest(bed = LocalTime(23, 30), wake = LocalTime(7, 0))
            source.setRest(monday, rest, BlockedScope.EVERY_DAY)
            assertEquals(rest, source.observeRest(tuesday).first())

            // Rest of one day only, then of one weekday: the others keep the usual one.
            val late = Rest(bed = LocalTime(1, 0), wake = LocalTime(9, 0))
            source.setRest(tuesday, late, BlockedScope.THIS_DAY)
            assertEquals(late, source.observeRest(tuesday).first())
            assertEquals(rest, source.observeRest(monday).first())
            source.setRest(monday, late, BlockedScope.THIS_WEEKDAY)
            assertEquals(late, source.observeRest(monday.plus(7, DateTimeUnit.DAY)).first())
            assertEquals(rest, source.observeRest(monday.plus(2, DateTimeUnit.DAY)).first())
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
