package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.CalendarLayer
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.toItems
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

private const val STOP_TIMEOUT_MS = 5_000L
private const val VIEW_KEY = "calendar.view"
private const val HIDDEN_KEY = "calendar.hidden"
private const val AGENDA_DAYS = 30
private const val MONTH_GRID_DAYS = 42
private const val TICK_MS = 30_000L

enum class CalendarView {
    DAY,
    THREE_DAYS,
    WEEK,
    MONTH,
    AGENDA,
}

data class CalendarUiState(
    val view: CalendarView,
    val anchor: LocalDate,
    val today: LocalDate,
    val now: LocalDateTime,
    val days: List<LocalDate>,
    val items: List<CalendarItem>,
    val hidden: Set<CalendarLayer>,
) {
    val from: LocalDate get() = days.first()
    val to: LocalDate get() = days.last()
}

/** Visible days for a view around [anchor]. Weeks start on Monday. */
internal fun visibleDays(view: CalendarView, anchor: LocalDate): List<LocalDate> {
    val (first, count) =
        when (view) {
            CalendarView.DAY -> {
                anchor to 1
            }

            CalendarView.THREE_DAYS -> {
                anchor to 3
            }

            CalendarView.WEEK -> {
                anchor.minus(anchor.dayOfWeek.ordinal, DateTimeUnit.DAY) to 7
            }

            CalendarView.MONTH -> {
                val firstOfMonth = LocalDate(anchor.year, anchor.month, 1)
                firstOfMonth.minus(firstOfMonth.dayOfWeek.ordinal, DateTimeUnit.DAY) to MONTH_GRID_DAYS
            }

            CalendarView.AGENDA -> {
                anchor to AGENDA_DAYS
            }
        }
    return List(count) { first.plus(it, DateTimeUnit.DAY) }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel(
    events: EventRepository,
    feed: CalendarFeed,
    google: GoogleEventRepository,
    planner: PlannerSource,
    private val settings: KeyValueStore,
    private val clock: Clock,
    private val zones: ZoneProvider,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    private val mover = EventMover(events, google, feed, planner, zones, queue, viewModelScope)
    private val view = MutableStateFlow<CalendarView?>(null)
    private val anchor = MutableStateFlow(clock.today(zones.current()))
    private val hidden = MutableStateFlow<Set<CalendarLayer>>(emptySet())
    private var defaultView: CalendarView? = null
    private var stored: CalendarView? = null
    private var loaded = false

    private val zone: TimeZone get() = zones.current()

    /** Ticks so the "now" line and today's highlight move on their own. */
    private val now: Flow<LocalDateTime> =
        flow {
            while (true) {
                emit(clock.now().toLocalDateTime(zone))
                delay(TICK_MS)
            }
        }.distinctUntilChanged { old, new -> old.hour == new.hour && old.minute == new.minute }

    private val days: Flow<List<LocalDate>> =
        combine(view.filterNotNull(), anchor) { view, anchor -> visibleDays(view, anchor) }.distinctUntilChanged()

    private val items: Flow<List<CalendarItem>> =
        days.flatMapLatest { days ->
            val from = days.first()
            val to = days.last()
            val currentZone = zone
            combine(
                events.observeBetween(from.minus(1, DateTimeUnit.DAY), to.plus(1, DateTimeUnit.DAY)).map { list ->
                    list.flatMap { it.toItems(from, to, currentZone) }
                },
                feed.observe(from, to, currentZone),
            ) { own, others -> (own + others).sortedWith(compareBy({ !it.allDay }, { it.start }, { it.title })) }
        }

    val state: StateFlow<CalendarUiState?> =
        combine(
            view.filterNotNull(),
            anchor,
            days,
            combine(items, hidden) { list, off -> list to off },
            now,
        ) { view, anchor, days, (list, off), now ->
            CalendarUiState(
                view = view,
                anchor = anchor,
                today = now.date,
                now = now,
                days = days,
                items = list.filter { it.type.layer !in off },
                hidden = off,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    init {
        viewModelScope.launch {
            stored =
                settings.observe(VIEW_KEY).first()?.let { value ->
                    CalendarView.entries.firstOrNull { it.name == value }
                }
            hidden.value =
                settings
                    .observe(HIDDEN_KEY)
                    .first()
                    .orEmpty()
                    .split(',')
                    .mapNotNullTo(mutableSetOf()) { value -> CalendarLayer.entries.firstOrNull { it.name == value } }
            loaded = true
            applyStartView()
        }
    }

    /** Drag, keyboard or screen-reader move of an event or block. */
    fun moveItem(item: CalendarItem, days: Int, minutes: Int) = mover.move(item, days, minutes)

    /** The view to start with when the user never chose one: it depends on the window width. */
    fun setDefaultView(view: CalendarView) {
        defaultView = view
        applyStartView()
    }

    private fun applyStartView() {
        if (!loaded || view.value != null) return
        view.value = stored ?: defaultView ?: return
    }

    fun selectView(selected: CalendarView) {
        view.value = selected
        viewModelScope.launch { settings.put(VIEW_KEY, selected.name) }
    }

    /** Moves by one period of the current view: a day, three days, a week, a month or the agenda's length. */
    fun shift(direction: Int) {
        val current = view.value ?: return
        anchor.value =
            when (current) {
                CalendarView.DAY -> anchor.value.plus(direction, DateTimeUnit.DAY)
                CalendarView.THREE_DAYS -> anchor.value.plus(3 * direction, DateTimeUnit.DAY)
                CalendarView.WEEK -> anchor.value.plus(7 * direction, DateTimeUnit.DAY)
                CalendarView.MONTH -> anchor.value.plus(direction, DateTimeUnit.MONTH)
                CalendarView.AGENDA -> anchor.value.plus(AGENDA_DAYS * direction, DateTimeUnit.DAY)
            }
    }

    fun goToday() {
        anchor.value = clock.today(zones.current())
    }

    /** Opens one day in the day view, for example from the month grid. */
    fun openDay(day: LocalDate) {
        anchor.value = day
        selectView(CalendarView.DAY)
    }

    fun toggleLayer(layer: CalendarLayer) {
        val updated = if (layer in hidden.value) hidden.value - layer else hidden.value + layer
        hidden.value = updated
        viewModelScope.launch { settings.put(HIDDEN_KEY, updated.joinToString(",") { it.name }) }
    }
}
