package it.matteopinna.myroutines.feature.search.di

import it.matteopinna.myroutines.feature.search.data.SqlSearchSource
import it.matteopinna.myroutines.feature.search.domain.SearchSource
import it.matteopinna.myroutines.feature.search.presentation.SearchViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val searchModule =
    module {
        single<SearchSource> { SqlSearchSource(get(), get(), get()) }
        viewModelOf(::SearchViewModel)
    }
