package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.rule.EmptyRuleContextProvider
import it.matteopinna.myroutines.core.rule.RuleCondition
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.rule.RuleNode
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.DependencyCondition
import it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.domain.FieldScope
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class RecurrenceConditionTest : RecurrenceAndDependencyFixture() {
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
