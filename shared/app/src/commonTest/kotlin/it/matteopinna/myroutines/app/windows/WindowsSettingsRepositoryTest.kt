package it.matteopinna.myroutines.app.windows

import it.matteopinna.myroutines.app.settings.InMemoryStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class WindowsSettingsRepositoryTest {
    private val repository = WindowsSettingsRepository(InMemoryStore())

    @Test
    fun defaultsWhenNothingIsStored() =
        runTest {
            assertEquals(WindowsSettings(), repository.observe().first())
        }

    @Test
    fun storesEachSetting() =
        runTest {
            repository.setStartup(StartupMode.TRAY)
            repository.setCloseBehavior(CloseBehavior.EXIT)
            repository.setMiniWindow(false)
            val settings = repository.observe().first()
            assertEquals(StartupMode.TRAY, settings.startup)
            assertEquals(CloseBehavior.EXIT, settings.closeBehavior)
            assertEquals(false, settings.miniWindow)
        }

    @Test
    fun acceptedChordIsStoredRejectedOneIsNot() =
        runTest {
            val chord = KeyChord(ctrl = true, alt = true, key = "Y")
            val current = repository.observe().first().shortcuts
            assertIs<ShortcutChange.Applied>(repository.setShortcut(current, ShortcutAction.TODAY, chord))
            assertEquals(
                chord,
                repository
                    .observe()
                    .first()
                    .shortcuts
                    .chordFor(ShortcutAction.TODAY),
            )

            val updated = repository.observe().first().shortcuts
            assertIs<ShortcutChange.Duplicate>(repository.setShortcut(updated, ShortcutAction.PLANNER, chord))
            assertEquals(
                ShortcutAction.PLANNER.default,
                repository
                    .observe()
                    .first()
                    .shortcuts
                    .chordFor(ShortcutAction.PLANNER),
            )
        }

    @Test
    fun resetRestoresDefaults() =
        runTest {
            val current = repository.observe().first().shortcuts
            repository.setShortcut(current, ShortcutAction.TODAY, KeyChord(alt = true, key = "Y"))
            repository.setStartup(StartupMode.FULL)
            repository.reset()
            assertEquals(WindowsSettings(), repository.observe().first())
        }
}
