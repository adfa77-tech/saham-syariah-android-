package com.example

import com.example.domain.model.Candle
import com.example.domain.model.ChartTimeframe
import com.example.domain.technical.SupportResistanceCalculator
import com.example.domain.technical.TechnicalCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

class SupportResistanceCalculatorTest {

  @Test
  fun emptyAndSingleCandleReturnNullLevels() {
    val empty = SupportResistanceCalculator.calculate(emptyList())
    assertNull(empty.support1)
    assertNull(empty.support2)
    assertNull(empty.resistance1)
    assertNull(empty.resistance2)

    val single = SupportResistanceCalculator.calculate(
      listOf(Candle(1_000L, 1000.0, 1050.0, 980.0, 1020.0, 100_000L))
    )
    assertNull(single.support1)
    assertNull(single.support2)
    assertNull(single.resistance1)
    assertNull(single.resistance2)
  }

  @Test
  fun oscillatingCandlesProduceOrderedLevelsAroundClose() {
    val candles = (0 until 80).map { i ->
      val base = 2000.0 + sin(i * 0.45) * 180.0
      Candle(
        timestampMs = 1_700_000_000_000L + i * 86_400_000L,
        open = base - 10.0,
        high = base + 35.0,
        low = base - 35.0,
        close = base,
        volume = 1_000_000L
      )
    }
    val lastClose = candles.last().close
    val levels = SupportResistanceCalculator.calculate(candles)

    assertNotNull(levels.support1)
    assertNotNull(levels.resistance1)
    assertTrue("Expected S1 < close, got S1=${levels.support1}, close=$lastClose", levels.support1!! < lastClose)
    assertTrue("Expected R1 > close, got R1=${levels.resistance1}, close=$lastClose", levels.resistance1!! > lastClose)

    levels.support2?.let { s2 ->
      assertTrue("Expected S2 <= S1, got S2=$s2, S1=${levels.support1}", s2 <= levels.support1!!)
    }
    levels.resistance2?.let { r2 ->
      assertTrue("Expected R2 >= R1, got R2=$r2, R1=${levels.resistance1}", r2 >= levels.resistance1!!)
    }

    listOfNotNull(levels.support2, levels.support1, levels.resistance1, levels.resistance2).forEach { lvl ->
      assertEquals(TechnicalCalculator.roundToIdxTick(lvl), lvl, 0.001)
    }
  }

  @Test
  fun chartTimeframeContainsAllSevenRequestedOptions() {
    val labels = ChartTimeframe.entries.map { it.label }
    assertEquals(listOf("1H", "1M", "1B", "6B", "1T", "2T", "3T"), labels)
    assertEquals("1d", ChartTimeframe.D1.range)
    assertEquals("5m", ChartTimeframe.D1.interval)
    assertEquals("5d", ChartTimeframe.W1.range)
    assertEquals("1mo", ChartTimeframe.M1.range)
    assertEquals("6mo", ChartTimeframe.M6.range)
    assertEquals("1y", ChartTimeframe.Y1.range)
    assertEquals("2y", ChartTimeframe.Y2.range)
    assertEquals("3y", ChartTimeframe.Y3.range)
  }
}
