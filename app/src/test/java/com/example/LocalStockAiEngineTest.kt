package com.example

import com.example.domain.ai.LocalStockAiEngine
import com.example.domain.model.DataFreshness
import com.example.domain.model.InstitutionalFlowSnapshot
import com.example.domain.model.NewsItem
import com.example.domain.model.Recommendation
import com.example.domain.model.StockOverview
import com.example.domain.model.StrategyAnalysis
import com.example.domain.model.StrategySignal
import com.example.domain.model.TechnicalSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalStockAiEngineTest {

  private fun sampleStock(
    ticker: String = "BRIS",
    price: Double = 2850.0,
    changePct: Double = 3.2,
    techScore: Int = 78,
    bandarScore: Int = 80
  ): StockOverview = StockOverview(
    ticker = ticker,
    name = "Bank Syariah Indonesia",
    sector = "Keuangan",
    isIssi = true,
    isJii70 = true,
    isWatchlist = false,
    price = price,
    open = 2780.0,
    high = 2880.0,
    low = 2760.0,
    close = price,
    previousClose = 2760.0,
    volume = 45_000_000L,
    changeAmount = 90.0,
    changePercent = changePct,
    freshness = DataFreshness.DELAYED,
    dataSource = "Yahoo Finance",
    lastUpdatedMs = 1_700_000_000_000L,
    marketTimeMs = 1_700_000_000_000L,
    exchangeName = "IDX",
    currency = "IDR",
    technical = TechnicalSnapshot(
      ma20 = 2650.0,
      ma50 = 2500.0,
      ma200 = 2300.0,
      ema21 = 2670.0,
      vwap20 = 2700.0,
      rsi14 = 61.5,
      adx14 = 29.0,
      plusDi14 = 32.0,
      minusDi14 = 12.0,
      macdLine = 42.0,
      macdSignal = 30.0,
      macdHistogram = 12.0,
      atr14 = 75.0,
      bbBandwidthPct = 11.4,
      relativeVolume = 1.85,
      technicalScore = techScore,
      recommendation = Recommendation.STRONG_BUY,
      recommendationReasons = listOf("Harga di atas MA20/50/200", "MACD bullish"),
      daytrade = StrategyAnalysis(
        strategyName = "Daytrade",
        horizonLabel = "Intraday",
        signal = StrategySignal.WATCH,
        score = 64,
        entryPrice = 2820.0,
        target1 = 2920.0,
        target2 = 3000.0,
        stopLoss = 2740.0,
        riskRewardRatio = 1.25,
        pivotPoint = 2810.0,
        resistance1 = 2900.0,
        support1 = 2740.0,
        atrPct = 2.6,
        buyReasons = listOf("Volume di atas rata-rata"),
        sellReasons = listOf("Waspada area R1")
      ),
      swing = StrategyAnalysis(
        strategyName = "Swing",
        horizonLabel = "3–15 Hari",
        signal = StrategySignal.BUY,
        score = 84,
        entryPrice = 2800.0,
        target1 = 3100.0,
        target2 = 3350.0,
        stopLoss = 2650.0,
        riskRewardRatio = 2.0,
        buyReasons = listOf("Uptrend kuat ADX 29", "EMA21 mengarah naik"),
        sellReasons = listOf("Cut loss jika tutup di bawah 2650")
      ),
      institutionalFlow = InstitutionalFlowSnapshot(
        score = bandarScore,
        isBandarAccumulation = bandarScore >= 60,
        label = if (bandarScore >= 76) "Akumulasi Kuat" else "Netral",
        mfi14 = 64.0,
        cmf20 = 0.21,
        obvChange20Pct = 22.5,
        upDownVolumeRatio = 1.9,
        vol5vs15Ratio = 1.45,
        avgDailyValue = 12_000_000_000.0,
        absorptionDetected = true,
        reasons = listOf("Arus modal masuk kuat (CMF 20H: +0.21)")
      )
    ),
    candleCount = 120
  )

  private val sampleNews = listOf(
    NewsItem("1", "BRIS", "Laba bersih naik dan ekspansi pembiayaan menguat", "Kontan", "https://kontan.co.id", 1L),
    NewsItem("2", "BRIS", "Analis optimis kinerja tumbuh dengan dividen menarik", "CNBC Indonesia", "https://cnbcindonesia.com", 2L),
    NewsItem("3", "BRIS", "Waspada koreksi dan tekanan jual tajam", "Bisnis", "https://bisnis.com", 3L)
  )

  @Test
  fun newsSentiment_scoresPositiveNegativeAndEmptyHonestly() {
    val empty = LocalStockAiEngine.evaluateNewsSentiment(emptyList())
    assertEquals("N/A", empty.label)
    assertEquals(0, empty.positiveCount)

    val mixedPos = LocalStockAiEngine.evaluateNewsSentiment(sampleNews)
    assertEquals(2, mixedPos.positiveCount)
    assertEquals(1, mixedPos.negativeCount)
    assertTrue("Expected positive sentiment label, got ${mixedPos.label}", mixedPos.label == "Positif")
    assertTrue(mixedPos.score > 0)
  }

  @Test
  fun analyzeStockFull_includesCustomAnswerAndCompositeDetails() {
    val stock = sampleStock()
    val output = LocalStockAiEngine.analyzeStockFull(stock, sampleNews, "Apakah aman beli sekarang?")
    assertTrue(output.contains("BRIS"))
    assertTrue(output.contains("JAWABAN PERTANYAAN ANDA"))
    assertTrue(output.contains("Status Gabungan"))
    assertTrue(output.contains("CMF(20): 0.21"))
    assertTrue(output.contains("tanpa kuota"))
  }

  @Test
  fun analyzeStrategy_prefersHigherScoringSwingSetup() {
    val stock = sampleStock()
    val output = LocalStockAiEngine.analyzeStrategy(stock, sampleNews, "Daytrade vs Swing?")
    assertTrue(output.contains("PEMENANG SAAT INI: SWING"))
    assertTrue(output.contains("STRATEGI DAYTRADE"))
    assertTrue(output.contains("STRATEGI SWING"))
  }

  @Test
  fun analyzeBandarFlow_explicitlyStatesOhlcvProxyCaveat() {
    val stock = sampleStock()
    val output = LocalStockAiEngine.analyzeBandarFlow(stock, sampleNews, "")
    assertTrue(output.contains("proxy OHLCV murni"))
    assertTrue(output.contains("Akumulasi Kuat"))
    assertTrue(output.contains("YA (volume besar"))
  }

  @Test
  fun analyzeMarket_summarizesBreadthBandarAndNews() {
    val list = listOf(
      sampleStock("BRIS", 2850.0, 3.2, 78, 80),
      sampleStock("TLKM", 3100.0, -1.5, 45, 35)
    )
    val output = LocalStockAiEngine.analyzeMarket(list, sampleNews, "Saham akumulasi?")
    assertTrue(output.contains("RINGKASAN PASAR SAHAM SYARIAH ISSI"))
    assertTrue(output.contains("1 naik • 1 turun"))
    assertTrue(output.contains("BRIS"))
    assertTrue(output.contains("SENTIMEN BERITA MULTI-SUMBER"))
  }
}
