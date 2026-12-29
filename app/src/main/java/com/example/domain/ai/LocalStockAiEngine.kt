package com.example.domain.ai

import com.example.domain.model.NewsItem
import com.example.domain.model.Recommendation
import com.example.domain.model.StockOverview
import com.example.domain.model.StrategyAnalysis
import com.example.domain.model.StrategySignal
import java.util.Locale
import kotlin.math.abs

data class NewsSentimentSummary(
  val label: String,
  val score: Int, // -100..+100
  val positiveCount: Int,
  val negativeCount: Int,
  val neutralCount: Int,
  val positiveHeadlines: List<String>,
  val negativeHeadlines: List<String>
)

/**
 * 100% free, unlimited, offline-capable on-device quantitative & news-sentiment
 * stock analysis engine tailored for BEI/IDX Sharia stocks (ISSI & JII70).
 *
 * Uses zero cloud LLM calls, zero API keys, and zero daily quotas.
 * All figures come strictly from real fetched OHLCV technicals and multi-source news headlines.
 */
object LocalStockAiEngine {

  private val positiveKeywords = listOf(
    "laba naik", "laba bersih naik", "laba tumbuh", "laba melonjak", "profit", "cuan",
    "dividen", "buyback", "akuisisi", "ekspansi", "kontrak baru", "proyek baru",
    "pendapatan naik", "pendapatan tumbuh", "penjualan naik", "rekor", "surplus",
    "menguat", "melesat", "melonjak", "terbang", "rebound", "bullish", "breakout",
    "akumulasi", "asing masuk", "net buy", "outperform", "upgrade", "target naik",
    "optimis", "positif", "tumbuh", "kinerja cemerlang", "prospek cerah", "laris",
    "surge", "rally", "jumps", "beats", "record high", "growth", "profit rises",
    "dividend", "expansion", "strong earnings"
  )

  private val negativeKeywords = listOf(
    "rugi", "laba turun", "laba merosot", "laba anjlok", "pendapatan turun",
    "penjualan turun", "suspensi", "suspend", "delisting", "gagal bayar", "default",
    "pkpu", "pailit", "gugatan", "korupsi", "denda", "sanksi", "phk", "utang membengkak",
    "anjlok", "ambruk", "merosot", "terjun", "melemah", "koreksi", "tertekan",
    "bearish", "breakdown", "distribusi", "asing keluar", "net sell", "downgrade",
    "underperform", "peringatan", "risiko", "lesu", "turun tajam", "boncos",
    "drops", "falls", "slumps", "loss", "downgrade", "lawsuit", "debt", "weak",
    "misses", "decline", "sell-off", "warning"
  )

  fun evaluateNewsSentiment(news: List<NewsItem>): NewsSentimentSummary {
    if (news.isEmpty()) {
      return NewsSentimentSummary(
        label = "N/A",
        score = 0,
        positiveCount = 0,
        negativeCount = 0,
        neutralCount = 0,
        positiveHeadlines = emptyList(),
        negativeHeadlines = emptyList()
      )
    }
    var pos = 0
    var neg = 0
    var neu = 0
    val posHeads = mutableListOf<String>()
    val negHeads = mutableListOf<String>()

    for (item in news) {
      val lower = item.title.lowercase(Locale.ROOT)
      val pHits = positiveKeywords.count { it in lower }
      val nHits = negativeKeywords.count { it in lower }
      when {
        pHits > nHits -> {
          pos++
          if (posHeads.size < 3) posHeads.add("[${item.publisher}] ${item.title}")
        }
        nHits > pHits -> {
          neg++
          if (negHeads.size < 3) negHeads.add("[${item.publisher}] ${item.title}")
        }
        else -> neu++
      }
    }

    val score = (((pos - neg).toDouble() / news.size.coerceAtLeast(1)) * 100.0).toInt().coerceIn(-100, 100)
    val label = when {
      score >= 25 -> "Positif"
      score <= -25 -> "Negatif"
      else -> "Netral / Campuran"
    }
    return NewsSentimentSummary(label, score, pos, neg, neu, posHeads, negHeads)
  }

  fun analyzeStockFull(
    stock: StockOverview,
    news: List<NewsItem>,
    customQuestion: String = ""
  ): String = buildString {
    val tech = stock.technical
    val flow = tech.institutionalFlow
    val dt = tech.daytrade
    val sw = tech.swing
    val sentiment = evaluateNewsSentiment(news)
    val verdict = computeCompositeVerdict(stock, sentiment)

    appendLine("ANALISA LENGKAP: ${stock.ticker} (${stock.name})")
    appendLine("Indeks: ${if (stock.isJii70) "JII70 & ISSI" else "ISSI"} | Sektor: ${stock.sector}")
    appendLine("Harga: ${fmtRp(stock.price)} (${fmtPct(stock.changePercent)}) | Sumber: ${stock.dataSource ?: "N/A"} (${stock.freshness.label})")
    appendLine()

    if (customQuestion.isNotBlank()) {
      appendLine("JAWABAN PERTANYAAN ANDA:")
      appendLine(answerCustomQuestion(stock, news, sentiment, customQuestion))
      appendLine()
    }

    appendLine("1. KESIMPULAN CEPAT")
    appendLine("• Status Gabungan: ${verdict.label} (Skor ${verdict.score}/100)")
    appendLine("• Rekomendasi Teknikal: ${tech.recommendation.label} (${tech.technicalScore ?: "N/A"}/100)")
    appendLine("• Arus Volume Bandar (Proxy OHLCV): ${flow.label} (${flow.score}/100)")
    appendLine("• Sentimen Berita: ${if (news.isEmpty()) "N/A (belum ada berita)" else "${sentiment.label} (${sentiment.positiveCount} positif, ${sentiment.negativeCount} negatif, ${sentiment.neutralCount} netral)"}")
    appendLine()

    appendLine("2. TREN & MOMENTUM")
    appendLine(describeTrendStructure(stock))
    appendLine(describeMomentum(stock))
    appendLine("• Relative Volume (RVol): ${fmt2(tech.relativeVolume)}x | Volatilitas ATR14: ${fmt1(tech.atr14)} | BB Width: ${fmt1(tech.bbBandwidthPct)}%")
    if (tech.recommendationReasons.isNotEmpty()) {
      appendLine("• Catatan Sinyal: ${tech.recommendationReasons.take(3).joinToString("; ")}")
    }
    appendLine()

    appendLine("3. ARUS VOLUME BANDAR / INSTITUSI (PROXY OHLCV)")
    appendLine("• Skor Flow: ${flow.score}/100 (${flow.label}) | Indikasi Serapan: ${if (flow.absorptionDetected) "Ya" else "Tidak"}")
    appendLine("• CMF(20): ${fmt2(flow.cmf20)} | MFI(14): ${fmt1(flow.mfi14)} | Tren OBV(20H): ${fmtPct(flow.obvChange20Pct)}")
    appendLine("• Rasio Vol Naik/Turun: ${fmt2(flow.upDownVolumeRatio)}x | Likuiditas/Hari: ${fmtRp(flow.avgDailyValue)}")
    flow.reasons.take(3).forEach { appendLine("  - $it") }
    appendLine()

    appendLine("4. EVALUASI BERITA & KATALIS")
    if (news.isEmpty()) {
      appendLine("• Belum ada headline berita tersimpan untuk ${stock.ticker}. Buka detail emiten atau menu Berita Pasar untuk menarik berita terbaru.")
    } else {
      appendLine("• Skor Sentimen Headline: ${if (sentiment.score > 0) "+" else ""}${sentiment.score} (${sentiment.label}) dari ${news.size} berita")
      sentiment.positiveHeadlines.forEach { appendLine("  + $it") }
      sentiment.negativeHeadlines.forEach { appendLine("  - $it") }
      if (sentiment.positiveHeadlines.isEmpty() && sentiment.negativeHeadlines.isEmpty()) {
        appendLine("  • Sebagian besar headline bersifat informasional / netral.")
      }
    }
    appendLine()

    appendLine("5. RENCANA ENTRY, TP & CUT LOSS")
    val best = pickPreferredStrategy(dt, sw)
    appendLine("• Fokus Disarankan: ${best.strategyName} (${best.horizonLabel}) — ${best.signal.label} (Skor ${best.score ?: "N/A"})")
    appendLine("• Entry: ${fmtRp(best.entryPrice)} | TP1: ${fmtRp(best.target1)} | TP2: ${fmtRp(best.target2)} | Stop Loss: ${fmtRp(best.stopLoss)}")
    appendLine("• Risk/Reward (TP1): ${best.riskRewardRatio?.let { "1 : ${fmt2(it)}" } ?: "N/A"}")
    appendLine("• Alternatif ${if (best === dt) "Swing" else "Daytrade"}: Skor ${if (best === dt) sw.score ?: "N/A" else dt.score ?: "N/A"} (${if (best === dt) sw.signal.label else dt.signal.label})")
    appendLine()

    appendLine("6. RISIKO & DISIPLIN EKSEKUSI")
    appendLine(buildRiskBullets(stock, best))
    appendLine("• Catatan: Analisa oleh Engine Kuantitatif Lokal (100% gratis, tanpa kuota & tanpa API cloud). Bersifat edukasi, bukan perintah beli/jual mutlak.")
  }.trimEnd()

  fun analyzeStrategy(
    stock: StockOverview,
    news: List<NewsItem>,
    customQuestion: String = ""
  ): String = buildString {
    val dt = stock.technical.daytrade
    val sw = stock.technical.swing
    val sentiment = evaluateNewsSentiment(news)
    val best = pickPreferredStrategy(dt, sw)

    appendLine("PERBANDINGAN DAYTRADE VS SWING: ${stock.ticker}")
    appendLine("Harga Terakhir: ${fmtRp(stock.price)} (${fmtPct(stock.changePercent)})")
    appendLine()

    if (customQuestion.isNotBlank()) {
      appendLine("JAWABAN PERTANYAAN ANDA:")
      appendLine(answerCustomQuestion(stock, news, sentiment, customQuestion))
      appendLine()
    }

    appendLine("PEMENANG SAAT INI: ${best.strategyName.uppercase(Locale.ROOT)} (${best.signal.label})")
    appendLine("• Alasan pemilihan: ${explainStrategyWinner(dt, sw)}")
    appendLine()

    appendLine("A. STRATEGI DAYTRADE (Intraday)")
    appendLine("• Sinyal: ${dt.signal.label} | Skor: ${dt.score ?: "N/A"}/100 | R:R: ${dt.riskRewardRatio?.let { "1:${fmt2(it)}" } ?: "N/A"}")
    appendLine("• Entry: ${fmtRp(dt.entryPrice)} | TP1: ${fmtRp(dt.target1)} | TP2: ${fmtRp(dt.target2)} | SL: ${fmtRp(dt.stopLoss)}")
    appendLine("• Pivot PP: ${fmtRp(dt.pivotPoint)} | R1: ${fmtRp(dt.resistance1)} | S1: ${fmtRp(dt.support1)} | ATR%: ${fmt1(dt.atrPct)}%")
    if (dt.buyReasons.isNotEmpty()) {
      appendLine("• Alasan Beli:")
      dt.buyReasons.take(4).forEach { appendLine("  + $it") }
    }
    if (dt.sellReasons.isNotEmpty()) {
      appendLine("• Alasan Jual / Hindari:")
      dt.sellReasons.take(3).forEach { appendLine("  - $it") }
    }
    appendLine()

    appendLine("B. STRATEGI SWING (${sw.horizonLabel})")
    appendLine("• Sinyal: ${sw.signal.label} | Skor: ${sw.score ?: "N/A"}/100 | R:R: ${sw.riskRewardRatio?.let { "1:${fmt2(it)}" } ?: "N/A"}")
    appendLine("• Entry: ${fmtRp(sw.entryPrice)} | TP1: ${fmtRp(sw.target1)} | TP2: ${fmtRp(sw.target2)} | SL: ${fmtRp(sw.stopLoss)}")
    appendLine("• ADX(14): ${fmt1(stock.technical.adx14)} (+DI ${fmt1(stock.technical.plusDi14)} / -DI ${fmt1(stock.technical.minusDi14)}) | EMA21: ${fmtRp(stock.technical.ema21)}")
    if (sw.buyReasons.isNotEmpty()) {
      appendLine("• Alasan Beli:")
      sw.buyReasons.take(4).forEach { appendLine("  + $it") }
    }
    if (sw.sellReasons.isNotEmpty()) {
      appendLine("• Alasan Jual / Hindari:")
      sw.sellReasons.take(3).forEach { appendLine("  - $it") }
    }
    appendLine()

    appendLine("C. PENGINGAT MANAJEMEN RISIKO")
    appendLine(buildRiskBullets(stock, best))
    appendLine("• Dihasilkan lokal oleh Engine Kuantitatif (gratis tanpa kuota).")
  }.trimEnd()

  fun analyzeBandarFlow(
    stock: StockOverview,
    news: List<NewsItem>,
    customQuestion: String = ""
  ): String = buildString {
    val flow = stock.technical.institutionalFlow
    val tech = stock.technical
    val sentiment = evaluateNewsSentiment(news)

    appendLine("ANALISA ARUS VOLUME BANDAR / INSTITUSI: ${stock.ticker}")
    appendLine("Harga: ${fmtRp(stock.price)} (${fmtPct(stock.changePercent)}) | Status: ${flow.label} (Skor ${flow.score}/100)")
    appendLine("PENTING: Metrik ini adalah proxy OHLCV murni (bukan data broker summary/foreign flow resmi BEI).")
    appendLine()

    if (customQuestion.isNotBlank()) {
      appendLine("JAWABAN PERTANYAAN ANDA:")
      appendLine(answerCustomQuestion(stock, news, sentiment, customQuestion))
      appendLine()
    }

    appendLine("1. BUKTI METRIK VOLUME & ARUS UANG")
    appendLine("• CMF (20H): ${fmt2(flow.cmf20)} -> ${interpretCmf(flow.cmf20)}")
    appendLine("• MFI (14H): ${fmt1(flow.mfi14)} -> ${interpretMfi(flow.mfi14)}")
    appendLine("• Tren OBV (20H): ${fmtPct(flow.obvChange20Pct)} -> ${interpretObv(flow.obvChange20Pct)}")
    appendLine("• Rasio Volume Naik/Turun (20H): ${fmt2(flow.upDownVolumeRatio)}x -> ${interpretUpDown(flow.upDownVolumeRatio)}")
    appendLine("• Lonjakan Volume 5H vs 15H: ${fmt2(flow.vol5vs15Ratio)}x | RVol Hari Ini: ${fmt2(tech.relativeVolume)}x")
    appendLine("• Rata-rata Nilai Transaksi/Hari: ${fmtRp(flow.avgDailyValue)} -> ${interpretLiquidity(flow.avgDailyValue)}")
    appendLine("• Deteksi Serapan Diam-Diam: ${if (flow.absorptionDetected) "YA (volume besar dengan harga terkendali & close kuat)" else "Belum terdeteksi"}")
    appendLine()

    appendLine("2. TEMUAN UTAMA")
    flow.reasons.forEach { appendLine("• $it") }
    appendLine()

    appendLine("3. CARA MENYIKAPI")
    val actionHint = when {
      flow.isBandarAccumulation && flow.score >= 76 ->
        "Terdapat tanda akumulasi volume kuat. Strategi ideal: cicil dekat area support/VWAP (${fmtRp(tech.vwap20)}) dan pasang batas pengaman di bawah SL (${fmtRp(tech.swing.stopLoss ?: tech.daytrade.stopLoss)}). Hindari mengejar harga jika sudah melesat terlalu jauh."
      flow.isBandarAccumulation ->
        "Mulai terlihat tanda akumulasi moderat. Tunggu konfirmasi volume lanjut atau pullback sehat dengan penutupan kuat di atas MA20 (${fmtRp(tech.ma20)})."
      flow.label == "Distribusi" ->
        "Waspada tekanan jual bervolume besar. Lebih bijak menunggu hingga arus modal (CMF) kembali positif dan struktur candle stabil sebelum masuk."
      else ->
        "Belum ada dominasi kuat dari akumulasi maupun distribusi. Pantau perubahan RVol (> 1.5x) pada candle hijau sebagai konfirmasi awal."
    }
    appendLine("• $actionHint")
    appendLine("• Dihasilkan lokal oleh Engine Kuantitatif (gratis tanpa kuota).")
  }.trimEnd()

  fun analyzeMarket(
    allStocks: List<StockOverview>,
    marketNews: List<NewsItem>,
    customQuestion: String = ""
  ): String = buildString {
    val issi = allStocks.filter { it.isIssi }
    val withPrice = issi.filter { it.price != null }
    val advancers = withPrice.count { (it.changePercent ?: 0.0) > 0.0 }
    val decliners = withPrice.count { (it.changePercent ?: 0.0) < 0.0 }
    val unchanged = withPrice.size - advancers - decliners
    val avgScore = issi.mapNotNull { it.technical.technicalScore }.takeIf { it.isNotEmpty() }?.average()
    val sentiment = evaluateNewsSentiment(marketNews)

    val gainers = withPrice.sortedByDescending { it.changePercent ?: Double.NEGATIVE_INFINITY }.take(5)
    val losers = withPrice.sortedBy { it.changePercent ?: Double.POSITIVE_INFINITY }.take(3)
    val bandarTop = issi.filter { it.technical.institutionalFlow.isBandarAccumulation }
      .sortedByDescending { it.technical.institutionalFlow.score }
      .take(6)
    val daytradeTop = issi.filter { it.technical.daytrade.signal == StrategySignal.BUY }
      .sortedByDescending { it.technical.daytrade.score ?: -1 }
      .take(4)
    val swingTop = issi.filter { it.technical.swing.signal == StrategySignal.BUY }
      .sortedByDescending { it.technical.swing.score ?: -1 }
      .take(4)

    appendLine("RINGKASAN PASAR SAHAM SYARIAH ISSI")
    appendLine("Emiten ISSI: ${issi.size} | Harga Termuat: ${withPrice.size} | Skor Rata-Rata: ${avgScore?.let { fmt1(it) } ?: "N/A"}")
    if (withPrice.isNotEmpty()) {
      val mood = when {
        advancers > decliners * 1.25 -> "Risk-On / Bullish"
        decliners > advancers * 1.25 -> "Risk-Off / Defensif"
        else -> "Selektif / Sideways"
      }
      appendLine("Breadth: $advancers naik • $decliners turun • $unchanged stagnan -> Suasana: $mood")
    }
    appendLine()

    if (customQuestion.isNotBlank()) {
      appendLine("JAWABAN PERTANYAAN ANDA:")
      appendLine(answerMarketQuestion(issi, bandarTop, daytradeTop, swingTop, sentiment, customQuestion))
      appendLine()
    }

    appendLine("1. TOP GAINERS & LOSERS ISSI")
    if (gainers.isEmpty()) {
      appendLine("• Belum ada data harga ISSI. Lakukan Sync Semua ISSI di Beranda.")
    } else {
      gainers.forEach { appendLine("  + ${it.ticker}: ${fmtRp(it.price)} (${fmtPct(it.changePercent)}) • Skor ${it.technical.technicalScore ?: "N/A"}") }
      losers.forEach { appendLine("  - ${it.ticker}: ${fmtRp(it.price)} (${fmtPct(it.changePercent)}) • Skor ${it.technical.technicalScore ?: "N/A"}") }
    }
    appendLine()

    appendLine("2. KANDIDAT AKUMULASI VOLUME BANDAR / INSTITUSI (OHLCV)")
    if (bandarTop.isEmpty()) {
      appendLine("• Belum ada kandidat terkonfirmasi atau data historis masih dalam proses sinkronisasi.")
    } else {
      bandarTop.forEach {
        val fl = it.technical.institutionalFlow
        appendLine("• ${it.ticker} (${fmtRp(it.price)}): Skor Bandar ${fl.score} • CMF ${fmt2(fl.cmf20)} • MFI ${fmt1(fl.mfi14)} • RVol ${fmt2(it.technical.relativeVolume)}x")
      }
    }
    appendLine()

    appendLine("3. PELUANG DAYTRADE & SWING TERATAS")
    appendLine("• Daytrade Layak Beli: ${if (daytradeTop.isEmpty()) "Belum ada" else daytradeTop.joinToString(", ") { "${it.ticker} (${it.technical.daytrade.score})" }}")
    appendLine("• Swing Layak Beli: ${if (swingTop.isEmpty()) "Belum ada" else swingTop.joinToString(", ") { "${it.ticker} (${it.technical.swing.score})" }}")
    appendLine()

    appendLine("4. SENTIMEN BERITA MULTI-SUMBER")
    if (marketNews.isEmpty()) {
      appendLine("• Berita pasar belum tersedia (mungkin sedang offline).")
    } else {
      appendLine("• Sentimen: ${sentiment.label} (${sentiment.positiveCount} positif, ${sentiment.negativeCount} negatif, ${sentiment.neutralCount} netral dari ${marketNews.size} headline)")
      sentiment.positiveHeadlines.take(2).forEach { appendLine("  + $it") }
      sentiment.negativeHeadlines.take(2).forEach { appendLine("  - $it") }
    }
    appendLine()

    appendLine("5. 3 HAL YANG PERLU DIWASPADAI")
    appendLine("• Periksa likuiditas harian (>= Rp 300 jt–1 M/hari) sebelum entry agar mudah keluar.")
    appendLine("• Jangan memaksakan ukuran posisi penuh saat breadth pasar sedang merah/defensif.")
    appendLine("• Patuhi stop loss ketat dan hindari mengejar saham yang sudah naik ekstrem (> 10% harian).")
    appendLine("• Dihasilkan lokal oleh Engine Kuantitatif (100% gratis, tanpa kuota & tanpa API cloud).")
  }.trimEnd()

  private data class Verdict(val label: String, val score: Int)

  private fun computeCompositeVerdict(stock: StockOverview, sentiment: NewsSentimentSummary): Verdict {
    val techScore = stock.technical.technicalScore ?: 50
    val flowScore = stock.technical.institutionalFlow.score
    val hasNews = sentiment.label != "N/A"
    val composite = if (hasNews) {
      val newsNorm = ((sentiment.score + 100) / 2.0).coerceIn(0.0, 100.0)
      (techScore * 0.52 + flowScore * 0.33 + newsNorm * 0.15).toInt()
    } else {
      (techScore * 0.60 + flowScore * 0.40).toInt()
    }.coerceIn(0, 100)

    val label = when {
      composite >= 74 && stock.technical.recommendation != Recommendation.SELL -> "Sangat Menarik (Konfirmasi Kuat)"
      composite >= 60 && stock.technical.recommendation != Recommendation.SELL -> "Menarik (Bias Bullish)"
      composite >= 45 -> "Netral / Tunggu Konfirmasi"
      else -> "Waspada / Cenderung Lemah"
    }
    return Verdict(label, composite)
  }

  private fun pickPreferredStrategy(dt: StrategyAnalysis, sw: StrategyAnalysis): StrategyAnalysis {
    val dtScore = dt.score ?: -1
    val swScore = sw.score ?: -1
    return when {
      sw.signal == StrategySignal.BUY && dt.signal != StrategySignal.BUY -> sw
      dt.signal == StrategySignal.BUY && sw.signal != StrategySignal.BUY -> dt
      swScore >= dtScore -> sw
      else -> dt
    }
  }

  private fun explainStrategyWinner(dt: StrategyAnalysis, sw: StrategyAnalysis): String {
    val dtScore = dt.score ?: 0
    val swScore = sw.score ?: 0
    return when {
      sw.signal == StrategySignal.BUY && dt.signal != StrategySignal.BUY ->
        "Struktur tren menengah Swing lebih solid (skor $swScore vs Daytrade $dtScore) sehingga risiko whipsaw intraday lebih rendah."
      dt.signal == StrategySignal.BUY && sw.signal != StrategySignal.BUY ->
        "Momentum jangka pendek & volatilitas lebih cocok untuk eksekusi cepat Daytrade (skor $dtScore vs Swing $swScore)."
      abs(swScore - dtScore) <= 6 ->
        "Kedua strategi relatif berimbang (Swing $swScore vs Daytrade $dtScore). Pilih Swing jika tidak bisa memantau layar penuh."
      swScore > dtScore ->
        "Skor Swing ($swScore) mengungguli Daytrade ($dtScore) dari sisi kekuatan tren & Risk/Reward."
      else ->
        "Skor Daytrade ($dtScore) lebih unggul daripada Swing ($swScore) karena dorongan volume & pivot jangka pendek."
    }
  }

  private fun describeTrendStructure(stock: StockOverview): String {
    val p = stock.price
    val t = stock.technical
    if (p == null || t.ma20 == null) return "• Struktur Tren: Data historis belum cukup (minimal 20 candle)."
    val relations = mutableListOf<String>()
    if (t.ma20 != null) relations.add(if (p >= t.ma20) "di atas MA20 (${fmtRp(t.ma20)})" else "di bawah MA20 (${fmtRp(t.ma20)})")
    if (t.ma50 != null) relations.add(if (p >= t.ma50) "di atas MA50 (${fmtRp(t.ma50)})" else "di bawah MA50 (${fmtRp(t.ma50)})")
    if (t.ma200 != null) relations.add(if (p >= t.ma200) "di atas MA200 (${fmtRp(t.ma200)})" else "di bawah MA200 (${fmtRp(t.ma200)})")
    val adxNote = t.adx14?.let {
      when {
        it >= 25.0 -> "tren kuat (ADX ${fmt1(it)})"
        it >= 18.0 -> "tren mulai terbentuk (ADX ${fmt1(it)})"
        else -> "sideways (ADX ${fmt1(it)})"
      }
    } ?: "ADX N/A"
    return "• Struktur Tren: Harga ${relations.joinToString(", ")} — $adxNote."
  }

  private fun describeMomentum(stock: StockOverview): String {
    val t = stock.technical
    val rsiNote = t.rsi14?.let {
      when {
        it >= 72.0 -> "${fmt1(it)} (jenuh beli / rawan koreksi sehat)"
        it >= 52.0 -> "${fmt1(it)} (momentum bullish sehat)"
        it >= 35.0 -> "${fmt1(it)} (netral / konsolidasi)"
        else -> "${fmt1(it)} (jenuh jual / potensi pantulan)"
      }
    } ?: "N/A"
    val macdNote = when {
      t.macdLine == null || t.macdSignal == null -> "N/A"
      t.macdLine > t.macdSignal && (t.macdHistogram ?: 0.0) > 0 -> "bullish (di atas Signal)"
      t.macdLine < t.macdSignal -> "bearish (di bawah Signal)"
      else -> "mendatar dekat Signal"
    }
    return "• Momentum: RSI14 $rsiNote | MACD $macdNote."
  }

  private fun buildRiskBullets(stock: StockOverview, plan: StrategyAnalysis): String {
    val sl = plan.stopLoss
    val p = stock.price
    val riskPct = if (p != null && sl != null && p > 0.0) ((p - sl) / p) * 100.0 else null
    val riskLine = if (riskPct != null && riskPct > 0.0) {
      "• Jarak Cut Loss dari harga kini sekitar ${fmt1(riskPct)}% (${fmtRp(sl)}). Batasi risiko modal maksimal 1–2% per transaksi."
    } else {
      "• Tetapkan batas Cut Loss sebelum entry dan batasi risiko modal maksimal 1–2% per transaksi."
    }
    val invalidLine = "• Batal jika penutupan harian menembus di bawah ${fmtRp(sl ?: stock.technical.ma20)} disertai volume jual besar."
    return "$riskLine\n$invalidLine"
  }

  private fun answerCustomQuestion(
    stock: StockOverview,
    news: List<NewsItem>,
    sentiment: NewsSentimentSummary,
    question: String
  ): String {
    val q = question.lowercase(Locale.ROOT)
    val t = stock.technical
    val f = t.institutionalFlow
    val best = pickPreferredStrategy(t.daytrade, t.swing)

    return when {
      listOf("bandar", "institusi", "asing", "akumulasi", "distribusi", "volume").any { it in q } ->
        "• Berdasarkan proxy OHLCV, ${stock.ticker} berstatus '${f.label}' (Skor ${f.score}/100) dengan CMF20 ${fmt2(f.cmf20)}, MFI14 ${fmt1(f.mfi14)}, rasio volume naik/turun ${fmt2(f.upDownVolumeRatio)}x, dan RVol ${fmt2(t.relativeVolume)}x."
      listOf("cut loss", "stop loss", "sl", "batas rugi", "tp", "target").any { it in q } ->
        "• Untuk strategi ${best.strategyName}: Entry ideal ${fmtRp(best.entryPrice)}, TP1 ${fmtRp(best.target1)}, TP2 ${fmtRp(best.target2)}, dan Stop Loss ${fmtRp(best.stopLoss)} (R:R ${best.riskRewardRatio?.let { "1:${fmt2(it)}" } ?: "N/A"})."
      listOf("daytrade", "intraday", "scalp", "swing", "hold").any { it in q } ->
        "• Perbandingan cepat: Daytrade skor ${t.daytrade.score ?: "N/A"} (${t.daytrade.signal.label}) vs Swing skor ${t.swing.score ?: "N/A"} (${t.swing.signal.label}). ${explainStrategyWinner(t.daytrade, t.swing)}"
      listOf("berita", "sentimen", "news", "katalis", "isu").any { it in q } ->
        if (news.isEmpty()) "• Belum ada berita tersimpan untuk ${stock.ticker}. Muat berita di halaman detail atau menu Berita Pasar."
        else "• Dari ${news.size} berita terbaru, sentimennya '${sentiment.label}' (${sentiment.positiveCount} positif, ${sentiment.negativeCount} negatif, ${sentiment.neutralCount} netral)."
      listOf("aman", "beli", "entry", "masuk", "worth").any { it in q } -> {
        val verdict = computeCompositeVerdict(stock, sentiment)
        val safeAdvice = when {
          verdict.score >= 65 && t.recommendation != Recommendation.SELL ->
            "Relatif kondusif untuk cicil bertahap (Skor Gabungan ${verdict.score}/100) dengan disiplin SL di ${fmtRp(best.stopLoss)}."
          verdict.score >= 48 ->
            "Perlu kehati-hatian (Skor Gabungan ${verdict.score}/100). Tunggu konfirmasi volume atau pantulan dari area support ${fmtRp(t.daytrade.support1 ?: t.ma20)}."
          else ->
            "Kurang ideal untuk entry agresif saat ini (Skor Gabungan ${verdict.score}/100). Lebih aman wait-and-see hingga tekanan jual mereda."
        }
        "• $safeAdvice"
      }
      listOf("oversold", "overbought", "jenuh", "rsi", "mahal", "murah").any { it in q } ->
        "• RSI(14) ${stock.ticker} saat ini ${fmt1(t.rsi14)} — ${when { (t.rsi14 ?: 50.0) >= 70.0 -> "area overbought (rawan pullback)."; (t.rsi14 ?: 50.0) <= 35.0 -> "area oversold (pantau sinyal rebound)."; else -> "area netral/sehat." }}"
      else -> {
        val verdict = computeCompositeVerdict(stock, sentiment)
        "• Ringkasan untuk '${question.trim()}': ${stock.ticker} saat ini berstatus ${verdict.label} (Skor Gabungan ${verdict.score}/100), teknikal ${t.recommendation.label}, flow bandar ${f.label}, dan fokus strategi ${best.strategyName} (Entry ${fmtRp(best.entryPrice)}, TP1 ${fmtRp(best.target1)}, SL ${fmtRp(best.stopLoss)})."
      }
    }
  }

  private fun answerMarketQuestion(
    issi: List<StockOverview>,
    bandarTop: List<StockOverview>,
    daytradeTop: List<StockOverview>,
    swingTop: List<StockOverview>,
    sentiment: NewsSentimentSummary,
    question: String
  ): String {
    val q = question.lowercase(Locale.ROOT)
    return when {
      listOf("bandar", "institusi", "akumulasi", "volume").any { it in q } ->
        if (bandarTop.isEmpty()) "• Belum ada emiten ISSI yang lolos filter akumulasi volume besar saat ini."
        else "• Kandidat akumulasi volume terbesar ISSI: ${bandarTop.joinToString(", ") { "${it.ticker} (skor ${it.technical.institutionalFlow.score})" }}."
      listOf("daytrade", "swing", "rekomendasi", "terbaik", "top").any { it in q } ->
        "• Daytrade teratas: ${daytradeTop.joinToString(", ") { it.ticker }.ifBlank { "belum ada" }} | Swing teratas: ${swingTop.joinToString(", ") { it.ticker }.ifBlank { "belum ada" }}."
      listOf("berita", "sentimen").any { it in q } ->
        "• Sentimen berita pasar ISSI saat ini: ${sentiment.label} (${sentiment.positiveCount} positif, ${sentiment.negativeCount} negatif, ${sentiment.neutralCount} netral)."
      else -> {
        val priced = issi.count { it.price != null }
        "• Dari ${issi.size} saham ISSI ($priced berharga live), terdapat ${bandarTop.size} kandidat akumulasi volume bandar teratas, ${daytradeTop.size} sinyal beli Daytrade, dan ${swingTop.size} sinyal beli Swing."
      }
    }
  }

  private fun interpretCmf(v: Double?): String = when {
    v == null -> "N/A"
    v >= 0.14 -> "aliran modal masuk kuat"
    v >= 0.05 -> "aliran uang positif"
    v <= -0.10 -> "aliran modal keluar (tekanan jual)"
    else -> "relatif netral"
  }

  private fun interpretMfi(v: Double?): String = when {
    v == null -> "N/A"
    v > 82.0 -> "jenuh beli tinggi"
    v in 48.0..76.0 -> "sehat / ideal untuk lanjutan"
    v < 30.0 -> "jenuh jual"
    else -> "moderat"
  }

  private fun interpretObv(v: Double?): String = when {
    v == null -> "N/A"
    v >= 15.0 -> "menanjak kuat"
    v >= 5.0 -> "cenderung akumulatif"
    v <= -15.0 -> "menurun tajam"
    else -> "datar"
  }

  private fun interpretUpDown(v: Double?): String = when {
    v == null -> "N/A"
    v >= 1.5 -> "volume hari naik sangat dominan"
    v >= 1.2 -> "volume naik lebih unggul"
    v <= 0.75 -> "volume hari turun mendominasi"
    else -> "seimbang"
  }

  private fun interpretLiquidity(v: Double?): String = when {
    v == null -> "N/A"
    v >= 5_000_000_000.0 -> "sangat likuid (skala institusi)"
    v >= 1_000_000_000.0 -> "likuid"
    v >= 300_000_000.0 -> "cukup likuid"
    else -> "likuiditas tipis (waspada spread)"
  }

  private fun fmtRp(v: Double?): String =
    v?.let { "Rp ${String.format(Locale.forLanguageTag("id-ID"), "%,.0f", it)}" } ?: "N/A"
  private fun fmt1(v: Double?): String = v?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A"
  private fun fmt2(v: Double?): String = v?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A"
  private fun fmtPct(v: Double?): String = v?.let { String.format(Locale.US, "%+.2f%%", it) } ?: "N/A"
}
