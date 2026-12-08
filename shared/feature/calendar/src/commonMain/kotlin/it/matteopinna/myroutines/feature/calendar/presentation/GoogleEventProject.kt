package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.project.ProjectCalendarLinkRepository
import it.matteopinna.myroutines.core.project.ProjectCalendarProject
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.calendar.data.CommitmentConversion
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val STOP_TIMEOUT_MS = 5_000L

/** What a Google commitment can become in the app: part of a project, or a task. */
internal class GoogleEventProject(
    private val projectLinks: ProjectCalendarLinkRepository,
    private val conversion: CommitmentConversion,
    private val stored: StateFlow<GoogleEvent?>,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    val projects: StateFlow<List<ProjectCalendarProject>> =
        projectLinks.observeProjects().stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val mutableProjectId = MutableStateFlow<String?>(null)
    val projectId: StateFlow<String?> = mutableProjectId

    suspend fun load(event: GoogleEvent?) {
        val reference = event?.projectReference ?: return
        mutableProjectId.value = projectLinks.observeProjectId(reference).first()
    }

    fun set(projectId: String?) {
        val reference = stored.value?.projectReference ?: return
        scope.launch {
            when (val outcome = projectLinks.setProject(reference, projectId)) {
                is Outcome.Success -> mutableProjectId.value = projectId
                is Outcome.Failure -> queue.reportFailure(outcome)
            }
        }
    }

    fun toTask(onDone: () -> Unit) {
        val event = stored.value ?: return
        scope.launch {
            val outcome = conversion.convert(event, event.event.title)
            if (outcome is Outcome.Success) onDone() else queue.reportFailure(outcome)
        }
    }
}
