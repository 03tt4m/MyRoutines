package it.matteopinna.myroutines.android

import android.app.Application
import it.matteopinna.myroutines.app.di.sharedModules
import it.matteopinna.myroutines.database.di.androidDatabaseModule
import it.matteopinna.myroutines.feature.timer.platform.AndroidTimerConfig
import it.matteopinna.myroutines.feature.timer.platform.TimerSupervisor
import it.matteopinna.myroutines.feature.timer.platform.androidTimerModule
import it.matteopinna.myroutines.notifications.engine.ReminderSupervisor
import it.matteopinna.myroutines.notifications.platform.AndroidNotificationsConfig
import it.matteopinna.myroutines.notifications.platform.androidNotificationsModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class MyRoutinesApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val koin =
            startKoin {
                androidContext(this@MyRoutinesApplication)
                modules(
                    sharedModules + androidDatabaseModule +
                        androidTimerModule(AndroidTimerConfig(R.drawable.ic_stat_timer, MainActivity::class.java)) +
                        androidNotificationsModule(
                            AndroidNotificationsConfig(R.drawable.ic_stat_reminder, MainActivity::class.java),
                        ),
                )
            }.koin
        // Every process start (app, alarm, notification button, reboot) resumes the timer and the
        // reminders outside the UI.
        koin.get<TimerSupervisor>().start()
        koin.get<ReminderSupervisor>().start()
    }
}
