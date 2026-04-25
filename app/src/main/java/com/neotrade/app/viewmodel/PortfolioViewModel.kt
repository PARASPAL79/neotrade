package com.neotrade.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neotrade.app.data.model.MarketHoliday
import com.neotrade.app.data.model.Order
import com.neotrade.app.data.model.Position
import com.neotrade.app.data.model.TradeHistory
import com.neotrade.app.data.model.Wallet
import com.neotrade.app.data.repository.MarketRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

sealed class PortfolioEvent {
    data class Success(val message: String) : PortfolioEvent()
    data class Error(val message: String) : PortfolioEvent()
}

@HiltViewModel
class PortfolioViewModel @Inject constructor(
    private val repository: MarketRepository
) : ViewModel() {

    val positions: StateFlow<List<Position>> = repository.observePositions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<Order>> = repository.observeOrders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingOrders: StateFlow<List<Order>> = repository.observePendingOrders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tradeHistory: StateFlow<List<TradeHistory>> = repository.observeRecentTrades()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wallet: StateFlow<Wallet?> = repository.observeWallet()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _totalInvested = MutableStateFlow(0.0)
    val totalInvested: StateFlow<Double> = _totalInvested.asStateFlow()

    private val _currentValue = MutableStateFlow(0.0)
    val currentValue: StateFlow<Double> = _currentValue.asStateFlow()

    private val _totalPnl = MutableStateFlow(0.0)
    val totalPnl: StateFlow<Double> = _totalPnl.asStateFlow()

    private val _totalPnlPercent = MutableStateFlow(0.0)
    val totalPnlPercent: StateFlow<Double> = _totalPnlPercent.asStateFlow()

    private val _events = MutableSharedFlow<PortfolioEvent>()
    val events: SharedFlow<PortfolioEvent> = _events.asSharedFlow()

    init {
        refreshPositionPrices()
    }

    private fun refreshPositionPrices() {
        viewModelScope.launch {
            delay(500) // Let positions load first

            while (isActive) {
                val currentPositions = positions.value
                if (currentPositions.isNotEmpty()) {
                    withContext(Dispatchers.IO) {
                        val symbols = currentPositions.map { it.symbol }
                        val chunks = symbols.chunked(8)
                        val allQuotes = mutableListOf<com.neotrade.app.data.model.StockQuote>()

                        for (chunk in chunks) {
                            repository.fetchQuotes(chunk).onSuccess { allQuotes.addAll(it) }
                            if (chunks.size > 1) delay(300)
                        }

                        var invested = 0.0
                        var current = 0.0

                        allQuotes.forEach { quote ->
                            repository.updatePositionPrice(quote.symbol, quote.lastPrice)
                            val pos = currentPositions.find { it.symbol == quote.symbol }
                            if (pos != null) {
                                invested += pos.averagePrice * pos.quantity
                                current += quote.lastPrice * pos.quantity
                            }
                        }

                        _totalInvested.value = invested
                        _currentValue.value = current
                        _totalPnl.value = current - invested
                        _totalPnlPercent.value = if (invested > 0) ((current - invested) / invested) * 100 else 0.0
                    }
                }

                delay(15_000L) // 15 sec — no spam
            }
        }
    }

    fun exitPosition(symbol: String) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repository.exitPosition(symbol) }
                _events.emit(PortfolioEvent.Success("Position closed: $symbol"))
            } catch (e: Exception) {
                _events.emit(PortfolioEvent.Error(e.message ?: "Exit failed"))
            }
        }
    }

    fun updateStopLoss(symbol: String, sl: Double) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repository.updateStopLoss(symbol, sl) }
                _events.emit(PortfolioEvent.Success("SL set: ₹${"%.2f".format(sl)}"))
            } catch (e: Exception) {
                _events.emit(PortfolioEvent.Error("Failed to set SL"))
            }
        }
    }

    fun updateTarget(symbol: String, target: Double) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repository.updateTarget(symbol, target) }
                _events.emit(PortfolioEvent.Success("Target set: ₹${"%.2f".format(target)}"))
            } catch (e: Exception) {
                _events.emit(PortfolioEvent.Error("Failed to set target"))
            }
        }
    }

    fun cancelOrder(orderId: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.cancelOrder(orderId) }
        }
    }

    fun getUpcomingHolidays(): List<MarketHoliday> = repository.getUpcomingHolidays()
}