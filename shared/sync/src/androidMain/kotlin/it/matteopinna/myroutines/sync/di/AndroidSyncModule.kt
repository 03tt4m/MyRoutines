package it.matteopinna.myroutines.sync.di

import android.os.Build
import it.matteopinna.myroutines.core.travel.PlaceSearch
import it.matteopinna.myroutines.core.travel.TravelTimes
import it.matteopinna.myroutines.sync.auth.KeystoreSessionStore
import it.matteopinna.myroutines.sync.auth.SessionStore
import it.matteopinna.myroutines.sync.background.CalendarScheduler
import it.matteopinna.myroutines.sync.background.SyncScheduler
import it.matteopinna.myroutines.sync.background.TasksScheduler
import it.matteopinna.myroutines.sync.calendar.AndroidGoogleTokens
import it.matteopinna.myroutines.sync.calendar.CalendarTokens
import it.matteopinna.myroutines.sync.config.DeviceDescription
import it.matteopinna.myroutines.sync.config.SyncConfig
import it.matteopinna.myroutines.sync.drive.DRIVE_SCOPES
import it.matteopinna.myroutines.sync.drive.DriveTokens
import it.matteopinna.myroutines.sync.tasks.TASKS_SCOPES
import it.matteopinna.myroutines.sync.tasks.TasksTokens
import it.matteopinna.myroutines.sync.travel.MapServices
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val androidSyncModule =
    module {
        single<SessionStore> { KeystoreSessionStore(androidContext()) }
        single {
            val store = KeystoreSessionStore(androidContext(), "travel_key")
            MapServices(get(), store, get<SyncConfig>())
        }
        single<TravelTimes> { get<MapServices>() }
        single<PlaceSearch> { get<MapServices>() }
        single<CalendarTokens> { AndroidGoogleTokens(androidContext()) }
        single<DriveTokens> { AndroidGoogleTokens(androidContext(), DRIVE_SCOPES) }
        single<TasksTokens> { AndroidGoogleTokens(androidContext(), TASKS_SCOPES) }
        single { TasksScheduler(androidContext(), get(), get()) }
        single { SyncScheduler(androidContext(), get(), get(), get()) }
        single { CalendarScheduler(androidContext(), get(), get(), get()) }
        single {
            val maker = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
            val model =
                if (Build.MODEL.startsWith(
                        Build.MANUFACTURER,
                        ignoreCase = true,
                    )
                ) {
                    Build.MODEL
                } else {
                    "$maker ${Build.MODEL}"
                }
            DeviceDescription(name = model, platform = "Android ${Build.VERSION.RELEASE}")
        }
    }
