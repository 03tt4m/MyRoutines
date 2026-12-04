package it.matteopinna.myroutines.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.core.inbox.InboxDraft

val InboxDraftSaver: Saver<InboxDraft?, Any> =
    listSaver(save = { it?.toSaved().orEmpty() }, restore = { InboxDraft.fromSaved(it) })

/** What a section needs to turn an Inbox capture into one of its elements. */
class InboxConversion(
    /** The capture the user asked to convert, until the section takes it. */
    val pending: InboxDraft? = null,
    val onTaken: () -> Unit = {},
    /** The element made from [InboxDraft] was saved with this id. */
    val onSaved: (InboxDraft, String) -> Unit = { _, _ -> },
) {
    /** This conversion as seen by the section that handles [type]. */
    fun only(type: ConversionType): InboxConversion =
        InboxConversion(pending?.takeIf { it.type == type }, onTaken, onSaved)
}

/**
 * The draft behind the section's "new" editor: taken once from [conversion], which also opens that editor
 * through [openEditor]. The section clears it when the user starts a blank element or saves.
 */
@Composable
fun rememberInboxDraft(conversion: InboxConversion, openEditor: () -> Unit): MutableState<InboxDraft?> {
    val held = rememberSaveable(stateSaver = InboxDraftSaver) { mutableStateOf<InboxDraft?>(null) }
    LaunchedEffect(conversion.pending) {
        val pending = conversion.pending ?: return@LaunchedEffect
        held.value = pending
        openEditor()
        conversion.onTaken()
    }
    return held
}
