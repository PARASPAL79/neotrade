package com.neotrade.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.decode.SvgDecoder
import coil.request.CachePolicy
import coil.request.ImageRequest

private val logoUrls = mapOf(
    "RELIANCE" to "https://s3-symbol-logo.tradingview.com/reliance-industries--big.svg",
    "TCS" to "https://s3-symbol-logo.tradingview.com/tata-consultancy-services--big.svg",
    "HDFCBANK" to "https://s3-symbol-logo.tradingview.com/hdfc-bank--big.svg",
    "INFY" to "https://s3-symbol-logo.tradingview.com/infosys--big.svg",
    "ICICIBANK" to "https://s3-symbol-logo.tradingview.com/icici-bank--big.svg",
    "HINDUNILVR" to "https://s3-symbol-logo.tradingview.com/hindustan-unilever--big.svg",
    "SBIN" to "https://s3-symbol-logo.tradingview.com/state-bank-of-india--big.svg",
    "BHARTIARTL" to "https://s3-symbol-logo.tradingview.com/bharti-airtel--big.svg",
    "KOTAKBANK" to "https://s3-symbol-logo.tradingview.com/kotak-mahindra-bank--big.svg",
    "ITC" to "https://s3-symbol-logo.tradingview.com/itc--big.svg",
    "LT" to "https://s3-symbol-logo.tradingview.com/larsen-and-toubro--big.svg",
    "AXISBANK" to "https://s3-symbol-logo.tradingview.com/axis-bank--big.svg",
    "BAJFINANCE" to "https://s3-symbol-logo.tradingview.com/bajaj-finance--big.svg",
    "MARUTI" to "https://s3-symbol-logo.tradingview.com/maruti-suzuki-india--big.svg",
    "TATAMOTORS" to "https://s3-symbol-logo.tradingview.com/tata-motors--big.svg",
    "SUNPHARMA" to "https://s3-symbol-logo.tradingview.com/sun-pharmaceutical-industries--big.svg",
    "TITAN" to "https://s3-symbol-logo.tradingview.com/titan--big.svg",
    "WIPRO" to "https://s3-symbol-logo.tradingview.com/wipro--big.svg",
    "ADANIENT" to "https://s3-symbol-logo.tradingview.com/adani-enterprises--big.svg",
    "POWERGRID" to "https://s3-symbol-logo.tradingview.com/power-grid-corp-of-india--big.svg",
    "TATASTEEL" to "https://s3-symbol-logo.tradingview.com/tata-steel--big.svg",
    "NTPC" to "https://s3-symbol-logo.tradingview.com/ntpc--big.svg",
    "ONGC" to "https://s3-symbol-logo.tradingview.com/oil-and-natural-gas--big.svg",
    "HCLTECH" to "https://s3-symbol-logo.tradingview.com/hcl-technologies--big.svg",
    "ASIANPAINT" to "https://s3-symbol-logo.tradingview.com/asian-paints--big.svg",
    "COALINDIA" to "https://s3-symbol-logo.tradingview.com/coal-india--big.svg",
    "JSWSTEEL" to "https://s3-symbol-logo.tradingview.com/jsw-steel--big.svg",
    "TECHM" to "https://s3-symbol-logo.tradingview.com/tech-mahindra--big.svg",
    "HINDALCO" to "https://s3-symbol-logo.tradingview.com/hindalco-industries--big.svg",
    "DRREDDY" to "https://s3-symbol-logo.tradingview.com/dr-reddys-laboratories--big.svg",
    "CIPLA" to "https://s3-symbol-logo.tradingview.com/cipla--big.svg",
    "APOLLOHOSP" to "https://s3-symbol-logo.tradingview.com/apollo-hospitals-enterprise--big.svg",
    "NESTLEIND" to "https://s3-symbol-logo.tradingview.com/nestle-india--big.svg",
    "BRITANNIA" to "https://s3-symbol-logo.tradingview.com/britannia-industries--big.svg",
    "HEROMOTOCO" to "https://s3-symbol-logo.tradingview.com/hero-motocorp--big.svg",
    "BPCL" to "https://s3-symbol-logo.tradingview.com/bharat-petroleum--big.svg",
    "ZOMATO" to "https://s3-symbol-logo.tradingview.com/zomato--big.svg",
    "DABUR" to "https://s3-symbol-logo.tradingview.com/dabur-india--big.svg",
    "IRCTC" to "https://s3-symbol-logo.tradingview.com/indian-railway-catering-and-tourism--big.svg",
    "BAJAJFINSV" to "https://s3-symbol-logo.tradingview.com/bajaj-finserv--big.svg",
    "INDUSINDBK" to "https://s3-symbol-logo.tradingview.com/indusind-bank--big.svg",
    "DIVISLAB" to "https://s3-symbol-logo.tradingview.com/divis-laboratories--big.svg",
    "EICHERMOT" to "https://s3-symbol-logo.tradingview.com/eicher-motors--big.svg",
    "GRASIM" to "https://s3-symbol-logo.tradingview.com/grasim-industries--big.svg",
    "TATACONSUM" to "https://s3-symbol-logo.tradingview.com/tata-consumer-products--big.svg",
    "BAJAJ-AUTO" to "https://s3-symbol-logo.tradingview.com/bajaj-auto--big.svg",
    "ULTRACEMCO" to "https://s3-symbol-logo.tradingview.com/ultratech-cement--big.svg",
    "VEDL" to "https://s3-symbol-logo.tradingview.com/vedanta--big.svg",
    "DELHIVERY" to "https://s3-symbol-logo.tradingview.com/delhivery--big.svg"
)

private data class BrandStyle(val c1: Color, val c2: Color, val letter: String)

private val brands = mapOf(
    "RELIANCE" to BrandStyle(Color(0xFF1565C0), Color(0xFF42A5F5), "R"),
    "TCS" to BrandStyle(Color(0xFF1A237E), Color(0xFF5C6BC0), "T"),
    "HDFCBANK" to BrandStyle(Color(0xFF004B87), Color(0xFF0277BD), "H"),
    "INFY" to BrandStyle(Color(0xFF0D47A1), Color(0xFF2196F3), "I"),
    "ICICIBANK" to BrandStyle(Color(0xFFB71C1C), Color(0xFFEF5350), "IC"),
    "HINDUNILVR" to BrandStyle(Color(0xFF1B5E20), Color(0xFF4CAF50), "HU"),
    "SBIN" to BrandStyle(Color(0xFF1A237E), Color(0xFF3F51B5), "SB"),
    "BHARTIARTL" to BrandStyle(Color(0xFFB71C1C), Color(0xFFE53935), "BA"),
    "KOTAKBANK" to BrandStyle(Color(0xFFE65100), Color(0xFFFF9800), "K"),
    "ITC" to BrandStyle(Color(0xFF1B5E20), Color(0xFF66BB6A), "IT"),
    "LT" to BrandStyle(Color(0xFF0D47A1), Color(0xFF1976D2), "LT"),
    "AXISBANK" to BrandStyle(Color(0xFF880E4F), Color(0xFFE91E63), "AX"),
    "BAJFINANCE" to BrandStyle(Color(0xFF01579B), Color(0xFF0288D1), "BF"),
    "MARUTI" to BrandStyle(Color(0xFF1A237E), Color(0xFF283593), "MS"),
    "TATAMOTORS" to BrandStyle(Color(0xFF0D47A1), Color(0xFF1565C0), "TM"),
    "SUNPHARMA" to BrandStyle(Color(0xFFE65100), Color(0xFFFB8C00), "SP"),
    "TITAN" to BrandStyle(Color(0xFF4A148C), Color(0xFF7B1FA2), "TI"),
    "WIPRO" to BrandStyle(Color(0xFF4A148C), Color(0xFF9C27B0), "W"),
    "ADANIENT" to BrandStyle(Color(0xFF1B5E20), Color(0xFF2E7D32), "AE"),
    "POWERGRID" to BrandStyle(Color(0xFF33691E), Color(0xFF689F38), "PG"),
    "TATASTEEL" to BrandStyle(Color(0xFF263238), Color(0xFF546E7A), "TS"),
    "NTPC" to BrandStyle(Color(0xFF1B5E20), Color(0xFF43A047), "NT"),
    "ONGC" to BrandStyle(Color(0xFFE65100), Color(0xFFEF6C00), "OG"),
    "HCLTECH" to BrandStyle(Color(0xFF0D47A1), Color(0xFF1E88E5), "HC"),
    "ULTRACEMCO" to BrandStyle(Color(0xFF37474F), Color(0xFF78909C), "UC"),
    "ASIANPAINT" to BrandStyle(Color(0xFFE65100), Color(0xFFFF5722), "AP"),
    "COALINDIA" to BrandStyle(Color(0xFF263238), Color(0xFF455A64), "CI"),
    "BAJAJFINSV" to BrandStyle(Color(0xFF01579B), Color(0xFF039BE5), "BJ"),
    "JSWSTEEL" to BrandStyle(Color(0xFF1A237E), Color(0xFF3949AB), "JS"),
    "TECHM" to BrandStyle(Color(0xFF4A148C), Color(0xFF6A1B9A), "TM"),
    "HINDALCO" to BrandStyle(Color(0xFF0D47A1), Color(0xFF1976D2), "HL"),
    "INDUSINDBK" to BrandStyle(Color(0xFF880E4F), Color(0xFFAD1457), "IB"),
    "DRREDDY" to BrandStyle(Color(0xFFB71C1C), Color(0xFFD32F2F), "DR"),
    "DIVISLAB" to BrandStyle(Color(0xFF1B5E20), Color(0xFF388E3C), "DL"),
    "CIPLA" to BrandStyle(Color(0xFFB71C1C), Color(0xFFE53935), "CP"),
    "EICHERMOT" to BrandStyle(Color(0xFF263238), Color(0xFF37474F), "EM"),
    "APOLLOHOSP" to BrandStyle(Color(0xFF0D47A1), Color(0xFF1565C0), "AH"),
    "NESTLEIND" to BrandStyle(Color(0xFFBF360C), Color(0xFFE64A19), "NE"),
    "BRITANNIA" to BrandStyle(Color(0xFF01579B), Color(0xFF0277BD), "BR"),
    "HEROMOTOCO" to BrandStyle(Color(0xFFB71C1C), Color(0xFFD32F2F), "HM"),
    "GRASIM" to BrandStyle(Color(0xFF880E4F), Color(0xFFC2185B), "GR"),
    "BPCL" to BrandStyle(Color(0xFFE65100), Color(0xFFF57C00), "BP"),
    "TATACONSUM" to BrandStyle(Color(0xFF0D47A1), Color(0xFF1976D2), "TC"),
    "BAJAJ-AUTO" to BrandStyle(Color(0xFF263238), Color(0xFF455A64), "BJ"),
    "ZOMATO" to BrandStyle(Color(0xFFB71C1C), Color(0xFFE53935), "ZO"),
    "DABUR" to BrandStyle(Color(0xFF1B5E20), Color(0xFF2E7D32), "DB"),
    "VEDL" to BrandStyle(Color(0xFF0D47A1), Color(0xFF1565C0), "VD"),
    "IRCTC" to BrandStyle(Color(0xFFE65100), Color(0xFFFF6D00), "IR"),
    "DELHIVERY" to BrandStyle(Color(0xFFB71C1C), Color(0xFFE53935), "DL")
)

private val fallbackGradients = listOf(
    Color(0xFF1565C0) to Color(0xFF42A5F5),
    Color(0xFF2E7D32) to Color(0xFF66BB6A),
    Color(0xFFAD1457) to Color(0xFFEC407A),
    Color(0xFF4527A0) to Color(0xFF7C4DFF),
    Color(0xFFEF6C00) to Color(0xFFFFA726),
    Color(0xFF00695C) to Color(0xFF26A69A)
)

@Composable
fun StockLogo(
    symbol: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val url = logoUrls[symbol]
    val context = LocalContext.current
    val cornerShape = RoundedCornerShape(size * 0.25f)

    if (url != null) {
        val request = remember(symbol) {
            ImageRequest.Builder(context)
                .data(url)
                .decoderFactory(SvgDecoder.Factory())
                .size(128, 128)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .crossfade(false)
                .build()
        }

        SubcomposeAsyncImage(
            model = request,
            contentDescription = symbol,
            modifier = modifier
                .size(size)
                .clip(cornerShape),
            contentScale = ContentScale.Crop,
            loading = { GradientFallback(symbol, size) },
            error = { GradientFallback(symbol, size) }
        )
    } else {
        GradientFallback(symbol, size, modifier)
    }
}

@Composable
private fun GradientFallback(
    symbol: String,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val brand = brands[symbol]
    val color1: Color
    val color2: Color
    val text: String

    if (brand != null) {
        color1 = brand.c1
        color2 = brand.c2
        text = brand.letter
    } else {
        val idx = kotlin.math.abs(symbol.hashCode()) % fallbackGradients.size
        color1 = fallbackGradients[idx].first
        color2 = fallbackGradients[idx].second
        text = symbol.take(2)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.25f))
            .background(Brush.linearGradient(listOf(color1, color2))),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = when {
                text.length == 1 -> (size.value * 0.40f).sp
                else -> (size.value * 0.30f).sp
            },
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )
    }
}