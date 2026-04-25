package com.neotrade.app.ui.screens.home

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.neotrade.app.data.model.MarketIndex
import com.neotrade.app.data.model.StockQuote
import com.neotrade.app.data.model.Wallet
import com.neotrade.app.ui.components.LoadingScreen
import com.neotrade.app.ui.components.StockLogo
import com.neotrade.app.ui.theme.NeoBlue
import com.neotrade.app.ui.theme.NeoGold
import com.neotrade.app.ui.theme.NeoGreen
import com.neotrade.app.ui.theme.NeoRed
import com.neotrade.app.viewmodel.HomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onStockClick: (String) -> Unit,
    onSearchClick: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val indices by viewModel.indices.collectAsState()
    val allStocks by viewModel.allStocks.collectAsState()
    val gainers by viewModel.topGainers.collectAsState()
    val losers by viewModel.topLosers.collectAsState()
    val wallet by viewModel.wallet.collectAsState()
    val marketStatus by viewModel.marketStatus.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()

    if (isLoading && indices.isEmpty() && allStocks.isEmpty()) {
        LoadingScreen()
        return
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { viewModel.refresh() },
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item(key = "header") { GrowwTopBar(onSearchClick = onSearchClick) }
            item(key = "search") { GrowwSearchBar(onClick = onSearchClick) }

            if (!marketStatus.isOpen) {
                item(key = "status") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (marketStatus.isHoliday) NeoGold.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(if (marketStatus.isHoliday) Icons.Filled.WbSunny else Icons.Filled.NightsStay, null,
                            tint = if (marketStatus.isHoliday) NeoGold else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(marketStatus.message, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                            color = if (marketStatus.isHoliday) NeoGold else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Indices — click karo → TradingScreen khulega
            if (indices.isNotEmpty()) {
                item(key = "indices_title") {
                    Text("Market Indices", fontSize = 16.sp, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp))
                }

                item(key = "indices") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(indices, key = { it.name }) { index ->
                            GrowwIndexCard(index = index, onClick = {
                                // Navigate to TradingScreen with index symbol
                                val symbol = when (index.name) {
                                    "NIFTY 50" -> "NIFTY50"
                                    "BANK NIFTY" -> "BANKNIFTY"
                                    "SENSEX" -> "SENSEX"
                                    else -> "NIFTY50"
                                }
                                onStockClick(symbol)
                            })
                        }
                    }
                }
            }

            item(key = "wallet") { wallet?.let { GrowwWalletCard(it) } }

            if (allStocks.size > 5) {
                item(key = "most_bought_title") { GrowwSectionHeader("Most Bought on NeoTrade") }
                item(key = "most_bought") {
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(allStocks.take(8), key = { "mb_${it.symbol}" }) { quote ->
                            GrowwStockCard(quote = quote, onClick = { onStockClick(quote.symbol) })
                        }
                    }
                }
            }

            if (gainers.isNotEmpty()) {
                item(key = "gainer_title") { GrowwSectionHeader("Top Gainers") }
                itemsIndexed(gainers, key = { _, q -> "g_${q.symbol}" }) { index, quote ->
                    GrowwStockRow(quote = quote, onClick = { onStockClick(quote.symbol) })
                    if (index < gainers.size - 1) HorizontalDivider(Modifier.padding(start = 72.dp, end = 20.dp), thickness = 0.4.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
                }
            }

            if (losers.isNotEmpty()) {
                item(key = "loser_title") { GrowwSectionHeader("Top Losers") }
                itemsIndexed(losers, key = { _, q -> "l_${q.symbol}" }) { index, quote ->
                    GrowwStockRow(quote = quote, onClick = { onStockClick(quote.symbol) })
                    if (index < losers.size - 1) HorizontalDivider(Modifier.padding(start = 72.dp, end = 20.dp), thickness = 0.4.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
                }
            }

            if (allStocks.isNotEmpty()) {
                item(key = "all_title") { GrowwSectionHeader("All Stocks") }
                itemsIndexed(allStocks, key = { _, q -> "a_${q.symbol}" }) { index, quote ->
                    GrowwStockRow(quote = quote, onClick = { onStockClick(quote.symbol) })
                    if (index < allStocks.size - 1) HorizontalDivider(Modifier.padding(start = 72.dp, end = 20.dp), thickness = 0.4.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
                }
            }
        }
    }
}

@Composable
private fun GrowwTopBar(onSearchClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(Brush.linearGradient(listOf(NeoGreen, NeoBlue))), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.ShowChart, null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(10.dp))
            Row {
                Text("Neo", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground, letterSpacing = (-0.5).sp)
                Text("Trade", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = NeoGreen, letterSpacing = (-0.5).sp)
            }
        }
        IconButton(onClick = { }) { Icon(Icons.Filled.Notifications, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp)) }
    }
}

@Composable
private fun GrowwSearchBar(onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).clip(RoundedCornerShape(12.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text("Search stocks, mutual funds...", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun GrowwIndexCard(index: MarketIndex, onClick: () -> Unit) {
    val up = index.change >= 0
    val color = if (up) NeoGreen else NeoRed

    Card(modifier = Modifier.width(175.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent), shape = RoundedCornerShape(16.dp)) {
        Box(Modifier.fillMaxWidth()
            .background(if (up) Brush.verticalGradient(listOf(NeoGreen.copy(alpha = 0.06f), NeoGreen.copy(alpha = 0.02f)))
            else Brush.verticalGradient(listOf(NeoRed.copy(alpha = 0.06f), NeoRed.copy(alpha = 0.02f))))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)).padding(16.dp)) {
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(index.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                    Icon(if (up) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown, null, tint = color, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.height(10.dp))
                Text("%,.2f".format(index.value), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface, letterSpacing = (-0.3).sp)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${if (up) "+" else ""}${"%.2f".format(index.change)}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = color)
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.clip(RoundedCornerShape(6.dp)).background(color.copy(alpha = 0.12f)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                        Text("${if (up) "+" else ""}${"%.2f".format(index.changePercent)}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color)
                    }
                }
            }
        }
    }
}

@Composable
private fun GrowwWalletCard(wallet: Wallet) {
    val todayColor = when { wallet.todayPnl > 0 -> NeoGreen; wallet.todayPnl < 0 -> NeoRed; else -> MaterialTheme.colorScheme.onSurfaceVariant }
    val totalColor = when { wallet.totalPnl > 0 -> NeoGreen; wallet.totalPnl < 0 -> NeoRed; else -> MaterialTheme.colorScheme.onSurfaceVariant }

    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(NeoBlue.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.AccountBalanceWallet, null, tint = NeoBlue, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Virtual Balance", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("₹${"%,.2f".format(wallet.availableBalance)}", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(thickness = 0.4.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column { Text("Today's P&L", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.height(3.dp)); Text("${if (wallet.todayPnl >= 0) "+" else ""}₹${"%.2f".format(wallet.todayPnl)}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = todayColor) }
                Column(horizontalAlignment = Alignment.End) { Text("Total P&L", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.height(3.dp)); Text("${if (wallet.totalPnl >= 0) "+" else ""}₹${"%.2f".format(wallet.totalPnl)}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = totalColor) }
                Column(horizontalAlignment = Alignment.End) { Text("Used Margin", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.height(3.dp)); Text("₹${"%.0f".format(wallet.usedMargin)}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface) }
            }
        }
    }
}

@Composable
private fun GrowwSectionHeader(title: String) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 22.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Row(Modifier.clip(RoundedCornerShape(8.dp)).clickable { }.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("See all", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = NeoBlue)
            Spacer(Modifier.width(2.dp))
            Icon(Icons.Filled.ArrowForward, null, tint = NeoBlue, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun GrowwStockCard(quote: StockQuote, onClick: () -> Unit) {
    val up = quote.changePercent >= 0; val color = if (up) NeoGreen else NeoRed
    Card(Modifier.width(150.dp).clickable(onClick = onClick), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StockLogo(quote.symbol, size = 32.dp); Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) { Text(quote.symbol, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1); Text(quote.name, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            Spacer(Modifier.height(12.dp)); Text("₹${"%.2f".format(quote.lastPrice)}", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface); Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (up) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown, null, tint = color, modifier = Modifier.size(12.dp)); Spacer(Modifier.width(3.dp))
                Text("${if (up) "+" else ""}${"%.2f".format(quote.change)}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = color); Spacer(Modifier.width(4.dp))
                Box(Modifier.clip(RoundedCornerShape(4.dp)).background(color.copy(alpha = 0.1f)).padding(horizontal = 4.dp, vertical = 1.dp)) { Text("${if (up) "+" else ""}${"%.2f".format(quote.changePercent)}%", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color) }
            }
        }
    }
}

@Composable
private fun GrowwStockRow(quote: StockQuote, onClick: () -> Unit) {
    val up = quote.changePercent >= 0; val color = if (up) NeoGreen else NeoRed
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 13.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            StockLogo(quote.symbol, size = 40.dp); Spacer(Modifier.width(12.dp))
            Column { Text(quote.symbol, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface); Spacer(Modifier.height(2.dp)); Text(quote.name, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("₹${"%.2f".format(quote.lastPrice)}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface); Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (up) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown, null, tint = color, modifier = Modifier.size(12.dp)); Spacer(Modifier.width(3.dp))
                Text("${if (up) "+" else ""}${"%.2f".format(quote.change)}", fontSize = 11.sp, color = color, fontWeight = FontWeight.Medium); Spacer(Modifier.width(4.dp))
                Box(Modifier.clip(RoundedCornerShape(5.dp)).background(color.copy(alpha = 0.1f)).padding(horizontal = 5.dp, vertical = 1.dp)) { Text("${if (up) "+" else ""}${"%.2f".format(quote.changePercent)}%", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color) }
            }
        }
    }
}