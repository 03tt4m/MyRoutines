package it.matteopinna.myroutines.sync.engine

import it.matteopinna.myroutines.database.sync.SyncRow
import kotlinx.serialization.json.JsonObject

/**
 * The one document left after the cloud data is deleted: a device that had already synced sees it and stops
 * instead of uploading everything again. Older versions skip it as an unknown table.
 */
internal object CloudResetMarker {
    const val TABLE = "cloud_reset"

    fun at(time: Long): SyncRow =
        SyncRow(
            table = TABLE,
            id = "marker",
            updatedAt = time,
            version = 1,
            deleted = false,
            row = JsonObject(emptyMap()),
        )
}
