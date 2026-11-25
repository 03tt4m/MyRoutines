package it.matteopinna.myroutines.core.di

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.id.UuidV7Generator
import it.matteopinna.myroutines.core.logging.ConsoleLogger
import it.matteopinna.myroutines.core.logging.Logger
import org.koin.dsl.module
import kotlin.time.Clock

val coreModule =
    module {
        single<Clock> { Clock.System }
        single<IdGenerator> { UuidV7Generator(get()) }
        single<Logger> { ConsoleLogger() }
        single { AppDispatchers.platform() }
    }
