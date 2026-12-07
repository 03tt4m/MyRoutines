package it.matteopinna.myroutines.android.quick

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import it.matteopinna.myroutines.android.R
import it.matteopinna.myroutines.feature.tasks.domain.InboxSource
import it.matteopinna.myroutines.feature.tasks.domain.SHARED_FILE_BYTES
import it.matteopinna.myroutines.feature.tasks.domain.sharedCaptureText
import it.matteopinna.myroutines.feature.tasks.domain.sharedFileCapture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.mp.KoinPlatform

/**
 * Receives text, links and text files from the system share sheet and saves them in the Inbox. No screen;
 * it stays open only while a file is read, because the permission to read it ends with the activity.
 */
class ShareActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)
        val file = intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        if (text != null || file == null) {
            save(sharedCaptureText(subject, text), R.string.toast_share_empty)
            return
        }
        lifecycleScope.launch {
            val capture = withContext(Dispatchers.IO) { readFile(file) }
            save(capture, R.string.toast_share_unreadable)
        }
    }

    private fun save(capture: String?, failure: Int) {
        val context = applicationContext
        if (capture == null) {
            context.toast(failure)
        } else {
            KoinPlatform.getKoin().get<QuickActions>().launch {
                context.toast(capture(capture, InboxSource.SHARE_INTENT), R.string.toast_capture_saved)
            }
        }
        finish()
    }

    /**
     * Only content offered by another app: a `file:` address or our own provider could make the app read
     * its private files into the Inbox on behalf of whoever shared it.
     */
    private fun readFile(uri: Uri): String? {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT || uri.authority.orEmpty().contains(packageName)) return null
        // Another app's provider can fail in any way: the person gets the same message for all of them.
        return runCatching {
            val bytes = contentResolver.openInputStream(uri)?.use { it.readNBytes(SHARED_FILE_BYTES) }
            bytes?.let { sharedFileCapture(nameOf(uri), it) }
        }.getOrNull()
    }

    private fun nameOf(uri: Uri): String? =
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
}
