package com.neotrade.app.data.api

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.neotrade.app.data.model.CandleData
import com.neotrade.app.data.model.MarketIndex
import com.neotrade.app.data.model.SearchResult
import com.neotrade.app.data.model.StockQuote

object ResponseParser {

    fun extractSingleQuote(body: JsonObject, symbol: String): StockQuote? {
        return runCatching {
            val cleanSymbol = symbol.replace(":NSE", "").replace(":BSE", "")
            val price = body.get("close")?.asDouble ?: return null
            val open = body.get("open")?.asDouble ?: price
            val high = body.get("high")?.asDouble ?: price
            val low = body.get("low")?.asDouble ?: price
            val prevClose = body.get("previous_close")?.asDouble ?: price
            val volume = body.get("volume")?.asLong ?: 0L
            val change = body.get("change")?.asDouble ?: (price - prevClose)
            val changePct = body.get("percent_change")?.asDouble ?: if (prevClose != 0.0) (change / prevClose) * 100 else 0.0

            StockQuote(
                symbol = cleanSymbol,
                name = InstrumentMap.getStockName(cleanSymbol),
                exchange = "NSE",
                lastPrice = price,
                change = Math.round(change * 100) / 100.0,
                changePercent = Math.round(changePct * 100) / 100.0,
                open = open,
                high = high,
                low = low,
                previousClose = prevClose,
                volume = volume
            )
        }.getOrNull()
    }

    fun extractBatchQuotes(body: JsonObject): List<StockQuote> {
        // Twelve Data batch returns object with symbol keys
        return body.entrySet().mapNotNull { (key, element) ->
            runCatching {
                if (element.isJsonObject) {
                    val obj = element.asJsonObject
                    // Skip if it has status error
                    if (obj.has("status") && obj.get("status")?.asString == "error") return@mapNotNull null
                    extractSingleQuote(obj, key)
                } else null
            }.getOrNull()
        }
    }

    fun extractIndex(body: JsonObject, name: String): MarketIndex? {
        return runCatching {
            val price = body.get("close")?.asDouble ?: return null
            val prevClose = body.get("previous_close")?.asDouble ?: price
            val change = body.get("change")?.asDouble ?: (price - prevClose)
            val changePct = body.get("percent_change")?.asDouble ?: if (prevClose != 0.0) (change / prevClose) * 100 else 0.0

            MarketIndex(
                name = name,
                value = price,
                change = Math.round(change * 100) / 100.0,
                changePercent = Math.round(changePct * 100) / 100.0
            )
        }.getOrNull()
    }

    fun extractCandles(body: JsonObject): List<CandleData> {
        val values = body.getAsJsonArray("values") ?: return emptyList()

        return values.mapNotNull { element ->
            runCatching {
                val obj = element.asJsonObject
                val datetime = obj.get("datetime")?.asString ?: return@mapNotNull null

                CandleData(
                    timestamp = parseDateTime(datetime),
                    open = obj.get("open")?.asDouble ?: return@mapNotNull null,
                    high = obj.get("high")?.asDouble ?: return@mapNotNull null,
                    low = obj.get("low")?.asDouble ?: return@mapNotNull null,
                    close = obj.get("close")?.asDouble ?: return@mapNotNull null,
                    volume = obj.get("volume")?.asLong ?: 0L
                )
            }.getOrNull()
        }.reversed() // oldest first
    }

    fun extractSearchResults(body: JsonObject): List<SearchResult> {
        val data = body.getAsJsonArray("data") ?: return emptyList()

        return data.mapNotNull { element ->
            runCatching {
                val obj = element.asJsonObject
                val symbol = obj.get("symbol")?.asString ?: return@mapNotNull null
                val exchange = obj.get("exchange")?.asString ?: "NSE"
                val type = obj.get("instrument_type")?.asString ?: ""

                if (exchange != "NSE" && exchange != "BSE") return@mapNotNull null

                SearchResult(
                    symbol = symbol,
                    name = obj.get("instrument_name")?.asString ?: symbol,
                    exchange = exchange,
                    type = if (type.isBlank()) "EQUITY" else type
                )
            }.getOrNull()
        }
    }

    private fun parseDateTime(dateStr: String): Long {
        val formats = listOf(
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd"
        )
        for (fmt in formats) {
            try {
                val sdf = java.text.SimpleDateFormat(fmt, java.util.Locale.getDefault())
                sdf.timeZone = java.util.TimeZone.getTimeZone("Asia/Kolkata")
                return sdf.parse(dateStr)?.time ?: continue
            } catch (_: Exception) { }
        }
        return System.currentTimeMillis()
    }
}