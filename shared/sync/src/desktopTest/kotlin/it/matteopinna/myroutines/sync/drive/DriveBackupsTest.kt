package it.matteopinna.myroutines.sync.drive

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.sync.config.DeviceDescription
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class DriveBackupsTest {
    private var now = 1_000_000_000L
    private val clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(this@DriveBackupsTest.now)
        }
    private val settings = MemorySettings()
    private val api = FakeDrive()
    private val drive =
        DriveBackups(
            api = api,
            tokens = NoTokens,
            export = { Outcome.Success("""{"backup": "dati"}""".encodeToByteArray()) },
            settings = settings,
            deviceId = { "phone" },
            device = DeviceDescription("Pixel 9", "Android"),
            clock = clock,
            SystemZoneProvider,
        )

    @Test
    fun anUploadGoesInTheAppFolderAndKeepsTheLatestCopiesOfThisDeviceOnly() =
        runTest {
            api.files += (1..3).map { DriveFile("pc-$it", "pc", Instant.fromEpochMilliseconds(it.toLong()), 1, "pc") }
            repeat(DriveBackups.KEEP + 2) {
                now += 1_000
                drive.upload()
            }

            assertEquals(1, api.foldersCreated)
            assertEquals(DriveBackups.KEEP, api.files.count { it.device == "phone" })
            assertEquals(3, api.files.count { it.device == "pc" })
            val newest = api.files.filter { it.device == "phone" }.maxBy { it.createdAt }
            assertEquals("""{"backup": "dati"}""", api.contents.getValue(newest.id))
            assertTrue(newest.name.startsWith("myroutines-Pixel9-"), newest.name)
        }

    @Test
    fun theDailyCopyRunsOnlyWhenConnectedEnabledAndDue() =
        runTest {
            assertFalse(drive.uploadIfDue())

            drive.markConnected()
            assertTrue(drive.uploadIfDue())
            now += 60 * 60 * 1000
            assertFalse(drive.uploadIfDue())

            now += 24 * 60 * 60 * 1000
            drive.setAutomatic(false)
            assertFalse(drive.uploadIfDue())
            drive.setAutomatic(true)
            assertTrue(drive.uploadIfDue())
        }

    @Test
    fun aFolderDeletedOnDriveIsMadeAgain() =
        runTest {
            drive.upload()
            api.folderGone = true

            drive.upload()

            assertEquals(2, api.foldersCreated)
        }

    @Test
    fun theApiSendsMetadataAndContentAndDownloadsTheExactText() =
        runTest {
            val backup = "{ \"a\" : 1.50, \"testo\": \"caff\\u00e8\" }"
            var uploaded = ""
            val json = headersOf(HttpHeaders.ContentType, "application/json")
            val http =
                HttpClient(
                    MockEngine { request ->
                        if (request.method == HttpMethod.Post) {
                            uploaded = request.body.toByteArray().decodeToString()
                            respond(
                                """{"id":"f1","name":"b.json","createdTime":"2026-12-01T10:00:00Z","size":"9"}""",
                                HttpStatusCode.OK,
                                json,
                            )
                        } else {
                            respond(backup, HttpStatusCode.OK, json)
                        }
                    },
                ) { expectSuccess = false }
            val real = GoogleDriveApi(http, NoTokens)

            val file = real.upload("folder-1", "b.json", "phone", backup)

            assertEquals("f1", file.id)
            assertTrue("\"parents\":[\"folder-1\"]" in uploaded, uploaded)
            assertTrue("\"appProperties\":{\"device\":\"phone\"}" in uploaded, uploaded)
            assertTrue(backup in uploaded, uploaded)
            assertEquals(backup, real.download("f1"))
        }

    private object NoTokens : DriveTokens {
        override val available = true

        override suspend fun accessToken() = "token"

        override suspend fun invalidate(token: String) = Unit

        override suspend fun revoke() = Unit
    }

    private class FakeDrive : GoogleDriveApi(HttpClient(MockEngine { error("no network in tests") }), NoTokens) {
        val files = mutableListOf<DriveFile>()
        val contents = mutableMapOf<String, String>()
        var foldersCreated = 0
        var folderGone = false
        private var counter = 0

        override suspend fun folder(name: String): String {
            foldersCreated++
            folderGone = false
            return "folder-$foldersCreated"
        }

        override suspend fun upload(folderId: String, name: String, device: String, content: String): DriveFile {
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

    private class MemorySettings : KeyValueStore {
        private val values = MutableStateFlow(emptyMap<String, String>())

        override fun observe(key: String): Flow<String?> = values.map { it[key] }

        override suspend fun put(key: String, value: String) {
            values.value += key to value
        }
    }
}
