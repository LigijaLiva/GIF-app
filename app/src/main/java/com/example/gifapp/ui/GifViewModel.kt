package com.example.gifapp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gifapp.network.GifData
import com.example.gifapp.network.GifRepository
import com.example.gifapp.network.NetworkMonitor
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Number of items to fetch per API network call
private const val PAGE_SIZE = 24

// Data class encapsulating the complete state of the GIF screen UI
data class GifUiState(
    val query: String = "",
    val gifs: List<GifData> = emptyList(),
    val isOnline: Boolean = true,
    val isInitialLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val hasMore: Boolean = true,
    val isSearch: Boolean = false
)

// Manages GIF searches, pagination, and loading state
@OptIn(FlowPreview::class)
class GifViewModel(
    private val repository: GifRepository,
    private val networkMonitor: NetworkMonitor? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(GifUiState())
    val uiState: StateFlow<GifUiState> = _uiState.asStateFlow()

    private val query = MutableStateFlow("")
    private var offset = 0

    // Tracks current request execution to discard stale or out-of-order network responses
    private var requestVersion = 0L

    init {
        // Updates the UI when the device's network connection changes
        networkMonitor?.let { monitor ->
            viewModelScope.launch {
                monitor.isOnline.collect { online ->
                    _uiState.update { it.copy(isOnline = online) }
                }
            }
        }

        loadTrending(reset = true)
        observeSearch()
    }

    // Debounces user query updates to minimize API request rate
    private fun observeSearch() {
        viewModelScope.launch {
            query
                .drop(1)
                .debounce(450)
                .distinctUntilChanged()
                .collect { newQuery ->
                    requestVersion++
                    offset = 0
                    if (newQuery.isBlank()) {
                        loadTrending(reset = true)
                    } else {
                        loadSearch(newQuery.trim(), reset = true)
                    }
                }
        }
    }

    // Updates the search query and clears previous errors
    fun onQueryChanged(value: String) {
        _uiState.update {
            it.copy(
                query = value,
                errorMessage = null,
                gifs = if (value.isBlank()) emptyList() else it.gifs,
                isInitialLoading = value.isBlank()
            )
        }
        query.value = value
    }

    // Manually restarts request for active query or trending feed
    fun retry() {
        requestVersion++
        offset = 0
        val currentQuery = query.value.trim()
        if (currentQuery.isBlank()) loadTrending(reset = true)
        else loadSearch(currentQuery, reset = true)
    }

    // Triggers network call for the next page of results
    fun loadNextPage() {
        val state = _uiState.value
        if (state.isInitialLoading || state.isLoadingMore || !state.hasMore) return

        val currentQuery = query.value.trim()
        if (state.gifs.isEmpty()) return

        if (currentQuery.isBlank()) loadTrending(reset = false)
        else loadSearch(currentQuery, reset = false)
    }

    // Requests trending GIFs from API
    private fun loadTrending(reset: Boolean) {
        loadPage(reset) { pageOffset ->
            repository.trending(offset = pageOffset, limit = PAGE_SIZE)
        }
    }

    // Requests search query results from API
    private fun loadSearch(currentQuery: String, reset: Boolean) {
        loadPage(reset) { pageOffset ->
            repository.search(query = currentQuery, offset = pageOffset, limit = PAGE_SIZE)
        }
    }

    // Shared execution logic for fetching pages and updating state
    private fun loadPage(
        reset: Boolean,
        request: suspend (Int) -> com.example.gifapp.network.GiphyResponse
    ) {
        val versionAtStart = requestVersion
        viewModelScope.launch {
            if (reset) {
                _uiState.update {
                    it.copy(
                        isInitialLoading = true,
                        isLoadingMore = false,
                        errorMessage = null,
                        gifs = emptyList(),
                        hasMore = true,
                        isSearch = query.value.isNotBlank()
                    )
                }
            } else {
                _uiState.update { it.copy(isLoadingMore = true, errorMessage = null) }
            }

            try {
                val response = request(offset)

                // Ignore payload if a newer request was dispatched while executing
                if (versionAtStart != requestVersion) return@launch

                val incoming = response.data
                val combined = if (reset) incoming else _uiState.value.gifs + incoming
                val nextOffset = offset + incoming.size
                val totalCount = response.pagination?.total_count ?: 0
                val hasMore = if (totalCount > 0) {
                    nextOffset < totalCount
                } else {
                    incoming.isNotEmpty() && incoming.size >= PAGE_SIZE
                }

                offset = nextOffset
                _uiState.update {
                    it.copy(
                        gifs = combined.distinctBy(GifData::id),
                        isInitialLoading = false,
                        isLoadingMore = false,
                        errorMessage = null,
                        hasMore = hasMore,
                        isSearch = query.value.isNotBlank()
                    )
                }
            } catch (e: Exception) {
                if (versionAtStart != requestVersion) return@launch

                _uiState.update {
                    it.copy(
                        isInitialLoading = false,
                        isLoadingMore = false,
                        errorMessage = e.userFacingMessage()
                    )
                }
            }
        }
    }

    // Converts common network errors into messages shown to the user
    private fun Exception.userFacingMessage(): String = when {
        message?.contains("Unable to resolve host", ignoreCase = true) == true ->
            "No internet connection. Check your connection and try again."
        message?.contains("timeout", ignoreCase = true) == true ->
            "The request took too long. Please try again."
        else -> "Something went wrong while loading GIFs."
    }
}