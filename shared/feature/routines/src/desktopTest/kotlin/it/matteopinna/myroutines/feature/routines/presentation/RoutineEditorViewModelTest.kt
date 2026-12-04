package it.matteopinna.myroutines.feature.routines.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.routines.data.RoutinePayloads
import it.matteopinna.myroutines.feature.routines.data.SqlRoutineRepository
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.error_title
import it.matteopinna.myroutines.notifications.domain.Reminder
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

private class MemoryReminders : ReminderRepository {
    val stored = MutableStateFlow(emptyMap<ReminderTarget, List<ReminderSpec>>())

    override fun observeAll(): Flow<List<Reminder>> = flowOf(emptyList())

    override fun observe(target: ReminderTarget): Flow<List<ReminderSpec>> = stored.map { it[target].orEmpty() }

    override suspend fun replace(target: ReminderTarget, specs: List<ReminderSpec>): Outcome<Unit> {
        stored.value += target to specs
        return Outcome.Success(Unit)
    }
}

/** Characterization of the routine editor as it behaves today. */
@OptIn(ExperimentalCoroutinesApi::class)
class RoutineEditorViewModelTest {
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
    private val routines = SqlRoutineRepository(database, RoutinePayloads(outbox), ids, clock, dispatchers)
    private val reminders = MemoryReminders()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    private suspend fun editor(id: String = "", prefill: InboxDraft? = null): RoutineEditorViewModel {
        val viewModel = RoutineEditorViewModel(id, routines, reminders, clock, SystemZoneProvider, prefill)
        viewModel.draft.first { it != null }
        return viewModel
    }

    private val RoutineEditorViewModel.steps: List<String> get() = draft.value!!.steps.map { it.title }

    private suspend fun saved(title: String = "Mattina"): String =
        (
            routines.save(
                Routine(id = "", title = title, steps = listOf(RoutineStep("new-1", "Doccia", minutes = 10))),
            ) as
                Outcome.Success<String>
        ).value

    @Test
    fun aNewRoutineStartsFromTheInboxText() =
        runTest {
            val viewModel = editor(prefill = InboxDraft("item", ConversionType.ROUTINE, "Sera", "luci spente"))

            assertTrue(viewModel.isNew)
            assertEquals("Sera", viewModel.draft.value!!.title)
            assertEquals("luci spente", viewModel.draft.value!!.notes)
        }

    @Test
    fun stepsAreAddedChangedMovedAndRemovedInTheDraft() =
        runTest {
            val viewModel = editor()
            viewModel.addStep("  ", isPhase = false)
            viewModel.addStep(" Doccia ", isPhase = false)
            viewModel.addStep("Colazione", isPhase = false)
            assertEquals(listOf("Doccia", "Colazione"), viewModel.steps)
            val first =
                viewModel.draft.value!!
                    .steps
                    .first()

            viewModel.moveStep(first, -1)
            assertEquals(listOf("Doccia", "Colazione"), viewModel.steps)
            viewModel.moveStep(first, 1)
            assertEquals(listOf("Colazione", "Doccia"), viewModel.steps)
            viewModel.updateStep(first.copy(title = "Bagno"))
            assertEquals(listOf("Colazione", "Bagno"), viewModel.steps)
            viewModel.removeStep(first)

            assertEquals(listOf("Colazione"), viewModel.steps)
            assertTrue(routines.observeAll().first().isEmpty(), "nothing is stored before saving")
        }

    @Test
    fun savingWithoutATitleSaysWhy() =
        runTest {
            val viewModel = editor()
            var savedId: String? = null

            viewModel.save { savedId = it }

            assertEquals(Res.string.error_title, viewModel.messages.first().text)
            assertEquals(null, savedId)
        }

    @Test
    fun savingANewRoutineStoresItWithItsRemindersAndEmptiesTheEditor() =
        runTest {
            val viewModel = editor()
            viewModel.update { it.copy(title = "Sera") }
            viewModel.setReminders(listOf(ReminderSpec(ReminderAnchor.entries.first(), offsetMinutes = 10)))
            val done = MutableStateFlow<String?>(null)

            viewModel.save { done.value = it }

            val id = done.first { it != null }!!
            assertEquals("Sera", routines.observe(id).first()!!.title)
            assertEquals(
                1,
                reminders.stored.value.entries
                    .single { it.key.id == id }
                    .value.size,
            )
            assertEquals("", viewModel.draft.value!!.title)
            assertTrue(viewModel.reminders.value.isEmpty())
        }

    @Test
    fun anExistingRoutineLoadsAndCanBeDeleted() =
        runTest {
            val id = saved()
            val viewModel = editor(id)
            viewModel.others.launchIn(backgroundScope)
            assertEquals("Mattina", viewModel.draft.value!!.title)
            assertTrue(viewModel.others.value.isEmpty())
            val deleted = MutableStateFlow(false)

            viewModel.delete { deleted.value = true }

            deleted.first { it }
            assertTrue(routines.observeAll().first().isEmpty())
        }

    /** Copying a saved routine reads a string resource, which needs the native UI library: not covered here. */
    @Test
    fun aNewRoutineHasNothingToCopyOrToDelete() =
        runTest {
            val viewModel = editor()
            viewModel.duplicate { error("a new routine cannot be copied") }
            var closed = false

            viewModel.delete { closed = true }

            assertTrue(closed)
        }
}
