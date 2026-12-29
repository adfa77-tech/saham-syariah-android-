package com.example.domain.technical

import com.example.domain.model.Candle
import com.example.domain.model.InstitutionalFlowSnapshot
import java.util.Locale
import kotlin.math.abs

/**
 * Computes institutional / "bandar" volume accumulation proxies purely from real OHLCV candles:
 * - Chaikin Money Flow (CMF 20)
 * - Money Flow Index (MFI 14)
 * - On-Balance Volume (OBV) 20-day trend
 * - Up/Down Volume Ratio (20D)
 * - Big-volume absorption (high RVol with controlled price range & firm close)
 * - Daily liquidity turnover filter (Rupiah)
 */
object InstitutionalFlowCalculator {

  fun computeCmf(candles: List<Candle>, period: Int = 20): Double? {
    if (period <= 0 || candles.size < period) return null
    val slice = candles.takeLast(period)
    var mfvSum = 0.0
    var volSum = 0.0
    for (c in slice) {
      val range = c.high - c.low
      val vol = c.volume.coerceAtLeast(0L).toDouble()
      if (vol <= 0.0) continue
      val mfm = if (range > 0.0) ((c.close - c.low) - (c.high - c.close)) / range else 0.0
      mfvSum += mfm * vol
      volSum += vol
    }
    return if (volSum > 0.0) mfvSum / volSum else null
  }

  fun computeMfi(candles: List<Candle>, period: Int = 14): Double? {
    if (period <= 0 || candles.size <= period) return null
    val slice = candles.takeLast(period + 1)
    var posFlow = 0.0
    var negFlow = 0.0
    for (i in 1 until slice.size) {
      val prevTypical = (slice[i - 1].high + slice[i - 1].low + slice[i - 1].close) / 3.0
      val currTypical = (slice[i].high + slice[i].low + slice[i].close) / 3.0
      val rawFlow = currTypical * slice[i].volume.coerceAtLeast(0L).toDouble()
      when {
        currTypical > prevTypical -> posFlow += rawFlow
        currTypical < prevTypical -> negFlow += rawFlow
      }
    }
    return when {
      posFlow == 0.0 && negFlow == 0.0 -> 50.0
      negFlow == 0.0 -> 100.0
      else -> {
        val ratio = posFlow / negFlow
        100.0 - (100.0 / (1.0 + ratio))
      }
    }
  }

  fun computeObvChangePct(candles: List<Candle>, lookback: Int = 20): Double? {
    if (candles.size < lookback + 1) return null
    var obv = 0.0
    val obvSeries = DoubleArray(candles.size)
    for (i in 1 until candles.size) {
      val vol = candles[i].volume.coerceAtLeast(0L).toDouble()
      when {
        candles[i].close > candles[i - 1].close -> obv += vol
        candles[i].close < candles[i - 1].close -> obv -= vol
      }
      obvSeries[i] = obv
    }
    val curr = obvSeries.last()
    val past = obvSeries[candles.size - 1 - lookback]
    val avgVol = candles.takeLast(lookback).map { it.volume.coerceAtLeast(0L).toDouble() }.average()
    val denom = abs(past).coerceAtLeast(avgVol * 2.0)
    return if (denom > 0.0) ((curr - past) / denom) * 100.0 else null
  }

  fun computeUpDownVolumeRatio(candles: List<Candle>, period: Int = 20): Double? {
    if (candles.size < period + 1) return null
    val start = candles.size - period
    var upVol = 0.0
    var downVol = 0.0
    for (i in start until candles.size) {
      val vol = candles[i].volume.coerceAtLeast(0L).toDouble()
      val prevClose = candles[i - 1].close
      val currClose = candles[i].close
      when {
        currClose > prevClose || (currClose == prevClose && currClose >= candles[i].open) -> upVol += vol
        else -> downVol += vol
      }
    }
    return when {
      downVol <= 0.0 && upVol > 0.0 -> 3.0
      downVol <= 0.0 -> null
      else -> (upVol / downVol).coerceAtMost(5.0)
    }
  }

  fun analyze(
    sortedCandles: List<Candle>,
    relativeVolume: Double?,
    avgVol20: Double?,
    closePosInRange: Double
  ): InstitutionalFlowSnapshot {
    if (sortedCandles.size < 21) {
      return InstitutionalFlowSnapshot(
        label = "N/A",
        reasons = listOf("Minimal 21 candle harian diperlukan untuk proxy akumulasi volume institusi/bandar.")
      )
    }

    val latest = sortedCandles.last()
    val price = latest.close
    val avgDailyValue = (avgVol20 ?: latest.volume.toDouble()) * price
    val cmf20 = computeCmf(sortedCandles, 20)
    val mfi14 = computeMfi(sortedCandles, 14)
    val obvChangePct = computeObvChangePct(sortedCandles, 20)
    val upDownRatio = computeUpDownVolumeRatio(sortedCandles, 20)

    val vol5 = sortedCandles.takeLast(5).map { it.volume.toDouble() }.average()
    val volPrev15 = sortedCandles.dropLast(5).takeLast(15).map { it.volume.toDouble() }.average()
    val vol5vs15Ratio = if (volPrev15 > 0.0) vol5 / volPrev15 else null

    val close5Ago = sortedCandles[sortedCandles.size - 6].close
    val ret5dPct = if (close5Ago > 0.0) ((price - close5Ago) / close5Ago) * 100.0 else 0.0

    var score = 20
    val reasons = mutableListOf<String>()

    // 1. Big-volume spike or sustained 5D vs 15D inflow
    when {
      relativeVolume != null && relativeVolume >= 2.0 && latest.close >= latest.open -> {
        score += 24
        reasons.add("Lonjakan volume sangat besar (${format2(relativeVolume)}x rata-rata 20H) pada candle hijau")
      }
      relativeVolume != null && relativeVolume >= 1.45 && latest.close >= latest.open -> {
        score += 18
        reasons.add("Volume beli besar (${format2(relativeVolume)}x rata-rata 20H)")
      }
      relativeVolume != null && relativeVolume >= 1.25 && closePosInRange >= 0.55 -> {
        score += 12
        reasons.add("Penyerapan volume tinggi (${format2(relativeVolume)}x) dengan penutupan kuat")
      }
      relativeVolume != null && relativeVolume >= 1.6 && latest.close < latest.open && closePosInRange < 0.35 -> {
        score -= 18
        reasons.add("Waspada distribusi: volume besar (${format2(relativeVolume)}x) pada candle merah")
      }
    }

    if (vol5vs15Ratio != null && vol5vs15Ratio >= 1.30) {
      score += 12
      reasons.add("Rata-rata volume 5H naik ${formatInt((vol5vs15Ratio - 1.0) * 100)}% vs 15H sebelumnya")
    }

    // 2. Chaikin Money Flow (CMF 20)
    if (cmf20 != null) {
      when {
        cmf20 >= 0.14 -> {
          score += 20
          reasons.add("Arus modal masuk kuat (CMF 20H: +${format2(cmf20)})")
        }
        cmf20 >= 0.05 -> {
          score += 12
          reasons.add("Arus uang bersih positif (CMF 20H: +${format2(cmf20)})")
        }
        cmf20 <= -0.10 -> {
          score -= 16
          reasons.add("Arus modal keluar (CMF 20H: ${format2(cmf20)})")
        }
      }
    }

    // 3. Up / Down Volume Ratio
    if (upDownRatio != null) {
      when {
        upDownRatio >= 1.6 -> {
          score += 16
          reasons.add("Dominasi volume naik ${format2(upDownRatio)}x dibanding volume turun (20H)")
        }
        upDownRatio >= 1.25 -> {
          score += 9
          reasons.add("Volume hari naik lebih unggul (${format2(upDownRatio)}x)")
        }
        upDownRatio <= 0.75 -> {
          score -= 12
          reasons.add("Volume hari turun mendominasi (${format2(upDownRatio)}x)")
        }
      }
    }

    // 4. OBV Trend
    if (obvChangePct != null) {
      when {
        obvChangePct >= 18.0 -> {
          score += 10
          reasons.add("OBV menanjak kuat (+${format1(obvChangePct)}% dalam 20H)")
        }
        obvChangePct >= 6.0 -> {
          score += 5
          reasons.add("OBV cenderung akumulatif (+${format1(obvChangePct)}%)")
        }
        obvChangePct <= -15.0 -> {
          score -= 10
          reasons.add("OBV melemah (${format1(obvChangePct)}% dalam 20H)")
        }
      }
    }

    // 5. MFI (Money Flow Index)
    if (mfi14 != null) {
      when {
        mfi14 in 45.0..76.0 -> {
          score += 8
          reasons.add("MFI 14H sehat di ${format1(mfi14)} (ruang markup masih terbuka)")
        }
        mfi14 > 84.0 -> {
          score -= 6
          reasons.add("MFI jenuh beli ekstrem (${format1(mfi14)}), rawan profit taking")
        }
      }
    }

    // 6. Absorption detection (big volume, controlled price, firm close)
    val absorptionDetected = (relativeVolume ?: 0.0) >= 1.3 &&
      abs(ret5dPct) <= 10.0 &&
      closePosInRange >= 0.55 &&
      (cmf20 ?: -1.0) >= 0.0
    if (absorptionDetected) {
      score += 8
      reasons.add("Terindikasi serapan/akumulasi diam-diam (harga terkendali saat volume besar)")
    }

    // 7. Institutional liquidity bonus/penalty
    when {
      avgDailyValue >= 5_000_000_000.0 -> {
        score += 6
        reasons.add("Likuiditas kelas institusi (~${formatRupiahCompact(avgDailyValue)}/hari)")
      }
      avgDailyValue < 250_000_000.0 -> {
        score -= 12
        reasons.add("Nilai transaksi kecil (< Rp 250 jt/hari), kurang likuid untuk institusi")
      }
    }

    val finalScore = score.coerceIn(0, 100)
    val isCandidate = finalScore >= 60 &&
      ((relativeVolume ?: 0.0) >= 1.2 || (vol5vs15Ratio ?: 0.0) >= 1.25 || (upDownRatio ?: 0.0) >= 1.35) &&
      (cmf20 ?: -1.0) >= 0.0 &&
      avgDailyValue >= 300_000_000.0

    val label = when {
      isCandidate && finalScore >= 76 -> "Akumulasi Kuat"
      isCandidate -> "Akumulasi"
      finalScore <= 38 -> "Distribusi"
      else -> "Netral"
    }

    return InstitutionalFlowSnapshot(
      score = finalScore,
      isBandarAccumulation = isCandidate,
      label = label,
      mfi14 = mfi14,
      cmf20 = cmf20,
      obvChange20Pct = obvChangePct,
      upDownVolumeRatio = upDownRatio,
      vol5vs15Ratio = vol5vs15Ratio,
      avgDailyValue = avgDailyValue,
      absorptionDetected = absorptionDetected,
      reasons = reasons.distinct().take(5).ifEmpty {
        listOf("Belum tampak arus akumulasi volume besar yang dominan.")
      }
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
