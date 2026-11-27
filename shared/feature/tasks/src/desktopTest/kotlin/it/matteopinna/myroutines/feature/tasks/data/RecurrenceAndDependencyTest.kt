package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.domain.DependencyKind
import it.matteopinna.myroutines.feature.tasks.domain.MissedOccurrences
import it.matteopinna.myroutines.feature.tasks.domain.MonthlyBy
import it.matteopinna.myroutines.feature.tasks.domain.OverduePolicy
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatAnchor
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class RecurrenceAndDependencyTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private var now: Instant = noonOf(MONDAY)
    private val clock =
        object : Clock {
            override fun now(): Instant = now
        }
    private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
    private val copiedReminders = mutableListOf<Pair<String, String>>()
    private val copier = ReminderCopier { from, to -> copiedReminders += from to to }
    private val recurrences = TaskRecurrences(database, outbox, ids, clock)
    private val tasks = SqlTaskRepository(database, outbox, ids, clock, dispatchers, recurrences, copier)
    private val series = SqlRecurrenceRepository(database, recurrences, tasks, copier, clock, dispatchers)
    private val dependencies = SqlDependencyRepository(database, outbox, ids, clock, dispatchers)
    private val overdue = SqlOverdueRepository(database, tasks, clock, dispatchers)
    private val settings = OverdueSettings(MemoryStore())
    private val maintenance = TaskMaintenance(database, recurrences, tasks, settings, copier, clock, dispatchers)

    private suspend fun create(title: String, due: LocalDate? = MONDAY, hard: Boolean = false): String =
        assertIs<Outcome.Success<String>>(
            tasks.create(TaskDetails(title = title, dueDate = due, hardDeadline = hard)),
        ).value

    private suspend fun open() = tasks.observeTopLevel().first().filter { it.state.isOpen }

    @Test
    fun completingAnOccurrenceCreatesTheNextWithChecklistAndReminders() =
        runTest {
            val id = create("Buttare la carta")
            tasks.addChecklistItem(id, "Piegare i cartoni")
            series.setRule(id, RecurrenceRule(RepeatFrequency.WEEKLY))
            tasks.setChecklistItemDone(
                database.checklistItemQueries
                    .selectForTask(id)
                    .executeAsOne()
                    .id,
                true,
            )

            tasks.setState(id, TaskState.COMPLETED)

            val next = open().single()
            assertEquals(LocalDate(2026, 11, 30), next.dueDate)
            assertEquals(next.recurrenceId, tasks.observeTask(id).first()?.recurrenceId)
            val items = tasks.observeChecklist(next.id).first()
            assertEquals(listOf("Piegare i cartoni"), items.map { it.title })
            assertTrue(items.none { it.done })
            assertEquals(listOf(id to next.id), copiedReminders)
        }

    @Test
    fun nextOccurrenceKeepsContextAndEnergy() =
        runTest {
            val id =
                assertIs<Outcome.Success<String>>(
                    tasks.create(
                        TaskDetails(
                            title = "Palestra",
                            dueDate = MONDAY,
                            context = WorkContext.GYM,
                            energy = Energy.HIGH,
                        ),
                    ),
                ).value
            series.setRule(id, RecurrenceRule(RepeatFrequency.WEEKLY))

            tasks.setState(id, TaskState.COMPLETED)

            val next = open().single()
            assertEquals(WorkContext.GYM, next.context)
            assertEquals(Energy.HIGH, next.energy)
        }

    @Test
    fun undoingTheCompletionTakesBackTheUntouchedNextOccurrence() =
        runTest {
            val id = create("Annaffiare")
            series.setRule(id, RecurrenceRule(RepeatFrequency.DAILY))
            tasks.setState(id, TaskState.COMPLETED)
            tasks.setState(id, TaskState.TODO)

            assertEquals(listOf(id), open().map { it.id })
            // Completing again recreates the same next day, not the one after.
            tasks.setState(id, TaskState.COMPLETED)
            assertEquals(LocalDate(2026, 11, 24), open().single().dueDate)
        }

    @Test
    fun afterCompletionSeriesCountFromTheDayItWasDone() =
        runTest {
            val id = create("Tagliare i capelli")
            series.setRule(id, RecurrenceRule(RepeatFrequency.DAILY, interval = 10, anchor = RepeatAnchor.COMPLETION))
            now = noonOf(LocalDate(2026, 11, 27))
            tasks.setState(id, TaskState.COMPLETED)
            assertEquals(LocalDate(2026, 12, 7), open().single().dueDate)
        }

    @Test
    fun missedOccurrencesAreSkippedWhenTheSeriesSaysSo() =
        runTest {
            val id = create("Stretching")
            series.setRule(id, RecurrenceRule(RepeatFrequency.DAILY, missed = MissedOccurrences.SKIP))
            now = noonOf(LocalDate(2026, 11, 26))
            maintenance.run()

            assertEquals(listOf(LocalDate(2026, 11, 26)), open().map { it.dueDate })
            val first = database.taskQueries.selectById(id).executeAsOne()
            assertEquals(TaskState.CANCELLED.name, first.state)
            val reasons =
                database.taskStateChangeQueries
                    .selectForTask(id)
                    .executeAsList()
                    .map { it.reason }
            assertEquals(TaskRecurrences.REASON_MISSED, reasons.last())
        }

    @Test
    fun keptMissedOccurrencesStayOpen() =
        runTest {
            val id = create("Vitamine")
            series.setRule(id, RecurrenceRule(RepeatFrequency.DAILY))
            now = noonOf(LocalDate(2026, 11, 25))
            maintenance.run()
            assertEquals(3, open().size)
        }

    @Test
    fun countLimitAndSkipEndTheSeries() =
        runTest {
            val id = create("Rata")
            series.setRule(id, RecurrenceRule(RepeatFrequency.MONTHLY, maxCount = 2))
            series.skip(id)
            val second = open().single()
            assertEquals(LocalDate(2026, 12, 23), second.dueDate)
            tasks.setState(second.id, TaskState.COMPLETED)
            assertTrue(open().isEmpty())
            val reasons =
                database.taskStateChangeQueries
                    .selectForTask(id)
                    .executeAsList()
                    .map { it.reason }
            assertEquals(TaskRecurrences.REASON_SKIPPED, reasons.last())
        }

    @Test
    fun monthlyWeekdayRuleIsStoredAndFollowed() =
        runTest {
            // Created on Monday 23 November 2026, the fourth Monday of the month.
            val id = create("Riunione")
            series.setRule(id, RecurrenceRule(RepeatFrequency.MONTHLY, monthlyBy = MonthlyBy.WEEKDAY))
            assertEquals(MonthlyBy.WEEKDAY, series.observeRule(id).first()?.monthlyBy)
            series.skip(id)
            assertEquals(LocalDate(2026, 12, 28), open().single().dueDate)
        }

    @Test
    fun deletingAnOccurrenceStopsTheSeriesAndRestoringResumesIt() =
        runTest {
            val id = create("Palestra")
            series.setRule(id, RecurrenceRule(RepeatFrequency.DAILY))
            tasks.delete(id)
            assertNull(series.observeRule(id).first())
            now = noonOf(LocalDate(2026, 11, 26))
            maintenance.run()
            assertTrue(open().isEmpty())
            tasks.restore(id)
            assertEquals(RepeatFrequency.DAILY, series.observeRule(id).first()?.frequency)
        }

    @Test
    fun strictDependencyBlocksAndLeavesThePlan() =
        runTest {
            val study = create("Studiare il capitolo")
            val exam = create("Simulare l'esame")
            dependencies.add(exam, study, DependencyKind.STRICT)

            val blocked = open().single { it.id == exam }
            assertTrue(blocked.isBlocked)
            assertEquals(
                listOf(study),
                database.taskQueries
                    .selectPlannable()
                    .executeAsList()
                    .map { it.id },
            )
            assertEquals(
                study,
                dependencies
                    .observe(exam)
                    .first()
                    .prerequisites
                    .single()
                    .taskId,
            )
            assertEquals(
                exam,
                dependencies
                    .observe(study)
                    .first()
                    .dependents
                    .single()
                    .taskId,
            )

            tasks.setState(study, TaskState.COMPLETED)
            assertEquals(false, open().single().isBlocked)
        }

    @Test
    fun cyclesAreRefused() =
        runTest {
            val a = create("A")
            val b = create("B")
            dependencies.add(b, a)
            val failure = assertIs<Outcome.Failure>(dependencies.add(a, b))
            assertEquals(SqlDependencyRepository.FIELD_CYCLE, assertIs<AppError.Validation>(failure.error).field)
        }

    @Test
    fun reschedulingKeepsTheOriginalDeadline() =
        runTest {
            val id = create("Mandare il modulo", due = LocalDate(2026, 11, 20))
            assertEquals(listOf(id), overdue.observeOverdue(MONDAY).first().map { it.id })
            overdue.reschedule(listOf(id), MONDAY)
            overdue.reschedule(listOf(id), LocalDate(2026, 11, 24))
            val task = tasks.observeTask(id).first()!!
            assertEquals(LocalDate(2026, 11, 24), task.dueDate)
            assertEquals(LocalDate(2026, 11, 20), task.originalDueDate)
        }

    @Test
    fun automaticReschedulingMovesOnlyFlexibleDeadlines() =
        runTest {
            val flexible = create("Riordinare", due = LocalDate(2026, 11, 20))
            val hard = create("Iscrizione", due = LocalDate(2026, 11, 20), hard = true)
            settings.set(OverduePolicy.AUTO)
            maintenance.run()
            assertEquals(MONDAY, tasks.observeTask(flexible).first()?.dueDate)
            assertEquals(LocalDate(2026, 11, 20), tasks.observeTask(hard).first()?.dueDate)
        }

    private class MemoryStore : KeyValueStore {
        private val values = MutableStateFlow(emptyMap<String, String>())

        override fun observe(key: String): Flow<String?> = values.map { it[key] }

        override suspend fun put(key: String, value: String) {
            values.value += key to value
        }
    }

    private companion object {
        val MONDAY = LocalDate(2026, 11, 23)

        fun noonOf(day: LocalDate): Instant =
            LocalDateTime(
                day,
                LocalTime(12, 0),
            ).toInstant(TimeZone.currentSystemDefault())
    }
}
