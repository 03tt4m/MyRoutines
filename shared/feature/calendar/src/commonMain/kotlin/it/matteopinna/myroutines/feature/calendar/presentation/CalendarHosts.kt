package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef

/** The questions the calendar may have open: about a kept-free time tapped, or about a series changed. */
@Composable
internal fun CalendarDialogs(reserved: CalendarItem?, viewModel: CalendarViewModel, onCloseReserved: () -> Unit) {
    reserved?.let { ReservedHost(it, viewModel, onCloseReserved) }
    SeriesQuestion(viewModel.series)
}

/** The dialog of a kept-free time the user tapped. */
@Composable
internal fun ReservedHost(item: CalendarItem, viewModel: CalendarViewModel, onClose: () -> Unit) {
    val ref = item.ref as? ItemRef.Reserved ?: return
    ReservedDialog(
        name = item.title.takeIf { it != item.location }.orEmpty(),
        location = item.location,
        onDismiss = onClose,
        onSave = { name, place ->
            viewModel.saveReserved(ref, name, place, remove = false)
            onClose()
        },
        onFree = {
            viewModel.saveReserved(ref, "", "", remove = true)
            onClose()
        },
    )
}

/** The editor of the event or Google event the target names. */
@Composable
internal fun EditorHost(
    shown: EditorTarget,
    carried: CarriedDraft,
    prefill: InboxDraft?,
    onClose: () -> Unit,
    onOpenTask: (String) -> Unit,
    onSwitchCalendar: (String?, CalendarEvent) -> Unit,
    onPreview: (GridPreview?) -> Unit,
    modifier: Modifier,
    onSaved: (String) -> Unit,
) {
    CompositionLocalProvider(LocalCarriedDraft provides carried) {
        if (shown.isGoogle) {
            GoogleEventEditor(shown, onClose, onSwitchCalendar, onPreview, modifier)
        } else {
            EventEditor(
                shown,
                onClose = onClose,
                onOpenTask = onOpenTask,
                onSwitchCalendar = onSwitchCalendar,
                onPreview = onPreview,
                modifier = modifier,
                prefill = prefill,
                onSaved = onSaved,
            )
        }
    }
}
