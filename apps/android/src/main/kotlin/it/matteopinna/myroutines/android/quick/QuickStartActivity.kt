package it.matteopinna.myroutines.android.quick

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.widget.Toast
import androidx.annotation.StringRes
import it.matteopinna.myroutines.android.R
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import org.koin.mp.KoinPlatform

/**
 * Launcher shortcuts must start an activity, so this one has no screen: it does the action, says
 * the result in a toast and closes. The ongoing notification then shows the timer.
 */
class QuickStartActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val context = applicationContext
        val presetId = intent.getStringExtra(QuickActionReceiver.EXTRA_PRESET_ID)
        val action = intent.action
        KoinPlatform.getKoin().get<QuickActions>().launch {
            val outcome =
                when (action) {
                    ACTION_TOGGLE_TIMER -> toggleTimer()
                    ACTION_START_FOCUS -> startFocus(presetId)
                    else -> return@launch
                }
            context.toast(outcome, if (action == ACTION_START_FOCUS) R.string.toast_focus_started else null)
        }
        finish()
    }

    companion object {
        const val ACTION_TOGGLE_TIMER = "it.matteopinna.myroutines.shortcut.TOGGLE_TIMER"
        const val ACTION_START_FOCUS = "it.matteopinna.myroutines.shortcut.START_FOCUS"

        fun focusIntent(context: Context, presetId: String): Intent =
            Intent(context, QuickStartActivity::class.java)
                .setAction(ACTION_START_FOCUS)
                .putExtra(QuickActionReceiver.EXTRA_PRESET_ID, presetId)
    }
}

/** Failures the person can act on get a sentence; successes stay silent unless [successText] is given. */
internal fun Context.toast(outcome: Outcome<*>, successText: Int? = null) {
    val text =
        when {
            outcome is Outcome.Failure && outcome.error is AppError.Conflict -> R.string.toast_timer_busy
            outcome is Outcome.Failure -> R.string.toast_failed
            else -> successText
        } ?: return
    toast(text)
}

internal fun Context.toast(
    @StringRes text: Int,
) {
    Handler(mainLooper).post { Toast.makeText(this, text, Toast.LENGTH_SHORT).show() }
}
