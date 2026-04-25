package com.neotrade.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neotrade.app.data.model.CandleData
import com.neotrade.app.ui.theme.NeoGreen
import com.neotrade.app.ui.theme.NeoRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CandlestickChart(
    candles: List<CandleData>,
    modifier: Modifier = Modifier,
    showVolume: Boolean = true
) {
    if (candles.isEmpty()) return

    val animProgress = remember { Animatable(0f) }
    var selectedIndex by remember { mutableIntStateOf(-1) }
    val textMeasurer = rememberTextMeasurer()
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    val gridLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    val crosshairColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)

    LaunchedEffect(candles) {
        animProgress.snapTo(0f)
        animProgress.animateTo(1f, tween(800))
    }

    // Selected candle info bar
    if (selectedIndex in candles.indices) {
        val candle = candles[selectedIndex]
        SelectedCandleInfo(candle = candle, timeFormat = timeFormat)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(if (showVolume) 280.dp else 220.dp)
            .pointerInput(candles) {
                detectTapGestures { offset ->
                    val pStart = 8.dp.toPx()
                    val pEnd = 50.dp.toPx()
                    val drawWidth = (size.width - pStart - pEnd).coerceAtLeast(1f)
                    val candleWidth = drawWidth / candles.size
                    val index = ((offset.x - pStart) / candleWidth).toInt().coerceIn(0, candles.size - 1)
                    selectedIndex = if (selectedIndex == index) -1 else index
                }
            }
            .pointerInput(candles) {
                detectHorizontalDragGestures { change, _ ->
                    val pStart = 8.dp.toPx()
                    val pEnd = 50.dp.toPx()
                    val drawWidth = (size.width - pStart - pEnd).coerceAtLeast(1f)
                    val candleWidth = drawWidth / candles.size
                    val index = ((change.position.x - pStart) / candleWidth).toInt().coerceIn(0, candles.size - 1)
                    selectedIndex = index
                }
            }
    ) {
        val pLeft = 8.dp.toPx()
        val pRight = 50.dp.toPx()
        val pTop = 8.dp.toPx()
        val pBottom = 8.dp.toPx()

        val drawWidth = (size.width - pLeft - pRight).coerceAtLeast(1f)
        val drawHeight = (size.height - pTop - pBottom).coerceAtLeast(1f)

        inset(pLeft, pTop, pRight, pBottom) {
            val chartHeight = if (showVolume) drawHeight * 0.72f else drawHeight * 0.88f
            val volumeHeight = if (showVolume) drawHeight * 0.18f else 0f
            val volumeTop = chartHeight + drawHeight * 0.06f

            val visibleCount = (candles.size * animProgress.value).toInt().coerceAtLeast(1)
            val visibleCandles = candles.take(visibleCount)

            val allPrices = visibleCandles.flatMap { listOf(it.high, it.low) }
            val minPrice = allPrices.min()
            val maxPrice = allPrices.max()
            val priceRange = (maxPrice - minPrice).coerceAtLeast(0.01)
            val maxVolume = visibleCandles.maxOf { it.volume }.coerceAtLeast(1L)

            val candleWidth = drawWidth / candles.size
            val bodyWidth = (candleWidth * 0.6f).coerceAtLeast(2f)

            // Grid lines
            drawGridLines(
                chartHeight = chartHeight,
                minPrice = minPrice,
                maxPrice = maxPrice,
                gridLineColor = gridLineColor,
                textColor = textColor,
                textMeasurer = textMeasurer
            )

            // Candles
            visibleCandles.forEachIndexed { index, candle ->
                val centerX = index * candleWidth + candleWidth / 2
                val isGreen = candle.close >= candle.open

                val bodyColor = if (isGreen) NeoGreen else NeoRed
                val wickColor = if (isGreen) NeoGreen.copy(alpha = 0.7f) else NeoRed.copy(alpha = 0.7f)

                val highY = ((maxPrice - candle.high) / priceRange * chartHeight).toFloat()
                val lowY = ((maxPrice - candle.low) / priceRange * chartHeight).toFloat()
                val openY = ((maxPrice - candle.open) / priceRange * chartHeight).toFloat()
                val closeY = ((maxPrice - candle.close) / priceRange * chartHeight).toFloat()

                val bodyTop = minOf(openY, closeY)
                val bodyBottom = maxOf(openY, closeY)
                val bodyH = (bodyBottom - bodyTop).coerceAtLeast(1f)

                // Wick (shadow line)
                drawLine(
                    color = wickColor,
                    start = Offset(centerX, highY),
                    end = Offset(centerX, lowY),
                    strokeWidth = 1.5f
                )

                // Body
                drawRect(
                    color = bodyColor,
                    topLeft = Offset(centerX - bodyWidth / 2, bodyTop),
                    size = Size(bodyWidth, bodyH)
                )

                // Volume bars
                if (showVolume) {
                    val volHeight = (candle.volume.toFloat() / maxVolume * volumeHeight)
                    drawRect(
                        color = bodyColor.copy(alpha = 0.3f),
                        topLeft = Offset(
                            centerX - bodyWidth / 2,
                            volumeTop + volumeHeight - volHeight
                        ),
                        size = Size(bodyWidth, volHeight)
                    )
                }
            }

            // Crosshair for selected candle
            if (selectedIndex in visibleCandles.indices) {
                val candle = visibleCandles[selectedIndex]
                val centerX = selectedIndex * candleWidth + candleWidth / 2
                val closeY = ((maxPrice - candle.close) / priceRange * chartHeight).toFloat()

                // Vertical line
                drawLine(
                    color = crosshairColor,
                    start = Offset(centerX, 0f),
                    end = Offset(centerX, drawHeight),
                    strokeWidth = 1f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                )

                // Horizontal line
                drawLine(
                    color = crosshairColor,
                    start = Offset(0f, closeY),
                    end = Offset(drawWidth, closeY),
                    strokeWidth = 1f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                )

                // Price label on right
                val priceText = "₹${"%.2f".format(candle.close)}"
                val textLayout = textMeasurer.measure(
                    text = priceText,
                    style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold)
                )
                drawRect(
                    color = if (candle.close >= candle.open) NeoGreen else NeoRed,
                    topLeft = Offset(drawWidth + 4f, closeY - textLayout.size.height / 2),
                    size = Size(textLayout.size.width + 8f, textLayout.size.height.toFloat() + 4f)
                )
                drawText(
                    textLayoutResult = textLayout,
                    topLeft = Offset(drawWidth + 8f, closeY - textLayout.size.height / 2 + 2f)
                )

                // Dot on candle
                drawCircle(
                    color = if (candle.close >= candle.open) NeoGreen else NeoRed,
                    radius = 5f,
                    center = Offset(centerX, closeY)
                )
                drawCircle(
                    color = Color.White,
                    radius = 3f,
                    center = Offset(centerX, closeY)
                )
            }

            // Time labels at bottom
            val labelCount = 4
            val step = (candles.size / labelCount).coerceAtLeast(1)
            for (i in 0 until labelCount) {
                val idx = i * step
                if (idx < visibleCandles.size) {
                    val x = idx * candleWidth + candleWidth / 2
                    val time = timeFormat.format(Date(visibleCandles[idx].timestamp))
                    val textLayoutResult = textMeasurer.measure(time, TextStyle(fontSize = 9.sp, color = textColor))
                    drawText(
                        textLayoutResult = textLayoutResult,
                        topLeft = Offset(x - 12f, drawHeight - 12f)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawGridLines(
    chartHeight: Float,
    minPrice: Double,
    maxPrice: Double,
    gridLineColor: Color,
    textColor: Color,
    textMeasurer: androidx.compose.ui.text.TextMeasurer
) {
    val gridCount = 4
    val priceRange = maxPrice - minPrice

    for (i in 0..gridCount) {
        val y = (chartHeight / gridCount) * i
        val price = maxPrice - (priceRange / gridCount) * i

        val priceLabel = "%.0f".format(price)
        val textLayout = textMeasurer.measure(priceLabel, TextStyle(fontSize = 9.sp, color = textColor))

        drawLine(
            color = gridLineColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 0.8f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 8f))
        )

        drawText(
            textLayoutResult = textLayout,
            topLeft = Offset(size.width + 6f, y - 6f)
        )
    }
}

@Composable
private fun SelectedCandleInfo(
    candle: CandleData,
    timeFormat: SimpleDateFormat
) {
    val isGreen = candle.close >= candle.open
    val accentColor = if (isGreen) NeoGreen else NeoRed

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accentColor.copy(alpha = 0.08f))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CandleInfoItem("O", "%.2f".format(candle.open), accentColor)
        CandleInfoItem("H", "%.2f".format(candle.high), accentColor)
        CandleInfoItem("L", "%.2f".format(candle.low), accentColor)
        CandleInfoItem("C", "%.2f".format(candle.close), accentColor)
        CandleInfoItem("Vol", formatVol(candle.volume), accentColor)

        Text(
            text = timeFormat.format(Date(candle.timestamp)),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = accentColor.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun CandleInfoItem(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$label ",
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = color.copy(alpha = 0.6f)
        )
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

private fun formatVol(volume: Long): String {
    return when {
        volume >= 10_000_000 -> "${"%.1f".format(volume / 10_000_000.0)}Cr"
        volume >= 100_000 -> "${"%.1f".format(volume / 100_000.0)}L"
        volume >= 1_000 -> "${"%.1f".format(volume / 1_000.0)}K"
        else -> volume.toString()
    }
}