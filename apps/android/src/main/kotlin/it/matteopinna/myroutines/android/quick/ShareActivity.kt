package it.matteopinna.myroutines.android.quick

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import it.matteopinna.myroutines.android.R
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.tasks.domain.InboxSource
import it.matteopinna.myroutines.feature.tasks.domain.SHARED_FILE_BYTES
import it.matteopinna.myroutines.feature.tasks.domain.sharedCaptureText
import it.matteopinna.myroutines.feature.tasks.domain.sharedFileCapture
import it.matteopinna.myroutines.sync.background.InboxUploadWorker
import it.matteopinna.myroutines.sync.drive.DriveUploads
import it.matteopinna.myroutines.sync.drive.InboxUploads
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.mp.KoinPlatform

/**
 * Receives what the system share sheet sends to the Inbox. Text, links and text files become the text of an
 * item; any other file is copied here and uploaded to Drive (ADR 0029). No screen: it stays open only while a
 * file is read, because the permission to read it ends with the activity.
 */
class ShareActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)
        val file = intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        // Some apps send a link together with a preview picture: for them the text is what was shared.
        val textShare = intent.type?.startsWith("text/") == true && !text.isNullOrBlank()
        if (file == null || textShare) {
            val context = applicationContext
            val capture = sharedCaptureText(subject, text)
            if (capture == null) {
                context.toast(R.string.toast_share_empty)
            } else {
                KoinPlatform.getKoin().get<QuickActions>().launch { context.toast(save(capture), saved) }
            }
            finish()
            return
        }
        lifecycleScope.launch {
            // Words sent along with a file (a caption) are kept as their own item.
            sharedCaptureText(subject, text)?.let { quick().save(it) }
            receive(file)
            finish()
        }
    }

    private suspend fun receive(uri: Uri) {
        val context = applicationContext
        val shared = withContext(Dispatchers.IO) { SharedFile.read(contentResolver, uri, packageName) }
        when (shared) {
            null -> {
                context.toast(R.string.toast_share_unreadable)
            }

            SharedFile.TooBig -> {
                context.toast(R.string.toast_share_too_big)
            }

            is SharedFile.Read -> {
                // A text file needs no storage: its words go straight into the Inbox.
                val words =
                    if (shared.mimeType.startsWith("text/")) {
                        sharedFileCapture(
                            shared.name,
                            shared.content.copyOf(minOf(shared.content.size, SHARED_FILE_BYTES)),
                        )
                    } else {
                        null
                    }
                val outcome = if (words != null) quick().save(words) else keepForDrive(shared)
                context.toast(outcome, saved)
            }
        }
    }

    /** Saves the item and the copy at once, then asks for the upload: nothing waits for the network. */
    private suspend fun keepForDrive(file: SharedFile.Read): Outcome<*> {
        val koin = KoinPlatform.getKoin()
        val connected = koin.get<DriveUploads>().connected()
        val text = if (connected) R.string.share_file_waiting else R.string.share_file_not_connected
        val placeholder = getString(text, file.name)
        val item = quick().save(placeholder)
        if (item is Outcome.Success) {
            withContext(Dispatchers.IO) {
                koin.get<FilePendingFiles>().add(file.name, file.mimeType, item.value.id, placeholder, file.content)
            }
            // Now if there is network; the worker covers offline and a closed app.
            quick().launch { koin.get<InboxUploads>().uploadPending() }
            InboxUploadWorker.schedule(applicationContext)
        }
        return item
    }

    private fun quick(): QuickActions = KoinPlatform.getKoin().get()

    private suspend fun QuickActions.save(text: String) = capture(text, InboxSource.SHARE_INTENT)

    private val saved = R.string.toast_capture_saved
}
