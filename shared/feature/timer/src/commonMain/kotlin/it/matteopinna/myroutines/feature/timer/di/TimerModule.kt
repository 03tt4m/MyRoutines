package it.matteopinna.myroutines.feature.timer.di

import it.matteopinna.myroutines.feature.timer.data.LedgerWriter
import it.matteopinna.myroutines.feature.timer.data.SqlActivityRepository
import it.matteopinna.myroutines.feature.timer.data.SqlTaskOptions
import it.matteopinna.myroutines.feature.timer.data.SqlTimerRepository
import it.matteopinna.myroutines.feature.timer.domain.ActivityRepository
import it.matteopinna.myroutines.feature.timer.domain.TaskOptions
import it.matteopinna.myroutines.feature.timer.domain.TimerRepository
import it.matteopinna.myroutines.feature.timer.platform.TimerSupervisor
import it.matteopinna.myroutines.feature.timer.presentation.ActivityLogViewModel
import it.matteopinna.myroutines.feature.timer.presentation.TimerViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val timerModule =
    module {
        single { LedgerWriter(get(), get(), get(), get()) }
        single<TimerRepository> { SqlTimerRepository(get(), get(), get(), get(), get(), get()) }
        single<ActivityRepository> { SqlActivityRepository(get(), get(), get(), get(), get(), get()) }
        single<TaskOptions> { SqlTaskOptions(get(), get()) }
        single { TimerSupervisor(get(), get(), get(), get()) }
        viewModelOf(::TimerViewModel)
        viewModelOf(::ActivityLogViewModel)
    }
