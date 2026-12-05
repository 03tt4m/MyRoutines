package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.tasks.domain.DependencyKind
import it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
import it.matteopinna.myroutines.feature.tasks.domain.OverduePolicy
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.needsBypass
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TaskDependencyTest : RecurrenceAndDependencyFixture() {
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
}
