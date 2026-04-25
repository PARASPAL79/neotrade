package com.neotrade.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neotrade.app.data.api.PriceWebSocket
import com.neotrade.app.data.model.*
import com.neotrade.app.data.repository.MarketRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

sealed class TradingEvent {
    data class OrderPlaced(val message: String) : TradingEvent()
    data class OrderFailed(val message: String) : TradingEvent()
}

@HiltViewModel
class TradingViewModel @Inject constructor(
    private val repository: MarketRepository,
    private val priceWebSocket: PriceWebSocket
) : ViewModel() {

    private val _quote = MutableStateFlow<StockQuote?>(null)
    val quote: StateFlow<StockQuote?> = _quote.asStateFlow()

    private val _candles = MutableStateFlow<List<CandleData>>(emptyList())
    val candles: StateFlow<List<CandleData>> = _candles.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isInWatchlist = MutableStateFlow(false)
    val isInWatchlist: StateFlow<Boolean> = _isInWatchlist.asStateFlow()

    private val _selectedInterval = MutableStateFlow("5m")
    val selectedInterval: StateFlow<String> = _selectedInterval.asStateFlow()

    private val _marketStatus = MutableStateFlow(repository.resolveMarketStatus())
    val marketStatus: StateFlow<MarketStatus> = _marketStatus.asStateFlow()

    private val _events = MutableSharedFlow<TradingEvent>()
    val events: SharedFlow<TradingEvent> = _events.asSharedFlow()

    private var currentSymbol: String = ""
    private var candleRefreshJob: Job? = null

    fun loadStock(symbol: String) {
        currentSymbol = symbol
        viewModelScope.launch {
            _isLoading.value = true
            withContext(Dispatchers.IO) {
                repository.fetchQuotes(listOf(symbol)).onSuccess { list ->
                    if (list.isNotEmpty()) _quote.value = list[0]
                }
                loadCandles(_selectedInterval.value)
                _isInWatchlist.value = repository.isInWatchlist(symbol)
            }
            _isLoading.value = false

            // Subscribe to live prices via WebSocket
            priceWebSocket.connect(listOf(symbol))
            observeLivePrice()
            startCandleRefresh()
        }
    }

    private fun observeLivePrice() {
        viewModelScope.launch {
            priceWebSocket.prices.collect { live ->
                if (live.symbol == currentSymbol) {
                    _quote.value = _quote.value?.copy(
                        lastPrice = live.price,
                        change = live.change,
                        changePercent = live.changePercent
                    )
                }
            }
        }
    }

    fun changeInterval(interval: String) {
        _selectedInterval.value = interval
        viewModelScope.launch {
            withContext(Dispatchers.IO) { loadCandles(interval) }
        }
    }

    private suspend fun loadCandles(interval: String) {
        repository.fetchIntraday(currentSymbol, interval).onSuccess { _candles.value = it }
    }

    private fun startCandleRefresh() {
        candleRefreshJob?.cancel()
        candleRefreshJob = viewModelScope.launch {
            while (isActive) {
                delay(15_000L)
                withContext(Dispatchers.IO) { loadCandles(_selectedInterval.value) }
            }
        }
    }

    fun toggleWatchlist() {
        viewModelScope.launch {
            val symbol = currentSymbol
            val name = _quote.value?.name ?: symbol
            if (_isInWatchlist.value) {
                repository.removeFromWatchlist(symbol)
                _isInWatchlist.value = false
            } else {
                repository.addToWatchlist(symbol, name)
                _isInWatchlist.value = true
            }
        }
    }

    fun placeOrder(side: OrderSide, type: OrderType, quantity: Int, price: Double) {
        viewModelScope.launch {
            val quote = _quote.value ?: return@launch
            val order = Order(
                symbol = currentSymbol, name = quote.name, type = type, side = side,
                quantity = quantity, price = price, status = OrderStatus.PENDING
            )
            repository.placeOrder(order)
                .onSuccess {
                    _events.emit(TradingEvent.OrderPlaced("${side.name} ${quantity} ${currentSymbol} @ ₹$price"))
                }
                .onFailure { e ->
                    _events.emit(TradingEvent.OrderFailed(e.message ?: "Order failed"))
                }
        }
    }

    fun getUpcomingHolidays(): List<MarketHoliday> = repository.getUpcomingHolidays()

    override fun onCleared() {
        super.onCleared()
        candleRefreshJob?.cancel()
    }
}