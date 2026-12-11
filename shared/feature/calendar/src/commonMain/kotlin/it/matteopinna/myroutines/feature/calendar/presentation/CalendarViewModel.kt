package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.task.TaskSeries
import it.matteopinna.myroutines.core.time.DAYS_PER_WEEK
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.PlaceRepository
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.calendar.data.TripNotice
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.CalendarLayer
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.QuickTasks
import it.matteopinna.myroutines.feature.calendar.domain.toItems
import it.matteopinna.myroutines.feature.calendar.presentation.planner.tripNoticesFor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.time.Clock

private const val THREE_DAY_STEP = 3
private const val STOP_TIMEOUT_MS = 5_000L
private const val VIEW_KEY = "calendar.view"
private const val HIDDEN_KEY = "calendar.hidden"

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel(
    events: EventRepository,
    feed: CalendarFeed,
    google: GoogleEventRepository,
    private val planner: PlannerSource,
    private val settings: KeyValueStore,
    quickTasks: QuickTasks,
    private val clock: Clock,
    private val zones: ZoneProvider,
    taskSeries: TaskSeries? = null,
    places: PlaceRepository? = null,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    internal val series = SeriesChanges(events, google, quickTasks, taskSeries, queue, viewModelScope)
    private val mover =
        EventMover(events, google, feed, planner, zones, queue, viewModelScope, series, quickTasks)
    private val reserved = ReservedTimes(planner, viewModelScope)
    private val resizer = EventResizer(events, google, quickTasks, queue, viewModelScope, series)
    private val view = MutableStateFlow<CalendarView?>(null)
    private val anchor = MutableStateFlow(clock.today(zones.current()))
    private val hidden = MutableStateFlow<Set<CalendarLayer>>(emptySet())
    private var defaultView: CalendarView? = null
    private var stored: CalendarView? = null
    private var loaded = false

    private val zone: TimeZone get() = zones.current()

    private val now: Flow<LocalDateTime> = minuteTicks(clock, zones)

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
                reserved.items(days),
            ) { own, others, reserved ->
                (own + others + reserved).sortedWith(compareBy({ !it.allDay }, { it.start }, { it.title }))
            }
        }

    /** What on screen leaves no time to get around. */
    internal val tripNotices: StateFlow<Map<LocalDate, List<TripNotice>>> =
        tripNoticesFor(days, items, planner, places, now)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyMap())

    /** Google commitments from today on, in order, for the list (ADR 0046). */
    val commitments: StateFlow<List<CalendarItem>> =
        upcomingCommitments(feed, clock.today(zones.current()), zones.current())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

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

    fun saveReserved(ref: ItemRef.Reserved, name: String, location: String, remove: Boolean) =
        reserved.save(ref, name, location, remove)

    fun resizeItem(item: CalendarItem, minutes: Int) = resizer.resize(item, minutes)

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
                CalendarView.THREE_DAYS -> anchor.value.plus(THREE_DAY_STEP * direction, DateTimeUnit.DAY)
                CalendarView.WEEK -> anchor.value.plus(DAYS_PER_WEEK * direction, DateTimeUnit.DAY)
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
