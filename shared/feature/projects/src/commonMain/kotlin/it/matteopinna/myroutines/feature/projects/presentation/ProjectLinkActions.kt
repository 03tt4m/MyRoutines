package it.matteopinna.myroutines.feature.projects.presentation

import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.project.ProjectCalendarLinkRepository
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.projects.domain.ChecklistChoice
import it.matteopinna.myroutines.feature.projects.domain.ProjectDetailsRepository
import it.matteopinna.myroutines.feature.projects.domain.ProjectLink
import it.matteopinna.myroutines.feature.projects.domain.RoutineChoice
import it.matteopinna.myroutines.feature.projects.domain.normalizeUrl
import it.matteopinna.myroutines.feature.projects.domain.titleFromUrl
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.docs_drive_missing
import it.matteopinna.myroutines.feature.projects.resources.docs_error_url
import it.matteopinna.myroutines.feature.projects.resources.docs_file_too_large
import it.matteopinna.myroutines.feature.projects.resources.docs_upload_failed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Documents, routines, checklists and calendar events attached to one project. */
internal class ProjectLinkActions(
    private val projectId: String,
    private val details: ProjectDetailsRepository,
    private val calendarLinks: ProjectCalendarLinkRepository,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    private val isNew: Boolean = projectId.isBlank()
    private val busy = MutableStateFlow(false)

    /** A file is on its way to Drive. */
    val uploading: StateFlow<Boolean> = busy

    /** Runs the pick and upload, then keeps the link that opens the file. */
    fun attach(upload: suspend () -> ProjectAttachment) {
        if (isNew || !busy.compareAndSet(expect = false, update = true)) return
        scope.launch {
            try {
                when (val result = upload()) {
                    is ProjectAttachment.Uploaded -> {
                        queue.reportFailure(details.addUrl(projectId, result.name, result.url))
                    }

                    ProjectAttachment.NotConnected -> {
                        queue.send(UserMessage(Res.string.docs_drive_missing))
                    }

                    ProjectAttachment.TooLarge -> {
                        queue.send(UserMessage(Res.string.docs_file_too_large))
                    }

                    ProjectAttachment.Failed -> {
                        queue.send(UserMessage(Res.string.docs_upload_failed))
                    }

                    ProjectAttachment.Cancelled -> {
                        Unit
                    }
                }
            } finally {
                busy.value = false
            }
        }
    }

    /** Adds a link from what the user typed; false (with a message) when the address is not valid. */
    fun addLink(title: String, address: String): Boolean {
        val url = normalizeUrl(address)
        if (url == null || isNew) {
            scope.launch { queue.send(UserMessage(Res.string.docs_error_url)) }
            return false
        }
        val name = title.trim().ifEmpty { titleFromUrl(url) }
        scope.launch { queue.reportFailure(details.addUrl(projectId, name, url)) }
        return true
    }

    /** Changes a link; false (with a message) when the new address is not valid. */
    fun updateLink(link: ProjectLink, title: String, address: String?): Boolean {
        val url = address?.let(::normalizeUrl)
        if (address != null && url == null) {
            scope.launch { queue.send(UserMessage(Res.string.docs_error_url)) }
            return false
        }
        val name = title.trim().ifEmpty { url?.let(::titleFromUrl) ?: link.title }
        scope.launch { queue.reportFailure(details.updateLink(link.id, name, url)) }
        return true
    }

    fun linkRoutine(routine: RoutineChoice) {
        if (isNew) return
        scope.launch { queue.reportFailure(details.addRoutine(projectId, routine.id)) }
    }

    fun linkChecklist(checklist: ChecklistChoice) {
        if (isNew) return
        scope.launch { queue.reportFailure(details.addChecklist(projectId, checklist.id)) }
    }

    fun removeLink(link: ProjectLink) {
        scope.launch { queue.reportFailure(details.deleteLink(link.id)) }
    }

    fun linkCalendarEvent(reference: ProjectCalendarEventReference) {
        if (isNew) return
        scope.launch { queue.reportFailure(calendarLinks.setProject(reference, projectId)) }
    }

    fun unlinkCalendarEvent(reference: ProjectCalendarEventReference) {
        if (isNew) return
        scope.launch { queue.reportFailure(calendarLinks.setProject(reference, null)) }
    }
}
