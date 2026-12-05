package it.matteopinna.myroutines.app.windows

import it.matteopinna.myroutines.app.settings.InMemoryStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class WindowsSettingsViewModelTest {
    private val repository = WindowsSettingsRepository(InMemoryStore())
    private val newChord = KeyChord(ctrl = true, alt = true, key = "Y")

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun stored() = repository.observe().first()

    private suspend fun loadedViewModel() =
        WindowsSettingsViewModel(repository).also { it.settings.filterNotNull().first() }

    @Test
    fun theStoredSettingsAreLoaded() =
        runTest {
            assertEquals(WindowsSettings(), loadedViewModel().settings.value)
        }

    @Test
    fun aRecordedShortcutIsSaved() =
        runTest {
            val viewModel = loadedViewModel()

            viewModel.onShortcutRecorded(ShortcutAction.TODAY, newChord)

            assertEquals(newChord, stored().shortcuts.chordFor(ShortcutAction.TODAY))
            assertNull(viewModel.rejected.value)
        }

    @Test
    fun aShortcutAlreadyInUseIsRefusedUntilTheNextRecording() =
        runTest {
            val viewModel = loadedViewModel()

            viewModel.onShortcutRecorded(ShortcutAction.TODAY, ShortcutAction.CAPTURE.default)

            val refusal = assertIs<ShortcutChange.Duplicate>(viewModel.rejected.value)
            assertEquals(ShortcutAction.CAPTURE, refusal.other)
            assertEquals(WindowsSettings(), stored())

            viewModel.onRecordingStarted()
            assertNull(viewModel.rejected.value)
        }

    @Test
    fun aShortcutRecordedBeforeTheSettingsAreLoadedIsIgnored() =
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            val viewModel = WindowsSettingsViewModel(repository)

            viewModel.onShortcutRecorded(ShortcutAction.TODAY, newChord)
            testScheduler.advanceUntilIdle()

            assertEquals(WindowsSettings(), stored())
            assertNull(viewModel.rejected.value)
        }

    @Test
    fun resettingShortcutsRestoresTheDefaultsAndClearsTheRefusal() =
        runTest {
            val viewModel = loadedViewModel()
            viewModel.onShortcutRecorded(ShortcutAction.TODAY, newChord)
            viewModel.onShortcutRecorded(ShortcutAction.TODAY, ShortcutAction.CAPTURE.default)

            viewModel.onShortcutsReset()

            assertEquals(ShortcutBindings(), stored().shortcuts)
            assertNull(viewModel.rejected.value)
        }

    @Test
    fun everyChoiceReachesTheRepositoryAndResetUndoesThemAll() =
        runTest {
            val viewModel = loadedViewModel()

            viewModel.onStartupSelected(StartupMode.TRAY)
            viewModel.onCloseBehaviorSelected(CloseBehavior.EXIT)
            viewModel.onMiniWindowChanged(false)

            assertEquals(
                WindowsSettings(startup = StartupMode.TRAY, closeBehavior = CloseBehavior.EXIT, miniWindow = false),
                stored(),
            )

            viewModel.onReset()

            assertEquals(WindowsSettings(), stored())
        }
}
