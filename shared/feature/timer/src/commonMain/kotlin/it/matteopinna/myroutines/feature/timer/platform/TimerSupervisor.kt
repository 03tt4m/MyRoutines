package it.matteopinna.myroutines.feature.timer.platform

import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.core.logging.failureHandler
import it.matteopinna.myroutines.feature.timer.domain.TimerRepository
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.time.Clock

/** Where the active timer shows up outside the app window: Android notification, Windows tray. */
interface TimerSurface {
    /** Called on every change of the active timer, and with null when none is active. */
    suspend fun show(session: TimerSession?)
}

/**
 * Lives as long as the process. Ends self-ending timers at their target and keeps the platform
 * surface in sync, whatever screen is open.
 */
class TimerSupervisor(
    private val timer: TimerRepository,
    private val surface: TimerSurface,
    private val clock: Clock,
    private val logger: Logger,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default + logger.failureHandler("TimerSupervisor"))
    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch {
            timer.observeActive().collectLatest { session ->
                runCatching {
                    surface.show(
                        session,
                    )
                }.onFailure { logger.error("TimerSupervisor", "Timer surface failed", it) }
                val reachedAt = session?.targetReachedAt() ?: return@collectLatest
                val wait = reachedAt - clock.now()
                if (wait.isPositive()) delay(wait)
                timer.settle(clock.now())
            }
        }
    }
}
