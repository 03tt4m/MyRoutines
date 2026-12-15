package it.matteopinna.myroutines.notifications.engine

import it.matteopinna.myroutines.notifications.domain.AnchorOccurrence
import it.matteopinna.myroutines.notifications.domain.AutoCandidate
import it.matteopinna.myroutines.notifications.domain.AutoGroup
import it.matteopinna.myroutines.notifications.domain.AutoReminderSource
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AutoReminderEngineTest : ReminderEngineFixture() {
    private val source =
        object : AutoReminderSource {
            override fun observeChanges(): Flow<Unit> = MutableStateFlow(Unit)

            override fun observeGroups(): Flow<List<AutoGroup>> = MutableStateFlow(emptyList())

            override suspend fun candidates(from: LocalDate, to: LocalDate): List<AutoCandidate> =
                listOf(
                    AutoCandidate(
                        "event:g:work",
                        ReminderTargetType.EVENT,
                        AnchorOccurrence("g1", ReminderAnchor.START, day, LocalTime(10, 0), zone, "Riunione"),
                    ),
                )
        }

    private val auto =
        ReminderEngine(
            database,
            reminders,
            listOf(events),
            center,
            quiet,
            settings,
            clock,
            { zone },
            dispatchers,
            autoSources = listOf(source),
        )

    @Test
    fun aRuleOfTheCalendarRingsForItsEventsWithoutAReminderOnThem() =
        runTest {
            settings.setAuto("event:g:work", listOf(10))
            assertEquals(at(9, 50), auto.tick().nextAt)

            clock.current = at(9, 51)
            assertEquals(listOf("Riunione"), auto.tick().delivered.map { it.title })
        }

    @Test
    fun aCalendarWithoutARuleStaysQuiet() =
        runTest {
            settings.setAuto("event:g:other", listOf(10))
            auto.tick()
            clock.current = at(9, 55)
            assertTrue(auto.tick().delivered.isEmpty())
        }

    @Test
    fun switchingTheRuleOffTakesTheNotificationBack() =
        runTest {
            settings.setAuto("event:g:work", listOf(10))
            auto.tick()
            clock.current = at(9, 51)
            val ringing = auto.tick().delivered.single()

            settings.setAuto("event:g:work", emptyList())
            assertEquals(listOf(ringing.id), auto.tick().withdrawn)
        }
}
