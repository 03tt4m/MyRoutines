package it.matteopinna.myroutines.feature.projects.presentation

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.designsystem.component.EditTracker
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.projects.domain.ProjectRepository
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import it.matteopinna.myroutines.feature.tasks.presentation.fields.CustomValues
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The draft behind "Salva" and "Annulla" for one project. */
internal class ProjectForm(
    private val projectId: String,
    private val projects: ProjectRepository,
    private val labels: LabelRepository,
    private val customValues: CustomValues,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
    private val prefill: InboxDraft?,
) {
    private val isNew = projectId.isBlank()
    private val mutableDraft = MutableStateFlow<Project?>(null)
    val draft: StateFlow<Project?> = mutableDraft
    private var original: Project? = null
    private var saving = false
    private val tracker =
        EditTracker(
            combine(mutableDraft, customValues.draft) { project, fields -> project?.to(fields) },
            scope,
        )
    val dirty: StateFlow<Boolean> = tracker.dirty

    init {
        load()
    }

    fun load() {
        scope.launch { reload() }
    }

    private suspend fun reload() {
        val project =
            if (isNew) {
                Project(id = "", name = prefill?.title.orEmpty(), notes = prefill?.notes.orEmpty())
            } else {
                projects.observe(projectId).first()
            }
        customValues.discard()
        original = project
        mutableDraft.value = project
        tracker.mark(project?.to(emptyMap<String, String>()))
    }

    fun update(transform: (Project) -> Project) = mutableDraft.update { it?.let(transform) }

    fun save(onSaved: (String) -> Unit) {
        val current = mutableDraft.value ?: return
        if (saving) return
        saving = true
        scope.launch {
            when (val outcome = projects.save(current)) {
                is Outcome.Success<String> -> {
                    saveTags(outcome.value, current)
                    customValues.commit()
                    reload()
                    onSaved(outcome.value)
                }

                is Outcome.Failure -> {
                    queue.reportProjectFailure(outcome)
                }
            }
            saving = false
        }
    }

    private suspend fun saveTags(savedId: String, current: Project) {
        val before =
            original
                ?.tags
                .orEmpty()
                .map { it.id }
                .toSet()
        val wanted = current.tags.map { it.id }.toSet()
        if (wanted != before) queue.reportFailure(labels.setProjectTags(savedId, wanted))
    }

    /** Outside the form: only the state of the stored project changes. */
    fun setState(state: ProjectState) {
        if (isNew) return update { it.copy(state = state) }
        scope.launch {
            val stored = projects.observe(projectId).first() ?: return@launch
            val outcome = projects.save(stored.copy(state = state))
            if (outcome is Outcome.Failure) queue.reportProjectFailure(outcome)
            reload()
        }
    }
}
