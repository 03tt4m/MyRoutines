package it.matteopinna.myroutines.feature.projects.presentation

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.Project
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Tags and categories picked in the project form; a new name is created at once, the link waits for "Salva". */
internal class ProjectTagActions(
    private val labels: LabelRepository,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
    private val update: ((Project) -> Project) -> Unit,
) {
    fun toggleTag(tag: Label) =
        update { project ->
            val linked = project.tags.any { it.id == tag.id }
            project.copy(tags = if (linked) project.tags.filterNot { it.id == tag.id } else project.tags + tag)
        }

    /** Picks the tag with this name, creating it when it does not exist yet. */
    fun addTag(name: String) {
        if (name.isBlank()) return
        scope.launch {
            when (val outcome = labels.tagNamed(name)) {
                is Outcome.Success<String> -> {
                    val tag = Label(outcome.value, name.trim(), 0)
                    update { project ->
                        if (project.tags.any { it.id == tag.id }) project else project.copy(tags = project.tags + tag)
                    }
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
                is Outcome.Success<String> -> update { it.copy(categoryId = outcome.value) }
                is Outcome.Failure -> queue.reportFailure(outcome)
            }
        }
    }
}
