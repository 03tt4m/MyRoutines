package it.matteopinna.myroutines.feature.search.presentation

import it.matteopinna.myroutines.feature.search.domain.SearchResult

internal sealed interface Entry {
    data class Run(
        val command: Command,
    ) : Entry

    data class Open(
        val result: SearchResult,
    ) : Entry
}
