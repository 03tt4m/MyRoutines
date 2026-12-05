package it.matteopinna.myroutines.feature.calendar.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.inbox.InboxDraft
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
import it.matteopinna.myroutines.notifications.data.ReminderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.time.Clock
import kotlin.time.Instant

/** Characterization of the editor of the app's own events as it behaves today. */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class EventEditorViewModelFixture {
    internal val zone = TimeZone.currentSystemDefault()

    internal val day = LocalDate(2027, 1, 15)

    internal val clock =
        object : Clock {
            override fun now(): Instant = day.atStartOfDayIn(zone)
        }

    internal val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)

    internal val database = MyRoutinesDatabase(driver)

    internal var counter = 0

    internal val ids = IdGenerator { "id-${++counter}" }

    internal val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)

    internal val outbox = DeviceIdentityFactory.outbox(database, ids, clock)

    internal val events =
        SqlEventRepository(
            database,
            outbox,
            ids,
            clock,
            SystemZoneProvider,
            dispatchers,
            ActivityLedger(database, outbox, ids, clock),
        )

    internal val google =
        SqlGoogleEventRepository(database, ids, clock, SystemZoneProvider, dispatchers) {
            "Occupato" to
                "(senza titolo)"
        }

    internal val feed = SqlCalendarFeed(database, dispatchers, google, clock)

    internal val store = EditorStore()

    internal val links = MemoryProjectLinks()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    internal suspend fun editor(id: String = "", prefill: InboxDraft? = null): EventEditorViewModel {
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

    internal suspend fun create(): String =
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

    internal suspend fun EventEditorViewModel.saved(): String {
        val id = MutableStateFlow<String?>(null)
        save(EditScope.ALL) { id.value = it }
        return id.first { it != null }!!
    }
}
