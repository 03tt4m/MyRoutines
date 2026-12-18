package it.matteopinna.myroutines.notifications.engine

import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.core.logging.failureHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Lives as long as the process, like the timer supervisor. Plans again whenever something changes,
 * waits for the next reminder and asks the platform for a wake-up in case the process dies first.
 */
class ReminderSupervisor(
    private val engine: ReminderEngine,
    private val poster: NotificationPoster,
    private val clock: Clock,
    private val logger: Logger,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default + logger.failureHandler("Reminders"))
    private var started = false

    @OptIn(FlowPreview::class)
    fun start() {
        if (started) return
        started = true
        scope.launch {
            engine.observeInputs().debounce(DEBOUNCE).collectLatest {
                while (true) {
                    val next = runOnce() ?: break
                    val wait = next - clock.now()
                    delay(maxOf(wait, MIN_WAIT))
                }
            }
        }
    }

    /**
     * One pass: deliver, post, schedule the next wake-up. Not cancellable once started, so a stored
     * notification always reaches the system too. Returns when the next pass is due.
     */
    suspend fun runOnce(): Instant? =
        withContext(NonCancellable) {
            runCatching {
                val tick = engine.tick()
                tick.withdrawn.forEach { poster.cancel(it) }
                if (tick.delivered.isNotEmpty()) poster.post(tick.delivered)
                poster.scheduleWake(tick.nextAt)
                tick.nextAt
            }.getOrElse { error ->
                logger.error("ReminderSupervisor", "Reminder pass failed", error)
                // Without a next alarm a failed pass would end the reminders until the app is opened again.
                (clock.now() + RETRY).also { retryAt -> runCatching { poster.scheduleWake(retryAt) } }
            }
        }

    private companion object {
        val DEBOUNCE = 300.milliseconds
        val MIN_WAIT = 1.seconds
        val RETRY = 5.minutes
    }
}
