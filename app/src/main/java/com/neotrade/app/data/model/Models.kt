package com.neotrade.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

data class StockQuote(
    val symbol: String,
    val name: String,
    val exchange: String = "NSE",
    val lastPrice: Double,
    val change: Double,
    val changePercent: Double,
    val open: Double,
    val high: Double,
    val low: Double,
    val previousClose: Double,
    val volume: Long,
    val timestamp: Long = System.currentTimeMillis()
)

data class MarketIndex(
    val name: String,
    val value: Double,
    val change: Double,
    val changePercent: Double
)

data class CandleData(
    val timestamp: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Long
)

data class SearchResult(
    val symbol: String,
    val name: String,
    val exchange: String,
    val type: String = "Equity"
)

@Entity(tableName = "orders")
data class Order(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val symbol: String,
    val name: String,
    val type: OrderType,
    val side: OrderSide,
    val quantity: Int,
    val price: Double,
    val triggerPrice: Double? = null,
    val status: OrderStatus = OrderStatus.PENDING,
    val executedPrice: Double? = null,
    val executedAt: Long? = null,
    val isAMO: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

enum class OrderType { MARKET, LIMIT, SL, SL_M }
enum class OrderSide { BUY, SELL }
enum class OrderStatus { PENDING, EXECUTED, CANCELLED, REJECTED, AMO_PENDING }

@Entity(tableName = "positions")
data class Position(
    @PrimaryKey val symbol: String,
    val name: String,
    val quantity: Int,
    val averagePrice: Double,
    val currentPrice: Double = 0.0,
    val pnl: Double = 0.0,
    val pnlPercent: Double = 0.0,
    val side: OrderSide,
    val stopLoss: Double = 0.0,
    val target: Double = 0.0,
    val openedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "watchlist")
data class WatchlistItem(
    @PrimaryKey val symbol: String,
    val name: String,
    val exchange: String = "NSE",
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "wallet")
data class Wallet(
    @PrimaryKey val id: Int = 1,
    val totalBalance: Double = 1000000.0,
    val availableBalance: Double = 1000000.0,
    val usedMargin: Double = 0.0,
    val todayPnl: Double = 0.0,
    val totalPnl: Double = 0.0
)

@Entity(tableName = "trade_history")
data class TradeHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val symbol: String,
    val name: String,
    val side: OrderSide,
    val quantity: Int,
    val price: Double,
    val pnl: Double = 0.0,
    val executedAt: Long = System.currentTimeMillis()
)

data class MarketStatus(
    val isOpen: Boolean,
    val message: String,
    val isHoliday: Boolean = false,
    val holidayName: String = "",
    val canPlaceAMO: Boolean = true,
    val nextOpenTime: String? = null
)

data class MarketHoliday(
    val date: String,
    val name: String,
    val description: String
)