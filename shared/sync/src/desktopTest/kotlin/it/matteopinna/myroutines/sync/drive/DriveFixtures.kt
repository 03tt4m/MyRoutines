package it.matteopinna.myroutines.sync.drive

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.sync.config.DeviceDescription
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.Instant

internal const val BACKUP_JSON = """{"backup": "dati"}"""

internal object NoTokens : DriveTokens {
    override val available = true

    override suspend fun accessToken() = "token"

    override suspend fun invalidate(token: String) = Unit

    override suspend fun revoke() = Unit
}

/** Drive kept in memory: one folder, files with their content. */
internal class FakeDrive : GoogleDriveApi(HttpClient(MockEngine { error("no network in tests") }), NoTokens) {
    val files = mutableListOf<DriveFile>()
    val contents = mutableMapOf<String, String>()
    var foldersCreated = 0
    var folderGone = false

    /** Thrown by the next uploads, to simulate a failing call. */
    var uploadFailure: Throwable? = null

    /** When set, uploads wait for it, so a test can look at the app while one is running. */
    var uploadGate: CompletableDeferred<Unit>? = null
    private var counter = 0

    override suspend fun folder(name: String): String {
        foldersCreated++
        folderGone = false
        return "folder-$foldersCreated"
    }

    override suspend fun upload(folderId: String, name: String, device: String, content: String): DriveFile {
        uploadGate?.await()
        uploadFailure?.let { throw it }
        if (folderGone) throw DriveFileMissing()
        counter++
        val file = DriveFile("f$counter", name, Instant.fromEpochMilliseconds(counter + 100L), 1, device)
        files += file
        contents[file.id] = content
        return file
    }

    override suspend fun list(folderId: String): List<DriveFile> = files.sortedByDescending { it.createdAt }

    override suspend fun download(fileId: String): String = contents.getValue(fileId)

    override suspend fun delete(fileId: String) {
        files.removeAll { it.id == fileId }
    }
}

internal class MemorySettings : KeyValueStore {
    private val values = MutableStateFlow(emptyMap<String, String>())

    override fun observe(key: String): Flow<String?> = values.map { it[key] }

    override suspend fun put(key: String, value: String) {
        values.value += key to value
    }
}

internal class MutableClock(
    var millis: Long = 1_000_000_000L,
) : Clock {
    override fun now(): Instant = Instant.fromEpochMilliseconds(millis)
}

internal fun testDriveBackups(
    api: GoogleDriveApi,
    clock: Clock = MutableClock(),
): DriveBackups =
    DriveBackups(
        api = api,
        tokens = NoTokens,
        export = { Outcome.Success(BACKUP_JSON.encodeToByteArray()) },
        settings = MemorySettings(),
        deviceId = { "phone" },
        device = DeviceDescription("Pixel 9", "Android"),
        clock = clock,
        SystemZoneProvider,
    )
