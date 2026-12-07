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
        val intent =
            Intent(context, AmbientService::class.java)
                .putExtra(AmbientService.EXTRA_SOUND, choice.sound.name)
                .putExtra(AmbientService.EXTRA_VOLUME, choice.volumePercent)
        try {
            context.startForegroundService(intent)
        } catch (error: IllegalStateException) {
            logger.warn("Ambient", "Cannot start in the background: ${error.message}")
        }
    }

    override fun stop() {
        context.stopService(Intent(context, AmbientService::class.java))
    }
}
