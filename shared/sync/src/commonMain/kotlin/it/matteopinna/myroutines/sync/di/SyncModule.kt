package it.matteopinna.myroutines.sync.di

import it.matteopinna.myroutines.core.calendar.CalendarLabelWriter
import it.matteopinna.myroutines.core.calendar.ItemCalendarChoice
import it.matteopinna.myroutines.core.calendar.ProjectLabels
import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.core.logging.failureHandler
import it.matteopinna.myroutines.core.storage.CloudRefresh
import it.matteopinna.myroutines.database.DeviceIdentity
import it.matteopinna.myroutines.database.backup.BackupService
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.sync.auth.FirebaseAuth
import it.matteopinna.myroutines.sync.auth.SessionTokens
import it.matteopinna.myroutines.sync.calendar.CalendarCoordinator
import it.matteopinna.myroutines.sync.calendar.ConvertedCommitments
import it.matteopinna.myroutines.sync.calendar.CopyPresence
import it.matteopinna.myroutines.sync.calendar.GoogleCalendarApi
import it.matteopinna.myroutines.sync.calendar.GoogleCalendarSettingsStore
import it.matteopinna.myroutines.sync.calendar.GoogleCalendarSync
import it.matteopinna.myroutines.sync.calendar.GoogleCopier
import it.matteopinna.myroutines.sync.calendar.GoogleCopyOverview
import it.matteopinna.myroutines.sync.calendar.GoogleEventImportSync
import it.matteopinna.myroutines.sync.calendar.GoogleLabelWriter
import it.matteopinna.myroutines.sync.calendar.GooglePlaceImport
import it.matteopinna.myroutines.sync.calendar.ProjectLabelPass
import it.matteopinna.myroutines.sync.calendar.RestoredCommitments
import it.matteopinna.myroutines.sync.calendar.SettingsItemCalendarChoice
import it.matteopinna.myroutines.sync.config.SyncConfig
import it.matteopinna.myroutines.sync.drive.DriveBackups
import it.matteopinna.myroutines.sync.drive.DriveFileStore
import it.matteopinna.myroutines.sync.drive.DriveUploads
import it.matteopinna.myroutines.sync.drive.GoogleDriveApi
import it.matteopinna.myroutines.sync.engine.SyncCoordinator
import it.matteopinna.myroutines.sync.engine.SyncEngine
import it.matteopinna.myroutines.sync.presentation.CalendarAccountViewModel
import it.matteopinna.myroutines.sync.presentation.DriveBackupViewModel
import it.matteopinna.myroutines.sync.presentation.GoogleCalendarSettingsPage
import it.matteopinna.myroutines.sync.presentation.GoogleCopyViewModel
import it.matteopinna.myroutines.sync.presentation.SyncViewModel
import it.matteopinna.myroutines.sync.presentation.TaskEventsViewModel
import it.matteopinna.myroutines.sync.remote.CloudStore
import it.matteopinna.myroutines.sync.remote.FirebaseRealtimeSyncSignal
import it.matteopinna.myroutines.sync.remote.FirestoreCloudStore
import it.matteopinna.myroutines.sync.remote.GoogleWriterGate
import it.matteopinna.myroutines.sync.remote.RealtimeSyncSignal
import it.matteopinna.myroutines.sync.remote.createHttpClient
import it.matteopinna.myroutines.sync.remote.createRealtimeHttpClient
import it.matteopinna.myroutines.sync.reset.DataReset
import it.matteopinna.myroutines.sync.tasks.TasksCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * Platform modules add a `SessionStore`, a `DeviceDescription`, the Calendar `CalendarTokens` and the Drive
 * `DriveTokens`
 * (androidSyncModule, desktopSyncModule).
 */
val syncModule =
    module {
        includes(tasksSyncModule)
        single { GoogleCalendarSettingsPage() } bind SettingsPage::class
        single { SyncConfig.fromBuild() }
        single { createHttpClient() }
        single(named(REALTIME_HTTP)) { createRealtimeHttpClient() }
        single { FirebaseAuth(get(), get(), get(), get()) } bind SessionTokens::class
        single<CloudStore> { FirestoreCloudStore(get(), get()) }
        single { GoogleWriterGate(get(), get(), get(), get(), { get<DeviceIdentity>().deviceId() }, get()) }
        single<RealtimeSyncSignal> { FirebaseRealtimeSyncSignal(get(named(REALTIME_HTTP)), get(), get(), get()) }
        single { SyncEngine(get(), get(), get(), get(), get(), get(), get()) }
        single { DataReset(get(), get(), get(), get(), get(), get()) }
        single {
            val koin = this
            SyncCoordinator(
                get(),
                get(),
                get(),
                get(),
                CoroutineScope(SupervisorJob() + Dispatchers.Default + get<Logger>().failureHandler("Sync")),
                get(),
                get(),
                get(),
            ).also { coordinator ->
                coordinator.refreshGoogle = {
                    koin.get<CalendarCoordinator>().syncImmediately()
                    koin.get<TasksCoordinator>().syncImmediately()
                }
                coordinator.forgetGoogle = {
                    koin.get<CalendarCoordinator>().disconnect()
                    koin.get<TasksCoordinator>().disconnect()
                    koin.get<DriveBackups>().disconnect()
                }
            }
        }
        single<CloudRefresh> { CloudRefresh { get<SyncCoordinator>().syncOnce() } }
        viewModelOf(::SyncViewModel)

        single { GoogleCalendarApi(get(), get()) }
        single<CalendarLabelWriter> { GoogleLabelWriter(get(), get(), get()) }
        single { CopyPresence(get(), get(), get(), get()) }
        single { GoogleCopier(get(), get(), get(), get(), get(), get(), get(), get(), get()) }
        single { GoogleEventImportSync(get(), get(), get(), get()) }
        single { ConvertedCommitments(get(), get(), get(), get()) }
        single { RestoredCommitments(get(), get(), get()) }
        single<ItemCalendarChoice> { SettingsItemCalendarChoice(get(), get(), get()) }
        single { ProjectLabels(get()) }
        single { ProjectLabelPass(get(), get(), get()) }
        single { GoogleCalendarSync(get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
        single {
            val identity = get<DeviceIdentity>()
            val engine = get<SyncEngine>()
            CalendarCoordinator(
                get(),
                get(),
                get(),
                get(),
                CoroutineScope(SupervisorJob() + Dispatchers.Default + get<Logger>().failureHandler("Calendar")),
                get(),
                get(),
                get(),
                { identity.deviceId() },
                get(),
                GooglePlaceImport(get(), get(), get(), get(), get()),
                get(),
                get(),
                {
                    engine.run()
                },
            )
        }
        single { GoogleCalendarSettingsStore(get(), get(), get()) }
        viewModelOf(::CalendarAccountViewModel)
        single { GoogleCopyOverview(get(), get(), get(), get()) }
        viewModelOf(::GoogleCopyViewModel)
        viewModelOf(::TaskEventsViewModel)

        single { GoogleDriveApi(get(), get()) }
        single {
            val backups = get<BackupService>()
            val identity = get<DeviceIdentity>()
            DriveBackups(get(), get(), { backups.exportJson() }, get(), { identity.deviceId() }, get(), get(), get())
        }
        viewModelOf(::DriveBackupViewModel)
        single<DriveUploads> {
            val backups = get<DriveBackups>()
            DriveFileStore(get(), get(), get(), get()) { backups.observe().first().connected }
        }
    }

private const val REALTIME_HTTP = "realtimeHttp"
