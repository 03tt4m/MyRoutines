package it.matteopinna.myroutines.android.quick

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.tasks.domain.InboxRepository
import it.matteopinna.myroutines.feature.tasks.domain.InboxSource
import it.matteopinna.myroutines.sync.drive.UploadNote
import kotlinx.coroutines.flow.first

/** Writes the Drive link of an uploaded file where its placeholder was. */
class InboxLinkNote(
    private val inbox: InboxRepository,
) : UploadNote {
    override suspend fun deliver(inboxId: String, placeholder: String, text: String): Boolean {
        val untouched = inbox.observeOpen().first().any { it.id == inboxId && it.rawText == placeholder }
        val outcome =
            if (untouched) {
                inbox.updateText(inboxId, text)
            } else {
                inbox.capture(text, InboxSource.SHARE_INTENT)
            }
        return outcome is Outcome.Success
    }
}
