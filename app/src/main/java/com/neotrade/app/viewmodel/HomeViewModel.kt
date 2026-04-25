package com.neotrade.app.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neotrade.app.data.api.PriceWebSocket
import com.neotrade.app.data.model.MarketIndex
import com.neotrade.app.data.model.MarketStatus
import com.neotrade.app.data.model.StockQuote
import com.neotrade.app.data.model.Wallet
import com.neotrade.app.data.repository.MarketRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: MarketRepository,
    private val priceWebSocket: PriceWebSocket
) : ViewModel() {

    private val _indices = MutableStateFlow<List<MarketIndex>>(emptyList())
    val indices: StateFlow<List<MarketIndex>> = _indices.asStateFlow()

    private val _topGainers = MutableStateFlow<List<StockQuote>>(emptyList())
    val topGainers: StateFlow<List<StockQuote>> = _topGainers.asStateFlow()

    private val _topLosers = MutableStateFlow<List<StockQuote>>(emptyList())
    val topLosers: StateFlow<List<StockQuote>> = _topLosers.asStateFlow()

    private val _allStocks = MutableStateFlow<List<StockQuote>>(emptyList())
    val allStocks: StateFlow<List<StockQuote>> = _allStocks.asStateFlow()

    private val _marketStatus = MutableStateFlow(repository.resolveMarketStatus())
    val marketStatus: StateFlow<MarketStatus> = _marketStatus.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val wallet: StateFlow<Wallet?> = repository.observeWallet()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val allSymbols = listOf(
        "RELIANCE","TCS","HDFCBANK","INFY","ICICIBANK","HINDUNILVR","SBIN","BHARTIARTL",
        "KOTAKBANK","ITC","LT","AXISBANK","BAJFINANCE","MARUTI","TATAMOTORS","SUNPHARMA",
        "TITAN","WIPRO","ADANIENT","POWERGRID","TATASTEEL","NTPC","ONGC","HCLTECH"
    )

    init {
        loadDashboard()
        observeLivePrices()
    }

    fun loadDashboard() {
        viewModelScope.launch {
            _isLoading.value = true
            withContext(Dispatchers.IO) {
                try {
                    repository.fetchIndices().onSuccess { _indices.value = it }
                    repository.getOrCreateWallet()
                    repository.fetchQuotes(allSymbols).onSuccess { processQuotes(it) }
                    _marketStatus.value = repository.resolveMarketStatus()
                } catch (e: Exception) { Log.e("NeoTrade", "Dashboard: ${e.message}") }
            }
            _isLoading.value = false

            // Connect WebSocket after initial load
            priceWebSocket.connect(allSymbols + listOf("NIFTY50", "BANKNIFTY", "SENSEX"))
        }
    }

    private fun observeLivePrices() {
        viewModelScope.launch {
            priceWebSocket.prices.collect { livePrice ->
                // Update in-place — super fast
                updatePrice(livePrice.symbol, livePrice.price, livePrice.change, livePrice.changePercent)
            }
        }
    }

    private fun updatePrice(symbol: String, price: Double, change: Double, changePercent: Double) {
        // Update all stocks list
        val updated = _allStocks.value.map { q ->
            if (q.symbol == symbol) q.copy(lastPrice = price, change = change, changePercent = changePercent)
            else q
        }
        _allStocks.value = updated

        // Update gainers
        _topGainers.value = _topGainers.value.map { q ->
            if (q.symbol == symbol) q.copy(lastPrice = price, change = change, changePercent = changePercent)
            else q
        }

        // Update losers
        _topLosers.value = _topLosers.value.map { q ->
            if (q.symbol == symbol) q.copy(lastPrice = price, change = change, changePercent = changePercent)
            else q
        }

        // Update indices
        if (symbol in listOf("NIFTY50", "BANKNIFTY", "SENSEX")) {
            val indexName = when (symbol) {
                "NIFTY50" -> "NIFTY 50"
                "BANKNIFTY" -> "BANK NIFTY"
                "SENSEX" -> "SENSEX"
                else -> return
            }
            _indices.value = _indices.value.map { idx ->
                if (idx.name == indexName) idx.copy(value = price, change = change, changePercent = changePercent)
                else idx
            }
        }
    }

    fun refresh() {
        _isRefreshing.value = true
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    repository.fetchIndices().onSuccess { _indices.value = it }
                    repository.fetchQuotes(allSymbols).onSuccess { processQuotes(it) }
                    _marketStatus.value = repository.resolveMarketStatus()
                } catch (_: Exception) { }
            }
            _isRefreshing.value = false
        }
    }

    private fun processQuotes(quotes: List<StockQuote>) {
        val sorted = quotes.sortedByDescending { it.changePercent }
        _allStocks.value = sorted
        _topGainers.value = sorted.filter { it.changePercent > 0 }.take(5)
        _topLosers.value = sorted.filter { it.changePercent < 0 }.takeLast(5).reversed()
        if (_topGainers.value.isEmpty()) _topGainers.value = sorted.take(5)
        if (_topLosers.value.isEmpty()) _topLosers.value = sorted.takeLast(5)
    }

    override fun onCleared() {
        super.onCleared()
        priceWebSocket.disconnect()
    }
}