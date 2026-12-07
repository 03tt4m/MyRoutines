package it.matteopinna.myroutines.sync.drive

import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InboxUploadsTest {
    private class FakeFiles : PendingFiles {
        val uploads = mutableMapOf<String, PendingUpload>()
        val contents = mutableMapOf<String, ByteArray>()

        fun add(id: String) {
            uploads[id] = PendingUpload(id, "$id.jpg", "image/jpeg", "inbox-$id", "in attesa")
            contents[id] = byteArrayOf(1, 2, 3)
        }

        override fun all() = uploads.values.toList()

        override fun content(id: String) = contents[id]

        override fun update(upload: PendingUpload) {
            uploads[upload.id] = upload
        }

        override fun remove(id: String) {
            uploads.remove(id)
            contents.remove(id)
        }
    }

    private class FakeDriveUploads : DriveUploads {
        var isConnected = true
        var failing = false
        val sent = mutableListOf<String>()

        override suspend fun connected() = isConnected

        override suspend fun upload(name: String, mimeType: String, content: ByteArray): String {
            if (failing) throw IOException("offline")
            sent += name
            return "https://drive/$name"
        }
    }

    private val files = FakeFiles()
    private val drive = FakeDriveUploads()
    private val delivered = mutableListOf<Pair<String, String>>()
    private var inboxWorks = true
    private val uploads =
        InboxUploads(drive, files) { inboxId, _, text ->
            if (inboxWorks) delivered += inboxId to text
            inboxWorks
        }

    @Test
    fun eachFileIsUploadedItsLinkWrittenAndTheCopyRemoved() =
        runTest {
            files.add("a")
            files.add("b")
            assertTrue(uploads.uploadPending())

            assertEquals(listOf("a.jpg", "b.jpg"), drive.sent)
            assertEquals("inbox-a" to "a.jpg\nhttps://drive/a.jpg", delivered.first())
            assertTrue(files.uploads.isEmpty() && files.contents.isEmpty())
        }

    @Test
    fun withoutDriveNothingHappensAndNothingIsRetried() =
        runTest {
            files.add("a")
            drive.isConnected = false
            assertTrue(uploads.uploadPending())
            assertTrue(drive.sent.isEmpty())
            assertEquals(1, files.uploads.size)
        }

    @Test
    fun aFailedUploadStaysForLater() =
        runTest {
            files.add("a")
            drive.failing = true
            assertFalse(uploads.uploadPending())
            assertEquals(1, files.uploads.size)

            drive.failing = false
            assertTrue(uploads.uploadPending())
            assertTrue(files.uploads.isEmpty())
        }

    @Test
    fun aFileAlreadyOnDriveIsNotSentTwiceWhenTheInboxFailed() =
        runTest {
            files.add("a")
            inboxWorks = false
            assertFalse(uploads.uploadPending())
            inboxWorks = true
            assertTrue(uploads.uploadPending())

            assertEquals(listOf("a.jpg"), drive.sent)
            assertEquals(1, delivered.size)
        }

    @Test
    fun aLostCopyIsDropped() =
        runTest {
            files.add("a")
            files.contents.clear()
            assertTrue(uploads.uploadPending())
            assertTrue(files.uploads.isEmpty())
            assertTrue(drive.sent.isEmpty() && delivered.isEmpty())
        }
}
