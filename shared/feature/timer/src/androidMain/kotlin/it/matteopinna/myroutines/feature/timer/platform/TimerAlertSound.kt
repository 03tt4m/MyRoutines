package it.matteopinna.myroutines.feature.timer.platform

import it.matteopinna.myroutines.feature.timer.domain.SoundProfile
import it.matteopinna.myroutines.feature.timer.domain.TimerSoundPlayer
import it.matteopinna.myroutines.feature.timer.domain.TimerVolume

/**
 * Who plays an alert: the notification channel with the system sound, or the app when a personal file or a
 * lower volume was chosen, which a channel cannot do.
 */
class TimerAlertSound(
    private val player: TimerSoundPlayer,
    private val volume: TimerVolume,
) {
    suspend fun playedByApp(profile: SoundProfile): Boolean =
        profile.plays && (volume.current() < TimerVolume.MAX || player.hasCustom())

    suspend fun play(profile: SoundProfile) = player.play(profile, volume.current())
}
