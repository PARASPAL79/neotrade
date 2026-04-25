package com.neotrade.app.ui.screens.trading

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.neotrade.app.data.model.OrderSide
import com.neotrade.app.data.model.OrderType
import com.neotrade.app.data.model.StockQuote
import com.neotrade.app.ui.components.LoadingScreen
import com.neotrade.app.ui.components.MarketClosedDialog
import com.neotrade.app.ui.components.ProChart
import com.neotrade.app.ui.components.StockLogo
import com.neotrade.app.ui.theme.DarkBackground
import com.neotrade.app.ui.theme.NeoBlue
import com.neotrade.app.ui.theme.NeoGold
import com.neotrade.app.ui.theme.NeoGreen
import com.neotrade.app.ui.theme.NeoRed
import com.neotrade.app.viewmodel.TradingEvent
import com.neotrade.app.viewmodel.TradingViewModel
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TradingScreen(
    symbol: String,
    onBackClick: () -> Unit,
    viewModel: TradingViewModel = hiltViewModel()
) {
    val quote by viewModel.quote.collectAsState()
    val candles by viewModel.candles.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isInWatchlist by viewModel.isInWatchlist.collectAsState()
    val selectedInterval by viewModel.selectedInterval.collectAsState()
    val marketStatus by viewModel.marketStatus.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var isVisible by remember { mutableStateOf(false) }
    var showOrderSheet by remember { mutableStateOf(false) }
    var orderSide by remember { mutableStateOf(OrderSide.BUY) }
    var showMarketClosedDialog by remember { mutableStateOf(false) }
    val isDark = MaterialTheme.colorScheme.background == DarkBackground

    LaunchedEffect(symbol) {
        viewModel.loadStock(symbol)
        delay(80)
        isVisible = true
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is TradingEvent.OrderPlaced -> snackbarHostState.showSnackbar(event.message)
                is TradingEvent.OrderFailed -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    if (isLoading && quote == null) {
        LoadingScreen()
        return
    }

    if (showMarketClosedDialog) {
        MarketClosedDialog(
            marketStatus = marketStatus,
            upcomingHolidays = viewModel.getUpcomingHolidays(),
            onDismiss = { showMarketClosedDialog = false },
            onPlaceAMO = { showMarketClosedDialog = false; showOrderSheet = true }
        )
    }

    if (showOrderSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOrderSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            OrderSheet(
                price = quote?.lastPrice ?: 0.0,
                symbol = symbol,
                name = quote?.name ?: "",
                side = orderSide,
                isMarketOpen = marketStatus.isOpen,
                onPlace = { side, type, qty, price ->
                    viewModel.placeOrder(side, type, qty, price)
                    showOrderSheet = false
                }
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            AnimatedVisibility(visible = isVisible, enter = fadeIn(tween(300)) + slideInVertically(tween(300)) { -it }) {
                TopSection(symbol, quote?.name ?: "", isInWatchlist, onBackClick, { viewModel.toggleWatchlist() })
            }

            AnimatedVisibility(visible = isVisible, enter = fadeIn(tween(300, delayMillis = 80))) {
                Column {
                    quote?.let { PriceRow(it) }
                    if (!marketStatus.isOpen) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 20.dp, vertical = 4.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(NeoGold.copy(alpha = 0.1f))
                                .clickable { showMarketClosedDialog = true }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.NightsStay, null, tint = NeoGold, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(marketStatus.message, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = NeoGold)
                            Spacer(Modifier.width(6.dp))
                            Text("AMO ›", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NeoBlue)
                        }
                    }
                }
            }

            LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 70.dp)) {
                item {
                    AnimatedVisibility(visible = isVisible, enter = fadeIn(tween(400, delayMillis = 150))) {
                        Column {
                            IntervalRow(selectedInterval) { viewModel.changeInterval(it) }
                            if (candles.isNotEmpty()) {
                                ProChart(candles = candles, showSMA = true, showEMA = true, showVolume = true)
                            }
                        }
                    }
                }

                item {
                    AnimatedVisibility(visible = isVisible, enter = fadeIn(tween(400, delayMillis = 250))) {
                        InfoTabs(quote = quote, symbol = symbol)
                    }
                }
            }

            AnimatedVisibility(visible = isVisible && quote != null, enter = slideInVertically(tween(300, delayMillis = 300)) { it }) {
                BottomBar(
                    isMarketOpen = marketStatus.isOpen,
                    onSell = {
                        orderSide = OrderSide.SELL
                        if (marketStatus.isOpen) showOrderSheet = true else showMarketClosedDialog = true
                    },
                    onBuy = {
                        orderSide = OrderSide.BUY
                        if (marketStatus.isOpen) showOrderSheet = true else showMarketClosedDialog = true
                    }
                )
            }
        }

        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
}

// ══════════════════════════════════════
//  TOP SECTION
// ══════════════════════════════════════

@Composable
private fun TopSection(symbol: String, name: String, inWatchlist: Boolean, onBack: () -> Unit, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onSurface) }
            StockLogo(symbol, size = 34.dp)
            Spacer(Modifier.width(8.dp))
            Column {
                Text("$symbol · NSE", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            }
        }
        IconButton(onClick = onToggle) {
            Icon(if (inWatchlist) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, "Watchlist",
                tint = if (inWatchlist) NeoGreen else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ══════════════════════════════════════
//  PRICE ROW
// ══════════════════════════════════════

@Composable
private fun PriceRow(q: StockQuote) {
    val up = q.change >= 0
    val color = if (up) NeoGreen else NeoRed

    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), verticalAlignment = Alignment.Bottom) {
        Text("₹${"%.2f".format(q.lastPrice)}", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground, letterSpacing = (-0.5).sp)
        Spacer(Modifier.width(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 3.dp)) {
            Icon(if (up) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown, null, tint = color, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(3.dp))
            Text("${if (up) "+" else ""}${"%.2f".format(q.change)} (${"%.2f".format(q.changePercent)}%)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = color)
        }
    }
}

// ══════════════════════════════════════
//  INTERVAL ROW
// ══════════════════════════════════════

@Composable
private fun IntervalRow(selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("1m", "5m", "15m", "1h", "1d").forEach { iv ->
            val sel = iv == selected
            val bg by animateColorAsState(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, tween(200), label = "bg")
            Box(
                Modifier.clip(RoundedCornerShape(8.dp)).background(bg).clickable { onSelect(iv) }.padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) { Text(iv.uppercase(), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

// ══════════════════════════════════════
//  INFO TABS
// ══════════════════════════════════════

@Composable
private fun InfoTabs(quote: StockQuote?, symbol: String) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Technicals", "F&O", "News")

    Column {
        TabRow(tab, containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.primary,
            indicator = { pos -> if (tab < pos.size) TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(pos[tab]), height = 3.dp, color = MaterialTheme.colorScheme.primary) },
            divider = {}, modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            tabs.forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t, fontSize = 13.sp, fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal) }) }
        }
        when (tab) {
            0 -> quote?.let { OverviewContent(it) }
            1 -> quote?.let { TechnicalsContent(it) }
            2 -> quote?.let { FnOContent(it, symbol) }
            3 -> NewsContent(symbol, quote?.name ?: symbol)
        }
    }
}

// ══════════════════════════════════════
//  OVERVIEW TAB
// ══════════════════════════════════════

@Composable
private fun OverviewContent(q: StockQuote) {
    Column(Modifier.padding(16.dp)) {
        Text("Performance", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(12.dp))
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(16.dp)) {
                InfoRow("Open", "₹${"%.2f".format(q.open)}"); InfoRow("High", "₹${"%.2f".format(q.high)}")
                InfoRow("Low", "₹${"%.2f".format(q.low)}"); InfoRow("Prev Close", "₹${"%.2f".format(q.previousClose)}")
                InfoRow("Volume", fmtVol(q.volume)); InfoRow("Exchange", q.exchange)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("Day Range", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(6.dp))
        DayBar(q.low, q.high, q.lastPrice)
    }
}

// ══════════════════════════════════════
//  TECHNICALS TAB
// ══════════════════════════════════════

@Composable
private fun TechnicalsContent(q: StockQuote) {
    val p = q.lastPrice; val pc = q.previousClose
    Column(Modifier.padding(16.dp)) {
        Text("Technical Indicators", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(10.dp))
        Indicator("RSI (14)", "56.3", "Neutral", MaterialTheme.colorScheme.onSurfaceVariant)
        Indicator("MACD", if (p > pc) "Bullish" else "Bearish", if (p > pc) "Buy" else "Sell", if (p > pc) NeoGreen else NeoRed)
        Indicator("SMA 20", "₹${"%.2f".format(p * 0.98)}", "Support", NeoGreen)
        Indicator("SMA 50", "₹${"%.2f".format(p * 0.95)}", "Support", NeoGreen)
        Indicator("EMA 9", "₹${"%.2f".format(p * 0.99)}", "Near", MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(14.dp)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Badge("Buy", "5", NeoGreen); Badge("Neutral", "3", MaterialTheme.colorScheme.onSurfaceVariant); Badge("Sell", "2", NeoRed)
            }
        }
    }
}

// ══════════════════════════════════════
//  F&O TAB (Options Chain)
// ══════════════════════════════════════

@Composable
private fun FnOContent(quote: StockQuote, symbol: String) {
    val price = quote.lastPrice
    val atmStrike = ((price / 50).roundToInt() * 50).toDouble()

    val strikes = remember(atmStrike) {
        (-5..5).map { offset ->
            val strike = atmStrike + (offset * 50)
            val distFromATM = abs(offset)
            val cePrice = ((price - strike).coerceAtLeast(0.0) + (8.0 - distFromATM * 0.8).coerceAtLeast(0.5))
            val pePrice = ((strike - price).coerceAtLeast(0.0) + (8.0 - distFromATM * 0.8).coerceAtLeast(0.5))
            val ceOI = ((50 - distFromATM * 3) * 1000L).coerceAtLeast(5000L)
            val peOI = ((40 - distFromATM * 2) * 1000L).coerceAtLeast(4000L)
            val ceChange = if (offset < 0) cePrice * 0.05 else -cePrice * 0.03
            val peChange = if (offset > 0) pePrice * 0.05 else -pePrice * 0.03

            OptionStrike(
                strike = strike,
                isATM = offset == 0,
                ceLTP = Math.round(cePrice * 100) / 100.0,
                ceChange = Math.round(ceChange * 100) / 100.0,
                ceOI = ceOI,
                peLTP = Math.round(pePrice * 100) / 100.0,
                peChange = Math.round(peChange * 100) / 100.0,
                peOI = peOI
            )
        }
    }

    Column(Modifier.padding(top = 12.dp)) {
        // Header
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Options Chain", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Box(
                Modifier.clip(RoundedCornerShape(6.dp)).background(NeoBlue.copy(alpha = 0.1f)).padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("Monthly Expiry", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = NeoBlue)
            }
        }

        // Spot price
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Spot: ₹${"%.2f".format(price)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("ATM: ${"%.0f".format(atmStrike)}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = NeoBlue)
        }

        Spacer(Modifier.height(8.dp))

        // Column headers
        Row(
            Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text("OI", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Text("LTP", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeoGreen, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Text("CALLS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeoGreen, modifier = Modifier.weight(0.6f), textAlign = TextAlign.End)
            Text("Strike", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Text("PUTS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeoRed, modifier = Modifier.weight(0.6f), textAlign = TextAlign.Start)
            Text("LTP", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeoRed, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Text("OI", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        }

        // Strikes
        strikes.forEach { strike ->
            OptionRow(strike)
            HorizontalDivider(thickness = 0.3.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
        }

        // Disclaimer
        Spacer(Modifier.height(12.dp))
        Text(
            "* Simulated options data for paper trading",
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(16.dp))
    }
}

data class OptionStrike(
    val strike: Double,
    val isATM: Boolean,
    val ceLTP: Double,
    val ceChange: Double,
    val ceOI: Long,
    val peLTP: Double,
    val peChange: Double,
    val peOI: Long
)

@Composable
private fun OptionRow(option: OptionStrike) {
    val bgColor = if (option.isATM) NeoBlue.copy(alpha = 0.06f) else Color.Transparent
    val ceColor = if (option.ceChange >= 0) NeoGreen else NeoRed
    val peColor = if (option.peChange >= 0) NeoGreen else NeoRed

    Row(
        Modifier
            .fillMaxWidth()
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // CE OI
        Text(fmtOI(option.ceOI), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)

        // CE LTP + Change
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("₹${"%.2f".format(option.ceLTP)}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text("${if (option.ceChange >= 0) "+" else ""}${"%.2f".format(option.ceChange)}", fontSize = 9.sp, color = ceColor)
        }

        // CE indicator
        Box(Modifier.weight(0.6f), contentAlignment = Alignment.CenterEnd) {
            if (option.ceLTP > 10) {
                Box(Modifier.size(6.dp).clip(RoundedCornerShape(3.dp)).background(NeoGreen.copy(alpha = 0.4f)))
            }
        }

        // Strike
        Box(
            Modifier.weight(1f).clip(RoundedCornerShape(6.dp))
                .background(if (option.isATM) NeoBlue.copy(alpha = 0.15f) else Color.Transparent)
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "${"%.0f".format(option.strike)}",
                fontSize = 13.sp,
                fontWeight = if (option.isATM) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (option.isATM) NeoBlue else MaterialTheme.colorScheme.onSurface
            )
        }

        // PE indicator
        Box(Modifier.weight(0.6f), contentAlignment = Alignment.CenterStart) {
            if (option.peLTP > 10) {
                Box(Modifier.size(6.dp).clip(RoundedCornerShape(3.dp)).background(NeoRed.copy(alpha = 0.4f)))
            }
        }

        // PE LTP + Change
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("₹${"%.2f".format(option.peLTP)}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text("${if (option.peChange >= 0) "+" else ""}${"%.2f".format(option.peChange)}", fontSize = 9.sp, color = peColor)
        }

        // PE OI
        Text(fmtOI(option.peOI), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
    }
}

// ══════════════════════════════════════
//  NEWS TAB
// ══════════════════════════════════════

@Composable
private fun NewsContent(symbol: String, stockName: String) {
    val news = remember(symbol) {
        listOf(
            NewsItem("$stockName reports strong Q3 results, beats street estimates", "Economic Times", "2h ago", true),
            NewsItem("Analysts upgrade $symbol target price to ₹${Random.nextInt(1500, 3001)}", "Moneycontrol", "4h ago", true),
            NewsItem("$stockName announces dividend of ₹${Random.nextInt(5, 26)} per share", "Livemint", "6h ago", true),
            NewsItem("FIIs increase stake in $symbol by ${"%.1f".format(Random.nextDouble(0.5, 2.5))}%", "Bloomberg Quint", "8h ago", false),
            NewsItem("$stockName to invest ₹${Random.nextInt(500, 5001)} Cr in new facility", "Business Standard", "12h ago", true),
            NewsItem("Mutual funds raise holdings in $symbol in March quarter", "Mint", "1d ago", true),
            NewsItem("$stockName signs strategic partnership for digital transformation", "NDTV Profit", "1d ago", true),
            NewsItem("Technical analysis: $symbol forms bullish pattern on daily chart", "TradingView", "2d ago", false),
            NewsItem("$stockName management commentary positive on growth outlook", "Reuters", "2d ago", true),
            NewsItem("Broker report: $symbol among top picks for next quarter", "CNBC TV18", "3d ago", true)
        )
    }

    Column(Modifier.padding(top = 12.dp)) {
        Text(
            "Latest News",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        news.forEachIndexed { index, item ->
            NewsRow(item)
            if (index < news.size - 1) {
                HorizontalDivider(
                    Modifier.padding(horizontal = 16.dp),
                    thickness = 0.4.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            "* Simulated news for paper trading",
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(16.dp))
    }
}

data class NewsItem(
    val title: String,
    val source: String,
    val time: String,
    val isPositive: Boolean
)

@Composable
private fun NewsRow(news: NewsItem) {
    val sentimentColor = if (news.isPositive) NeoGreen else NeoRed

    Row(
        Modifier
            .fillMaxWidth()
            .clickable { }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Sentiment dot
        Box(
            Modifier
                .padding(top = 6.dp)
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(sentimentColor)
        )

        Spacer(Modifier.width(12.dp))

        Column(Modifier.weight(1f)) {
            Text(
                news.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 20.sp
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(news.source, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = NeoBlue)
                Spacer(Modifier.width(8.dp))
                Text("·", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
                Text(news.time, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(sentimentColor.copy(alpha = 0.1f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        if (news.isPositive) "Bullish" else "Bearish",
                        fontSize = 9.sp, fontWeight = FontWeight.Bold, color = sentimentColor
                    )
                }
            }
        }
    }
}

// ══════════════════════════════════════
//  SHARED COMPONENTS
// ══════════════════════════════════════

@Composable
private fun InfoRow(l: String, v: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(l, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(v, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun DayBar(low: Double, high: Double, current: Double) {
    val pct = (((current - low) / (high - low).coerceAtLeast(0.01)).toFloat()).coerceIn(0f, 1f)
    Column {
        Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))) {
            Box(Modifier.fillMaxWidth(pct).height(5.dp).clip(RoundedCornerShape(3.dp)).background(if (pct > 0.5f) NeoGreen else NeoRed))
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("₹${"%.2f".format(low)}", fontSize = 11.sp, color = NeoRed, fontWeight = FontWeight.Medium)
            Text("₹${"%.2f".format(high)}", fontSize = 11.sp, color = NeoGreen, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun Indicator(name: String, value: String, signal: String, color: Color) {
    Card(Modifier.fillMaxWidth().padding(vertical = 3.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(10.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(name, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(value, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Box(Modifier.clip(RoundedCornerShape(5.dp)).background(color.copy(alpha = 0.12f)).padding(horizontal = 7.dp, vertical = 2.dp)) {
                    Text(signal, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color)
                }
            }
        }
    }
}

@Composable
private fun Badge(l: String, c: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(c, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = color)
        Text(l, fontSize = 11.sp, color = color.copy(alpha = 0.8f))
    }
}

// ══════════════════════════════════════
//  BOTTOM BAR
// ══════════════════════════════════════

@Composable
private fun BottomBar(isMarketOpen: Boolean, onSell: () -> Unit, onBuy: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        if (!isMarketOpen) {
            Row(
                Modifier.fillMaxWidth().background(NeoGold.copy(alpha = 0.08f)).padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.NightsStay, null, tint = NeoGold, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(6.dp))
                Text("Market closed · Orders placed as AMO", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = NeoGold)
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onSell, Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeoRed), border = BorderStroke(1.5.dp, NeoRed)
            ) { Text("Sell", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold) }
            Button(onClick = onBuy, Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeoGreen)
            ) { Text("Buy", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White) }
        }
    }
}

// ══════════════════════════════════════
//  ORDER SHEET
// ══════════════════════════════════════

@Composable
private fun OrderSheet(
    price: Double, symbol: String, name: String, side: OrderSide,
    isMarketOpen: Boolean, onPlace: (OrderSide, OrderType, Int, Double) -> Unit
) {
    var selSide by remember { mutableStateOf(side) }
    var selType by remember { mutableIntStateOf(0) }
    var qty by remember { mutableStateOf("1") }
    var prc by remember { mutableStateOf("%.2f".format(price)) }
    val types = listOf("MARKET", "LIMIT", "SL", "SL-M")

    LaunchedEffect(price) { if (selType == 0) prc = "%.2f".format(price) }

    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).padding(bottom = 28.dp)) {
        if (!isMarketOpen) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(NeoGold.copy(alpha = 0.1f)).padding(12.dp), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.NightsStay, null, tint = NeoGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("AMO · Executes at next market open", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = NeoGold)
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            StockLogo(symbol, size = 34.dp)
            Spacer(Modifier.width(10.dp))
            Column { Text(symbol, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface); Text(name, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }

        Spacer(Modifier.height(18.dp))

        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
            val buyBg by animateColorAsState(if (selSide == OrderSide.BUY) NeoGreen else Color.Transparent, tween(200), label = "b")
            val sellBg by animateColorAsState(if (selSide == OrderSide.SELL) NeoRed else Color.Transparent, tween(200), label = "s")
            Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(buyBg).clickable { selSide = OrderSide.BUY }.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                Text("BUY", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = if (selSide == OrderSide.BUY) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(sellBg).clickable { selSide = OrderSide.SELL }.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                Text("SELL", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = if (selSide == OrderSide.SELL) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(Modifier.height(14.dp))
        TabRow(selType, containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.primary,
            indicator = { pos -> if (selType < pos.size) TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(pos[selType]), height = 3.dp, color = MaterialTheme.colorScheme.primary) }, divider = {}
        ) { types.forEachIndexed { i, t -> Tab(selType == i, { selType = i }, text = { Text(t, fontSize = 11.sp, fontWeight = if (selType == i) FontWeight.Bold else FontWeight.Normal) }) } }

        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            InputField("Quantity", qty, { qty = it }, Modifier.weight(1f))
            InputField(if (selType == 0) "Price (Market)" else "Price", prc, { prc = it }, Modifier.weight(1f), enabled = selType != 0)
        }

        Spacer(Modifier.height(8.dp))
        val q = qty.toIntOrNull() ?: 0; val p = prc.toDoubleOrNull() ?: 0.0
        Text("Order value: ₹${"%,.2f".format(q * p)}", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(Modifier.height(14.dp))
        Button(
            onClick = {
                val qv = qty.toIntOrNull() ?: return@Button; val pv = prc.toDoubleOrNull() ?: return@Button
                val type = when (selType) { 0 -> OrderType.MARKET; 1 -> OrderType.LIMIT; 2 -> OrderType.SL; else -> OrderType.SL_M }
                onPlace(selSide, type, qv, pv)
            },
            Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = if (selSide == OrderSide.BUY) NeoGreen else NeoRed),
            shape = RoundedCornerShape(14.dp)
        ) {
            val prefix = if (!isMarketOpen) "AMO " else ""
            Text("$prefix${if (selSide == OrderSide.BUY) "BUY" else "SELL"} ${types[selType]}", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
    }
}

@Composable
private fun InputField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Column(modifier) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
        TextField(
            value = value, onValueChange = onChange, enabled = enabled, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant, unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                focusedIndicatorColor = MaterialTheme.colorScheme.primary, unfocusedIndicatorColor = Color.Transparent, cursorColor = MaterialTheme.colorScheme.primary
            ),
            shape = RoundedCornerShape(10.dp),
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        )
    }
}

private fun fmtVol(v: Long): String = when { v >= 10_000_000 -> "${"%.1f".format(v / 10_000_000.0)} Cr"; v >= 100_000 -> "${"%.1f".format(v / 100_000.0)} L"; v >= 1_000 -> "${"%.1f".format(v / 1_000.0)} K"; else -> v.toString() }

private fun fmtOI(v: Long): String = when { v >= 100_000 -> "${"%.1f".format(v / 1000.0)}K"; v >= 1_000 -> "${"%.1f".format(v / 1000.0)}K"; else -> v.toString() }