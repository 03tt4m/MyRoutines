package it.matteopinna.myroutines.feature.projects.presentation

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.Project
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Tags and categories of one project; [stored] is the saved project, whose tags they change. */
internal class ProjectTagActions(
    private val projectId: String,
    private val labels: LabelRepository,
    private val stored: StateFlow<Project?>,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
    private val selectCategory: (String) -> Unit,
) {
    private val isNew: Boolean = projectId.isBlank()

    fun toggleTag(tag: Label) {
        val current =
            stored.value
                ?.tags
                .orEmpty()
                .map { it.id }
                .toSet()
        setTags(if (tag.id in current) current - tag.id else current + tag.id)
    }

    /** Links the tag with this name, creating it when it does not exist yet. */
    fun addTag(name: String) {
        if (name.isBlank() || isNew) return
        scope.launch {
            when (val outcome = labels.tagNamed(name)) {
                is Outcome.Success<String> -> {
                    setTags(
                        stored.value
                            ?.tags
                            .orEmpty()
                            .map { it.id }
                            .toSet() + outcome.value,
                    )
                }

                is Outcome.Failure -> {
                    queue.reportFailure(outcome)
                }
            }
        }
    }

    /** Creates a category and picks it for the draft; categories do not depend on the project being saved. */
    fun addCategory(name: String) {
        if (name.isBlank()) return
        scope.launch {
            when (val outcome = labels.saveCategory(Label("", name, 0))) {
                is Outcome.Success<String> -> {
                    selectCategory(outcome.value)
                }

                is Outcome.Failure -> {
                    queue.reportFailure(outcome)
                }
            }
        }
    }

    private fun setTags(ids: Set<String>) {
        if (isNew) return
        scope.launch { queue.reportFailure(labels.setProjectTags(projectId, ids)) }
    }
}
