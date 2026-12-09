package it.matteopinna.myroutines.feature.tasks.presentation.inbox

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.data.SqlInboxRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlLabelRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlNoteRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlTaskRepository
import it.matteopinna.myroutines.feature.tasks.data.TaskRecurrences
import it.matteopinna.myroutines.feature.tasks.domain.InboxItem
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.time.Clock

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
abstract class InboxViewModelFixture {
    internal val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)

    internal val database = MyRoutinesDatabase(driver)

    internal var counter = 0

    internal val ids = IdGenerator { "id-${++counter}" }

    internal val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)

    internal val outbox = DeviceIdentityFactory.outbox(database, ids, Clock.System)

    internal val inbox = SqlInboxRepository(database, outbox, ids, Clock.System, dispatchers)

    internal val tasks =
        SqlTaskRepository(
            database,
            outbox,
            ids,
            Clock.System,
            SystemZoneProvider,
            dispatchers,
            TaskRecurrences(database, outbox, ids, Clock.System, SystemZoneProvider),
            { _, _ -> },
        )

    internal val today = LocalDate(2026, 12, 4)

    internal val clock =
        object : Clock {
            override fun now() = LocalDateTime(today, LocalTime(12, 0)).toInstant(TimeZone.currentSystemDefault())
        }

    internal val projects =
        object : ProjectCatalog {
            override suspend fun createNamed(name: String): Outcome<String> = Outcome.Success(name)

            override fun observeAll() = flowOf(listOf(Project(id = "t", name = "Tesi")))
        }

    internal val labels = SqlLabelRepository(database, outbox, tasks, ids, Clock.System, dispatchers)

    internal val notes = SqlNoteRepository(database, outbox, ids, Clock.System, dispatchers)

    internal fun viewModel() = InboxViewModel(inbox, tasks, projects, labels, notes, clock, SystemZoneProvider)

    internal suspend fun capture(text: String) = (inbox.capture(text) as Outcome.Success<InboxItem>).value

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }
}
