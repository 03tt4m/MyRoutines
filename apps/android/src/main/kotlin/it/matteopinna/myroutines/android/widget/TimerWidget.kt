package it.matteopinna.myroutines.android.widget

import android.content.Context
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import it.matteopinna.myroutines.android.R
import it.matteopinna.myroutines.android.quick.QuickActionReceiver
import it.matteopinna.myroutines.android.quick.QuickIntents
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.platform.TimerTexts
import kotlinx.datetime.TimeZone
import kotlin.time.Duration
import kotlin.time.Instant

internal object TimerWidget {
    suspend fun views(
        context: Context,
        session: TimerSession?,
        now: Instant,
        zone: TimeZone,
        presetId: String?,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_timer)
        views.setOnClickPendingIntent(R.id.widget_root, QuickIntents.openApp(context))
        if (session == null) {
            idle(context, views, presetId)
        } else {
            active(context, views, session, now, zone)
        }
        return views
    }

    private fun idle(context: Context, views: RemoteViews, presetId: String?) {
        views.setTextViewText(R.id.timer_title, context.getString(R.string.widget_timer_idle))
        views.setViewVisibility(R.id.timer_clock, View.GONE)
        views.setTextViewText(R.id.timer_status, context.getString(R.string.widget_timer_idle_hint))
        views.setTextViewText(R.id.timer_primary, context.getString(R.string.widget_timer_start_focus))
        views.setTextViewText(R.id.timer_secondary, context.getString(R.string.widget_timer_start_stopwatch))
        views.setOnClickPendingIntent(
            R.id.timer_primary,
            QuickIntents.broadcast(
                context,
                QuickActionReceiver.START_FOCUS,
                QuickActionReceiver.EXTRA_PRESET_ID,
                presetId,
            ),
        )
        views.setOnClickPendingIntent(
            R.id.timer_secondary,
            QuickIntents.broadcast(context, QuickActionReceiver.TOGGLE_TIMER),
        )
    }

    private suspend fun active(
        context: Context,
        views: RemoteViews,
        session: TimerSession,
        now: Instant,
        zone: TimeZone,
    ) {
        views.setTextViewText(R.id.timer_title, TimerTexts.headline(session, now))
        views.setTextViewText(R.id.timer_status, TimerTexts.status(session, now, zone))
        views.setViewVisibility(R.id.timer_clock, View.VISIBLE)
        showClock(views, session, now)
        val primary = if (session.isPaused) R.string.widget_timer_resume else R.string.widget_timer_pause
        views.setTextViewText(R.id.timer_primary, context.getString(primary))
        views.setTextViewText(R.id.timer_secondary, context.getString(R.string.widget_timer_stop))
        views.setOnClickPendingIntent(
            R.id.timer_primary,
            QuickIntents.broadcast(context, QuickActionReceiver.TOGGLE_TIMER),
        )
        views.setOnClickPendingIntent(
            R.id.timer_secondary,
            QuickIntents.broadcast(context, QuickActionReceiver.FINISH_TIMER),
        )
    }

    /**
     * The system chronometer draws the seconds, so the widget is not redrawn every second. With a target
     * it counts down to it (and on into overtime); without one it counts the time spent.
     */
    private fun showClock(views: RemoteViews, session: TimerSession, now: Instant) {
        val remaining = session.remainingAt(now)
        val countDown = remaining != null
        val offset: Duration = if (remaining != null) remaining else -session.elapsedAt(now)
        val base = SystemClock.elapsedRealtime() + offset.inWholeMilliseconds
        views.setChronometerCountDown(R.id.timer_clock, countDown)
        views.setChronometer(R.id.timer_clock, base, null, !session.isPaused)
    }
}
