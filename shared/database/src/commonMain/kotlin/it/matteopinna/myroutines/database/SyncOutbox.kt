package it.matteopinna.myroutines.database

import kotlin.time.Clock

enum class SyncOperation { UPSERT, DELETE }

/**
 * Records a change for cloud sync. Call it inside the same `database.transaction {}` as the change,
 * so the queue and the data can never disagree after a crash.
 */
class SyncOutbox internal constructor(
    private val database: MyRoutinesDatabase,
    private val deviceIdentity: DeviceIdentity,
    private val clock: Clock,
) {
    private val deviceId: String by lazy { deviceIdentity.deviceId() }

    fun record(
        entityType: String,
        entityId: String,
        entityVersion: Long,
        operation: SyncOperation,
        payload: String,
        payloadVersion: Long = 1,
        priority: Long = 0,
    ) {
        database.syncOutboxQueries.enqueue(
            idempotency_key = "$entityType:$entityId:$entityVersion",
            entity_type = entityType,
            entity_id = entityId,
            operation = operation.name,
            payload = payload,
            payload_version = payloadVersion,
            device_id = deviceId,
            priority = priority,
            created_at = clock.now().toEpochMilliseconds(),
        )
    }

    fun deviceId(): String = deviceId
}
