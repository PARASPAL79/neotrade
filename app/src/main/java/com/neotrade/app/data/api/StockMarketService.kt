package com.neotrade.app.data.api

import com.google.gson.JsonObject
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface StockMarketService {

    companion object {
        const val BASE_URL = "http://13.127.129.238:3000/"
    }

    // ── Market Data ──
    @GET("api/quotes")
    suspend fun getQuotes(@Query("symbols") symbols: String): Response<JsonObject>

    @GET("api/indices")
    suspend fun getIndices(): Response<JsonObject>

    @GET("api/candles/{symbol}")
    suspend fun getCandles(
        @Path("symbol") symbol: String,
        @Query("interval") interval: String = "5m"
    ): Response<JsonObject>

    @GET("api/search")
    suspend fun searchStocks(@Query("q") query: String): Response<JsonObject>

    @GET("api/health")
    suspend fun health(): Response<JsonObject>

    // ── Auth ──
    @POST("api/auth/register")
    suspend fun register(@Body body: JsonObject): Response<JsonObject>

    @POST("api/auth/login")
    suspend fun login(@Body body: JsonObject): Response<JsonObject>
}