package it.matteopinna.myroutines.feature.tasks.presentation.places

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.StandaloneChecklist
import it.matteopinna.myroutines.database.placeRepository
import it.matteopinna.myroutines.database.standaloneChecklistRepository
import it.matteopinna.myroutines.feature.tasks.presentation.checklists.StandaloneChecklistViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

/** Places, movements and standalone checklists, on a database in memory. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlaceAndChecklistViewModelTest {
    private val clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(1_800_000_000_000)
        }
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun aPlaceIsSavedWithTheAddressTrimmedAndCanBeDeleted() =
        runTest {
            val viewModel = PlaceViewModel(placeRepository(database, outbox, ids, dispatchers, clock))

            viewModel.savePlace("", "Casa", "  Via Roma 1  ")
            val place = viewModel.places.first { it.isNotEmpty() }.single()
            viewModel.deletePlace(place.id)

            assertEquals("Casa", place.title)
            assertEquals("Via Roma 1", place.address)
            assertEquals(emptyList(), viewModel.places.first { it.isEmpty() })
        }

    @Test
    fun anItemOfAChecklistCanBeTicked() =
        runTest {
            val viewModel =
                StandaloneChecklistViewModel(
                    standaloneChecklistRepository(database, outbox, ids, dispatchers, clock),
                    clock,
                    SystemZoneProvider,
                )

            viewModel.create(
                StandaloneChecklist("", "Valigia", 0, 0, null, 0),
                emptyList(),
            ) {}
            val checklist = viewModel.checklists.first { it.isNotEmpty() }.single()
            val events = viewModel.events(checklist.id) {}
            events.onAdd("Documenti", null, "")
            val item = viewModel.observeItems(checklist.id).first { it.isNotEmpty() }.single()
            events.onToggle(item.id, true)

            assertEquals("Documenti", item.title)
            assertEquals(
                true,
                viewModel
                    .observeItems(checklist.id)
                    .first { it.single().done }
                    .single()
                    .done,
            )
        }
}
