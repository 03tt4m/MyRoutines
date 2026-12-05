package it.matteopinna.myroutines.feature.timer.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.ledger.Attribution
import it.matteopinna.myroutines.core.ledger.AttributionTarget
import it.matteopinna.myroutines.core.ledger.EntryDetails
import it.matteopinna.myroutines.feature.timer.domain.ActivityDraft
import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.domain.toDraft
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

class SqlActivityExtrasTest : SqlTimerRepositoryFixture() {
    private val draft =
        ActivityDraft(
            title = "Lettura",
            taskId = null,
            startedAt = start - 1.hours,
            endedAt = start,
            pause = Duration.ZERO,
            outcome = ActivityOutcome.COMPLETED,
            details = EntryDetails(30.0, "pagine", 5, 3),
            attributions =
                listOf(
                    Attribution(AttributionTarget.PROJECT, "p", 60),
                    Attribution(AttributionTarget.GOAL, "g", 40),
                ),
        )

    @Test
    fun detailsAndAttributionsAreSavedAndCorrected() =
        runTest {
            val id = assertIs<Outcome.Success<String>>(activities.add(draft)).value
            val saved = dayEntries().single()
            assertEquals(draft.details, saved.details)
            assertEquals(draft.attributions.toSet(), saved.attributions.toSet())

            activities.correct(id, saved.toDraft().copy(notes = "bene"), null)
            assertEquals(2, dayEntries().single().attributions.size)

            activities.correct(id, saved.toDraft().copy(details = EntryDetails(), attributions = emptyList()), null)
            val cleared = dayEntries().single()
            assertEquals(EntryDetails(), cleared.details)
            assertEquals(emptyList(), cleared.attributions)
        }

    @Test
    fun weightsThatDoNotAddUpAreRefused() =
        runTest {
            val wrong = draft.copy(attributions = draft.attributions.take(1))

            assertIs<Outcome.Failure>(activities.add(wrong))
            assertIs<Outcome.Failure>(activities.add(draft.copy(details = EntryDetails(quality = 6))))
            assertEquals(0, activities.observeBetween(start - 2.hours, start).first().size)
        }
}
