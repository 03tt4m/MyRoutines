package it.matteopinna.myroutines.feature.goals.di

import it.matteopinna.myroutines.core.goals.GoalSignals
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.feature.goals.data.GoalSync
import it.matteopinna.myroutines.feature.goals.data.GoalTaskSignals
import it.matteopinna.myroutines.feature.goals.data.SqlGoalRepository
import it.matteopinna.myroutines.feature.goals.data.StoreGoalDashboard
import it.matteopinna.myroutines.feature.goals.domain.GoalDashboardStore
import it.matteopinna.myroutines.feature.goals.domain.GoalRepository
import it.matteopinna.myroutines.feature.goals.presentation.GoalDetailViewModel
import it.matteopinna.myroutines.feature.goals.presentation.GoalEditorViewModel
import it.matteopinna.myroutines.feature.goals.presentation.GoalsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val goalsModule =
    module {
        single { GoalSync(get(), get()) }
        single<GoalRepository> { SqlGoalRepository(get(), get(), get(), get(), get()) }
        single<GoalSignals> { GoalTaskSignals(get(), get(), get()) }
        single<GoalDashboardStore> { StoreGoalDashboard(get()) }
        viewModelOf(::GoalsViewModel)
        viewModel { (goalId: String) -> GoalDetailViewModel(goalId, get(), get(), get(), get(), get()) }
        viewModel { params ->
            GoalEditorViewModel(params.get<String>(), get(), get(), get(), params.getOrNull<InboxDraft>())
        }
    }
