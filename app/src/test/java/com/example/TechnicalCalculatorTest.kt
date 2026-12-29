package com.example

import com.example.data.local.UniverseCsvParser
import com.example.domain.model.Candle
import com.example.domain.model.Recommendation
import com.example.domain.technical.TechnicalCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TechnicalCalculatorTest {

  private fun generateCandles(
    closes: List<Double>,
    volume: Long = 1_000_000L,
    spread: Double = 20.0
  ): List<Candle> {
    val startMs = 1_700_000_000_000L
    val dayMs = 86_400_000L
    return closes.mapIndexed { idx, close ->
      Candle(
        timestampMs = startMs + idx * dayMs,
        open = close - 5.0,
        high = close + spread,
        low = (close - spread).coerceAtLeast(1.0),
        close = close,
        volume = volume
      )
    }
  }

  @Test
  fun testSmaSeriesAndLatest() {
    val values = (1..20).map { it.toDouble() }
    val sma = TechnicalCalculator.smaSeries(values, 5)
    assertNull(sma[3])
    assertEquals(3.0, sma[4]!!, 1e-6)
    assertEquals(18.0, TechnicalCalculator.smaLatest(values, 5)!!, 1e-6)
    assertEquals(10.5, TechnicalCalculator.smaLatest(values, 20)!!, 1e-6)
    assertNull(TechnicalCalculator.smaLatest(values, 200))
  }

  @Test
  fun testEmaAndMacdComputation() {
    val closes = List(60) { i -> 1000.0 + i * 15.0 }
    val ema12 = TechnicalCalculator.emaSeries(closes, 12)
    assertNull(ema12[10])
    assertNotNull(ema12[11])
    val macd = TechnicalCalculator.macdSeries(closes, 12, 26, 9)
    val lastMacd = macd.macdLine.last()
    val lastSignal = macd.signalLine.last()
    val lastHist = macd.histogram.last()
    assertNotNull(lastMacd)
    assertNotNull(lastSignal)
    assertNotNull(lastHist)
    assertTrue("Uptrend MACD should be positive", lastMacd!! > 0.0)
    assertEquals(lastMacd - lastSignal!!, lastHist!!, 1e-6)
  }

  @Test
  fun testRsiExtremesAndRange() {
    val rising = List(30) { i -> 100.0 + i * 5.0 }
    val rsiUp = TechnicalCalculator.rsiSeries(rising, 14).last()!!
    assertEquals(100.0, rsiUp, 1e-6)

    val falling = List(30) { i -> 500.0 - i * 5.0 }
    val rsiDown = TechnicalCalculator.rsiSeries(falling, 14).last()!!
    assertEquals(0.0, rsiDown, 1e-6)

    val flat = List(30) { 250.0 }
    val rsiFlat = TechnicalCalculator.rsiSeries(flat, 14).last()!!
    assertEquals(50.0, rsiFlat, 1e-6)
  }

  @Test
  fun testAtrWilderComputation() {
    val candles = generateCandles(List(25) { 1000.0 }, spread = 25.0)
    val atr = TechnicalCalculator.atrSeries(candles, 14).last()!!
    assertEquals(50.0, atr, 1e-4)
  }

  @Test
  fun testBollingerBandsFlatSeries() {
    val closes = List(25) { 500.0 }
    val bb = TechnicalCalculator.bollingerSeries(closes, 20, 2.0)
    assertEquals(500.0, bb.middle.last()!!, 1e-6)
    assertEquals(500.0, bb.upper.last()!!, 1e-6)
    assertEquals(500.0, bb.lower.last()!!, 1e-6)
  }

  @Test
  fun testRollingVwapWeightedByVolume() {
    val candles = listOf(
      Candle(1L, 100.0, 100.0, 100.0, 100.0, 100L),
      Candle(2L, 200.0, 200.0, 200.0, 200.0, 300L)
    )
    val vwap = TechnicalCalculator.rollingVwapSeries(candles, 20).last()!!
    assertEquals(175.0, vwap, 1e-6)
  }

  @Test
  fun testIdxTickRounding() {
    assertEquals(152.0, TechnicalCalculator.roundToIdxTick(152.4), 1e-6)
    assertEquals(354.0, TechnicalCalculator.roundToIdxTick(353.8), 1e-6)
    assertEquals(1255.0, TechnicalCalculator.roundToIdxTick(1253.0), 1e-6)
    assertEquals(3420.0, TechnicalCalculator.roundToIdxTick(3416.0), 1e-6)
    assertEquals(6525.0, TechnicalCalculator.roundToIdxTick(6518.0), 1e-6)
  }

  @Test
  fun testAnalyzeInsufficientDataReturnsNoRecommendationAndNullScore() {
    val snapshot = TechnicalCalculator.analyze(generateCandles(List(10) { 1000.0 }))
    assertNull(snapshot.technicalScore)
    assertEquals(Recommendation.NO_RECOMMENDATION, snapshot.recommendation)
    assertFalse(snapshot.isAccumulationCandidate)
    assertFalse(snapshot.isReboundCandidate)
  }

  @Test
  fun testAnalyzeStrongUptrendProducesBuySignalAndTradePlan() {
    val closes = List(220) { i -> 1000.0 + i * 8.0 }
    val candles = generateCandles(closes, volume = 500_000L, spread = 15.0).toMutableList()
    val last = candles.last()
    candles[candles.lastIndex] = last.copy(volume = 900_000L, close = last.close + 10.0, high = last.high + 15.0)
    val snap = TechnicalCalculator.analyze(candles)
    assertNotNull(snap.technicalScore)
    assertTrue("Expected bullish score >= 60, got ${snap.technicalScore}", snap.technicalScore!! >= 60)
    assertNotNull(snap.entryPrice)
    assertNotNull(snap.targetProfit1)
    assertNotNull(snap.stopLoss)
    assertTrue(snap.targetProfit1!! > snap.entryPrice!!)
    assertTrue(snap.stopLoss!! < snap.entryPrice!!)
  }

  @Test
  fun testRelativeStrengthComparison() {
    val stock = generateCandles(listOf(100.0, 110.0, 120.0))
    val ihsg = generateCandles(listOf(1000.0, 1050.0, 1100.0))
    val rs = TechnicalCalculator.calculateRelativeStrength(stock, ihsg)
    assertEquals(20.0, rs.stockReturnPct!!, 1e-4)
    assertEquals(10.0, rs.ihsgReturnPct!!, 1e-4)
    assertEquals(10.0, rs.alphaPct!!, 1e-4)
    assertEquals(100.0, rs.stockIndexed.first(), 1e-4)
    assertEquals(120.0, rs.stockIndexed.last(), 1e-4)
  }

  @Test
  fun testProfitCalculatorAfterIdxBrokerFees() {
    val calc = TechnicalCalculator.calculateProfitAfterFees(
      buyPrice = 1000.0,
      sellPrice = 1100.0,
      lots = 10L,
      buyFeePct = 0.15,
      sellFeePct = 0.25,
      stopLossPrice = 950.0
    )
    assertEquals(1000L, calc.shares)
    assertEquals(1_000_000.0, calc.grossBuy, 1e-4)
    assertEquals(1_500.0, calc.buyFeeAmount, 1e-4)
    assertEquals(1_001_500.0, calc.totalCost, 1e-4)
    assertEquals(1_100_000.0, calc.grossSell, 1e-4)
    assertEquals(2_750.0, calc.sellFeeAmount, 1e-4)
    assertEquals(1_097_250.0, calc.netProceeds, 1e-4)
    assertEquals(95_750.0, calc.netProfit, 1e-4)
    assertTrue(calc.breakEvenPrice > 1000.0)
    assertTrue(calc.stopLossNetLoss!! < 0.0)
  }

  @Test
  fun testUniverseCsvParserHandlesBomAndFormats() {
    val issiSample = "\uFEFF1;AADI;Pt Adaro Andalan Indonesia Tbk;Energi\r\n2;TLKM;PT Telkom Indonesia Tbk;Infrastruktur\r\n"
    val parsedIssi = UniverseCsvParser.parseIssiCsv(issiSample)
    assertEquals(2, parsedIssi.size)
    assertEquals("AADI", parsedIssi[0].ticker)
    assertEquals("Energi", parsedIssi[0].sector)

    val jiiSample = "\uFEFFACES;PT Aspirasi Hidup Indonesia Tbk\r\nTLKM;PT Telkom Indonesia Tbk\r\n"
    val parsedJii = UniverseCsvParser.parseJii70Csv(jiiSample)
    assertEquals(2, parsedJii.size)
    assertEquals("ACES", parsedJii[0].ticker)
  }
}
