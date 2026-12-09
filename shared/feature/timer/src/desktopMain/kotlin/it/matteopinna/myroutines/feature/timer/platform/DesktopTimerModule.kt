package it.matteopinna.myroutines.feature.timer.platform

import it.matteopinna.myroutines.feature.timer.domain.AmbientPlayer
import it.matteopinna.myroutines.feature.timer.domain.TimerSoundPlayer
import org.koin.dsl.module
import java.io.File

fun desktopTimerModule(dataDirectory: File) =
    module {
        single { DesktopTimerSurface(get(), get(), get(), get(), get(), get(), get()) }
        single<TimerSoundPlayer> { DesktopTimerSoundPlayer(dataDirectory) }
        single<AmbientPlayer> { DesktopAmbientPlayer() }
        single<TimerSurface> { get<DesktopTimerSurface>() }
    }
