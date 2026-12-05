package it.matteopinna.myroutines.sync.engine

import it.matteopinna.myroutines.database.sync.ConflictReason
import it.matteopinna.myroutines.database.sync.ConflictSide
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SyncEngineTest : SyncEngineFixture() {
    @Test
    fun aChangeOnOneDeviceReachesTheOther() =
        runTest {
            phone.createProject("p1", "Tesi")
            phone.engine.run()
            pc.engine.run()

            assertEquals("Tesi", pc.projectName("p1"))
            assertEquals(0, phone.pending())
        }

    @Test
    fun theFirstSyncUploadsDataCreatedBeforeSignIn() =
        runTest {
            phone.createProject("p1", "Palestra", record = false)

            val report = phone.engine.run()

            assertEquals(1, report.uploaded)
            assertEquals(
                "Palestra",
                cloud
                    .row("project", "p1")
                    ?.row
                    ?.get("name")
                    ?.let { (it as JsonPrimitive).content },
            )
        }

    @Test
    fun aRestoreUploadsEverythingAgain() =
        runTest {
            phone.createProject("p1", "Palestra")
            phone.engine.run()
            val before = cloud.writes
            phone.database.appSettingQueries.upsert("sync.full_resync_required", "true", 0)

            phone.engine.run()

            // The cloud already holds the same version, so nothing is written twice.
            assertEquals(before, cloud.writes)
            assertTrue(!phone.rows.fullResyncRequested())
        }

    @Test
    fun theMostRecentEditWinsAndTheOtherIsKeptAside() =
        runTest {
            phone.createProject("p1", "Tesi")
            phone.engine.run()
            pc.engine.run()

            clock.millis += 1_000
            phone.renameProject("p1", "Tesi magistrale")
            clock.millis += 1_000
            pc.renameProject("p1", "Tesi triennale")

            phone.engine.run()
            pc.engine.run()
            phone.engine.run()

            assertEquals("Tesi triennale", phone.projectName("p1"))
            assertEquals("Tesi triennale", pc.projectName("p1"))
            val kept =
                pc.rows
                    .observeConflicts()
                    .first()
                    .single()
            assertEquals(ConflictSide.REMOTE, kept.loser)
            assertEquals(ConflictReason.CONCURRENT_EDIT, kept.reason)
            assertEquals("Tesi magistrale", kept.title)
        }

    @Test
    fun aLocalEditThatLosesCanBeRestored() =
        runTest {
            phone.createProject("p1", "Tesi")
            phone.engine.run()
            pc.engine.run()

            clock.millis += 1_000
            phone.renameProject("p1", "Vecchio nome")
            clock.millis += 1_000
            pc.renameProject("p1", "Nome nuovo")
            pc.engine.run()
            phone.engine.run()

            val lost =
                phone.rows
                    .observeConflicts()
                    .first()
                    .single()
            assertEquals(ConflictSide.LOCAL, lost.loser)
            assertEquals("Nome nuovo", phone.projectName("p1"))

            clock.millis += 1_000
            phone.rows.restore(lost.id)
            phone.engine.run()
            pc.engine.run()

            assertEquals("Vecchio nome", pc.projectName("p1"))
            assertTrue(
                phone.rows
                    .observeConflicts()
                    .first()
                    .isEmpty(),
            )
        }

    @Test
    fun anOlderCopyWrittenLateToTheCloudIsRepaired() =
        runTest {
            phone.createProject("p1", "A")
            phone.engine.run()
            pc.engine.run()
            val stale = cloud.row("project", "p1")!!
            clock.millis += 1_000
            pc.renameProject("p1", "B")
            pc.engine.run()
            // A slow device overwrites the cloud with the old copy after the pc uploaded the new one.
            cloud.push("user-1", "token", "slow-device", 0, listOf(stale))

            phone.engine.run()
            pc.engine.run()
            phone.engine.run()

            assertEquals("B", phone.projectName("p1"))
            assertEquals("B", (cloud.row("project", "p1")!!.row["name"] as JsonPrimitive).content)
        }

    @Test
    fun deletionsTravelAsTombstones() =
        runTest {
            phone.createProject("p1", "Da cancellare")
            phone.engine.run()
            pc.engine.run()
            clock.millis += 1_000
            phone.deleteProject("p1")
            phone.engine.run()
            pc.engine.run()

            assertTrue(
                pc.database.projectQueries
                    .selectById("p1")
                    .executeAsOne()
                    .deleted_at != null,
            )
        }
}
