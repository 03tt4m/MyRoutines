package it.matteopinna.myroutines.sync.drive

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.sync.config.DeviceDescription
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

data class DriveBackupState(
    val connected: Boolean,
    val automatic: Boolean,
    val lastUpload: Instant?,
)

/** The full backup could not be produced, so nothing was uploaded. */
class BackupExportFailed : Exception("Backup export failed")

/**
 * Copies of the full backup on the user's Google Drive (ADR 0015): one file per upload in the "MyRoutines"
 * folder, the latest [KEEP] per device kept. Connection and choices are per device; Drive works without the
 * sync account. The files are the same JSON as "Salva un backup su file", restored through the same checks.
 */
class DriveBackups internal constructor(
    private val api: GoogleDriveApi,
    private val tokens: DriveTokens,
    private val export: suspend () -> Outcome<ByteArray>,
    private val settings: KeyValueStore,
    private val deviceId: () -> String,
    private val device: DeviceDescription,
    private val clock: Clock,
    private val zones: ZoneProvider,
) {
    /** False when this build has no Google client for the platform. */
    val available: Boolean get() = tokens.available

    fun observe(): Flow<DriveBackupState> =
        combine(settings.observe(CONNECTED), settings.observe(AUTOMATIC), settings.observe(LAST)) { on, auto, last ->
            DriveBackupState(
                connected = on == TRUE,
                automatic = auto != FALSE,
                lastUpload = last?.toLongOrNull()?.let(Instant::fromEpochMilliseconds),
            )
        }

    /** Called after the user granted access on the consent screen. */
    suspend fun markConnected() = settings.put(CONNECTED, TRUE)

    /** Forgets Drive on this device; the files already on Drive stay there. */
    suspend fun disconnect() {
        try {
            tokens.revoke()
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            // Offline or already revoked: the local grant is gone either way.
        }
        settings.put(CONNECTED, FALSE)
        settings.put(FOLDER, "")
        // Another account may be connected next: its Inbox folder is not this one.
        settings.put(DriveFileStore.FOLDER_KEY, "")
    }

    suspend fun setAutomatic(enabled: Boolean) = settings.put(AUTOMATIC, if (enabled) TRUE else FALSE)

    /** Uploads a fresh full backup now, then drops this device's oldest copies beyond [KEEP]. */
    suspend fun upload(): DriveFile {
        val bytes = (export() as? Outcome.Success)?.value ?: throw BackupExportFailed()
        val content = bytes.decodeToString()
        val name = fileName()
        val file =
            try {
                api.upload(folder(), name, deviceId(), content)
            } catch (_: DriveFileMissing) {
                // The folder was deleted on Drive: make a new one.
                settings.put(FOLDER, "")
                api.upload(folder(), name, deviceId(), content)
            }
        settings.put(LAST, clock.now().toEpochMilliseconds().toString())
        prune()
        return file
    }

    /**
     * The daily copy, at app start: only when connected, automatic copies are on and the last upload from
     * this device is older than about a day. Failures stay silent: the next start tries again.
     */
    suspend fun uploadIfDue(): Boolean {
        if (!available) return false
        val state = observe().first()
        if (!state.connected || !state.automatic) return false
        val last = state.lastUpload?.toEpochMilliseconds() ?: 0
        if (clock.now().toEpochMilliseconds() - last < DUE_AFTER_MS) return false
        return try {
            upload()
            true
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            false
        }
    }

    /** Every backup in the folder, from all devices, newest first. */
    suspend fun list(): List<DriveFile> = api.list(folder())

    /** The backup's bytes, to inspect and restore like a file. */
    suspend fun download(file: DriveFile): ByteArray = api.download(file.id).encodeToByteArray()

    fun isThisDevice(file: DriveFile): Boolean = file.device == deviceId()

    private suspend fun folder(): String {
        settings
            .observe(FOLDER)
            .first()
            ?.takeIf { it.isNotBlank() }
            ?.let { return it }
        return api.folder(FOLDER_NAME).also { settings.put(FOLDER, it) }
    }

    private suspend fun prune() {
        try {
            api
                .list(folder())
                .filter { it.device == deviceId() }
                .drop(KEEP)
                .forEach { api.delete(it.id) }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            // Old copies stay until the next upload: not worth failing a backup that succeeded.
        }
    }

    private fun fileName(): String {
        val time = clock.now().toLocalDateTime(zones.current())
        val stamp =
            "${time.year}-${pad(time.month.ordinal + 1)}-${pad(time.day)}_${pad(time.hour)}-${pad(time.minute)}"
        val deviceName = device.name.filter { it.isLetterOrDigit() || it == '-' }.ifBlank { "dispositivo" }
        return "myroutines-$deviceName-$stamp.json"
    }

    private fun pad(value: Int): String = value.toString().padStart(2, '0')

    companion object {
        /** Copies kept on Drive for each device. */
        const val KEEP = 10
        const val FOLDER_NAME = "MyRoutines"
        private const val DUE_AFTER_MS = 20L * 60 * 60 * 1000
        private const val CONNECTED = "drive.backup.connected"
        private const val AUTOMATIC = "drive.backup.automatic"
        private const val LAST = "drive.backup.last_upload"
        private const val FOLDER = "drive.backup.folder"
        private const val TRUE = "true"
        private const val FALSE = "false"
    }
}
