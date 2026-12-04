package it.matteopinna.myroutines.app.di

import it.matteopinna.myroutines.app.settings.AppViewModel
import it.matteopinna.myroutines.app.settings.AppearanceSettingsRepository
import it.matteopinna.myroutines.app.settings.HomeSettingsRepository
import it.matteopinna.myroutines.app.settings.PlaceViewModel
import it.matteopinna.myroutines.app.settings.SettingKeys
import it.matteopinna.myroutines.app.settings.StandaloneChecklistViewModel
import it.matteopinna.myroutines.app.settings.backup.BackupViewModel
import it.matteopinna.myroutines.app.settings.diagnostics.DiagnosticsViewModel
import it.matteopinna.myroutines.app.settings.trash.TrashViewModel
import it.matteopinna.myroutines.app.shell.InboxConversionViewModel
import it.matteopinna.myroutines.app.windows.WindowsSettingsRepository
import it.matteopinna.myroutines.app.windows.WindowsSettingsViewModel
import it.matteopinna.myroutines.core.di.coreModule
import it.matteopinna.myroutines.core.storage.SharedSettings
import it.matteopinna.myroutines.database.di.databaseModule
import it.matteopinna.myroutines.database.placeRepository
import it.matteopinna.myroutines.database.standaloneChecklistRepository
import it.matteopinna.myroutines.feature.analytics.di.analyticsModule
import it.matteopinna.myroutines.feature.calendar.di.calendarModule
import it.matteopinna.myroutines.feature.goals.di.goalsModule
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
        single { SharedSettings(SettingKeys.shared.map { it.key }.toSet()) }
        single { AppearanceSettingsRepository(get()) }
        single { HomeSettingsRepository(get()) }
        single { WindowsSettingsRepository(get()) }
        single { standaloneChecklistRepository(get(), get(), get(), get(), get()) }
        single { placeRepository(get(), get(), get(), get(), get()) }
        viewModelOf(::AppViewModel)
        viewModelOf(::WindowsSettingsViewModel)
        viewModelOf(::BackupViewModel)
        viewModelOf(::DiagnosticsViewModel)
        viewModelOf(::TrashViewModel)
        viewModelOf(::StandaloneChecklistViewModel)
        viewModelOf(::PlaceViewModel)
        viewModelOf(::InboxConversionViewModel)
    }

/** Shared modules; each platform adds its own (database driver, platform services). */
val sharedModules =
    listOf(
        coreModule,
        databaseModule,
        notificationsModule,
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
