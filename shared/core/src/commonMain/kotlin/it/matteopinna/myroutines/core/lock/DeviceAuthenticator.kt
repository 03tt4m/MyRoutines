package it.matteopinna.myroutines.core.lock

enum class AuthResult {
    SUCCESS,
    CANCELLED,

    /** The device has no protection of its own: no screen lock, or Windows Hello not set up. */
    UNAVAILABLE,
    ERROR,
}

/** Asks the system to recognise the person: biometrics or screen lock on Android, Windows Hello on a PC. */
fun interface DeviceAuthenticator {
    suspend fun authenticate(reason: String): AuthResult
}

/** Whether a notification posted now must not say what it is about (ADR 0030). */
fun interface LockScreenPrivacy {
    suspend fun hideContent(): Boolean
}
