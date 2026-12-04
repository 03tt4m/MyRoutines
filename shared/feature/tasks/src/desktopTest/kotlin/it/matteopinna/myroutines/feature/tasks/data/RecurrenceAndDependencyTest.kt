package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.rule.EmptyRuleContextProvider
import it.matteopinna.myroutines.core.rule.RuleCondition
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.rule.RuleNode
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.DependencyCondition
import it.matteopinna.myroutines.feature.tasks.domain.DependencyKind
import it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.domain.FieldScope
import it.matteopinna.myroutines.feature.tasks.domain.MissedOccurrences
import it.matteopinna.myroutines.feature.tasks.domain.MonthlyBy
import it.matteopinna.myroutines.feature.tasks.domain.OverduePolicy
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatAnchor
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.needsBypass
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
import kotlinx.datetime.toLocalDateTime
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
    private val recurrences = TaskRecurrences(database, outbox, ids, clock, SystemZoneProvider)
    private val tasks =
        SqlTaskRepository(database, outbox, ids, clock, SystemZoneProvider, dispatchers, recurrences, copier)
    private val series =
        SqlRecurrenceRepository(database, recurrences, tasks, copier, clock, SystemZoneProvider, dispatchers)
    private val dependencies = SqlDependencyRepository(database, outbox, ids, clock, dispatchers)
    private val overdue = SqlOverdueRepository(database, tasks, clock, dispatchers)
    private val settings = OverdueSettings(MemoryStore())
    private val maintenance =
        TaskMaintenance(database, recurrences, tasks, settings, copier, clock, SystemZoneProvider, dispatchers)

    private suspend fun create(title: String, due: LocalDate? = MONDAY, hard: Boolean = false): String =
        assertIs<Outcome.Success<String>>(
            tasks.create(TaskDetails(title = title, dueDate = due, hardDeadline = hard)),
        ).value

    private suspend fun open() = tasks.observeTopLevel().first().filter { it.state.isOpen }

    @Test
    fun reminderAnchorsFollowTheZoneTheUserIsInNow() =
        runTest {
            val id = create("Chiamare")
            var zone = TimeZone.of("Europe/Rome")
            val source = TaskReminderSource(database, tasks, { zone }, dispatchers)

            assertEquals(zone, source.occurrences(setOf(id), MONDAY, MONDAY).single().zone)
            zone = TimeZone.of("America/New_York")
            assertEquals(zone, source.occurrences(setOf(id), MONDAY, MONDAY).single().zone)
        }

    @Test
    fun aTaskBecomesLateAtTheMidnightOfTheUserZone() =
        runTest {
            val id = create("Consegnare")
            settings.set(OverduePolicy.AUTO)
            // Half past midnight of Tuesday in Rome, still Monday evening in UTC.
            now = Instant.parse("2026-11-23T23:30:00Z")
            var zone: TimeZone = TimeZone.UTC
            val travelling =
                TaskMaintenance(database, recurrences, tasks, settings, copier, clock, { zone }, dispatchers)

            travelling.run()
            assertEquals(MONDAY, tasks.observeTask(id).first()?.plannedDate ?: MONDAY)
            assertEquals(MONDAY, tasks.observeTask(id).first()?.dueDate)
            zone = TimeZone.of("Europe/Rome")
            travelling.run()

            assertEquals(LocalDate(2026, 11, 24), tasks.observeTask(id).first()?.dueDate)
        }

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
    fun completionHorizonCreatesAndMaintainsOccurrencesAhead() =
        runTest {
            val id = create("Tagliare i capelli")
            series.setRule(
                id,
                RecurrenceRule(RepeatFrequency.DAILY, anchor = RepeatAnchor.COMPLETION, horizonDays = 3),
            )

            tasks.setState(id, TaskState.COMPLETED)
            assertEquals(
                listOf(LocalDate(2026, 11, 24), LocalDate(2026, 11, 25), LocalDate(2026, 11, 26)),
                open().mapNotNull { it.dueDate }.sorted(),
            )

            now = noonOf(LocalDate(2026, 11, 24))
            maintenance.run()

            assertEquals(
                listOf(
                    LocalDate(2026, 11, 24),
                    LocalDate(2026, 11, 25),
                    LocalDate(2026, 11, 26),
                    LocalDate(2026, 11, 27),
                ),
                open().mapNotNull { it.dueDate }.sorted(),
            )
        }

    @Test
    fun completionRebasesOnlyUntouchedFutureOccurrences() =
        runTest {
            val id = create("Tagliare i capelli")
            series.setRule(
                id,
                RecurrenceRule(RepeatFrequency.DAILY, anchor = RepeatAnchor.COMPLETION, horizonDays = 5),
            )
            tasks.setState(id, TaskState.COMPLETED)
            val recurrenceId =
                database.taskQueries
                    .selectById(id)
                    .executeAsOne()
                    .recurrence_id!!
            val initial = database.taskQueries.selectOccurrences(recurrenceId).executeAsList()
            val edited = initial.single { it.occurrence_date == "2026-11-26" }
            val replacedIds =
                initial
                    .filter { it.occurrence_date == "2026-11-27" || it.occurrence_date == "2026-11-28" }
                    .map { it.id }

            assertIs<Outcome.Success<Unit>>(
                tasks.updateDetails(
                    edited.id,
                    TaskDetails(title = "Taglio ritoccato", dueDate = LocalDate(2026, 12, 1)),
                ),
            )
            now = noonOf(LocalDate(2026, 11, 25))
            val nov24 = initial.single { it.occurrence_date == "2026-11-24" }
            tasks.setState(nov24.id, TaskState.COMPLETED)

            val active = database.taskQueries.selectOccurrences(recurrenceId).executeAsList()
            assertTrue(
                replacedIds.all {
                    database.taskQueries
                        .selectById(it)
                        .executeAsOne()
                        .deleted_at != null
                },
            )
            val pending = database.syncOutboxQueries.selectSendable(10_000L).executeAsList()
            assertTrue(
                replacedIds.all { id ->
                    pending.any { it.entity_id == id && it.operation == SyncOperation.DELETE.name }
                },
            )
            assertEquals(
                (23..30).map { LocalDate(2026, 11, it) },
                active.mapNotNull { it.occurrence_date?.let(LocalDate::parse) }.sorted(),
            )
            assertEquals(active.size, active.map { it.occurrence_date }.distinct().size)
            assertEquals(
                2L,
                database.taskQueries
                    .selectById(edited.id)
                    .executeAsOne()
                    .version,
            )
            assertEquals("Taglio ritoccato", tasks.observeTask(edited.id).first()?.title)
            assertEquals(LocalDate(2026, 12, 1), tasks.observeTask(edited.id).first()?.dueDate)
            val row = database.taskRecurrenceQueries.selectById(recurrenceId).executeAsOne()
            assertEquals(8L, row.generated)
            assertEquals("2026-12-01", row.next_date)
        }

    @Test
    fun completionHorizonRebasePreservesMaxCount() =
        runTest {
            val id = create("Tagliare i capelli")
            series.setRule(
                id,
                RecurrenceRule(
                    RepeatFrequency.DAILY,
                    anchor = RepeatAnchor.COMPLETION,
                    horizonDays = 5,
                    maxCount = 3,
                ),
            )
            tasks.setState(id, TaskState.COMPLETED)
            val recurrenceId =
                database.taskQueries
                    .selectById(id)
                    .executeAsOne()
                    .recurrence_id!!
            val first = open().single { it.dueDate == LocalDate(2026, 11, 24) }
            val oldNext = open().single { it.dueDate == LocalDate(2026, 11, 25) }

            tasks.setState(first.id, TaskState.COMPLETED)

            val row = database.taskRecurrenceQueries.selectById(recurrenceId).executeAsOne()
            val active = database.taskQueries.selectOccurrences(recurrenceId).executeAsList()
            assertEquals(3L, row.generated)
            assertNull(row.next_date)
            assertTrue(
                database.taskQueries
                    .selectById(oldNext.id)
                    .executeAsOne()
                    .deleted_at != null,
            )
            assertEquals(
                listOf(LocalDate(2026, 11, 23), LocalDate(2026, 11, 24), LocalDate(2026, 11, 25)),
                active.mapNotNull { it.occurrence_date?.let(LocalDate::parse) }.sorted(),
            )
            assertEquals(1, open().size)
            assertEquals(LocalDate(2026, 11, 25), open().single().dueDate)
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

    @Test
    fun dependencyTreeRoundTripsAndClears() =
        runTest {
            val taskId = create("Compito")
            assertNull(dependencies.observeTree(taskId).first())

            val tree =
                it.matteopinna.myroutines.feature.tasks.domain.DependencyNode.Group(
                    it.matteopinna.myroutines.feature.tasks.domain.DependencyOperator.OR,
                    listOf(
                        it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
                            .leaf("a"),
                        it.matteopinna.myroutines.feature.tasks.domain.DependencyNode.Group(
                            it.matteopinna.myroutines.feature.tasks.domain.DependencyOperator.AND,
                            listOf(
                                it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
                                    .leaf("b"),
                                it.matteopinna.myroutines.feature.tasks.domain.DependencyNode.leaf(
                                    "c",
                                    DependencyKind.RECOMMENDED,
                                ),
                            ),
                        ),
                    ),
                )
            dependencies.saveTree(taskId, tree)
            assertEquals(tree, dependencies.observeTree(taskId).first())

            dependencies.saveTree(taskId, null)
            assertNull(dependencies.observeTree(taskId).first())
        }

    @Test
    fun nestedTreeBlocksTheTaskAndClearsWhenThePrerequisiteCloses() =
        runTest {
            val a = create("A")
            val task = create("Compito")
            dependencies.saveTree(
                task,
                it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
                    .leaf(a),
            )

            val blocked = tasks.observeTask(task).first()!!
            assertTrue(blocked.isBlocked)
            assertTrue(blocked.needsBypass())

            assertIs<Outcome.Success<*>>(tasks.setState(a, TaskState.COMPLETED))
            val free = tasks.observeTask(task).first()!!
            assertTrue(!free.isBlocked)
            assertTrue(!free.needsBypass())
        }

    @Test
    fun recurrenceWithPlaceConditionFollowsTheContextProvider() =
        runTest {
            val id = create("Chiamata")
            val task = database.taskQueries.selectById(id).executeAsOne()
            val rule =
                RecurrenceRule(
                    frequency = RepeatFrequency.WEEKLY,
                    horizonDays = 7,
                    condition = RuleNode.leaf(RuleCondition.PlaceIs(setOf("HOME"))),
                )

            // No place in the context: the condition never holds, so no new occurrence is generated.
            val withoutPlace =
                TaskRecurrences(database, outbox, ids, clock, SystemZoneProvider, EmptyRuleContextProvider)
            withoutPlace.setRule(task, rule, MONDAY)
            assertEquals(1, open().size)

            // The provider reports HOME: the next occurrence is generated.
            val withPlace =
                TaskRecurrences(
                    database,
                    outbox,
                    ids,
                    clock,
                    SystemZoneProvider,
                    object : RuleContextProvider {
                        override fun places(): Set<String> = setOf("HOME")
                    },
                )
            withPlace.setRule(task, rule, MONDAY)
            assertEquals(2, open().size)
        }

    @Test
    fun fieldConditionInTreeBlocksWhenTheFieldMatches() =
        runTest {
            val a = create("A")
            val b = create("B")
            val c = create("C")
            val fields = SqlCustomFieldRepository(database, outbox, ids, clock, dispatchers)
            val fieldId =
                (
                    fields.saveField(
                        CustomField(id = "", scope = FieldScope.TASK, name = "Prio", kind = FieldKind.TEXT),
                    ) as Outcome.Success<String>
                ).value
            fields.setValue(fieldId, a, "HIGH")
            val provider = TaskFieldValuesProvider(fields, dispatchers)
            val tasksWithFields =
                SqlTaskRepository(
                    database,
                    outbox,
                    ids,
                    clock,
                    SystemZoneProvider,
                    dispatchers,
                    recurrences,
                    copier,
                    provider,
                    EmptyRuleContextProvider,
                )
            dependencies.saveTree(
                b,
                DependencyNode.When(
                    DependencyCondition.FieldIs(a, fieldId, setOf("HIGH")),
                    DependencyNode.leaf(c),
                ),
            )
            assertTrue(tasksWithFields.observeTask(b).first()!!.isBlocked)
        }

    @Test
    fun nextOccurrenceMovesStartAndPreferredDayWithTheDeadline() =
        runTest {
            val id =
                assertIs<Outcome.Success<String>>(
                    tasks.create(
                        TaskDetails(
                            title = "Relazione",
                            dueDate = MONDAY,
                            startDate = LocalDate(2026, 11, 20),
                            preferredDate = LocalDate(2026, 11, 22),
                            estimateMinMinutes = 20,
                            estimateMaxMinutes = 40,
                            opportunistic = true,
                            difficulty = 2,
                        ),
                    ),
                ).value
            series.setRule(id, RecurrenceRule(RepeatFrequency.WEEKLY))

            tasks.setState(id, TaskState.COMPLETED)

            val next = open().single()
            assertEquals(LocalDate(2026, 11, 30), next.dueDate)
            assertEquals(LocalDate(2026, 11, 27), next.startDate)
            assertEquals(LocalDate(2026, 11, 29), next.preferredDate)
            assertEquals(20, next.estimateMinMinutes)
            assertEquals(40, next.estimateMaxMinutes)
            assertTrue(next.opportunistic)
            assertEquals(2, next.difficulty)
        }

    @Test
    fun aSeriesWithOnlyAFutureStartRepeatsFromThatDay() =
        runTest {
            val start = LocalDate(2026, 12, 7)
            val id =
                assertIs<Outcome.Success<String>>(tasks.create(TaskDetails(title = "Corso", startDate = start))).value

            series.setRule(id, RecurrenceRule(RepeatFrequency.WEEKLY))

            val first = tasks.observeTask(id).first()!!
            assertEquals(start, first.dueDate)
            assertEquals(start, first.startDate)
        }
}
