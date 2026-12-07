package it.matteopinna.myroutines.feature.timer.platform

import org.koin.dsl.module

fun androidTimerModule(config: AndroidTimerConfig) =
    module {
        single { AndroidTimerSurface(get(), config, get(), get(), get(), get()) }
        single<TimerSurface> { get<AndroidTimerSurface>() }
    }
