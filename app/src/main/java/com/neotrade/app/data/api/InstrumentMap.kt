package com.neotrade.app.data.api

object InstrumentMap {

    private val equityMap = mapOf(
        "RELIANCE" to "NSE_EQ|INE002A01018",
        "TCS" to "NSE_EQ|INE467B01029",
        "HDFCBANK" to "NSE_EQ|INE040A01034",
        "INFY" to "NSE_EQ|INE009A01021",
        "ICICIBANK" to "NSE_EQ|INE090A01021",
        "HINDUNILVR" to "NSE_EQ|INE030A01027",
        "SBIN" to "NSE_EQ|INE062A01020",
        "BHARTIARTL" to "NSE_EQ|INE397D01024",
        "KOTAKBANK" to "NSE_EQ|INE237A01028",
        "ITC" to "NSE_EQ|INE154A01025",
        "LT" to "NSE_EQ|INE018A01030",
        "AXISBANK" to "NSE_EQ|INE238A01034",
        "BAJFINANCE" to "NSE_EQ|INE296A01024",
        "MARUTI" to "NSE_EQ|INE585B01010",
        "TATAMOTORS" to "NSE_EQ|INE155A01022",
        "SUNPHARMA" to "NSE_EQ|INE044A01036",
        "TITAN" to "NSE_EQ|INE280A01028",
        "WIPRO" to "NSE_EQ|INE075A01022",
        "ADANIENT" to "NSE_EQ|INE423A01024",
        "POWERGRID" to "NSE_EQ|INE752E01010",
        "TATASTEEL" to "NSE_EQ|INE081A01020",
        "NTPC" to "NSE_EQ|INE733E01010",
        "ONGC" to "NSE_EQ|INE213A01029",
        "HCLTECH" to "NSE_EQ|INE860A01027",
        "ULTRACEMCO" to "NSE_EQ|INE481G01011",
        "ASIANPAINT" to "NSE_EQ|INE021A01026",
        "COALINDIA" to "NSE_EQ|INE522F01014",
        "BAJAJFINSV" to "NSE_EQ|INE918I01026",
        "JSWSTEEL" to "NSE_EQ|INE019A01038",
        "TECHM" to "NSE_EQ|INE669C01036",
        "HINDALCO" to "NSE_EQ|INE038A01020",
        "INDUSINDBK" to "NSE_EQ|INE095A01012",
        "DRREDDY" to "NSE_EQ|INE089A01023",
        "DIVISLAB" to "NSE_EQ|INE361B01024",
        "CIPLA" to "NSE_EQ|INE059A01026",
        "EICHERMOT" to "NSE_EQ|INE066A01021",
        "APOLLOHOSP" to "NSE_EQ|INE437A01024",
        "NESTLEIND" to "NSE_EQ|INE239A01016",
        "BRITANNIA" to "NSE_EQ|INE216A01030",
        "HEROMOTOCO" to "NSE_EQ|INE158A01026",
        "GRASIM" to "NSE_EQ|INE047A01021",
        "BPCL" to "NSE_EQ|INE029A01011",
        "TATACONSUM" to "NSE_EQ|INE192A01025",
        "BAJAJ-AUTO" to "NSE_EQ|INE917I01010",
        "ZOMATO" to "NSE_EQ|INE758T01015",
        "DABUR" to "NSE_EQ|INE016A01026",
        "VEDL" to "NSE_EQ|INE205A01025",
        "IRCTC" to "NSE_EQ|INE335Y01020",
        "DELHIVERY" to "NSE_EQ|INE148O01028"
    )

    private val indexMap = mapOf(
        "NIFTY 50" to "NSE_INDEX|Nifty 50",
        "BANK NIFTY" to "NSE_INDEX|Nifty Bank",
        "SENSEX" to "BSE_INDEX|SENSEX"
    )

    private val nameMap = mapOf(
        "RELIANCE" to "Reliance Industries",
        "TCS" to "Tata Consultancy Services",
        "HDFCBANK" to "HDFC Bank",
        "INFY" to "Infosys",
        "ICICIBANK" to "ICICI Bank",
        "HINDUNILVR" to "Hindustan Unilever",
        "SBIN" to "State Bank of India",
        "BHARTIARTL" to "Bharti Airtel",
        "KOTAKBANK" to "Kotak Mahindra Bank",
        "ITC" to "ITC Limited",
        "LT" to "Larsen & Toubro",
        "AXISBANK" to "Axis Bank",
        "BAJFINANCE" to "Bajaj Finance",
        "MARUTI" to "Maruti Suzuki",
        "TATAMOTORS" to "Tata Motors",
        "SUNPHARMA" to "Sun Pharma",
        "TITAN" to "Titan Company",
        "WIPRO" to "Wipro",
        "ADANIENT" to "Adani Enterprises",
        "POWERGRID" to "Power Grid Corp",
        "TATASTEEL" to "Tata Steel",
        "NTPC" to "NTPC Limited",
        "ONGC" to "ONGC",
        "HCLTECH" to "HCL Technologies",
        "ULTRACEMCO" to "UltraTech Cement",
        "ASIANPAINT" to "Asian Paints",
        "COALINDIA" to "Coal India",
        "BAJAJFINSV" to "Bajaj Finserv",
        "JSWSTEEL" to "JSW Steel",
        "TECHM" to "Tech Mahindra",
        "HINDALCO" to "Hindalco Industries",
        "INDUSINDBK" to "IndusInd Bank",
        "DRREDDY" to "Dr Reddy's Labs",
        "DIVISLAB" to "Divi's Laboratories",
        "CIPLA" to "Cipla",
        "EICHERMOT" to "Eicher Motors",
        "APOLLOHOSP" to "Apollo Hospitals",
        "NESTLEIND" to "Nestle India",
        "BRITANNIA" to "Britannia Industries",
        "HEROMOTOCO" to "Hero MotoCorp",
        "GRASIM" to "Grasim Industries",
        "BPCL" to "Bharat Petroleum",
        "TATACONSUM" to "Tata Consumer",
        "BAJAJ-AUTO" to "Bajaj Auto",
        "ZOMATO" to "Zomato",
        "DABUR" to "Dabur India",
        "VEDL" to "Vedanta Limited",
        "IRCTC" to "IRCTC",
        "DELHIVERY" to "Delhivery"
    )

    fun getInstrumentKey(symbol: String): String? = equityMap[symbol]

    fun getInstrumentKeys(symbols: List<String>): String {
        return symbols.mapNotNull { equityMap[it] }.joinToString(",")
    }

    fun getIndexKeys(): String {
        return indexMap.values.joinToString(",")
    }

    fun getSymbolFromKey(key: String): String {
        return equityMap.entries.find { it.value == key }?.key ?: key.substringAfter("|")
    }

    fun getStockName(symbol: String): String {
        return nameMap[symbol] ?: symbol
    }

    fun getAllSymbols(): List<String> = equityMap.keys.toList()

    fun searchLocal(query: String): List<Pair<String, String>> {
        val q = query.uppercase()
        return equityMap.keys
            .filter { symbol ->
                symbol.contains(q) || (nameMap[symbol]?.uppercase()?.contains(q) == true)
            }
            .map { it to (nameMap[it] ?: it) }
    }
}