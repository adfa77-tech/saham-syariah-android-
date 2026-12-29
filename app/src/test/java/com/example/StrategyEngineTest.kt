package com.example

import com.example.domain.model.Candle
import com.example.domain.model.StrategySignal
import com.example.domain.technical.StrategyEngine
import com.example.domain.technical.TechnicalCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StrategyEngineTest {

  private fun generateTrendCandles(
    count: Int,
    startPrice: Double,
    step: Double,
    volume: Long = 5_000_000L,
    spreadRatio: Double = 0.025
  ): List<Candle> {
    val startMs = 1_700_000_000_000L
    val dayMs = 86_400_000L
    return List(count) { idx ->
      val close = (startPrice + idx * step).coerceAtLeast(50.0)
      val halfSpread = close * spreadRatio
      val open = if (step >= 0.0) (close - halfSpread * 0.45).coerceAtLeast(50.0) else close + halfSpread * 0.45
      val high = maxOf(open, close) + halfSpread * 0.55
      val low = (minOf(open, close) - halfSpread * 0.55).coerceAtLeast(50.0)
      Candle(
        timestampMs = startMs + idx * dayMs,
        open = open,
        high = high,
        low = low,
        close = close,
        volume = volume
      )
    }
  }

  @Test
  fun testCalculateFloorPivotsExactFormula() {
    val prev = Candle(
      timestampMs = 1L,
      open = 1000.0,
      high = 1100.0,
      low = 950.0,
      close = 1040.0,
      volume = 1_000_000L
    )
    val pivots = StrategyEngine.calculateFloorPivots(prev)
    val expectedPp = (1100.0 + 950.0 + 1040.0) / 3.0
    assertEquals(expectedPp, pivots.pp, 1e-6)
    assertEquals((2.0 * expectedPp) - 950.0, pivots.r1, 1e-6)
    assertEquals(expectedPp + 150.0, pivots.r2, 1e-6)
    assertEquals((2.0 * expectedPp) - 1100.0, pivots.s1, 1e-6)
    assertEquals(expectedPp - 150.0, pivots.s2, 1e-6)
  }

  @Test
  fun testComputeAdxInsufficientAndDirectionalTrend() {
    val shortCandles = generateTrendCandles(count = 20, startPrice = 1000.0, step = 10.0)
    val shortAdx = StrategyEngine.computeAdx(shortCandles, period = 14)
    assertNull(shortAdx.adx)
    assertNull(shortAdx.plusDi)
    assertNull(shortAdx.minusDi)

    val uptrendCandles = generateTrendCandles(count = 60, startPrice = 1000.0, step = 15.0, spreadRatio = 0.015)
    val upAdx = StrategyEngine.computeAdx(uptrendCandles, period = 14)
    assertNotNull(upAdx.adx)
    assertNotNull(upAdx.plusDi)
    assertNotNull(upAdx.minusDi)
    assertTrue("Uptrend ADX should be strong (> 20), got ${upAdx.adx}", upAdx.adx!! > 20.0)
    assertTrue("Uptrend +DI should exceed -DI", upAdx.plusDi!! > upAdx.minusDi!!)

    val downtrendCandles = generateTrendCandles(count = 60, startPrice = 2000.0, step = -15.0, spreadRatio = 0.015)
    val downAdx = StrategyEngine.computeAdx(downtrendCandles, period = 14)
    assertNotNull(downAdx.adx)
    assertTrue("Downtrend -DI should exceed +DI", downAdx.minusDi!! > downAdx.plusDi!!)
  }

  @Test
  fun testEvaluateDaytradeUnavailableOnInsufficientData() {
    val candles = generateTrendCandles(count = 15, startPrice = 1000.0, step = 5.0)
    val result = StrategyEngine.evaluateDaytrade(
      sortedCandles = candles,
      ema9 = 1050.0,
      vwap20 = 1030.0,
      rsi14 = 60.0,
      atr14 = 30.0,
      relativeVolume = 1.6,
      avgVol20 = 5_000_000.0,
      closePosInRange = 0.85
    )
    assertEquals(StrategySignal.UNAVAILABLE, result.signal)
    assertNull(result.entryPrice)
    assertTrue(result.buyReasons.isNotEmpty())
    assertTrue(result.sellReasons.isNotEmpty())
  }

  @Test
  fun testEvaluateDaytradeBullishBreakoutProducesBuySignalAndReasons() {
    val candles = generateTrendCandles(count = 30, startPrice = 1000.0, step = 12.0, volume = 8_000_000L, spreadRatio = 0.025).toMutableList()
    val prev = candles[candles.lastIndex - 1]
    val breakoutClose = prev.high + 25.0
    candles[candles.lastIndex] = candles.last().copy(
      open = prev.close + 5.0,
      high = breakoutClose + 5.0,
      low = prev.close,
      close = breakoutClose,
      volume = 14_000_000L
    )

    val result = StrategyEngine.evaluateDaytrade(
      sortedCandles = candles,
      ema9 = breakoutClose - 45.0,
      vwap20 = breakoutClose - 80.0,
      rsi14 = 63.0,
      atr14 = breakoutClose * 0.035,
      relativeVolume = 1.75,
      avgVol20 = 8_000_000.0,
      closePosInRange = 0.90
    )

    assertEquals(StrategySignal.BUY, result.signal)
    assertNotNull(result.score)
    assertTrue("Expected Daytrade score >= 68, got ${result.score}", result.score!! >= 68)
    assertNotNull(result.entryPrice)
    assertNotNull(result.target1)
    assertNotNull(result.target2)
    assertNotNull(result.stopLoss)
    assertNotNull(result.pivotPoint)
    assertNotNull(result.riskRewardRatio)
    assertTrue(result.stopLoss!! < result.entryPrice!!)
    assertTrue(result.target1!! > result.entryPrice!!)
    assertTrue(result.target2!! > result.target1!!)
    assertTrue(result.buyReasons.isNotEmpty())
    assertTrue(result.sellReasons.isNotEmpty())
  }

  @Test
  fun testEvaluateSwingUnavailableAndStrongUptrendBuy() {
    val shortCandles = generateTrendCandles(count = 20, startPrice = 1000.0, step = 8.0)
    val shortResult = StrategyEngine.evaluateSwing(
      sortedCandles = shortCandles,
      ema9 = null,
      ema21 = null,
      ma20 = null,
      ma50 = null,
      ma200 = null,
      rsi14 = null,
      prevRsi14 = null,
      macdLine = null,
      macdSignal = null,
      macdHist = null,
      prevMacdHist = null,
      atr14 = null,
      adxResult = StrategyEngine.computeAdx(shortCandles),
      relativeVolume = null,
      avgVol20 = null
    )
    assertEquals(StrategySignal.UNAVAILABLE, shortResult.signal)

    val candles = generateTrendCandles(count = 220, startPrice = 1000.0, step = 10.0, volume = 6_000_000L, spreadRatio = 0.02)
    val price = candles.last().close
    val adxResult = StrategyEngine.computeAdx(candles)
    val swing = StrategyEngine.evaluateSwing(
      sortedCandles = candles,
      ema9 = price - 35.0,
      ema21 = price - 90.0,
      ma20 = price - 95.0,
      ma50 = price - 240.0,
      ma200 = price - 900.0,
      rsi14 = 61.0,
      prevRsi14 = 58.0,
      macdLine = 28.0,
      macdSignal = 21.0,
      macdHist = 7.0,
      prevMacdHist = 5.5,
      atr14 = price * 0.03,
      adxResult = adxResult,
      relativeVolume = 1.35,
      avgVol20 = 6_000_000.0
    )

    assertEquals(StrategySignal.BUY, swing.signal)
    assertNotNull(swing.entryPrice)
    assertNotNull(swing.target1)
    assertNotNull(swing.target2)
    assertNotNull(swing.stopLoss)
    assertNotNull(swing.riskRewardRatio)
    assertTrue(swing.stopLoss!! < swing.entryPrice!!)
    assertTrue(swing.target1!! > swing.entryPrice!!)
    assertTrue(swing.target2!! > swing.target1!!)
    assertTrue(swing.buyReasons.isNotEmpty())
    assertTrue(swing.sellReasons.isNotEmpty())
  }

  @Test
  fun testTechnicalCalculatorAnalyzePopulatesBothStrategies() {
    val candles = generateTrendCandles(count = 220, startPrice = 1200.0, step = 8.0, volume = 7_500_000L, spreadRatio = 0.025).toMutableList()
    val last = candles.last()
    candles[candles.lastIndex] = last.copy(volume = 13_000_000L, close = last.close + 15.0, high = last.high + 20.0)

    val snapshot = TechnicalCalculator.analyze(candles)
    assertNotNull(snapshot.ema9)
    assertNotNull(snapshot.ema21)
    assertNotNull(snapshot.adx14)
    assertNotNull(snapshot.plusDi14)
    assertNotNull(snapshot.minusDi14)
    assertEquals("Daytrade", snapshot.daytrade.strategyName)
    assertEquals("Swing", snapshot.swing.strategyName)
    assertTrue(snapshot.daytrade.signal != StrategySignal.UNAVAILABLE)
    assertTrue(snapshot.swing.signal != StrategySignal.UNAVAILABLE)
    assertTrue(snapshot.daytrade.buyReasons.isNotEmpty())
    assertTrue(snapshot.daytrade.sellReasons.isNotEmpty())
    assertTrue(snapshot.swing.buyReasons.isNotEmpty())
    assertTrue(snapshot.swing.sellReasons.isNotEmpty())
  }
}
