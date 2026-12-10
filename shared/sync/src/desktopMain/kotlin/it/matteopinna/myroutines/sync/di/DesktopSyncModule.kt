package it.matteopinna.myroutines.sync.di

import it.matteopinna.myroutines.core.travel.PlaceSearch
import it.matteopinna.myroutines.core.travel.TravelTimes
import it.matteopinna.myroutines.sync.auth.DpapiSessionStore
import it.matteopinna.myroutines.sync.auth.SessionStore
import it.matteopinna.myroutines.sync.calendar.CalendarConsent
import it.matteopinna.myroutines.sync.calendar.CalendarTokens
import it.matteopinna.myroutines.sync.calendar.DesktopDriveTokens
import it.matteopinna.myroutines.sync.calendar.DesktopGoogleTokens
import it.matteopinna.myroutines.sync.calendar.DesktopTasksTokens
import it.matteopinna.myroutines.sync.config.DeviceDescription
import it.matteopinna.myroutines.sync.config.SyncConfig
import it.matteopinna.myroutines.sync.drive.DriveConsent
import it.matteopinna.myroutines.sync.drive.DriveTokens
import it.matteopinna.myroutines.sync.tasks.TasksConsent
import it.matteopinna.myroutines.sync.tasks.TasksTokens
import it.matteopinna.myroutines.sync.travel.MapServices
import org.koin.dsl.binds
import org.koin.dsl.module
import java.io.File
import java.net.InetAddress

fun desktopSyncModule(dataDirectory: File) =
    module {
        single<SessionStore> { DpapiSessionStore(File(dataDirectory, "session.bin")) }
        single {
            val store = DpapiSessionStore(File(dataDirectory, "travel.bin"))
            MapServices(get(), store, get<SyncConfig>())
        }
        single<TravelTimes> { get<MapServices>() }
        single<PlaceSearch> { get<MapServices>() }
        single {
            DesktopGoogleTokens(get(), get(), DpapiSessionStore(File(dataDirectory, "calendar.bin")), get())
        } binds arrayOf(CalendarTokens::class, CalendarConsent::class)
        single {
            DesktopDriveTokens(get(), get(), DpapiSessionStore(File(dataDirectory, "drive.bin")), get())
        } binds arrayOf(DriveTokens::class, DriveConsent::class)
        single {
            DesktopTasksTokens(get(), get(), DpapiSessionStore(File(dataDirectory, "tasks.bin")), get())
        } binds arrayOf(TasksTokens::class, TasksConsent::class)
        single {
            val name =
                System.getenv("COMPUTERNAME")
                    ?: runCatching { InetAddress.getLocalHost().hostName }.getOrNull()
                    ?: "PC"
            DeviceDescription(name = name, platform = System.getProperty("os.name").orEmpty())
        }
    }
