package it.matteopinna.myroutines.android.widget

import android.app.PendingIntent
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import it.matteopinna.myroutines.android.R
import it.matteopinna.myroutines.android.quick.QuickIntents
import it.matteopinna.myroutines.core.routine.RoutinePlanCandidate
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val MINUTES_PER_HOUR = 60

private class ListRow(
    val title: String,
    val detail: String,
)

/** The widgets that are a titled list: today's routines and what comes next in the calendar. */
internal object ListWidgets {
    fun routines(context: Context, routines: List<RoutinePlanCandidate>, rows: Int): RemoteViews =
        views(
            context,
            title = R.string.widget_routines_title,
            empty = R.string.widget_routines_empty,
            open = QuickIntents.openSection(context, QuickIntents.SECTION_ROUTINES),
            rows = routines.take(rows).map { ListRow(it.title, routineDetail(context, it)) },
        )

    fun calendar(context: Context, ahead: Ahead, rows: Int): RemoteViews =
        views(
            context,
            title = R.string.widget_calendar_title,
            empty = R.string.widget_calendar_empty,
            open = QuickIntents.openSection(context, QuickIntents.SECTION_CALENDAR),
            rows = ahead.events.take(rows).map { ListRow(it.title, eventDetail(context, it, ahead.today)) },
        )

    private fun routineDetail(context: Context, routine: RoutinePlanCandidate): String {
        if (routine.activeRunId != null) return context.getString(R.string.widget_routine_running)
        if (routine.doneOnDay) return context.getString(R.string.widget_routine_done)
        val minute = routine.preferredMinute ?: return ""
        return "%02d:%02d".format(Locale.ITALY, minute / MINUTES_PER_HOUR, minute % MINUTES_PER_HOUR)
    }

    private fun eventDetail(context: Context, item: CalendarItem, today: LocalDate): String {
        val day =
            if (item.start.date <= today) {
                context.getString(R.string.widget_calendar_today)
            } else {
                DateTimeFormatter.ofPattern("EEE d", Locale.ITALY).format(item.start.date.toJavaLocalDate())
            }
        return if (item.allDay) day else "$day ${item.start.time.toString().take(TIME_LENGTH)}"
    }

    private fun views(context: Context, title: Int, empty: Int, open: PendingIntent, rows: List<ListRow>): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_list)
        views.setOnClickPendingIntent(R.id.widget_root, open)
        views.setTextViewText(R.id.list_title, context.getString(title))
        views.setTextViewText(R.id.list_empty, context.getString(empty))
        views.setViewVisibility(R.id.list_empty, if (rows.isEmpty()) View.VISIBLE else View.GONE)
        views.removeAllViews(R.id.list_rows)
        for (row in rows) {
            val line = RemoteViews(context.packageName, R.layout.widget_list_row)
            line.setTextViewText(R.id.row_title, row.title)
            line.setTextViewText(R.id.row_detail, row.detail)
            views.addView(R.id.list_rows, line)
        }
        return views
    }

    private const val TIME_LENGTH = 5
}
