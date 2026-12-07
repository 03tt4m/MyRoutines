package it.matteopinna.myroutines.android.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.todayAgenda
import it.matteopinna.myroutines.feature.timer.domain.TimerRepository
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.domain.alertPoints
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.plus
import org.koin.mp.KoinPlatform
import kotlin.time.Clock

/** The home screen widgets: Today, timer, capture, routines and calendar. */
class TodayWidgetProvider : QuickWidgetProvider()

class TimerWidgetProvider : QuickWidgetProvider()

class CaptureWidgetProvider : QuickWidgetProvider()

class RoutinesWidgetProvider : QuickWidgetProvider()

class CalendarWidgetProvider : QuickWidgetProvider()

/** Any system update (period, resize, reboot) redraws every widget from the repositories. */
abstract class QuickWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) = refresh()

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) = refresh()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KoinPlatform.getKoin().get<WidgetOptions>().forget(appWidgetIds)
    }

    private fun refresh() {
        val pending = goAsync()
        KoinPlatform.getKoin().get<WidgetRefresher>().refreshOnce { pending.finish() }
    }
}

/**
 * Draws the widgets. While the process lives it follows the database, so a task completed in the app or
 * a timer paused from the notification shows up at once; the periodic update covers the rest.
 */
class WidgetRefresher(
    private val context: Context,
    private val tasks: TaskRepository,
    private val timer: TimerRepository,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val dayAhead: DayAhead,
    private val scope: CoroutineScope,
    private val options: WidgetOptions,
) {
    private val manager = AppWidgetManager.getInstance(context)

    fun follow(): Job =
        scope.launch {
            launch { dayAhead.observe().collect(::drawAhead) }
            combine(tasks.observeTopLevel(), activeWithPhases(), ::Snapshot).collect { draw(it) }
        }

    /**
     * The active timer, again at every change of phase and at its target: those moments change nothing in the
     * database, but the widget shows the phase and counts down to the end of it.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun activeWithPhases(): Flow<TimerSession?> =
        timer.observeActive().transformLatest { session ->
            emit(session)
            session?.alertPoints(clock.now())?.forEach { point ->
                val wait = point.at - clock.now()
                if (wait.isPositive()) delay(wait)
                emit(session)
            }
        }

    fun refreshOnce(onDone: () -> Unit) {
        scope.launch {
            try {
                draw(Snapshot(tasks.observeTopLevel().first(), timer.observeActive().first()))
                if (idsOf<RoutinesWidgetProvider>().isNotEmpty() || idsOf<CalendarWidgetProvider>().isNotEmpty()) {
                    drawAhead(dayAhead.observe().first())
                }
            } finally {
                onDone()
            }
        }
    }

    private class Snapshot(
        val tasks: List<Task>,
        val timer: TimerSession?,
    )

    private suspend fun draw(snapshot: Snapshot) {
        val now = clock.now()
        val today = clock.today(zones.current())
        for (id in idsOf<TodayWidgetProvider>()) {
            val agenda = todayAgenda(snapshot.tasks, today, options.agendaFilter(id))
            manager.updateAppWidget(id, TodayWidget.views(context, agenda, rowsFor(id)))
        }
        for (id in idsOf<TimerWidgetProvider>()) {
            val preset = options.timerPreset(id)
            manager.updateAppWidget(id, TimerWidget.views(context, snapshot.timer, now, zones.current(), preset))
        }
        val captureIds = idsOf<CaptureWidgetProvider>()
        if (captureIds.isNotEmpty()) manager.updateAppWidget(captureIds, CaptureWidget.views(context))
    }

    private fun drawAhead(ahead: Ahead) {
        for (id in idsOf<RoutinesWidgetProvider>()) {
            val showDone = options.showDoneRoutines(id)
            val routines = ahead.routines.filter { showDone || !it.doneOnDay }
            manager.updateAppWidget(id, ListWidgets.routines(context, routines, rowsFor(id)))
        }
        for (id in idsOf<CalendarWidgetProvider>()) {
            val last = ahead.today.plus(DatePeriod(days = options.calendarDays(id) - 1))
            val near = ahead.copy(events = ahead.events.filter { it.start.date <= last })
            manager.updateAppWidget(id, ListWidgets.calendar(context, near, rowsFor(id)))
        }
    }

    private inline fun <reified T : AppWidgetProvider> idsOf(): IntArray =
        manager.getAppWidgetIds(ComponentName(context, T::class.java))

    /** One row is about 36dp; the header and the margins take the rest. */
    private fun rowsFor(widgetId: Int): Int {
        val height = manager.getAppWidgetOptions(widgetId).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
        return ((height - HEADER_DP) / ROW_DP).coerceIn(1, MAX_ROWS)
    }

    private companion object {
        const val HEADER_DP = 72
        const val ROW_DP = 36
    }
}
