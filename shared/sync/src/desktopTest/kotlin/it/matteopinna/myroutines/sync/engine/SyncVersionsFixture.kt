package it.matteopinna.myroutines.sync.engine

import it.matteopinna.myroutines.database.sync.RemoteChange
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Task `t1`, created on the PC with a difficulty: a column older versions did not have. */
abstract class SyncVersionsFixture : SyncEngineFixture() {
    internal suspend fun pcCreatesATaskWithADifficulty() {
        pc.database.taskQueries.insert(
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
            50,
            50,
            null,
            null,
            "TARGET",
            null,
            null,
        )
        pc.database.taskQueries.setSchedule(null, null, null, null, 0, 4, null, null, null, "t1")
        pc.rows.enqueueAll(emptyMap())
        pc.engine.run()
    }

    /** The phone took the row while its version had no difficulty, and has since been updated. */
    internal fun phoneReceivedItOnTheOldVersion() {
        val row = cloud.row("task", "t1")!!
        phone.rows.apply(listOf(RemoteChange(row.copy(row = JsonObject(row.row - "difficulty")), "pc-1")))
        phone.database.syncStateQueries.start("user-1", phone.rows.schemaVersion - 1, 0)
    }

    /** A later revision of the task, uploaded by another device. */
    internal suspend fun newerDeviceWrites(column: Pair<String, JsonElement>, version: Long) {
        val row = cloud.row("task", "t1")!!
        val updatedAt = row.updatedAt!! + 1_000
        val revision = mapOf("version" to JsonPrimitive(version), "updated_at" to JsonPrimitive(updatedAt))
        val newer = row.copy(version = version, updatedAt = updatedAt, row = JsonObject(row.row + revision + column))
        cloud.push("user-1", "token", "newer", phone.rows.schemaVersion + 1, listOf(newer))
    }

    internal fun complete(device: SyncTestDevice, at: Long) {
        device.database.taskQueries.updateState("COMPLETED", at, at, "t1")
        device.rows.enqueueAll(emptyMap())
    }

    internal fun difficulty(device: SyncTestDevice): Long? = task(device).difficulty

    internal fun title(device: SyncTestDevice): String = task(device).title

    internal fun cloudValue(column: String): JsonElement? = cloud.row("task", "t1")!!.row[column]

    internal fun extra(device: SyncTestDevice, table: String = "task", id: String = "t1"): String? =
        device.database.syncExtraQueries
            .select(table, id)
            .executeAsOneOrNull()

    private fun task(device: SyncTestDevice) =
        device.database.taskQueries
            .selectById("t1")
            .executeAsOne()
}
