package it.matteopinna.myroutines.feature.tasks.di

import it.matteopinna.myroutines.core.automation.AutomationActionHandler
import it.matteopinna.myroutines.core.task.DependencyBlocker
import it.matteopinna.myroutines.core.task.ExternalTaskWriter
import it.matteopinna.myroutines.core.task.TaskCheck
import it.matteopinna.myroutines.core.task.TaskForecast
import it.matteopinna.myroutines.core.task.TaskSeries
import it.matteopinna.myroutines.core.task.TaskSeriesCalendar
import it.matteopinna.myroutines.database.PlaceAliases
import it.matteopinna.myroutines.database.PlaceRepository
import it.matteopinna.myroutines.database.TravelBook
import it.matteopinna.myroutines.database.placeRepository
import it.matteopinna.myroutines.database.standaloneChecklistRepository
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.feature.tasks.data.OverdueSettings
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
import it.matteopinna.myroutines.feature.tasks.data.ReminderCopier
import it.matteopinna.myroutines.feature.tasks.data.RepositoryReminderCopier
import it.matteopinna.myroutines.feature.tasks.data.SavedViewStore
import it.matteopinna.myroutines.feature.tasks.data.SeriesForecast
import it.matteopinna.myroutines.feature.tasks.data.SeriesStore
import it.matteopinna.myroutines.feature.tasks.data.SqlCustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlDependencyBlocker
import it.matteopinna.myroutines.feature.tasks.data.SqlDependencyRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlExternalTaskWriter
import it.matteopinna.myroutines.feature.tasks.data.SqlInboxRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlLabelRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlNoteRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlOverdueRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlRecurrenceRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlTaskCheck
import it.matteopinna.myroutines.feature.tasks.data.SqlTaskRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlTaskSeriesCalendar
import it.matteopinna.myroutines.feature.tasks.data.SqlTemplateRepository
import it.matteopinna.myroutines.feature.tasks.data.TaskAutoReminders
import it.matteopinna.myroutines.feature.tasks.data.TaskAutomationHandler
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
import it.matteopinna.myroutines.feature.tasks.domain.NoteRepository
import it.matteopinna.myroutines.feature.tasks.domain.OverdueRepository
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TemplateRepository
import it.matteopinna.myroutines.feature.tasks.presentation.capture.QuickCaptureViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.checklists.StandaloneChecklistViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.editor.TaskEditorViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.InboxViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.NotesViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.labels.LabelsViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.places.PlaceViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.settings.LabelsSettingsPage
import it.matteopinna.myroutines.feature.tasks.presentation.settings.OverdueSettingsViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.settings.ParentCompletionSettingsViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.settings.TaskBehaviourSettingsPage
import it.matteopinna.myroutines.feature.tasks.presentation.settings.TemplatesSettingsPage
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TasksViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.templates.DuplicateViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.templates.TemplatesViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.today.TodayViewModel
import it.matteopinna.myroutines.notifications.domain.AutoReminderSource
import it.matteopinna.myroutines.notifications.domain.OverdueSource
import it.matteopinna.myroutines.notifications.domain.ReminderSource
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val tasksModule =
    module {
        single { TaskBehaviourSettingsPage() } bind SettingsPage::class
        single { LabelsSettingsPage() } bind SettingsPage::class
        single { TemplatesSettingsPage() } bind SettingsPage::class
        single<NoteRepository> { SqlNoteRepository(get(), get(), get(), get(), get()) }
        single<InboxRepository> { SqlInboxRepository(get(), get(), get(), get(), get()) }
        single { TaskRecurrences(get(), get(), get(), get(), get(), get()) }
        single<TaskSeriesCalendar> { SqlTaskSeriesCalendar(get()) }
        single<TaskForecast> { SeriesForecast(get(), get(), get(), get(), get(), SeriesStore(get(), get(), get())) }
        single<ReminderCopier> { RepositoryReminderCopier(get()) }
        single { TaskAutomationHandler(get(), get(), get()) } bind AutomationActionHandler::class
        single { TaskFieldValuesProvider(get(), get()) }
        single { SqlTaskRepository(get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
        single<ExternalTaskWriter> { SqlExternalTaskWriter(get(), get(), get(), get(), get(), get(), get()) }
        single<RecurrenceRepository> { SqlRecurrenceRepository(get(), get(), get(), get(), get(), get(), get()) }
        single<TaskSeries> { get<RecurrenceRepository>() }
        single<DependencyRepository> { SqlDependencyRepository(get(), get(), get(), get(), get()) }
        single<DependencyBlocker> { SqlDependencyBlocker(get(), get(), get(), get()) }
        single<OverdueRepository> { SqlOverdueRepository(get(), get(), get(), get()) }
        single { OverdueSettings(get()) }
        single { ParentCompletionSettings(get()) }
        single { TaskListSettings(get()) }
        single { SavedViewStore(get()) }
        single { TaskMaintenance(get(), get(), get(), get(), get(), get(), get(), get()) }
        single<TaskRepository> { get<SqlTaskRepository>() }
        single<TaskCheck> { SqlTaskCheck(get(), get(), get(), get(), get(), get()) }
        single { TaskReminderSource(get(), get(), get(), get()) } bind ReminderSource::class
        single { TaskAutoReminders(get(), get(), get()) } bind AutoReminderSource::class
        single<OverdueSource> { TaskOverdueSource(get(), get()) }
        single { SqlLabelRepository(get(), get(), get(), get(), get(), get()) }
        single<LabelRepository> { get<SqlLabelRepository>() }
        single { SqlCustomFieldRepository(get(), get(), get(), get(), get()) }
        single<CustomFieldRepository> { get<SqlCustomFieldRepository>() }
        single { TemplateParts(get(), get(), get(), get(), get(), get(), get(), get()) }
        single<TemplateRepository> { SqlTemplateRepository(get(), get(), get(), get(), get(), get(), get()) }
        viewModelOf(::QuickCaptureViewModel)
        viewModelOf(::InboxViewModel)
        viewModelOf(::NotesViewModel)
        viewModelOf(::TasksViewModel)
        viewModelOf(::TodayViewModel)
        viewModelOf(::LabelsViewModel)
        viewModelOf(::OverdueSettingsViewModel)
        viewModelOf(::ParentCompletionSettingsViewModel)
        viewModelOf(::TemplatesViewModel)
        viewModelOf(::DuplicateViewModel)
        single { standaloneChecklistRepository(get(), get(), get(), get(), get()) }
        single { placeRepository(get(), get(), get(), get(), get()) }
        single { TravelBook(get(), getOrNull()) }
        single { PlaceAliases(get(), get(), get(), get()) }
        viewModelOf(::StandaloneChecklistViewModel)
        viewModelOf(::PlaceViewModel)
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
                get(),
                get(),
            )
        }
    }
