package it.matteopinna.myroutines.feature.tasks.presentation.inbox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.domain.InboxHint
import it.matteopinna.myroutines.feature.tasks.domain.InboxHints
import it.matteopinna.myroutines.feature.tasks.domain.InboxItem
import it.matteopinna.myroutines.feature.tasks.domain.InboxRepository
import it.matteopinna.myroutines.feature.tasks.domain.InboxTitle
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.NoteKind
import it.matteopinna.myroutines.feature.tasks.domain.NoteRepository
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectCatalog
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.inbox_converted
import it.matteopinna.myroutines.feature.tasks.resources.inbox_deleted
import it.matteopinna.myroutines.feature.tasks.resources.inbox_kept
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

class InboxViewModel(
    private val inbox: InboxRepository,
    private val tasks: TaskRepository,
    private val projects: ProjectCatalog,
    private val labels: LabelRepository,
    private val notes: NoteRepository,
    private val clock: Clock,
    private val zones: ZoneProvider,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages

    /** Emits the id of a newly created task after a successful conversion from Inbox. */
    private val _openTaskEvents = Channel<String>(Channel.UNLIMITED)
    val openTaskEvents: Flow<String> = _openTaskEvents.receiveAsFlow()

    /** Emits a draft when the user chooses "Trasforma in" for a non-task type. */
    private val _conversionEvents = Channel<InboxDraft>(Channel.UNLIMITED)
    val conversionEvents: Flow<InboxDraft> = _conversionEvents.receiveAsFlow()

    val items: StateFlow<List<InboxItem>?> =
        inbox
            .observeOpen()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** What the local rules propose for each open capture. Nothing is applied without a tap. */
    val suggestions: StateFlow<Map<String, InboxSuggestion>> =
        combine(
            inbox.observeOpen(),
            projects.observeAll(),
            labels.observeCategories(),
            labels.observeTags(),
        ) { open, all, categories, tags -> suggest(open, all, categories, tags, clock.today(zones.current())) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyMap())

    private fun suggest(
        open: List<InboxItem>,
        all: List<Project>,
        categories: List<Label>,
        tags: List<Label>,
        today: LocalDate,
    ): Map<String, InboxSuggestion> =
        open
            .mapNotNull { item ->
                val hint = InboxHints.suggest(item.rawText, all, today, categories, tags) ?: return@mapNotNull null
                val projectName = all.firstOrNull { it.id == hint.projectId }?.name
                val others =
                    listOfNotNull(categories.firstOrNull { it.id == hint.categoryId }?.name) +
                        tags.filter { it.id in hint.tagIds }.map { "#" + it.name }
                item.id to InboxSuggestion(hint, projectName, today, others)
            }.toMap()

    fun capture(text: String) {
        viewModelScope.launch { queue.reportFailure(inbox.capture(text)) }
    }

    fun edit(item: InboxItem, text: String) {
        viewModelScope.launch { queue.reportFailure(inbox.updateText(item.id, text)) }
    }

    /** Applies a proposal the user tapped: creates the task, or opens the editor of the proposed type. */
    fun apply(item: InboxItem, hint: InboxHint) {
        when {
            hint.note != null -> convertToNote(item, hint.note)
            hint.type == null -> convertToTask(item, hint)
            else -> convertTo(item, hint.type, hint)
        }
    }

    fun convertToTask(item: InboxItem, hint: InboxHint? = null) {
        viewModelScope.launch {
            val title = hint?.let { InboxTitle.clean(item.rawText, it, tagNames(it.tagIds)) } ?: item.rawText
            val details =
                TaskDetails(
                    title = title,
                    plannedDate = hint?.date,
                    projectId = hint?.projectId,
                    priority = hint?.priority ?: Priority.NONE,
                    estimateMinutes = hint?.estimateMinutes,
                    categoryId = hint?.categoryId,
                    context = hint?.context,
                )
            val outcome = tasks.createFromInbox(item.id, details)
            if (outcome is Outcome.Success) {
                if (!hint?.tagIds.isNullOrEmpty()) labels.setTaskTags(outcome.value, hint.tagIds)
                queue.send(UserMessage(Res.string.inbox_converted, undo = { undoConversion(item.id, outcome.value) }))
                _openTaskEvents.trySend(outcome.value)
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    private suspend fun tagNames(ids: Set<String>): Set<String> =
        labels
            .observeTags()
            .first()
            .filter { it.id in ids }
            .mapTo(mutableSetOf()) { it.name }

    /** Keeps the capture as an idea, a note, a link or a reference. */
    fun convertToNote(item: InboxItem, kind: NoteKind) {
        viewModelScope.launch {
            val outcome = inbox.convertToNote(item.id, kind)
            if (outcome is Outcome.Success) {
                queue.send(UserMessage(Res.string.inbox_kept, undo = { undoNote(item.id, outcome.value) }))
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    private fun undoNote(inboxId: String, noteId: String) {
        viewModelScope.launch {
            queue.reportFailure(notes.delete(noteId))
            queue.reportFailure(inbox.reopen(inboxId))
        }
    }

    /** Asks for the editor of a non-task type; the capture is converted only when that element is saved. */
    fun convertTo(item: InboxItem, type: ConversionType, hint: InboxHint? = null) {
        if (item.rawText.isBlank()) return
        val text = hint?.let { InboxTitle.clean(item.rawText, it, emptySet()) } ?: item.rawText
        val draft = InboxDraft.of(item.id, type, text)
        _conversionEvents.trySend(draft.copy(date = hint?.date, time = hint?.time, projectId = hint?.projectId))
    }

    fun delete(item: InboxItem) {
        viewModelScope.launch {
            val outcome = inbox.delete(item.id)
            if (outcome is Outcome.Success) {
                queue.send(UserMessage(Res.string.inbox_deleted, undo = { restore(item.id) }))
            } else {
                queue.reportFailure(outcome)
            }
        }
    }

    private fun restore(id: String) {
        viewModelScope.launch { queue.reportFailure(inbox.restore(id)) }
    }

    private fun undoConversion(inboxId: String, taskId: String) {
        viewModelScope.launch {
            queue.reportFailure(tasks.delete(taskId))
            queue.reportFailure(inbox.reopen(inboxId))
        }
    }
}

const val STOP_TIMEOUT_MS = 5_000L
