package it.matteopinna.myroutines.android

import android.app.Application
import it.matteopinna.myroutines.android.shortcut.FocusShortcuts
import it.matteopinna.myroutines.android.widget.WidgetRefresher
import it.matteopinna.myroutines.app.di.sharedModules
import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.core.logging.failureHandler
import it.matteopinna.myroutines.database.di.androidDatabaseModule
import it.matteopinna.myroutines.database.logging.CrashLogging
import it.matteopinna.myroutines.feature.timer.platform.AmbientSupervisor
import it.matteopinna.myroutines.feature.timer.platform.AndroidTimerConfig
import it.matteopinna.myroutines.feature.timer.platform.TimerSupervisor
import it.matteopinna.myroutines.feature.timer.platform.androidTimerModule
import it.matteopinna.myroutines.notifications.engine.ReminderSupervisor
import it.matteopinna.myroutines.notifications.platform.AndroidNotificationsConfig
import it.matteopinna.myroutines.notifications.platform.androidNotificationsModule
import it.matteopinna.myroutines.sync.background.CalendarScheduler
import it.matteopinna.myroutines.sync.background.InboxUploadWorker
import it.matteopinna.myroutines.sync.background.SyncScheduler
import it.matteopinna.myroutines.sync.background.TasksScheduler
import it.matteopinna.myroutines.sync.calendar.CalendarCoordinator
import it.matteopinna.myroutines.sync.di.androidSyncModule
import it.matteopinna.myroutines.sync.drive.DriveBackups
import it.matteopinna.myroutines.sync.engine.SyncCoordinator
import it.matteopinna.myroutines.sync.tasks.TasksCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class MyRoutinesApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val koin =
            startKoin {
                androidContext(this@MyRoutinesApplication)
                modules(
                    sharedModules + androidDatabaseModule + androidSyncModule + quickModule +
                        androidTimerModule(AndroidTimerConfig(R.drawable.ic_stat_timer, MainActivity::class.java)) +
                        androidNotificationsModule(
                            AndroidNotificationsConfig(R.drawable.ic_stat_reminder, MainActivity::class.java),
                        ),
                )
            }.koin
        val logger = koin.get<Logger>()
        CrashLogging.install(logger)
        // Work that follows the database while the process lives: a failure is logged, the app stays open.
        val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + logger.failureHandler("App"))
        // Every process start (app, alarm, notification button, reboot) resumes the timer and the
        // reminders outside the UI.
        koin.get<TimerSupervisor>().start()
        koin.get<AmbientSupervisor>().start()
        koin.get<ReminderSupervisor>().start()
        // Cloud sync runs while the process lives; local data never waits for it (ADR 0007).
        koin.get<SyncCoordinator>().start()
        koin.get<CalendarCoordinator>().start()
        koin.get<TasksCoordinator>().start()
        // With the app closed WorkManager takes over: periodic pass and pending changes (ADR 0007, 0008).
        koin.get<SyncScheduler>().follow(appScope)
        koin.get<CalendarScheduler>().follow(appScope)
        koin.get<TasksScheduler>().follow(appScope)
        // Widgets and dynamic shortcuts follow the database for as long as the process lives.
        koin.get<WidgetRefresher>().follow()
        koin.get<FocusShortcuts>().follow(appScope)
        // Files shared to the Inbox that still wait for Drive: at every start and as soon as Drive is connected.
        val drive = koin.get<DriveBackups>()
        appScope.launch {
            drive
                .observe()
                .map { it.connected }
                .distinctUntilChanged()
                .filter { it }
                .collect { InboxUploadWorker.schedule(this@MyRoutinesApplication) }
        }
    }
}
