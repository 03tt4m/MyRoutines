package it.matteopinna.myroutines.notifications.platform

import it.matteopinna.myroutines.core.lock.AppLockRepository
import it.matteopinna.myroutines.core.lock.LockScreenPrivacy
import it.matteopinna.myroutines.notifications.engine.NotificationPoster
import org.koin.dsl.module

fun androidNotificationsModule(config: AndroidNotificationsConfig) =
    module {
        single<NotificationPoster> { AndroidNotificationPoster(get(), config, get(), get()) }
        single { LockScreenPrivacy { get<AppLockRepository>().current().enabled } }
    }
