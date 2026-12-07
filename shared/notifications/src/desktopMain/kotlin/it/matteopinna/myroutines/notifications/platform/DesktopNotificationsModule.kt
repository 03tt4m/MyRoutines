package it.matteopinna.myroutines.notifications.platform

import it.matteopinna.myroutines.core.lock.AppLockRepository
import it.matteopinna.myroutines.core.lock.LockScreenPrivacy
import it.matteopinna.myroutines.notifications.engine.NotificationPoster
import org.koin.dsl.module

/** [screenLocked] says whether the Windows session is locked right now. */
fun desktopNotificationsModule(screenLocked: () -> Boolean = { false }) =
    module {
        single { LockScreenPrivacy { screenLocked() && get<AppLockRepository>().current().enabled } }
        single { DesktopNotificationPoster(get()) }
        single<NotificationPoster> { get<DesktopNotificationPoster>() }
    }
