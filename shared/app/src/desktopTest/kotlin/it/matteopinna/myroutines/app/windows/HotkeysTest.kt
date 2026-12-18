package it.matteopinna.myroutines.app.windows

import app.cash.turbine.test
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private class FakeBackend(
    override val isSupported: Boolean = true,
    private val taken: Set<KeyChord> = emptySet(),
) : HotkeyBackend {
    override var onPressed: (Int) -> Unit = {}
    val registered = mutableMapOf<Int, KeyChord>()

    override fun register(id: Int, chord: KeyChord): Boolean {
        if (chord in taken) return false
        registered[id] = chord
        return true
    }

    override fun unregister(id: Int) {
        registered.remove(id)
    }
}

class HotkeysTest {
    private fun TestScope.manager(backend: HotkeyBackend) =
        HotkeyManager(backend, backgroundScope)

    @Test
    fun registersEveryDefaultAndReportsActive() =
        runTest(UnconfinedTestDispatcher()) {
            val backend = FakeBackend()
            val manager = manager(backend)
            manager.start(MutableStateFlow(ShortcutBindings()))
            assertEquals(ShortcutAction.entries.size, backend.registered.size)
            assertEquals(
                setOf(ShortcutState.ACTIVE),
                manager.states.value.values
                    .toSet(),
            )
        }

    @Test
    fun aChordOwnedByAnotherProgramIsReportedTaken() =
        runTest(UnconfinedTestDispatcher()) {
            val backend = FakeBackend(taken = setOf(ShortcutAction.TIMER.default))
            val manager = manager(backend)
            manager.start(MutableStateFlow(ShortcutBindings()))
            assertEquals(ShortcutState.TAKEN, manager.states.value[ShortcutAction.TIMER])
            assertEquals(ShortcutState.ACTIVE, manager.states.value[ShortcutAction.CAPTURE])
            assertNull(backend.registered[ShortcutAction.TIMER.ordinal])
        }

    @Test
    fun changedBindingsAreReregistered() =
        runTest(UnconfinedTestDispatcher()) {
            val backend = FakeBackend()
            val bindings = MutableStateFlow(ShortcutBindings())
            manager(backend).start(bindings)
            val custom = KeyChord(ctrl = true, alt = true, key = "Y")
            bindings.value =
                (ShortcutBindings().assign(ShortcutAction.TODAY, custom) as ShortcutChange.Applied).bindings
            assertEquals(custom, backend.registered[ShortcutAction.TODAY.ordinal])
            assertEquals(ShortcutAction.entries.size, backend.registered.size)
        }

    @Test
    fun pressesBecomeTriggers() =
        runTest(UnconfinedTestDispatcher()) {
            val backend = FakeBackend()
            val manager = manager(backend)
            manager.start(MutableStateFlow(ShortcutBindings()))
            manager.triggers.test {
                backend.onPressed(ShortcutAction.PLANNER.ordinal)
                assertEquals(ShortcutAction.PLANNER, awaitItem())
                backend.onPressed(999)
                expectNoEvents()
            }
        }

    @Test
    fun unsupportedBackendMarksEverythingUnavailable() =
        runTest(UnconfinedTestDispatcher()) {
            val manager = manager(UnsupportedHotkeyBackend)
            manager.start(MutableStateFlow(ShortcutBindings()))
            assertEquals(
                setOf(ShortcutState.UNAVAILABLE),
                manager.states.value.values
                    .toSet(),
            )
        }

    @Test
    fun pausingReleasesEveryShortcutAndResumingRegistersThemAgain() =
        runTest(UnconfinedTestDispatcher()) {
            val backend = FakeBackend()
            val manager = manager(backend)
            val bindings = MutableStateFlow(ShortcutBindings())
            manager.start(bindings)

            manager.setPaused(true)
            assertEquals(0, backend.registered.size)

            // A change made while recording is kept for later, not registered under the recorder.
            val custom = KeyChord(ctrl = true, alt = true, key = "Y")
            bindings.value =
                (ShortcutBindings().assign(ShortcutAction.TODAY, custom) as ShortcutChange.Applied).bindings
            assertEquals(0, backend.registered.size)

            manager.setPaused(false)
            assertEquals(ShortcutAction.entries.size, backend.registered.size)
            assertEquals(custom, backend.registered[ShortcutAction.TODAY.ordinal])
        }
}
