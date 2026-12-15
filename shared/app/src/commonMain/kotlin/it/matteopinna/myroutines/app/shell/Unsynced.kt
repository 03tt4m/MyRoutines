package it.matteopinna.myroutines.app.shell

/** Why the data on this device may be ahead of the cloud, and how many changes wait to be sent. */
internal sealed interface Unsynced {
    data class Offline(
        val pending: Long,
    ) : Unsynced

    /** The cloud cannot be reached for another reason (server, free quota) and changes are waiting. */
    data class Waiting(
        val pending: Long,
    ) : Unsynced
}
