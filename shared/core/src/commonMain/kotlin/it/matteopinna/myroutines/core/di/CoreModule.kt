package it.matteopinna.myroutines.core.di

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.id.UuidV7Generator
import it.matteopinna.myroutines.core.lock.AppLockController
import it.matteopinna.myroutines.core.lock.AppLockRepository
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.core.time.ZoneProvider
import org.koin.dsl.module
import kotlin.time.Clock

/** The `Logger` is bound by each platform's database module, which knows where the log file lives. */
val coreModule =
    module {
        single<Clock> { Clock.System }
        single<ZoneProvider> { SystemZoneProvider }
        single<IdGenerator> { UuidV7Generator(get()) }
        single { AppDispatchers.platform() }
        single { AppLockRepository(get()) }
        single { AppLockController(get()) }
    }
