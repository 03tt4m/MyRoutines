package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.database.ledger.LedgerEntry
import it.matteopinna.myroutines.database.task.TaskSync
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.Frequency
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlanTier
import it.matteopinna.myroutines.feature.calendar.domain.review.DayReview
import it.matteopinna.myroutines.feature.calendar.domain.review.EstimateCheck
import it.matteopinna.myroutines.feature.calendar.domain.review.PlanReview
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewKind
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toInstant
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class SqlCalendarRepositoriesTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val rome = TimeZone.of("Europe/Rome")
    private val clock =
        object : Clock {
            override fun now(): Instant = LocalDate(2026, 11, 2).atStartOfDayIn(rome)
        }
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
    private val events =
        SqlEventRepository(
            database,
            outbox,
            ids,
            clock,
            SystemZoneProvider,
            dispatchers,
            ActivityLedger(database, outbox, ids, clock),
        )
    private val google =
        SqlGoogleEventRepository(database, ids, clock, SystemZoneProvider, dispatchers) {
            "Occupato" to
                "(senza titolo)"
        }
    private val feed = SqlCalendarFeed(database, dispatchers, google, clock)

    private val monday = LocalDate(2026, 11, 2)

    /** Every Monday from 2 November, 9:00 to 10:00. */
    private val weekly =
        CalendarEvent(
            id = "",
            title = "Lezione",
            startDate = monday,
            startTime = LocalTime(9, 0),
            endTime = LocalTime(10, 0),
            timeZone = rome,
            recurrence = Recurrence(Frequency.WEEKLY, days = setOf(DayOfWeek.MONDAY)),
        )

    private suspend fun save(event: CalendarEvent): String = assertIs<Outcome.Success<String>>(events.save(event)).value

    private suspend fun starts(from: LocalDate, to: LocalDate): List<Pair<String, LocalDate>> =
        events
            .observeBetween(from, to)
            .first()
            .flatMap { event -> event.occurrenceStarts(from, to).map { event.title to it } }
            .sortedBy { it.second }

    @Test
    fun savedEventComesBackAsItWasAndIsQueuedForSync() =
        runTest {
            val id = save(weekly.copy(location = " Aula 3 ", excludedDates = setOf(LocalDate(2026, 11, 9))))
            val stored = events.observe(id).first()!!
            assertEquals("Aula 3", stored.location)
            assertEquals(setOf(LocalDate(2026, 11, 9)), stored.excludedDates)
            assertEquals(setOf(DayOfWeek.MONDAY), stored.recurrence.days)
            assertEquals("Europe/Rome", stored.timeZone.id)
            assertEquals(1L, database.syncOutboxQueries.countPending().executeAsOne())
        }

    @Test
    fun trackedGoogleImportCreatesOneIndependentOccurrenceAndKeepsItsSourceLocal() =
        runTest {
            val source = ProjectCalendarEventReference.google("me@example.com", "google-occurrence")

            val id = assertIs<Outcome.Success<String>>(events.importAndTrack(weekly, source)).value
            val repeatedId =
                assertIs<Outcome.Success<String>>(events.importAndTrack(weekly.copy(title = "Altro"), source)).value

            assertEquals(id, repeatedId)
            assertEquals(Recurrence.NONE, events.observe(id).first()!!.recurrence)
            assertTrue(events.observeTracked(source).first())
            assertEquals(1L, database.syncOutboxQueries.countPending().executeAsOne())
            assertNotNull(
                database.googleCalendarQueries
                    .selectGoogleEventImportBySource("me@example.com", source.eventId)
                    .executeAsOneOrNull(),
            )
            assertFalse(
                "google_event_import" in
                    DeviceIdentityFactory.syncRows(database, driver, ids, clock, dispatchers).syncedTables(),
            )
        }

    @Test
    fun deletingAnImportedEventAlsoRemovesItsLocalGoogleLink() =
        runTest {
            val source = ProjectCalendarEventReference.google("me@example.com", "google-occurrence")
            val id = assertIs<Outcome.Success<String>>(events.importAndTrack(weekly, source)).value

            assertIs<Outcome.Success<Unit>>(events.delete(id, null, EditScope.ALL))

            assertFalse(events.observeTracked(source).first())
            assertNull(events.observe(id).first())
        }

    @Test
    fun reimportAfterTheInternalEventWasDeletedOnAnotherDeviceCreatesANewCopy() =
        runTest {
            val source = ProjectCalendarEventReference.google("me@example.com", "google-occurrence")
            val oldId = assertIs<Outcome.Success<String>>(events.importAndTrack(weekly, source)).value
            database.calendarEventQueries.setDeleted(
                clock.now().toEpochMilliseconds(),
                clock.now().toEpochMilliseconds(),
                oldId,
            )

            assertFalse(events.observeTracked(source).first())
            val newId = assertIs<Outcome.Success<String>>(events.importAndTrack(weekly, source)).value

            assertNotEquals(oldId, newId)
            assertTrue(events.observeTracked(source).first())
        }

    @Test
    fun projectEventSourceExpandsInternalSeriesWithStableReference() =
        runTest {
            val id = save(weekly)
            val googleQueries = database.googleCalendarQueries
            googleQueries.insertCalendar("work", "g-work", "Work", 0xFF4285F4, "owner", 0, 1, 1, 0, 0)
            googleQueries.setCalendarOptions(1, 1, 1, "FULL", 0, "work")
            val startAt = monday.atStartOfDayIn(rome).toEpochMilliseconds() + 12 * 60 * 60_000L
            googleQueries.insertEvent(
                "local-google",
                "work",
                "google-occurrence",
                "\"1\"",
                "Esame Google",
                "",
                "",
                startAt,
                startAt + 60 * 60_000L,
                null,
                null,
                "Europe/Rome",
                1,
                null,
                0,
                1,
                null,
                null,
                0,
                0,
            )
            val source = SqlProjectCalendarEventSource(events, google)

            val items =
                source
                    .observeBetween(monday, LocalDate(2026, 11, 16), rome)
                    .first()

            assertEquals(4, items.size)
            assertEquals(
                3,
                items.count { it.reference == ProjectCalendarEventReference.internal(id) },
            )
            assertTrue(
                items.any {
                    it.reference == ProjectCalendarEventReference.google("g-work", "google-occurrence") &&
                        it.title == "Esame Google"
                },
            )
            assertEquals(
                listOf(
                    monday,
                    LocalDate(2026, 11, 9),
                    LocalDate(2026, 11, 16),
                ),
                items
                    .filter { it.reference == ProjectCalendarEventReference.internal(id) }
                    .map { it.start.date },
            )
        }

    @Test
    fun editingOnlyOneOccurrenceDetachesIt() =
        runTest {
            val id = save(weekly)
            val ninth = LocalDate(2026, 11, 9)
            val moved =
                weekly.copy(
                    title = "Recupero",
                    startDate = LocalDate(2026, 11, 10),
                    endDate = LocalDate(2026, 11, 10),
                )
            events.saveOccurrence(id, ninth, moved, EditScope.THIS)

            assertEquals(
                listOf(
                    "Lezione" to monday,
                    "Recupero" to LocalDate(2026, 11, 10),
                    "Lezione" to LocalDate(2026, 11, 16),
                ),
                starts(monday, LocalDate(2026, 11, 16)),
            )
        }

    @Test
    fun editingFromAnOccurrenceOnSplitsTheSeries() =
        runTest {
            val id = save(weekly)
            val sixteenth = LocalDate(2026, 11, 16)
            events.saveOccurrence(
                id,
                sixteenth,
                weekly.copy(title = "Nuovo orario", startDate = sixteenth, endDate = sixteenth),
                EditScope.FOLLOWING,
            )

            assertEquals(
                LocalDate(2026, 11, 15),
                events
                    .observe(id)
                    .first()!!
                    .recurrence.until,
            )
            assertEquals(
                listOf(
                    "Lezione" to monday,
                    "Lezione" to LocalDate(2026, 11, 9),
                    "Nuovo orario" to sixteenth,
                    "Nuovo orario" to LocalDate(2026, 11, 23),
                ),
                starts(monday, LocalDate(2026, 11, 23)),
            )
        }

    @Test
    fun editingAllFromALaterOccurrenceMovesTheWholeSeries() =
        runTest {
            val id = save(weekly)
            val ninth = LocalDate(2026, 11, 9)
            val tuesday = LocalDate(2026, 11, 10)
            val edited =
                weekly.copy(
                    startDate = tuesday,
                    endDate = tuesday,
                    recurrence = weekly.recurrence.copy(days = setOf(DayOfWeek.TUESDAY)),
                )
            events.saveOccurrence(id, ninth, edited, EditScope.ALL)

            assertEquals(LocalDate(2026, 11, 3), events.observe(id).first()!!.startDate)
        }

    @Test
    fun deletingOneOccurrenceAndRestoringTheWholeEvent() =
        runTest {
            val id = save(weekly)
            events.delete(id, LocalDate(2026, 11, 9), EditScope.THIS)
            assertEquals(
                listOf(monday, LocalDate(2026, 11, 16)),
                starts(monday, LocalDate(2026, 11, 16)).map { it.second },
            )

            events.delete(id)
            assertNull(events.observe(id).first())
            events.restore(id)
            assertTrue(events.observe(id).first() != null)
        }

    @Test
    fun invalidEventIsNotSaved() =
        runTest {
            val outcome = events.save(weekly.copy(endTime = LocalTime(8, 0)))
            assertIs<Outcome.Failure>(outcome)
            assertEquals(0L, database.syncOutboxQueries.countPending().executeAsOne())
        }

    @Test
    fun feedShowsDeadlinesPlannedTasksAndRoutines() =
        runTest {
            val now = clock.now().toEpochMilliseconds()
            database.taskQueries.insert(
                "t1",
                null,
                "Consegna",
                "",
                "TODO",
                0,
                0,
                "2026-11-04",
                1,
                "2026-11-03",
                null,
                0,
                null,
                now,
                now,
                null,
                null,
                "TARGET",
                null,
                null,
            )
            // Monday and Wednesday at 7:00.
            database.routineQueries.insert(
                "r1",
                "Mattina",
                "MORNING",
                "",
                5L,
                7 * 60L,
                "STANDARD",
                0,
                now,
                now,
                "WEEK",
                1,
                null,
                "",
                "STEPS",
                null,
                null,
                0,
                "ALL",
                "",
            )
            // Step 4b: every three days from Monday, without Thursday.
            database.routineQueries.insert(
                "r2",
                "Piante",
                "HABIT",
                "",
                127L,
                null,
                "STANDARD",
                1,
                now,
                now,
                "DAY",
                3,
                "2026-11-02",
                "2026-11-05",
                "STEPS",
                null,
                null,
                0,
                "ALL",
                "",
            )

            val items = feed.observe(monday, LocalDate(2026, 11, 8), rome).first()
            val deadline = items.single { it.type == ItemType.DEADLINE }
            assertEquals(LocalDate(2026, 11, 4), deadline.start.date)
            assertTrue(deadline.hardDeadline)
            assertEquals(LocalDate(2026, 11, 3), items.single { it.type == ItemType.PLANNED_TASK }.start.date)
            val routines = items.filter { it.type == ItemType.ROUTINE && it.title == "Mattina" }
            val plants = items.filter { it.type == ItemType.ROUTINE && it.title == "Piante" }
            assertEquals(listOf(LocalDate(2026, 11, 2), LocalDate(2026, 11, 8)), plants.map { it.start.date })
            assertEquals(listOf(monday, LocalDate(2026, 11, 4)), routines.map { it.start.date })
            assertEquals(LocalTime(7, 30), routines.first().end.time)
        }

    @Test
    fun doneGoalBlockCountsOnceForItsGoal() =
        runTest {
            val monday = LocalDate(2026, 11, 2)
            val id =
                save(
                    CalendarEvent(
                        id = "",
                        title = "Inglese",
                        startDate = monday,
                        endDate = monday,
                        startTime = LocalTime(18, 0),
                        endTime = LocalTime(18, 45),
                        kind = EventKind.BLOCK,
                        timeZone = rome,
                        goalId = "goal",
                    ),
                )
            assertEquals("goal", events.observe(id).first()?.goalId)

            assertIs<Outcome.Success<Unit>>(events.logGoalBlock(id, monday))
            assertIs<Outcome.Success<Unit>>(events.logGoalBlock(id, monday))

            val start = LocalDateTime(monday, LocalTime(18, 0)).toInstant(rome).toEpochMilliseconds()
            assertEquals(1L, database.activityEntryQueries.countForGoalAt("goal", start).executeAsOne())
            val linked = database.goalQueries.selectLinkedActivity(start).executeAsList()
            assertEquals(listOf("goal" to 45 * MINUTE_MS), linked.map { it.goal_id to it.duration_ms })
        }

    @Test
    fun replanningKeepsEarlierPlannerBlocksAndUserEvents() =
        runTest {
            fun block(task: String, from: Int, to: Int) =
                CalendarEvent(
                    id = "",
                    title = task,
                    startDate = monday,
                    startTime = LocalTime(from, 0),
                    endTime = LocalTime(to, 0),
                    kind = EventKind.BLOCK,
                    timeZone = rome,
                    taskId = task,
                )
            save(block("mine", 15, 16))
            events.replacePlannerBlocks(monday, 0, listOf(block("early", 9, 10), block("late", 14, 15)))
            events.replacePlannerBlocks(monday, 12 * 60, listOf(block("new", 13, 14)))

            val day = events.observeBetween(monday, monday).first()
            assertEquals(setOf("mine", "early", "new"), day.mapTo(mutableSetOf()) { it.title })
            assertEquals(EventOrigin.USER, day.single { it.title == "mine" }.origin)
            assertEquals(EventOrigin.PLANNER, day.single { it.title == "new" }.origin)
        }

    @Test
    fun plannerCandidatesSkipParentsAndTasksThatAreNotActionable() =
        runTest {
            val now = clock.now().toEpochMilliseconds()

            fun insert(id: String, state: String, parent: String? = null, tier: String = "TARGET") =
                database.taskQueries.insert(
                    id,
                    parent,
                    id,
                    "",
                    state,
                    0,
                    0,
                    null,
                    0,
                    null,
                    45,
                    0,
                    null,
                    now,
                    now,
                    null,
                    null,
                    tier,
                    null,
                    null,
                )
            insert("parent", "TODO")
            insert("child", "TODO", parent = "parent", tier = "ESSENTIAL")
            insert("waiting", "WAITING")
            insert("done", "COMPLETED")
            insert("alone", "IN_PROGRESS")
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

            val candidates = source.observeCandidates().first().associateBy { it.id }
            assertEquals(setOf("child", "alone"), candidates.keys)
            assertEquals(PlanTier.ESSENTIAL, candidates.getValue("child").tier)
            assertTrue(candidates.getValue("alone").inProgress)
            assertEquals(45, candidates.getValue("alone").estimateMinutes)
        }

    @Test
    fun replanningMovesFlexibleDeadlinesAndKeepsHardOnes() =
        runTest {
            val now = clock.now().toEpochMilliseconds()

            fun insert(id: String, hard: Long) =
                database.taskQueries.insert(
                    id,
                    null,
                    id,
                    "",
                    "TODO",
                    0,
                    0,
                    "2026-10-30",
                    hard,
                    null,
                    null,
                    0,
                    null,
                    now,
                    now,
                    null,
                    null,
                    "TARGET",
                    null,
                    null,
                )
            insert("flexible", 0)
            insert("hard", 1)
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

            source.reschedule(mapOf("flexible" to monday, "hard" to monday))

            val flexible = database.taskQueries.selectById("flexible").executeAsOne()
            assertEquals(monday.toString(), flexible.due_date)
            assertEquals(monday.toString(), flexible.planned_date)
            assertEquals("2026-10-30", flexible.original_due_date)
            val hard = database.taskQueries.selectById("hard").executeAsOne()
            assertEquals("2026-10-30", hard.due_date)
            assertEquals(monday.toString(), hard.planned_date)
        }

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

    @Test
    fun reviewIsSavedOncePerDayAndTasksMoveWithSync() =
        runTest {
            val now = clock.now().toEpochMilliseconds()
            database.taskQueries.insert(
                "t1",
                null,
                "Esercizi",
                "",
                "TODO",
                0,
                0,
                null,
                0,
                "2026-11-02",
                null,
                0,
                null,
                now,
                now,
                null,
                null,
                "TARGET",
                null,
                null,
            )
            val reviews =
                SqlReviewRepository(database, outbox, TaskSync(database, outbox, clock), ids, clock, dispatchers)

            reviews.save(PlanReview(ReviewKind.DAY, monday, ReviewState.SKIPPED))
            reviews.save(PlanReview(ReviewKind.DAY, monday, ReviewState.DONE, rating = 4, note = " Bene "))
            assertEquals(
                PlanReview(ReviewKind.DAY, monday, ReviewState.DONE, 4, "Bene"),
                reviews.observe(ReviewKind.DAY, monday).first(),
            )
            assertNull(reviews.observe(ReviewKind.WEEK, monday).first())
            assertIs<Outcome.Failure>(reviews.save(PlanReview(ReviewKind.DAY, monday, ReviewState.DONE, rating = 9)))

            reviews.setPlannedDates(mapOf("t1" to LocalDate(2026, 11, 3)))
            val task = database.taskQueries.selectById("t1").executeAsOne()
            assertEquals("2026-11-03", task.planned_date)
            assertEquals(2L, task.version)
            assertEquals(3L, database.syncOutboxQueries.countPending().executeAsOne())
        }

    @Test
    fun routineWithAfterTimeTriggerAppearsOnlyWhenTheTimeHasPassed() =
        runTest {
            val monday = LocalDate(2026, 11, 2)
            val now = clock.now().toEpochMilliseconds()
            // Unscheduled routines: one due after 00:00 (true at midnight), one after 23:00 (false).
            database.routineQueries.insert(
                "r-early",
                "Presto",
                "CUSTOM",
                "",
                0,
                null,
                "STANDARD",
                0,
                now,
                now,
                "WEEK",
                1,
                null,
                "",
                "STEPS",
                null,
                null,
                0,
                "ALL",
                "LT00:00",
            )
            database.routineQueries.insert(
                "r-late",
                "Tardi",
                "CUSTOM",
                "",
                0,
                null,
                "STANDARD",
                0,
                now,
                now,
                "WEEK",
                1,
                null,
                "",
                "STEPS",
                null,
                null,
                0,
                "ALL",
                "LT23:00",
            )
            val titles =
                feed
                    .observe(monday, monday, rome)
                    .first()
                    .filter { it.type == ItemType.ROUTINE }
                    .map { it.title }
            assertTrue("Presto" in titles)
            assertTrue("Tardi" !in titles)
        }

    @Test
    fun plannerExcludesTasksBlockedByNestedTree() =
        runTest {
            val now = clock.now().toEpochMilliseconds()

            fun insert(id: String) =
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
                    null,
                    null,
                    0,
                    null,
                    now,
                    now,
                    null,
                    null,
                    "TARGET",
                    null,
                    null,
                )
            insert("free")
            insert("blocked")
            val blocker =
                object : it.matteopinna.myroutines.core.task.DependencyBlocker {
                    override fun observeBlocked() = kotlinx.coroutines.flow.flowOf(setOf("blocked"))
                }
            val source =
                SqlPlannerSource(database, FakeSettings(), dispatchers, TaskSync(database, outbox, clock), blocker)
            val ids =
                source
                    .observeCandidates()
                    .first()
                    .map { it.id }
                    .toSet()
            assertTrue("free" in ids)
            assertTrue("blocked" !in ids)
        }
}

private const val MINUTE_MS = 60_000L
private const val HOUR_MS = 60 * MINUTE_MS

private class FakeSettings : KeyValueStore {
    private val values = MutableStateFlow<Map<String, String>>(emptyMap())

    override fun observe(key: String): Flow<String?> = values.map { it[key] }

    override suspend fun put(key: String, value: String) {
        values.value = values.value + (key to value)
    }
}
