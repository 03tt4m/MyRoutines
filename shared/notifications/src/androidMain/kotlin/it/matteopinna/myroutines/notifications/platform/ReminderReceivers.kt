package it.matteopinna.myroutines.notifications.platform

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import it.matteopinna.myroutines.notifications.engine.NotificationActions
import it.matteopinna.myroutines.notifications.engine.ReminderSupervisor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform

/** Runs [block] off the main thread and keeps the receiver alive until it is done. */
private fun BroadcastReceiver.work(block: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try {
            block()
        } finally {
            pending.finish()
        }
    }
}

/**
 * The engine's alarm, and the moments alarms are lost or times move: reboot, app update, clock or
 * time zone change. One pass delivers what is due and sets the next alarm.
 */
class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val supervisor = KoinPlatform.getKoin().get<ReminderSupervisor>()
        work { supervisor.runOnce() }
    }

    companion object {
        const val WAKE = "it.matteopinna.myroutines.reminders.WAKE"
    }
}

/** Buttons of a reminder notification, and its dismissal (it counts as read). */
class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(EXTRA_ENTRY_ID) ?: return
        val koin = KoinPlatform.getKoin()
        val actions = koin.get<NotificationActions>()
        work {
            when (intent.action) {
                COMPLETE -> actions.complete(id)
                SNOOZE -> actions.snooze(id)
                READ -> actions.markRead(id)
            }
            // The process may die right after: set the alarm for a snooze now, not on the next change.
            koin.get<ReminderSupervisor>().runOnce()
        }
    }

    companion object {
        const val EXTRA_ENTRY_ID = "entry_id"
        const val COMPLETE = "it.matteopinna.myroutines.reminders.COMPLETE"
        const val SNOOZE = "it.matteopinna.myroutines.reminders.SNOOZE"
        const val READ = "it.matteopinna.myroutines.reminders.READ"
    }
}
