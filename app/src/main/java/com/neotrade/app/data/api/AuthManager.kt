package com.neotrade.app.data.api

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.JsonObject
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthManager @Inject constructor(
    @ApplicationContext context: Context,
    private val api: StockMarketService
) {
    private val prefs: SharedPreferences = context.getSharedPreferences("neotrade_auth", Context.MODE_PRIVATE)

    val isLoggedIn: Boolean
        get() = !prefs.getString("token", null).isNullOrEmpty()

    val userId: String?
        get() = prefs.getString("userId", null)

    val userName: String?
        get() = prefs.getString("userName", null)

    val token: String?
        get() = prefs.getString("token", null)

    suspend fun register(name: String, email: String, password: String, phone: String): Result<AuthResponse> = runCatching {
        val body = JsonObject().apply {
            addProperty("name", name)
            addProperty("email", email)
            addProperty("password", password)
            addProperty("phone", phone)
        }
        val response = api.register(body)
        if (!response.isSuccessful) {
            val err = response.errorBody()?.string() ?: ""
            val errMsg = if (err.contains("already exists")) "User already exists" else "Registration failed"
            throw Exception(errMsg)
        }
        val json = response.body() ?: throw Exception("Empty response")
        val auth = AuthResponse(
            userId = json.get("userId").asString,
            token = json.get("token").asString,
            name = json.get("name").asString
        )
        saveSession(auth)
        auth
    }

    suspend fun login(email: String, password: String): Result<AuthResponse> = runCatching {
        val body = JsonObject().apply {
            addProperty("email", email)
            addProperty("password", password)
        }
        val response = api.login(body)
        if (!response.isSuccessful) {
            val err = response.errorBody()?.string() ?: ""
            val errMsg = when {
                err.contains("not found") -> "User not found"
                err.contains("Wrong password") -> "Wrong password"
                else -> "Login failed"
            }
            throw Exception(errMsg)
        }
        val json = response.body() ?: throw Exception("Empty response")
        val auth = AuthResponse(
            userId = json.get("userId").asString,
            token = json.get("token").asString,
            name = json.get("name").asString
        )
        saveSession(auth)
        auth
    }

    fun logout() {
        prefs.edit().clear().apply()
    }

    private fun saveSession(auth: AuthResponse) {
        prefs.edit().apply {
            putString("userId", auth.userId)
            putString("token", auth.token)
            putString("userName", auth.name)
            apply()
        }
    }
}

data class AuthResponse(
    val userId: String,
    val token: String,
    val name: String
)