package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.feature.tasks.domain.OverduePolicy
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatAnchor
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

class RecurrenceAndDependencyTest : RecurrenceAndDependencyFixture() {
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
}
