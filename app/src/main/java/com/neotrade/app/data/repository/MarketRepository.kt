package com.neotrade.app.data.repository

import android.util.Log
import com.neotrade.app.data.api.InstrumentMap
import com.neotrade.app.data.api.StockMarketService
import com.neotrade.app.data.db.*
import com.neotrade.app.data.model.*
import com.google.gson.JsonObject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MarketRepository @Inject constructor(
    private val api: StockMarketService,
    private val orderDao: OrderDao,
    private val positionDao: PositionDao,
    private val watchlistDao: WatchlistDao,
    private val walletDao: WalletDao,
    private val tradeHistoryDao: TradeHistoryDao
) {
    private val TAG = "NeoTrade"
    private val priceCache = mutableMapOf<String, StockQuote>()

    // ══════════════════════════════════════
    //  NSE HOLIDAYS 2025-2026
    // ══════════════════════════════════════

    private val nseHolidays = listOf(
        MarketHoliday("2025-01-26", "Republic Day", "गणतंत्र दिवस"),
        MarketHoliday("2025-02-26", "Maha Shivaratri", "महा शिवरात्रि"),
        MarketHoliday("2025-03-14", "Holi", "होली"),
        MarketHoliday("2025-03-31", "Eid-ul-Fitr", "ईद उल फ़ित्र"),
        MarketHoliday("2025-04-10", "Shri Mahavir Jayanti", "श्री महावीर जयंती"),
        MarketHoliday("2025-04-14", "Dr. Ambedkar Jayanti", "डॉ. अम्बेडकर जयंती"),
        MarketHoliday("2025-04-18", "Good Friday", "गुड फ्राइडे"),
        MarketHoliday("2025-05-01", "Maharashtra Day", "महाराष्ट्र दिवस"),
        MarketHoliday("2025-08-15", "Independence Day", "स्वतंत्रता दिवस"),
        MarketHoliday("2025-08-16", "Janmashtami", "जन्माष्टमी"),
        MarketHoliday("2025-10-01", "Mahatma Gandhi Jayanti", "महात्मा गांधी जयंती"),
        MarketHoliday("2025-10-02", "Dussehra", "दशहरा"),
        MarketHoliday("2025-10-21", "Diwali", "दिवाली"),
        MarketHoliday("2025-11-05", "Guru Nanak Jayanti", "गुरु नानक जयंती"),
        MarketHoliday("2025-12-25", "Christmas", "क्रिसमस"),
        MarketHoliday("2026-01-26", "Republic Day", "गणतंत्र दिवस"),
        MarketHoliday("2026-04-03", "Good Friday", "गुड फ्राइडे"),
        MarketHoliday("2026-04-14", "Dr. Ambedkar Jayanti", "डॉ. अम्बेडकर जयंती"),
        MarketHoliday("2026-08-15", "Independence Day", "स्वतंत्रता दिवस"),
        MarketHoliday("2026-10-02", "Mahatma Gandhi Jayanti", "महात्मा गांधी जयंती"),
        MarketHoliday("2026-11-10", "Diwali", "दिवाली"),
        MarketHoliday("2026-12-25", "Christmas", "क्रिसमस")
    )

    // ══════════════════════════════════════
    //  MARKET STATUS
    // ══════════════════════════════════════

    fun resolveMarketStatus(): MarketStatus {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata"))
        val day = cal.get(Calendar.DAY_OF_WEEK)
        val totalMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        dateFormat.timeZone = TimeZone.getTimeZone("Asia/Kolkata")
        val todayStr = dateFormat.format(cal.time)

        val holiday = nseHolidays.find { it.date == todayStr }
        if (holiday != null) {
            return MarketStatus(
                isOpen = false, message = "Market closed · ${holiday.name}",
                isHoliday = true, holidayName = "${holiday.name} (${holiday.description})",
                canPlaceAMO = true, nextOpenTime = getNextOpenDate(cal)
            )
        }

        val isWeekday = day in Calendar.MONDAY..Calendar.FRIDAY
        if (!isWeekday) {
            return MarketStatus(isOpen = false, message = "Market closed · Weekend", canPlaceAMO = true, nextOpenTime = "Monday 9:15 AM")
        }

        val marketOpen = totalMinutes in 555..930
        return when {
            totalMinutes in 540..554 -> MarketStatus(false, "Pre-open session · 9:15 AM", canPlaceAMO = true, nextOpenTime = "9:15 AM")
            marketOpen -> MarketStatus(true, "Market is open · Live trading")
            totalMinutes < 540 -> MarketStatus(false, "Market opens at 9:15 AM", canPlaceAMO = true, nextOpenTime = "Today 9:15 AM")
            else -> MarketStatus(false, "Market closed · AMO available", canPlaceAMO = true, nextOpenTime = "Tomorrow 9:15 AM")
        }
    }

    private fun getNextOpenDate(cal: Calendar): String {
        val next = cal.clone() as Calendar
        do {
            next.add(Calendar.DAY_OF_YEAR, 1)
            val dayOfWeek = next.get(Calendar.DAY_OF_WEEK)
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val dateStr = dateFormat.format(next.time)
            val isHoliday = nseHolidays.any { it.date == dateStr }
            val isWeekend = dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY
        } while (isHoliday || isWeekend)
        val displayFormat = SimpleDateFormat("EEE, dd MMM", Locale.getDefault())
        return "${displayFormat.format(next.time)} 9:15 AM"
    }

    fun getUpcomingHolidays(): List<MarketHoliday> {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val today = dateFormat.format(java.util.Date())
        return nseHolidays.filter { it.date >= today }.take(5)
    }

    // ══════════════════════════════════════
    //  LIVE DATA FROM OUR BACKEND
    // ══════════════════════════════════════

    suspend fun fetchQuotes(symbols: List<String>): Result<List<StockQuote>> {
        val status = resolveMarketStatus()

        // Market band — cached prices
        if (!status.isOpen && priceCache.isNotEmpty()) {
            val cached = symbols.mapNotNull { priceCache[it] }
            if (cached.isNotEmpty()) return Result.success(cached)
        }

        try {
            val symbolStr = symbols.joinToString(",")
            val response = api.getQuotes(symbolStr)

            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                val dataArray = body.getAsJsonArray("data")

                if (dataArray != null && dataArray.size() > 0) {
                    val quotes = dataArray.mapNotNull { element ->
                        try {
                            val obj = element.asJsonObject
                            val quote = StockQuote(
                                symbol = obj.get("symbol")?.asString ?: return@mapNotNull null,
                                name = obj.get("name")?.asString ?: InstrumentMap.getStockName(obj.get("symbol")?.asString ?: ""),
                                exchange = obj.get("exchange")?.asString ?: "NSE",
                                lastPrice = obj.get("lastPrice")?.asDouble ?: 0.0,
                                change = obj.get("change")?.asDouble ?: 0.0,
                                changePercent = obj.get("changePercent")?.asDouble ?: 0.0,
                                open = obj.get("open")?.asDouble ?: 0.0,
                                high = obj.get("high")?.asDouble ?: 0.0,
                                low = obj.get("low")?.asDouble ?: 0.0,
                                previousClose = obj.get("previousClose")?.asDouble ?: 0.0,
                                volume = obj.get("volume")?.asLong ?: 0L
                            )
                            priceCache[quote.symbol] = quote
                            quote
                        } catch (e: Exception) { null }
                    }

                    if (quotes.isNotEmpty()) {
                        Log.d(TAG, "Backend quotes: ${quotes.size}")
                        return Result.success(quotes)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Backend error: ${e.message}")
        }

        // Fallback — cached
        return Result.success(symbols.mapNotNull { priceCache[it] })
    }

    suspend fun fetchIndices(): Result<List<MarketIndex>> {
        try {
            val response = api.getIndices()

            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                val dataArray = body.getAsJsonArray("data")

                if (dataArray != null && dataArray.size() > 0) {
                    val indices = dataArray.mapNotNull { element ->
                        try {
                            val obj = element.asJsonObject
                            MarketIndex(
                                name = obj.get("name")?.asString ?: return@mapNotNull null,
                                value = obj.get("value")?.asDouble ?: 0.0,
                                change = obj.get("change")?.asDouble ?: 0.0,
                                changePercent = obj.get("changePercent")?.asDouble ?: 0.0
                            )
                        } catch (e: Exception) { null }
                    }

                    if (indices.isNotEmpty()) {
                        Log.d(TAG, "Backend indices: ${indices.size}")
                        return Result.success(indices)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Indices error: ${e.message}")
        }

        return Result.success(listOf(
            MarketIndex("NIFTY 50", 24852.35, -45.20, -0.18),
            MarketIndex("SENSEX", 81523.80, -128.45, -0.16),
            MarketIndex("BANK NIFTY", 52218.65, 85.30, 0.16)
        ))
    }

    suspend fun searchStocks(query: String): Result<List<SearchResult>> {
        try {
            val response = api.searchStocks(query)

            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                val dataArray = body.getAsJsonArray("data")

                if (dataArray != null) {
                    val results = dataArray.mapNotNull { element ->
                        try {
                            val obj = element.asJsonObject
                            SearchResult(
                                symbol = obj.get("symbol")?.asString ?: return@mapNotNull null,
                                name = obj.get("name")?.asString ?: "",
                                exchange = obj.get("exchange")?.asString ?: "NSE",
                                type = obj.get("type")?.asString ?: "EQUITY"
                            )
                        } catch (e: Exception) { null }
                    }
                    if (results.isNotEmpty()) return Result.success(results)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Search error: ${e.message}")
        }

        return Result.success(
            InstrumentMap.searchLocal(query).map { (symbol, name) ->
                SearchResult(symbol = symbol, name = name, exchange = "NSE", type = "EQUITY")
            }
        )
    }

    suspend fun fetchIntraday(symbol: String, interval: String = "5m"): Result<List<CandleData>> {
        try {
            val response = api.getCandles(symbol, interval)

            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                val dataArray = body.getAsJsonArray("data")

                if (dataArray != null && dataArray.size() > 0) {
                    val candles = dataArray.mapNotNull { element ->
                        try {
                            val obj = element.asJsonObject
                            CandleData(
                                timestamp = obj.get("timestamp")?.asLong ?: return@mapNotNull null,
                                open = obj.get("open")?.asDouble ?: return@mapNotNull null,
                                high = obj.get("high")?.asDouble ?: return@mapNotNull null,
                                low = obj.get("low")?.asDouble ?: return@mapNotNull null,
                                close = obj.get("close")?.asDouble ?: return@mapNotNull null,
                                volume = obj.get("volume")?.asLong ?: 0L
                            )
                        } catch (e: Exception) { null }
                    }

                    if (candles.isNotEmpty()) {
                        Log.d(TAG, "Backend candles: ${candles.size}")
                        return Result.success(candles)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Candles error: ${e.message}")
        }

        return Result.success(emptyList())
    }

    // ══════════════════════════════════════
    //  ORDERS
    // ══════════════════════════════════════

    fun observeOrders(): Flow<List<Order>> = orderDao.observeAll()
    fun observePendingOrders(): Flow<List<Order>> = orderDao.observePending()
    fun observeExecutedOrders(): Flow<List<Order>> = orderDao.observeExecuted()

    suspend fun placeOrder(order: Order): Result<Long> = runCatching {
        val wallet = getOrCreateWallet()
        val requiredAmount = order.quantity * order.price
        val status = resolveMarketStatus()

        if (order.side == OrderSide.BUY && requiredAmount > wallet.availableBalance) {
            throw InsufficientFundsException(wallet.availableBalance, requiredAmount)
        }

        if (status.isOpen) {
            val finalOrder = when (order.type) {
                OrderType.MARKET -> order.copy(
                    status = OrderStatus.EXECUTED, executedPrice = order.price,
                    executedAt = System.currentTimeMillis(), isAMO = false
                )
                else -> order.copy(isAMO = false)
            }
            val orderId = orderDao.insert(finalOrder)
            if (finalOrder.status == OrderStatus.EXECUTED) settleExecution(finalOrder, wallet)
            orderId
        } else {
            orderDao.insert(order.copy(status = OrderStatus.AMO_PENDING, isAMO = true))
        }
    }

    suspend fun cancelOrder(orderId: Long) = orderDao.cancelById(orderId)

    suspend fun exitPosition(symbol: String) {
        val position = positionDao.findBySymbol(symbol) ?: return
        val currentPrice = priceCache[symbol]?.lastPrice ?: position.currentPrice
        val wallet = getOrCreateWallet()
        val status = resolveMarketStatus()

        if (!status.isOpen) throw Exception("Market is closed. Place AMO to exit.")

        val exitOrder = Order(
            symbol = symbol, name = position.name, type = OrderType.MARKET,
            side = if (position.side == OrderSide.BUY) OrderSide.SELL else OrderSide.BUY,
            quantity = position.quantity, price = currentPrice,
            status = OrderStatus.EXECUTED, executedPrice = currentPrice,
            executedAt = System.currentTimeMillis()
        )
        orderDao.insert(exitOrder)

        val pnl = (currentPrice - position.averagePrice) * position.quantity *
                if (position.side == OrderSide.BUY) 1 else -1

        walletDao.upsert(wallet.copy(
            availableBalance = wallet.availableBalance + (currentPrice * position.quantity),
            usedMargin = (wallet.usedMargin - (position.averagePrice * position.quantity)).coerceAtLeast(0.0),
            todayPnl = wallet.todayPnl + pnl, totalPnl = wallet.totalPnl + pnl
        ))

        tradeHistoryDao.insert(TradeHistory(
            symbol = symbol, name = position.name, side = exitOrder.side,
            quantity = position.quantity, price = currentPrice, pnl = pnl
        ))
        positionDao.removeBySymbol(symbol)
    }

    suspend fun updateStopLoss(symbol: String, sl: Double) {
        val position = positionDao.findBySymbol(symbol) ?: return
        positionDao.upsert(position.copy(stopLoss = sl))
    }

    suspend fun updateTarget(symbol: String, target: Double) {
        val position = positionDao.findBySymbol(symbol) ?: return
        positionDao.upsert(position.copy(target = target))
    }

    private suspend fun settleExecution(order: Order, wallet: Wallet) {
        val price = order.executedPrice ?: order.price
        val cost = order.quantity * price

        when (order.side) {
            OrderSide.BUY -> {
                walletDao.upsert(wallet.copy(availableBalance = wallet.availableBalance - cost, usedMargin = wallet.usedMargin + cost))
                addToPosition(order, price)
            }
            OrderSide.SELL -> {
                val position = positionDao.findBySymbol(order.symbol)
                val pnl = if (position != null) (price - position.averagePrice) * order.quantity else 0.0
                walletDao.upsert(wallet.copy(
                    availableBalance = wallet.availableBalance + cost,
                    usedMargin = (wallet.usedMargin - cost).coerceAtLeast(0.0),
                    todayPnl = wallet.todayPnl + pnl, totalPnl = wallet.totalPnl + pnl
                ))
                reducePosition(order, pnl)
            }
        }
        tradeHistoryDao.insert(TradeHistory(
            symbol = order.symbol, name = order.name, side = order.side,
            quantity = order.quantity, price = price,
            pnl = if (order.side == OrderSide.SELL) {
                val pos = positionDao.findBySymbol(order.symbol)
                if (pos != null) (price - pos.averagePrice) * order.quantity else 0.0
            } else 0.0
        ))
    }

    private suspend fun addToPosition(order: Order, price: Double) {
        val existing = positionDao.findBySymbol(order.symbol)
        if (existing != null && existing.side == OrderSide.BUY) {
            val newQty = existing.quantity + order.quantity
            val newAvg = ((existing.averagePrice * existing.quantity) + (price * order.quantity)) / newQty
            positionDao.upsert(existing.copy(quantity = newQty, averagePrice = newAvg))
        } else {
            positionDao.upsert(Position(symbol = order.symbol, name = order.name, quantity = order.quantity, averagePrice = price, side = OrderSide.BUY))
        }
    }

    private suspend fun reducePosition(order: Order, pnl: Double) {
        val existing = positionDao.findBySymbol(order.symbol) ?: return
        val remainingQty = existing.quantity - order.quantity
        if (remainingQty <= 0) positionDao.removeBySymbol(order.symbol)
        else positionDao.upsert(existing.copy(quantity = remainingQty, pnl = existing.pnl + pnl))
    }

    // ══════════════════════════════════════
    //  WALLET
    // ══════════════════════════════════════

    fun observeWallet(): Flow<Wallet?> = walletDao.observe()
    suspend fun getOrCreateWallet(): Wallet = walletDao.get() ?: Wallet().also { walletDao.upsert(it) }
    suspend fun updateWallet(wallet: Wallet) = walletDao.upsert(wallet)

    // ══════════════════════════════════════
    //  POSITIONS
    // ══════════════════════════════════════

    fun observePositions(): Flow<List<Position>> = positionDao.observeAll()

    suspend fun updatePositionPrice(symbol: String, currentPrice: Double) {
        val position = positionDao.findBySymbol(symbol) ?: return
        val pnl = (currentPrice - position.averagePrice) * position.quantity * if (position.side == OrderSide.SELL) -1 else 1
        val pct = (pnl / (position.averagePrice * position.quantity)) * 100
        positionDao.upsert(position.copy(currentPrice = currentPrice, pnl = pnl, pnlPercent = pct))

        if (position.stopLoss > 0 && currentPrice <= position.stopLoss) { try { exitPosition(symbol) } catch (_: Exception) { } }
        if (position.target > 0 && currentPrice >= position.target) { try { exitPosition(symbol) } catch (_: Exception) { } }
    }

    // ══════════════════════════════════════
    //  WATCHLIST
    // ══════════════════════════════════════

    fun observeWatchlist(): Flow<List<WatchlistItem>> = watchlistDao.observeAll()
    suspend fun addToWatchlist(symbol: String, name: String, exchange: String = "NSE") = watchlistDao.insert(WatchlistItem(symbol = symbol, name = name, exchange = exchange))
    suspend fun removeFromWatchlist(symbol: String) = watchlistDao.removeBySymbol(symbol)
    suspend fun isInWatchlist(symbol: String): Boolean = watchlistDao.isAdded(symbol)

    // ══════════════════════════════════════
    //  TRADE HISTORY
    // ══════════════════════════════════════

    fun observeTradeHistory(): Flow<List<TradeHistory>> = tradeHistoryDao.observeAll()
    fun observeRecentTrades(limit: Int = 50): Flow<List<TradeHistory>> = tradeHistoryDao.observeRecent(limit)
}

class InsufficientFundsException(
    val available: Double, val required: Double
) : Exception("Insufficient funds. Available: ₹${"%.2f".format(available)}, Required: ₹${"%.2f".format(required)}")