package it.matteopinna.myroutines.feature.calendar.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.calendar.data.SqlCalendarFeed
import it.matteopinna.myroutines.feature.calendar.data.SqlEventRepository
import it.matteopinna.myroutines.feature.calendar.data.SqlGoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.ConflictSeverity
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.planner.Availability
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.DaySituation
import it.matteopinna.myroutines.feature.calendar.domain.planner.ScoreWeights
import it.matteopinna.myroutines.feature.calendar.domain.toItems
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.event_moved
import it.matteopinna.myroutines.feature.calendar.resources.event_moved_over
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** Step 6c: the same conflict check in the Google editor and after a drag (spec §8 conflicts). */
class ConflictFinderTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val zone = TimeZone.currentSystemDefault()
    private val day = LocalDate(2026, 11, 2)
    private val clock =
        object : Clock {
            override fun now(): Instant = day.atStartOfDayIn(zone)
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
            "Occupato" to "(senza titolo)"
        }
    private val feed = SqlCalendarFeed(database, dispatchers, google, clock)
    private val planner = FixedPlanner()
    private val finder = ConflictFinder(events, feed, planner, SystemZoneProvider)

    private fun event(title: String, from: Int, to: Int, kind: EventKind = EventKind.EVENT) =
        CalendarEvent(
            id = "",
            title = title,
            startDate = day,
            startTime = LocalTime(from, 0),
            endTime = LocalTime(to, 0),
            timeZone = zone,
            kind = kind,
        )

    private suspend fun save(event: CalendarEvent): String = assertIs<Outcome.Success<String>>(events.save(event)).value

    private fun mover(queue: MessageQueue): EventMover {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val series = SeriesChanges(events, google, null, null, queue, scope)
        return EventMover(events, google, feed, planner, SystemZoneProvider, queue, scope, series, null)
    }

    @Test
    fun aDraftOverAnAppointmentIsSeriousAndGetsFreeTimes() =
        runTest {
            save(event("Esame", 10, 12))
            val check = finder.observe(event("Studio", 11, 12), isSelf = { false }).first()
            assertEquals(listOf("Esame"), check.conflicts.map { it.title })
            assertEquals(ConflictSeverity.SERIOUS, check.conflicts.single().severity)
            assertTrue(check.alternatives.isNotEmpty())
        }

    @Test
    fun theEventItselfNeverCounts() =
        runTest {
            val id = save(event("Esame", 10, 12))
            val moved = event("Esame", 11, 13).copy(id = id)
            assertTrue(
                finder
                    .observe(moved, eventRef(id))
                    .first()
                    .conflicts
                    .isEmpty(),
            )
        }

    @Test
    fun aDragOntoAnAppointmentSaysSoAndCanBeUndone() =
        runTest {
            save(event("Esame", 10, 12))
            val blockId = save(event("Ripasso", 8, 9, EventKind.BLOCK))
            val queue = MessageQueue()
            val item =
                events
                    .observe(blockId)
                    .first()!!
                    .toItems(day, day, zone)
                    .single()

            mover(queue).move(item, days = 0, minutes = 120)
            val message = queue.messages.first()
            assertEquals(Res.string.event_moved_over, message.text)
            assertEquals(listOf<Any>("Esame"), message.args)

            message.undo!!()
            assertEquals(LocalTime(8, 0), events.observe(blockId).first()!!.startTime)
        }

    @Test
    fun aDragToAFreeTimeKeepsThePlainMessage() =
        runTest {
            save(event("Esame", 10, 12))
            val blockId = save(event("Ripasso", 8, 9, EventKind.BLOCK))
            val queue = MessageQueue()
            val item =
                events
                    .observe(blockId)
                    .first()!!
                    .toItems(day, day, zone)
                    .single()

            mover(queue).move(item, days = 0, minutes = 360)
            assertEquals(Res.string.event_moved, queue.messages.first().text)
        }
}

internal class FixedPlanner : PlannerSource {
    override fun observeCandidates(): Flow<List<Candidate>> = flowOf(emptyList())

    override fun observeProfile(day: LocalDate): Flow<DayProfile> = flowOf(DayProfile.NORMAL)

    override suspend fun setProfile(day: LocalDate, profile: DayProfile) = Unit

    override fun observeSituation(day: LocalDate): Flow<DaySituation> = flowOf(DaySituation.NONE)

    override suspend fun setSituation(day: LocalDate, situation: DaySituation) = Unit

    override fun observeAvailability(profile: DayProfile): Flow<Availability> = flowOf(profile.defaults)

    override suspend fun setAvailability(profile: DayProfile, availability: Availability) = Unit

    override fun observeRoutineVariants(day: LocalDate) =
        flowOf(
            emptyMap<String, it.matteopinna.myroutines.core.routine.RoutineVariant>(),
        )

    override suspend fun setRoutineVariant(
        day: LocalDate,
        routineId: String,
        variant: it.matteopinna.myroutines.core.routine.RoutineVariant?,
    ) = Unit

    override suspend fun reschedule(moves: Map<String, LocalDate>): Outcome<Unit> = Outcome.Success(Unit)

    override fun observeWeights(): Flow<ScoreWeights> = flowOf(ScoreWeights())

    override suspend fun setWeights(weights: ScoreWeights) = Unit

    override fun observeProposeEveryMorning(): Flow<Boolean> = flowOf(false)

    override suspend fun setProposeEveryMorning(enabled: Boolean) = Unit

    override fun observeLastProposeDate(): Flow<LocalDate?> = flowOf(null)

    override suspend fun setLastProposeDate(date: LocalDate?) = Unit
}
