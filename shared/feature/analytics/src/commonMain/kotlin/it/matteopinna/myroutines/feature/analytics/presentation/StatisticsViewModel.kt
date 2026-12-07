package it.matteopinna.myroutines.feature.analytics.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.layout.SectionLayout
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.analytics.domain.ActivityRecord
import it.matteopinna.myroutines.feature.analytics.domain.AnalyticsData
import it.matteopinna.myroutines.feature.analytics.domain.AnalyticsSource
import it.matteopinna.myroutines.feature.analytics.domain.Breakdown
import it.matteopinna.myroutines.feature.analytics.domain.DrillPath
import it.matteopinna.myroutines.feature.analytics.domain.Insight
import it.matteopinna.myroutines.feature.analytics.domain.InsightPreferences
import it.matteopinna.myroutines.feature.analytics.domain.InsightSettings
import it.matteopinna.myroutines.feature.analytics.domain.InsightType
import it.matteopinna.myroutines.feature.analytics.domain.Overlap
import it.matteopinna.myroutines.feature.analytics.domain.Period
import it.matteopinna.myroutines.feature.analytics.domain.PeriodKind
import it.matteopinna.myroutines.feature.analytics.domain.Points
import it.matteopinna.myroutines.feature.analytics.domain.Report
import it.matteopinna.myroutines.feature.analytics.domain.Slice
import it.matteopinna.myroutines.feature.analytics.domain.Statistics
import it.matteopinna.myroutines.feature.analytics.domain.StatisticsLayoutStore
import it.matteopinna.myroutines.feature.analytics.domain.StatisticsSection
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

private const val STOP_TIMEOUT_MS = 5_000L
private val FIRST_DAY = LocalDate(2020, 1, 1)

data class StatisticsUiState(
    val period: Period,
    val today: LocalDate,
    val report: Report,
    val activities: List<ActivityRecord>,
    val path: DrillPath,
    val slices: List<Slice>,
    val insights: List<Insight>,
    val settings: InsightSettings,
    val layout: SectionLayout<StatisticsSection>,
    val countOnce: Boolean = false,
    val points: Points? = null,
) {
    /** Moving past today would only show empty periods. */
    val canGoForward: Boolean get() = period.end < today
}

private data class Computed(
    val period: Period,
    val today: LocalDate,
    val report: Report,
    val activities: List<ActivityRecord>,
    val countOnce: Boolean,
)

/** Statistics (spec §10): one period at a time, compared with the one before, everything computed locally. */
@OptIn(ExperimentalCoroutinesApi::class)
class StatisticsViewModel(
    private val source: AnalyticsSource,
    private val preferences: InsightPreferences,
    private val layoutStore: StatisticsLayoutStore,
    private val clock: Clock,
    private val zones: ZoneProvider,
    dispatchers: AppDispatchers,
) : ViewModel() {
    private val period = MutableStateFlow(Period.of(PeriodKind.WEEK, clock.today(zones.current())))
    private val path = MutableStateFlow(DrillPath())

    private val computed =
        combine(period, layoutStore.observeCountOnce()) { selected, once -> selected to once }
            .flatMapLatest { (selected, once) ->
                val zone = zones.current()
                combine(source.observe(selected, zone), source.observe(selected.previous(), zone)) { now, before ->
                    val today = clock.today(zone)
                    val current = now.overlapping(once)
                    val report = Statistics.report(selected, current, before.overlapping(once), today)
                    Computed(selected, today, report, current.activities, once)
                }
            }.flowOn(dispatchers.default)

    /** Over everything ever recorded; read only while the points are on. */
    private val points =
        layoutStore.observeGamification().flatMapLatest { on ->
            if (!on) {
                flowOf(null)
            } else {
                val zone = zones.current()
                val today = clock.today(zone)
                source.observe(Period.custom(FIRST_DAY, today), zone).map { Points.of(it, today) }
            }
        }

    val state: StateFlow<StatisticsUiState?> =
        combine(
            computed,
            path,
            preferences.observe(),
            layoutStore.observe(),
            points,
        ) { data, drill, settings, layout, score ->
            StatisticsUiState(
                period = data.period,
                today = data.today,
                report = data.report,
                activities = data.activities,
                path = drill,
                slices = Breakdown.slices(data.activities, drill),
                insights = settings.visible(data.report.insights, data.period),
                settings = settings,
                layout = layout,
                countOnce = data.countOnce,
                points = score,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** A custom period starts from the dates shown, so switching to it keeps what the user was looking at. */
    fun selectKind(kind: PeriodKind) {
        val current = period.value
        setPeriod(
            if (kind ==
                PeriodKind.CUSTOM
            ) {
                Period.custom(current.start, current.end)
            } else {
                Period.of(kind, anchor())
            },
        )
    }

    fun shift(steps: Int) {
        val next = period.value.shift(steps)
        if (next.start <= clock.today(zones.current())) setPeriod(next)
    }

    fun goToday() = setPeriod(Period.of(period.value.kind, clock.today(zones.current())))

    fun setCustom(start: LocalDate, end: LocalDate) = setPeriod(Period.custom(start, end))

    fun drill(slice: Slice) {
        path.value = path.value.select(slice)
    }

    fun drillBack() {
        path.value = path.value.back()
    }

    fun drillReset() {
        path.value = DrillPath()
    }

    fun dismiss(insight: Insight) {
        val key = InsightSettings.dismissKey(insight, period.value)
        viewModelScope.launch { preferences.dismiss(key) }
    }

    fun mute(type: InsightType) {
        viewModelScope.launch { preferences.setMuted(type, true) }
    }

    fun unmuteAll(types: Set<InsightType>) {
        viewModelScope.launch { types.forEach { preferences.setMuted(it, false) } }
    }

    fun setLayout(layout: SectionLayout<StatisticsSection>) {
        viewModelScope.launch { layoutStore.save(layout) }
    }

    fun setCountOnce(value: Boolean) {
        viewModelScope.launch { layoutStore.setCountOnce(value) }
    }

    fun setInsightsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setEnabled(enabled) }
    }

    /** The day a new kind of period is built around: today when it falls in the shown period, else its start. */
    private fun anchor(): LocalDate {
        val today = clock.today(zones.current())
        return if (today in period.value) today else period.value.start
    }

    private fun setPeriod(next: Period) {
        if (next != period.value) path.value = DrillPath()
        period.value = next
    }
}

private fun AnalyticsData.overlapping(countOnce: Boolean): AnalyticsData =
    if (countOnce) copy(activities = Overlap.countedOnce(activities)) else this
