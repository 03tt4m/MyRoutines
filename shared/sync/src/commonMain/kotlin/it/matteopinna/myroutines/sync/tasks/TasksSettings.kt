package it.matteopinna.myroutines.sync.tasks

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.sync.config.DeviceDescription
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Which device talks to Google Tasks and how imports are handled (ADR 0016). */
class TasksSettings(
    private val settings: KeyValueStore,
    private val outbox: SyncOutbox,
    private val device: DeviceDescription,
) {
    /** Off until the user asks for it: tasks written on Google enter at once. */
    val confirmImports: Flow<Boolean> = settings.observe(CONFIRM).map { it == ON }

    /** Name of the device that talks to Google; null when none, "" when it is this one. */
    val otherDevice: Flow<String?> = settings.observe(DEVICE).map { id -> id.takeUnless { it.isNullOrBlank() } }

    val deviceChanges: Flow<String?> get() = settings.observe(DEVICE)

    fun isThisDevice(id: String?): Boolean = id == outbox.deviceId()

    suspend fun deviceName(): String = settings.observe(DEVICE_NAME).first().orEmpty()

    suspend fun isActive(): Boolean = isThisDevice(settings.observe(DEVICE).first())

    suspend fun claim() {
        settings.put(DEVICE_NAME, device.name)
        settings.put(DEVICE, outbox.deviceId())
    }

    /** Takes the role only when nobody has it. */
    suspend fun claimIfFree() {
        if (settings.observe(DEVICE).first().isNullOrBlank()) claim()
    }

    suspend fun release() {
        if (!isActive()) return
        settings.put(DEVICE, "")
        settings.put(DEVICE_NAME, "")
    }

    suspend fun confirms(): Boolean = confirmImports.first()

    suspend fun setConfirmImports(confirm: Boolean) = settings.put(CONFIRM, if (confirm) ON else OFF)

    companion object {
        private const val DEVICE = "google_tasks.device"
        private const val DEVICE_NAME = "google_tasks.device_name"
        private const val CONFIRM = "google_tasks.confirm_import"
        private const val ON = "1"
        private const val OFF = "0"

        /** Shared across the user's devices. */
        val sharedKeys = listOf(DEVICE, DEVICE_NAME, CONFIRM)
    }
}
