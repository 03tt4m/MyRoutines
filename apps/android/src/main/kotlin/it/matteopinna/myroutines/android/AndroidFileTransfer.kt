package it.matteopinna.myroutines.android

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import it.matteopinna.myroutines.app.platform.FileTransfer
import it.matteopinna.myroutines.app.platform.MAX_PICKED_BYTES
import it.matteopinna.myroutines.app.platform.PickedFile
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Storage Access Framework: the user picks the place, the app needs no storage permission.
 * Must be created in `onCreate`, before the activity starts, because it registers the result launchers.
 */
internal class AndroidFileTransfer(
    private val activity: ComponentActivity,
) : FileTransfer {
    private var pendingSave: CompletableDeferred<Uri?>? = null
    private var pendingOpen: CompletableDeferred<Uri?>? = null

    private val saver =
        activity.registerForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { pendingSave?.complete(it) }
    private val opener =
        activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { pendingOpen?.complete(it) }

    override suspend fun save(fileName: String, mimeType: String, bytes: ByteArray): Boolean {
        val result = CompletableDeferred<Uri?>().also { pendingSave = it }
        saver.launch(fileName)
        val uri = result.await() ?: return false
        withContext(Dispatchers.IO) {
            val out = activity.contentResolver.openOutputStream(uri, "wt") ?: error("Cannot open $uri")
            out.use { it.write(bytes) }
        }
        return true
    }

    override suspend fun open(): ByteArray? =
        pick(
            arrayOf("application/json", "text/plain", "application/octet-stream"),
        )

    override suspend fun openAudio(): ByteArray? = pick(arrayOf("audio/*"))

    override suspend fun openDocument(): PickedFile? {
        val uri = choose(arrayOf("*/*")) ?: return null
        return withContext(Dispatchers.IO) { read(uri) }
    }

    private fun read(uri: Uri): PickedFile {
        var name = uri.lastPathSegment.orEmpty()
        var size = 0L
        activity.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let {
                    name = cursor.getString(it) ?: name
                }
                cursor.getColumnIndex(OpenableColumns.SIZE).takeIf { it >= 0 }?.let { size = cursor.getLong(it) }
            }
        }
        val type = activity.contentResolver.getType(uri) ?: "application/octet-stream"
        val content =
            if (size > MAX_PICKED_BYTES) {
                null
            } else {
                activity.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Cannot open $uri")
            }
        return PickedFile(name, type, content)
    }

    private suspend fun choose(types: Array<String>): Uri? {
        val result = CompletableDeferred<Uri?>().also { pendingOpen = it }
        opener.launch(types)
        return result.await()
    }

    private suspend fun pick(types: Array<String>): ByteArray? {
        val uri = choose(types) ?: return null
        return withContext(Dispatchers.IO) { activity.contentResolver.openInputStream(uri)?.use { it.readBytes() } }
    }
}
