package com.example.domain.tips

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

enum class TipCategory(val label: String) {
  ALL("Semua"),
  DAYTRADE("Harian"),
  SWING("Swing"),
  RISK("Manajemen Risiko")
}

data class TipTradeExample(
  val title: String,
  val setupLabel: String,
  val entryPrice: Double,
  val stopLoss: Double,
  val target1: Double,
  val target2: Double,
  val riskPct: Double = 1.0,
  val defaultCapital: Double = 10_000_000.0,
  val outcomeWinNote: String,
  val outcomeLossNote: String
)

data class TradingTip(
  val id: String,
  val traderName: String,
  val traderBadge: String,
  val category: TipCategory,
  val title: String,
  val quote: String,
  val rules: List<String>,
  val boncosMistake: String,
  val antiBoncosAction: String,
  val example: TipTradeExample
)

data class AntiBoncosSimulationResult(
  val isValid: Boolean,
  val errorMessage: String? = null,
  val maxRiskBudgetRp: Double = 0.0,
  val riskPerShareRp: Double = 0.0,
  val stopLossPct: Double = 0.0,
  val targetGainPct: Double = 0.0,
  val recommendedLots: Long = 0L,
  val positionValueRp: Double = 0.0,
  val buyFeeRp: Double = 0.0,
  val totalCostRp: Double = 0.0,
  val remainingCashRp: Double = 0.0,
  val netLossIfSlRp: Double = 0.0,
  val netProfitIfTpRp: Double = 0.0,
  val actualRiskPctOfCapital: Double = 0.0,
  val riskRewardRatio: Double = 0.0,
  val allInLots: Long = 0L,
  val allInLossRp: Double = 0.0,
  val allInDrawdownPct: Double = 0.0,
  val lossesToLose20PctSafe: Int = 0,
  val lossesToLose20PctAllIn: Int = 0
)

data class TenTradeSimulationResult(
  val winCount: Int,
  val lossCount: Int,
  val endingCapitalRp: Double,
  val netProfitRp: Double,
  val netReturnPct: Double,
  val expectancyPerTradeR: Double,
  val equityCurve: List<Double>
)

object AntiBoncosSimulator {
  const val SHARES_PER_LOT = 100L

  fun simulate(
    capitalRp: Double,
    riskPct: Double,
    entryPrice: Double,
    stopLossPrice: Double,
    targetPrice: Double,
    buyFeePct: Double = 0.15,
    sellFeePct: Double = 0.25
  ): AntiBoncosSimulationResult {
    if (capitalRp <= 0.0) {
      return AntiBoncosSimulationResult(false, "Modal harus lebih dari Rp 0.")
    }
    if (riskPct <= 0.0 || riskPct > 20.0) {
      return AntiBoncosSimulationResult(false, "Risiko per transaksi idealnya 0,5% – 20%.")
    }
    if (entryPrice <= 0.0 || stopLossPrice <= 0.0 || targetPrice <= 0.0) {
      return AntiBoncosSimulationResult(false, "Harga Entry, SL, dan TP harus positif.")
    }
    if (stopLossPrice >= entryPrice) {
      return AntiBoncosSimulationResult(false, "Stop Loss harus di bawah harga Entry (posisi long).")
    }
    if (targetPrice <= entryPrice) {
      return AntiBoncosSimulationResult(false, "Target Profit harus di atas harga Entry.")
    }

    val buyFeeRate = buyFeePct.coerceAtLeast(0.0) / 100.0
    val sellFeeRate = sellFeePct.coerceAtLeast(0.0) / 100.0

    val riskBudget = capitalRp * (riskPct / 100.0)
    val riskPerShareGross = entryPrice - stopLossPrice
    val feePerShareAtSl = (entryPrice * buyFeeRate) + (stopLossPrice * sellFeeRate)
    val riskPerShareNet = (riskPerShareGross + feePerShareAtSl).coerceAtLeast(0.01)

    val lotsByRisk = floor(riskBudget / (riskPerShareNet * SHARES_PER_LOT)).toLong().coerceAtLeast(0L)
    val costPerLot = entryPrice * SHARES_PER_LOT * (1.0 + buyFeeRate)
    val maxAffordableLots = floor(capitalRp / costPerLot).toLong().coerceAtLeast(0L)
    val recommendedLots = minOf(lotsByRisk, maxAffordableLots)

    val posValue = recommendedLots * SHARES_PER_LOT * entryPrice
    val buyFee = posValue * buyFeeRate
    val totalCost = posValue + buyFee
    val remainingCash = (capitalRp - totalCost).coerceAtLeast(0.0)

    val slGrossProceeds = recommendedLots * SHARES_PER_LOT * stopLossPrice
    val slSellFee = slGrossProceeds * sellFeeRate
    val netLossIfSl = (totalCost - (slGrossProceeds - slSellFee)).coerceAtLeast(0.0)

    val tpGrossProceeds = recommendedLots * SHARES_PER_LOT * targetPrice
    val tpSellFee = tpGrossProceeds * sellFeeRate
    val netProfitIfTp = (tpGrossProceeds - tpSellFee) - totalCost

    val actualRiskPct = (netLossIfSl / capitalRp) * 100.0
    val rrRatio = if (riskPerShareNet > 0.0) {
      val rewardPerShareNet = (targetPrice - entryPrice) - ((entryPrice * buyFeeRate) + (targetPrice * sellFeeRate))
      max(0.0, rewardPerShareNet / riskPerShareNet)
    } else 0.0

    // Compare against reckless "All-In" with same SL
    val allInPosValue = maxAffordableLots * SHARES_PER_LOT * entryPrice
    val allInTotalCost = allInPosValue * (1.0 + buyFeeRate)
    val allInSlProceeds = maxAffordableLots * SHARES_PER_LOT * stopLossPrice * (1.0 - sellFeeRate)
    val allInLoss = (allInTotalCost - allInSlProceeds).coerceAtLeast(0.0)
    val allInDrawdownPct = (allInLoss / capitalRp) * 100.0

    val safeLossRate = (actualRiskPct / 100.0).coerceIn(0.0001, 0.99)
    val allInLossRate = (allInDrawdownPct / 100.0).coerceIn(0.0001, 0.99)
    val lossesSafe = kotlin.math.ceil(kotlin.math.ln(0.8) / kotlin.math.ln(1.0 - safeLossRate)).toInt().coerceAtLeast(1)
    val lossesAllIn = kotlin.math.ceil(kotlin.math.ln(0.8) / kotlin.math.ln(1.0 - allInLossRate)).toInt().coerceAtLeast(1)

    return AntiBoncosSimulationResult(
      isValid = true,
      maxRiskBudgetRp = riskBudget,
      riskPerShareRp = riskPerShareGross,
      stopLossPct = ((entryPrice - stopLossPrice) / entryPrice) * 100.0,
      targetGainPct = ((targetPrice - entryPrice) / entryPrice) * 100.0,
      recommendedLots = recommendedLots,
      positionValueRp = posValue,
      buyFeeRp = buyFee,
      totalCostRp = totalCost,
      remainingCashRp = remainingCash,
      netLossIfSlRp = netLossIfSl,
      netProfitIfTpRp = netProfitIfTp,
      actualRiskPctOfCapital = actualRiskPct,
      riskRewardRatio = rrRatio,
      allInLots = maxAffordableLots,
      allInLossRp = allInLoss,
      allInDrawdownPct = allInDrawdownPct,
      lossesToLose20PctSafe = lossesSafe,
      lossesToLose20PctAllIn = lossesAllIn
    )
  }

  /**
   * Simulates a sequence of 10 trades (evenly interleaved wins & losses) to show
   * why Risk/Reward + disciplined Stop Loss beats raw win rate.
   */
  fun simulateTenTrades(
    startingCapitalRp: Double,
    riskPctPerTrade: Double,
    winRatePct: Double,
    rewardToRisk: Double
  ): TenTradeSimulationResult {
    val wins = (winRatePct.coerceIn(0.0, 100.0) / 10.0).roundToInt().coerceIn(0, 10)
    val losses = 10 - wins
    val rFraction = riskPctPerTrade.coerceIn(0.1, 20.0) / 100.0
    val rr = rewardToRisk.coerceAtLeast(0.1)

    // Interleave outcomes realistically instead of all wins first or all losses first
    val outcomes = MutableList(10) { false }
    if (wins > 0) {
      val step = 10.0 / wins
      for (i in 0 until wins) {
        val idx = floor(i * step).toInt().coerceIn(0, 9)
        outcomes[idx] = true
      }
      // Ensure exact count in case rounding collides
      var currentWins = outcomes.count { it }
      for (i in outcomes.indices) {
        if (currentWins >= wins) break
        if (!outcomes[i]) {
          outcomes[i] = true
          currentWins++
        }
      }
    }

    var equity = startingCapitalRp.coerceAtLeast(1.0)
    val curve = mutableListOf(equity)
    outcomes.forEach { isWin ->
      equity *= if (isWin) (1.0 + rFraction * rr) else (1.0 - rFraction)
      curve.add(equity)
    }

    val expectancyR = (wins / 10.0) * rr - (losses / 10.0) * 1.0
    val netProfit = equity - startingCapitalRp
    val netReturnPct = (netProfit / startingCapitalRp.coerceAtLeast(1.0)) * 100.0

    return TenTradeSimulationResult(
      winCount = wins,
      lossCount = losses,
      endingCapitalRp = equity,
      netProfitRp = netProfit,
      netReturnPct = netReturnPct,
      expectancyPerTradeR = expectancyR,
      equityCurve = curve
    )
  }

  /**
   * Drawdown recovery percentage needed: losing 50% requires +100% gain to break even.
   */
  fun recoveryGainNeededPct(drawdownPct: Double): Double {
    val dd = drawdownPct.coerceIn(0.0, 99.0) / 100.0
    return ((1.0 / (1.0 - dd)) - 1.0) * 100.0
  }

  fun compoundMultiplier(winRatePct: Double, riskPct: Double, rewardToRisk: Double, trades: Int): Double {
    val p = winRatePct / 100.0
    val expectedPerTrade = p * (riskPct / 100.0) * rewardToRisk - (1.0 - p) * (riskPct / 100.0)
    return (1.0 + expectedPerTrade).pow(trades.coerceAtLeast(1))
  }
}

object TradingTipsRepository {
  val allTips: List<TradingTip> = listOf(
    TradingTip(
      id = "minervini_tight_risk",
      traderName = "Mark Minervini",
      traderBadge = "Juara U.S. Investing Championship",
      category = TipCategory.SWING,
      title = "Aturan Cut Loss Ketat & Entry Volatilitas Menyempit (VCP)",
      quote = "Lindungi modal dulu, profit akan mengikuti. Jangan pernah biarkan kerugian kecil membesar.",
      rules = listOf(
        "Pilih saham uptrend dengan harga di atas MA50 & MA200 (Stage 2).",
        "Tunggu harga berkonsolidasi menyempit (volume mengecil) sebelum breakout.",
        "Pasang Stop Loss ketat 4%–7% dari entry atau tepat di bawah support terakhir.",
        "Batasi risiko maksimal 1% dari total modal per transaksi."
      ),
      boncosMistake = "Membeli saat harga sudah terbang jauh dari base dan menahan rugi -20% sampai -40% berharap 'pasti balik lagi'.",
      antiBoncosAction = "Beli dekat titik pivot dengan SL terukur. Jika harga balik turun menembus pivot, langsung cut loss tanpa negosiasi.",
      example = TipTradeExample(
        title = "Contoh Swing Breakout VCP (Ilustrasi IDX)",
        setupLabel = "Base menyempit 3 minggu • Vol breakout 2x",
        entryPrice = 2000.0,
        stopLoss = 1900.0,
        target1 = 2200.0,
        target2 = 2400.0,
        riskPct = 1.0,
        defaultCapital = 10_000_000.0,
        outcomeWinNote = "Kena TP2 (+20%) menghasilkan +4R; cukup 1x menang untuk menutup 4x cut loss.",
        outcomeLossNote = "Kena SL (-5%) hanya memangkas ~1% modal total, mental tetap tenang."
      )
    ),
    TradingTip(
      id = "ptj_asymmetry",
      traderName = "Paul Tudor Jones",
      traderBadge = "Legenda Macro & Risk Control",
      category = TipCategory.SWING,
      title = "Risk/Reward Minimal 1:3 & Haramkan Average Down",
      quote = "Losers average losers. Saya selalu mencari peluang bertaruh 1 untuk mendapatkan 5.",
      rules = listOf(
        "Hitung jarak TP dan SL sebelum klik beli; minimal perbandingan 1 : 2 (ideal 1 : 3).",
        "Jika potensi kenaikan lebih kecil dari risiko turun, lewatkan saham tersebut.",
        "Dilarang menambah muatan (average down) pada posisi swing yang sedang rugi.",
        "Tambahlah posisi (pyramiding) hanya ketika transaksi sudah terbukti profit."
      ),
      boncosMistake = "Terus menambah lot di saham downtrend supaya 'harga rata-rata turun', sampai seluruh modal nyangkut.",
      antiBoncosAction = "Tetapkan level invalidasi sejak awal. Sekali tren patah, keluar dan pindahkan modal ke saham yang kuat.",
      example = TipTradeExample(
        title = "Contoh Asimetri 1:3 di Area Support (Ilustrasi IDX)",
        setupLabel = "Pantulan support kuat + divergensi RSI",
        entryPrice = 1000.0,
        stopLoss = 950.0,
        target1 = 1100.0,
        target2 = 1160.0,
        riskPct = 1.0,
        defaultCapital = 10_000_000.0,
        outcomeWinNote = "Meski win rate hanya 40%, R:R 1:3 tetap menghasilkan profit bersih konsisten.",
        outcomeLossNote = "Rugi dibatasi tipis Rp 50/lembar; hindari jebakan nyangkut berkepanjangan."
      )
    ),
    TradingTip(
      id = "darvas_box",
      traderName = "Nicolas Darvas",
      traderBadge = "Penemu Darvas Box",
      category = TipCategory.SWING,
      title = "Breakout Kotak Harga dengan Konfirmasi Volume Besar",
      quote = "Saya hanya membeli saham yang menembus kotak tertinggi barunya disertai ledakan volume.",
      rules = listOf(
        "Tandai batas atas (resistance) dan batas bawah (support) saat saham sideways.",
        "Entry hanya ketika harga ditutup menembus atap kotak disertai volume > 1,5x rata-rata.",
        "Letakkan Stop Loss sedikit di bawah atap kotak yang baru ditembus (former resistance).",
        "Naikkan trailing stop ke lantai kotak baru setiap kali saham membuat konsolidasi baru."
      ),
      boncosMistake = "Tebak-tebakan beli di tengah sideways tanpa volume lalu kena false breakout.",
      antiBoncosAction = "Biarkan pasar membuktikan arahnya terlebih dahulu lewat penembusan resistance + volume tinggi.",
      example = TipTradeExample(
        title = "Contoh Breakout Darvas Box (Ilustrasi IDX)",
        setupLabel = "Sideways Rp 1.400–1.500 selama 1 bulan",
        entryPrice = 1520.0,
        stopLoss = 1460.0,
        target1 = 1660.0,
        target2 = 1780.0,
        riskPct = 1.0,
        defaultCapital = 10_000_000.0,
        outcomeWinNote = "Trailing stop mengunci profit saat saham terus melaju ke kotak berikutnya.",
        outcomeLossNote = "False breakout langsung terpotong kecil saat kembali masuk di bawah Rp 1.460."
      )
    ),
    TradingTip(
      id = "oneil_canslim",
      traderName = "William O'Neil",
      traderBadge = "Pendiri CAN SLIM & IBD",
      category = TipCategory.SWING,
      title = "Disiplin Aturan Cut Loss Maksimal 7%–8% & Ikuti IHSG",
      quote = "Seluruh rahasia sukses di pasar saham bukan benar terus, melainkan rugi sekecil mungkin saat salah.",
      rules = listOf(
        "Cek arah pasar umum (IHSG): kurangi agresivitas saat IHSG distribusi/downtrend.",
        "Fokus pada saham berlikuiditas sehat yang mengungguli IHSG (Relative Strength positif).",
        "Jangan pernah menunda cut loss melewati -7% hingga -8% dari harga beli.",
        "Ambil profit bertahap di +15% sampai +25% kecuali saham menunjukkan lonjakan kuat awal."
      ),
      boncosMistake = "Membeli saham sepi/gorengan melawan arus IHSG yang sedang jatuh bebas.",
      antiBoncosAction = "Pilih saham likuid dengan skor teknikal tinggi saat pasar mendukung dan pegang batas SL otomatis.",
      example = TipTradeExample(
        title = "Contoh Leader Saat IHSG Rebound (Ilustrasi IDX)",
        setupLabel = "Alpha positif vs IHSG + likuiditas tinggi",
        entryPrice = 4000.0,
        stopLoss = 3760.0,
        target1 = 4480.0,
        target2 = 4800.0,
        riskPct = 1.5,
        defaultCapital = 20_000_000.0,
        outcomeWinNote = "Profit +20% (Rp 4.800) memberi bantalan aman untuk transaksi berikutnya.",
        outcomeLossNote = "Cut loss -6% menyelamatkan modal jauh sebelum koreksi dalam."
      )
    ),
    TradingTip(
      id = "daytrade_orb",
      traderName = "Andrew Aziz & Ross Cameron",
      traderBadge = "Momentum Daytrader",
      category = TipCategory.DAYTRADE,
      title = "Opening Range Breakout (ORB) & Batas Rugi Harian",
      quote = "Hari terbaik seorang daytrader bukan saat untung besar, melainkan saat berhasil berhenti di batas rugi harian.",
      rules = listOf(
        "Fokus pada 30–60 menit pertama & 30 menit terakhir sesi BEI saat volume ramai.",
        "Tunggu candle pembukaan 5–15 menit membentuk rentang High/Low; entry saat breakout High dengan VWAP di bawah harga.",
        "Pasang batas rugi harian maksimal 2% modal; jika tercapai, TUTUP aplikasi hari itu.",
        "Ambil profit cepat sebagian di TP1 (1:1,5) lalu pindahkan SL ke harga modal (BEP)."
      ),
      boncosMistake = "Revenge trading (balas dendam) dengan memperbesar lot setelah rugi di sesi pagi.",
      antiBoncosAction = "Hanya ambil 1–2 setup terbaik per hari. Begitu kena batas rugi harian, berhenti total.",
      example = TipTradeExample(
        title = "Contoh Scalping/Daytrade ORB (Ilustrasi IDX)",
        setupLabel = "Breakout high 15 menit pertama di atas VWAP",
        entryPrice = 500.0,
        stopLoss = 484.0,
        target1 = 525.0,
        target2 = 545.0,
        riskPct = 1.0,
        defaultCapital = 10_000_000.0,
        outcomeWinNote = "TP1 cepat (+5%) mengunci profit & menghilangkan stres karena SL digeser ke BEP.",
        outcomeLossNote = "Gagal breakout langsung keluar -3,2% tanpa dibawa menginap (tidak nyangkut)."
      )
    ),
    TradingTip(
      id = "al_brooks_pa",
      traderName = "Al Brooks",
      traderBadge = "Price Action Daytrader",
      category = TipCategory.DAYTRADE,
      title = "Patuhi Support/Resistance & Jangan Kejar Candle Hijau Panjang",
      quote = "Beli di area nilai (support/pullback), bukan di pucuk euforia setelah reli panjang.",
      rules = listOf(
        "Hindari FOMO mengejar saham yang sudah naik > 8%–12% dalam satu candle tanpa pullback.",
        "Tunggu retracement (tarikan turun kecil bervolume tipis) ke area S1/VWAP/EMA9.",
        "Perhatikan ekor bawah (rejection) sebagai bukti pembeli mulai menjaga level support.",
        "Keluar segera jika candle turun kuat menembus support disertai lonjakan volume jual."
      ),
      boncosMistake = "FOMO beli tepat di pucuk resistance harian saat bandar justru mulai distribusi.",
      antiBoncosAction = "Biarkan harga menjemput area rencana entry. Tidak dapat barang jauh lebih baik daripada nyangkut di pucuk.",
      example = TipTradeExample(
        title = "Contoh Pullback ke Support Harian (Ilustrasi IDX)",
        setupLabel = "Harga koreksi sehat ke S1/EMA9, volume tipis",
        entryPrice = 1200.0,
        stopLoss = 1170.0,
        target1 = 1255.0,
        target2 = 1290.0,
        riskPct = 0.8,
        defaultCapital = 10_000_000.0,
        outcomeWinNote = "Jarak SL hanya 2,5% membuat potensi rasio untung/rugi harian sangat efisien.",
        outcomeLossNote = "Tembus S1 langsung keluar sebelum tekanan jual semakin deras."
      )
    ),
    TradingTip(
      id = "van_tharp_sizing",
      traderName = "Van Tharp",
      traderBadge = "Pakar Position Sizing",
      category = TipCategory.RISK,
      title = "Hitung Lot dari Jarak Stop Loss, Bukan dari Feeling",
      quote = "Yang membuat trader bangkrut bukan analisa yang salah, melainkan ukuran lot yang terlalu besar.",
      rules = listOf(
        "Tentukan persentase risiko tetap per trade (pemula 0,5%–1%, berpengalaman maks 2%).",
        "Hitung: Lot = (Modal × %Risiko) ÷ ((Entry − SL + Fee) × 100).",
        "Jika SL lebar (mis. 8%), otomatis ukuran lot harus lebih kecil dibanding SL ketat (mis. 3%).",
        "Sisakan minimal 20%–30% kas sebagai cadangan & ketenangan psikologis."
      ),
      boncosMistake = "Selalu 'all-in' 100% modal di 1 saham agar cepat kaya — sekali kena ARB beruntun langsung trauma.",
      antiBoncosAction = "Gunakan Simulator Anti Boncos di tab sebelah sebelum order agar rugi terburuk selalu terukur.",
      example = TipTradeExample(
        title = "Contoh Perbedaan SL Lebar vs Lot Aman (Ilustrasi IDX)",
        setupLabel = "SL 6% tetap aman karena lot dihitung otomatis",
        entryPrice = 2500.0,
        stopLoss = 2350.0,
        target1 = 2800.0,
        target2 = 2950.0,
        riskPct = 1.0,
        defaultCapital = 15_000_000.0,
        outcomeWinNote = "Profit tetap optimal ~2%–3% modal sambil menjaga kas tetap fleksibel.",
        outcomeLossNote = "Meski jarak SL 6%, total modal hanya berkurang maksimal ~1%."
      )
    ),
    TradingTip(
      id = "raschke_holy_grail",
      traderName = "Linda Bradford Raschke",
      traderBadge = "Legenda Swing & Intraday",
      category = TipCategory.DAYTRADE,
      title = "Pullback EMA 20 Saat Tren Kuat (ADX Tinggi) & Trailing Stop",
      quote = "Tren kuat jarang langsung berbalik; manfaatkan istirahat pertama ke EMA 20 sebagai peluang masuk.",
      rules = listOf(
        "Pastikan tren cukup kuat (ADX > 25–30) sebelum mencari sinyal pullback.",
        "Tunggu harga menyentuh EMA 20 / EMA 21 lalu memantul menembus high candle sebelumnya.",
        "Target pertama di swing high sebelumnya; sisanya kawal dengan trailing stop.",
        "Jika ADX mulai datar & sinyal MACD melemah, segera amankan keuntungan."
      ),
      boncosMistake = "Mencari pullback di saham yang sebenarnya sudah patah tren (ADX lemah, di bawah MA50).",
      antiBoncosAction = "Filter hanya saham ber-tren kuat dengan RSI sehat (45–65) untuk probabilitas pantulan lebih tinggi.",
      example = TipTradeExample(
        title = "Contoh Holy Grail Pullback (Ilustrasi IDX)",
        setupLabel = "ADX 32 • Pantulan bersih di EMA21",
        entryPrice = 3000.0,
        stopLoss = 2880.0,
        target1 = 3240.0,
        target2 = 3420.0,
        riskPct = 1.0,
        defaultCapital = 15_000_000.0,
        outcomeWinNote = "Pantulan tren utama memberi R:R 1:2 hingga 1:3,5 dengan tingkat akurasi solid.",
        outcomeLossNote = "Jika EMA21 gagal menahan harga, SL tipis langsung menjaga ekuitas."
      )
    )
  )
}
