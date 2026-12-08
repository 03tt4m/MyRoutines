package it.matteopinna.myroutines.designsystem.component

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class EditTrackerTest {
    @Test
    fun aFormIsDirtyOnlyWhileItDiffersFromWhatWasLoaded() =
        runTest(UnconfinedTestDispatcher()) {
            val form = MutableStateFlow<String?>(null)
            val tracker = EditTracker(form, backgroundScope)

            form.value = "Relazione"
            assertFalse(tracker.dirty.value)
            tracker.mark("Relazione")
            assertFalse(tracker.dirty.value)
            form.value = "Relazione finale"
            assertTrue(tracker.dirty.value)
            form.value = "Relazione"
            assertFalse(tracker.dirty.value)
        }
}
