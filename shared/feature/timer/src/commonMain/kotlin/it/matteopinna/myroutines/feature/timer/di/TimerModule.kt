package it.matteopinna.myroutines.feature.timer.di

import it.matteopinna.myroutines.database.sync.SyncReconciler
import it.matteopinna.myroutines.feature.timer.data.LedgerWriter
import it.matteopinna.myroutines.feature.timer.data.SqlActivityRepository
import it.matteopinna.myroutines.feature.timer.data.SqlAttributionOptions
import it.matteopinna.myroutines.feature.timer.data.SqlPresetRepository
import it.matteopinna.myroutines.feature.timer.data.SqlTaskOptions
import it.matteopinna.myroutines.feature.timer.data.SqlTimerRepository
import it.matteopinna.myroutines.feature.timer.data.TimerReconciler
import it.matteopinna.myroutines.feature.timer.domain.ActivityRepository
import it.matteopinna.myroutines.feature.timer.domain.AmbientSettings
import it.matteopinna.myroutines.feature.timer.domain.AttributionOptions
import it.matteopinna.myroutines.feature.timer.domain.PresetRepository
import it.matteopinna.myroutines.feature.timer.domain.TaskOptions
import it.matteopinna.myroutines.feature.timer.domain.TimerRepository
import it.matteopinna.myroutines.feature.timer.domain.TimerVolume
import it.matteopinna.myroutines.feature.timer.platform.AmbientSupervisor
import it.matteopinna.myroutines.feature.timer.platform.TimerSupervisor
import it.matteopinna.myroutines.feature.timer.presentation.ActivityLogViewModel
import it.matteopinna.myroutines.feature.timer.presentation.TimerViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val timerModule =
    module {
        single { LedgerWriter(get()) }
        single { TimerVolume(get()) }
        single { AmbientSettings(get()) }
        single { AmbientSupervisor(get(), get(), get(), get()) }
        single { SqlPresetRepository(get(), get(), get(), get(), get()) }
        single<PresetRepository> { get<SqlPresetRepository>() }
        single { SqlTimerRepository(get(), get(), get(), get<SqlPresetRepository>(), get(), get(), get()) }
        single<TimerRepository> { get<SqlTimerRepository>() }
        single { TimerReconciler(get(), get()) } bind SyncReconciler::class
        single<ActivityRepository> { SqlActivityRepository(get(), get(), get(), get(), get(), get()) }
        single<TaskOptions> { SqlTaskOptions(get(), get()) }
        single<AttributionOptions> { SqlAttributionOptions(get(), get()) }
        single { TimerSupervisor(get(), get(), get(), get()) }
        viewModelOf(::TimerViewModel)
        viewModelOf(::ActivityLogViewModel)
    }
