package it.matteopinna.myroutines.android.quick

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.koin.mp.KoinPlatform

/** Buttons on widgets. Not exported: only the app's own PendingIntents reach it. */
class QuickActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val actions = KoinPlatform.getKoin().get<QuickActions>()
        when (intent.action) {
            TOGGLE_TIMER -> actions.launch { toggleTimer() }
            FINISH_TIMER -> actions.launch { finishTimer() }
            START_FOCUS -> actions.launch { startFocus(intent.getStringExtra(EXTRA_PRESET_ID)) }
            COMPLETE_TASK -> intent.getStringExtra(EXTRA_TASK_ID)?.let { id -> actions.launch { completeTask(id) } }
        }
    }

    companion object {
        const val TOGGLE_TIMER = "it.matteopinna.myroutines.quick.TOGGLE_TIMER"
        const val FINISH_TIMER = "it.matteopinna.myroutines.quick.FINISH_TIMER"
        const val START_FOCUS = "it.matteopinna.myroutines.quick.START_FOCUS"
        const val COMPLETE_TASK = "it.matteopinna.myroutines.quick.COMPLETE_TASK"
        const val EXTRA_PRESET_ID = "preset_id"
        const val EXTRA_TASK_ID = "task_id"
    }
}
