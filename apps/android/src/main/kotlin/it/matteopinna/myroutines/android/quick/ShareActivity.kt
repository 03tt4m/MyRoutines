package it.matteopinna.myroutines.android.quick

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import it.matteopinna.myroutines.android.R
import it.matteopinna.myroutines.feature.tasks.domain.InboxSource
import it.matteopinna.myroutines.feature.tasks.domain.sharedCaptureText
import org.koin.mp.KoinPlatform

/** Receives text and links from the system share sheet and saves them in the Inbox. No screen. */
class ShareActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text =
            sharedCaptureText(intent.getStringExtra(Intent.EXTRA_SUBJECT), intent.getStringExtra(Intent.EXTRA_TEXT))
        val context = applicationContext
        if (text == null) {
            context.toast(R.string.toast_share_empty)
        } else {
            KoinPlatform.getKoin().get<QuickActions>().launch {
                context.toast(capture(text, InboxSource.SHARE_INTENT), R.string.toast_capture_saved)
            }
        }
        finish()
    }
}
