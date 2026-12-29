package com.example.domain.technical

import com.example.domain.model.Candle
import com.example.domain.model.StrategyAnalysis
import com.example.domain.model.StrategySignal
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class FloorPivots(
  val pp: Double,
  val r1: Double,
  val r2: Double,
  val s1: Double,
  val s2: Double
)

data class AdxResult(
  val adx: Double?,
  val plusDi: Double?,
  val minusDi: Double?
)

/**
 * Pure quantitative strategy engine for BEI (IDX) stocks:
 * 1) Daytrade (Intraday): Classic Floor Pivots (PP/R1/R2/S1/S2) + VWAP + Relative Volume + ATR% volatility filter + Buying Pressure.
 * 2) Multi-day Swing (3–15 Hari Bursa): EMA9/EMA21/MA50/MA200 trend stack + Wilder ADX(14)/+DI/-DI + MACD + RSI + Pullback/Donchian timing.
 */
object StrategyEngine {

  /**
   * Classic Floor Pivot Points calculated from the prior completed trading session candle.
   */
  fun calculateFloorPivots(candle: Candle): FloorPivots {
    val pp = (candle.high + candle.low + candle.close) / 3.0
    val range = (candle.high - candle.low).coerceAtLeast(0.0)
    return FloorPivots(
      pp = pp,
      r1 = (2.0 * pp) - candle.low,
      r2 = pp + range,
      s1 = (2.0 * pp) - candle.high,
      s2 = pp - range
    )
  }

  /**
   * Wilder's ADX (14) with +DI and -DI directional indicators.
   */
  fun computeAdx(candles: List<Candle>, period: Int = 14): AdxResult {
    if (period <= 0 || candles.size <= period * 2) {
      return AdxResult(adx = null, plusDi = null, minusDi = null)
    }

    val trList = DoubleArray(candles.size)
    val plusDmList = DoubleArray(candles.size)
    val minusDmList = DoubleArray(candles.size)

    for (i in 1 until candles.size) {
      val curr = candles[i]
      val prev = candles[i - 1]
      val upMove = curr.high - prev.high
      val downMove = prev.low - curr.low

      plusDmList[i] = if (upMove > downMove && upMove > 0.0) upMove else 0.0
      minusDmList[i] = if (downMove > upMove && downMove > 0.0) downMove else 0.0

      val r1 = curr.high - curr.low
      val r2 = abs(curr.high - prev.close)
      val r3 = abs(curr.low - prev.close)
      trList[i] = max(r1, max(r2, r3))
    }

    var smoothTr = 0.0
    var smoothPlusDm = 0.0
    var smoothMinusDm = 0.0
    for (i in 1..period) {
      smoothTr += trList[i]
      smoothPlusDm += plusDmList[i]
      smoothMinusDm += minusDmList[i]
    }

    val dxList = mutableListOf<Double>()
    var latestPlusDi = 0.0
    var latestMinusDi = 0.0

    for (i in period until candles.size) {
      if (i > period) {
        smoothTr = smoothTr - (smoothTr / period) + trList[i]
        smoothPlusDm = smoothPlusDm - (smoothPlusDm / period) + plusDmList[i]
        smoothMinusDm = smoothMinusDm - (smoothMinusDm / period) + minusDmList[i]
      }
      val plusDi = if (smoothTr > 0.0) (smoothPlusDm / smoothTr) * 100.0 else 0.0
      val minusDi = if (smoothTr > 0.0) (smoothMinusDm / smoothTr) * 100.0 else 0.0
      latestPlusDi = plusDi
      latestMinusDi = minusDi
      val diSum = plusDi + minusDi
      val dx = if (diSum > 0.0) (abs(plusDi - minusDi) / diSum) * 100.0 else 0.0
      dxList.add(dx)
    }

    if (dxList.size < period) {
      return AdxResult(adx = null, plusDi = latestPlusDi, minusDi = latestMinusDi)
    }

    var adx = dxList.take(period).average()
    for (i in period until dxList.size) {
      adx = ((adx * (period - 1)) + dxList[i]) / period
    }
    return AdxResult(adx = adx, plusDi = latestPlusDi, minusDi = latestMinusDi)
  }

  /**
   * Evaluates Intraday Daytrade Setup (Pivot + VWAP + RVol + ATR% + Buying Pressure).
   */
  fun evaluateDaytrade(
    sortedCandles: List<Candle>,
    ema9: Double?,
    vwap20: Double?,
    rsi14: Double?,
    atr14: Double?,
    relativeVolume: Double?,
    avgVol20: Double?,
    closePosInRange: Double
  ): StrategyAnalysis {
    if (sortedCandles.size < 20) {
      return StrategyAnalysis(
        strategyName = "Daytrade",
        horizonLabel = "Intraday (1 Hari)",
        signal = StrategySignal.UNAVAILABLE,
        buyReasons = listOf("Minimal 20 candle harian diperlukan untuk menghitung Pivot, VWAP, ATR% & RVol."),
        sellReasons = listOf("Belum tersedia level exit karena data historis belum mencukupi.")
      )
    }

    val latest = sortedCandles.last()
    val prev = sortedCandles[sortedCandles.size - 2]
    val price = latest.close
    val pivots = calculateFloorPivots(prev)
    val atr = atr14 ?: (price * 0.03)
    val atrPct = if (price > 0.0) (atr / price) * 100.0 else 0.0
    val avgDailyValue = (avgVol20 ?: latest.volume.toDouble()) * price

    var score = 45
    val buyReasons = mutableListOf<String>()
    val sellReasons = mutableListOf<String>()

    // 1. Liquidity check (BEI minimum turnover for clean intraday fill)
    if (avgDailyValue >= 5_000_000_000.0) {
      score += 12
      buyReasons.add("Likuiditas tinggi (nilai transaksi ~${formatRupiahCompact(avgDailyValue)}/hari), spread cenderung rapi")
    } else if (avgDailyValue >= 1_000_000_000.0) {
      score += 6
      buyReasons.add("Likuiditas cukup (~${formatRupiahCompact(avgDailyValue)}/hari)")
    } else {
      score -= 10
      sellReasons.add("Likuiditas rendah (< Rp 1 M/hari), rawan slip & sulit keluar cepat")
    }

    // 2. Relative Volume spike
    if (relativeVolume != null) {
      when {
        relativeVolume >= 1.5 && latest.close >= latest.open -> {
          score += 16
          buyReasons.add("Lonjakan volume beli (${format2(relativeVolume)}x rata-rata 20H) mengonfirmasi minat intraday")
        }
        relativeVolume >= 1.2 && latest.close >= latest.open -> {
          score += 10
          buyReasons.add("Volume relatif meningkat (${format2(relativeVolume)}x) mendukung dorongan harga")
        }
        relativeVolume >= 1.4 && latest.close < latest.open -> {
          score -= 14
          sellReasons.add("Distribusi intraday volume besar (${format2(relativeVolume)}x) dengan candle merah")
        }
        relativeVolume < 0.75 -> {
          score -= 6
          sellReasons.add("Volume lesu (${format2(relativeVolume)}x), momentum scalping/daytrade terbatas")
        }
      }
    }

    // 3. Floor Pivot Point bias (PP / R1 / S1)
    if (price >= pivots.pp) {
      score += 10
      buyReasons.add("Harga bertahan di atas Pivot Point (Rp ${formatInt(pivots.pp)}) — bias intraday bullish")
    } else {
      score -= 10
      sellReasons.add("Harga di bawah Pivot Point (Rp ${formatInt(pivots.pp)}) — risiko lanjut uji S1 (Rp ${formatInt(pivots.s1)})")
    }

    if (price > pivots.r1 && latest.close > latest.open) {
      score += 6
      buyReasons.add("Breakout menembus resistance R1 (Rp ${formatInt(pivots.r1)})")
    }

    // 4. VWAP & EMA9 dynamic support
    if (vwap20 != null) {
      if (price >= vwap20) {
        score += 8
        buyReasons.add("Harga berada di atas VWAP 20H (Rp ${formatInt(vwap20)})")
      } else {
        score -= 7
        sellReasons.add("Harga di bawah VWAP 20H (Rp ${formatInt(vwap20)}), rawan tekanan jual pantulan")
      }
    }
    if (ema9 != null && price >= ema9) {
      score += 5
      buyReasons.add("Momentum cepat aktif di atas EMA9 (Rp ${formatInt(ema9)})")
    }

    // 5. Buying pressure (close location inside daily range)
    if (closePosInRange >= 0.65 && latest.close >= latest.open) {
      score += 8
      buyReasons.add("Buyer dominan menjelang tutup (${formatInt(closePosInRange * 100)}% di rentang harian)")
    } else if (closePosInRange <= 0.30) {
      score -= 9
      sellReasons.add("Tekanan jual dominan (tutup di area low harian ${formatInt(closePosInRange * 100)}%)")
    }

    // 6. ATR% volatility sweet spot (must beat ~0.40% IDX roundtrip broker fee)
    when {
      atrPct in 2.2..8.5 -> {
        score += 6
        buyReasons.add("Volatilitas ATR ${format1(atrPct)}% ideal melewati fee broker (±0,40%)")
      }
      atrPct < 1.5 -> {
        score -= 6
        sellReasons.add("Rentang gerak terlalu sempit (ATR ${format1(atrPct)}%), kurang ideal untuk daytrade")
      }
      atrPct > 10.0 -> {
        score -= 4
        sellReasons.add("Volatilitas sangat liar (ATR ${format1(atrPct)}%), perkecil ukuran lot")
      }
    }

    // 7. RSI guard
    if (rsi14 != null) {
      when {
        rsi14 in 52.0..72.0 -> score += 5
        rsi14 > 78.0 -> {
          score -= 8
          sellReasons.add("RSI jenuh beli ekstrem (${format1(rsi14)}), rawan guyuran profit taking")
        }
        rsi14 < 38.0 -> {
          score -= 6
          sellReasons.add("RSI lemah (${format1(rsi14)}), tren intraday masih tertekan")
        }
      }
    }

    val finalScore = score.coerceIn(0, 100)
    val signal = when {
      finalScore >= 68 -> StrategySignal.BUY
      finalScore >= 48 -> StrategySignal.WATCH
      else -> StrategySignal.SELL
    }

    // Intraday execution levels rounded to IDX tick fraction
    val entryRaw = if (price > pivots.pp && (price - pivots.pp) / pivots.pp <= 0.025) {
      (price + pivots.pp) / 2.0
    } else {
      price
    }
    val entry = TechnicalCalculator.roundToIdxTick(entryRaw)

    val slCandidate = max(pivots.s1, entry - (0.75 * atr))
    val maxTightSl = entry * 0.955 // max 4.5% intraday stop loss discipline
    val stopLoss = TechnicalCalculator.roundToIdxTick(max(slCandidate, maxTightSl).coerceAtMost(entry - atr * 0.35))

    val tp1Candidate = if (pivots.r1 > entry * 1.012) min(pivots.r1, entry + 1.1 * atr) else entry + 1.0 * atr
    val tp1 = TechnicalCalculator.roundToIdxTick(max(tp1Candidate, entry * 1.015))
    val tp2 = TechnicalCalculator.roundToIdxTick(max(pivots.r2, max(entry + 1.8 * atr, tp1 * 1.02)))

    val risk = (entry - stopLoss).coerceAtLeast(0.0)
    val rr = if (risk > 0.0) (tp1 - entry) / risk else null

    // Always provide actionable, rule-based exit reasons
    sellReasons.add(0, "Take profit bertahap di TP1 Rp ${formatInt(tp1)} (area R1) atau TP2 Rp ${formatInt(tp2)} (R2)")
    sellReasons.add(1, "Cut loss wajib jika breakdown di bawah Rp ${formatInt(stopLoss)} atau gagal bertahan di PP Rp ${formatInt(pivots.pp)}")
    if (sellReasons.size < 3) {
      sellReasons.add("Tutup posisi sebelum sesi penutupan jika momentum volume melemah & gagal tembus high harian")
    }
    if (buyReasons.isEmpty()) {
      buyReasons.add("Belum ada konfirmasi breakout Pivot/VWAP dengan volume memadai — tunggu konfirmasi pembukaan")
    }

    return StrategyAnalysis(
      strategyName = "Daytrade",
      horizonLabel = "Intraday (1 Hari)",
      signal = signal,
      score = finalScore,
      entryPrice = entry,
      target1 = tp1,
      target2 = tp2,
      stopLoss = stopLoss,
      riskRewardRatio = rr,
      pivotPoint = TechnicalCalculator.roundToIdxTick(pivots.pp),
      resistance1 = TechnicalCalculator.roundToIdxTick(pivots.r1),
      resistance2 = TechnicalCalculator.roundToIdxTick(pivots.r2),
      support1 = TechnicalCalculator.roundToIdxTick(pivots.s1),
      support2 = TechnicalCalculator.roundToIdxTick(pivots.s2),
      atrPct = atrPct,
      avgDailyValue = avgDailyValue,
      buyReasons = buyReasons.distinct().take(5),
      sellReasons = sellReasons.distinct().take(5)
    )
  }

  /**
   * Evaluates Multi-Day Swing Setup (EMA9/21 + MA50/200 stack + ADX/+DI/-DI + MACD + RSI + Higher Low / Pullback / Breakout).
   */
  fun evaluateSwing(
    sortedCandles: List<Candle>,
    ema9: Double?,
    ema21: Double?,
    ma20: Double?,
    ma50: Double?,
    ma200: Double?,
    rsi14: Double?,
    prevRsi14: Double?,
    macdLine: Double?,
    macdSignal: Double?,
    macdHist: Double?,
    prevMacdHist: Double?,
    atr14: Double?,
    adxResult: AdxResult,
    relativeVolume: Double?,
    avgVol20: Double?
  ): StrategyAnalysis {
    if (sortedCandles.size < 25) {
      return StrategyAnalysis(
        strategyName = "Swing",
        horizonLabel = "3–15 Hari Bursa",
        signal = StrategySignal.UNAVAILABLE,
        buyReasons = listOf("Minimal 25 candle harian diperlukan untuk analisa Swing (EMA, MACD, ADX & struktur trend)."),
        sellReasons = listOf("Belum tersedia level exit karena data historis belum mencukupi.")
      )
    }

    val latest = sortedCandles.last()
    val price = latest.close
    val atr = atr14 ?: (price * 0.03)
    val atrPct = if (price > 0.0) (atr / price) * 100.0 else 0.0
    val avgDailyValue = (avgVol20 ?: latest.volume.toDouble()) * price

    var score = 46
    val buyReasons = mutableListOf<String>()
    val sellReasons = mutableListOf<String>()

    // 1. EMA/MA Trend Stack
    if (ema9 != null && ema21 != null && price > ema9 && ema9 > ema21) {
      score += 14
      buyReasons.add("Struktur bullish aktif: Harga > EMA9 (Rp ${formatInt(ema9)}) > EMA21 (Rp ${formatInt(ema21)})")
    } else if (ema21 != null && price >= ema21 * 0.985) {
      score += 7
      buyReasons.add("Harga menguji/bertahan di area support dinamis EMA21 (Rp ${formatInt(ema21)})")
    } else if (ema21 != null && price < ema21 * 0.97) {
      score -= 12
      sellReasons.add("Harga berada di bawah EMA21 (Rp ${formatInt(ema21)}) — momentum swing melemah")
    }

    if (ma50 != null) {
      if (price > ma50) {
        score += 8
        buyReasons.add("Tren menengah sehat di atas MA50 (Rp ${formatInt(ma50)})")
      } else {
        score -= 8
        sellReasons.add("Tren menengah bearish di bawah MA50 (Rp ${formatInt(ma50)})")
      }
    }
    if (ma200 != null && price > ma200) {
      score += 5
      buyReasons.add("Tren utama jangka panjang bullish (di atas MA200)")
    }

    // 2. Wilder ADX(14) & Directional Movement (+DI / -DI)
    val adx = adxResult.adx
    val plusDi = adxResult.plusDi
    val minusDi = adxResult.minusDi
    if (adx != null && plusDi != null && minusDi != null) {
      if (adx >= 20.0 && plusDi > minusDi) {
        score += 12
        buyReasons.add("Tren kuat terarah (ADX ${format1(adx)}, +DI ${format1(plusDi)} > -DI ${format1(minusDi)})")
      } else if (adx >= 20.0 && minusDi > plusDi) {
        score -= 12
        sellReasons.add("Tren turun kuat (ADX ${format1(adx)}, -DI ${format1(minusDi)} dominan)")
      }
    }

    // 3. Higher Low & Donchian 20D Breakout / Healthy Pullback
    val recentLow5 = sortedCandles.takeLast(5).minOf { it.low }
    val priorLow15 = sortedCandles.dropLast(5).takeLast(15).minOfOrNull { it.low }
    if (priorLow15 != null && recentLow5 > priorLow15) {
      score += 8
      buyReasons.add("Struktur Higher Low terbentuk (Rp ${formatInt(recentLow5)} > Rp ${formatInt(priorLow15)})")
    }

    val high20 = sortedCandles.takeLast(20).maxOf { it.high }
    if (high20 > 0.0 && price >= high20 * 0.97 && (relativeVolume ?: 1.0) >= 1.15) {
      score += 9
      buyReasons.add("Breakout mendekati/menembus High 20H (Rp ${formatInt(high20)}) disertai volume")
    }

    // 4. MACD momentum
    if (macdLine != null && macdSignal != null) {
      if (macdLine > macdSignal) {
        score += 8
        buyReasons.add("MACD berada di atas garis signal (golden cross / bullish)")
      } else {
        score -= 8
        sellReasons.add("MACD di bawah garis signal (death cross / bearish)")
      }
    }
    if (macdHist != null && prevMacdHist != null && macdHist > prevMacdHist) {
      score += 5
    }

    // 5. RSI timing
    if (rsi14 != null) {
      when {
        rsi14 in 45.0..66.0 -> {
          score += 8
          buyReasons.add("RSI di zona ideal swing (${format1(rsi14)}), ruang kenaikan masih terbuka")
        }
        rsi14 in 30.0..45.0 && prevRsi14 != null && rsi14 > prevRsi14 -> {
          score += 6
          buyReasons.add("RSI berbalik naik dari koreksi (${format1(prevRsi14)} → ${format1(rsi14)})")
        }
        rsi14 > 74.0 -> {
          score -= 7
          sellReasons.add("RSI overbought (${format1(rsi14)}), tunggu pullback sebelum entry baru")
        }
      }
    }

    val finalScore = score.coerceIn(0, 100)
    val signal = when {
      finalScore >= 68 -> StrategySignal.BUY
      finalScore >= 46 -> StrategySignal.WATCH
      else -> StrategySignal.SELL
    }

    val supportRef = ema21 ?: ma20 ?: price
    val entryRaw = if (price > supportRef && (price - supportRef) / supportRef <= 0.045) {
      (price + supportRef) / 2.0
    } else {
      price
    }
    val entry = TechnicalCalculator.roundToIdxTick(entryRaw)

    val swingLow10 = sortedCandles.takeLast(10).minOf { it.low }
    val atrStop = entry - (1.5 * atr)
    val rawStop = min(atrStop, max(swingLow10 * 0.99, entry * 0.90))
    val stopLoss = TechnicalCalculator.roundToIdxTick(rawStop.coerceAtLeast(entry * 0.88))

    val risk = (entry - stopLoss).coerceAtLeast(0.0)
    val tp1 = TechnicalCalculator.roundToIdxTick(max(entry + 2.0 * atr, entry + risk * 1.6))
    val tp2 = TechnicalCalculator.roundToIdxTick(max(entry + 3.5 * atr, entry + risk * 2.6))
    val rr = if (risk > 0.0) (tp1 - entry) / risk else null

    val horizon = if (adx != null && adx >= 25.0) "5–15 Hari Bursa" else "3–10 Hari Bursa"

    sellReasons.add(0, "Take profit bertahap di TP1 Rp ${formatInt(tp1)} (2×ATR) & TP2 Rp ${formatInt(tp2)} (3,5×ATR)")
    sellReasons.add(1, "Trailing stop / exit bila penutupan harian turun di bawah EMA21 (Rp ${formatInt(supportRef)})")
    sellReasons.add(2, "Cut loss disiplin jika harga menyentuh Stop Loss Rp ${formatInt(stopLoss)}")
    if (buyReasons.isEmpty()) {
      buyReasons.add("Struktur tren belum mengonfirmasi sinyal beli swing — pantau sampai harga reclaim EMA21/MA50")
    }

    return StrategyAnalysis(
      strategyName = "Swing",
      horizonLabel = horizon,
      signal = signal,
      score = finalScore,
      entryPrice = entry,
      target1 = tp1,
      target2 = tp2,
      stopLoss = stopLoss,
      riskRewardRatio = rr,
      atrPct = atrPct,
      avgDailyValue = avgDailyValue,
      buyReasons = buyReasons.distinct().take(5),
      sellReasons = sellReasons.distinct().take(5)
    )
  }

  private fun format1(v: Double): String = String.format(Locale.US, "%.1f", v)
  private fun format2(v: Double): String = String.format(Locale.US, "%.2f", v)
  private fun formatInt(v: Double): String = String.format(Locale.forLanguageTag("id-ID"), "%,.0f", v)

  private fun formatRupiahCompact(value: Double): String = when {
    value >= 1_000_000_000_000.0 -> "Rp ${format2(value / 1_000_000_000_000.0)} T"
    value >= 1_000_000_000.0 -> "Rp ${format2(value / 1_000_000_000.0)} M"
    value >= 1_000_000.0 -> "Rp ${format1(value / 1_000_000.0)} jt"
    else -> "Rp ${formatInt(value)}"
  }
}
