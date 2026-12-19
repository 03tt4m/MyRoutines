package it.matteopinna.myroutines.sync.engine

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SyncFieldMergeTest : SyncEngineFixture() {
    @Test
    fun editsToDifferentColumnsBothSurvive() =
        runTest {
            phone.createProject("p1", "Esame")
            phone.engine.run()
            pc.engine.run()

            clock.millis += 1_000
            phone.renameProject("p1", "Esame di analisi")
            clock.millis += 1_000
            pc.deleteProject("p1")
            pc.engine.run()
            val report = phone.engine.run()
            pc.engine.run()

            assertEquals(0, report.conflicts)
            listOf(phone, pc).forEach { device ->
                val row =
                    device.database.projectQueries
                        .selectById("p1")
                        .executeAsOne()
                assertEquals("Esame di analisi", row.name)
                assertTrue(row.deleted_at != null)
                assertEquals(0, device.pending())
            }
        }

    @Test
    fun theSameColumnStillGoesToTheLastWriter() =
        runTest {
            phone.createProject("p1", "Esame")
            phone.engine.run()
            pc.engine.run()

            clock.millis += 1_000
            phone.renameProject("p1", "Dal telefono")
            clock.millis += 1_000
            pc.renameProject("p1", "Dal PC")
            pc.engine.run()
            val report = phone.engine.run()

            assertEquals(1, report.conflicts)
            assertEquals("Dal PC", phone.projectName("p1"))
        }

    @Test
    fun anOlderEditUploadedDuringAnotherDevicesPassIsKeptAside() =
        runTest {
            phone.createProject("p1", "Tesi")
            phone.engine.run()
            pc.engine.run()
            val synced = cloud.row("project", "p1")!!

            // The phone renamed at 10:00 and downloaded nothing new; meanwhile the pc deleted at 10:01 and uploaded.
            clock.millis += 1_000
            val renamed =
                synced.row + ("name" to JsonPrimitive("Tesi di laurea")) +
                    ("updated_at" to JsonPrimitive(clock.millis))
            clock.millis += 1_000
            pc.deleteProject("p1")
            pc.engine.run()
            // Then the phone's upload overwrites the cloud copy without looking.
            cloud.push(
                "user-1",
                "token",
                "phone",
                0,
                listOf(synced.copy(updatedAt = clock.millis - 1_000, row = JsonObject(renamed))),
            )

            val report = pc.engine.run()

            assertEquals(1, report.conflicts)
            assertTrue(
                pc.database.projectQueries
                    .selectById("p1")
                    .executeAsOne()
                    .deleted_at != null,
            )
        }
}
