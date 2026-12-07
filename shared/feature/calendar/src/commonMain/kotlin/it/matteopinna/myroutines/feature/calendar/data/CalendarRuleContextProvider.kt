package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.rule.EventStart
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.feature.calendar.domain.EventDays
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.EventStartList
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * The day signals for rules evaluated outside the Planner, such as conditional recurrences and dependencies
 * (ADR 0012). Lives with the calendar because both signals are the calendar's: the places of the day come
 * from the Planner's day situation (read from the settings store, not through `PlannerSource`, which depends
 * on the tasks and would close a dependency loop with them), the event days from the internal calendar and the Google cache.
 *
 * [RuleContextProvider] is read synchronously, so the provider keeps a snapshot that follows the data and
 * moves to the new day at midnight. Until the first snapshot arrives, and for a day other than today, it
 * answers with no places and no events, so the conditions simply do not hold.
 */
internal class CalendarRuleContextProvider(
    private val events: EventRepository,
    private val google: GoogleEventRepository,
    private val settings: KeyValueStore,
    private val clock: Clock,
    private val zones: ZoneProvider,
    dispatchers: AppDispatchers,
) : RuleContextProvider {
    data class Snapshot(
        val day: LocalDate? = null,
        val places: Set<String> = emptySet(),
        val eventDays: Set<LocalDate> = emptySet(),
        val energy: Energy? = null,
        val profile: String? = null,
        val starts: List<EventStart> = emptyList(),
    )

    private val state = MutableStateFlow(Snapshot())

    /** The latest snapshot, for tests and diagnostics. */
    val snapshots: StateFlow<Snapshot> = state.asStateFlow()

    init {
        CoroutineScope(SupervisorJob() + dispatchers.io).launch {
            snapshotsFor(today()).collect { state.value = it }
        }
    }

    override fun places(): Set<String> = current()?.places.orEmpty()

    override fun energy(): Energy? = current()?.energy

    override fun profile(): String? = current()?.profile

    override fun calendarDays(): Set<LocalDate> = state.value.eventDays

    override fun eventStarts(): List<EventStart> = state.value.starts

    override fun changes(): Flow<Unit> = state.map { }

    /** The snapshot, only when it is about today. */
    private fun current(): Snapshot? = state.value.takeIf { it.day == today() }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun snapshotsFor(start: LocalDate): Flow<Snapshot> =
        days(start).flatMapLatest { day ->
            val zone = zones.current()
            val yesterday = day.minus(1, DateTimeUnit.DAY)
            val situation =
                combine(
                    settings.observe(PlannerKeys.contexts(day)),
                    settings.observe(PlannerKeys.energy(day)),
                    settings.observe(PlannerKeys.profile(day)),
                ) { contexts, energy, profile ->
                    Snapshot(
                        day = day,
                        places = WorkContext.decodeSet(contexts).mapTo(mutableSetOf()) { it.name },
                        energy = Energy.fromStorage(energy),
                        profile = DayProfile.fromStorage(profile).name,
                    )
                }
            combine(
                situation,
                EventDays.observe(events, google, yesterday, day.plus(WINDOW_DAYS, DateTimeUnit.DAY), zone),
                EventStartList.observe(events, google, yesterday, day.plus(STARTS_DAYS, DateTimeUnit.DAY), zone),
            ) { snapshot, eventDays, starts -> snapshot.copy(eventDays = eventDays, starts = starts) }
        }

    /** Today, then the new day after each midnight. */
    private fun days(start: LocalDate): Flow<LocalDate> =
        flow {
            var day = start
            while (true) {
                emit(day)
                val next = day.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zones.current())
                val wait = next - clock.now()
                if (wait.isPositive()) delay(wait)
                day = today()
            }
        }.distinctUntilChanged()

    private fun today(): LocalDate = clock.now().toLocalDateTime(zones.current()).date

    private companion object {
        /** How far ahead an event still counts for a series' horizon. */
        const val WINDOW_DAYS = 90
        const val STARTS_DAYS = 8
    }
}
