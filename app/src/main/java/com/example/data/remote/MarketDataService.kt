package com.example.data.remote

import com.example.domain.model.Candle
import com.example.domain.model.DataFreshness
import com.example.domain.model.NewsItem
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class FetchedChartData(
  val symbol: String,
  val price: Double?,
  val open: Double?,
  val high: Double?,
  val low: Double?,
  val close: Double?,
  val previousClose: Double?,
  val volume: Long?,
  val changeAmount: Double?,
  val changePercent: Double?,
  val freshness: DataFreshness,
  val dataSource: String,
  val marketTimeMs: Long?,
  val exchangeName: String?,
  val currency: String?,
  val longName: String?,
  val fiftyTwoWeekHigh: Double?,
  val fiftyTwoWeekLow: Double?,
  val candles: List<Candle>
)

data class FetchedProfileMeta(
  val shortName: String?,
  val longName: String?,
  val sector: String?,
  val industry: String?,
  val exchange: String?,
  val news: List<NewsItem>
)

class MarketDataService {

  private val client: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(12, TimeUnit.SECONDS)
    .readTimeout(18, TimeUnit.SECONDS)
    .writeTimeout(12, TimeUnit.SECONDS)
    .followRedirects(true)
    .build()

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val chartAdapter = moshi.adapter(YahooChartResponse::class.java)
  private val searchAdapter = moshi.adapter(YahooSearchResponse::class.java)

  private val yahooHosts = listOf(
    "https://query1.finance.yahoo.com",
    "https://query2.finance.yahoo.com"
  )

  /**
   * Best-effort bulk fetch of official BEI (IDX) latest stock trading summary.
   * Returns a map of ticker -> FetchedChartData when IDX permits access, or empty map if blocked.
   */
  suspend fun fetchBeiLatestSummaryMap(): Map<String, FetchedChartData> = withContext(Dispatchers.IO) {
    val resultMap = mutableMapOf<String, FetchedChartData>()
    val url = "https://www.idx.co.id/primary/TradingSummary/GetStockSummary?length=9999&start=0"
    try {
      val request = Request.Builder()
        .url(url)
        .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36")
        .header("Accept", "application/json, text/plain, */*")
        .header("Referer", "https://www.idx.co.id/id/data-pasar/ringkasan-perdagangan/ringkasan-saham")
        .build()

      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return@withContext emptyMap()
        val body = response.body?.string().orEmpty()
        if (!body.trimStart().startsWith("{")) return@withContext emptyMap()
        val root = JSONObject(body)
        val dataArray = root.optJSONArray("data") ?: return@withContext emptyMap()
        val nowMs = System.currentTimeMillis()
        for (i in 0 until dataArray.length()) {
          val obj = dataArray.optJSONObject(i) ?: continue
          val ticker = obj.optString("StockCode").trim().uppercase()
          if (ticker.isBlank()) continue
          val close = obj.optDouble("Close").takeIf { !it.isNaN() && it > 0.0 } ?: continue
          val prev = obj.optDouble("Previous").takeIf { !it.isNaN() && it > 0.0 }
          val open = obj.optDouble("OpenPrice").takeIf { !it.isNaN() && it > 0.0 }
          val high = obj.optDouble("High").takeIf { !it.isNaN() && it > 0.0 }
          val low = obj.optDouble("Low").takeIf { !it.isNaN() && it > 0.0 }
          val change = if (obj.has("Change") && !obj.isNull("Change")) obj.optDouble("Change") else prev?.let { close - it }
          val changePct = if (change != null && prev != null && prev > 0.0) (change / prev) * 100.0 else null
          val vol = if (obj.has("Volume")) obj.optLong("Volume") else null

          resultMap[ticker] = FetchedChartData(
            symbol = ticker,
            price = close,
            open = open,
            high = high,
            low = low,
            close = close,
            previousClose = prev,
            volume = vol,
            changeAmount = change,
            changePercent = changePct,
            freshness = DataFreshness.DELAYED,
            dataSource = "BEI (IDX)",
            marketTimeMs = nowMs,
            exchangeName = "IDX",
            currency = "IDR",
            longName = obj.optString("StockName").ifBlank { null },
            fiftyTwoWeekHigh = null,
            fiftyTwoWeekLow = null,
            candles = emptyList()
          )
        }
      }
    } catch (_: Exception) {
      // Gracefully return empty; caller falls back directly to Yahoo Finance (.JK)
    }
    resultMap
  }

  /**
   * Fetches 1-year daily OHLCV candles from Yahoo Finance so MA200, MA50, MA20,
   * RSI, MACD, VWAP, ATR, Bollinger Bands, and 6-month candlestick chart can all be computed accurately.
   */
  suspend fun fetchStockChart(
    ticker: String,
    range: String = "1y",
    interval: String = "1d",
    customBeiEndpoint: String = ""
  ): Result<FetchedChartData> = withContext(Dispatchers.IO) {
    // 1. Optional user-configured official BEI/IDX JSON feed (if permitted & provided)
    if (customBeiEndpoint.isNotBlank() && customBeiEndpoint.startsWith("https://")) {
      tryFetchCustomBeiEndpoint(customBeiEndpoint, ticker)?.let { return@withContext Result.success(it) }
    }

    // 2. Yahoo Finance chart endpoint (query1 -> query2 fallback)
    val yahooSymbol = if (ticker.startsWith("^") || ticker.contains(".")) ticker else "$ticker.JK"
    val encoded = URLEncoder.encode(yahooSymbol, "UTF-8")
    var lastError: Exception? = null

    for (host in yahooHosts) {
      val url = "$host/v8/finance/chart/$encoded?range=$range&interval=$interval&includePrePost=false&events=div%7Csplit"
      try {
        val request = Request.Builder()
          .url(url)
          .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36")
          .header("Accept", "application/json")
          .build()

        client.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            lastError = IOException("HTTP ${response.code} dari $host untuk $yahooSymbol")
            return@use
          }
          val body = response.body?.string().orEmpty()
          if (body.isBlank()) {
            lastError = IOException("Respons kosong dari $host untuk $yahooSymbol")
            return@use
          }
          val parsed = chartAdapter.fromJson(body)
          val result = parsed?.chart?.result?.firstOrNull()
          if (result == null) {
            val errDesc = parsed?.chart?.error?.description ?: "Data chart tidak tersedia"
            lastError = IOException(errDesc)
            return@use
          }
          val chartData = mapYahooResult(yahooSymbol, result)
          return@withContext Result.success(chartData)
        }
      } catch (e: Exception) {
        lastError = e
      }
    }

    Result.failure(lastError ?: IOException("Gagal mengambil data $yahooSymbol dari Yahoo Finance"))
  }

  /**
   * Fetches news and basic sector/industry profile metadata from multiple real sources concurrently:
   * 1) Yahoo Finance search API
   * 2) Google News Indonesia RSS (Kontan, CNBC Indonesia, Bisnis.com, Investor Daily, IDX Channel, etc.)
   * 3) Google News EN-ID RSS (global coverage for BEI stocks)
   */
  suspend fun fetchNewsAndProfile(
    ticker: String,
    companyName: String? = null
  ): Result<FetchedProfileMeta> = withContext(Dispatchers.IO) {
    val yahooSymbol = if (ticker.startsWith("^") || ticker.contains(".")) ticker else "$ticker.JK"
    val cleanCompany = companyName
      ?.replace(Regex("^PT\\.?\\s+", RegexOption.IGNORE_CASE), "")
      ?.replace(Regex("\\s+Tbk\\.?.*$", RegexOption.IGNORE_CASE), "")
      ?.trim()
      ?.takeIf { it.length >= 3 }

    val yahooDeferred = fetchYahooSearchMeta(yahooSymbol, ticker)
    val googleIdQuery = if (cleanCompany != null) {
      "$ticker saham OR \"$cleanCompany\" BEI"
    } else {
      "$ticker saham BEI IDX"
    }
    val googleIdNews = fetchGoogleNewsRss(
      query = googleIdQuery,
      ticker = ticker,
      hl = "id",
      gl = "ID",
      ceid = "ID:id",
      defaultPublisher = "Google News ID"
    )
    val googleEnNews = if (googleIdNews.size < 6) {
      fetchGoogleNewsRss(
        query = "$ticker.JK IDX stock",
        ticker = ticker,
        hl = "en-ID",
        gl = "ID",
        ceid = "ID:en",
        defaultPublisher = "Google News"
      )
    } else emptyList()

    val yahooMeta = yahooDeferred.getOrNull()
    val combinedNews = RssNewsParser.mergeAndDeduplicate(
      googleIdNews,
      yahooMeta?.news.orEmpty(),
      googleEnNews,
      limit = 25
    )

    if (yahooMeta == null && combinedNews.isEmpty()) {
      return@withContext Result.failure(
        yahooDeferred.exceptionOrNull() ?: IOException("Berita untuk $ticker tidak tersedia dari sumber mana pun")
      )
    }

    Result.success(
      FetchedProfileMeta(
        shortName = yahooMeta?.shortName,
        longName = yahooMeta?.longName,
        sector = yahooMeta?.sector,
        industry = yahooMeta?.industry,
        exchange = yahooMeta?.exchange,
        news = combinedNews
      )
    )
  }

  /**
   * Fetches multi-source market news (Kontan, CNBC Indonesia, Bisnis, Investor.id, DetikFinance,
   * IDX Channel, Yahoo Finance, etc.) for the dedicated Stock News Hub.
   */
  suspend fun fetchMarketWideNews(category: String = "SEMUA"): Result<List<NewsItem>> =
    withContext(Dispatchers.IO) {
      val idQueryPrimary = when (category) {
        "ISSI" -> "saham syariah ISSI OR JII70 OR JII BEI"
        "KORPORASI" -> "dividen OR laporan keuangan OR akuisisi saham BEI IDX"
        else -> "IHSG OR saham BEI OR IDX OR pasar modal Indonesia"
      }
      val idQuerySecondary = when (category) {
        "ISSI" -> "emiten syariah BEI OR saham akumulasi OR rebound"
        "KORPORASI" -> "RUPS OR buyback OR right issue saham Indonesia"
        else -> "saham Kontan OR CNBC Indonesia OR Bisnis saham"
      }
      val newsId1 = fetchGoogleNewsRss(
        query = idQueryPrimary,
        ticker = "PASAR",
        hl = "id",
        gl = "ID",
        ceid = "ID:id",
        defaultPublisher = "Google News ID"
      )
      val newsId2 = fetchGoogleNewsRss(
        query = idQuerySecondary,
        ticker = "PASAR",
        hl = "id",
        gl = "ID",
        ceid = "ID:id",
        defaultPublisher = "Google News ID"
      )
      val yahooMarket = fetchYahooSearchMeta("^JKSE", "IHSG").getOrNull()?.news.orEmpty()
      val newsEn = fetchGoogleNewsRss(
        query = "Indonesia stock exchange IDX IHSG",
        ticker = "PASAR",
        hl = "en-ID",
        gl = "ID",
        ceid = "ID:en",
        defaultPublisher = "Google News"
      )

      val merged = RssNewsParser.mergeAndDeduplicate(
        newsId1,
        newsId2,
        yahooMarket,
        newsEn,
        limit = 40
      )
      if (merged.isEmpty()) {
        Result.failure(IOException("Tidak dapat memuat berita pasar saat ini. Periksa koneksi internet Anda."))
      } else {
        Result.success(merged)
      }
    }

  private fun fetchYahooSearchMeta(yahooSymbol: String, ticker: String): Result<FetchedProfileMeta> {
    val encoded = URLEncoder.encode(yahooSymbol, "UTF-8")
    var lastError: Exception? = null

    for (host in yahooHosts) {
      val url = "$host/v1/finance/search?q=$encoded&quotesCount=3&newsCount=12&enableFuzzyQuery=false"
      try {
        val request = Request.Builder()
          .url(url)
          .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36")
          .header("Accept", "application/json")
          .build()

        client.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            lastError = IOException("HTTP ${response.code} saat memuat berita $ticker")
            return@use
          }
          val body = response.body?.string().orEmpty()
          val parsed = searchAdapter.fromJson(body)
          val quote = parsed?.quotes?.firstOrNull {
            it.symbol.equals(yahooSymbol, ignoreCase = true)
          } ?: parsed?.quotes?.firstOrNull()

          val news = parsed?.news.orEmpty().mapNotNull { n ->
            val title = n.title?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val link = n.link?.trim().orEmpty()
            val id = n.uuid?.takeIf { it.isNotBlank() } ?: "${ticker}_${title.hashCode()}"
            NewsItem(
              id = id,
              ticker = ticker,
              title = title,
              publisher = n.publisher?.trim()?.ifBlank { "Yahoo Finance" } ?: "Yahoo Finance",
              url = link,
              publishedAtMs = (n.providerPublishTime ?: 0L) * 1000L
            )
          }

          return Result.success(
            FetchedProfileMeta(
              shortName = quote?.shortname,
              longName = quote?.longname,
              sector = quote?.sector,
              industry = quote?.industry,
              exchange = quote?.exchange,
              news = news
            )
          )
        }
      } catch (e: Exception) {
        lastError = e
      }
    }
    return Result.failure(lastError ?: IOException("Yahoo news tidak tersedia"))
  }

  private fun fetchGoogleNewsRss(
    query: String,
    ticker: String,
    hl: String,
    gl: String,
    ceid: String,
    defaultPublisher: String
  ): List<NewsItem> {
    return try {
      val encoded = URLEncoder.encode(query, "UTF-8")
      val url = "https://news.google.com/rss/search?q=$encoded&hl=$hl&gl=$gl&ceid=$ceid"
      val request = Request.Builder()
        .url(url)
        .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36")
        .header("Accept", "application/rss+xml, application/xml, text/xml;q=0.9, */*;q=0.8")
        .build()

      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return emptyList()
        val body = response.body?.string().orEmpty()
        RssNewsParser.parseRss(body, ticker, defaultPublisher)
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun mapYahooResult(symbol: String, result: YahooChartResult): FetchedChartData {
    val meta = result.meta
    val timestamps = result.timestamp.orEmpty()
    val quote = result.indicators?.quote?.firstOrNull()

    val candles = mutableListOf<Candle>()
    for (i in timestamps.indices) {
      val open = quote?.open?.getOrNull(i)
      val high = quote?.high?.getOrNull(i)
      val low = quote?.low?.getOrNull(i)
      val close = quote?.close?.getOrNull(i)
      val volume = quote?.volume?.getOrNull(i) ?: 0L
      if (open != null && high != null && low != null && close != null && close > 0.0) {
        candles.add(
          Candle(
            timestampMs = timestamps[i] * 1000L,
            open = open,
            high = high,
            low = low,
            close = close,
            volume = volume.coerceAtLeast(0L)
          )
        )
      }
    }

    val latestCandle = candles.lastOrNull()
    val prevCandle = candles.getOrNull(candles.size - 2)

    val price = meta?.regularMarketPrice ?: latestCandle?.close
    val open = latestCandle?.open
    val high = meta?.regularMarketDayHigh ?: latestCandle?.high
    val low = meta?.regularMarketDayLow ?: latestCandle?.low
    val close = latestCandle?.close ?: meta?.regularMarketPrice
    val previousClose = prevCandle?.close ?: meta?.previousClose ?: meta?.chartPreviousClose
    val volume = meta?.regularMarketVolume ?: latestCandle?.volume

    val changeAmount = if (price != null && previousClose != null && previousClose > 0.0) {
      price - previousClose
    } else null
    val changePercent = if (changeAmount != null && previousClose != null && previousClose > 0.0) {
      (changeAmount / previousClose) * 100.0
    } else null

    val marketTimeMs = meta?.regularMarketTime?.let { it * 1000L } ?: latestCandle?.timestampMs
    val nowMs = System.currentTimeMillis()
    val ageMinutes = if (marketTimeMs != null) (nowMs - marketTimeMs) / 60_000L else Long.MAX_VALUE
    val delayMinutes = meta?.exchangeDataDelayedBy ?: 0

    // Honestly classify REAL-TIME vs TERTUNDA vs HISTORIS
    val freshness = when {
      price == null -> DataFreshness.UNAVAILABLE
      ageMinutes <= 3 && delayMinutes <= 1 -> DataFreshness.REAL_TIME
      ageMinutes <= 180 -> DataFreshness.DELAYED
      else -> DataFreshness.HISTORICAL
    }

    return FetchedChartData(
      symbol = symbol,
      price = price,
      open = open,
      high = high,
      low = low,
      close = close,
      previousClose = previousClose,
      volume = volume,
      changeAmount = changeAmount,
      changePercent = changePercent,
      freshness = freshness,
      dataSource = "Yahoo Finance (BEI)",
      marketTimeMs = marketTimeMs,
      exchangeName = meta?.fullExchangeName ?: meta?.exchangeName ?: "IDX",
      currency = meta?.currency ?: "IDR",
      longName = meta?.longName ?: meta?.shortName,
      fiftyTwoWeekHigh = meta?.fiftyTwoWeekHigh,
      fiftyTwoWeekLow = meta?.fiftyTwoWeekLow,
      candles = candles
    )
  }

  private fun tryFetchCustomBeiEndpoint(endpointTemplate: String, ticker: String): FetchedChartData? {
    return try {
      val resolvedUrl = endpointTemplate.replace("{ticker}", URLEncoder.encode(ticker, "UTF-8"))
      val request = Request.Builder()
        .url(resolvedUrl)
        .header("Accept", "application/json")
        .build()
      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return null
        val body = response.body?.string().orEmpty()
        val json = JSONObject(body)
        val price = json.optDouble("price").takeIf { !it.isNaN() && it > 0.0 } ?: return null
        val prevClose = json.optDouble("previousClose").takeIf { !it.isNaN() && it > 0.0 }
        val open = json.optDouble("open").takeIf { !it.isNaN() && it > 0.0 }
        val high = json.optDouble("high").takeIf { !it.isNaN() && it > 0.0 }
        val low = json.optDouble("low").takeIf { !it.isNaN() && it > 0.0 }
        val vol = if (json.has("volume")) json.optLong("volume") else null
        val change = prevClose?.let { price - it }
        val changePct = if (change != null && prevClose != null) (change / prevClose) * 100.0 else null
        val isRealTime = json.optBoolean("isRealTime", false)
        FetchedChartData(
          symbol = ticker,
          price = price,
          open = open,
          high = high,
          low = low,
          close = price,
          previousClose = prevClose,
          volume = vol,
          changeAmount = change,
          changePercent = changePct,
          freshness = if (isRealTime) DataFreshness.REAL_TIME else DataFreshness.DELAYED,
          dataSource = "Endpoint BEI",
          marketTimeMs = System.currentTimeMillis(),
          exchangeName = "IDX",
          currency = "IDR",
          longName = json.optString("name").ifBlank { null },
          fiftyTwoWeekHigh = null,
          fiftyTwoWeekLow = null,
          candles = emptyList()
        )
      }
    } catch (_: Exception) {
      null
    }
  }
}
