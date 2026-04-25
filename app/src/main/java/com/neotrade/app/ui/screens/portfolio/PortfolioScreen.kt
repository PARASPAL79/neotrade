package com.neotrade.app.ui.screens.portfolio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.neotrade.app.data.model.OrderSide
import com.neotrade.app.data.model.Position
import com.neotrade.app.data.model.TradeHistory
import com.neotrade.app.ui.components.EmptyStateView
import com.neotrade.app.ui.components.SectionHeader
import com.neotrade.app.ui.components.StockLogo
import com.neotrade.app.ui.theme.NeoBlue
import com.neotrade.app.ui.theme.NeoGreen
import com.neotrade.app.ui.theme.NeoRed
import com.neotrade.app.viewmodel.PortfolioEvent
import com.neotrade.app.viewmodel.PortfolioViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PortfolioScreen(
    onStockClick: (String) -> Unit,
    onAnalyticsClick: () -> Unit = {},
    onTradeClick: (TradeHistory) -> Unit = {},
    viewModel: PortfolioViewModel = hiltViewModel()
) {
    val positions by viewModel.positions.collectAsState()
    val wallet by viewModel.wallet.collectAsState()
    val totalInvested by viewModel.totalInvested.collectAsState()
    val currentValue by viewModel.currentValue.collectAsState()
    val totalPnl by viewModel.totalPnl.collectAsState()
    val totalPnlPercent by viewModel.totalPnlPercent.collectAsState()
    val tradeHistory by viewModel.tradeHistory.collectAsState()

    var isVisible by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    var showExitDialog by remember { mutableStateOf<Position?>(null) }
    var showSLDialog by remember { mutableStateOf<Position?>(null) }
    var showTGDialog by remember { mutableStateOf<Position?>(null) }

    LaunchedEffect(Unit) { delay(100); isVisible = true }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is PortfolioEvent.Success -> snackbarHostState.showSnackbar(event.message)
                is PortfolioEvent.Error -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    // Exit Dialog
    showExitDialog?.let { position ->
        AlertDialog(
            onDismissRequest = { showExitDialog = null },
            title = { Text("Exit Position", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Close ${position.symbol} position?")
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Qty: ${position.quantity}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Avg: ₹${"%.2f".format(position.averagePrice)}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("CMP: ₹${"%.2f".format(position.currentPrice)}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val c = if (position.pnl >= 0) NeoGreen else NeoRed
                        Text("P&L: ${if (position.pnl >= 0) "+" else ""}₹${"%.2f".format(position.pnl)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c)
                    }
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.exitPosition(position.symbol); showExitDialog = null },
                    colors = ButtonDefaults.buttonColors(containerColor = NeoRed)
                ) { Text("Exit Now", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showExitDialog = null }) { Text("Cancel") } }
        )
    }

    // SL Dialog
    showSLDialog?.let { position ->
        var slValue by remember { mutableStateOf(if (position.stopLoss > 0) "%.2f".format(position.stopLoss) else "") }
        AlertDialog(
            onDismissRequest = { showSLDialog = null },
            title = { Text("Set Stop Loss", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("${position.symbol} · Avg ₹${"%.2f".format(position.averagePrice)}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(value = slValue, onValueChange = { slValue = it }, label = { Text("Stop Loss Price") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (slValue.toDoubleOrNull() != null && slValue.toDouble() > 0) {
                        val loss = (position.averagePrice - slValue.toDouble()) * position.quantity
                        Spacer(Modifier.height(6.dp))
                        Text("Max Loss: ₹${"%.2f".format(loss)}", fontSize = 12.sp, color = NeoRed, fontWeight = FontWeight.Medium)
                    }
                }
            },
            confirmButton = {
                Button(onClick = { slValue.toDoubleOrNull()?.let { viewModel.updateStopLoss(position.symbol, it); showSLDialog = null } },
                    colors = ButtonDefaults.buttonColors(containerColor = NeoRed)
                ) { Text("Set SL", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                if (position.stopLoss > 0) TextButton(onClick = { viewModel.updateStopLoss(position.symbol, 0.0); showSLDialog = null }) { Text("Remove SL", color = NeoRed) }
                else TextButton(onClick = { showSLDialog = null }) { Text("Cancel") }
            }
        )
    }

    // TG Dialog
    showTGDialog?.let { position ->
        var tgValue by remember { mutableStateOf(if (position.target > 0) "%.2f".format(position.target) else "") }
        AlertDialog(
            onDismissRequest = { showTGDialog = null },
            title = { Text("Set Target", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("${position.symbol} · Avg ₹${"%.2f".format(position.averagePrice)}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(value = tgValue, onValueChange = { tgValue = it }, label = { Text("Target Price") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (tgValue.toDoubleOrNull() != null && tgValue.toDouble() > 0) {
                        val profit = (tgValue.toDouble() - position.averagePrice) * position.quantity
                        Spacer(Modifier.height(6.dp))
                        Text("Expected Profit: ₹${"%.2f".format(profit)}", fontSize = 12.sp, color = NeoGreen, fontWeight = FontWeight.Medium)
                    }
                }
            },
            confirmButton = {
                Button(onClick = { tgValue.toDoubleOrNull()?.let { viewModel.updateTarget(position.symbol, it); showTGDialog = null } },
                    colors = ButtonDefaults.buttonColors(containerColor = NeoGreen)
                ) { Text("Set Target", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                if (position.target > 0) TextButton(onClick = { viewModel.updateTarget(position.symbol, 0.0); showTGDialog = null }) { Text("Remove TG", color = NeoRed) }
                else TextButton(onClick = { showTGDialog = null }) { Text("Cancel") }
            }
        )
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                AnimatedVisibility(visible = isVisible, enter = fadeIn(tween(400)) + slideInVertically(tween(400)) { -it }) {
                    PortfolioHeader(onAnalyticsClick = onAnalyticsClick)
                }
            }

            item {
                AnimatedVisibility(visible = isVisible, enter = fadeIn(tween(500, delayMillis = 100)) + slideInVertically(tween(500, delayMillis = 100)) { it / 2 }) {
                    SummaryCard(totalInvested, currentValue, totalPnl, totalPnlPercent, wallet?.availableBalance ?: 0.0)
                }
            }

            item {
                AnimatedVisibility(visible = isVisible, enter = fadeIn(tween(500, delayMillis = 200))) {
                    SectionHeader(title = "Open Positions (${positions.size})")
                }
            }

            if (positions.isEmpty()) {
                item { EmptyStateView("No open positions", "Start trading to see positions here", Modifier.height(200.dp)) }
            } else {
                itemsIndexed(positions, key = { _, p -> p.symbol }) { index, position ->
                    AnimatedVisibility(
                        visible = isVisible,
                        enter = fadeIn(tween(400, delayMillis = 250 + index * 50)) + slideInVertically(tween(400, delayMillis = 250 + index * 50)) { it / 2 }
                    ) {
                        PositionCard(
                            position = position,
                            onClick = { onStockClick(position.symbol) },
                            onExit = { showExitDialog = position },
                            onSetSL = { showSLDialog = position },
                            onSetTG = { showTGDialog = position },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            item {
                AnimatedVisibility(visible = isVisible, enter = fadeIn(tween(500, delayMillis = 400))) {
                    SectionHeader(title = "Recent Trades")
                }
            }

            if (tradeHistory.isEmpty()) {
                item { EmptyStateView("No trades yet", "Your executed trades will appear here", Modifier.height(150.dp)) }
            } else {
                itemsIndexed(tradeHistory.take(20), key = { _, t -> t.id }) { index, trade ->
                    AnimatedVisibility(
                        visible = isVisible,
                        enter = fadeIn(tween(400, delayMillis = 450 + index * 40)) + slideInVertically(tween(400, delayMillis = 450 + index * 40)) { it / 2 }
                    ) {
                        TradeItem(
                            trade = trade,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp),
                            onClick = { onTradeClick(trade) }
                        )
                    }
                }
            }
        }

        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun PortfolioHeader(onAnalyticsClick: () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text("Portfolio", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground, letterSpacing = (-0.5).sp)
            Spacer(Modifier.height(2.dp))
            Text("Your investments at a glance", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onAnalyticsClick) {
            Icon(Icons.Filled.Analytics, "Analytics", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
        }
    }
}

@Composable
private fun SummaryCard(invested: Double, current: Double, pnl: Double, pnlPct: Double, available: Double) {
    val pnlColor = when { pnl > 0 -> NeoGreen; pnl < 0 -> NeoRed; else -> MaterialTheme.colorScheme.onSurfaceVariant }

    Card(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent), shape = RoundedCornerShape(18.dp)
    ) {
        Box(
            Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f)
            ))).padding(20.dp)
        ) {
            Column {
                Text("Current Value", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text("₹${"%,.2f".format(current)}", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface, letterSpacing = (-0.5).sp)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (pnl >= 0) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown, null, tint = pnlColor, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Box(Modifier.clip(RoundedCornerShape(8.dp)).background(pnlColor.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text("${if (pnl >= 0) "+" else ""}₹${"%,.2f".format(pnl)} (${"%+.2f".format(pnlPct)}%)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = pnlColor)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column { Text("Invested", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.height(3.dp)); Text("₹${"%,.2f".format(invested)}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface) }
                    Column { Text("Available", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.height(3.dp)); Text("₹${"%,.2f".format(available)}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface) }
                }
            }
        }
    }
}

@Composable
private fun PositionCard(
    position: Position, onClick: () -> Unit,
    onExit: () -> Unit, onSetSL: () -> Unit, onSetTG: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val up = position.pnl >= 0
    val pnlColor = if (up) NeoGreen else NeoRed

    Card(
        modifier.fillMaxWidth().clickable(onClick = onClick).animateContentSize(tween(300)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(14.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    StockLogo(position.symbol, size = 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(position.symbol, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${position.quantity} shares", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(6.dp))
                            Box(Modifier.clip(RoundedCornerShape(4.dp)).background(if (position.side == OrderSide.BUY) NeoGreen.copy(alpha = 0.1f) else NeoRed.copy(alpha = 0.1f)).padding(horizontal = 6.dp, vertical = 1.dp)) {
                                Text(position.side.name, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (position.side == OrderSide.BUY) NeoGreen else NeoRed)
                            }
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("₹${"%.2f".format(position.currentPrice)}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(3.dp))
                    Box(Modifier.clip(RoundedCornerShape(6.dp)).background(pnlColor.copy(alpha = 0.12f)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                        Text("${if (up) "+" else ""}₹${"%.2f".format(position.pnl)} (${"%+.2f".format(position.pnlPercent)}%)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = pnlColor)
                    }
                }
            }

            if (position.stopLoss > 0 || position.target > 0) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (position.stopLoss > 0) {
                        Box(Modifier.clip(RoundedCornerShape(6.dp)).background(NeoRed.copy(alpha = 0.08f)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Shield, null, tint = NeoRed, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("SL: ₹${"%.2f".format(position.stopLoss)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NeoRed)
                            }
                        }
                    }
                    if (position.target > 0) {
                        Box(Modifier.clip(RoundedCornerShape(6.dp)).background(NeoGreen.copy(alpha = 0.08f)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.GpsFixed, null, tint = NeoGreen, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("TG: ₹${"%.2f".format(position.target)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NeoGreen)
                            }
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(top = 8.dp), horizontalArrangement = Arrangement.Center) {
                Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
            }

            if (expanded) {
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    DetailItem("Avg Price", "₹${"%.2f".format(position.averagePrice)}")
                    DetailItem("Current", "₹${"%.2f".format(position.currentPrice)}")
                    DetailItem("Invested", "₹${"%,.0f".format(position.averagePrice * position.quantity)}")
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onSetSL, Modifier.weight(1f).height(38.dp), shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeoRed),
                        border = BorderStroke(1.dp, NeoRed.copy(alpha = 0.5f)), contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(Icons.Filled.Shield, null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (position.stopLoss > 0) "Edit SL" else "Set SL", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onSetTG, Modifier.weight(1f).height(38.dp), shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeoGreen),
                        border = BorderStroke(1.dp, NeoGreen.copy(alpha = 0.5f)), contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(Icons.Filled.GpsFixed, null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (position.target > 0) "Edit TG" else "Set TG", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onExit, Modifier.weight(1f).height(38.dp), shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeoRed), contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(Icons.Filled.Close, null, modifier = Modifier.size(14.dp), tint = Color.White)
                        Spacer(Modifier.width(4.dp))
                        Text("Exit", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailItem(label: String, value: String) {
    Column {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun TradeItem(trade: TradeHistory, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    val isBuy = trade.side == OrderSide.BUY
    val sideColor = if (isBuy) NeoGreen else NeoRed
    val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Card(
        modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StockLogo(trade.symbol, size = 36.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(trade.symbol, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.width(6.dp))
                        Box(Modifier.clip(RoundedCornerShape(4.dp)).background(sideColor.copy(alpha = 0.1f)).padding(horizontal = 5.dp, vertical = 1.dp)) {
                            Text(trade.side.name, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = sideColor)
                        }
                    }
                    Text("${trade.quantity} × ₹${"%.2f".format(trade.price)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(dateFormat.format(Date(trade.executedAt)), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                if (trade.pnl != 0.0) {
                    val c = if (trade.pnl >= 0) NeoGreen else NeoRed
                    Text("${if (trade.pnl >= 0) "+" else ""}₹${"%.2f".format(trade.pnl)}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c)
                }
                Text("View ›", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = NeoBlue)
            }
        }
    }
}