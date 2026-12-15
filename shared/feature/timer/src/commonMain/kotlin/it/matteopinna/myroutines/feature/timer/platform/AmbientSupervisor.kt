package it.matteopinna.myroutines.feature.timer.platform

import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.core.logging.failureHandler
import it.matteopinna.myroutines.feature.timer.domain.AmbientPlayer
import it.matteopinna.myroutines.feature.timer.domain.AmbientSettings
import it.matteopinna.myroutines.feature.timer.domain.TimerRepository
import it.matteopinna.myroutines.feature.timer.domain.ambientFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** Lives as long as the process: starts and stops the ambient sound with the timer. */
class AmbientSupervisor(
    private val timer: TimerRepository,
    private val settings: AmbientSettings,
    private val player: AmbientPlayer,
    logger: Logger,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default + logger.failureHandler("Ambient"))
    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch {
            combine(timer.observeActive(), settings.observe(), ::ambientFor)
                .distinctUntilChanged()
                .collect { choice -> if (choice == null) player.stop() else player.play(choice) }
        }
    }
}
