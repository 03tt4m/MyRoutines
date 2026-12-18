package it.matteopinna.myroutines.sync.di

import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.core.logging.failureHandler
import it.matteopinna.myroutines.database.DeviceIdentity
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.sync.calendar.CopyPresence
import it.matteopinna.myroutines.sync.engine.SyncEngine
import it.matteopinna.myroutines.sync.presentation.TasksAccountViewModel
import it.matteopinna.myroutines.sync.presentation.TasksSettingsPage
import it.matteopinna.myroutines.sync.tasks.GoogleTaskStore
import it.matteopinna.myroutines.sync.tasks.GoogleTasksApi
import it.matteopinna.myroutines.sync.tasks.GoogleTasksSync
import it.matteopinna.myroutines.sync.tasks.ProjectLists
import it.matteopinna.myroutines.sync.tasks.TaskInsertMarker
import it.matteopinna.myroutines.sync.tasks.TaskLinkSync
import it.matteopinna.myroutines.sync.tasks.TaskPlacement
import it.matteopinna.myroutines.sync.tasks.TasksCoordinator
import it.matteopinna.myroutines.sync.tasks.TasksImport
import it.matteopinna.myroutines.sync.tasks.TasksListMove
import it.matteopinna.myroutines.sync.tasks.TasksOverview
import it.matteopinna.myroutines.sync.tasks.TasksSettings
import it.matteopinna.myroutines.sync.tasks.TasksTokens
import it.matteopinna.myroutines.sync.tasks.TasksUpload
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

/** Google Tasks (ADR 0016). Platform modules add the `TasksTokens`; `feature/tasks` the `ExternalTaskWriter`. */
internal val tasksSyncModule =
    module {
        single { TasksSettingsPage() } bind SettingsPage::class
        single { GoogleTasksApi(get(), get<TasksTokens>()) }
        single { GoogleTaskStore(get(), get(), get()) }
        single { TasksSettings(get(), get(), get()) }
        single { TaskPlacement(get(), get(), get()) }
        single { TaskLinkSync(get(), get(), get(), get(), get()) }
        single { TasksImport(get(), get(), get(), get()) }
        single { TaskInsertMarker(get()) }
        single { TasksUpload(get(), get(), get(), get(), get()) }
        single { TasksListMove(get(), get(), get()) }
        single { ProjectLists(get(), get(), get()) }
        single { GoogleTasksSync(get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
        single {
            val identity = get<DeviceIdentity>()
            val engine = get<SyncEngine>()
            TasksCoordinator(
                get(),
                get(),
                get(),
                get(),
                get(),
                CoroutineScope(SupervisorJob() + Dispatchers.Default + get<Logger>().failureHandler("GoogleTasks")),
                get(),
                get(),
                get(),
                get(),
                { identity.deviceId() },
                {
                    engine.run()
                },
            )
        }
        single { TasksOverview(get(), get(), get(), get(), get(), get()) }
        viewModelOf(::TasksAccountViewModel)
    }
