package it.matteopinna.myroutines.sync.remote

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * A low-bandwidth invalidation channel. Firestore remains the source of truth; events only ask peers to pull
 * its durable change log.
 */
interface RealtimeSyncSignal {
    val enabled: Boolean

    /** Emits the device id that published a change, or null if the payload could not be decoded. */
    fun observe(uid: String): Flow<String?>

    /** Publishes after this device has committed local changes to Firestore. */
    suspend fun publish(uid: String, deviceId: String)

    /** Shuts the sign-in [session] out of the signals too (ADR 0042). */
    suspend fun revoke(uid: String, session: Long) {}
}

object DisabledRealtimeSyncSignal : RealtimeSyncSignal {
    override val enabled: Boolean = false

    override fun observe(uid: String): Flow<String?> = emptyFlow()

    override suspend fun publish(uid: String, deviceId: String) = Unit
}
