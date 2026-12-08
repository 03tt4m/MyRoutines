package it.matteopinna.myroutines.feature.tasks.presentation

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.tasks.domain.ItemTemplate
import it.matteopinna.myroutines.feature.tasks.domain.ProjectTemplateContent
import it.matteopinna.myroutines.feature.tasks.domain.TaskTemplateContent
import it.matteopinna.myroutines.feature.tasks.domain.TemplateKind
import it.matteopinna.myroutines.feature.tasks.domain.TemplateRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

internal class MemoryStore : KeyValueStore {
    private val values = MutableStateFlow(emptyMap<String, String>())

    override fun observe(key: String): Flow<String?> = values.map { it[key] }

    override suspend fun put(key: String, value: String) {
        values.value += key to value
    }
}

/** The screens under test only observe templates and create tasks from them: here every template is missing. */
internal object NoTemplates : TemplateRepository {
    override fun observe(kind: TemplateKind): Flow<List<ItemTemplate>> = flowOf(emptyList())

    override suspend fun createTask(
        templateId: String,
        projectId: String?,
        repeatUntil: LocalDate?,
    ): Outcome<String> =
        Outcome.Failure(
            it.matteopinna.myroutines.core.error.AppError
                .NotFound("template", templateId),
        )

    override suspend fun createBlank(kind: TemplateKind, name: String, description: String) = error("unused")

    override suspend fun createTaskFromScratch(name: String, description: String, content: TaskTemplateContent) =
        error("unused")

    override suspend fun createProjectFromScratch(name: String, description: String, content: ProjectTemplateContent) =
        error("unused")

    override suspend fun saveTask(taskId: String, name: String, description: String) = error("unused")

    override suspend fun saveProject(projectId: String, name: String, description: String) = error("unused")

    override suspend fun rename(id: String, name: String, description: String) = error("unused")

    override suspend fun delete(id: String) = error("unused")

    override suspend fun createProject(
        templateId: String,
        name: String,
        start: LocalDate,
        repeatUntil: LocalDate?,
    ) = error("unused")

    override suspend fun duplicateTask(taskId: String, title: String, date: LocalDate) = error("unused")

    override suspend fun duplicateProject(projectId: String, name: String, start: LocalDate) = error("unused")
}
