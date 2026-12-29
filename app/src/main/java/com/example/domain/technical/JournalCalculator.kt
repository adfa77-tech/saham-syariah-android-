package com.example.domain.technical

import com.example.data.local.TradeJournalEntity

data class JournalSummaryStats(
  val totalTrades: Int = 0,
  val openTrades: Int = 0,
  val closedTrades: Int = 0,
  val winCount: Int = 0,
  val lossCount: Int = 0,
  val winRatePct: Double? = null,
  val realizedPnl: Double = 0.0,
  val unrealizedPnl: Double? = null,
  val profitFactor: Double? = null,
  val totalCapitalDeployed: Double = 0.0
)

object JournalCalculator {

  fun computeEntryCost(entry: TradeJournalEntity): Double {
    val shares = entry.lots.coerceAtLeast(1L) * 100L
    val gross = entry.buyPrice * shares
    return gross * (1.0 + entry.buyFeePct.coerceAtLeast(0.0) / 100.0)
  }

  fun computeNetPnl(entry: TradeJournalEntity, exitPrice: Double): Pair<Double, Double> {
    val shares = entry.lots.coerceAtLeast(1L) * 100L
    val grossBuy = entry.buyPrice * shares
    val totalCost = grossBuy * (1.0 + entry.buyFeePct.coerceAtLeast(0.0) / 100.0)
    val grossSell = exitPrice * shares
    val netProceeds = grossSell * (1.0 - entry.sellFeePct.coerceAtLeast(0.0) / 100.0)
    val pnl = netProceeds - totalCost
    val pct = if (totalCost > 0.0) (pnl / totalCost) * 100.0 else 0.0
    return Pair(pnl, pct)
  }

  fun computeSummary(
    entries: List<TradeJournalEntity>,
    livePrices: Map<String, Double?>
  ): JournalSummaryStats {
    if (entries.isEmpty()) return JournalSummaryStats()

    val closed = entries.filter { it.status == "CLOSED" && it.sellPrice != null && it.sellPrice > 0.0 }
    val open = entries.filter { it.status != "CLOSED" }

    var realizedPnl = 0.0
    var grossWin = 0.0
    var grossLoss = 0.0
    var winCount = 0
    var lossCount = 0

    closed.forEach { entry ->
      val (pnl, _) = computeNetPnl(entry, entry.sellPrice!!)
      realizedPnl += pnl
      if (pnl > 0.0) {
        winCount++
        grossWin += pnl
      } else if (pnl < 0.0) {
        lossCount++
        grossLoss += kotlin.math.abs(pnl)
      }
    }

    var unrealizedSum = 0.0
    var hasAnyLiveOpenPrice = false
    var deployedCapital = 0.0

    open.forEach { entry ->
      deployedCapital += computeEntryCost(entry)
      val currentPrice = livePrices[entry.ticker]
      if (currentPrice != null && currentPrice > 0.0) {
        val (pnl, _) = computeNetPnl(entry, currentPrice)
        unrealizedSum += pnl
        hasAnyLiveOpenPrice = true
      }
    }

    val winRatePct = if (closed.isNotEmpty()) (winCount.toDouble() / closed.size) * 100.0 else null
    val profitFactor = when {
      grossLoss > 0.0 -> grossWin / grossLoss
      grossWin > 0.0 -> Double.POSITIVE_INFINITY
      else -> null
    }

    return JournalSummaryStats(
      totalTrades = entries.size,
      openTrades = open.size,
      closedTrades = closed.size,
      winCount = winCount,
      lossCount = lossCount,
      winRatePct = winRatePct,
      realizedPnl = realizedPnl,
      unrealizedPnl = if (hasAnyLiveOpenPrice) unrealizedSum else null,
      profitFactor = profitFactor,
      totalCapitalDeployed = deployedCapital
    )
  }
}
