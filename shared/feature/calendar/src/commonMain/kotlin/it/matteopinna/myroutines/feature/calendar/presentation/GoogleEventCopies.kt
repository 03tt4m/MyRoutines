package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEvent
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventImportRepository
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.google_untitled
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

/** Independent copies of a visible Google occurrence in the app's own calendar, once or kept updated. */
internal class GoogleEventCopies(
    private val events: EventRepository,
    private val imports: GoogleEventImportRepository,
    private val draft: StateFlow<CalendarEvent?>,
    private val stored: StateFlow<GoogleEvent?>,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    private val mutableCopiedToApp = MutableStateFlow(false)
    val copiedToApp: StateFlow<Boolean> = mutableCopiedToApp

    @OptIn(ExperimentalCoroutinesApi::class)
    val importedAndTracked: StateFlow<Boolean> =
        stored
            .filterNotNull()
            .flatMapLatest { event -> event.projectReference?.let(imports::observeTracked) ?: flowOf(false) }
            .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)

    /** Saves the visible occurrence as an independent event in MyRoutines. */
    fun copy() {
        val event = draft.value ?: return
        if (mutableCopiedToApp.value || stored.value?.masked == true) return
        scope.launch {
            when (val outcome = events.save(event.snapshot())) {
                is Outcome.Success -> mutableCopiedToApp.value = true
                is Outcome.Failure -> queue.reportFailure(outcome)
            }
        }
    }

    /** Imports the visible occurrence and keeps it linked to its Google source on this device. */
    fun importAndKeepUpdated() {
        val event = draft.value ?: return
        val source = stored.value ?: return
        val reference = source.projectReference ?: return
        if (source.masked || importedAndTracked.value) return
        scope.launch { queue.reportFailure(imports.importAndTrack(event.snapshot(), reference)) }
    }

    private suspend fun CalendarEvent.snapshot(): CalendarEvent =
        copy(
            id = "",
            title = title.ifBlank { getString(Res.string.google_untitled) },
            recurrence = Recurrence.NONE,
            excludedDates = emptySet(),
            origin = EventOrigin.USER,
        )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
