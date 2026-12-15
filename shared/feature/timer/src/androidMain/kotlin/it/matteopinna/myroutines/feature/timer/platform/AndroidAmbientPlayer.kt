package it.matteopinna.myroutines.feature.timer.platform

import android.content.Context
import android.content.Intent
import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.feature.timer.domain.AmbientChoice
import it.matteopinna.myroutines.feature.timer.domain.AmbientPlayer

/**
 * Plays through [AmbientService], so the sound goes on with the screen off. Android lets a service start only
 * while the app is visible: a timer started from a widget stays quiet until the app is opened.
 */
class AndroidAmbientPlayer(
    private val context: Context,
    private val logger: Logger,
) : AmbientPlayer {
    override fun play(choice: AmbientChoice) {
        AmbientService.wanted = choice
        AmbientService.starting.incrementAndGet()
        try {
            context.startForegroundService(Intent(context, AmbientService::class.java))
        } catch (error: IllegalStateException) {
            AmbientService.starting.decrementAndGet()
            logger.warn("Ambient", "Cannot start in the background: ${error.message}")
        }
    }

    /**
     * Only a service that already called startForeground is stopped from here. One still starting reads
     * [AmbientService.wanted] as soon as it does, and stops itself.
     */
    override fun stop() {
        AmbientService.wanted = null
        if (AmbientService.foreground && AmbientService.starting.get() == 0) {
            context.stopService(Intent(context, AmbientService::class.java))
        }
    }
}
