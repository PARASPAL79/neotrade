package com.neotrade.app

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import com.neotrade.app.ui.navigation.AppNavigation
import com.neotrade.app.ui.screens.auth.BiometricHelper
import com.neotrade.app.ui.screens.auth.BiometricStatus
import com.neotrade.app.ui.screens.auth.LockScreen
import com.neotrade.app.ui.theme.NeoTradeTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private var backPressedTime = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs = getSharedPreferences("neotrade_prefs", Context.MODE_PRIVATE)
            var isDarkMode by rememberSaveable {
                mutableStateOf(prefs.getBoolean("dark_mode", true))
            }
            var biometricEnabled by rememberSaveable {
                mutableStateOf(prefs.getBoolean("biometric_enabled", false))
            }
            var isAuthenticated by rememberSaveable { mutableStateOf(!biometricEnabled) }

            val biometricAvailable = BiometricHelper.isBiometricAvailable(this) == BiometricStatus.AVAILABLE

            NeoTradeTheme(darkTheme = isDarkMode) {
                if (biometricEnabled && biometricAvailable && !isAuthenticated) {
                    LockScreen(onAuthenticated = { isAuthenticated = true })
                } else {
                    AppNavigation(
                        isDarkMode = isDarkMode,
                        onDarkModeToggle = { enabled ->
                            isDarkMode = enabled
                            prefs.edit().putBoolean("dark_mode", enabled).apply()
                        },
                        biometricEnabled = biometricEnabled,
                        onBiometricToggle = { enabled ->
                            biometricEnabled = enabled
                            prefs.edit().putBoolean("biometric_enabled", enabled).apply()
                        }
                    )
                }
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (backPressedTime + 2000 > System.currentTimeMillis()) {
            super.onBackPressed()
            finishAffinity()
        } else {
            Toast.makeText(this, "Press back again to exit", Toast.LENGTH_SHORT).show()
        }
        backPressedTime = System.currentTimeMillis()
    }
}