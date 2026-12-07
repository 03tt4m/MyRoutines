package it.matteopinna.myroutines.sync.engine

import kotlinx.coroutines.test.runTest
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
}
