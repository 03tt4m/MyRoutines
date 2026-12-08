package it.matteopinna.myroutines.sync.drive

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * A file shared to the Inbox that still has to reach Drive (ADR 0029). [placeholder] is the text the Inbox
 * item was saved with; [link] is set once the file is on Drive, so it is never uploaded twice.
 */
data class PendingUpload(
    val id: String,
    val name: String,
    val mimeType: String,
    val inboxId: String,
    val placeholder: String,
    val link: String? = null,
)

/** The copies kept on this device until they are on Drive. */
interface PendingFiles {
    fun all(): List<PendingUpload>

    fun content(id: String): ByteArray?

    fun update(upload: PendingUpload)

    fun remove(id: String)
}

/** Drive as the queue needs it. */
interface DriveUploads {
    suspend fun connected(): Boolean

    /** Puts the file in the app's Inbox folder and returns the link that opens it. */
    suspend fun upload(name: String, mimeType: String, content: ByteArray): String

    /** Puts the file in the folder of one project and returns the link that opens it. */
    suspend fun uploadToProject(
        projectId: String,
        projectName: String,
        name: String,
        mimeType: String,
        content: ByteArray,
    ): String = upload(name, mimeType, content)
}

/** Writes the link in the Inbox. */
fun interface UploadNote {
    /**
     * Replaces the text of the item [inboxId] if it still reads [placeholder]; if the user changed, used or
     * deleted it, saves [text] as a new item so the link is not lost. False when nothing could be saved.
     */
    suspend fun deliver(inboxId: String, placeholder: String, text: String): Boolean
}

/**
 * The queue of shared files: each one is uploaded, its link written in the Inbox and the local copy removed.
 * What fails stays for the next run.
 */
class InboxUploads(
    private val drive: DriveUploads,
    private val files: PendingFiles,
    private val note: UploadNote,
) {
    private val running = Mutex()

    /** True when nothing is left to retry: all delivered, or Drive is not connected on this device. */
    suspend fun uploadPending(): Boolean =
        running.withLock {
            if (!drive.connected()) return true
            var done = true
            for (upload in files.all()) {
                if (!send(upload)) done = false
            }
            done
        }

    private suspend fun send(upload: PendingUpload): Boolean {
        if (upload.link != null) return deliver(upload)
        val content = files.content(upload.id)
        if (content == null) {
            // The local copy is gone: nothing can be sent any more.
            files.remove(upload.id)
            return true
        }
        val link = attempt { drive.upload(upload.name, upload.mimeType, content) }
        return link != null && deliver(upload.copy(link = link).also(files::update))
    }

    private suspend fun deliver(upload: PendingUpload): Boolean {
        val text = "${upload.name}\n${upload.link}"
        val written = attempt { note.deliver(upload.inboxId, upload.placeholder, text) } == true
        if (written) files.remove(upload.id)
        return written
    }

    /** Offline, a refused token or a full Drive all mean the same here: try again later. */
    private suspend fun <T> attempt(block: suspend () -> T): T? =
        try {
            block()
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            null
        }
}
