package it.matteopinna.myroutines.feature.calendar.di

import it.matteopinna.myroutines.core.automation.AutomationActionHandler
import it.matteopinna.myroutines.core.calendar.GoogleColorLabels
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.core.project.ProjectCalendarEventSource
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.work.LateTaskSource
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.feature.calendar.data.ApprovedOverlaps
import it.matteopinna.myroutines.feature.calendar.data.AutoTrips
import it.matteopinna.myroutines.feature.calendar.data.CalendarRuleContextProvider
import it.matteopinna.myroutines.feature.calendar.data.CommitmentConversion
import it.matteopinna.myroutines.feature.calendar.data.ConflictConfirmationSettings
import it.matteopinna.myroutines.feature.calendar.data.DefaultCalendarSettings
import it.matteopinna.myroutines.feature.calendar.data.EventAutoReminders
import it.matteopinna.myroutines.feature.calendar.data.EventReminderSource
import it.matteopinna.myroutines.feature.calendar.data.GoogleAttendance
import it.matteopinna.myroutines.feature.calendar.data.GoogleLabels
import it.matteopinna.myroutines.feature.calendar.data.InsertedTrips
import it.matteopinna.myroutines.feature.calendar.data.LeaveReminder
import it.matteopinna.myroutines.feature.calendar.data.ProfileAutomationHandler
import it.matteopinna.myroutines.feature.calendar.data.SqlCalendarFeed
import it.matteopinna.myroutines.feature.calendar.data.SqlEventRepository
import it.matteopinna.myroutines.feature.calendar.data.SqlGoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.data.SqlPlannerSource
import it.matteopinna.myroutines.feature.calendar.data.SqlProjectCalendarEventSource
import it.matteopinna.myroutines.feature.calendar.data.SqlQuickTasks
import it.matteopinna.myroutines.feature.calendar.data.SqlReviewRepository
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventImportRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.QuickTasks
import it.matteopinna.myroutines.feature.calendar.domain.ReviewRepository
import it.matteopinna.myroutines.feature.calendar.domain.TaskTargets
import it.matteopinna.myroutines.feature.calendar.presentation.CalendarViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.EventEditorViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.GoogleEventEditorViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.NewProjectViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.TaskCheckViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.TodayEventsViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.planner.DeadlineWatch
import it.matteopinna.myroutines.feature.calendar.presentation.planner.PlannerViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.quick.QuickViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.review.DayReviewViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.review.WeekPlanViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.settings.CalendarLabelsSettingsPage
import it.matteopinna.myroutines.feature.calendar.presentation.settings.CalendarLabelsViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.settings.ConflictConfirmationSettingsPage
import it.matteopinna.myroutines.feature.calendar.presentation.settings.ConflictConfirmationSettingsViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.settings.GoogleColorsSettingsViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.settings.PlannerSettingsPage
import it.matteopinna.myroutines.feature.calendar.presentation.settings.PlannerSettingsViewModel
import it.matteopinna.myroutines.notifications.domain.AutoReminderSource
import it.matteopinna.myroutines.notifications.domain.ReminderSource
import it.matteopinna.myroutines.notifications.engine.PassParticipant
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.binds
import org.koin.dsl.module

val calendarModule =
    module {
        single { PlannerSettingsPage() } bind SettingsPage::class
        single { ConflictConfirmationSettingsPage() } bind SettingsPage::class
        single { CalendarLabelsSettingsPage() } bind SettingsPage::class
        viewModelOf(::GoogleColorsSettingsViewModel)
        single { SqlEventRepository(get(), get(), get(), get(), get(), get(), get(), get()) }
        single<EventRepository> { get<SqlEventRepository>() }
        single<GoogleEventImportRepository> { get<SqlEventRepository>() }
        single { ConflictConfirmationSettings(get()) }
        single { ApprovedOverlaps(get()) }
        single { DefaultCalendarSettings(get()) }
        single { GoogleAttendance(get()) }
        single<GoogleEventRepository> { SqlGoogleEventRepository(get(), get(), get(), get(), get(), get(), get()) }
        single<ProjectCalendarEventSource> { SqlProjectCalendarEventSource(get(), get()) }
        single { GoogleColorLabels(get()) }
        single { GoogleLabels(get(), get()) }
        viewModelOf(::CalendarLabelsViewModel)
        single { CommitmentConversion(get(), get(), get(), get()) }
        single { SqlCalendarFeed(get(), get(), get(), get(), get()) } binds
            arrayOf(CalendarFeed::class, TaskTargets::class)
        single { EventReminderSource(get(), get()) } bind ReminderSource::class
        single { EventAutoReminders(get(), get(), get(), get()) } bind AutoReminderSource::class
        single { LeaveReminder(get(), get(), get(), get(), get(), get(), get()) } bind PassParticipant::class
        single<QuickTasks> { SqlQuickTasks(get(), get(), get(), get(), get()) }
        single { ProfileAutomationHandler(get(), get(), get()) } bind AutomationActionHandler::class
        single<PlannerSource> { SqlPlannerSource(get(), get(), get(), get(), get()) }
        single<RuleContextProvider> { CalendarRuleContextProvider(get(), get(), get(), get(), get(), get()) }
        single<ReviewRepository> { SqlReviewRepository(get(), get(), get(), get(), get(), get()) }
        viewModelOf(::CalendarViewModel)
        viewModelOf(::QuickViewModel)
        viewModelOf(::NewProjectViewModel)
        single { InsertedTrips(get()) }
        single { AutoTrips(get(), get(), get(), get(), get()) }
        viewModelOf(::PlannerViewModel)
        viewModelOf(::TaskCheckViewModel)
        single<LateTaskSource> { DeadlineWatch(get(), get(), get(), get(), get(), get(), get(), get()) }
        viewModelOf(::DayReviewViewModel)
        viewModelOf(::WeekPlanViewModel)
        viewModelOf(::TodayEventsViewModel)
        viewModelOf(::ConflictConfirmationSettingsViewModel)
        viewModelOf(::PlannerSettingsViewModel)
        viewModel { params ->
            EventEditorViewModel(
                eventId = params[0],
                occurrence = params[1],
                newStart = params[2],
                prefill = params.getOrNull<InboxDraft>(),
                events = get(),
                targets = get(),
                feed = get(),
                planner = get(),
                clock = get(),
                zones = get(),
                reminderRepository = get(),
                reminderSettings = get(),
                projectLinks = get(),
                conflictConfirmationSettings = get(),
            )
        }
        viewModel { (eventId: String, calendarId: String, newStart: String) ->
            GoogleEventEditorViewModel(
                eventId = eventId,
                newCalendarId = calendarId,
                newStart = newStart,
                repository = get(),
                events = get(),
                feed = get(),
                planner = get(),
                clock = get(),
                zones = get(),
                projectLinks = get(),
                conflictConfirmationSettings = get(),
                googleImports = get(),
                conversion = get(),
            )
        }
    }
