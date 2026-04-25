package com.neotrade.app.ui.screens.portfolio

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.neotrade.app.data.model.OrderSide
import com.neotrade.app.data.model.TradeHistory
import com.neotrade.app.ui.components.StockLogo
import com.neotrade.app.ui.theme.NeoBlue
import com.neotrade.app.ui.theme.NeoGreen
import com.neotrade.app.ui.theme.NeoRed
import com.neotrade.app.viewmodel.PortfolioViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun AnalyticsDashboard(
    onBackClick: () -> Unit,
    viewModel: PortfolioViewModel = hiltViewModel()
) {
    val wallet by viewModel.wallet.collectAsState()
    val tradeHistory by viewModel.tradeHistory.collectAsState()

    var selectedPeriod by remember { mutableIntStateOf(0) }
    val periods = listOf("1W", "1M", "3M", "All")

    val filteredTrades = remember(tradeHistory, selectedPeriod) {
        val cal = Calendar.getInstance()
        val cutoff = when (selectedPeriod) {
            0 -> { cal.add(Calendar.DAY_OF_YEAR, -7); cal.timeInMillis }
            1 -> { cal.add(Calendar.MONTH, -1); cal.timeInMillis }
            2 -> { cal.add(Calendar.MONTH, -3); cal.timeInMillis }
            else -> 0L
        }
        tradeHistory.filter { it.executedAt >= cutoff }
    }

    val pnlData = remember(filteredTrades) { buildPnlTimeline(filteredTrades) }

    val topStocks = remember(filteredTrades) {
        filteredTrades
            .filter { it.pnl != 0.0 }
            .groupBy { it.symbol }
            .map { (symbol, trades) ->
                symbol to trades.sumOf { it.pnl }
            }
            .sortedByDescending { it.second }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // Header
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(Icons.Filled.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onSurface)
                }
                Text("Analytics", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
            }
        }

        // Total P&L Card
        item {
            TotalPnlCard(
                totalPnl = wallet?.totalPnl ?: 0.0,
                todayPnl = wallet?.todayPnl ?: 0.0,
                totalTrades = tradeHistory.size,
                winRate = calculateWinRate(tradeHistory)
            )
        }

        // Period Selector
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                periods.forEachIndexed { i, label ->
                    val sel = i == selectedPeriod
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) NeoBlue else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { selectedPeriod = i }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                            color = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // P&L Chart
        item {
            if (pnlData.isNotEmpty()) {
                PnlLineChart(data = pnlData, modifier = Modifier.padding(horizontal = 8.dp))
            } else {
                Box(
                    Modifier.fillMaxWidth().height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No trade data yet", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Stats Grid
        item {
            StatsGrid(tradeHistory = filteredTrades)
        }

        // Top Performers
        item {
            Text(
                "Top Performers", fontSize = 17.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 10.dp)
            )
        }

        if (topStocks.isEmpty()) {
            item {
                Box(
                    Modifier.fillMaxWidth().height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Start trading to see performance", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            topStocks.take(5).forEach { (symbol, pnl) ->
                item {
                    PerformerRow(symbol, pnl)
                }
            }
        }
    }
}

@Composable
private fun TotalPnlCard(totalPnl: Double, todayPnl: Double, totalTrades: Int, winRate: Double) {
    val pnlColor = when { totalPnl > 0 -> NeoGreen; totalPnl < 0 -> NeoRed; else -> MaterialTheme.colorScheme.onSurfaceVariant }

    Card(
        Modifier.fillMaxWidth().padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(18.dp)
    ) {
        Box(
            Modifier.fillMaxWidth().background(
                Brush.horizontalGradient(listOf(
                    pnlColor.copy(alpha = 0.08f),
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                ))
            ).padding(20.dp)
        ) {
            Column {
                Text("Total P&L", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (totalPnl >= 0) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown,
                        null, tint = pnlColor, modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${if (totalPnl >= 0) "+" else ""}₹${"%,.2f".format(totalPnl)}",
                        fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = pnlColor
                    )
                }

                Spacer(Modifier.height(18.dp))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    StatMini("Today's P&L", "${if (todayPnl >= 0) "+" else ""}₹${"%.0f".format(todayPnl)}",
                        if (todayPnl >= 0) NeoGreen else NeoRed)
                    StatMini("Total Trades", totalTrades.toString(), MaterialTheme.colorScheme.onSurface)
                    StatMini("Win Rate", "${"%.0f".format(winRate)}%",
                        if (winRate >= 50) NeoGreen else NeoRed)
                }
            }
        }
    }
}

@Composable
private fun StatMini(label: String, value: String, color: Color) {
    Column {
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun PnlLineChart(data: List<Pair<Long, Double>>, modifier: Modifier = Modifier) {
    val anim = remember { Animatable(0f) }
    val textMeasurer = rememberTextMeasurer()
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    val zeroLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)

    LaunchedEffect(data) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(800))
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
    ) {
        val pLeft = 8.dp.toPx()
        val pRight = 50.dp.toPx()
        val pTop = 8.dp.toPx()
        val pBottom = 20.dp.toPx()

        val drawWidth = (size.width - pLeft - pRight).coerceAtLeast(1f)
        val drawHeight = (size.height - pTop - pBottom).coerceAtLeast(1f)

        inset(pLeft, pTop, pRight, pBottom) {
            if (data.size < 2) return@inset

            val values = data.map { it.second }
            val maxV = values.max().coerceAtLeast(1.0)
            val minV = values.min().coerceAtMost(-1.0)
            val range = (maxV - minV).coerceAtLeast(1.0)

            // Zero line
            val zeroY = ((maxV - 0.0) / range * drawHeight).toFloat()
            drawLine(
                zeroLineColor,
                Offset(0f, zeroY), Offset(drawWidth, zeroY), 1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
            )

            // Grid lines
            for (i in 0..4) {
                val y = drawHeight * i / 4
                drawLine(gridColor, Offset(0f, y), Offset(drawWidth, y), 0.5f)
                val price = maxV - (range * i / 4)
                drawText(
                    textMeasurer, "%.0f".format(price), Offset(drawWidth + 4f, y - 5f),
                    TextStyle(fontSize = 8.sp, color = labelColor)
                )
            }

            val vis = (data.size * anim.value).toInt().coerceAtLeast(2)
            val points = data.take(vis).mapIndexed { i, (_, v) ->
                val x = if (data.size > 1) i.toFloat() / (data.size - 1) * drawWidth else 0f
                val y = ((maxV - v) / range * drawHeight).toFloat()
                Offset(x, y)
            }

            // Fill gradient
            val fillPath = Path().apply {
                moveTo(points.first().x, zeroY)
                points.forEach { lineTo(it.x, it.y) }
                lineTo(points.last().x, zeroY)
                close()
            }

            val lastPnl = data.last().second
            val fillColor = if (lastPnl >= 0) NeoGreen else NeoRed

            drawPath(
                fillPath,
                Brush.verticalGradient(listOf(fillColor.copy(alpha = 0.2f), Color.Transparent))
            )

            // Line
            val linePath = Path().apply {
                moveTo(points[0].x, points[0].y)
                for (i in 1 until points.size) {
                    val prev = points[i - 1]
                    val curr = points[i]
                    val midX = (prev.x + curr.x) / 2
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }
            drawPath(linePath, fillColor, style = Stroke(2.5f, cap = StrokeCap.Round))

            // End dot
            if (points.isNotEmpty()) {
                val last = points.last()
                drawCircle(fillColor, 5f, last)
                drawCircle(Color.White, 2.5f, last)
            }
        }
    }

}

@Composable
private fun StatsGrid(tradeHistory: List<TradeHistory>) {
    val totalBuys = tradeHistory.count { it.side == OrderSide.BUY }
    val totalSells = tradeHistory.count { it.side == OrderSide.SELL }
    val profitTrades = tradeHistory.count { it.pnl > 0 }
    val lossTrades = tradeHistory.count { it.pnl < 0 }
    val totalProfit = tradeHistory.filter { it.pnl > 0 }.sumOf { it.pnl }
    val totalLoss = tradeHistory.filter { it.pnl < 0 }.sumOf { it.pnl }
    val avgProfit = if (profitTrades > 0) totalProfit / profitTrades else 0.0
    val avgLoss = if (lossTrades > 0) totalLoss / lossTrades else 0.0

    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text("Statistics", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(10.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("Buy Orders", "$totalBuys", NeoGreen, Modifier.weight(1f))
            StatCard("Sell Orders", "$totalSells", NeoRed, Modifier.weight(1f))
        }

        Spacer(Modifier.height(8.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("Winning", "$profitTrades", NeoGreen, Modifier.weight(1f))
            StatCard("Losing", "$lossTrades", NeoRed, Modifier.weight(1f))
        }

        Spacer(Modifier.height(8.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("Avg Profit", "₹${"%.0f".format(avgProfit)}", NeoGreen, Modifier.weight(1f))
            StatCard("Avg Loss", "₹${"%.0f".format(avgLoss)}", NeoRed, Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = color)
        }
    }
}

@Composable
private fun PerformerRow(symbol: String, pnl: Double) {
    val color = if (pnl >= 0) NeoGreen else NeoRed

    Card(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StockLogo(symbol, size = 36.dp)
                Spacer(Modifier.width(10.dp))
                Text(symbol, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }

            Box(
                Modifier.clip(RoundedCornerShape(8.dp)).background(color.copy(alpha = 0.1f)).padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text("${if (pnl >= 0) "+" else ""}₹${"%.2f".format(pnl)}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color)
            }
        }
    }
}

private fun buildPnlTimeline(trades: List<TradeHistory>): List<Pair<Long, Double>> {
    if (trades.isEmpty()) return emptyList()

    val sorted = trades.sortedBy { it.executedAt }
    var cumPnl = 0.0
    val points = mutableListOf<Pair<Long, Double>>()

    points.add(sorted.first().executedAt to 0.0)

    sorted.forEach { trade ->
        cumPnl += trade.pnl
        points.add(trade.executedAt to cumPnl)
    }

    return points
}

private fun calculateWinRate(trades: List<TradeHistory>): Double {
    val sellTrades = trades.filter { it.pnl != 0.0 }
    if (sellTrades.isEmpty()) return 0.0
    val wins = sellTrades.count { it.pnl > 0 }
    return (wins.toDouble() / sellTrades.size) * 100
}