package it.matteopinna.myroutines.feature.routines.di

import it.matteopinna.myroutines.feature.routines.data.RoutinePayloads
import it.matteopinna.myroutines.feature.routines.data.SqlRoutineRepository
import it.matteopinna.myroutines.feature.routines.data.SqlRunRepository
import it.matteopinna.myroutines.feature.routines.domain.RoutineRepository
import it.matteopinna.myroutines.feature.routines.domain.RunRepository
import it.matteopinna.myroutines.feature.routines.presentation.RoutineEditorViewModel
import it.matteopinna.myroutines.feature.routines.presentation.RoutinesViewModel
import it.matteopinna.myroutines.feature.routines.presentation.RunViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val routinesModule =
    module {
        single { RoutinePayloads(get()) }
        single<RoutineRepository> { SqlRoutineRepository(get(), get(), get(), get(), get()) }
        single<RunRepository> { SqlRunRepository(get(), get(), get(), get(), get(), get(), get()) }
        viewModelOf(::RoutinesViewModel)
        viewModel { (routineId: String) -> RoutineEditorViewModel(routineId, get()) }
        viewModel { (runId: String) -> RunViewModel(runId, get(), get()) }
    }
