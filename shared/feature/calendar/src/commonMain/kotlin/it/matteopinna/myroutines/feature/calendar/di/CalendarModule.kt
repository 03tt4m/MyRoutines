package it.matteopinna.myroutines.feature.calendar.di

import it.matteopinna.myroutines.feature.calendar.data.SqlCalendarFeed
import it.matteopinna.myroutines.feature.calendar.data.SqlEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.TaskTargets
import it.matteopinna.myroutines.feature.calendar.presentation.CalendarViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.EventEditorViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.TodayEventsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.binds
import org.koin.dsl.module

val calendarModule =
    module {
        single<EventRepository> { SqlEventRepository(get(), get(), get(), get(), get()) }
        single { SqlCalendarFeed(get(), get()) } binds arrayOf(CalendarFeed::class, TaskTargets::class)
        viewModelOf(::CalendarViewModel)
        viewModelOf(::TodayEventsViewModel)
        viewModel { (eventId: String, occurrence: String, newStart: String) ->
            EventEditorViewModel(eventId, occurrence, newStart, get(), get(), get())
        }
    }
