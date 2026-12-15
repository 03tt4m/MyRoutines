package it.matteopinna.myroutines.notifications.di

import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.notifications.data.NotificationCenter
import it.matteopinna.myroutines.notifications.data.NotificationPayloads
import it.matteopinna.myroutines.notifications.data.ReminderSettings
import it.matteopinna.myroutines.notifications.data.SqlQuietHoursRepository
import it.matteopinna.myroutines.notifications.data.SqlReminderRepository
import it.matteopinna.myroutines.notifications.domain.AutoReminderSource
import it.matteopinna.myroutines.notifications.domain.QuietHoursRepository
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderSource
import it.matteopinna.myroutines.notifications.engine.NotificationActions
import it.matteopinna.myroutines.notifications.engine.NotificationLinks
import it.matteopinna.myroutines.notifications.engine.PassParticipant
import it.matteopinna.myroutines.notifications.engine.ReminderEngine
import it.matteopinna.myroutines.notifications.engine.ReminderSupervisor
import it.matteopinna.myroutines.notifications.presentation.NotificationCenterViewModel
import it.matteopinna.myroutines.notifications.presentation.NotificationSettingsViewModel
import it.matteopinna.myroutines.notifications.presentation.ReminderSettingsPage
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * Platform modules provide the `NotificationPoster`. Features add their `ReminderSource` with
 * `bind ReminderSource::class`; the engine takes all of them. The tasks feature also provides the
 * `OverdueSource` of the daily summary of late tasks.
 */
val notificationsModule =
    module {
        single { ReminderSettingsPage() } bind SettingsPage::class
        single { NotificationPayloads(get()) }
        single<ReminderRepository> { SqlReminderRepository(get(), get(), get(), get(), get()) }
        single<QuietHoursRepository> { SqlQuietHoursRepository(get(), get(), get(), get(), get()) }
        single { NotificationCenter(get(), get(), get(), get()) }
        single { ReminderSettings(get()) }
        single {
            ReminderEngine(
                get(),
                get(),
                getAll<ReminderSource>(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                overdue = getOrNull(),
                participants = getAll<PassParticipant>(),
                autoSources = getAll<AutoReminderSource>(),
            )
        }
        single { ReminderSupervisor(get(), get(), get(), get()) }
        single { NotificationLinks() }
        single { NotificationActions(get(), get(), get(), get(), get(), get()) }
        viewModelOf(::NotificationCenterViewModel)
        viewModel { NotificationSettingsViewModel(get(), get(), getAll<AutoReminderSource>()) }
    }
