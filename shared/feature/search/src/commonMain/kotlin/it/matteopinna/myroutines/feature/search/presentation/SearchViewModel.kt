package it.matteopinna.myroutines.feature.search.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.feature.search.domain.MIN_QUERY_LENGTH
import it.matteopinna.myroutines.feature.search.domain.SearchFilter
import it.matteopinna.myroutines.feature.search.domain.SearchKind
import it.matteopinna.myroutines.feature.search.domain.SearchResult
import it.matteopinna.myroutines.feature.search.domain.SearchSource
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

private const val STOP_TIMEOUT_MS = 5_000L
private const val DEBOUNCE_MS = 150L
private const val PER_KIND_ALL = 6
private const val PER_KIND_SINGLE = 30

data class SearchUiState(
    val query: String = "",
    val filter: SearchFilter = SearchFilter(),
    val results: List<SearchResult> = emptyList(),
    /** False while the results on screen belong to an older query or filter. */
    val settled: Boolean = true,
) {
    val searching: Boolean get() = query.trim().length >= MIN_QUERY_LENGTH
}

private data class Found(
    val query: String,
    val filter: SearchFilter,
    val results: List<SearchResult>,
)

class SearchViewModel(
    private val source: SearchSource,
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(SearchFilter())

    @OptIn(FlowPreview::class)
    private val found =
        combine(query, filter, ::Pair)
            .debounce(DEBOUNCE_MS)
            .mapLatest { (q, f) ->
                // One kind selected: show many of it; several kinds: a few of each, so none hides the others.
                val perKind = if (f.kinds.size == 1) PER_KIND_SINGLE else PER_KIND_ALL
                Found(q.trim(), f, source.search(q, f, perKind))
            }

    val state: StateFlow<SearchUiState> =
        combine(query, filter, found) { q, f, found ->
            SearchUiState(
                query = q,
                filter = f,
                results = found.results,
                settled = found.query == q.trim() && found.filter == f,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SearchUiState())

    fun setQuery(text: String) = query.update { text }

    fun toggleKind(kind: SearchKind) = filter.update { it.toggle(kind) }

    fun clearKinds() = filter.update { it.copy(kinds = emptySet()) }

    fun setIncludeArchived(include: Boolean) = filter.update { it.copy(includeArchived = include) }

    /** The palette starts empty every time it opens; the filter is kept. */
    fun reset() = query.update { "" }
}
