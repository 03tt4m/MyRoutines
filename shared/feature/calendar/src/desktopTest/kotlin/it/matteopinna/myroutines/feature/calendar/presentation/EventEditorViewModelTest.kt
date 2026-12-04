package it.matteopinna.myroutines.feature.calendar.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.feature.calendar.data.ConflictConfirmationSettings
import it.matteopinna.myroutines.feature.calendar.data.SqlCalendarFeed
import it.matteopinna.myroutines.feature.calendar.data.SqlEventRepository
import it.matteopinna.myroutines.feature.calendar.data.SqlGoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.error_end
import it.matteopinna.myroutines.feature.calendar.resources.error_title
import it.matteopinna.myroutines.feature.calendar.resources.event_deleted
import it.matteopinna.myroutines.notifications.data.ReminderSettings
import it.matteopinna.myroutines.notifications.domain.Reminder
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant

private object NoReminders : ReminderRepository {
    override fun observeAll(): Flow<List<Reminder>> = flowOf(emptyList())

    override fun observe(target: ReminderTarget): Flow<List<ReminderSpec>> = flowOf(emptyList())

    override suspend fun replace(target: ReminderTarget, specs: List<ReminderSpec>): Outcome<Unit> =
        Outcome.Success(Unit)
}

/** Characterization of the editor of the app's own events as it behaves today. */
@OptIn(ExperimentalCoroutinesApi::class)
class EventEditorViewModelTest {
    private val zone = TimeZone.currentSystemDefault()
    private val day = LocalDate(2027, 1, 15)
    private val clock =
        object : Clock {
            override fun now(): Instant = day.atStartOfDayIn(zone)
        }
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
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
            "Occupato" to
                "(senza titolo)"
        }
    private val feed = SqlCalendarFeed(database, dispatchers, google, clock)
    private val store = EditorStore()
    private val links = MemoryProjectLinks()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    private suspend fun editor(id: String = "", prefill: InboxDraft? = null): EventEditorViewModel {
        val viewModel =
            EventEditorViewModel(
                id,
                "",
                "",
                events,
                feed,
                feed,
                FixedPlanner(),
                clock,
                SystemZoneProvider,
                NoReminders,
                ReminderSettings(store),
                links,
                ConflictConfirmationSettings(store),
                prefill,
            )
        viewModel.draft.first { it != null }
        return viewModel
    }

    private suspend fun create(): String =
        (
            events.save(
                CalendarEvent(
                    id = "",
                    title = "Visita",
                    startDate = day,
                    startTime = LocalTime(10, 0),
                    endTime = LocalTime(11, 0),
                    timeZone = zone,
                ),
            ) as Outcome.Success<String>
        ).value

    private suspend fun EventEditorViewModel.saved(): String {
        val id = MutableStateFlow<String?>(null)
        save(EditScope.ALL) { id.value = it }
        return id.first { it != null }!!
    }

    @Test
    fun aNewEventLastsAnHourFromNine() =
        runTest {
            val draft = editor().draft.value!!

            assertEquals(day, draft.startDate)
            assertEquals(LocalTime(9, 0), draft.startTime)
            assertEquals(LocalTime(10, 0), draft.endTime)
        }

    @Test
    fun aSuggestionFromTheInboxFillsTitleAndTime() =
        runTest {
            val prefill =
                InboxDraft("item", ConversionType.EVENT, "Dentista", "", date = day, time = LocalTime(15, 0))

            val draft = editor(prefill = prefill).draft.value!!

            assertEquals("Dentista", draft.title)
            assertEquals(LocalTime(15, 0), draft.startTime)
            assertEquals(LocalTime(16, 0), draft.endTime)
        }

    @Test
    fun movingTheStartKeepsTheLengthEvenAcrossMidnight() =
        runTest {
            val viewModel = editor()

            viewModel.setStart(day, LocalTime(23, 30))
            val draft = viewModel.draft.value!!

            assertEquals(LocalDate(2027, 1, 16), draft.endDate)
            assertEquals(LocalTime(0, 30), draft.endTime)
        }

    @Test
    fun savingWithoutATitleOrWithAnEndBeforeTheStartSaysWhy() =
        runTest {
            val viewModel = editor()

            viewModel.save(EditScope.ALL) { error("not saved") }
            assertEquals(Res.string.error_title, viewModel.messages.first().text)
            viewModel.update { it.copy(title = "Visita") }
            viewModel.setEnd(day, LocalTime(8, 0))
            viewModel.save(EditScope.ALL) { error("not saved") }

            assertEquals(Res.string.error_end, viewModel.messages.first().text)
        }

    @Test
    fun savingStoresTheEventAndItsProject() =
        runTest {
            val viewModel = editor()
            viewModel.update { it.copy(title = "Visita") }
            viewModel.setProject("thesis")

            val id = viewModel.saved()

            assertEquals("Visita", events.observe(id).first()!!.title)
            assertEquals("thesis", links.links.value[ProjectCalendarEventReference.internal(id)])
        }

    @Test
    fun aDeletedEventComesBackWithUndo() =
        runTest {
            val id = create()
            val viewModel = editor(id)
            val closed = MutableStateFlow(false)

            viewModel.delete(EditScope.ALL) { closed.value = true }
            closed.first { it }
            assertNull(events.observe(id).first())
            val message = viewModel.messages.first()
            assertEquals(Res.string.event_deleted, message.text)
            message.undo!!.invoke()

            assertNotNull(events.observe(id).first { it != null })
        }
}
