package com.example.domain.model

enum class UniverseFilter(val label: String) {
  JII70("JII70"),
  ISSI("ISSI"),
  ALL("Semua")
}

enum class DataFreshness(val label: String) {
  REAL_TIME("REAL-TIME"),
  DELAYED("TERTUNDA"),
  HISTORICAL("HISTORIS"),
  UNAVAILABLE("N/A")
}

enum class Recommendation(val label: String, val priority: Int) {
  STRONG_BUY("Sangat Layak Beli", 4),
  BUY("Layak Beli", 3),
  SELL("Jual", 2),
  NO_RECOMMENDATION("Tidak Ada Rekomendasi", 1)
}

enum class ThemeMode(val label: String) {
  DARK("Gelap"),
  LIGHT("Terang"),
  SYSTEM("Sistem")
}

enum class ScreenerMode(val label: String) {
  RANKING("Ranking"),
  DAYTRADE("Daytrade"),
  SWING("Swing"),
  ACCUMULATION("Akumulasi"),
  BANDAR_ACCUMULATION("Bandar Vol"),
  REBOUND("Rebound")
}

data class InstitutionalFlowSnapshot(
  val score: Int = 0,
  val isBandarAccumulation: Boolean = false,
  val label: String = "N/A",
  val mfi14: Double? = null,
  val cmf20: Double? = null,
  val obvChange20Pct: Double? = null,
  val upDownVolumeRatio: Double? = null,
  val vol5vs15Ratio: Double? = null,
  val avgDailyValue: Double? = null,
  val absorptionDetected: Boolean = false,
  val reasons: List<String> = emptyList()
)

enum class StrategySignal(val label: String) {
  BUY("Layak Beli"),
  WATCH("Pantau"),
  SELL("Jual / Hindari"),
  UNAVAILABLE("N/A")
}

data class StrategyAnalysis(
  val strategyName: String = "",
  val horizonLabel: String = "",
  val signal: StrategySignal = StrategySignal.UNAVAILABLE,
  val score: Int? = null,
  val entryPrice: Double? = null,
  val target1: Double? = null,
  val target2: Double? = null,
  val stopLoss: Double? = null,
  val riskRewardRatio: Double? = null,
  val pivotPoint: Double? = null,
  val resistance1: Double? = null,
  val resistance2: Double? = null,
  val support1: Double? = null,
  val support2: Double? = null,
  val atrPct: Double? = null,
  val avgDailyValue: Double? = null,
  val buyReasons: List<String> = emptyList(),
  val sellReasons: List<String> = emptyList()
)

enum class SortOption(val label: String) {
  SCORE_DESC("Skor Tertinggi"),
  CHANGE_DESC("Kenaikan %"),
  CHANGE_ASC("Penurunan %"),
  RVOL_DESC("Volume Relatif"),
  TICKER_ASC("Kode A–Z")
}

data class Candle(
  val timestampMs: Long,
  val open: Double,
  val high: Double,
  val low: Double,
  val close: Double,
  val volume: Long
)

enum class ChartTimeframe(
  val label: String,
  val fullTitle: String,
  val range: String,
  val interval: String,
  val isIntraday: Boolean,
  val showYear: Boolean
) {
  D1("1H", "1 Hari", "1d", "5m", isIntraday = true, showYear = false),
  W1("1M", "1 Minggu", "5d", "30m", isIntraday = true, showYear = false),
  M1("1B", "1 Bulan", "1mo", "1d", isIntraday = false, showYear = false),
  M6("6B", "6 Bulan", "6mo", "1d", isIntraday = false, showYear = false),
  Y1("1T", "1 Tahun", "1y", "1d", isIntraday = false, showYear = true),
  Y2("2T", "2 Tahun", "2y", "1wk", isIntraday = false, showYear = true),
  Y3("3T", "3 Tahun", "3y", "1wk", isIntraday = false, showYear = true)
}

data class SupportResistanceLevels(
  val resistance2: Double? = null,
  val resistance1: Double? = null,
  val support1: Double? = null,
  val support2: Double? = null
)

data class TechnicalSnapshot(
  val ma20: Double? = null,
  val ma50: Double? = null,
  val ma200: Double? = null,
  val ema9: Double? = null,
  val ema21: Double? = null,
  val rsi14: Double? = null,
  val adx14: Double? = null,
  val plusDi14: Double? = null,
  val minusDi14: Double? = null,
  val macdLine: Double? = null,
  val macdSignal: Double? = null,
  val macdHistogram: Double? = null,
  val vwap20: Double? = null,
  val atr14: Double? = null,
  val bbUpper: Double? = null,
  val bbMiddle: Double? = null,
  val bbLower: Double? = null,
  val bbBandwidthPct: Double? = null,
  val bbPercentB: Double? = null,
  val relativeVolume: Double? = null,
  val avgVolume20: Double? = null,
  val distanceFrom20HighPct: Double? = null,
  val distanceFrom20LowPct: Double? = null,
  val drawdown60Pct: Double? = null,
  val reboundFrom20LowPct: Double? = null,
  val closePositionInRange: Double? = null,
  val trendStrength: Double? = null,
  val accumulationScore: Int = 0,
  val isAccumulationCandidate: Boolean = false,
  val accumulationReasons: List<String> = emptyList(),
  val reboundScore: Int = 0,
  val isReboundCandidate: Boolean = false,
  val reboundReasons: List<String> = emptyList(),
  val technicalScore: Int? = null,
  val recommendation: Recommendation = Recommendation.NO_RECOMMENDATION,
  val recommendationReasons: List<String> = emptyList(),
  val entryPrice: Double? = null,
  val targetProfit1: Double? = null,
  val targetProfit2: Double? = null,
  val stopLoss: Double? = null,
  val riskRewardRatio: Double? = null,
  val daytrade: StrategyAnalysis = StrategyAnalysis(strategyName = "Daytrade", horizonLabel = "Intraday"),
  val swing: StrategyAnalysis = StrategyAnalysis(strategyName = "Swing", horizonLabel = "3–15 Hari"),
  val institutionalFlow: InstitutionalFlowSnapshot = InstitutionalFlowSnapshot(),
  val rsiSeries: List<Double?> = emptyList(),
  val macdLineSeries: List<Double?> = emptyList(),
  val macdSignalSeries: List<Double?> = emptyList(),
  val macdHistSeries: List<Double?> = emptyList(),
  val ma20Series: List<Double?> = emptyList(),
  val ma50Series: List<Double?> = emptyList(),
  val ma200Series: List<Double?> = emptyList(),
  val bbUpperSeries: List<Double?> = emptyList(),
  val bbLowerSeries: List<Double?> = emptyList(),
  val vwapSeries: List<Double?> = emptyList()
)

data class RelativeStrengthResult(
  val stockReturnPct: Double?,
  val ihsgReturnPct: Double?,
  val alphaPct: Double?,
  val timestamps: List<Long>,
  val stockIndexed: List<Double>,
  val ihsgIndexed: List<Double>,
  val rsRatioSeries: List<Double>
)

data class ProfitCalculation(
  val buyPrice: Double,
  val sellPrice: Double,
  val stopLossPrice: Double?,
  val lots: Long,
  val shares: Long,
  val buyFeePct: Double,
  val sellFeePct: Double,
  val grossBuy: Double,
  val buyFeeAmount: Double,
  val totalCost: Double,
  val grossSell: Double,
  val sellFeeAmount: Double,
  val netProceeds: Double,
  val netProfit: Double,
  val netReturnPct: Double,
  val breakEvenPrice: Double,
  val stopLossNetLoss: Double?,
  val stopLossReturnPct: Double?
)

data class StockOverview(
  val ticker: String,
  val name: String,
  val sector: String,
  val isIssi: Boolean,
  val isJii70: Boolean,
  val isWatchlist: Boolean,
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
  val dataSource: String?,
  val lastUpdatedMs: Long?,
  val marketTimeMs: Long?,
  val exchangeName: String?,
  val currency: String?,
  val technical: TechnicalSnapshot,
  val candleCount: Int
)

data class CompanyProfile(
  val ticker: String,
  val name: String,
  val sector: String,
  val industry: String?,
  val exchange: String?,
  val marketCap: Double?,
  val fiftyTwoWeekHigh: Double?,
  val fiftyTwoWeekLow: Double?,
  val website: String?,
  val summary: String?,
  val source: String?,
  val updatedAtMs: Long?
)

data class NewsItem(
  val id: String,
  val ticker: String,
  val title: String,
  val publisher: String,
  val url: String,
  val publishedAtMs: Long
)

data class MarketIndexState(
  val symbol: String = "^JKSE",
  val name: String = "IHSG (IDX Composite)",
  val price: Double? = null,
  val open: Double? = null,
  val high: Double? = null,
  val low: Double? = null,
  val previousClose: Double? = null,
  val changeAmount: Double? = null,
  val changePercent: Double? = null,
  val freshness: DataFreshness = DataFreshness.UNAVAILABLE,
  val source: String? = null,
  val lastUpdatedMs: Long? = null,
  val candles: List<Candle> = emptyList()
)

data class SyncProgress(
  val isSyncing: Boolean = false,
  val current: Int = 0,
  val total: Int = 0,
  val currentTicker: String = "",
  val message: String? = null,
  val lastError: String? = null
)
