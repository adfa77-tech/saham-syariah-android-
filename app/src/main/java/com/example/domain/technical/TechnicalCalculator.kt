package com.example.domain.technical

import com.example.domain.model.Candle
import com.example.domain.model.ProfitCalculation
import com.example.domain.model.Recommendation
import com.example.domain.model.RelativeStrengthResult
import com.example.domain.model.TechnicalSnapshot
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong
import kotlin.math.sqrt

object TechnicalCalculator {

  /**
   * IDX (BEI) stock price tick fraction rounding rule.
   */
  fun roundToIdxTick(price: Double): Double {
    if (price.isNaN() || price.isInfinite() || price <= 0.0) return 0.0
    val tick = when {
      price < 200.0 -> 1.0
      price < 500.0 -> 2.0
      price < 2000.0 -> 5.0
      price < 5000.0 -> 10.0
      else -> 25.0
    }
    return ((price / tick).roundToLong() * tick).coerceAtLeast(tick)
  }

  fun smaSeries(values: List<Double>, period: Int): List<Double?> {
    if (period <= 0 || values.isEmpty()) return List(values.size) { null }
    val out = MutableList<Double?>(values.size) { null }
    var sum = 0.0
    for (i in values.indices) {
      sum += values[i]
      if (i >= period) {
        sum -= values[i - period]
      }
      if (i >= period - 1) {
        out[i] = sum / period
      }
    }
    return out
  }

  fun smaLatest(values: List<Double>, period: Int): Double? {
    if (period <= 0 || values.size < period) return null
    return values.takeLast(period).average()
  }

  /**
   * Standard EMA seeded with SMA of first `period` valid values.
   */
  fun emaSeries(values: List<Double>, period: Int): List<Double?> {
    if (period <= 0 || values.size < period) return List(values.size) { null }
    val out = MutableList<Double?>(values.size) { null }
    val k = 2.0 / (period + 1.0)
    val seed = values.take(period).average()
    out[period - 1] = seed
    var prev = seed
    for (i in period until values.size) {
      val curr = (values[i] - prev) * k + prev
      out[i] = curr
      prev = curr
    }
    return out
  }

  /**
   * Wilder's RSI (default period 14).
   */
  fun rsiSeries(closes: List<Double>, period: Int = 14): List<Double?> {
    if (period <= 0 || closes.size <= period) return List(closes.size) { null }
    val out = MutableList<Double?>(closes.size) { null }
    var gainSum = 0.0
    var lossSum = 0.0
    for (i in 1..period) {
      val diff = closes[i] - closes[i - 1]
      if (diff >= 0.0) gainSum += diff else lossSum += -diff
    }
    var avgGain = gainSum / period
    var avgLoss = lossSum / period
    out[period] = computeRsiValue(avgGain, avgLoss)

    for (i in (period + 1) until closes.size) {
      val diff = closes[i] - closes[i - 1]
      val gain = if (diff > 0.0) diff else 0.0
      val loss = if (diff < 0.0) -diff else 0.0
      avgGain = (avgGain * (period - 1) + gain) / period
      avgLoss = (avgLoss * (period - 1) + loss) / period
      out[i] = computeRsiValue(avgGain, avgLoss)
    }
    return out
  }

  private fun computeRsiValue(avgGain: Double, avgLoss: Double): Double {
    if (avgLoss == 0.0 && avgGain == 0.0) return 50.0
    if (avgLoss == 0.0) return 100.0
    val rs = avgGain / avgLoss
    return 100.0 - (100.0 / (1.0 + rs))
  }

  data class MacdSeriesResult(
    val macdLine: List<Double?>,
    val signalLine: List<Double?>,
    val histogram: List<Double?>
  )

  fun macdSeries(
    closes: List<Double>,
    fastPeriod: Int = 12,
    slowPeriod: Int = 26,
    signalPeriod: Int = 9
  ): MacdSeriesResult {
    val fast = emaSeries(closes, fastPeriod)
    val slow = emaSeries(closes, slowPeriod)
    val macd = MutableList<Double?>(closes.size) { null }
    val validMacdValues = mutableListOf<Double>()
    val validIndices = mutableListOf<Int>()

    for (i in closes.indices) {
      val f = fast[i]
      val s = slow[i]
      if (f != null && s != null) {
        val m = f - s
        macd[i] = m
        validMacdValues.add(m)
        validIndices.add(i)
      }
    }

    val signalRaw = emaSeries(validMacdValues, signalPeriod)
    val signal = MutableList<Double?>(closes.size) { null }
    val hist = MutableList<Double?>(closes.size) { null }
    for (j in validIndices.indices) {
      val idx = validIndices[j]
      val sig = signalRaw[j]
      val m = macd[idx]
      signal[idx] = sig
      if (m != null && sig != null) {
        hist[idx] = m - sig
      }
    }
    return MacdSeriesResult(macd, signal, hist)
  }

  /**
   * Wilder's Average True Range (ATR).
   */
  fun atrSeries(candles: List<Candle>, period: Int = 14): List<Double?> {
    if (period <= 0 || candles.size <= period) return List(candles.size) { null }
    val tr = MutableList(candles.size) { 0.0 }
    tr[0] = (candles[0].high - candles[0].low).coerceAtLeast(0.0)
    for (i in 1 until candles.size) {
      val prevClose = candles[i - 1].close
      val range1 = candles[i].high - candles[i].low
      val range2 = abs(candles[i].high - prevClose)
      val range3 = abs(candles[i].low - prevClose)
      tr[i] = max(range1, max(range2, range3))
    }

    val out = MutableList<Double?>(candles.size) { null }
    var sum = 0.0
    for (i in 1..period) {
      sum += tr[i]
    }
    var prevAtr = sum / period
    out[period] = prevAtr
    for (i in (period + 1) until candles.size) {
      prevAtr = (prevAtr * (period - 1) + tr[i]) / period
      out[i] = prevAtr
    }
    return out
  }

  data class BollingerSeriesResult(
    val upper: List<Double?>,
    val middle: List<Double?>,
    val lower: List<Double?>
  )

  /**
   * Bollinger Bands using population standard deviation (TradingView / Yahoo standard).
   */
  fun bollingerSeries(
    closes: List<Double>,
    period: Int = 20,
    multiplier: Double = 2.0
  ): BollingerSeriesResult {
    val upper = MutableList<Double?>(closes.size) { null }
    val middle = MutableList<Double?>(closes.size) { null }
    val lower = MutableList<Double?>(closes.size) { null }
    if (period <= 0 || closes.size < period) {
      return BollingerSeriesResult(upper, middle, lower)
    }

    for (i in (period - 1) until closes.size) {
      var sum = 0.0
      for (j in (i - period + 1)..i) sum += closes[j]
      val mean = sum / period
      var varianceSum = 0.0
      for (j in (i - period + 1)..i) {
        val d = closes[j] - mean
        varianceSum += d * d
      }
      val stdDev = sqrt(varianceSum / period)
      middle[i] = mean
      upper[i] = mean + multiplier * stdDev
      lower[i] = mean - multiplier * stdDev
    }
    return BollingerSeriesResult(upper, middle, lower)
  }

  /**
   * Rolling Volume Weighted Average Price (VWAP) over `window` bars using typical price.
   */
  fun rollingVwapSeries(candles: List<Candle>, window: Int = 20): List<Double?> {
    if (window <= 0 || candles.isEmpty()) return List(candles.size) { null }
    val out = MutableList<Double?>(candles.size) { null }
    for (i in candles.indices) {
      val start = (i - window + 1).coerceAtLeast(0)
      var pvSum = 0.0
      var volSum = 0.0
      for (j in start..i) {
        val c = candles[j]
        val typical = (c.high + c.low + c.close) / 3.0
        val vol = c.volume.coerceAtLeast(0L).toDouble()
        pvSum += typical * vol
        volSum += vol
      }
      out[i] = if (volSum > 0.0) pvSum / volSum else null
    }
    return out
  }

  /**
   * Computes full technical snapshot, accumulation & rebound scanners, technical score,
   * recommendation, and Entry/TP/SL trade plan from chronological historical candles.
   */
  fun analyze(candles: List<Candle>): TechnicalSnapshot {
    if (candles.isEmpty()) return TechnicalSnapshot()
    val sorted = candles.sortedBy { it.timestampMs }
    val closes = sorted.map { it.close }
    val latest = sorted.last()
    val prev = sorted.getOrNull(sorted.size - 2)
    val price = latest.close

    val ma20Series = smaSeries(closes, 20)
    val ma50Series = smaSeries(closes, 50)
    val ma200Series = smaSeries(closes, 200)
    val rsiSeries = rsiSeries(closes, 14)
    val macdRes = macdSeries(closes, 12, 26, 9)
    val atrRes = atrSeries(sorted, 14)
    val bbRes = bollingerSeries(closes, 20, 2.0)
    val vwapSeries = rollingVwapSeries(sorted, 20)

    val ma20 = ma20Series.lastOrNull()
    val ma50 = ma50Series.lastOrNull()
    val ma200 = ma200Series.lastOrNull()
    val rsi14 = rsiSeries.lastOrNull()
    val prevRsi14 = rsiSeries.getOrNull(rsiSeries.size - 2)
    val minRsi5 = rsiSeries.takeLast(5).filterNotNull().minOrNull()
    val macdLine = macdRes.macdLine.lastOrNull()
    val macdSignal = macdRes.signalLine.lastOrNull()
    val macdHist = macdRes.histogram.lastOrNull()
    val prevMacdHist = macdRes.histogram.getOrNull(macdRes.histogram.size - 2)
    val atr14 = atrRes.lastOrNull()
    val bbUpper = bbRes.upper.lastOrNull()
    val bbMiddle = bbRes.middle.lastOrNull()
    val bbLower = bbRes.lower.lastOrNull()
    val vwap20 = vwapSeries.lastOrNull()

    val bbBandwidthPct = if (bbUpper != null && bbLower != null && bbMiddle != null && bbMiddle > 0.0) {
      ((bbUpper - bbLower) / bbMiddle) * 100.0
    } else null

    val bbPercentB = if (bbUpper != null && bbLower != null && (bbUpper - bbLower) > 0.0) {
      (price - bbLower) / (bbUpper - bbLower)
    } else null

    // Relative volume (latest bar vs prior 20-bar average to avoid self-bias)
    val prior20Vols = if (sorted.size > 1) {
      sorted.dropLast(1).takeLast(20).map { it.volume.toDouble() }
    } else emptyList()
    val avgVol20 = prior20Vols.takeIf { it.isNotEmpty() }?.average()
    val relativeVolume = if (avgVol20 != null && avgVol20 > 0.0) {
      latest.volume.toDouble() / avgVol20
    } else null

    // Price action metrics
    val last20 = sorted.takeLast(20)
    val high20 = last20.maxOfOrNull { it.high } ?: latest.high
    val low20 = last20.minOfOrNull { it.low } ?: latest.low
    val last60 = sorted.takeLast(60)
    val high60 = last60.maxOfOrNull { it.high } ?: high20

    val distFrom20High = if (high20 > 0.0) ((price - high20) / high20) * 100.0 else null
    val distFrom20Low = if (low20 > 0.0) ((price - low20) / low20) * 100.0 else null
    val drawdown60 = if (high60 > 0.0) ((price - high60) / high60) * 100.0 else null
    val reboundFrom20Low = if (low20 > 0.0) ((price - low20) / low20) * 100.0 else null

    val dayRange = latest.high - latest.low
    val closePosInRange = if (dayRange > 0.0) (latest.close - latest.low) / dayRange else 0.5

    // Trend strength (0..100)
    var trendPts = 50.0
    if (ma20 != null) trendPts += if (price >= ma20) 10.0 else -10.0
    if (ma50 != null) trendPts += if (price >= ma50) 12.0 else -12.0
    if (ma20 != null && ma50 != null) trendPts += if (ma20 > ma50) 10.0 else -10.0
    if (ma200 != null) {
      trendPts += if (price >= ma200) 10.0 else -10.0
      if (ma50 != null) trendPts += if (ma50 > ma200) 8.0 else -8.0
    }
    val trendStrength = trendPts.coerceIn(0.0, 100.0)

    // -------------------------------------------------------------------------
    // Scanner 1: Akumulasi Sebelum Breakout
    // -------------------------------------------------------------------------
    var accScore = 0
    val accReasons = mutableListOf<String>()
    if (relativeVolume != null && relativeVolume >= 1.25) {
      accScore += 28
      accReasons.add("Volume relatif tinggi (${format2(relativeVolume)}x rata-rata 20H)")
    } else if (relativeVolume != null && relativeVolume >= 1.05) {
      accScore += 14
      accReasons.add("Volume mulai meningkat (${format2(relativeVolume)}x rata-rata 20H)")
    }
    // Recent 5-day average volume vs previous 15-day average
    if (sorted.size >= 20) {
      val vol5 = sorted.takeLast(5).map { it.volume.toDouble() }.average()
      val volPrev15 = sorted.dropLast(5).takeLast(15).map { it.volume.toDouble() }.average()
      if (volPrev15 > 0.0 && vol5 / volPrev15 >= 1.15) {
        accScore += 14
        accReasons.add("Akumulasi volume 5H di atas rata-rata 15H sebelumnya")
      }
    }
    // Tight Bollinger Band squeeze / consolidation
    if (bbBandwidthPct != null && bbBandwidthPct <= 14.0) {
      accScore += 22
      accReasons.add("Volatilitas menyempit (BB Width ${format1(bbBandwidthPct)}%)")
    } else if (bbBandwidthPct != null && bbBandwidthPct <= 22.0) {
      accScore += 10
      accReasons.add("Konsolidasi harga relatif ketat (BB Width ${format1(bbBandwidthPct)}%)")
    }
    // Price near resistance without extended breakdown
    if (distFrom20High != null && distFrom20High >= -7.0 && distFrom20High <= 0.5) {
      accScore += 18
      accReasons.add("Harga menjaga area dekat resistance 20H (${format1(distFrom20High)}%)")
    }
    // Price above MA20 / VWAP + strong close
    if (ma20 != null && price >= ma20 * 0.99) {
      accScore += 10
      accReasons.add("Harga bertahan di atas/dekat MA20")
    }
    if (vwap20 != null && price >= vwap20) {
      accScore += 8
      accReasons.add("Harga di atas VWAP 20H")
    }
    if (closePosInRange >= 0.65 && latest.close >= latest.open) {
      accScore += 8
      accReasons.add("Price action tutup dekat area high harian")
    }
    val finalAccScore = accScore.coerceIn(0, 100)
    val isAccumulation = finalAccScore >= 55 && sorted.size >= 20

    // -------------------------------------------------------------------------
    // Scanner 2: Rebound Scanner
    // -------------------------------------------------------------------------
    var rebScore = 0
    val rebReasons = mutableListOf<String>()
    if (drawdown60 != null && drawdown60 <= -10.0) {
      rebScore += 24
      rebReasons.add("Tertekan ${format1(drawdown60)}% dari puncak 60H (potensi technical rebound)")
    } else if (drawdown60 != null && drawdown60 <= -6.0) {
      rebScore += 12
      rebReasons.add("Koreksi ${format1(drawdown60)}% dari puncak 60H")
    }
    if (minRsi5 != null && minRsi5 <= 38.0 && rsi14 != null && prevRsi14 != null && rsi14 > prevRsi14) {
      rebScore += 26
      rebReasons.add("RSI berbalik naik dari jenuh jual (${format1(prevRsi14)} → ${format1(rsi14)})")
    } else if (rsi14 != null && rsi14 in 30.0..48.0 && prevRsi14 != null && rsi14 > prevRsi14) {
      rebScore += 14
      rebReasons.add("Momentum RSI mulai pulih (${format1(rsi14)})")
    }
    if (macdHist != null && prevMacdHist != null && macdHist > prevMacdHist) {
      rebScore += 16
      rebReasons.add("Histogram MACD membaik")
    }
    if (bbPercentB != null && bbPercentB <= 0.35 && latest.close > latest.open) {
      rebScore += 16
      rebReasons.add("Candle hijau dari area bawah Bollinger Bands")
    }
    if (prev != null && latest.close > latest.open && latest.close > prev.close && closePosInRange >= 0.6) {
      rebScore += 14
      rebReasons.add("Reversal candle kuat menguat vs penutupan kemarin")
    }
    if (relativeVolume != null && relativeVolume >= 1.15 && latest.close > latest.open) {
      rebScore += 12
      rebReasons.add("Rebound didukung volume (${format2(relativeVolume)}x)")
    }
    val finalRebScore = rebScore.coerceIn(0, 100)
    val isRebound = finalRebScore >= 52 && sorted.size >= 20 && latest.close >= (prev?.close ?: latest.close)

    // -------------------------------------------------------------------------
    // Overall Technical Score (0..100) — null if insufficient candle data
    // -------------------------------------------------------------------------
    val canScore = sorted.size >= 20
    var techScore = 50
    val recReasons = mutableListOf<String>()

    if (canScore) {
      // Moving averages (up to +-24)
      if (ma20 != null) {
        if (price > ma20) {
          techScore += 8
          recReasons.add("Harga di atas MA20")
        } else {
          techScore -= 7
          recReasons.add("Harga di bawah MA20")
        }
      }
      if (ma50 != null) {
        if (price > ma50) {
          techScore += 8
          recReasons.add("Tren menengah positif (di atas MA50)")
        } else {
          techScore -= 8
          recReasons.add("Harga di bawah MA50")
        }
      }
      if (ma20 != null && ma50 != null) {
        if (ma20 > ma50) techScore += 4 else techScore -= 4
      }
      if (ma200 != null) {
        if (price > ma200) {
          techScore += 6
          recReasons.add("Tren jangka panjang bullish (di atas MA200)")
        } else {
          techScore -= 6
        }
      }

      // RSI (up to +-12)
      if (rsi14 != null) {
        when {
          rsi14 in 50.0..68.0 -> {
            techScore += 10
            recReasons.add("RSI sehat bullish (${format1(rsi14)})")
          }
          rsi14 in 40.0..50.0 && prevRsi14 != null && rsi14 > prevRsi14 -> {
            techScore += 6
            recReasons.add("RSI mulai menanjak (${format1(rsi14)})")
          }
          rsi14 < 30.0 -> {
            techScore += 4
            recReasons.add("RSI oversold ekstrem (${format1(rsi14)}), pantau rebound")
          }
          rsi14 > 75.0 -> {
            techScore -= 6
            recReasons.add("RSI overbought (${format1(rsi14)}), rawan profit taking")
          }
          rsi14 < 45.0 -> techScore -= 6
        }
      }

      // MACD (up to +-12)
      if (macdLine != null && macdSignal != null && macdHist != null) {
        if (macdLine > macdSignal) {
          techScore += 7
          recReasons.add("MACD bullish di atas garis signal")
        } else {
          techScore -= 7
          recReasons.add("MACD bearish di bawah garis signal")
        }
        if (prevMacdHist != null) {
          if (macdHist > prevMacdHist) techScore += 4 else techScore -= 3
        }
      }

      // VWAP (up to +-6)
      if (vwap20 != null) {
        if (price >= vwap20) {
          techScore += 5
          recReasons.add("Harga bertahan di atas VWAP 20H")
        } else {
          techScore -= 5
        }
      }

      // Volume (up to +-8)
      if (relativeVolume != null) {
        val bullishDay = latest.close >= (prev?.close ?: latest.open)
        if (relativeVolume >= 1.3 && bullishDay) {
          techScore += 8
          recReasons.add("Volume konfirmasi penguatan (${format2(relativeVolume)}x)")
        } else if (relativeVolume >= 1.3 && !bullishDay) {
          techScore -= 7
          recReasons.add("Tekanan distribusi volume tinggi (${format2(relativeVolume)}x)")
        }
      }

      // Bollinger Bands position
      if (bbPercentB != null) {
        if (bbPercentB in 0.55..0.95) techScore += 3
        if (bbPercentB < 0.05) techScore -= 4
      }
    } else {
      recReasons.add("Data historis belum cukup (minimal 20 candle harian)")
    }

    val finalTechScore = if (canScore) techScore.coerceIn(0, 100) else null

    val recommendation = when {
      finalTechScore == null -> Recommendation.NO_RECOMMENDATION
      finalTechScore >= 76 -> Recommendation.STRONG_BUY
      finalTechScore >= 60 -> Recommendation.BUY
      finalTechScore <= 35 -> Recommendation.SELL
      else -> Recommendation.NO_RECOMMENDATION
    }

    // Trade Plan: Entry, TP1, TP2, Stop Loss
    val effectiveAtr = atr14 ?: (price * 0.025)
    val entryPrice = if (canScore && recommendation != Recommendation.SELL) {
      val baseEntry = when {
        ma20 != null && price > ma20 && (price - ma20) / ma20 < 0.04 -> (price + ma20) / 2.0
        else -> price
      }
      roundToIdxTick(baseEntry)
    } else null

    val stopLoss = if (entryPrice != null) {
      val atrStop = entryPrice - (1.5 * effectiveAtr)
      val swingLow = sorted.takeLast(10).minOfOrNull { it.low } ?: atrStop
      val rawSl = min(atrStop, max(swingLow * 0.99, entryPrice * 0.90))
      roundToIdxTick(rawSl.coerceAtLeast(entryPrice * 0.85))
    } else null

    val risk = if (entryPrice != null && stopLoss != null && entryPrice > stopLoss) {
      entryPrice - stopLoss
    } else null

    val targetProfit1 = if (entryPrice != null && risk != null) {
      roundToIdxTick(entryPrice + risk * 1.5)
    } else null

    val targetProfit2 = if (entryPrice != null && risk != null) {
      roundToIdxTick(entryPrice + risk * 2.5)
    } else null

    val riskReward = if (targetProfit1 != null && entryPrice != null && risk != null && risk > 0.0) {
      (targetProfit1 - entryPrice) / risk
    } else null

    val mergedReasons = recReasons.distinct().take(5).ifEmpty {
      listOf("Menunggu data pasar terbaru untuk analisa teknikal")
    }

    val ema9 = emaSeries(closes, 9).lastOrNull()
    val ema21 = emaSeries(closes, 21).lastOrNull()
    val adxResult = StrategyEngine.computeAdx(sorted, 14)
    val daytradePlan = StrategyEngine.evaluateDaytrade(
      sortedCandles = sorted,
      ema9 = ema9,
      vwap20 = vwap20,
      rsi14 = rsi14,
      atr14 = atr14,
      relativeVolume = relativeVolume,
      avgVol20 = avgVol20,
      closePosInRange = closePosInRange
    )
    val swingPlan = StrategyEngine.evaluateSwing(
      sortedCandles = sorted,
      ema9 = ema9,
      ema21 = ema21,
      ma20 = ma20,
      ma50 = ma50,
      ma200 = ma200,
      rsi14 = rsi14,
      prevRsi14 = prevRsi14,
      macdLine = macdLine,
      macdSignal = macdSignal,
      macdHist = macdHist,
      prevMacdHist = prevMacdHist,
      atr14 = atr14,
      adxResult = adxResult,
      relativeVolume = relativeVolume,
      avgVol20 = avgVol20
    )
    val institutionalFlow = InstitutionalFlowCalculator.analyze(
      sortedCandles = sorted,
      relativeVolume = relativeVolume,
      avgVol20 = avgVol20,
      closePosInRange = closePosInRange
    )

    return TechnicalSnapshot(
      ma20 = ma20,
      ma50 = ma50,
      ma200 = ma200,
      ema9 = ema9,
      ema21 = ema21,
      rsi14 = rsi14,
      adx14 = adxResult.adx,
      plusDi14 = adxResult.plusDi,
      minusDi14 = adxResult.minusDi,
      macdLine = macdLine,
      macdSignal = macdSignal,
      macdHistogram = macdHist,
      vwap20 = vwap20,
      atr14 = atr14,
      bbUpper = bbUpper,
      bbMiddle = bbMiddle,
      bbLower = bbLower,
      bbBandwidthPct = bbBandwidthPct,
      bbPercentB = bbPercentB,
      relativeVolume = relativeVolume,
      avgVolume20 = avgVol20,
      distanceFrom20HighPct = distFrom20High,
      distanceFrom20LowPct = distFrom20Low,
      drawdown60Pct = drawdown60,
      reboundFrom20LowPct = reboundFrom20Low,
      closePositionInRange = closePosInRange,
      trendStrength = trendStrength,
      accumulationScore = finalAccScore,
      isAccumulationCandidate = isAccumulation,
      accumulationReasons = accReasons,
      reboundScore = finalRebScore,
      isReboundCandidate = isRebound,
      reboundReasons = rebReasons,
      technicalScore = finalTechScore,
      recommendation = recommendation,
      recommendationReasons = mergedReasons,
      entryPrice = entryPrice,
      targetProfit1 = targetProfit1,
      targetProfit2 = targetProfit2,
      stopLoss = stopLoss,
      riskRewardRatio = riskReward,
      daytrade = daytradePlan,
      swing = swingPlan,
      institutionalFlow = institutionalFlow,
      rsiSeries = rsiSeries,
      macdLineSeries = macdRes.macdLine,
      macdSignalSeries = macdRes.signalLine,
      macdHistSeries = macdRes.histogram,
      ma20Series = ma20Series,
      ma50Series = ma50Series,
      ma200Series = ma200Series,
      bbUpperSeries = bbRes.upper,
      bbLowerSeries = bbRes.lower,
      vwapSeries = vwapSeries
    )
  }

  /**
   * Relative Strength comparison between a stock and IHSG (^JKSE), indexed to 100 on first shared date.
   */
  fun calculateRelativeStrength(
    stockCandles: List<Candle>,
    ihsgCandles: List<Candle>
  ): RelativeStrengthResult {
    if (stockCandles.isEmpty() || ihsgCandles.isEmpty()) {
      return RelativeStrengthResult(
        stockReturnPct = null,
        ihsgReturnPct = null,
        alphaPct = null,
        timestamps = emptyList(),
        stockIndexed = emptyList(),
        ihsgIndexed = emptyList(),
        rsRatioSeries = emptyList()
      )
    }

    // Align by UTC day key (timestampMs / 86_400_000L)
    val dayMs = 86_400_000L
    val ihsgByDay = ihsgCandles.associateBy { it.timestampMs / dayMs }
    val aligned = stockCandles.sortedBy { it.timestampMs }.mapNotNull { s ->
      val idx = ihsgByDay[s.timestampMs / dayMs] ?: return@mapNotNull null
      if (s.close <= 0.0 || idx.close <= 0.0) return@mapNotNull null
      Triple(s.timestampMs, s.close, idx.close)
    }

    if (aligned.size < 2) {
      return RelativeStrengthResult(
        stockReturnPct = null,
        ihsgReturnPct = null,
        alphaPct = null,
        timestamps = emptyList(),
        stockIndexed = emptyList(),
        ihsgIndexed = emptyList(),
        rsRatioSeries = emptyList()
      )
    }

    val baseStock = aligned.first().second
    val baseIhsg = aligned.first().third
    val timestamps = aligned.map { it.first }
    val stockIndexed = aligned.map { (it.second / baseStock) * 100.0 }
    val ihsgIndexed = aligned.map { (it.third / baseIhsg) * 100.0 }
    val rsRatio = stockIndexed.zip(ihsgIndexed) { s, i -> if (i > 0.0) (s / i) * 100.0 else 100.0 }
    val stockRet = stockIndexed.last() - 100.0
    val ihsgRet = ihsgIndexed.last() - 100.0

    return RelativeStrengthResult(
      stockReturnPct = stockRet,
      ihsgReturnPct = ihsgRet,
      alphaPct = stockRet - ihsgRet,
      timestamps = timestamps,
      stockIndexed = stockIndexed,
      ihsgIndexed = ihsgIndexed,
      rsRatioSeries = rsRatio
    )
  }

  /**
   * IDX Profit Calculator including broker buy/sell fees (1 lot = 100 shares).
   */
  fun calculateProfitAfterFees(
    buyPrice: Double,
    sellPrice: Double,
    lots: Long,
    buyFeePct: Double = 0.15,
    sellFeePct: Double = 0.25,
    stopLossPrice: Double? = null
  ): ProfitCalculation {
    val safeLots = lots.coerceAtLeast(1L)
    val shares = safeLots * 100L
    val safeBuy = buyPrice.coerceAtLeast(0.0)
    val safeSell = sellPrice.coerceAtLeast(0.0)
    val buyRate = buyFeePct.coerceAtLeast(0.0) / 100.0
    val sellRate = sellFeePct.coerceAtLeast(0.0) / 100.0

    val grossBuy = safeBuy * shares
    val buyFeeAmount = grossBuy * buyRate
    val totalCost = grossBuy + buyFeeAmount

    val grossSell = safeSell * shares
    val sellFeeAmount = grossSell * sellRate
    val netProceeds = grossSell - sellFeeAmount

    val netProfit = netProceeds - totalCost
    val netReturnPct = if (totalCost > 0.0) (netProfit / totalCost) * 100.0 else 0.0

    val breakEvenRaw = if (1.0 - sellRate > 0.0) {
      safeBuy * (1.0 + buyRate) / (1.0 - sellRate)
    } else safeBuy

    val slLoss: Double?
    val slPct: Double?
    if (stopLossPrice != null && stopLossPrice > 0.0 && totalCost > 0.0) {
      val slGross = stopLossPrice * shares
      val slNet = slGross * (1.0 - sellRate)
      slLoss = slNet - totalCost
      slPct = (slLoss / totalCost) * 100.0
    } else {
      slLoss = null
      slPct = null
    }

    return ProfitCalculation(
      buyPrice = safeBuy,
      sellPrice = safeSell,
      stopLossPrice = stopLossPrice,
      lots = safeLots,
      shares = shares,
      buyFeePct = buyFeePct,
      sellFeePct = sellFeePct,
      grossBuy = grossBuy,
      buyFeeAmount = buyFeeAmount,
      totalCost = totalCost,
      grossSell = grossSell,
      sellFeeAmount = sellFeeAmount,
      netProceeds = netProceeds,
      netProfit = netProfit,
      netReturnPct = netReturnPct,
      breakEvenPrice = roundToIdxTick(breakEvenRaw),
      stopLossNetLoss = slLoss,
      stopLossReturnPct = slPct
    )
  }

  private fun format1(v: Double): String = String.format(java.util.Locale.US, "%.1f", v)
  private fun format2(v: Double): String = String.format(java.util.Locale.US, "%.2f", v)
}
