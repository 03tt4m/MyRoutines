package it.matteopinna.myroutines.sync.di

import it.matteopinna.myroutines.sync.auth.DpapiSessionStore
import it.matteopinna.myroutines.sync.auth.SessionStore
import it.matteopinna.myroutines.sync.calendar.CalendarConsent
import it.matteopinna.myroutines.sync.calendar.CalendarTokens
import it.matteopinna.myroutines.sync.calendar.DesktopCalendarTokens
import it.matteopinna.myroutines.sync.config.DeviceDescription
import org.koin.dsl.binds
import org.koin.dsl.module
import java.io.File
import java.net.InetAddress

fun desktopSyncModule(dataDirectory: File) =
    module {
        single<SessionStore> { DpapiSessionStore(File(dataDirectory, "session.bin")) }
        single {
            DesktopCalendarTokens(get(), get(), DpapiSessionStore(File(dataDirectory, "calendar.bin")), get())
        } binds arrayOf(CalendarTokens::class, CalendarConsent::class)
        single {
            val name =
                System.getenv("COMPUTERNAME")
                    ?: runCatching { InetAddress.getLocalHost().hostName }.getOrNull()
                    ?: "PC"
            DeviceDescription(name = name, platform = System.getProperty("os.name").orEmpty())
        }
    }
