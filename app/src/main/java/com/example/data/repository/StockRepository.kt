package com.example.data.repository

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.CandleEntity
import com.example.data.local.CompanyProfileEntity
import com.example.data.local.NewsEntity
import com.example.data.local.QuoteEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.SignalAlertEntity
import com.example.data.local.StockEntity
import com.example.data.local.TradeJournalEntity
import com.example.data.local.UniverseCsvParser
import com.example.data.local.VirtualAccountEntity
import com.example.data.local.VirtualOrderEntity
import com.example.data.local.VirtualPositionEntity
import com.example.data.local.WatchlistEntity
import com.example.data.remote.MarketDataService
import com.example.domain.model.Candle
import com.example.domain.model.CompanyProfile
import com.example.domain.model.DataFreshness
import com.example.domain.model.MarketIndexState
import com.example.domain.model.NewsItem
import com.example.domain.model.Recommendation
import com.example.domain.model.StockOverview
import com.example.domain.model.TechnicalSnapshot
import com.example.domain.technical.TechnicalCalculator
import com.example.domain.trading.VirtualTradingEngine
import com.example.notifications.SignalNotifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

private data class CachedTechnical(
  val candleCount: Int,
  val snapshot: TechnicalSnapshot
)

class StockRepository(
  private val context: Context,
  private val database: AppDatabase,
  private val marketService: MarketDataService,
  val settingsStore: SettingsDataStore
) {

  private val stockDao = database.stockDao()
  private val candleDao = database.candleDao()
  private val quoteDao = database.quoteDao()
  private val watchlistDao = database.watchlistDao()
  private val newsDao = database.newsDao()
  private val profileDao = database.companyProfileDao()
  private val alertDao = database.signalAlertDao()
  private val journalDao = database.tradeJournalDao()
  private val virtualDao = database.virtualTradingDao()

  private val _ihsgState = MutableStateFlow(MarketIndexState())
  val ihsgState: StateFlow<MarketIndexState> = _ihsgState.asStateFlow()

  private val _technicalMap = MutableStateFlow<Map<String, CachedTechnical>>(emptyMap())
  private val emptyTechnicalSnapshot = TechnicalCalculator.analyze(emptyList())

  /**
   * Ensures the bundled ISSI (342 stocks) and JII70 (70 stocks) CSVs are seeded in Room on first run.
   */
  suspend fun ensureUniverseSeeded() = withContext(Dispatchers.IO) {
    if (stockDao.countStocks() == 0) {
      resetUniverseFromBundledAssets()
    }
  }

  suspend fun resetUniverseFromBundledAssets(): Pair<Int, Int> = withContext(Dispatchers.IO) {
    val issiRaw = context.assets.open("issi_terbaru.csv").bufferedReader(Charsets.UTF_8).use { it.readText() }
    val jii70Raw = context.assets.open("jii70_terbaru.csv").bufferedReader(Charsets.UTF_8).use { it.readText() }
    importUniverseCsv(issiRaw, jii70Raw, replaceFlags = true)
  }

  suspend fun importUniverseCsv(
    issiRaw: String?,
    jii70Raw: String?,
    replaceFlags: Boolean = true
  ): Pair<Int, Int> = withContext(Dispatchers.IO) {
    val now = System.currentTimeMillis()
    val existing = stockDao.getAllStocksOnce().associateBy { it.ticker }.toMutableMap()

    var issiCount = 0
    var jii70Count = 0

    if (!issiRaw.isNullOrBlank()) {
      val parsedIssi = UniverseCsvParser.parseIssiCsv(issiRaw)
      if (parsedIssi.isNotEmpty()) {
        if (replaceFlags) {
          stockDao.clearIssiFlags()
          existing.replaceAll { _, v -> v.copy(isIssi = false) }
        }
        parsedIssi.forEach { entry ->
          val prev = existing[entry.ticker]
          existing[entry.ticker] = StockEntity(
            ticker = entry.ticker,
            name = entry.name,
            sector = entry.sector,
            isIssi = true,
            isJii70 = prev?.isJii70 ?: false,
            updatedAtMs = now
          )
        }
        issiCount = parsedIssi.size
      }
    }

    if (!jii70Raw.isNullOrBlank()) {
      val parsedJii = UniverseCsvParser.parseJii70Csv(jii70Raw)
      if (parsedJii.isNotEmpty()) {
        if (replaceFlags) {
          stockDao.clearJii70Flags()
          existing.replaceAll { _, v -> v.copy(isJii70 = false) }
        }
        parsedJii.forEach { entry ->
          val prev = existing[entry.ticker]
          existing[entry.ticker] = StockEntity(
            ticker = entry.ticker,
            name = prev?.name?.ifBlank { entry.name } ?: entry.name,
            sector = prev?.sector?.takeIf { it.isNotBlank() && it != "Lainnya" } ?: entry.sector,
            isIssi = prev?.isIssi ?: true,
            isJii70 = true,
            updatedAtMs = now
          )
        }
        jii70Count = parsedJii.size
      }
    }

    if (existing.isNotEmpty()) {
      stockDao.upsertStocks(existing.values.toList())
      settingsStore.setUniverseLastUpdatedMs(now)
    }
    Pair(issiCount, jii70Count)
  }

  /**
   * Loads cached technical snapshots from Room per-ticker so large ISSI candle sets (342 x 240 rows)
   * never hit SQLite CursorWindow limits.
   */
  suspend fun hydrateTechnicalCacheFromDb() = withContext(Dispatchers.IO) {
    val tickers = stockDao.getAllStocksOnce().map { it.ticker }
    if (tickers.isEmpty()) return@withContext
    val hydrated = mutableMapOf<String, CachedTechnical>()
    tickers.forEach { ticker ->
      val entities = candleDao.getCandlesOnce(ticker)
      if (entities.isNotEmpty()) {
        val domainCandles = entities.map {
          Candle(it.timestampMs, it.open, it.high, it.low, it.close, it.volume)
        }
        hydrated[ticker] = CachedTechnical(
          candleCount = entities.size,
          snapshot = TechnicalCalculator.analyze(domainCandles)
        )
      }
    }
    if (hydrated.isNotEmpty()) {
      _technicalMap.update { existing -> existing + hydrated }
    }
  }

  fun observeStockOverviews(): Flow<List<StockOverview>> {
    return combine(
      stockDao.observeAllStocks(),
      quoteDao.observeAllQuotes(),
      watchlistDao.observeWatchlist(),
      _technicalMap
    ) { stocks, quotes, watchlist, techMap ->
      val quoteMap = quotes.associateBy { it.ticker }
      val watchSet = watchlist.map { it.ticker }.toSet()

      stocks.map { stock ->
        val quote = quoteMap[stock.ticker]
        val cachedTech = techMap[stock.ticker]
        val technical = cachedTech?.snapshot ?: emptyTechnicalSnapshot

        val freshness = quote?.freshness?.let {
          runCatching { DataFreshness.valueOf(it) }.getOrDefault(DataFreshness.UNAVAILABLE)
        } ?: DataFreshness.UNAVAILABLE

        StockOverview(
          ticker = stock.ticker,
          name = stock.name,
          sector = stock.sector,
          isIssi = stock.isIssi,
          isJii70 = stock.isJii70,
          isWatchlist = stock.ticker in watchSet,
          price = quote?.price,
          open = quote?.open,
          high = quote?.high,
          low = quote?.low,
          close = quote?.close,
          previousClose = quote?.previousClose,
          volume = quote?.volume,
          changeAmount = quote?.changeAmount,
          changePercent = quote?.changePercent,
          freshness = freshness,
          dataSource = quote?.dataSource,
          lastUpdatedMs = quote?.fetchedAtMs,
          marketTimeMs = quote?.marketTimeMs,
          exchangeName = quote?.exchangeName,
          currency = quote?.currency,
          technical = technical,
          candleCount = cachedTech?.candleCount ?: 0
        )
      }
    }.conflate().flowOn(Dispatchers.Default)
  }

  fun observeCandles(ticker: String): Flow<List<Candle>> {
    return candleDao.observeCandles(ticker).map { entities ->
      entities.map { Candle(it.timestampMs, it.open, it.high, it.low, it.close, it.volume) }
    }
  }

  fun observeWatchlistEntries(): Flow<List<WatchlistEntity>> = watchlistDao.observeWatchlist()

  fun observeSignalAlerts(): Flow<List<SignalAlertEntity>> = alertDao.observeAlerts()

  fun observeJournalEntries(): Flow<List<TradeJournalEntity>> = journalDao.observeAll()

  suspend fun upsertJournalEntry(entry: TradeJournalEntity): Long = withContext(Dispatchers.IO) {
    journalDao.upsert(entry.copy(updatedAtMs = System.currentTimeMillis()))
  }

  suspend fun closeJournalTrade(
    id: Long,
    sellPrice: Double,
    sellFeePct: Double,
    exitNotes: String
  ) = withContext(Dispatchers.IO) {
    val existing = journalDao.getById(id) ?: return@withContext
    val mergedNotes = if (exitNotes.isBlank()) {
      existing.notes
    } else if (existing.notes.isBlank()) {
      "Exit: $exitNotes"
    } else {
      "${existing.notes}\nExit: $exitNotes"
    }
    journalDao.upsert(
      existing.copy(
        status = "CLOSED",
        sellPrice = sellPrice,
        sellDateMs = System.currentTimeMillis(),
        sellFeePct = sellFeePct,
        notes = mergedNotes,
        updatedAtMs = System.currentTimeMillis()
      )
    )
  }

  suspend fun deleteJournalEntry(id: Long) = withContext(Dispatchers.IO) {
    journalDao.deleteById(id)
  }

  // -------------------- Virtual Trading (Paper Trading) --------------------

  suspend fun ensureVirtualAccountReady() = withContext(Dispatchers.IO) {
    if (virtualDao.getAccountOnce() == null) {
      virtualDao.upsertAccount(
        VirtualAccountEntity(
          id = 1,
          initialCash = VirtualTradingEngine.DEFAULT_INITIAL_CASH,
          cashBalance = VirtualTradingEngine.DEFAULT_INITIAL_CASH
        )
      )
    }
  }

  fun observeVirtualAccount(): Flow<VirtualAccountEntity?> = virtualDao.observeAccount()

  fun observeVirtualPositions(): Flow<List<VirtualPositionEntity>> = virtualDao.observePositions()

  fun observeVirtualOrders(): Flow<List<VirtualOrderEntity>> = virtualDao.observeOrders()

  suspend fun executeVirtualBuy(
    ticker: String,
    price: Double,
    lots: Long,
    buyFeePct: Double,
    notes: String = ""
  ): Result<String> = withContext(Dispatchers.IO) {
    ensureVirtualAccountReady()
    val account = virtualDao.getAccountOnce()!!
    val existing = virtualDao.getPositionOnce(ticker)
    val preview = VirtualTradingEngine.previewBuy(
      cashBalance = account.cashBalance,
      price = price,
      lots = lots,
      buyFeePct = buyFeePct,
      existingLots = existing?.lots ?: 0L,
      existingTotalCost = existing?.totalCostBasis ?: 0.0
    )
    if (!preview.isValid) {
      return@withContext Result.failure(IllegalArgumentException(preview.errorMessage ?: "Order beli tidak valid"))
    }
    val now = System.currentTimeMillis()
    virtualDao.upsertAccount(account.copy(cashBalance = preview.remainingCash, updatedAtMs = now))
    virtualDao.upsertPosition(
      VirtualPositionEntity(
        ticker = ticker,
        lots = preview.newTotalLots,
        avgBuyPrice = preview.newAvgPrice,
        totalCostBasis = (existing?.totalCostBasis ?: 0.0) + preview.totalCost,
        updatedAtMs = now
      )
    )
    virtualDao.insertOrder(
      VirtualOrderEntity(
        ticker = ticker,
        side = "BUY",
        price = price,
        lots = lots,
        feePct = buyFeePct,
        feeAmount = preview.feeAmount,
        grossAmount = preview.grossAmount,
        netAmount = preview.totalCost,
        realizedPnl = null,
        notes = notes.trim(),
        executedAtMs = now
      )
    )
    Result.success("Beli virtual $lots lot $ticker @ Rp ${price.toLong()} berhasil")
  }

  suspend fun executeVirtualSell(
    ticker: String,
    price: Double,
    lots: Long,
    sellFeePct: Double,
    notes: String = ""
  ): Result<String> = withContext(Dispatchers.IO) {
    ensureVirtualAccountReady()
    val account = virtualDao.getAccountOnce()!!
    val existing = virtualDao.getPositionOnce(ticker)
      ?: return@withContext Result.failure(IllegalArgumentException("Tidak ada posisi $ticker di portofolio virtual"))
    val preview = VirtualTradingEngine.previewSell(
      availableLots = existing.lots,
      totalCostBasis = existing.totalCostBasis,
      price = price,
      lots = lots,
      sellFeePct = sellFeePct
    )
    if (!preview.isValid) {
      return@withContext Result.failure(IllegalArgumentException(preview.errorMessage ?: "Order jual tidak valid"))
    }
    val now = System.currentTimeMillis()
    virtualDao.upsertAccount(account.copy(cashBalance = account.cashBalance + preview.netProceeds, updatedAtMs = now))
    if (preview.remainingLots <= 0L) {
      virtualDao.deletePosition(ticker)
    } else {
      val remainingCost = existing.totalCostBasis - preview.costBasisSold
      virtualDao.upsertPosition(
        existing.copy(
          lots = preview.remainingLots,
          avgBuyPrice = remainingCost / (preview.remainingLots * VirtualTradingEngine.SHARES_PER_LOT),
          totalCostBasis = remainingCost,
          updatedAtMs = now
        )
      )
    }
    virtualDao.insertOrder(
      VirtualOrderEntity(
        ticker = ticker,
        side = "SELL",
        price = price,
        lots = lots,
        feePct = sellFeePct,
        feeAmount = preview.feeAmount,
        grossAmount = preview.grossAmount,
        netAmount = preview.netProceeds,
        realizedPnl = preview.realizedPnl,
        notes = notes.trim(),
        executedAtMs = now
      )
    )
    Result.success("Jual virtual $lots lot $ticker @ Rp ${price.toLong()} berhasil")
  }

  suspend fun resetVirtualAccount(initialCash: Double) = withContext(Dispatchers.IO) {
    val safeCash = initialCash.coerceAtLeast(1_000_000.0)
    virtualDao.clearPositions()
    virtualDao.clearOrders()
    virtualDao.upsertAccount(
      VirtualAccountEntity(
        id = 1,
        initialCash = safeCash,
        cashBalance = safeCash,
        updatedAtMs = System.currentTimeMillis()
      )
    )
  }

  // -------------------- Multi-Source Market News --------------------

  suspend fun fetchMarketWideNews(category: String = "SEMUA"): Result<List<NewsItem>> =
    marketService.fetchMarketWideNews(category)

  suspend fun getCachedNewsOnce(ticker: String): List<NewsItem> = withContext(Dispatchers.IO) {
    newsDao.observeNews(ticker).first().map {
      NewsItem(it.id, it.ticker, it.title, it.publisher, it.url, it.publishedAtMs)
    }
  }

  /**
   * Attempts a fast single-request pull from BEI (IDX) public stock summary.
   * Updates all matching ISSI/JII70 quotes immediately while preserving cached technical scores.
   */
  suspend fun refreshBeiSummaryQuick(): Int = withContext(Dispatchers.IO) {
    val summaryMap = marketService.fetchBeiLatestSummaryMap()
    if (summaryMap.isEmpty()) return@withContext 0
    val now = System.currentTimeMillis()
    val stockTickers = stockDao.getAllStocksOnce().map { it.ticker }.toSet()
    val batch = mutableListOf<QuoteEntity>()
    summaryMap.forEach { (ticker, fetched) ->
      if (ticker in stockTickers) {
        val prev = quoteDao.getQuoteOnce(ticker)
        batch.add(
          QuoteEntity(
            ticker = ticker,
            price = fetched.price,
            open = fetched.open,
            high = fetched.high,
            low = fetched.low,
            close = fetched.close,
            previousClose = fetched.previousClose,
            volume = fetched.volume,
            changeAmount = fetched.changeAmount,
            changePercent = fetched.changePercent,
            freshness = fetched.freshness.name,
            dataSource = fetched.dataSource,
            marketTimeMs = fetched.marketTimeMs,
            fetchedAtMs = now,
            exchangeName = fetched.exchangeName,
            currency = fetched.currency,
            fiftyTwoWeekHigh = prev?.fiftyTwoWeekHigh,
            fiftyTwoWeekLow = prev?.fiftyTwoWeekLow,
            technicalScore = prev?.technicalScore,
            recommendation = prev?.recommendation ?: Recommendation.NO_RECOMMENDATION.name
          )
        )
      }
    }
    if (batch.isNotEmpty()) {
      quoteDao.upsertQuotes(batch)
      settingsStore.setLastSyncTimestampMs(now)
    }
    batch.size
  }

  fun observeNews(ticker: String): Flow<List<NewsItem>> {
    return newsDao.observeNews(ticker).map { list ->
      list.map { NewsItem(it.id, it.ticker, it.title, it.publisher, it.url, it.publishedAtMs) }
    }
  }

  fun observeProfile(ticker: String): Flow<CompanyProfile?> {
    return combine(
      stockDao.observeStock(ticker),
      profileDao.observeProfile(ticker),
      quoteDao.observeQuote(ticker)
    ) { stock, profile, quote ->
      if (stock == null) return@combine null
      CompanyProfile(
        ticker = stock.ticker,
        name = profile?.name ?: stock.name,
        sector = profile?.sector?.takeIf { it.isNotBlank() } ?: stock.sector,
        industry = profile?.industry,
        exchange = profile?.exchange ?: quote?.exchangeName ?: "IDX",
        marketCap = profile?.marketCap,
        fiftyTwoWeekHigh = profile?.fiftyTwoWeekHigh ?: quote?.fiftyTwoWeekHigh,
        fiftyTwoWeekLow = profile?.fiftyTwoWeekLow ?: quote?.fiftyTwoWeekLow,
        website = profile?.website,
        summary = profile?.summary,
        source = profile?.source ?: quote?.dataSource,
        updatedAtMs = profile?.updatedAtMs ?: quote?.fetchedAtMs
      )
    }
  }

  suspend fun toggleWatchlist(ticker: String) = withContext(Dispatchers.IO) {
    val existing = watchlistDao.getByTicker(ticker)
    if (existing != null) {
      watchlistDao.delete(ticker)
    } else {
      watchlistDao.upsert(WatchlistEntity(ticker = ticker, addedAtMs = System.currentTimeMillis()))
    }
  }

  suspend fun setWatchlistAlert(ticker: String, enabled: Boolean) = withContext(Dispatchers.IO) {
    watchlistDao.setAlertEnabled(ticker, enabled)
  }

  suspend fun markAlertsRead() = withContext(Dispatchers.IO) {
    alertDao.markAllRead()
  }

  suspend fun clearAlerts() = withContext(Dispatchers.IO) {
    alertDao.clearAll()
  }

  suspend fun clearMarketCache() = withContext(Dispatchers.IO) {
    _technicalMap.value = emptyMap()
    candleDao.clearAll()
    quoteDao.clearAll()
    settingsStore.setLastSyncTimestampMs(0L)
  }

  suspend fun refreshIhsg(): Result<MarketIndexState> = withContext(Dispatchers.IO) {
    // Cache existing IHSG candles into Room under ^JKSE
    val cached = candleDao.getCandlesOnce("^JKSE").map {
      Candle(it.timestampMs, it.open, it.high, it.low, it.close, it.volume)
    }
    if (cached.isNotEmpty() && _ihsgState.value.candles.isEmpty()) {
      val prev = cached.getOrNull(cached.size - 2)
      val last = cached.last()
      val chg = prev?.let { last.close - it.close }
      val pct = if (chg != null && prev != null && prev.close > 0) chg / prev.close * 100.0 else null
      _ihsgState.value = MarketIndexState(
        price = last.close,
        open = last.open,
        high = last.high,
        low = last.low,
        previousClose = prev?.close,
        changeAmount = chg,
        changePercent = pct,
        freshness = DataFreshness.HISTORICAL,
        source = "Cache Lokal",
        lastUpdatedMs = last.timestampMs,
        candles = cached
      )
    }

    val result = marketService.fetchStockChart("^JKSE", range = "1y", interval = "1d")
    result.map { fetched ->
      val now = System.currentTimeMillis()
      if (fetched.candles.isNotEmpty()) {
        candleDao.upsertCandles(
          fetched.candles.map {
            CandleEntity("^JKSE", it.timestampMs, it.open, it.high, it.low, it.close, it.volume)
          }
        )
      }
      val state = MarketIndexState(
        symbol = "^JKSE",
        name = "IHSG (IDX Composite)",
        price = fetched.price,
        open = fetched.open,
        high = fetched.high,
        low = fetched.low,
        previousClose = fetched.previousClose,
        changeAmount = fetched.changeAmount,
        changePercent = fetched.changePercent,
        freshness = fetched.freshness,
        source = fetched.dataSource,
        lastUpdatedMs = now,
        candles = fetched.candles
      )
      _ihsgState.value = state
      state
    }
  }

  suspend fun refreshSingleStock(ticker: String, fetchDetails: Boolean = false): Result<Unit> =
    withContext(Dispatchers.IO) {
      val appSettings = settingsStore.settings.first()
      val chartResult = marketService.fetchStockChart(
        ticker = ticker,
        range = "1y",
        interval = "1d",
        customBeiEndpoint = appSettings.customBeiEndpoint
      )
      if (chartResult.isFailure) {
        return@withContext Result.failure(chartResult.exceptionOrNull() ?: Exception("Gagal memuat $ticker"))
      }

      val fetched = chartResult.getOrThrow()
      val now = System.currentTimeMillis()
      val candlesForCalc = if (fetched.candles.isNotEmpty()) {
        val entities = fetched.candles.map {
          CandleEntity(ticker, it.timestampMs, it.open, it.high, it.low, it.close, it.volume)
        }
        candleDao.upsertCandles(entities)
        fetched.candles
      } else {
        candleDao.getCandlesOnce(ticker).map {
          Candle(it.timestampMs, it.open, it.high, it.low, it.close, it.volume)
        }
      }

      val snapshot = TechnicalCalculator.analyze(candlesForCalc)
      _technicalMap.update { current ->
        current + (ticker to CachedTechnical(candlesForCalc.size, snapshot))
      }
      val prevQuote = quoteDao.getQuoteOnce(ticker)
      val newRec = snapshot.recommendation

      quoteDao.upsertQuote(
        QuoteEntity(
          ticker = ticker,
          price = fetched.price,
          open = fetched.open,
          high = fetched.high,
          low = fetched.low,
          close = fetched.close,
          previousClose = fetched.previousClose,
          volume = fetched.volume,
          changeAmount = fetched.changeAmount,
          changePercent = fetched.changePercent,
          freshness = fetched.freshness.name,
          dataSource = fetched.dataSource,
          marketTimeMs = fetched.marketTimeMs,
          fetchedAtMs = now,
          exchangeName = fetched.exchangeName,
          currency = fetched.currency,
          fiftyTwoWeekHigh = fetched.fiftyTwoWeekHigh,
          fiftyTwoWeekLow = fetched.fiftyTwoWeekLow,
          technicalScore = snapshot.technicalScore,
          recommendation = newRec.name
        )
      )

      // Signal change detection & notification
      val prevRec = prevQuote?.recommendation?.let {
        runCatching { Recommendation.valueOf(it) }.getOrNull()
      }
      val watchEntry = watchlistDao.getByTicker(ticker)
      val shouldAlert = (watchEntry?.alertEnabled == true || newRec == Recommendation.STRONG_BUY) &&
        prevRec != null && prevRec != newRec &&
        newRec != Recommendation.NO_RECOMMENDATION

      if (shouldAlert) {
        val title = "$ticker → ${newRec.label}"
        val priceText = fetched.price?.let { "Rp ${it.toLong()}" } ?: "N/A"
        val scoreText = snapshot.technicalScore?.toString() ?: "N/A"
        val msg = "Sinyal berubah dari ${prevRec.label} ke ${newRec.label}. Harga $priceText • Skor $scoreText"
        alertDao.insertAlert(
          SignalAlertEntity(
            ticker = ticker,
            title = title,
            message = msg,
            recommendation = newRec.name,
            score = snapshot.technicalScore,
            price = fetched.price,
            createdAtMs = now
          )
        )
        if (appSettings.notificationsEnabled) {
          SignalNotifier.notifySignal(context, ticker.hashCode(), title, msg)
        }
      }

      if (fetchDetails) {
        val stock = stockDao.getAllStocksOnce().firstOrNull { it.ticker == ticker }
        val details = marketService.fetchNewsAndProfile(ticker, stock?.name)
        details.getOrNull()?.let { meta ->
          profileDao.upsertProfile(
            CompanyProfileEntity(
              ticker = ticker,
              name = meta.longName ?: meta.shortName ?: fetched.longName ?: stock?.name ?: ticker,
              sector = meta.sector ?: stock?.sector ?: "Lainnya",
              industry = meta.industry,
              exchange = meta.exchange ?: fetched.exchangeName ?: "IDX",
              marketCap = null,
              fiftyTwoWeekHigh = fetched.fiftyTwoWeekHigh,
              fiftyTwoWeekLow = fetched.fiftyTwoWeekLow,
              website = null,
              summary = null,
              source = "Multi-sumber (BEI/Yahoo/Google News)",
              updatedAtMs = now
            )
          )
          if (meta.news.isNotEmpty()) {
            newsDao.deleteForTicker(ticker)
            newsDao.upsertNews(
              meta.news.map {
                NewsEntity(it.id, it.ticker, it.title, it.publisher, it.url, it.publishedAtMs)
              }
            )
          }
        }
      }

      Result.success(Unit)
    }

  suspend fun refreshBatch(
    tickers: List<String>,
    concurrency: Int = 8,
    onProgress: (current: Int, total: Int, ticker: String) -> Unit
  ): Pair<Int, Int> = coroutineScope {
    val total = tickers.size
    if (total == 0) return@coroutineScope Pair(0, 0)
    val semaphore = Semaphore(concurrency.coerceIn(1, 10))
    var completed = 0
    var success = 0
    var failed = 0
    val lock = Any()

    tickers.map { ticker ->
      async(Dispatchers.IO) {
        semaphore.withPermit {
          val ok = refreshSingleStock(ticker, fetchDetails = false).isSuccess
          val currSnapshot: Int
          synchronized(lock) {
            completed++
            if (ok) success++ else failed++
            currSnapshot = completed
          }
          onProgress(currSnapshot, total, ticker)
        }
      }
    }.awaitAll()

    if (success > 0) {
      settingsStore.setLastSyncTimestampMs(System.currentTimeMillis())
    }
    Pair(success, failed)
  }

  suspend fun getJii70Tickers(): List<String> = withContext(Dispatchers.IO) {
    stockDao.getAllStocksOnce().filter { it.isJii70 }.map { it.ticker }
  }

  suspend fun getIssiTickers(): List<String> = withContext(Dispatchers.IO) {
    stockDao.getAllStocksOnce().filter { it.isIssi }.map { it.ticker }
  }

  suspend fun getTickersMissingTechnical(tickers: List<String>): List<String> = withContext(Dispatchers.IO) {
    val cached = _technicalMap.value
    tickers.filter { (cached[it]?.candleCount ?: 0) < 20 }
  }

  suspend fun getWatchlistTickers(): List<String> = withContext(Dispatchers.IO) {
    watchlistDao.observeWatchlist().first().map { it.ticker }
  }

  suspend fun getAllTickers(): List<String> = withContext(Dispatchers.IO) {
    stockDao.getAllStocksOnce().map { it.ticker }
  }

  /**
   * Fetches real OHLCV candles for a requested candlestick timeframe (1H, 1M, 1B, 6B, 1T, 2T, 3T)
   * without replacing the baseline 1y/1d Room cache used for screener scoring.
   */
  suspend fun fetchTimeframeCandles(
    ticker: String,
    timeframe: com.example.domain.model.ChartTimeframe
  ): Result<List<Candle>> = withContext(Dispatchers.IO) {
    val appSettings = settingsStore.settings.first()
    val res = marketService.fetchStockChart(
      ticker = ticker,
      range = timeframe.range,
      interval = timeframe.interval,
      customBeiEndpoint = appSettings.customBeiEndpoint
    )
    res.map { it.candles.sortedBy { c -> c.timestampMs } }
  }
}
