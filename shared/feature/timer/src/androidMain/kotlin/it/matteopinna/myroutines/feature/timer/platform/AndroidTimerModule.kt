package it.matteopinna.myroutines.feature.timer.platform

import it.matteopinna.myroutines.feature.timer.domain.AmbientPlayer
import it.matteopinna.myroutines.feature.timer.domain.TimerSoundPlayer
import org.koin.dsl.module

fun androidTimerModule(config: AndroidTimerConfig) =
    module {
        single { AndroidTimerSurface(get(), config, get(), get(), get(), get(), get(), get(), get()) }
        single<TimerSoundPlayer> { AndroidTimerSoundPlayer(get()) }
        single<AmbientPlayer> { AndroidAmbientPlayer(get(), get()) }
        single { config }
        single { TimerAlertSound(get(), get()) }
        single<TimerSurface> { get<AndroidTimerSurface>() }
    }
