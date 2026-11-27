package it.matteopinna.myroutines.sync.di

import android.os.Build
import it.matteopinna.myroutines.sync.auth.KeystoreSessionStore
import it.matteopinna.myroutines.sync.auth.SessionStore
import it.matteopinna.myroutines.sync.background.CalendarScheduler
import it.matteopinna.myroutines.sync.background.SyncScheduler
import it.matteopinna.myroutines.sync.calendar.AndroidCalendarTokens
import it.matteopinna.myroutines.sync.calendar.CalendarTokens
import it.matteopinna.myroutines.sync.config.DeviceDescription
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val androidSyncModule =
    module {
        single<SessionStore> { KeystoreSessionStore(androidContext()) }
        single<CalendarTokens> { AndroidCalendarTokens(androidContext()) }
        single { SyncScheduler(androidContext(), get(), get()) }
        single { CalendarScheduler(androidContext(), get(), get()) }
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
