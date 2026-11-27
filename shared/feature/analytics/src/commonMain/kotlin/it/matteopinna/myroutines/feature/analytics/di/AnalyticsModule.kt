package it.matteopinna.myroutines.feature.analytics.di

import it.matteopinna.myroutines.feature.analytics.data.SqlAnalyticsSource
import it.matteopinna.myroutines.feature.analytics.data.StoreInsightPreferences
import it.matteopinna.myroutines.feature.analytics.data.StoreStatisticsLayout
import it.matteopinna.myroutines.feature.analytics.domain.AnalyticsSource
import it.matteopinna.myroutines.feature.analytics.domain.InsightPreferences
import it.matteopinna.myroutines.feature.analytics.domain.StatisticsLayoutStore
import it.matteopinna.myroutines.feature.analytics.presentation.StatisticsViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val analyticsModule =
    module {
        single<AnalyticsSource> { SqlAnalyticsSource(get(), get()) }
        single<InsightPreferences> { StoreInsightPreferences(get()) }
        single<StatisticsLayoutStore> { StoreStatisticsLayout(get()) }
        viewModelOf(::StatisticsViewModel)
    }
