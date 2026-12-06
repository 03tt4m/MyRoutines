package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.routines.domain.LinkMode
import it.matteopinna.myroutines.feature.routines.domain.LinkedSteps
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Linked copies of routines (ADR 0022). */
class SqlLinkedRoutineTest : SqlRoutineRepositoriesFixture() {
    private suspend fun load(id: String) = routines.observe(id).first()!!

    private suspend fun linkedCopy(source: Routine): Routine =
        load(assertIs<Outcome.Success<String>>(routines.createLinkedCopy(source.id, "Domenica")).value)

    private suspend fun renameShower(id: String, title: String) {
        val source = load(id)
        val steps = source.steps.map { if (it.title.startsWith("Doccia")) it.copy(title = title) else it }
        routines.save(source.copy(steps = steps))
    }

    @Test
    fun aCopyRemembersItsSourceAndWaitsForAnAnswer() =
        runTest {
            val source = saved()
            val copy = linkedCopy(source)
            assertEquals(source.id, copy.link?.sourceId)
            assertEquals(source.steps.map { it.id }, copy.steps.map { it.sourceStepId })

            renameShower(source.id, "Doccia fredda")

            val waiting = load(copy.id)
            assertTrue(LinkedSteps.isPending(load(source.id), waiting))
            assertEquals("Doccia", waiting.steps[1].title)
            routines.save(LinkedSteps.update(load(source.id), waiting))
            val updated = load(copy.id)
            assertEquals("Doccia fredda", updated.steps[1].title)
            assertEquals(waiting.steps.map { it.id }, updated.steps.map { it.id })
            assertFalse(LinkedSteps.isPending(load(source.id), updated))
        }

    @Test
    fun anAutomaticCopyFollowsAtOnceAndSoDoesItsOwnCopy() =
        runTest {
            val source = saved()
            val copy = linkedCopy(source)
            routines.save(copy.copy(link = copy.link?.copy(mode = LinkMode.AUTO)))
            val second = linkedCopy(load(copy.id))
            routines.save(second.copy(link = second.link?.copy(mode = LinkMode.AUTO)))

            renameShower(source.id, "Doccia fredda")

            assertEquals("Doccia fredda", load(copy.id).steps[1].title)
            assertEquals("Doccia fredda", load(second.id).steps[1].title)
        }

    @Test
    fun savingTheSourceWithoutStepChangesLeavesTheCopyUpToDate() =
        runTest {
            val source = saved()
            val copy = linkedCopy(source)
            val own = copy.copy(steps = copy.steps.map { if (it.title == "Doccia") it.copy(minutes = 20) else it })
            routines.save(own)

            routines.save(load(source.id).copy(title = "Mattina presto"))

            assertFalse(LinkedSteps.isPending(load(source.id), load(copy.id)))
        }

    @Test
    fun aStepDroppedFromTheCopyDoesNotComeBack() =
        runTest {
            val source = saved()
            val copy = linkedCopy(source)
            routines.save(copy.copy(steps = copy.steps.filterNot { it.title == "Vestirsi" }))

            renameShower(source.id, "Doccia fredda")
            val waiting = load(copy.id)
            routines.save(LinkedSteps.update(load(source.id), waiting))

            assertFalse(load(copy.id).steps.any { it.title == "Vestirsi" })
        }

    @Test
    fun savingTheSameDraftTwiceDropsNothing() =
        runTest {
            val source = saved()
            val copy = linkedCopy(source)
            routines.save(load(source.id).let { it.copy(steps = it.steps + RoutineStep("new-8", "Denti")) })
            val draft = LinkedSteps.update(load(source.id), load(copy.id))

            routines.save(draft)
            routines.save(draft)

            assertEquals(emptySet(), load(copy.id).link?.dropped)
            assertEquals(1, load(copy.id).steps.count { it.title == "Denti" })
        }

    @Test
    fun aNewStepDroppedBeforeSavingStaysOut() =
        runTest {
            val source = saved()
            val copy = linkedCopy(source)
            routines.save(load(source.id).let { it.copy(steps = it.steps + RoutineStep("new-8", "Denti")) })
            val updated = LinkedSteps.update(load(source.id), load(copy.id))
            val teeth = updated.steps.single { it.title == "Denti" }.sourceStepId!!
            val link = updated.link!!

            routines.save(
                updated.copy(
                    steps = updated.steps.filterNot { it.sourceStepId == teeth },
                    link = link.copy(dropped = link.dropped + teeth),
                ),
            )
            renameShower(source.id, "Doccia fredda")

            val merged = LinkedSteps.merge(load(source.id), load(copy.id))
            assertFalse(merged.any { it.title == "Denti" })
        }

    @Test
    fun unlinkingAndDuplicatingGiveIndependentRoutines() =
        runTest {
            val source = saved()
            val copy = linkedCopy(source)
            routines.save(copy.copy(link = null))
            assertNull(load(copy.id).link)

            val duplicate = assertIs<Outcome.Success<String>>(routines.duplicate(linkedCopy(source).id, "Altra")).value
            assertNull(load(duplicate).link)
            assertTrue(load(duplicate).steps.all { it.sourceStepId == null })
        }

    @Test
    fun theLinkTravelsWithSync() =
        runTest {
            val copy = linkedCopy(saved())

            val payloads =
                database.syncOutboxQueries
                    .selectSendable(100)
                    .executeAsList()
                    .map { it.payload }

            assertTrue(payloads.any { "\"sourceId\":\"${copy.link?.sourceId}\"" in it && "\"linkMode\":\"ASK\"" in it })
            assertTrue(payloads.any { "\"sourceStepId\":\"${copy.steps[0].sourceStepId}\"" in it })
        }
}
