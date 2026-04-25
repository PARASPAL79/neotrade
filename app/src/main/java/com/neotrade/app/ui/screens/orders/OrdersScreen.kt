package com.neotrade.app.ui.screens.orders

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.neotrade.app.data.model.Order
import com.neotrade.app.data.model.OrderSide
import com.neotrade.app.data.model.OrderStatus
import com.neotrade.app.ui.components.EmptyStateView
import com.neotrade.app.ui.theme.NeoBlue
import com.neotrade.app.ui.theme.NeoGold
import com.neotrade.app.ui.theme.NeoGreen
import com.neotrade.app.ui.theme.NeoRed
import com.neotrade.app.viewmodel.PortfolioViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OrdersScreen(
    viewModel: PortfolioViewModel = hiltViewModel()
) {
    val allOrders by viewModel.orders.collectAsState()
    val pendingOrders by viewModel.pendingOrders.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("All", "Pending", "Executed", "Cancelled")

    var isVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(100)
        isVisible = true
    }

    val filteredOrders = when (selectedTab) {
        0 -> allOrders
        1 -> allOrders.filter { it.status == OrderStatus.PENDING || it.status == OrderStatus.AMO_PENDING }
        2 -> allOrders.filter { it.status == OrderStatus.EXECUTED }
        3 -> allOrders.filter { it.status == OrderStatus.CANCELLED }
        else -> allOrders
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // ── Header ──
        AnimatedVisibility(
            visible = isVisible,
            enter = fadeIn(tween(400)) + slideInVertically(tween(400)) { -it }
        ) {
            OrdersHeader(
                totalOrders = allOrders.size,
                pendingCount = pendingOrders.size
            )
        }

        // ── Tabs ──
        AnimatedVisibility(
            visible = isVisible,
            enter = fadeIn(tween(400, delayMillis = 100))
        ) {
        Box(Modifier.padding(horizontal = 4.dp)) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    if (selectedTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            height = 3.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                divider = {}
            ) {
                tabs.forEachIndexed { index, title ->
                    val count = when (index) {
                        0 -> allOrders.size
                        1 -> allOrders.count { it.status == OrderStatus.PENDING || it.status == OrderStatus.AMO_PENDING }
                        2 -> allOrders.count { it.status == OrderStatus.EXECUTED }
                        3 -> allOrders.count { it.status == OrderStatus.CANCELLED }
                        else -> 0
                    }

                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = title,
                                    fontSize = 13.sp,
                                    fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                                )
                                if (count > 0) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (selectedTab == index) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.08f)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = count.toString(),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selectedTab == index) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
        }

        // ── Orders List ──
        if (filteredOrders.isEmpty()) {
            EmptyStateView(
                title = "No ${tabs[selectedTab].lowercase()} orders",
                subtitle = "Your orders will appear here when you trade"
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(filteredOrders) { index, order ->
                    AnimatedVisibility(
                        visible = isVisible,
                        enter = fadeIn(tween(400, delayMillis = 150 + index * 50)) +
                                slideInVertically(tween(400, delayMillis = 150 + index * 50)) { it / 2 }
                    ) {
                        OrderCard(
                            order = order,
                            onCancel = {
                                if (order.status == OrderStatus.PENDING || order.status == OrderStatus.AMO_PENDING) {
                                    viewModel.cancelOrder(order.id)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

// ══════════════════════════════════════
//  HEADER
// ══════════════════════════════════════

@Composable
private fun OrdersHeader(
    totalOrders: Int,
    pendingCount: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "Orders",
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
                letterSpacing = (-0.5).sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$totalOrders total · $pendingCount pending",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Filled.ListAlt,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
    }
}

// ══════════════════════════════════════
//  ORDER CARD
// ══════════════════════════════════════

@Composable
private fun OrderCard(
    order: Order,
    onCancel: () -> Unit
) {
    val isBuy = order.side == OrderSide.BUY
    val sideColor = if (isBuy) NeoGreen else NeoRed
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    val statusConfig = getStatusConfig(order.status)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Symbol badge
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(sideColor.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = order.symbol.take(2),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = sideColor
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = order.symbol,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(sideColor.copy(alpha = 0.1f))
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = order.side.name,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = sideColor
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${order.type.name.replace("_", "-")} · ${order.quantity} qty @ ₹${"%.2f".format(order.price)}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Cancel button for pending orders
                if (order.status == OrderStatus.PENDING || order.status == OrderStatus.AMO_PENDING) {
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Cancel",
                            tint = NeoRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Bottom row - Status & Time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Status badge
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusConfig.color.copy(alpha = 0.1f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = statusConfig.icon,
                        contentDescription = null,
                        tint = statusConfig.color,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = statusConfig.label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusConfig.color
                    )
                }

                // Time
                Text(
                    text = dateFormat.format(Date(order.executedAt ?: order.createdAt)),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }

            // Executed price info
            if (order.status == OrderStatus.EXECUTED && order.executedPrice != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(NeoGreen.copy(alpha = 0.05f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Executed @ ₹${"%.2f".format(order.executedPrice)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Value: ₹${"%,.2f".format(order.quantity * order.executedPrice)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// ══════════════════════════════════════
//  STATUS CONFIG
// ══════════════════════════════════════

private data class StatusConfig(
    val label: String,
    val icon: ImageVector,
    val color: Color
)

private fun getStatusConfig(status: OrderStatus): StatusConfig {
    return when (status) {
        OrderStatus.PENDING -> StatusConfig("Pending", Icons.Filled.Schedule, NeoGold)
        OrderStatus.AMO_PENDING -> StatusConfig("AMO Pending", Icons.Filled.Schedule, NeoGold)
        OrderStatus.EXECUTED -> StatusConfig("Executed", Icons.Filled.CheckCircle, NeoGreen)
        OrderStatus.CANCELLED -> StatusConfig("Cancelled", Icons.Filled.Cancel, NeoRed)
        OrderStatus.REJECTED -> StatusConfig("Rejected", Icons.Filled.ErrorOutline, NeoRed)
    }
}