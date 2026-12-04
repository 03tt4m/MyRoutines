package it.matteopinna.myroutines.sync.engine

import it.matteopinna.myroutines.database.sync.ConflictReason
import it.matteopinna.myroutines.database.sync.ConflictSide
import it.matteopinna.myroutines.database.sync.RemoteChange
import it.matteopinna.myroutines.database.sync.SyncRow
import it.matteopinna.myroutines.sync.remote.CloudDevice
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SyncEngineTest {
    private val cloud = FakeCloud()
    private val clock = TestClock()
    private val phone = SyncTestDevice("phone", cloud, clock)
    private val pc = SyncTestDevice("pc", cloud, clock)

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

    @Test
    fun aChildWithoutItsParentIsSetAside() {
        val orphan =
            SyncRow(
                table = "checklist_item",
                id = "c1",
                updatedAt = 5,
                version = 1,
                deleted = false,
                row =
                    buildJsonObject {
                        put("id", "c1")
                        put("task_id", "missing-task")
                        put("title", "Comprare il latte")
                        put("done", 0)
                        put("position", 0)
                        put("created_at", 5)
                        put("updated_at", 5)
                        put("version", 1)
                    },
            )

        val report = phone.rows.apply(listOf(RemoteChange(orphan, "other")))

        assertEquals(1, report.conflicts)
        assertNull(
            phone.database.checklistItemQueries
                .selectById("c1")
                .executeAsOneOrNull(),
        )
    }

    @Test
    fun deviceLocalAndUnknownTablesAreNotSynced() {
        val synced = phone.rows.syncedTables()
        assertTrue("task" in synced && "project" in synced && "timer_session" in synced)
        assertTrue("notification_entry" !in synced && "sync_outbox" !in synced && "task_state_change" !in synced)

        val unknown = SyncRow("not_a_table", "x", 1, 1, false, buildJsonObject { put("id", "x") })
        assertEquals(1, phone.rows.apply(listOf(RemoteChange(unknown, "other"))).skipped)
    }

    @Test
    fun onlySharedSettingsTravel() =
        runTest {
            phone.database.appSettingQueries.upsert("home.start_page", "PLANNER", clock.millis)
            phone.database.appSettingQueries.upsert("appearance.theme_mode", "DARK", clock.millis)

            phone.engine.run()
            pc.engine.run()

            assertEquals(
                "PLANNER",
                pc.database.appSettingQueries
                    .selectValue("home.start_page")
                    .executeAsOneOrNull(),
            )
            assertNull(
                pc.database.appSettingQueries
                    .selectValue("appearance.theme_mode")
                    .executeAsOneOrNull(),
            )
        }

    @Test
    fun theDeviceIsRegistered() =
        runTest {
            phone.engine.run()
            assertEquals(
                "phone",
                cloud.devices.values
                    .single()
                    .name,
            )
        }

    @Test
    fun removingADeviceDeletesOnlyItsDirectoryEntry() =
        runTest {
            phone.engine.run()
            pc.engine.run()
            val phoneId = phone.rows.deviceId()
            val pcId = pc.rows.deviceId()

            pc.engine.removeDevice(phoneId)

            assertEquals(setOf(pcId), cloud.devices.keys)
        }

    @Test
    fun anActiveDeviceCanReappearWhenItRegistersAgain() =
        runTest {
            pc.engine.run()
            val pcId = pc.rows.deviceId()
            phone.engine.removeDevice(pcId)
            assertTrue(pcId !in cloud.devices)

            clock.millis += 6 * 60 * 60 * 1000
            pc.engine.run()

            assertTrue(pcId in cloud.devices)
        }

    @Test
    fun devicesWithTheSameNameRemainSeparateEntries() =
        runTest {
            cloud.registerDevice("user-1", "token", CloudDevice("phone-a", "Pixel", "Android", 1))
            cloud.registerDevice("user-1", "token", CloudDevice("phone-b", "Pixel", "Android", 2))

            assertEquals(
                setOf("phone-a", "phone-b"),
                phone.engine
                    .devices()
                    .map { it.id }
                    .toSet(),
            )
        }

    @Test
    fun aRowDeletedForGoodDisappearsEverywhereAndNeverComesBack() =
        runTest {
            phone.createProject("p1", "Tesi")
            phone.engine.run()
            pc.engine.run()
            clock.millis += 1_000
            phone.deleteProject("p1")
            phone.engine.run()
            pc.engine.run()

            clock.millis += 1_000
            phone.trash.purge(phone.trash.observe().first())
            phone.engine.run()
            pc.engine.run()

            assertNull(phone.projectName("p1"))
            assertNull(pc.projectName("p1"))
            // A device that downloads everything from scratch does not bring it back from the cloud copy.
            val tablet = SyncTestDevice("tablet", cloud, clock)
            tablet.engine.run()
            assertNull(tablet.projectName("p1"))
            assertTrue(
                tablet.database.purgedRowQueries
                    .exists("project/p1")
                    .executeAsOne(),
            )
        }

    @Test
    fun aTaskRowFromAnOlderVersionKeepsTheLocalScheduleAndANewOneGetsTheDefaults() {
        phone.database.taskQueries.insert(
            "t1",
            null,
            "Tesi",
            "",
            "TODO",
            0,
            0,
            "2026-12-20",
            0,
            null,
            null,
            1,
            null,
            1,
            1,
            null,
            null,
            "TARGET",
            null,
            null,
        )
        phone.database.taskQueries.setSchedule("2026-12-10", "2026-12-12", 30, 60, 1, 4, "t1")

        phone.rows.apply(
            listOf(
                RemoteChange(oldTaskRow("t1", "Tesi rivista"), "other"),
                RemoteChange(oldTaskRow("t2", "Nuova"), "other"),
            ),
        )

        val kept =
            phone.database.taskQueries
                .selectById("t1")
                .executeAsOne()
        assertEquals("Tesi rivista", kept.title)
        assertEquals("2026-12-10", kept.start_date)
        assertEquals("2026-12-12", kept.preferred_date)
        assertEquals(30, kept.estimate_min_minutes)
        assertEquals(60, kept.estimate_max_minutes)
        assertEquals(1, kept.opportunistic)
        assertEquals(4, kept.difficulty)
        val added =
            phone.database.taskQueries
                .selectById("t2")
                .executeAsOne()
        assertNull(added.start_date)
        assertEquals(0, added.opportunistic)
        assertNull(added.difficulty)
    }

    /** A task as a version without the schedule columns uploads it. */
    private fun oldTaskRow(id: String, title: String) =
        SyncRow(
            table = "task",
            id = id,
            updatedAt = 50,
            version = 5,
            deleted = false,
            row =
                buildJsonObject {
                    put("id", id)
                    put("title", title)
                    put("notes", "")
                    put("state", "TODO")
                    put("priority", 0)
                    put("asap", 0)
                    put("hard_deadline", 0)
                    put("position", 1)
                    put("created_at", 1)
                    put("updated_at", 50)
                    put("version", 5)
                    put("tier", "TARGET")
                    put("dependency_tree", "")
                },
        )
}
