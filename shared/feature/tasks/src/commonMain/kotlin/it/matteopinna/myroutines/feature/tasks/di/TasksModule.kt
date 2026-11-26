package it.matteopinna.myroutines.feature.tasks.di

import it.matteopinna.myroutines.feature.tasks.data.SqlInboxRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlTaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.InboxRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.presentation.capture.QuickCaptureViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.editor.TaskEditorViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.InboxViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TasksViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.today.TodayViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val tasksModule =
    module {
        single<InboxRepository> { SqlInboxRepository(get(), get(), get(), get(), get()) }
        single<TaskRepository> { SqlTaskRepository(get(), get(), get(), get(), get()) }
        viewModelOf(::QuickCaptureViewModel)
        viewModelOf(::InboxViewModel)
        viewModelOf(::TasksViewModel)
        viewModelOf(::TodayViewModel)
        viewModel { (taskId: String) -> TaskEditorViewModel(taskId, get(), get()) }
    }
