package com.example

import com.example.domain.tips.AntiBoncosSimulator
import com.example.domain.tips.TipCategory
import com.example.domain.tips.TradingTipsRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TradingTipsSimulatorTest {

  @Test
  fun allTipsHaveValidOrderedTradeExamples() {
    val tips = TradingTipsRepository.allTips
    assertTrue("Expected at least 8 trader principles", tips.size >= 8)
    assertTrue("Expected DAYTRADE tips", tips.any { it.category == TipCategory.DAYTRADE })
    assertTrue("Expected SWING tips", tips.any { it.category == TipCategory.SWING })
    assertTrue("Expected RISK tips", tips.any { it.category == TipCategory.RISK })

    tips.forEach { tip ->
      val ex = tip.example
      assertTrue("${tip.id}: SL must be below Entry", ex.stopLoss < ex.entryPrice)
      assertTrue("${tip.id}: TP1 must be above Entry", ex.target1 > ex.entryPrice)
      assertTrue("${tip.id}: TP2 must be >= TP1", ex.target2 >= ex.target1)
      assertTrue("${tip.id}: riskPct must be positive", ex.riskPct > 0.0)
      assertTrue("${tip.id}: capital must be positive", ex.defaultCapital > 0.0)
    }
  }

  @Test
  fun simulateComputesSafeLotAndBeatsAllInRisk() {
    val res = AntiBoncosSimulator.simulate(
      capitalRp = 10_000_000.0,
      riskPct = 1.0,
      entryPrice = 2000.0,
      stopLossPrice = 1900.0,
      targetPrice = 2300.0,
      buyFeePct = 0.15,
      sellFeePct = 0.25
    )
    assertTrue(res.isValid)
    assertTrue("Recommended lots should be positive", res.recommendedLots > 0L)
    assertTrue("Safe loss must stay within ~1% budget", res.actualRiskPctOfCapital <= 1.01)
    assertTrue("R:R should exceed 2.5 for 2000->2300 vs 1900", res.riskRewardRatio > 2.5)
    assertTrue("All-in loss should be strictly larger than safe loss", res.allInLossRp > res.netLossIfSlRp)
    assertTrue("Safe mode should survive more consecutive losses", res.lossesToLose20PctSafe > res.lossesToLose20PctAllIn)
    assertTrue("Total cost must not exceed capital", res.totalCostRp <= 10_000_000.0)
  }

  @Test
  fun simulateRejectsInvalidInputs() {
    val badSl = AntiBoncosSimulator.simulate(10_000_000.0, 1.0, 2000.0, 2100.0, 2400.0)
    assertFalse(badSl.isValid)

    val badTp = AntiBoncosSimulator.simulate(10_000_000.0, 1.0, 2000.0, 1900.0, 1950.0)
    assertFalse(badTp.isValid)

    val badCap = AntiBoncosSimulator.simulate(0.0, 1.0, 2000.0, 1900.0, 2400.0)
    assertFalse(badCap.isValid)
  }

  @Test
  fun fortyPercentWinRateAtOneToThreeIsProfitable() {
    val res = AntiBoncosSimulator.simulateTenTrades(
      startingCapitalRp = 10_000_000.0,
      riskPctPerTrade = 1.0,
      winRatePct = 40.0,
      rewardToRisk = 3.0
    )
    assertEquals(4, res.winCount)
    assertEquals(6, res.lossCount)
    assertEquals(11, res.equityCurve.size)
    assertTrue("Expected positive expectancy at 40% win rate & 1:3 R:R", res.expectancyPerTradeR > 0.0)
    assertTrue("Expected ending capital above starting capital", res.endingCapitalRp > 10_000_000.0)
  }

  @Test
  fun drawdownRecoveryMathMatchesClassicTable() {
    assertEquals(100.0, AntiBoncosSimulator.recoveryGainNeededPct(50.0), 0.01)
    assertEquals(25.0, AntiBoncosSimulator.recoveryGainNeededPct(20.0), 0.01)
    assertEquals(11.11, AntiBoncosSimulator.recoveryGainNeededPct(10.0), 0.05)
  }
}
