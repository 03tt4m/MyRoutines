package it.matteopinna.myroutines.android.quick

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import it.matteopinna.myroutines.android.MainActivity
import it.matteopinna.myroutines.feature.tasks.domain.InboxSource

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

    /**
     * Opens the app on the Tasks section. The extra is read by [MainActivity], which turns it into a
     * navigation request; the data URI keeps it distinct from a plain open.
     */
    fun openTasks(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            REQUEST_TASKS,
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_OPEN_SECTION, SECTION_TASKS)
                .setData(Uri.parse("myroutines://section/$SECTION_TASKS"))
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            FLAGS,
        )

    fun capture(context: Context, source: InboxSource): PendingIntent =
        PendingIntent.getActivity(
            context,
            REQUEST_CAPTURE,
            Intent(context, CaptureActivity::class.java)
                .putExtra(CaptureActivity.EXTRA_SOURCE, source.storedValue)
                .setData(Uri.parse("myroutines://capture/${source.storedValue}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            FLAGS,
        )

    private const val REQUEST_OPEN = 1
    private const val REQUEST_CAPTURE = 2
    private const val REQUEST_TASKS = 3

    /** Extra of the activity intent: the section the app should open on. */
    const val EXTRA_OPEN_SECTION = "it.matteopinna.myroutines.android.OPEN_SECTION"

    /** Value of [EXTRA_OPEN_SECTION] that opens the Tasks section. */
    const val SECTION_TASKS = "tasks"
}
