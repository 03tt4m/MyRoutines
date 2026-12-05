package it.matteopinna.myroutines.sync.engine

import it.matteopinna.myroutines.database.sync.RemoteChange
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Devices on different versions of the app sharing the same rows (ADR 0021). */
class SyncAcrossVersionsTest : SyncVersionsFixture() {
    @Test
    fun afterAnUpgradeTheCompleteCloudCopyWinsTheSameRevision() =
        runTest {
            pcCreatesATaskWithADifficulty()
            phoneReceivedItOnTheOldVersion()

            phone.engine.run()
            pc.engine.run()

            assertEquals(4, difficulty(phone))
            assertEquals(4, difficulty(pc))
            assertEquals(JsonPrimitive(4), cloudValue("difficulty"))
        }

    @Test
    fun aColumnUnknownHereIsSentBackWithTheRow() =
        runTest {
            pcCreatesATaskWithADifficulty()
            phone.engine.run()
            newerDeviceWrites("future_field" to JsonPrimitive("domani"), version = 9)
            phone.engine.run()

            complete(phone, at = 9_000_000)
            phone.engine.run()

            assertEquals(JsonPrimitive("domani"), cloudValue("future_field"))
            assertEquals(JsonPrimitive("COMPLETED"), cloudValue("state"))
        }

    @Test
    fun theLastValueSeenInTheCloudIsKeptEvenWhenTheLocalRowWins() =
        runTest {
            pcCreatesATaskWithADifficulty()
            phone.engine.run()
            complete(phone, at = 9_000_000)
            newerDeviceWrites("future_field" to JsonPrimitive("dopo"), version = 9)

            phone.engine.run()

            assertEquals(JsonPrimitive("dopo"), cloudValue("future_field"))
            assertEquals(JsonPrimitive("COMPLETED"), cloudValue("state"))
        }

    @Test
    fun aColumnKeptAsideEntersTheRowOnceTheAppKnowsIt() =
        runTest {
            pcCreatesATaskWithADifficulty()
            phoneReceivedItOnTheOldVersion()
            // What the old version had remembered; the user changes the task before the first sync.
            phone.database.syncExtraQueries.save("task", "t1", """{"difficulty":4,"future_field":1}""")
            complete(phone, at = 9_000_000)

            phone.engine.run()
            pc.engine.run()

            assertEquals(4, difficulty(phone))
            assertEquals(4, difficulty(pc))
            assertEquals("""{"future_field":1}""", extra(phone))
        }

    @Test
    fun aValueTheUserAlreadySetIsNotReplaced() =
        runTest {
            pcCreatesATaskWithADifficulty()
            phone.engine.run()
            phone.database.syncExtraQueries.save("task", "t1", """{"difficulty":2}""")

            phone.rows.extraColumns.adopt()
            phone.rows.extraColumns.adopt()

            assertEquals(4, difficulty(phone))
            assertNull(extra(phone))
        }

    @Test
    fun anOrdinaryPassStillBreaksATieByDevice() =
        runTest {
            pcCreatesATaskWithADifficulty()
            val row = cloud.row("task", "t1")!!
            val renamed = row.copy(row = JsonObject(row.row + ("title" to JsonPrimitive("Altro"))))

            pc.rows.apply(listOf(RemoteChange(renamed, "a-lower-id")))

            assertEquals("Tesi", title(pc))
        }

    @Test
    fun aRowDeletedForGoodForgetsItsColumns() =
        runTest {
            phone.createProject("p1", "Tesi")
            clock.millis += 1_000
            phone.deleteProject("p1")
            phone.database.syncExtraQueries.save("project", "p1", """{"future_field":1}""")

            phone.trash.purge(phone.trash.observe().first())

            assertNull(extra(phone, "project", "p1"))
        }
}
