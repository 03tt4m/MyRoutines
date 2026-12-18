package it.matteopinna.myroutines.sync.tasks

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** The answer to the creation of a task on Google is lost: the next pass links it instead of sending it again. */
class GoogleTasksInterruptedInsertTest : GoogleTasksFixture() {
    @Test
    fun aTaskAlreadyOnGoogleIsLinkedNotSentTwice() =
        runTest {
            ready()
            task("t1", title = "Chiamare il notaio")
            TaskInsertMarker(memory).start(
                TaskInsertMarker.Entry("t1", "inbox", TaskSnapshot(title = "Chiamare il notaio")),
            )
            google.add("inbox", "Chiamare il notaio", id = "g-orphan")

            pass()

            assertEquals("g-orphan", assertNotNull(store.link("t1")).google_id)
            assertEquals(listOf("g-orphan"), google.live("inbox"))
            assertNull(TaskInsertMarker(memory).pending())
        }
}
