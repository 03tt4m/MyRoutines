package it.matteopinna.myroutines.app.shell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.app.di.sharedModules
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.core.rule.EmptyRuleContextProvider
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.di.desktopDatabaseModule
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.presentation.EventEditorViewModel
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.presentation.GoalEditorViewModel
import it.matteopinna.myroutines.feature.projects.presentation.ProjectEditorViewModel
import it.matteopinna.myroutines.feature.routines.presentation.RoutineEditorViewModel
import it.matteopinna.myroutines.feature.tasks.domain.InboxRepository
import it.matteopinna.myroutines.feature.timer.platform.desktopTimerModule
import it.matteopinna.myroutines.notifications.platform.desktopNotificationsModule
import it.matteopinna.myroutines.sync.di.desktopSyncModule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val TIMEOUT_MS = 20_000L

/**
 * The whole conversion on the production graph: the editor of each type opens on the draft, saving it closes the
 * capture, and Annulla brings the capture back.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class InboxConversionTest {
    private val dataDirectory = Files.createTempDirectory("myroutines-conversion").toFile()
    private val opened = mutableListOf<ViewModel>()
    private lateinit var koin: Koin

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        koin =
            startKoin {
                modules(
                    sharedModules + desktopDatabaseModule(dataDirectory) + desktopTimerModule(dataDirectory) +
                        desktopNotificationsModule() + desktopSyncModule(dataDirectory) +
                        // The real one watches Google events and reads app strings, which need the native UI
                        // libraries that this module's tests do not have.
                        module { single<RuleContextProvider> { EmptyRuleContextProvider } },
                )
            }.koin
    }

    @AfterTest
    fun tearDown() {
        opened.forEach { it.viewModelScope.cancel() }
        stopKoin()
        Dispatchers.resetMain()
    }

    private fun <T : ViewModel> T.tracked(): T = also { opened += it }

    private suspend fun capture(text: String, type: ConversionType): InboxDraft {
        val item = (koin.get<InboxRepository>().capture(text) as Outcome.Success).value
        return InboxDraft.of(item.id, type, text)
    }

    private suspend fun openCaptures() =
        koin
            .get<InboxRepository>()
            .observeOpen()
            .first()
            .map { it.id }

    /** Saves, closes the capture, checks the stored type, then undoes. */
    private suspend fun roundTrip(draft: InboxDraft, save: ((String) -> Unit) -> Unit) {
        val created = CompletableDeferred<String>()
        save { created.complete(it) }
        val id = created.await()
        val conversion = koin.get<InboxConversionViewModel>().tracked()
        conversion.saved(draft, id)
        val message = conversion.messages.first()
        val queries = koin.get<MyRoutinesDatabase>().inboxItemQueries
        val row = queries.selectById(draft.itemId).executeAsOne()
        assertEquals(draft.type.name, row.converted_type)
        assertEquals(id, row.converted_id)
        assertEquals(emptyList(), openCaptures())

        requireNotNull(message.undo).invoke()
        conversion.undone.first()
        assertEquals(listOf(draft.itemId), openCaptures())
        assertNull(queries.selectById(draft.itemId).executeAsOne().converted_id)
        koin.get<InboxRepository>().delete(draft.itemId)
    }

    @Test
    fun projectEditorStartsFromTheCapture() =
        run {
            val draft = capture("Tesi\nprimo capitolo", ConversionType.PROJECT)
            val editor = koin.get<ProjectEditorViewModel> { parametersOf("", draft) }.tracked()
            val project = requireNotNull(editor.draft.first { it != null })
            assertEquals("Tesi", project.name)
            assertEquals("primo capitolo", project.notes)
            roundTrip(draft) { editor.save(it) }
        }

    @Test
    fun routineEditorStartsFromTheCapture() =
        run {
            val draft = capture("Stretching\ndopo la corsa", ConversionType.ROUTINE)
            val editor = koin.get<RoutineEditorViewModel> { parametersOf("", draft) }.tracked()
            val routine = requireNotNull(editor.draft.first { it != null })
            assertEquals("Stretching", routine.title)
            assertEquals("dopo la corsa", routine.notes)
            roundTrip(draft) { editor.save(onSaved = it) }
        }

    @Test
    fun goalEditorStartsFromTheCapture() =
        run {
            val draft = capture("Correre\nsenza fretta", ConversionType.GOAL)
            val editor = koin.get<GoalEditorViewModel> { parametersOf("", draft) }.tracked()
            val form = requireNotNull(editor.form.first { it != null })
            assertEquals("Correre", form.title)
            assertEquals("senza fretta", form.notes)
            editor.update { it.copy(kind = GoalKind.TIME, target = "3") }
            roundTrip(draft) { editor.save(it) }
        }

    @Test
    fun eventEditorStartsFromTheCaptureAndItsSuggestion() =
        run {
            val draft =
                capture("Dentista | controllo\nportare le lastre", ConversionType.EVENT)
                    .copy(date = LocalDate(2027, 12, 31), time = LocalTime(23, 30))
            val editor = koin.get<EventEditorViewModel> { parametersOf("", "", "", draft) }.tracked()
            val event = requireNotNull(editor.draft.first { it != null })
            assertEquals("Dentista | controllo", event.title)
            assertEquals("portare le lastre", event.notes)
            assertEquals(LocalDate(2027, 12, 31), event.startDate)
            assertEquals(LocalTime(23, 30), event.startTime)
            // One hour from 23:30 ends the next year.
            assertEquals(LocalDate(2028, 1, 1), event.endDate)
            roundTrip(draft) { editor.save(EditScope.ALL, it) }
        }

    @Test
    fun editorsStillOpenWithoutADraft() =
        run {
            val project = koin.get<ProjectEditorViewModel> { parametersOf("") }.tracked()
            val routine = koin.get<RoutineEditorViewModel> { parametersOf("") }.tracked()
            val goal = koin.get<GoalEditorViewModel> { parametersOf("") }.tracked()
            val event = koin.get<EventEditorViewModel> { parametersOf("", "", "") }.tracked()
            assertEquals("", requireNotNull(project.draft.first { it != null }).name)
            assertEquals("", requireNotNull(routine.draft.first { it != null }).title)
            assertEquals("", requireNotNull(goal.form.first { it != null }).title)
            assertTrue(requireNotNull(event.draft.first { it != null }).title.isEmpty())
        }

    private fun run(block: suspend () -> Unit) = runBlocking { withTimeout(TIMEOUT_MS) { block() } }
}
