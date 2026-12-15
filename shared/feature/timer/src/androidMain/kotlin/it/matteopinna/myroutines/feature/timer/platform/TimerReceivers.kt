package it.matteopinna.myroutines.feature.timer.platform

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.core.logging.failureHandler
import it.matteopinna.myroutines.feature.timer.domain.SoundProfile
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform
import kotlin.time.Clock

/**
 * Runs [block] off the main thread and keeps the receiver alive until it is done. A failure goes to the log:
 * an alarm that fires with the app closed must not end in "the app has stopped".
 */
private fun BroadcastReceiver.work(block: suspend () -> Unit) {
    val pending = goAsync()
    val failures = KoinPlatform.getKoin().get<Logger>().failureHandler("Timer")
    CoroutineScope(Dispatchers.IO + failures).launch {
        try {
            block()
        } finally {
            pending.finish()
        }
    }
}

/** The target is reached: end self-ending timers and alert the user, even if the app was closed. */
class TimerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val koin = KoinPlatform.getKoin()
        val kind = intent.getStringExtra(EXTRA_KIND)?.let(TimerKind::fromStorage) ?: return
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val minutes = intent.getLongExtra(EXTRA_TARGET_MINUTES, 0)
        val sound = SoundProfile.fromStorage(intent.getStringExtra(EXTRA_SOUND))
        val rounds = intent.getIntExtra(EXTRA_ROUNDS, 0)
        work {
            val timer = koin.get<TimerRepository>()
            val surface = koin.get<AndroidTimerSurface>()
            val now = koin.get<Clock>().now()
            timer.settle(now)
            // A plan still running has reached a change of phase; an ended one has reached its end.
            val active = timer.observeActive().first()
            val phase = active?.takeIf { it.kind == kind }?.planPositionAt(now)
            val playHere = surface.alert(TimerAlertRequest(kind, title, minutes, sound, rounds, phase))
            // A Pomodoro past its target keeps running (overtime) and a plan has a next phase: redraw them.
            surface.show(active)
            // Last, so that a long sound never delays the next alarm.
            // Writing it tells the other devices that this moment has passed, so their backup does not sound.
            active?.let { timer.markAlerted(it.id, now) }
            if (playHere) koin.get<TimerAlertSound>().play(sound)
        }
    }

    companion object {
        const val EXTRA_KIND = "kind"
        const val EXTRA_TITLE = "title"
        const val EXTRA_TARGET_MINUTES = "target_minutes"
        const val EXTRA_SOUND = "sound"
        const val EXTRA_ROUNDS = "rounds"
    }
}

/** Buttons of the ongoing notification. */
class TimerActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(EXTRA_SESSION_ID) ?: return
        val timer = KoinPlatform.getKoin().get<TimerRepository>()
        work {
            when (intent.action) {
                PAUSE -> timer.pause(id)
                RESUME -> timer.resume(id)
                FINISH -> timer.finish(id)
                START_BREAK -> timer.startBreak(id)
            }
        }
    }

    companion object {
        const val EXTRA_SESSION_ID = "session_id"
        const val PAUSE = "it.matteopinna.myroutines.timer.PAUSE"
        const val RESUME = "it.matteopinna.myroutines.timer.RESUME"
        const val FINISH = "it.matteopinna.myroutines.timer.FINISH"
        const val START_BREAK = "it.matteopinna.myroutines.timer.START_BREAK"
    }
}

/**
 * After a reboot or an update the notification and the alarm are gone. Starting the process is enough:
 * the Application starts the supervisor, which settles the timer and shows it again.
 */
class TimerRestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        KoinPlatform.getKoin().get<TimerSupervisor>().start()
    }
}
