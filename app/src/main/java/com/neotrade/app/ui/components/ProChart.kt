package com.neotrade.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neotrade.app.data.model.CandleData
import com.neotrade.app.ui.theme.NeoGreen
import com.neotrade.app.ui.theme.NeoRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class ChartData(
    val candles: List<CandleData>,
    val minPrice: Double,
    val maxPrice: Double,
    val priceRange: Double,
    val maxVolume: Long,
    val smaPoints: List<Pair<Int, Double>>,
    val emaPoints: List<Pair<Int, Double>>
)

private fun precompute(candles: List<CandleData>): ChartData {
    if (candles.isEmpty()) return ChartData(emptyList(), 0.0, 0.0, 1.0, 1L, emptyList(), emptyList())

    val prices = candles.flatMap { listOf(it.high, it.low) }
    val minP = prices.min()
    val maxP = prices.max()
    val range = (maxP - minP).coerceAtLeast(0.01)
    val maxVol = candles.maxOf { it.volume }.coerceAtLeast(1L)

    val sma = if (candles.size >= 20) {
        (19 until candles.size).map { i ->
            var sum = 0.0
            for (j in (i - 19)..i) sum += candles[j].close
            i to sum / 20
        }
    } else emptyList()

    val ema = if (candles.size >= 2) {
        val k = 2.0 / 10
        val result = mutableListOf<Pair<Int, Double>>()
        var e = candles[0].close
        candles.forEachIndexed { i, c ->
            e = c.close * k + e * (1 - k)
            result.add(i to e)
        }
        result
    } else emptyList()

    return ChartData(candles, minP, maxP, range, maxVol, sma, ema)
}

@Composable
fun ProChart(
    candles: List<CandleData>,
    modifier: Modifier = Modifier,
    showSMA: Boolean = true,
    showEMA: Boolean = true,
    showVolume: Boolean = true
) {
    if (candles.isEmpty()) return

    val chartData = remember(candles) { precompute(candles) }
    var selectedIdx by remember { mutableIntStateOf(-1) }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
    val smaColor = Color(0xFFFFAB00).copy(alpha = 0.7f)
    val emaColor = Color(0xFF2962FF).copy(alpha = 0.7f)
    val crossColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)

    if (selectedIdx in candles.indices) {
        OHLCBar(candles[selectedIdx], timeFmt)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(if (showVolume) 300.dp else 240.dp)
            .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (candles.isEmpty()) return@detectTapGestures
                    val w = size.width.toFloat() / candles.size
                    val i = (offset.x / w).toInt().coerceIn(0, candles.size - 1)
                    selectedIdx = if (selectedIdx == i) -1 else i
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    if (candles.isEmpty()) return@detectDragGestures
                    val w = size.width.toFloat() / candles.size
                    selectedIdx = (change.position.x / w).toInt().coerceIn(0, candles.size - 1)
                }
            }
    ) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas

        val data = chartData
        if (data.candles.isEmpty()) return@Canvas

        val chartH = if (showVolume) size.height * 0.70f else size.height * 0.90f
        val volH = if (showVolume) size.height * 0.18f else 0f
        val volTop = chartH + size.height * 0.07f

        val candleW = size.width / data.candles.size.coerceAtLeast(1)
        val bodyW = (candleW * 0.55f).coerceAtLeast(2f)
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 6f))

        // Grid
        for (i in 0..4) {
            val y = (chartH / 4) * i
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 0.5f, pathEffect = dashEffect)
        }

        // SMA
        if (showSMA && data.smaPoints.size >= 2) {
            val path = Path()
            var first = true
            data.smaPoints.forEach { (i, avg) ->
                val x = (i * candleW + candleW / 2).coerceIn(0f, size.width)
                val y = ((data.maxPrice - avg) / data.priceRange * chartH).toFloat().coerceIn(0f, chartH)
                if (first) { path.moveTo(x, y); first = false }
                else path.lineTo(x, y)
            }
            drawPath(path, smaColor, style = Stroke(1.5f, cap = StrokeCap.Round))
        }

        // EMA
        if (showEMA && data.emaPoints.size >= 2) {
            val path = Path()
            var first = true
            data.emaPoints.forEach { (i, ema) ->
                val x = (i * candleW + candleW / 2).coerceIn(0f, size.width)
                val y = ((data.maxPrice - ema) / data.priceRange * chartH).toFloat().coerceIn(0f, chartH)
                if (first) { path.moveTo(x, y); first = false }
                else path.lineTo(x, y)
            }
            drawPath(path, emaColor, style = Stroke(1.5f, cap = StrokeCap.Round))
        }

        // Candles + Volume
        data.candles.forEachIndexed { i, c ->
            val cx = i * candleW + candleW / 2
            if (cx < 0 || cx > size.width) return@forEachIndexed

            val green = c.close >= c.open
            val color = if (green) NeoGreen else NeoRed

            val hY = ((data.maxPrice - c.high) / data.priceRange * chartH).toFloat().coerceIn(0f, chartH)
            val lY = ((data.maxPrice - c.low) / data.priceRange * chartH).toFloat().coerceIn(0f, chartH)
            val oY = ((data.maxPrice - c.open) / data.priceRange * chartH).toFloat().coerceIn(0f, chartH)
            val cY = ((data.maxPrice - c.close) / data.priceRange * chartH).toFloat().coerceIn(0f, chartH)

            val bTop = minOf(oY, cY)
            val bH = (maxOf(oY, cY) - bTop).coerceAtLeast(1f)

            // Wick
            drawLine(color.copy(alpha = 0.65f), Offset(cx, hY), Offset(cx, lY), 1f)
            // Body
            drawRect(color, Offset(cx - bodyW / 2, bTop), Size(bodyW, bH))

            // Volume
            if (showVolume && data.maxVolume > 0) {
                val vH = (c.volume.toFloat() / data.maxVolume * volH).coerceAtLeast(0f)
                drawRect(
                    color.copy(alpha = 0.2f),
                    Offset(cx - bodyW / 2, volTop + volH - vH),
                    Size(bodyW, vH)
                )
            }
        }

        // Crosshair
        if (selectedIdx in data.candles.indices) {
            val c = data.candles[selectedIdx]
            val cx = (selectedIdx * candleW + candleW / 2).coerceIn(0f, size.width)
            val cY = ((data.maxPrice - c.close) / data.priceRange * chartH).toFloat().coerceIn(0f, chartH)
            val dashCross = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))

            drawLine(crossColor, Offset(cx, 0f), Offset(cx, size.height), 0.8f, pathEffect = dashCross)
            drawLine(crossColor, Offset(0f, cY), Offset(size.width, cY), 0.8f, pathEffect = dashCross)

            val bgColor = if (c.close >= c.open) NeoGreen else NeoRed
            drawCircle(bgColor, 5f, Offset(cx, cY))
            drawCircle(Color.White, 2.5f, Offset(cx, cY))
        }
    }
}

@Composable
private fun OHLCBar(c: CandleData, fmt: SimpleDateFormat) {
    val green = c.close >= c.open
    val color = if (green) NeoGreen else NeoRed
    val chg = c.close - c.open
    val pct = if (c.open != 0.0) (chg / c.open) * 100 else 0.0

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.06f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OItem("O", c.open, color)
            OItem("H", c.high, color)
            OItem("L", c.low, color)
            OItem("C", c.close, color)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                "${if (chg >= 0) "+" else ""}${"%.2f".format(chg)} (${"%.2f".format(pct)}%)",
                fontSize = 9.sp, fontWeight = FontWeight.Bold, color = color
            )
            Text(
                fmt.format(Date(c.timestamp)),
                fontSize = 8.sp, color = color.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
private fun OItem(l: String, v: Double, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("$l ", fontSize = 8.sp, color = color.copy(alpha = 0.5f))
        Text("%.2f".format(v), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = color)
    }
}