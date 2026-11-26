package it.matteopinna.myroutines.android.quick

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import it.matteopinna.myroutines.android.MainActivity

/** PendingIntents shared by widgets and tiles. */
internal object QuickIntents {
    private const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

    /**
     * Intents that differ only by their extras (one per task or preset) would be the same PendingIntent
     * for the system, so the extra value also goes in the data.
     */
    fun broadcast(
        context: Context,
        action: String,
        extraName: String? = null,
        extraValue: String? = null,
    ): PendingIntent {
        val intent = Intent(context, QuickActionReceiver::class.java).setAction(action)
        if (extraName != null && extraValue != null) {
            intent.putExtra(extraName, extraValue).setData(Uri.parse("myroutines://$action/$extraValue"))
        }
        return PendingIntent.getBroadcast(context, 0, intent, FLAGS)
    }

    fun openApp(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            REQUEST_OPEN,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            FLAGS,
        )

    fun capture(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            REQUEST_CAPTURE,
            Intent(context, CaptureActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            FLAGS,
        )

    private const val REQUEST_OPEN = 1
    private const val REQUEST_CAPTURE = 2
}
