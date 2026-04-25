package com.neotrade.app.data.api

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min

data class LivePrice(
    val symbol: String,
    val price: Double,
    val change: Double,
    val changePercent: Double,
    val timestamp: Long
)

@Singleton
class PriceWebSocket @Inject constructor() {

    private val TAG = "NeoTradeWS"
    private val WS_URL = "ws://13.127.129.238:3000/ws"

    private var webSocket: WebSocket? = null
    private var client: OkHttpClient? = null
    private val gson = Gson()

    private val _prices = MutableSharedFlow<LivePrice>(extraBufferCapacity = 100)
    val prices: SharedFlow<LivePrice> = _prices.asSharedFlow()

    private val _connectionState = MutableSharedFlow<Boolean>(replay = 1)
    val connectionState: SharedFlow<Boolean> = _connectionState.asSharedFlow()

    private var currentSymbols = emptyList<String>()
    private var reconnectAttempts = 0
    private var isIntentionalClose = false
    private var reconnectJob: Runnable? = null
    private val reconnectHandler = android.os.Handler(android.os.Looper.getMainLooper())

    fun connect(symbols: List<String>) {
        currentSymbols = symbols
        isIntentionalClose = false

        if (webSocket != null) {
            subscribe(symbols)
            return
        }

        client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .pingInterval(30, TimeUnit.SECONDS) // Auto ping every 30 sec
            .readTimeout(0, TimeUnit.MILLISECONDS) // No read timeout for WS
            .build()

        val request = Request.Builder().url(WS_URL).build()

        webSocket = client!!.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Log.d(TAG, "Connected")
                reconnectAttempts = 0
                _connectionState.tryEmit(true)
                subscribe(currentSymbols)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val json = gson.fromJson(text, JsonObject::class.java)
                    val type = json.get("type")?.asString ?: return

                    when (type) {
                        "prices" -> {
                            val dataArray = json.getAsJsonArray("data") ?: return
                            dataArray.forEach { element ->
                                try {
                                    val obj = element.asJsonObject
                                    val price = LivePrice(
                                        symbol = obj.get("s")?.asString ?: return@forEach,
                                        price = obj.get("p")?.asDouble ?: 0.0,
                                        change = obj.get("c")?.asDouble ?: 0.0,
                                        changePercent = obj.get("pc")?.asDouble ?: 0.0,
                                        timestamp = obj.get("t")?.asLong ?: System.currentTimeMillis()
                                    )
                                    _prices.tryEmit(price)
                                } catch (e: Exception) { }
                            }
                        }
                        "connected" -> Log.d(TAG, "Handshake done")
                        "pong" -> { } // Keep alive
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Parse error: ${e.message}")
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.e(TAG, "Failure: ${t.message}")
                _connectionState.tryEmit(false)
                this@PriceWebSocket.webSocket = null
                if (!isIntentionalClose) scheduleReconnect()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                Log.d(TAG, "Closed: $reason")
                _connectionState.tryEmit(false)
                this@PriceWebSocket.webSocket = null
                if (!isIntentionalClose) scheduleReconnect()
            }
        })
    }

    fun subscribe(symbols: List<String>) {
        currentSymbols = symbols
        val msg = JsonObject().apply {
            addProperty("type", "subscribe")
            add("symbols", gson.toJsonTree(symbols))
        }
        webSocket?.send(gson.toJson(msg))
        Log.d(TAG, "Subscribed: ${symbols.joinToString(",")}")
    }

    private fun scheduleReconnect() {
        reconnectAttempts++
        // Exponential backoff: 1, 2, 4, 8, 16, 30 max
        val delay = min(30_000L, 1000L * (1L shl min(reconnectAttempts, 5)))
        Log.d(TAG, "Reconnecting in ${delay}ms")

        reconnectJob = Runnable {
            if (!isIntentionalClose) connect(currentSymbols)
        }
        reconnectHandler.postDelayed(reconnectJob!!, delay)
    }

    fun disconnect() {
        isIntentionalClose = true
        reconnectJob?.let { reconnectHandler.removeCallbacks(it) }
        webSocket?.close(1000, "User disconnect")
        webSocket = null
        client?.dispatcher?.executorService?.shutdown()
        client = null
        _connectionState.tryEmit(false)
    }
}