package it.matteopinna.myroutines.notifications.platform

import android.app.NotificationManager
import android.content.Context

/**
 * Do Not Disturb while the timer runs, if the user turned it on and gave the access. From Android 15 the
 * filter set by an app is a rule of its own, so turning it off leaves the user's own Do Not Disturb alone.
 */
class TimerDoNotDisturb(
    context: Context,
) {
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val preferences = context.getSharedPreferences("do_not_disturb", Context.MODE_PRIVATE)

    val hasAccess: Boolean get() = notifications.isNotificationPolicyAccessGranted

    var enabled: Boolean
        get() = preferences.getBoolean(ENABLED, false)
        set(value) {
            preferences.edit().putBoolean(ENABLED, value).apply()
            if (!value) apply(working = false)
        }

    /** [working]: a timer is running and it is not a break. */
    fun apply(working: Boolean) {
        val wanted = working && enabled
        val active = preferences.getBoolean(ACTIVE, false)
        if (wanted == active || !hasAccess) return
        notifications.setInterruptionFilter(
            if (wanted) {
                NotificationManager.INTERRUPTION_FILTER_PRIORITY
            } else {
                NotificationManager.INTERRUPTION_FILTER_ALL
            },
        )
        preferences.edit().putBoolean(ACTIVE, wanted).apply()
    }

    private companion object {
        const val ENABLED = "enabled"
        const val ACTIVE = "active"
    }
}
