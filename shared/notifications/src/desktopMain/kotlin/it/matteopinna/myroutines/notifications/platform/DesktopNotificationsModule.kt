package it.matteopinna.myroutines.notifications.platform

import it.matteopinna.myroutines.notifications.engine.NotificationPoster
import org.koin.dsl.module

fun desktopNotificationsModule() =
    module {
        single { DesktopNotificationPoster() }
        single<NotificationPoster> { get<DesktopNotificationPoster>() }
    }
