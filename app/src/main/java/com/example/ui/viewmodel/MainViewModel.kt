package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppSettings
import com.example.data.local.SignalAlertEntity
import com.example.data.local.TradeJournalEntity
import com.example.data.local.VirtualAccountEntity
import com.example.data.local.VirtualOrderEntity
import com.example.data.local.VirtualPositionEntity
import com.example.data.local.WatchlistEntity
import com.example.data.repository.StockRepository
import com.example.domain.model.Candle
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.CompanyProfile
import com.example.domain.model.MarketIndexState
import com.example.domain.model.NewsItem
import com.example.domain.model.Recommendation
import com.example.domain.model.RelativeStrengthResult
import com.example.domain.model.ScreenerMode
import com.example.domain.model.SortOption
import com.example.domain.model.StockOverview
import com.example.domain.model.StrategyAnalysis
import com.example.domain.model.SyncProgress
import com.example.domain.model.ThemeMode
import com.example.domain.model.UniverseFilter
import com.example.domain.technical.TechnicalCalculator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class CalculatorPreset(
  val ticker: String = "",
  val buyPrice: String = "",
  val sellPrice: String = "",
  val stopLossPrice: String = "",
  val lots: String = "10"
)

data class JournalPreset(
  val ticker: String = "",
  val buyPrice: String = "",
  val targetPrice: String = "",
  val stopLossPrice: String = "",
  val strategy: String = "Swing",
  val notes: String = "",
  val requestId: Long = 0L
)

data class ChartTimeframeState(
  val key: String = "",
  val candles: List<Candle> = emptyList(),
  val isLoading: Boolean = false,
  val error: String? = null
)

class MainViewModel(
  private val repository: StockRepository
) : ViewModel() {

  val settings: StateFlow<AppSettings> = repository.settingsStore.settings
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

  val allStocks: StateFlow<List<StockOverview>> = repository.observeStockOverviews()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val ihsgState: StateFlow<MarketIndexState> = repository.ihsgState

  val watchlistEntries: StateFlow<List<WatchlistEntity>> = repository.observeWatchlistEntries()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val signalAlerts: StateFlow<List<SignalAlertEntity>> = repository.observeSignalAlerts()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val journalEntries: StateFlow<List<TradeJournalEntity>> = repository.observeJournalEntries()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val virtualAccount: StateFlow<VirtualAccountEntity?> = repository.observeVirtualAccount()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val virtualPositions: StateFlow<List<VirtualPositionEntity>> = repository.observeVirtualPositions()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val virtualOrders: StateFlow<List<VirtualOrderEntity>> = repository.observeVirtualOrders()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _marketNews = MutableStateFlow<List<NewsItem>>(emptyList())
  val marketNews: StateFlow<List<NewsItem>> = _marketNews.asStateFlow()

  private val _marketNewsLoading = MutableStateFlow(false)
  val marketNewsLoading: StateFlow<Boolean> = _marketNewsLoading.asStateFlow()

  private val _marketNewsError = MutableStateFlow<String?>(null)
  val marketNewsError: StateFlow<String?> = _marketNewsError.asStateFlow()

  private val _virtualMessage = MutableStateFlow<String?>(null)
  val virtualMessage: StateFlow<String?> = _virtualMessage.asStateFlow()

  private val timeframeCache = mutableMapOf<String, List<Candle>>()
  private val _chartTimeframeState = MutableStateFlow(ChartTimeframeState())
  val chartTimeframeState: StateFlow<ChartTimeframeState> = _chartTimeframeState.asStateFlow()

  private val _syncProgress = MutableStateFlow(SyncProgress())
  val syncProgress: StateFlow<SyncProgress> = _syncProgress.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _universeFilter = MutableStateFlow(UniverseFilter.ISSI)
  val universeFilter: StateFlow<UniverseFilter> = _universeFilter.asStateFlow()

  private val _selectedSector = MutableStateFlow("Semua")
  val selectedSector: StateFlow<String> = _selectedSector.asStateFlow()

  private val _screenerMode = MutableStateFlow(ScreenerMode.RANKING)
  val screenerMode: StateFlow<ScreenerMode> = _screenerMode.asStateFlow()

  private val _recommendationFilter = MutableStateFlow<Recommendation?>(null)
  val recommendationFilter: StateFlow<Recommendation?> = _recommendationFilter.asStateFlow()

  private val _sortOption = MutableStateFlow(SortOption.SCORE_DESC)
  val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

  private val _calculatorPreset = MutableStateFlow(CalculatorPreset())
  val calculatorPreset: StateFlow<CalculatorPreset> = _calculatorPreset.asStateFlow()

  private val _journalPreset = MutableStateFlow(JournalPreset())
  val journalPreset: StateFlow<JournalPreset> = _journalPreset.asStateFlow()

  private val _detailStatusMessage = MutableStateFlow<String?>(null)
  val detailStatusMessage: StateFlow<String?> = _detailStatusMessage.asStateFlow()

  private var autoRefreshJob: Job? = null

  init {
    viewModelScope.launch {
      repository.ensureUniverseSeeded()
      repository.ensureVirtualAccountReady()
      // 1. Hydrate previously cached technical recommendations per-ticker (safe, fast)
      repository.hydrateTechnicalCacheFromDb()
      // 2. Immediately pull IHSG + best-effort BEI stock summary bulk snapshot for all ISSI stocks
      launch { repository.refreshIhsg() }
      val beiCount = repository.refreshBeiSummaryQuick()
      if (beiCount > 0) {
        _syncProgress.value = SyncProgress(
          isSyncing = true,
          message = "Harga BEI dimuat ($beiCount emiten). Menghitung rekomendasi semua saham ISSI..."
        )
      }
      // 3. Automatically sync ALL ISSI stocks (Watchlist -> JII70 -> remaining ISSI)
      // so prices, changes, and technical recommendations populate across the whole ISSI list
      val currentSettings = repository.settingsStore.settings.first()
      val lastSync = currentSettings.lastSyncTimestampMs
      val intervalMs = currentSettings.refreshIntervalMinutes.coerceAtLeast(1) * 60_000L
      val issiTickers = repository.getIssiTickers()
      val missingIssi = repository.getTickersMissingTechnical(issiTickers)
      val shouldAutoSyncAll = lastSync == 0L || (System.currentTimeMillis() - lastSync) > intervalMs || beiCount > 0
      when {
        shouldAutoSyncAll -> syncAllIssiInternal(onlyMissing = false)
        missingIssi.isNotEmpty() -> syncAllIssiInternal(onlyMissing = true)
      }
    }
    observeAutoRefreshSettings()
  }

  private fun observeAutoRefreshSettings() {
    viewModelScope.launch {
      repository.settingsStore.settings.collect { currentSettings ->
        autoRefreshJob?.cancel()
        val minutes = currentSettings.refreshIntervalMinutes
        if (minutes > 0) {
          autoRefreshJob = viewModelScope.launch {
            while (isActive) {
              delay(minutes * 60_000L)
              if (!_syncProgress.value.isSyncing) {
                refreshWatchlistAndIhsg()
              }
            }
          }
        }
      }
    }
  }

  fun setSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun setUniverseFilter(filter: UniverseFilter) {
    _universeFilter.value = filter
  }

  fun setSelectedSector(sector: String) {
    _selectedSector.value = sector
  }

  fun setScreenerMode(mode: ScreenerMode) {
    _screenerMode.value = mode
  }

  fun setRecommendationFilter(rec: Recommendation?) {
    _recommendationFilter.value = rec
  }

  fun setSortOption(option: SortOption) {
    _sortOption.value = option
  }

  fun toggleWatchlist(ticker: String) {
    viewModelScope.launch {
      repository.toggleWatchlist(ticker)
    }
  }

  fun setWatchlistAlert(ticker: String, enabled: Boolean) {
    viewModelScope.launch {
      repository.setWatchlistAlert(ticker, enabled)
    }
  }

  fun markAlertsRead() {
    viewModelScope.launch { repository.markAlertsRead() }
  }

  fun clearAlerts() {
    viewModelScope.launch { repository.clearAlerts() }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { repository.settingsStore.setThemeMode(mode) }
  }

  fun toggleLightDarkQuick() {
    viewModelScope.launch {
      val current = settings.value.themeMode
      val next = if (current == ThemeMode.LIGHT) ThemeMode.DARK else ThemeMode.LIGHT
      repository.settingsStore.setThemeMode(next)
    }
  }

  fun setRefreshIntervalMinutes(minutes: Int) {
    viewModelScope.launch { repository.settingsStore.setRefreshIntervalMinutes(minutes) }
  }

  fun setNotificationsEnabled(enabled: Boolean) {
    viewModelScope.launch { repository.settingsStore.setNotificationsEnabled(enabled) }
  }

  fun saveBrokerFees(buyPct: Double, sellPct: Double) {
    viewModelScope.launch { repository.settingsStore.setBrokerFees(buyPct, sellPct) }
  }

  fun saveCustomBeiEndpoint(url: String) {
    viewModelScope.launch { repository.settingsStore.setCustomBeiEndpoint(url) }
  }

  fun loadPresetToCalculator(stock: StockOverview, plan: StrategyAnalysis? = null) {
    val entry = plan?.entryPrice ?: stock.technical.entryPrice ?: stock.price
    val tp1 = plan?.target1 ?: stock.technical.targetProfit1
    val sl = plan?.stopLoss ?: stock.technical.stopLoss
    _calculatorPreset.value = CalculatorPreset(
      ticker = stock.ticker,
      buyPrice = entry?.toLong()?.toString().orEmpty(),
      sellPrice = tp1?.toLong()?.toString().orEmpty(),
      stopLossPrice = sl?.toLong()?.toString().orEmpty(),
      lots = "10"
    )
  }

  fun loadPresetToJournal(stock: StockOverview, plan: StrategyAnalysis? = null) {
    val entry = plan?.entryPrice ?: stock.technical.entryPrice ?: stock.price
    val strategy = plan?.strategyName ?: when {
      stock.technical.isAccumulationCandidate -> "Akumulasi"
      stock.technical.isReboundCandidate -> "Rebound"
      else -> "Swing"
    }
    val reasons = plan?.buyReasons?.take(2)?.joinToString("; ")
      ?: stock.technical.recommendationReasons.take(2).joinToString("; ")
    _journalPreset.value = JournalPreset(
      ticker = stock.ticker,
      buyPrice = entry?.toLong()?.toString().orEmpty(),
      targetPrice = (plan?.target1 ?: stock.technical.targetProfit1)?.toLong()?.toString().orEmpty(),
      stopLossPrice = (plan?.stopLoss ?: stock.technical.stopLoss)?.toLong()?.toString().orEmpty(),
      strategy = strategy,
      notes = reasons,
      requestId = System.currentTimeMillis()
    )
  }

  fun clearJournalPreset() {
    _journalPreset.value = JournalPreset()
  }

  fun saveJournalEntry(entry: TradeJournalEntity) {
    viewModelScope.launch {
      repository.upsertJournalEntry(entry)
    }
  }

  fun closeJournalTrade(id: Long, sellPrice: Double, sellFeePct: Double, exitNotes: String) {
    viewModelScope.launch {
      repository.closeJournalTrade(id, sellPrice, sellFeePct, exitNotes)
    }
  }

  fun deleteJournalEntry(id: Long) {
    viewModelScope.launch {
      repository.deleteJournalEntry(id)
    }
  }

  fun refreshIhsgOnly() {
    viewModelScope.launch {
      val res = repository.refreshIhsg()
      if (res.isFailure) {
        _syncProgress.value = _syncProgress.value.copy(
          lastError = res.exceptionOrNull()?.message ?: "Gagal memuat data IHSG"
        )
      }
    }
  }

  fun refreshWatchlistAndIhsg() {
    if (_syncProgress.value.isSyncing) return
    viewModelScope.launch {
      val watchlistTickers = repository.getWatchlistTickers()
      _syncProgress.value = SyncProgress(
        isSyncing = true,
        current = 0,
        total = watchlistTickers.size,
        message = "Memperbarui IHSG & Watchlist..."
      )
      repository.refreshIhsg()
      repository.refreshBeiSummaryQuick()
      if (watchlistTickers.isNotEmpty()) {
        val (ok, fail) = repository.refreshBatch(watchlistTickers) { curr, total, ticker ->
          _syncProgress.value = SyncProgress(
            isSyncing = true,
            current = curr,
            total = total,
            currentTicker = ticker,
            message = "Memperbarui $ticker ($curr/$total)"
          )
        }
        _syncProgress.value = SyncProgress(
          isSyncing = false,
          current = ok + fail,
          total = watchlistTickers.size,
          message = "Selesai: $ok berhasil, $fail gagal"
        )
      } else {
        _syncProgress.value = SyncProgress(isSyncing = false, message = "IHSG diperbarui")
      }
    }
  }

  fun refreshJii70Universe() {
    if (_syncProgress.value.isSyncing) return
    viewModelScope.launch {
      syncJii70Internal()
    }
  }

  private suspend fun syncJii70Internal() {
    val tickers = repository.getJii70Tickers()
    val watchSet = repository.getWatchlistTickers().toSet()
    // Prioritize watchlist stocks first so user's favorite prices appear earliest
    val ordered = tickers.sortedByDescending { it in watchSet }
    _syncProgress.value = SyncProgress(
      isSyncing = true,
      current = 0,
      total = ordered.size,
      message = "Menarik harga terakhir BEI / Yahoo Finance..."
    )
    repository.refreshIhsg()
    val (ok, fail) = repository.refreshBatch(ordered) { curr, total, ticker ->
      _syncProgress.value = SyncProgress(
        isSyncing = true,
        current = curr,
        total = total,
        currentTicker = ticker,
        message = "Memuat $ticker ($curr/$total)"
      )
    }
    _syncProgress.value = SyncProgress(
      isSyncing = false,
      current = ok + fail,
      total = ordered.size,
      message = if (ok > 0) "Harga BEI/Yahoo diperbarui: $ok berhasil, $fail tidak tersedia" else null,
      lastError = if (ok == 0 && fail > 0) "Tidak dapat terhubung ke BEI / Yahoo Finance. Periksa koneksi internet Anda." else null
    )
  }

  fun refreshAllIssiUniverse() {
    if (_syncProgress.value.isSyncing) return
    viewModelScope.launch {
      syncAllIssiInternal(onlyMissing = false)
    }
  }

  fun refreshMissingIssiUniverse() {
    if (_syncProgress.value.isSyncing) return
    viewModelScope.launch {
      val issiTickers = repository.getIssiTickers()
      val missing = repository.getTickersMissingTechnical(issiTickers)
      syncAllIssiInternal(onlyMissing = missing.isNotEmpty())
    }
  }

  private suspend fun syncAllIssiInternal(onlyMissing: Boolean) {
    val allIssi = repository.getIssiTickers()
    val targetBase = if (onlyMissing) {
      repository.getTickersMissingTechnical(allIssi).ifEmpty { allIssi }
    } else {
      allIssi
    }
    if (targetBase.isEmpty()) return

    val watchSet = repository.getWatchlistTickers().toSet()
    val jiiSet = repository.getJii70Tickers().toSet()
    val missingSet = repository.getTickersMissingTechnical(targetBase).toSet()
    // Prioritize Watchlist -> JII70 -> missing ISSI -> remaining ISSI
    val ordered = targetBase.sortedWith(
      compareByDescending<String> { it in watchSet }
        .thenByDescending { it in jiiSet }
        .thenByDescending { it in missingSet }
        .thenBy { it }
    )

    _syncProgress.value = SyncProgress(
      isSyncing = true,
      current = 0,
      total = ordered.size,
      message = "Menarik harga & rekomendasi ${ordered.size} saham ISSI..."
    )
    repository.refreshIhsg()
    if (!onlyMissing) {
      repository.refreshBeiSummaryQuick()
    }
    val (ok, fail) = repository.refreshBatch(ordered, concurrency = 8) { curr, total, ticker ->
      _syncProgress.value = SyncProgress(
        isSyncing = true,
        current = curr,
        total = total,
        currentTicker = ticker,
        message = "ISSI: $ticker ($curr/$total)"
      )
    }
    _syncProgress.value = SyncProgress(
      isSyncing = false,
      current = ok + fail,
      total = ordered.size,
      message = if (ok > 0) "ISSI diperbarui: $ok berhasil, $fail tidak tersedia" else null,
      lastError = if (ok == 0 && fail > 0) "Tidak dapat terhubung ke BEI / Yahoo Finance. Periksa koneksi internet Anda." else null
    )
  }

  fun refreshTopIssiSample(limit: Int = 50) {
    refreshAllIssiUniverse()
  }

  fun refreshStockDetail(ticker: String) {
    viewModelScope.launch {
      _detailStatusMessage.value = "Mengambil data & berita $ticker..."
      if (ihsgState.value.candles.isEmpty()) {
        repository.refreshIhsg()
      }
      val res = repository.refreshSingleStock(ticker, fetchDetails = true)
      _detailStatusMessage.value = if (res.isSuccess) {
        "Data $ticker diperbarui"
      } else {
        "Gagal memperbarui $ticker: ${res.exceptionOrNull()?.message ?: "Tidak tersedia"}"
      }
    }
  }

  fun clearDetailMessage() {
    _detailStatusMessage.value = null
  }

  fun clearSyncMessage() {
    _syncProgress.value = _syncProgress.value.copy(message = null, lastError = null)
  }

  fun importIssiCsv(raw: String) {
    viewModelScope.launch {
      val (issi, _) = repository.importUniverseCsv(issiRaw = raw, jii70Raw = null, replaceFlags = true)
      _syncProgress.value = SyncProgress(
        message = if (issi > 0) "Universe ISSI diperbarui: $issi saham" else "Format CSV ISSI tidak valid"
      )
    }
  }

  fun importJii70Csv(raw: String) {
    viewModelScope.launch {
      val (_, jii) = repository.importUniverseCsv(issiRaw = null, jii70Raw = raw, replaceFlags = true)
      _syncProgress.value = SyncProgress(
        message = if (jii > 0) "Universe JII70 diperbarui: $jii saham" else "Format CSV JII70 tidak valid"
      )
    }
  }

  fun resetUniverseToBundled() {
    viewModelScope.launch {
      val (issi, jii) = repository.resetUniverseFromBundledAssets()
      _syncProgress.value = SyncProgress(
        message = "Daftar saham direset ke data bawaan ($issi ISSI, $jii JII70)"
      )
    }
  }

  fun clearMarketCache() {
    viewModelScope.launch {
      repository.clearMarketCache()
      _syncProgress.value = SyncProgress(message = "Cache harga & candle lokal dibersihkan")
    }
  }

  fun observeCandles(ticker: String): Flow<List<Candle>> = repository.observeCandles(ticker)

  fun observeNews(ticker: String): Flow<List<NewsItem>> = repository.observeNews(ticker)

  fun observeProfile(ticker: String): Flow<CompanyProfile?> = repository.observeProfile(ticker)

  fun loadMarketNews(category: String = "SEMUA") {
    viewModelScope.launch {
      _marketNewsLoading.value = true
      _marketNewsError.value = null
      val res = repository.fetchMarketWideNews(category)
      if (res.isSuccess) {
        _marketNews.value = res.getOrDefault(emptyList())
      } else {
        _marketNewsError.value = res.exceptionOrNull()?.message ?: "Gagal memuat berita pasar"
      }
      _marketNewsLoading.value = false
    }
  }

  fun executeVirtualBuy(ticker: String, price: Double, lots: Long, buyFeePct: Double, notes: String = "") {
    viewModelScope.launch {
      val res = repository.executeVirtualBuy(ticker, price, lots, buyFeePct, notes)
      _virtualMessage.value = res.fold(
        onSuccess = { it },
        onFailure = { it.message ?: "Gagal mengeksekusi beli virtual" }
      )
    }
  }

  fun executeVirtualSell(ticker: String, price: Double, lots: Long, sellFeePct: Double, notes: String = "") {
    viewModelScope.launch {
      val res = repository.executeVirtualSell(ticker, price, lots, sellFeePct, notes)
      _virtualMessage.value = res.fold(
        onSuccess = { it },
        onFailure = { it.message ?: "Gagal mengeksekusi jual virtual" }
      )
    }
  }

  fun resetVirtualAccount(initialCash: Double) {
    viewModelScope.launch {
      repository.resetVirtualAccount(initialCash)
      _virtualMessage.value = "Akun virtual direset dengan modal Rp ${initialCash.toLong()}"
    }
  }

  fun clearVirtualMessage() {
    _virtualMessage.value = null
  }

  fun loadChartTimeframe(ticker: String, timeframe: ChartTimeframe) {
    val key = "${ticker.uppercase()}|${timeframe.name}"
    val cached = timeframeCache[key]
    if (!cached.isNullOrEmpty()) {
      _chartTimeframeState.value = ChartTimeframeState(key = key, candles = cached, isLoading = false, error = null)
      return
    }
    viewModelScope.launch {
      _chartTimeframeState.value = ChartTimeframeState(key = key, candles = emptyList(), isLoading = true, error = null)
      val res = repository.fetchTimeframeCandles(ticker, timeframe)
      if (res.isSuccess) {
        val list = res.getOrDefault(emptyList())
        if (list.isNotEmpty()) {
          timeframeCache[key] = list
        }
        _chartTimeframeState.value = ChartTimeframeState(
          key = key,
          candles = list,
          isLoading = false,
          error = if (list.isEmpty()) "Data timeframe ${timeframe.fullTitle} belum tersedia dari sumber pasar." else null
        )
      } else {
        _chartTimeframeState.value = ChartTimeframeState(
          key = key,
          candles = emptyList(),
          isLoading = false,
          error = res.exceptionOrNull()?.message ?: "Gagal memuat data ${timeframe.fullTitle}."
        )
      }
    }
  }

  fun observeRelativeStrength(ticker: String): Flow<RelativeStrengthResult> {
    return combine(repository.observeCandles(ticker), ihsgState) { stockCandles, ihsg ->
      TechnicalCalculator.calculateRelativeStrength(stockCandles, ihsg.candles)
    }
  }

  class Factory(private val repository: StockRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return MainViewModel(repository) as T
    }
  }
}
