package com.neotrade.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neotrade.app.data.model.MarketStatus
import com.neotrade.app.data.model.StockQuote
import com.neotrade.app.ui.theme.NeoBlue
import com.neotrade.app.ui.theme.NeoGold
import com.neotrade.app.ui.theme.NeoGreen
import com.neotrade.app.ui.theme.NeoRed

@Composable
fun StockListItem(
    quote: StockQuote,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val up = quote.changePercent >= 0
    val color = if (up) NeoGreen else NeoRed

    Card(
        modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                StockLogo(quote.symbol, size = 40.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(quote.symbol, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                    Text(quote.name, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("₹${"%.2f".format(quote.lastPrice)}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(2.dp))
                Box(
                    Modifier.clip(RoundedCornerShape(5.dp)).background(color.copy(alpha = 0.1f)).padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("${if (up) "+" else ""}${"%.2f".format(quote.changePercent)}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color)
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp)
    )
}

@Composable
fun LoadingScreen() {
    val transition = rememberInfiniteTransition(label = "loading")
    val translateAnim by transition.animateFloat(
        initialValue = 0f, targetValue = 1000f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "loadingTranslate"
    )

    val shimmerBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        ),
        start = Offset(translateAnim - 200, translateAnim - 200),
        end = Offset(translateAnim, translateAnim)
    )

    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        // Index cards shimmer
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(2) {
                Box(Modifier.weight(1f).height(100.dp).clip(RoundedCornerShape(14.dp)).background(shimmerBrush))
            }
        }

        Spacer(Modifier.height(12.dp))

        // Wallet shimmer
        Box(Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(14.dp)).background(shimmerBrush))

        Spacer(Modifier.height(16.dp))

        // Section title shimmer
        Box(Modifier.width(120.dp).height(16.dp).clip(RoundedCornerShape(4.dp)).background(shimmerBrush))

        Spacer(Modifier.height(12.dp))

        // Stock rows shimmer
        repeat(6) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(shimmerBrush))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Box(Modifier.width(100.dp).height(12.dp).clip(RoundedCornerShape(3.dp)).background(shimmerBrush))
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.width(140.dp).height(10.dp).clip(RoundedCornerShape(3.dp)).background(shimmerBrush))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Box(Modifier.width(65.dp).height(12.dp).clip(RoundedCornerShape(3.dp)).background(shimmerBrush))
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.width(45.dp).height(10.dp).clip(RoundedCornerShape(3.dp)).background(shimmerBrush))
                }
            }
        }
    }
}

@Composable
fun EmptyStateView(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun MarketStatusBanner(marketStatus: MarketStatus) {
    if (marketStatus.isOpen) return

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (marketStatus.isHoliday) NeoGold.copy(alpha = 0.08f)
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            if (marketStatus.isHoliday) Icons.Filled.WbSunny else Icons.Filled.NightsStay,
            null,
            tint = if (marketStatus.isHoliday) NeoGold else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            marketStatus.message,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (marketStatus.isHoliday) NeoGold else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun PnlDisplay(pnl: Double, pnlPercent: Double, modifier: Modifier = Modifier) {
    val color = when { pnl > 0 -> NeoGreen; pnl < 0 -> NeoRed; else -> MaterialTheme.colorScheme.onSurfaceVariant }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(if (pnl >= 0) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown, null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text("${if (pnl >= 0) "+" else ""}₹${"%.2f".format(pnl)} (${"%.2f".format(pnlPercent)}%)",
            fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
    }
}