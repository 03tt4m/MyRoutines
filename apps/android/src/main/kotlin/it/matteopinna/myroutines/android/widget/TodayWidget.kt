package it.matteopinna.myroutines.android.widget

import android.content.Context
import android.view.View
import android.widget.RemoteViews
import it.matteopinna.myroutines.android.R
import it.matteopinna.myroutines.android.quick.QuickActionReceiver
import it.matteopinna.myroutines.android.quick.QuickIntents
import it.matteopinna.myroutines.feature.tasks.domain.InboxSource
import it.matteopinna.myroutines.feature.tasks.domain.Task

internal object TodayWidget {
    fun views(context: Context, agenda: List<Task>, rows: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_today)
        views.setOnClickPendingIntent(R.id.widget_root, QuickIntents.openApp(context))
        views.setOnClickPendingIntent(R.id.today_add, QuickIntents.capture(context, InboxSource.ANDROID_WIDGET))
        views.setTextViewText(
            R.id.today_count,
            if (agenda.isEmpty()) "" else context.getString(R.string.widget_today_count, agenda.size),
        )
        views.removeAllViews(R.id.today_list)
        views.setViewVisibility(R.id.today_empty, if (agenda.isEmpty()) View.VISIBLE else View.GONE)
        for (task in agenda.take(rows)) {
            val row = RemoteViews(context.packageName, R.layout.widget_today_row)
            row.setTextViewText(R.id.row_title, task.title)
            row.setOnClickPendingIntent(
                R.id.row_check,
                QuickIntents.broadcast(
                    context,
                    QuickActionReceiver.COMPLETE_TASK,
                    QuickActionReceiver.EXTRA_TASK_ID,
                    task.id,
                ),
            )
            views.addView(R.id.today_list, row)
        }
        return views
    }
}

internal object CaptureWidget {
    fun views(context: Context): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_capture).apply {
            setOnClickPendingIntent(R.id.widget_root, QuickIntents.capture(context, InboxSource.ANDROID_WIDGET))
        }
}
