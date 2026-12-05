package it.matteopinna.myroutines.sync.drive

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class DriveBackupsTest {
    private val clock = MutableClock()
    private val api = FakeDrive()
    private val drive = testDriveBackups(api, clock)

    @Test
    fun anUploadGoesInTheAppFolderAndKeepsTheLatestCopiesOfThisDeviceOnly() =
        runTest {
            api.files += (1..3).map { DriveFile("pc-$it", "pc", Instant.fromEpochMilliseconds(it.toLong()), 1, "pc") }
            repeat(DriveBackups.KEEP + 2) {
                clock.millis += 1_000
                drive.upload()
            }

            assertEquals(1, api.foldersCreated)
            assertEquals(DriveBackups.KEEP, api.files.count { it.device == "phone" })
            assertEquals(3, api.files.count { it.device == "pc" })
            val newest = api.files.filter { it.device == "phone" }.maxBy { it.createdAt }
            assertEquals(BACKUP_JSON, api.contents.getValue(newest.id))
            assertTrue(newest.name.startsWith("myroutines-Pixel9-"), newest.name)
        }

    @Test
    fun theDailyCopyRunsOnlyWhenConnectedEnabledAndDue() =
        runTest {
            assertFalse(drive.uploadIfDue())

            drive.markConnected()
            assertTrue(drive.uploadIfDue())
            clock.millis += 60 * 60 * 1000
            assertFalse(drive.uploadIfDue())

            clock.millis += 24 * 60 * 60 * 1000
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
}
