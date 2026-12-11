package it.matteopinna.myroutines.sync.engine

import it.matteopinna.myroutines.database.sync.RemoteChange
import it.matteopinna.myroutines.database.sync.SyncRow
import it.matteopinna.myroutines.sync.remote.CloudDevice
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SyncEngineDevicesTest : SyncEngineFixture() {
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
    fun aSettingSharedByAnUpdateReachesTheOtherDevice() =
        runTest {
            phone.engine.run()
            pc.engine.run()
            // Written while the old version kept it to itself: nothing in the queue.
            phone.database.appSettingQueries.upsert("home.start_page", "PLANNER", clock.millis)
            phone.database.appSettingQueries.upsert("sync.shared_settings_set", "1", clock.millis)

            phone.engine.run()
            pc.engine.run()

            assertEquals(
                "PLANNER",
                pc.database.appSettingQueries
                    .selectValue("home.start_page")
                    .executeAsOneOrNull(),
            )
            assertEquals(0, phone.rows.pendingCount())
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
}
