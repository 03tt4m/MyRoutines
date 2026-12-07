package it.matteopinna.myroutines.feature.timer.platform

import org.koin.dsl.module

fun desktopTimerModule() =
    module {
        single { DesktopTimerSurface(get(), get(), get()) }
        single<TimerSurface> { get<DesktopTimerSurface>() }
    }
