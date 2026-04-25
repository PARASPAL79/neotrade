package com.neotrade.app.ui.screens.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.neotrade.app.ui.theme.NeoBlue
import com.neotrade.app.ui.theme.NeoGreen
import com.neotrade.app.ui.theme.NeoRed

@Composable
fun LockScreen(onAuthenticated: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLocked by remember { mutableStateOf(true) }

    val logoScale = remember { Animatable(0.5f) }
    val pulseScale = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        logoScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }

    LaunchedEffect(Unit) {
        pulseScale.animateTo(
            1.15f,
            infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Reverse)
        )
    }

    LaunchedEffect(Unit) {
        activity?.let {
            BiometricHelper.showBiometricPrompt(
                activity = it,
                onSuccess = {
                    isLocked = false
                    onAuthenticated()
                },
                onError = { err -> errorMessage = err },
                onCancel = { errorMessage = "Authentication cancelled" }
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        // Background glow
        Box(
            modifier = Modifier
                .size(320.dp)
                .scale(pulseScale.value)
                .alpha(0.4f)
                .background(
                    Brush.radialGradient(
                        listOf(
                            NeoBlue.copy(alpha = 0.15f),
                            NeoGreen.copy(alpha = 0.05f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(40.dp)
        ) {
            // Logo
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .scale(logoScale.value)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(NeoBlue, NeoGreen))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.ShowChart,
                    null,
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )
            }

            Spacer(Modifier.height(24.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Neo", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground, letterSpacing = (-1).sp
                )
                Text(
                    "Trade", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold,
                    color = NeoGreen, letterSpacing = (-1).sp
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(NeoBlue.copy(alpha = 0.08f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Lock, null, tint = NeoBlue, modifier = Modifier.size(12.dp))
                Spacer(Modifier.size(4.dp))
                Text(
                    "Secured by Biometric",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = NeoBlue
                )
            }

            Spacer(Modifier.height(60.dp))

            // Fingerprint icon
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                NeoBlue.copy(alpha = 0.15f),
                                NeoBlue.copy(alpha = 0.03f)
                            )
                        )
                    )
                    .scale(pulseScale.value),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Fingerprint,
                    null,
                    tint = NeoBlue,
                    modifier = Modifier.size(60.dp)
                )
            }

            Spacer(Modifier.height(24.dp))

            Text(
                "Authenticate to continue",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(Modifier.height(6.dp))

            Text(
                "Use fingerprint, face or device PIN",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (errorMessage != null) {
                Spacer(Modifier.height(20.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(NeoRed.copy(alpha = 0.1f))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        errorMessage ?: "",
                        fontSize = 12.sp,
                        color = NeoRed,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(Modifier.height(32.dp))

            Button(
                onClick = {
                    errorMessage = null
                    activity?.let {
                        BiometricHelper.showBiometricPrompt(
                            activity = it,
                            onSuccess = {
                                isLocked = false
                                onAuthenticated()
                            },
                            onError = { err -> errorMessage = err },
                            onCancel = { errorMessage = "Authentication cancelled" }
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeoBlue)
            ) {
                Icon(Icons.Filled.Fingerprint, null, tint = Color.White, modifier = Modifier.size(22.dp))
                Spacer(Modifier.size(8.dp))
                Text(
                    "Unlock",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}