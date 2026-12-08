package it.matteopinna.myroutines.feature.goals.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.goals.data.GoalSync
import it.matteopinna.myroutines.feature.goals.data.SqlGoalRepository
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import it.matteopinna.myroutines.feature.goals.domain.Levels
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.editor_error_dates
import it.matteopinna.myroutines.feature.goals.resources.editor_error_levels
import it.matteopinna.myroutines.feature.goals.resources.editor_error_target
import it.matteopinna.myroutines.feature.goals.resources.editor_error_title
import it.matteopinna.myroutines.feature.goals.resources.editor_saved
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** Characterization of the goal editor as it behaves today. */
@OptIn(ExperimentalCoroutinesApi::class)
class GoalEditorViewModelTest {
    private val zone = TimeZone.currentSystemDefault()
    private val today = LocalDate(2027, 1, 15)
    private val clock =
        object : Clock {
            override fun now(): Instant = today.atStartOfDayIn(zone).plus(12.hours)
        }
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
    private val repository = SqlGoalRepository(database, GoalSync(database, outbox), ids, clock, dispatchers)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    private suspend fun editor(id: String = "", prefill: InboxDraft? = null): GoalEditorViewModel {
        val viewModel = GoalEditorViewModel(id, repository, clock, SystemZoneProvider, prefill)
        viewModel.form.first { it != null }
        return viewModel
    }

    private suspend fun stored(id: String): Goal =
        repository
            .observeAll(zone)
            .first()
            .single { it.goal.id == id }
            .goal

    private suspend fun create(): String =
        (
            repository.create(
                Goal(
                    id = "",
                    title = "Studiare",
                    kind = GoalKind.TIME,
                    levels = Levels(60.0, 120.0, 180.0),
                    startDate = today,
                    period = GoalPeriod.WEEK,
                ),
            ) as Outcome.Success<String>
        ).value

    private suspend fun GoalEditorViewModel.saved(): String {
        val id = MutableStateFlow<String?>(null)
        save { id.value = it }
        return id.first { it != null }!!
    }

    @Test
    fun aNewGoalStartsTodayFromTheInboxText() =
        runTest {
            val viewModel = editor(prefill = InboxDraft("item", ConversionType.GOAL, "Correre", "con calma"))
            val form = viewModel.form.value!!

            assertTrue(viewModel.isNew)
            assertEquals("Correre", form.title)
            assertEquals("con calma", form.notes)
            assertEquals(today, form.startDate)
            assertFalse(viewModel.changesPlan)
        }

    @Test
    fun savingWithoutATargetOrATitleSaysWhy() =
        runTest {
            val viewModel = editor()
            viewModel.update { it.copy(kind = GoalKind.TIME) }

            viewModel.save { error("not saved") }
            assertEquals(Res.string.editor_error_target, viewModel.messages.first().text)
            viewModel.update { it.copy(target = "2") }
            viewModel.save { error("not saved") }

            assertEquals(Res.string.editor_error_title, viewModel.messages.first().text)
            assertTrue(repository.observeAll(zone).first().isEmpty())
        }

    @Test
    fun hoursTypedForATimeGoalAreStoredAsMinutes() =
        runTest {
            val viewModel = editor()
            viewModel.update { it.copy(kind = GoalKind.TIME) }
            viewModel.update { it.copy(title = "Studiare", minimum = "1", target = "2,5", ideal = "4") }

            val id = viewModel.saved()

            assertEquals(Levels(60.0, 150.0, 240.0), stored(id).levels)
            assertEquals(Res.string.editor_saved, viewModel.messages.first().text)
        }

    @Test
    fun anExistingGoalAsksWhyOnlyWhenThePlanChanges() =
        runTest {
            val id = create()
            val viewModel = editor(id)
            assertEquals("2:00", viewModel.form.value!!.target)
            viewModel.update { it.copy(title = "Ripassare") }
            assertFalse(viewModel.changesPlan)
            viewModel.update { it.copy(target = "3", reason = "esame vicino") }
            assertTrue(viewModel.changesPlan)

            viewModel.saved()

            assertEquals("Ripassare", stored(id).title)
            assertEquals(180.0, stored(id).levels.target)
            assertFalse(viewModel.changesPlan)
        }

    @Test
    fun aBadLevelOrDateLeavesTheStoredGoalUntouched() =
        runTest {
            val id = create()
            val viewModel = editor(id)

            viewModel.update { it.copy(title = "Altro", minimum = "5") }
            viewModel.save { error("not saved") }
            assertEquals(Res.string.editor_error_levels, viewModel.messages.first().text)
            viewModel.update { it.copy(minimum = "1", dueDate = LocalDate(2026, 1, 1)) }
            viewModel.save { error("not saved") }

            assertEquals(Res.string.editor_error_dates, viewModel.messages.first().text)
            assertEquals("Studiare", stored(id).title)
        }
}
