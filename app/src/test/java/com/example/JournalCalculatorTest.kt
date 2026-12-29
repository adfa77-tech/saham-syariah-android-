package com.example

import com.example.data.local.TradeJournalEntity
import com.example.domain.technical.JournalCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JournalCalculatorTest {

  @Test
  fun testEmptyJournalSummary() {
    val summary = JournalCalculator.computeSummary(emptyList(), emptyMap())
    assertEquals(0, summary.totalTrades)
    assertNull(summary.winRatePct)
    assertNull(summary.unrealizedPnl)
    assertNull(summary.profitFactor)
    assertEquals(0.0, summary.realizedPnl, 1e-6)
  }

  @Test
  fun testSummaryWithClosedAndOpenTrades() {
    val winTrade = TradeJournalEntity(
      id = 1L,
      ticker = "TLKM",
      strategy = "Swing",
      status = "CLOSED",
      buyDateMs = 1000L,
      buyPrice = 3000.0,
      lots = 10L,
      buyFeePct = 0.15,
      sellPrice = 3300.0,
      sellFeePct = 0.25
    )
    val lossTrade = TradeJournalEntity(
      id = 2L,
      ticker = "ADRO",
      strategy = "Rebound",
      status = "CLOSED",
      buyDateMs = 2000L,
      buyPrice = 2000.0,
      lots = 10L,
      buyFeePct = 0.15,
      sellPrice = 1900.0,
      sellFeePct = 0.25
    )
    val openTrade = TradeJournalEntity(
      id = 3L,
      ticker = "INDF",
      strategy = "Akumulasi",
      status = "OPEN",
      buyDateMs = 3000L,
      buyPrice = 7000.0,
      lots = 5L,
      buyFeePct = 0.15,
      sellFeePct = 0.25
    )

    val livePrices = mapOf("INDF" to 7200.0)
    val summary = JournalCalculator.computeSummary(listOf(winTrade, lossTrade, openTrade), livePrices)

    assertEquals(3, summary.totalTrades)
    assertEquals(1, summary.openTrades)
    assertEquals(2, summary.closedTrades)
    assertEquals(1, summary.winCount)
    assertEquals(1, summary.lossCount)
    assertEquals(50.0, summary.winRatePct!!, 1e-4)
    assertNotNull(summary.profitFactor)
    assertTrue(summary.profitFactor!! > 1.0)
    assertTrue(summary.realizedPnl > 0.0)
    assertNotNull(summary.unrealizedPnl)
    assertTrue(summary.unrealizedPnl!! > 0.0)
  }
}
