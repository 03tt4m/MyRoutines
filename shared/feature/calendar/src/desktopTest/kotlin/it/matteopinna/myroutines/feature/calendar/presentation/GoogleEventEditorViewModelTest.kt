package it.matteopinna.myroutines.feature.calendar.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.calendar.GoogleColorLabels
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.task.ExternalTaskChange
import it.matteopinna.myroutines.core.task.ExternalTaskWriter
import it.matteopinna.myroutines.core.task.ImportedTask
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.feature.calendar.data.CommitmentConversion
import it.matteopinna.myroutines.feature.calendar.data.ConflictConfirmationSettings
import it.matteopinna.myroutines.feature.calendar.data.SqlCalendarFeed
import it.matteopinna.myroutines.feature.calendar.data.SqlEventRepository
import it.matteopinna.myroutines.feature.calendar.data.SqlGoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.error_end
import it.matteopinna.myroutines.feature.calendar.resources.error_title
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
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
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant

/** Characterization of the editor of a new Google event as it behaves today. */
@OptIn(ExperimentalCoroutinesApi::class)
class GoogleEventEditorViewModelTest {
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

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        database.googleCalendarQueries.insertCalendar("cal", "g-cal", "Lavoro", 0xFF4285F4, "owner", 0, 1, 1, 0, 0)
        database.googleCalendarQueries.setCalendarOptions(1, 1, 1, "FULL", 0, "cal")
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    private suspend fun editor(): GoogleEventEditorViewModel {
        val viewModel =
            GoogleEventEditorViewModel(
                "",
                "cal",
                "",
                google,
                events,
                feed,
                FixedPlanner(),
                clock,
                SystemZoneProvider,
                MemoryProjectLinks(),
                ConflictConfirmationSettings(store),
                events,
                CommitmentConversion(NoTasks, ids, SystemZoneProvider, GoogleColorLabels(NoSettings)),
            )
        viewModel.draft.first { it != null }
        return viewModel
    }

    @Test
    fun aNewGoogleEventLastsAnHourFromNineInAWritableCalendar() =
        runTest {
            val viewModel = editor()
            viewModel.calendars.launchIn(backgroundScope)
            val draft = viewModel.draft.value!!

            assertEquals(LocalTime(9, 0), draft.startTime)
            assertEquals(LocalTime(10, 0), draft.endTime)
            assertNull(viewModel.stored.value)
            assertEquals(listOf("cal"), viewModel.calendars.first { it.isNotEmpty() }.map { it.id })
        }

    @Test
    fun savingWithoutATitleOrWithAnEndBeforeTheStartSaysWhy() =
        runTest {
            val viewModel = editor()

            viewModel.save { error("not saved") }
            assertEquals(Res.string.error_title, viewModel.messages.first().text)
            viewModel.update { it.copy(title = "Riunione") }
            viewModel.setEnd(day, LocalTime(8, 0))
            viewModel.save { error("not saved") }

            assertEquals(Res.string.error_end, viewModel.messages.first().text)
        }

    @Test
    fun aSavedEventIsStoredAtOnce() =
        runTest {
            val viewModel = editor()
            viewModel.update { it.copy(title = "Riunione") }
            val done = MutableStateFlow(false)

            viewModel.save { done.value = true }

            done.first { it }
            assertEquals(
                "Riunione",
                feed
                    .observe(day, day, zone)
                    .first()
                    .single()
                    .title,
            )
        }
}

private object NoTasks : ExternalTaskWriter {
    override suspend fun create(task: ImportedTask) = Outcome.Success(Unit)

    override suspend fun change(id: String, change: ExternalTaskChange) = Outcome.Success(Unit)

    override suspend fun trash(id: String) = Outcome.Success(Unit)
}

/** Settings that hold nothing: no colour has a category. */
private object NoSettings : KeyValueStore {
    override fun observe(key: String): kotlinx.coroutines.flow.Flow<String?> = kotlinx.coroutines.flow.flowOf(null)

    override suspend fun put(key: String, value: String) = Unit
}
