package com.neotrade.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neotrade.app.data.model.SearchResult
import com.neotrade.app.data.repository.MarketRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: MarketRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _results = MutableStateFlow<List<SearchResult>>(emptyList())
    val results: StateFlow<List<SearchResult>> = _results.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _recentSearches = MutableStateFlow<List<SearchResult>>(emptyList())
    val recentSearches: StateFlow<List<SearchResult>> = _recentSearches.asStateFlow()

    private val _popularStocks = MutableStateFlow<List<SearchResult>>(emptyList())
    val popularStocks: StateFlow<List<SearchResult>> = _popularStocks.asStateFlow()

    init {
        loadPopularStocks()
        observeSearch()
    }

    @OptIn(FlowPreview::class)
    private fun observeSearch() {
        viewModelScope.launch {
            _query
                .debounce(400) // Wait 400ms after typing stops
                .distinctUntilChanged()
                .collectLatest { searchText ->
                    if (searchText.length < 2) {
                        _results.value = _popularStocks.value
                        _isSearching.value = false
                        return@collectLatest
                    }
                    
                    _isSearching.value = true
                    withContext(Dispatchers.IO) {
                        repository.searchStocks(searchText).onSuccess {
                            _results.value = it
                        }
                    }
                    _isSearching.value = false
                }
        }
    }

    fun onQueryChanged(newQuery: String) {
        _query.value = newQuery
        if (newQuery.isBlank()) {
            _results.value = _popularStocks.value
        }
    }

    fun clearSearch() {
        _query.value = ""
        _results.value = _popularStocks.value
    }

    fun addToRecentSearch(result: SearchResult) {
        val current = _recentSearches.value.toMutableList()
        current.removeAll { it.symbol == result.symbol }
        current.add(0, result)
        _recentSearches.value = current.take(10)
    }

    private fun loadPopularStocks() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val popular = listOf(
                    "RELIANCE", "TCS", "HDFCBANK", "INFY", "ICICIBANK",
                    "SBIN", "BHARTIARTL", "ITC", "KOTAKBANK", "LT"
                )
                repository.searchStocks("").onSuccess { results ->
                    _popularStocks.value = results.take(10)
                }

                if (_popularStocks.value.isEmpty()) {
                    _popularStocks.value = popular.map { symbol ->
                        SearchResult(
                            symbol = symbol,
                            name = com.neotrade.app.data.api.InstrumentMap.getStockName(symbol),
                            exchange = "NSE",
                            type = "EQUITY"
                        )
                    }
                }
                
                if (_query.value.isBlank()) {
                    _results.value = _popularStocks.value
                }
            }
        }
    }
}
