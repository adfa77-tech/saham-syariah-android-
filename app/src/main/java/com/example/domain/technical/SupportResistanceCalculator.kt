package com.example.domain.technical

import com.example.domain.model.Candle
import com.example.domain.model.SupportResistanceLevels
import kotlin.math.abs

/**
 * Computes real Support & Resistance price levels (S2, S1, R1, R2) from visible OHLCV candles
 * by combining local swing-high / swing-low pivot clustering with Classic Pivot fallbacks,
 * rounded to valid IDX (BEI) price tick fractions.
 */
object SupportResistanceCalculator {

  fun calculate(candles: List<Candle>): SupportResistanceLevels {
    if (candles.size < 2) return SupportResistanceLevels()
    val sorted = candles.sortedBy { it.timestampMs }
    val currentClose = sorted.last().close
    if (currentClose <= 0.0) return SupportResistanceLevels()

    val window = when {
      sorted.size >= 40 -> 3
      sorted.size >= 14 -> 2
      else -> 1
    }

    val swingHighs = mutableListOf<Double>()
    val swingLows = mutableListOf<Double>()
    for (i in window until sorted.size - window) {
      val h = sorted[i].high
      val l = sorted[i].low
      var isHigh = true
      var isLow = true
      for (j in i - window..i + window) {
        if (j == i) continue
        if (sorted[j].high > h) isHigh = false
        if (sorted[j].low < l) isLow = false
      }
      if (isHigh) swingHighs.add(h)
      if (isLow) swingLows.add(l)
    }

    // Classic pivot levels over full visible range as reliable structural anchors
    val periodHigh = sorted.maxOf { it.high }
    val periodLow = sorted.minOf { it.low }
    val pp = (periodHigh + periodLow + currentClose) / 3.0
    val classicR1 = (2.0 * pp) - periodLow
    val classicR2 = pp + (periodHigh - periodLow)
    val classicS1 = (2.0 * pp) - periodHigh
    val classicS2 = pp - (periodHigh - periodLow)

    val resistanceCandidates = clusterLevels(
      (swingHighs + listOf(periodHigh, classicR1, classicR2)).filter { it > currentClose * 1.003 }
    ).sorted()

    val supportCandidates = clusterLevels(
      (swingLows + listOf(periodLow, classicS1, classicS2)).filter { it > 0.0 && it < currentClose * 0.997 }
    ).sortedDescending()

    val r1Raw = resistanceCandidates.firstOrNull() ?: periodHigh.takeIf { it > currentClose }
    val r2Raw = resistanceCandidates.firstOrNull { r1Raw != null && it > r1Raw * 1.015 }
      ?: classicR2.takeIf { r1Raw != null && it > r1Raw * 1.01 }

    val s1Raw = supportCandidates.firstOrNull() ?: periodLow.takeIf { it > 0.0 && it < currentClose }
    val s2Raw = supportCandidates.firstOrNull { s1Raw != null && it < s1Raw * 0.985 }
      ?: classicS2.takeIf { s1Raw != null && it > 0.0 && it < s1Raw * 0.99 }

    return SupportResistanceLevels(
      resistance2 = r2Raw?.let { TechnicalCalculator.roundToIdxTick(it) },
      resistance1 = r1Raw?.let { TechnicalCalculator.roundToIdxTick(it) },
      support1 = s1Raw?.let { TechnicalCalculator.roundToIdxTick(it) },
      support2 = s2Raw?.let { TechnicalCalculator.roundToIdxTick(it) }
    )
  }

  private fun clusterLevels(raw: List<Double>, tolerancePct: Double = 0.015): List<Double> {
    if (raw.isEmpty()) return emptyList()
    val sorted = raw.sorted()
    val clusters = mutableListOf<MutableList<Double>>()
    for (price in sorted) {
      val target = clusters.lastOrNull { group ->
        val avg = group.average()
        avg > 0.0 && abs(price - avg) / avg <= tolerancePct
      }
      if (target != null) {
        target.add(price)
      } else {
        clusters.add(mutableListOf(price))
      }
    }
    return clusters.map { it.average() }
  }
}
