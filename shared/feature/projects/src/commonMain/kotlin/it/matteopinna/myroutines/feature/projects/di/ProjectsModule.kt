package it.matteopinna.myroutines.feature.projects.di

import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.core.project.ProjectCalendarLinkRepository
import it.matteopinna.myroutines.core.project.ProjectCreator
import it.matteopinna.myroutines.feature.projects.data.ProjectEvents
import it.matteopinna.myroutines.feature.projects.data.SqlProjectDetailsRepository
import it.matteopinna.myroutines.feature.projects.data.SqlProjectRepository
import it.matteopinna.myroutines.feature.projects.domain.ProjectDetailsRepository
import it.matteopinna.myroutines.feature.projects.domain.ProjectRepository
import it.matteopinna.myroutines.feature.projects.presentation.ProjectEditorViewModel
import it.matteopinna.myroutines.feature.projects.presentation.ProjectsViewModel
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
import it.matteopinna.myroutines.feature.tasks.domain.MilestoneSource
import it.matteopinna.myroutines.feature.tasks.domain.ProjectCatalog
import it.matteopinna.myroutines.feature.tasks.domain.ProjectTemplateStore
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskActions
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val projectsModule =
    module {
        single { ProjectEvents(get(), get(), get()) }
        single { SqlProjectDetailsRepository(get(), get(), get(), get(), get(), get(), get()) }
        single<ProjectDetailsRepository> { get<SqlProjectDetailsRepository>() }
        single<ProjectCatalog> { get<SqlProjectRepository>() }
        single<ProjectCreator> { get<SqlProjectRepository>() }
        single<MilestoneSource> { get<SqlProjectDetailsRepository>() }
        single<ProjectTemplateStore> { get<SqlProjectRepository>() }
        single<ProjectCalendarLinkRepository> { get<SqlProjectDetailsRepository>() }
        single { SqlProjectRepository(get(), get(), get(), get(), get(), get(), get(), get()) }
        single<ProjectRepository> { get<SqlProjectRepository>() }
        viewModelOf(::ProjectsViewModel)
        viewModel<ProjectEditorViewModel> { params ->
            ProjectEditorViewModel(
                params.get<String>(),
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
                params.getOrNull<InboxDraft>(),
            )
        }
    }
