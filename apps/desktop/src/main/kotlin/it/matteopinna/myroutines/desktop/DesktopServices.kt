package it.matteopinna.myroutines.desktop

import it.matteopinna.myroutines.app.di.sharedModules
import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.database.di.desktopDatabaseModule
import it.matteopinna.myroutines.database.logging.CrashLogging
import it.matteopinna.myroutines.feature.timer.platform.AmbientSupervisor
import it.matteopinna.myroutines.feature.timer.platform.TimerSupervisor
import it.matteopinna.myroutines.feature.timer.platform.desktopTimerModule
import it.matteopinna.myroutines.notifications.engine.ReminderSupervisor
import it.matteopinna.myroutines.notifications.platform.desktopNotificationsModule
import it.matteopinna.myroutines.sync.calendar.CalendarCoordinator
import it.matteopinna.myroutines.sync.di.desktopSyncModule
import it.matteopinna.myroutines.sync.engine.SyncCoordinator
import it.matteopinna.myroutines.sync.tasks.TasksCoordinator
import org.koin.core.Koin
import org.koin.core.context.startKoin

/** Starts dependency injection and the supervisors that work for as long as the app runs. The order matters. */
internal fun startServices(): Koin {
    val dataDirectory = DesktopPaths.dataDirectory()
    val koin =
        startKoin {
            modules(
                sharedModules + desktopDatabaseModule(dataDirectory) + desktopTimerModule(dataDirectory) +
                    desktopNotificationsModule(WindowsSession::isLocked) + desktopSyncModule(dataDirectory),
            )
        }.koin
    CrashLogging.install(koin.get<Logger>())
    // Before the supervisors: they may post a notification at once.
    DesktopLanguage(koin.get()).applyAtStartup()
    koin.get<TimerSupervisor>().start()
    koin.get<AmbientSupervisor>().start()
    koin.get<ReminderSupervisor>().start()
    koin.get<SyncCoordinator>().start()
    koin.get<CalendarCoordinator>().start()
    koin.get<TasksCoordinator>().start()
    return koin
}
