package it.matteopinna.myroutines.feature.routines.di

import it.matteopinna.myroutines.core.automation.AutomationActionHandler
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.core.routine.RoutineSignals
import it.matteopinna.myroutines.feature.routines.data.PlannerRoutineSignals
import it.matteopinna.myroutines.feature.routines.data.RoutineAutomationHandler
import it.matteopinna.myroutines.feature.routines.data.RoutinePayloads
import it.matteopinna.myroutines.feature.routines.data.RoutineReminderSource
import it.matteopinna.myroutines.feature.routines.data.SqlRoutineRepository
import it.matteopinna.myroutines.feature.routines.data.SqlRunRepository
import it.matteopinna.myroutines.feature.routines.domain.RoutineRepository
import it.matteopinna.myroutines.feature.routines.domain.RunRepository
import it.matteopinna.myroutines.feature.routines.presentation.RoutineEditorViewModel
import it.matteopinna.myroutines.feature.routines.presentation.RoutineHistoryViewModel
import it.matteopinna.myroutines.feature.routines.presentation.RoutinesViewModel
import it.matteopinna.myroutines.feature.routines.presentation.RunViewModel
import it.matteopinna.myroutines.notifications.domain.ReminderSource
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val routinesModule =
    module {
        single { RoutinePayloads(get()) }
        single { SqlRoutineRepository(get(), get(), get(), get(), get()) } bind RoutineRepository::class
        single<RunRepository> { SqlRunRepository(get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
        single { RoutineReminderSource(get(), get(), get(), get()) } bind ReminderSource::class
        single { RoutineAutomationHandler(get(), get()) } bind AutomationActionHandler::class
        single<RoutineSignals> { PlannerRoutineSignals(get(), get(), get(), get()) }
        viewModelOf(::RoutinesViewModel)
        viewModel { params ->
            RoutineEditorViewModel(params.get<String>(), get(), get(), get(), get(), params.getOrNull<InboxDraft>())
        }
        viewModel { (runId: String) -> RunViewModel(runId, get(), get(), get()) }
        viewModel { (routineId: String) -> RoutineHistoryViewModel(routineId, get(), get(), get(), get()) }
    }
