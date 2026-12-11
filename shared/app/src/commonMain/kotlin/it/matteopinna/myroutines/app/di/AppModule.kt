package it.matteopinna.myroutines.app.di

import it.matteopinna.myroutines.app.features.FeatureFlags
import it.matteopinna.myroutines.app.privacy.ResetViewModel
import it.matteopinna.myroutines.app.settings.AppViewModel
import it.matteopinna.myroutines.app.settings.AppearanceSettingsRepository
import it.matteopinna.myroutines.app.settings.HomeSettingsRepository
import it.matteopinna.myroutines.app.settings.MenuLayoutRepository
import it.matteopinna.myroutines.app.settings.SettingKeys
import it.matteopinna.myroutines.app.settings.backup.BackupViewModel
import it.matteopinna.myroutines.app.settings.backup.LedgerExchangeViewModel
import it.matteopinna.myroutines.app.settings.diagnostics.DiagnosticsViewModel
import it.matteopinna.myroutines.app.settings.trash.TrashViewModel
import it.matteopinna.myroutines.app.shell.InboxConversionViewModel
import it.matteopinna.myroutines.app.suggestions.SuggestionSource
import it.matteopinna.myroutines.app.windows.MiniTodayViewModel
import it.matteopinna.myroutines.app.windows.WindowsSettingsRepository
import it.matteopinna.myroutines.app.windows.WindowsSettingsViewModel
import it.matteopinna.myroutines.automation.di.automationModule
import it.matteopinna.myroutines.core.di.coreModule
import it.matteopinna.myroutines.core.storage.SharedSettings
import it.matteopinna.myroutines.database.di.databaseModule
import it.matteopinna.myroutines.database.export.ConfigExchange
import it.matteopinna.myroutines.feature.analytics.di.analyticsModule
import it.matteopinna.myroutines.feature.calendar.di.calendarModule
import it.matteopinna.myroutines.feature.goals.di.goalsModule
import it.matteopinna.myroutines.feature.goals.domain.GoalHost
import it.matteopinna.myroutines.feature.projects.di.projectsModule
import it.matteopinna.myroutines.feature.routines.di.routinesModule
import it.matteopinna.myroutines.feature.search.di.searchModule
import it.matteopinna.myroutines.feature.tasks.di.tasksModule
import it.matteopinna.myroutines.feature.timer.di.timerModule
import it.matteopinna.myroutines.notifications.di.notificationsModule
import it.matteopinna.myroutines.sync.di.syncModule
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

private val appModule =
    module {
        single { FeatureFlags(get()) }
        single<GoalHost> { AppGoalHost(get(), get(), get(), get(), get()) }
        single { SuggestionSource(get(), get(), get(), get(), get(), get(), get(), get()) }
        // The app lock stays out of the file: importing it could lock a device that has no protection.
        single {
            val keys = SettingKeys.all.filterNot { it == SettingKeys.lockEnabled || it == SettingKeys.lockDelay }
            ConfigExchange(get(), keys.mapTo(mutableSetOf()) { it.key })
        }
        single {
            val keys = SettingKeys.shared.map { it.key }.toSet()
            SharedSettings(keys, SettingKeys.sharedPrefixes, SettingKeys.deviceOnly)
        }
        single { AppearanceSettingsRepository(get()) }
        single { HomeSettingsRepository(get()) }
        single { MenuLayoutRepository(get()) }
        single { WindowsSettingsRepository(get()) }
        viewModelOf(::AppViewModel)
        viewModelOf(::WindowsSettingsViewModel)
        viewModelOf(::MiniTodayViewModel)
        viewModelOf(::BackupViewModel)
        viewModelOf(::LedgerExchangeViewModel)
        viewModelOf(::DiagnosticsViewModel)
        viewModelOf(::TrashViewModel)
        viewModelOf(::ResetViewModel)
        viewModelOf(::InboxConversionViewModel)
    }

/** Shared modules; each platform adds its own (database driver, platform services). */
val sharedModules =
    listOf(
        coreModule,
        databaseModule,
        notificationsModule,
        automationModule,
        tasksModule,
        projectsModule,
        timerModule,
        routinesModule,
        calendarModule,
        goalsModule,
        analyticsModule,
        searchModule,
        syncModule,
        appModule,
    )
