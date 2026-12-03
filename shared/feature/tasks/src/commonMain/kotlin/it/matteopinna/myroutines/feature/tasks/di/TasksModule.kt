package it.matteopinna.myroutines.feature.tasks.di

import it.matteopinna.myroutines.core.project.ProjectCalendarLinkRepository
import it.matteopinna.myroutines.core.task.DependencyBlocker
import it.matteopinna.myroutines.database.PlaceRepository
import it.matteopinna.myroutines.feature.tasks.data.OverdueSettings
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
import it.matteopinna.myroutines.feature.tasks.data.ProjectEvents
import it.matteopinna.myroutines.feature.tasks.data.ReminderCopier
import it.matteopinna.myroutines.feature.tasks.data.RepositoryReminderCopier
import it.matteopinna.myroutines.feature.tasks.data.SavedViewStore
import it.matteopinna.myroutines.feature.tasks.data.SqlCustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlDependencyBlocker
import it.matteopinna.myroutines.feature.tasks.data.SqlDependencyRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlInboxRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlLabelRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlOverdueRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlProjectDetailsRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlProjectRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlRecurrenceRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlTaskRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlTemplateRepository
import it.matteopinna.myroutines.feature.tasks.data.TaskFieldValuesProvider
import it.matteopinna.myroutines.feature.tasks.data.TaskListSettings
import it.matteopinna.myroutines.feature.tasks.data.TaskMaintenance
import it.matteopinna.myroutines.feature.tasks.data.TaskOverdueSource
import it.matteopinna.myroutines.feature.tasks.data.TaskRecurrences
import it.matteopinna.myroutines.feature.tasks.data.TaskReminderSource
import it.matteopinna.myroutines.feature.tasks.data.TemplateParts
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.domain.DependencyRepository
import it.matteopinna.myroutines.feature.tasks.domain.InboxRepository
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.OverdueRepository
import it.matteopinna.myroutines.feature.tasks.domain.ProjectCatalog
import it.matteopinna.myroutines.feature.tasks.domain.ProjectDetailsRepository
import it.matteopinna.myroutines.feature.tasks.domain.MilestoneSource
import it.matteopinna.myroutines.feature.tasks.domain.ProjectRepository
import it.matteopinna.myroutines.feature.tasks.domain.ProjectTemplateStore
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TemplateRepository
import it.matteopinna.myroutines.feature.tasks.presentation.capture.QuickCaptureViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.editor.TaskEditorViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.InboxViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.labels.LabelsViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.projects.ProjectEditorViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.projects.ProjectsViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.settings.OverdueSettingsViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.settings.ParentCompletionSettingsViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TasksViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.templates.TemplatesViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.today.TodayViewModel
import it.matteopinna.myroutines.notifications.domain.OverdueSource
import it.matteopinna.myroutines.notifications.domain.ReminderSource
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val tasksModule =
    module {
        single<InboxRepository> { SqlInboxRepository(get(), get(), get(), get(), get()) }
        single { TaskRecurrences(get(), get(), get(), get(), get()) }
        single<ReminderCopier> { RepositoryReminderCopier(get()) }
        single { TaskFieldValuesProvider(get(), get()) }
        single { SqlTaskRepository(get(), get(), get(), get(), get(), get(), get(), get(), get()) }
        single<RecurrenceRepository> { SqlRecurrenceRepository(get(), get(), get(), get(), get(), get()) }
        single<DependencyRepository> { SqlDependencyRepository(get(), get(), get(), get(), get()) }
        single<DependencyBlocker> { SqlDependencyBlocker(get(), get(), get(), get()) }
        single<OverdueRepository> { SqlOverdueRepository(get(), get(), get(), get()) }
        single { OverdueSettings(get()) }
        single { ParentCompletionSettings(get()) }
        single { TaskListSettings(get()) }
        single { SavedViewStore(get()) }
        single { TaskMaintenance(get(), get(), get(), get(), get(), get(), get()) }
        single<TaskRepository> { get<SqlTaskRepository>() }
        single { TaskReminderSource(get(), get(), get()) } bind ReminderSource::class
        single<OverdueSource> { TaskOverdueSource(get(), get()) }
        single { ProjectEvents(get(), get(), get()) }
        single { SqlProjectDetailsRepository(get(), get(), get(), get(), get(), get(), get()) }
        single<ProjectDetailsRepository> { get<SqlProjectDetailsRepository>() }
        single<ProjectCatalog> { get<SqlProjectRepository>() }
        single<MilestoneSource> { get<SqlProjectDetailsRepository>() }
        single<ProjectTemplateStore> { get<SqlProjectRepository>() }
        single<ProjectCalendarLinkRepository> { get<SqlProjectDetailsRepository>() }
        single { SqlProjectRepository(get(), get(), get(), get(), get(), get(), get(), get()) }
        single<ProjectRepository> { get<SqlProjectRepository>() }
        single { SqlLabelRepository(get(), get(), get(), get(), get(), get()) }
        single<LabelRepository> { get<SqlLabelRepository>() }
        single { SqlCustomFieldRepository(get(), get(), get(), get(), get()) }
        single<CustomFieldRepository> { get<SqlCustomFieldRepository>() }
        single { TemplateParts(get(), get(), get(), get(), get(), get(), get(), get()) }
        single<TemplateRepository> { SqlTemplateRepository(get(), get(), get(), get(), get(), get()) }
        viewModelOf(::QuickCaptureViewModel)
        viewModelOf(::InboxViewModel)
        viewModelOf(::TasksViewModel)
        viewModelOf(::TodayViewModel)
        viewModelOf(::ProjectsViewModel)
        viewModelOf(::LabelsViewModel)
        viewModelOf(::OverdueSettingsViewModel)
        viewModelOf(::ParentCompletionSettingsViewModel)
        viewModelOf(::TemplatesViewModel)
        viewModel { (projectId: String) ->
            ProjectEditorViewModel(projectId, get(), get(), get(), get(), get(), get(), get(), get(), get(), get())
        }
        viewModel { (taskId: String) ->
            TaskEditorViewModel(
                taskId,
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
            )
        }
    }
