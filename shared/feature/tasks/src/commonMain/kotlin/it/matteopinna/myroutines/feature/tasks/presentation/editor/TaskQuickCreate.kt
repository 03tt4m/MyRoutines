package it.matteopinna.myroutines.feature.tasks.presentation.editor

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.database.PlaceRepository
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.ProjectCatalog
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Creating from a selector of the task form: the new item is saved at once and chosen in the form. */
internal class TaskQuickCreate(
    private val projects: ProjectCatalog,
    private val labels: LabelRepository,
    private val places: PlaceRepository,
    private val form: TaskForm,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    fun project(name: String) =
        create(name, { projects.createNamed(it) }) { id -> copy(projectId = id, milestoneId = null) }

    fun category(name: String) =
        create(name, { labels.saveCategory(Label("", it, 0)) }) { id -> copy(categoryId = id) }

    fun place(name: String, next: Boolean) =
        create(name, { places.savePlace(newPlace(it)) }) { id ->
            if (next) copy(nextPlaceId = id) else copy(placeId = id)
        }

    private fun create(
        name: String,
        save: suspend (String) -> Outcome<String>,
        choose: TaskDetails.(String) -> TaskDetails,
    ) {
        val wanted = name.trim()
        if (wanted.isEmpty()) return
        scope.launch {
            when (val outcome = save(wanted)) {
                is Outcome.Success -> form.draft.value?.let { form.update(it.details.choose(outcome.value)) }
                is Outcome.Failure -> queue.reportFailure(outcome)
            }
        }
    }

    private fun newPlace(title: String) =
        Place(id = "", title = title, address = "", created_at = 0, updated_at = 0, deleted_at = null, version = 0)
}
