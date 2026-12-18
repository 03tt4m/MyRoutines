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

internal data class Computed(
    val period: Period,
    val today: LocalDate,
    val report: Report,
    val activities: List<ActivityRecord>,
    val countOnce: Boolean,
)
