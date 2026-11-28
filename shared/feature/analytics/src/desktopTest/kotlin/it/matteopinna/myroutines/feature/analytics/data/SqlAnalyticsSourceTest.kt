@file:Suppress("ktlint:standard:max-line-length")

package it.matteopinna.myroutines.feature.analytics.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.analytics.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.analytics.domain.GoalEventType
import it.matteopinna.myroutines.feature.analytics.domain.InsightType
import it.matteopinna.myroutines.feature.analytics.domain.InterruptionCause
import it.matteopinna.myroutines.feature.analytics.domain.Period
import it.matteopinna.myroutines.feature.analytics.domain.PeriodKind
import it.matteopinna.myroutines.feature.analytics.domain.RunState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SqlAnalyticsSourceTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val source = SqlAnalyticsSource(database, dispatchers)
    private val zone = TimeZone.UTC
    private val week = Period.of(PeriodKind.WEEK, LocalDate(2026, 11, 26))
    private val minute = 60_000L

    private fun at(day: Int, hour: Int, minuteOfHour: Int = 0): Long =
        LocalDate(2026, 11, day).atStartOfDayIn(zone).toEpochMilliseconds() + (hour * 60L + minuteOfHour) * minute

    private fun sql(statement: String) = driver.execute(null, statement, 0)

    private fun entry(
        id: String,
        source: String,
        taskId: String?,
        startedAt: Long,
        minutes: Int,
        interruptions: Int = 0,
    ) {
        database.activityEntryQueries.insert(
            id,
            source,
            "Sessione $id",
            taskId,
            null,
            startedAt,
            startedAt + minutes * minute,
            minutes * minute,
            0,
            "COMPLETED",
            "",
            "dev",
            startedAt,
            startedAt,
            interruptions.toLong(),
            null,
            null,
        )
    }

    private fun seed() {
        database.labelQueries.insertCategory("c1", "Studio", 2, 0, 0, 0)
        database.projectQueries.insert("p1", "Tesi", "", "", "ACTIVE", 0, null, null, "c1", 4, 0, 0, 0)
        sql(
            "INSERT INTO task(id, title, state, project_id, created_at, updated_at, completed_at, estimate_minutes) VALUES ('t1', 'Capitolo 1', 'COMPLETED', 'p1', 0, 0, ${at(
                24,
                18,
            )}, 60)",
        )
        sql(
            "INSERT INTO task(id, title, state, category_id, created_at, updated_at) VALUES ('t2', 'Libero', 'OPEN', 'c1', 0, 0)",
        )
        entry("a1", "TIMER", "t1", at(23, 9), 60, interruptions = 2)
        entry("a2", "MANUAL", "t2", at(24, 10), 30)
        entry("a3", "TIMER", null, at(30, 9), 45) // outside the week
        sql("UPDATE activity_entry SET deleted_at = 1 WHERE id = 'zzz'")
    }

    private suspend fun data() = source.observe(week, zone).first()

    @Test
    fun ledgerEntriesCarryTheirProjectAndInheritedCategory() =
        runTest {
            seed()
            val activities = data().activities
            assertEquals(listOf("a1", "a2"), activities.map { it.id })
            val first = activities[0]
            assertEquals(true, first.focus)
            assertEquals("Tesi", first.project?.name)
            assertEquals("Studio", first.category?.name) // from the project
            assertEquals(2, first.interruptions)
            assertEquals(ActivityOutcome.COMPLETED, first.outcome)
            val second = activities[1]
            assertEquals(false, second.focus)
            assertNull(second.project)
            assertEquals("Studio", second.category?.name) // from the task itself
        }

    @Test
    fun deletedEntriesAreLeftOut() =
        runTest {
            seed()
            sql("UPDATE activity_entry SET deleted_at = 1 WHERE id = 'a1'")
            assertEquals(listOf("a2"), data().activities.map { it.id })
        }

    @Test
    fun periodEdgesFollowTheTimeZone() =
        runTest {
            val rome = TimeZone.of("Europe/Rome")
            // 23:30 on Sunday 29th in Rome is inside the week; at(30, 0) UTC is already Monday 1:00 in Rome.
            entry(
                "in",
                "TIMER",
                null,
                LocalDate(2026, 11, 29).atStartOfDayIn(rome).toEpochMilliseconds() + 23 * 60 * minute,
                30,
            )
            entry("out", "TIMER", null, LocalDate(2026, 11, 30).atStartOfDayIn(rome).toEpochMilliseconds(), 30)
            assertEquals(
                listOf("in"),
                source
                    .observe(week, rome)
                    .first()
                    .activities
                    .map { it.id },
            )
        }

    @Test
    fun tasksIncludeCompletedAndAllTheirTrackedTime() =
        runTest {
            seed()
            val tasks = data().tasks
            val done = tasks.single { it.id == "t1" }
            assertTrue(done.done)
            assertEquals(LocalDate(2026, 11, 24), done.completedOn)
            assertEquals(60 * minute, done.trackedMs)
            assertEquals(60, done.estimateMinutes)
            // An open task with no date in the week does not show up.
            assertTrue(tasks.none { it.id == "t2" })
        }

    @Test
    fun interruptionsComeFromSessionsStartedInThePeriod() =
        runTest {
            database.timerSessionQueries.insert(
                "s1",
                "POMODORO_WORK",
                "",
                null,
                null,
                null,
                null,
                "ENDED",
                at(23, 9),
                "dev",
                0,
                0,
                null,
                0,
                0,
            )
            database.timerInterruptionQueries.insert("i1", "s1", "PHONE", null, at(23, 9, 10), "dev", 0)
            database.timerInterruptionQueries.closeOpen(at(23, 9, 15), "s1")
            val found = data().interruptions.single()
            assertEquals(InterruptionCause.PHONE, found.category)
            assertEquals(5 * minute, found.durationMs)
        }

    @Test
    fun plannerBlocksAndRoutineRunsAndReviews() =
        runTest {
            sql(
                "INSERT INTO calendar_event(id, title, kind, start_date, start_minute, end_date, end_minute, time_zone, created_at, updated_at, origin) VALUES ('e1', 'Blocco', 'BLOCK', '2026-11-23', 540, '2026-11-23', 660, 'UTC', 0, 0, 'PLANNER')",
            )
            sql(
                "INSERT INTO calendar_event(id, title, kind, start_date, start_minute, end_date, end_minute, time_zone, created_at, updated_at, origin) VALUES ('e2', 'Lezione', 'EVENT', '2026-11-23', 540, '2026-11-23', 660, 'UTC', 0, 0, 'USER')",
            )
            database.routineQueries.insert(
                "r1",
                "Mattina",
                "MORNING",
                "",
                0,
                null,
                "STANDARD",
                0,
                0,
                0,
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
            database.routineRunQueries.insert(
                "run1",
                "r1",
                "Mattina",
                "STANDARD",
                "PLANNED",
                "2026-11-24",
                "COMPLETED",
                at(24, 7),
                at(24, 8),
                "dev",
                0,
                0,
                null,
            )
            database.planReviewQueries.insert("rev1", "DAY", "2026-11-24", "DONE", 4, "", 0, 0)
            val result = data()
            assertEquals(120, result.blocks.single().minutes) // the user's own event is not planned time
            assertEquals(RunState.COMPLETED, result.runs.single().state)
            assertEquals(4, result.reviews.single().rating)
            assertTrue(result.reviews.single().closed)
        }

    @Test
    fun goalHistoryAndTickedMilestonesAreReadForThePeriod() =
        runTest {
            sql(
                "INSERT INTO goal(id, title, kind, start_date, target_value, original_target, created_at, updated_at) VALUES ('g1', 'Studiare', 'TIME', '2026-11-01', 600, 600, 0, 0)",
            )
            sql(
                "INSERT INTO goal(id, title, kind, start_date, target_value, original_target, state, created_at, updated_at, deleted_at) VALUES ('g2', 'Cancellato', 'TIME', '2026-11-01', 600, 600, 'ACTIVE', 0, 0, 1)",
            )
            sql(
                "INSERT INTO goal_event(id, goal_id, kind, happened_at) VALUES ('e1', 'g1', 'COMPLETED', ${at(
                    24,
                    10,
                )})",
            )
            sql("INSERT INTO goal_event(id, goal_id, kind, happened_at) VALUES ('e2', 'g1', 'RESIZED', ${at(10, 10)})")
            sql(
                "INSERT INTO goal_event(id, goal_id, kind, happened_at) VALUES ('e3', 'g2', 'COMPLETED', ${at(
                    24,
                    10,
                )})",
            )
            sql(
                "INSERT INTO goal_milestone(id, goal_id, title, reached_at, created_at, updated_at) VALUES ('m1', 'g1', 'Prima parte', ${at(
                    25,
                    9,
                )}, 0, 0)",
            )
            val data = data()
            assertEquals(1, data.goalEvents.size)
            assertEquals(GoalEventType.COMPLETED, data.goalEvents.single().type)
            assertEquals("Studiare", data.goalEvents.single().title)
            assertEquals("Prima parte", data.milestones.single().title)
            assertEquals(1, data.activeGoals)
        }

    @Test
    fun insightPreferencesSurviveInTheStore() =
        runTest {
            val store =
                object : KeyValueStore {
                    private val values = MutableStateFlow<Map<String, String>>(emptyMap())

                    override fun observe(key: String): Flow<String?> = values.map { it[key] }

                    override suspend fun put(key: String, value: String) {
                        values.value = values.value + (key to value)
                    }
                }
            val preferences = StoreInsightPreferences(store)
            assertTrue(preferences.observe().first().enabled)

            preferences.setEnabled(false)
            preferences.setMuted(InsightType.BEST_HOURS, true)
            preferences.setMuted(InsightType.TIME_UP, true)
            preferences.setMuted(InsightType.TIME_UP, false)
            preferences.dismiss("k1")
            preferences.dismiss("k2")
            preferences.dismiss("k1")

            val settings = preferences.observe().first()
            assertEquals(false, settings.enabled)
            assertEquals(setOf(InsightType.BEST_HOURS), settings.mutedTypes)
            assertEquals(setOf("k1", "k2"), settings.dismissed)
        }
}
