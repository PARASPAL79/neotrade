package com.neotrade.app.ui.screens.orders

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neotrade.app.data.model.OrderSide
import com.neotrade.app.data.model.TradeHistory
import com.neotrade.app.ui.components.StockLogo
import com.neotrade.app.ui.theme.NeoBlue
import com.neotrade.app.ui.theme.NeoGold
import com.neotrade.app.ui.theme.NeoGreen
import com.neotrade.app.ui.theme.NeoRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class OrderLog(
    val type: String,
    val detail: String,
    val time: Long
)

@Composable
fun TradeDetailScreen(
    trade: TradeHistory,
    onBackClick: () -> Unit
) {
    val timeFmt = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
    val dateFmt = remember { SimpleDateFormat("dd/MM/yy", Locale.getDefault()) }
    val fullDateFmt = remember { SimpleDateFormat("dd MMM yy, hh:mm a", Locale.getDefault()) }

    val isBuy = trade.side == OrderSide.BUY
    val pnl = trade.pnl
    val pnlPercent = if (trade.price != 0.0 && trade.quantity > 0) {
        (pnl / (trade.price * trade.quantity)) * 100
    } else 0.0
    val pnlColor = when { pnl > 0 -> NeoGreen; pnl < 0 -> NeoRed; else -> MaterialTheme.colorScheme.onSurfaceVariant }

    // Generate order logs based on trade
    val orderLogs = remember(trade) {
        val logs = mutableListOf<OrderLog>()
        val baseTime = trade.executedAt

        logs.add(OrderLog(
            type = "(${if (isBuy) "Buy" else "Sell"}) Trade Placed",
            detail = "Price: ${"%.2f".format(trade.price)}",
            time = baseTime - 120_000 // 2 min before execution
        ))

        if (!isBuy && pnl != 0.0) {
            // For sell trades, show the entry
            val entryPrice = trade.price - (pnl / trade.quantity)
            logs.add(0, OrderLog(
                type = "(Buy) Trade Placed",
                detail = "Price: ${"%.2f".format(entryPrice)}",
                time = baseTime - 3600_000 // 1 hour before
            ))
        }

        logs.add(OrderLog(
            type = "Order Executed",
            detail = "Filled at ₹${"%.2f".format(trade.price)}",
            time = baseTime
        ))

        if (pnl != 0.0) {
            logs.add(OrderLog(
                type = if (pnl > 0) "Trade Closed (Profit)" else "Trade Closed (Loss)",
                detail = "${if (pnl > 0) "Target" else "Stoploss"} Hit: ${"%.2f".format(trade.price)}",
                time = baseTime + 60_000
            ))
        }

        logs.sortedBy { it.time }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // ── Top Bar ──
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Filled.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    StockLogo(trade.symbol, size = 32.dp)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(trade.symbol, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text(trade.name, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = { }) {
                    Icon(Icons.Filled.Share, "Share", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // ── Net Profit & Loss Card ──
        item {
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = pnlColor.copy(alpha = 0.06f)
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(18.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Net Profit & Loss: ",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "${if (pnl >= 0) "+" else ""}₹${"%.2f".format(pnl)} (${"%.2f".format(pnlPercent)}%)",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = pnlColor
                    )
                }
            }
        }

        // ── Trade Details Section ──
        item {
            Text(
                "Trade Details",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 12.dp)
            )
        }

        item {
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    DetailRow("Instrument", "${trade.symbol} · NSE")
                    DetailDivider()
                    DetailRow("Status", if (pnl > 0) "Target Hit" else if (pnl < 0) "Stoploss Hit" else "Executed",
                        valueColor = if (pnl > 0) NeoGreen else if (pnl < 0) NeoRed else NeoBlue)
                    DetailDivider()
                    DetailRow("Side", trade.side.name, valueColor = if (isBuy) NeoGreen else NeoRed)
                    DetailDivider()
                    DetailRow("Quantity", "${if (isBuy) "+" else "-"}${trade.quantity}")
                    DetailDivider()
                    DetailRow("Entry Price", "₹${"%.2f".format(
                        if (!isBuy && pnl != 0.0) trade.price - (pnl / trade.quantity) else trade.price
                    )}")
                    DetailDivider()
                    DetailRow("Exit Price", "₹${"%.2f".format(trade.price)}")

                    if (pnl != 0.0) {
                        DetailDivider()
                        val entryPrice = if (!isBuy && pnl != 0.0) trade.price - (pnl / trade.quantity) else trade.price
                        DetailRow("Stoploss", "₹${"%.2f".format(entryPrice * 0.97)}")
                        DetailDivider()
                        DetailRow("Target", "₹${"%.2f".format(entryPrice * 1.05)}")
                    }
                }
            }
        }

        // ── Additional Info ──
        item {
            Spacer(Modifier.height(8.dp))
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    DetailRow("Executed At", fullDateFmt.format(Date(trade.executedAt)))
                    DetailDivider()
                    DetailRow("Margin Used", "₹${"%,.2f".format(trade.price * trade.quantity)}")
                    DetailDivider()
                    DetailRow("Est. Charges", "₹${"%.2f".format(trade.price * trade.quantity * 0.002)}")
                    DetailDivider()
                    DetailRow("Exchange", "NSE")
                    DetailDivider()
                    DetailRow("Order Type", "MARKET")
                }
            }
        }

        // ── Order Logs Section ──
        item {
            Text(
                "Order Logs",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 12.dp)
            )
        }

        itemsIndexed(orderLogs) { index, log ->
            OrderLogItem(
                log = log,
                timeFmt = timeFmt,
                dateFmt = dateFmt,
                isFirst = index == 0,
                isLast = index == orderLogs.size - 1,
                pnlColor = pnlColor
            )
        }

        // ── Trade Note ──
        item {
            Spacer(Modifier.height(20.dp))
            Text(
                "Trade Journal",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 20.dp, bottom = 10.dp)
            )

            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "Add your notes about this trade...",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Spacer(Modifier.height(40.dp))
                }
            }
        }

        // ── Summary Bar ──
        item {
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    "${trade.symbol} · approx. price when trade was placed: ${"%.2f".format(trade.price)}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, valueColor: Color? = null) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor ?: MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DetailDivider() {
    HorizontalDivider(
        thickness = 0.4.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)
    )
}

@Composable
private fun OrderLogItem(
    log: OrderLog,
    timeFmt: SimpleDateFormat,
    dateFmt: SimpleDateFormat,
    isFirst: Boolean,
    isLast: Boolean,
    pnlColor: Color
) {
    val dotColor = when {
        log.type.contains("Profit") -> NeoGreen
        log.type.contains("Loss") || log.type.contains("Stoploss") -> NeoRed
        log.type.contains("Buy") -> NeoBlue
        log.type.contains("Sell") -> NeoRed
        log.type.contains("Modified") -> NeoGold
        else -> NeoBlue
    }

    val lineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)

    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 32.dp, end = 20.dp)
    ) {
        // Timeline column
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(70.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            // Vertical line
            if (!isLast) {
                Box(
                    Modifier
                        .width(1.5.dp)
                        .height(70.dp)
                        .padding(top = 12.dp)
                        .background(lineColor)
                        .align(Alignment.TopCenter)
                )
            }

            // Dot
            Box(
                Modifier
                    .padding(top = 4.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .align(Alignment.TopCenter)
            )
        }

        Spacer(Modifier.width(12.dp))

        // Content
        Column(Modifier.weight(1f).padding(bottom = 16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        log.type,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        log.detail,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        timeFmt.format(Date(log.time)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = NeoBlue
                    )
                    Text(
                        dateFmt.format(Date(log.time)),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}