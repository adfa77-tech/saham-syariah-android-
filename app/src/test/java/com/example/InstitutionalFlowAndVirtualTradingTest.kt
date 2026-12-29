package com.example

import com.example.domain.model.Candle
import com.example.domain.technical.InstitutionalFlowCalculator
import com.example.domain.trading.VirtualTradingEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InstitutionalFlowAndVirtualTradingTest {

  private fun buildAccumulationCandles(): List<Candle> {
    val startMs = 1_700_000_000_000L
    val dayMs = 86_400_000L
    return (0 until 30).map { i ->
      val isUp = i >= 10 && i % 4 != 3
      val base = 1000.0 + i * 8.0
      val open = if (isUp) base - 6.0 else base + 4.0
      val close = if (isUp) base + 12.0 else base - 2.0
      val high = maxOf(open, close) + 4.0
      val low = minOf(open, close) - 3.0
      val volume = when {
        i >= 25 -> 12_000_000L // strong recent 5D volume surge
        isUp -> 6_500_000L
        else -> 2_200_000L
      }
      Candle(
        timestampMs = startMs + i * dayMs,
        open = open,
        high = high,
        low = low,
        close = close,
        volume = volume
      )
    }
  }

  @Test
  fun institutionalFlow_returnsNaWhenInsufficientCandles() {
    val short = (0 until 15).map { i ->
      Candle(1_700_000_000_000L + i * 86_400_000L, 100.0, 105.0, 99.0, 103.0, 1_000_000L)
    }
    val snap = InstitutionalFlowCalculator.analyze(
      sortedCandles = short,
      relativeVolume = 1.5,
      avgVol20 = 1_000_000.0,
      closePosInRange = 0.8
    )
    assertFalse(snap.isBandarAccumulation)
    assertEquals("N/A", snap.label)
    assertNull(snap.cmf20)
    assertNull(snap.mfi14)
  }

  @Test
  fun institutionalFlow_detectsLiquidBigVolumeAccumulation() {
    val candles = buildAccumulationCandles()
    val avgVol20 = candles.takeLast(20).map { it.volume.toDouble() }.average()
    val rvol = candles.last().volume.toDouble() / avgVol20
    val latest = candles.last()
    val closePos = (latest.close - latest.low) / (latest.high - latest.low)

    val cmf = InstitutionalFlowCalculator.computeCmf(candles, 20)
    val mfi = InstitutionalFlowCalculator.computeMfi(candles, 14)
    val obvPct = InstitutionalFlowCalculator.computeObvChangePct(candles, 20)
    val upDown = InstitutionalFlowCalculator.computeUpDownVolumeRatio(candles, 20)

    assertNotNull(cmf)
    assertTrue("Expected positive CMF20, got $cmf", (cmf ?: -1.0) > 0.1)
    assertNotNull(mfi)
    assertTrue("Expected healthy MFI14, got $mfi", (mfi ?: 0.0) > 50.0)
    assertNotNull(obvPct)
    assertTrue("Expected rising OBV %, got $obvPct", (obvPct ?: 0.0) > 0.0)
    assertNotNull(upDown)
    assertTrue("Expected up/down volume > 1.3x, got $upDown", (upDown ?: 0.0) > 1.3)

    val snap = InstitutionalFlowCalculator.analyze(
      sortedCandles = candles,
      relativeVolume = rvol,
      avgVol20 = avgVol20,
      closePosInRange = closePos
    )
    assertTrue("Expected bandar accumulation candidate, got score=${snap.score} label=${snap.label}", snap.isBandarAccumulation)
    assertTrue("Expected score >= 60, got ${snap.score}", snap.score >= 60)
  }

  @Test
  fun virtualTrading_buyPreviewAndMaxLotsWorkCorrectly() {
    val cash = 10_000_000.0
    val price = 1_000.0
    val feePct = 0.15

    val maxLots = VirtualTradingEngine.maxAffordableLots(cash, price, feePct)
    assertEquals(99L, maxLots) // 99 lots * 100 * 1000 * 1.0015 = 9,914,850 <= 10,000,000

    val validBuy = VirtualTradingEngine.previewBuy(cash, price, 50L, feePct)
    assertTrue(validBuy.isValid)
    assertEquals(5_000_000.0, validBuy.grossAmount, 0.01)
    assertEquals(7_500.0, validBuy.feeAmount, 0.01)
    assertEquals(5_007_500.0, validBuy.totalCost, 0.01)
    assertEquals(4_992_500.0, validBuy.remainingCash, 0.01)

    val overBuy = VirtualTradingEngine.previewBuy(cash, price, 100L, feePct)
    assertFalse(overBuy.isValid)
    assertNotNull(overBuy.errorMessage)
  }

  @Test
  fun virtualTrading_sellPreviewComputesRealizedPnlAndValidatesLots() {
    val costBasis = 5_007_500.0 // 50 lots bought at 1000 + 0.15% fee
    val sellValid = VirtualTradingEngine.previewSell(
      availableLots = 50L,
      totalCostBasis = costBasis,
      price = 1_100.0,
      lots = 25L,
      sellFeePct = 0.25
    )
    assertTrue(sellValid.isValid)
    // gross = 25 * 100 * 1100 = 2,750,000; fee = 6,875; net = 2,743,125; costSold = 2,503,750
    assertEquals(2_750_000.0, sellValid.grossAmount, 0.01)
    assertEquals(6_875.0, sellValid.feeAmount, 0.01)
    assertEquals(2_743_125.0, sellValid.netProceeds, 0.01)
    assertEquals(239_375.0, sellValid.realizedPnl, 0.01)
    assertEquals(25L, sellValid.remainingLots)

    val sellTooMuch = VirtualTradingEngine.previewSell(
      availableLots = 10L,
      totalCostBasis = 1_000_000.0,
      price = 1_100.0,
      lots = 15L,
      sellFeePct = 0.25
    )
    assertFalse(sellTooMuch.isValid)
    assertNotNull(sellTooMuch.errorMessage)
  }

  @Test
  fun virtualTrading_summarizePortfolioHandlesMissingPricesHonestly() {
    val summary = VirtualTradingEngine.summarizePortfolio(
      initialCash = 100_000_000.0,
      cashBalance = 80_000_000.0,
      positions = listOf(
        Triple("TLKM", 10L, 3_000.0 to 3_000_000.0),
        Triple("BRIS", 20L, 2_000.0 to 4_000_000.0)
      ),
      latestPrices = mapOf("TLKM" to 3_300.0, "BRIS" to null),
      totalRealizedPnl = 500_000.0
    )
    assertEquals(1, summary.missingPriceCount)
    val tlkm = summary.holdings.first { it.ticker == "TLKM" }
    val bris = summary.holdings.first { it.ticker == "BRIS" }
    assertEquals(300_000.0, tlkm.unrealizedPnl ?: 0.0, 0.01)
    assertNull(bris.currentPrice)
    assertNull(bris.unrealizedPnl)
    assertEquals(87_300_000.0, summary.totalEquity, 0.01) // 80M cash + 3.3M TLKM + 4M BRIS cost fallback
  }
}
