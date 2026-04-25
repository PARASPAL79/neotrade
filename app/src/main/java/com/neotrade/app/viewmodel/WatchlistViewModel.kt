package com.neotrade.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neotrade.app.data.model.StockQuote
import com.neotrade.app.data.model.WatchlistItem
import com.neotrade.app.data.repository.MarketRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class WatchlistViewModel @Inject constructor(
    private val repository: MarketRepository
) : ViewModel() {

    val watchlistItems: StateFlow<List<WatchlistItem>> = repository.observeWatchlist()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _livePrices = MutableStateFlow<Map<String, StockQuote>>(emptyMap())
    val livePrices: StateFlow<Map<String, StockQuote>> = _livePrices.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init {
        startPriceUpdates()
    }

    private fun startPriceUpdates() {
        viewModelScope.launch {
            // Initial delay for watchlist to load
            delay(500)

            while (isActive) {
                updatePrices()
                delay(15_000L) // 15 sec refresh
            }
        }
    }

    fun refreshNow() {
        viewModelScope.launch {
            _isRefreshing.value = true
            updatePrices()
            _isRefreshing.value = false
        }
    }

    private suspend fun updatePrices() {
        val items = watchlistItems.value
        if (items.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                // Batch in groups of 8
                val symbols = items.map { it.symbol }
                val chunks = symbols.chunked(8)
                val allQuotes = mutableMapOf<String, StockQuote>()

                for (chunk in chunks) {
                    repository.fetchQuotes(chunk).onSuccess { quotes ->
                        quotes.forEach { allQuotes[it.symbol] = it }
                    }
                    if (chunks.size > 1) delay(300)
                }

                if (allQuotes.isNotEmpty()) {
                    _livePrices.value = allQuotes
                }
            }
        }
    }

    fun removeFromWatchlist(symbol: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.removeFromWatchlist(symbol)
            }
        }
    }
}
