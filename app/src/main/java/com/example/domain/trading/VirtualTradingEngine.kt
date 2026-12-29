package com.example.domain.trading

data class BuyOrderPreview(
  val grossAmount: Double,
  val feeAmount: Double,
  val totalCost: Double,
  val remainingCash: Double,
  val newTotalLots: Long,
  val newAvgPrice: Double,
  val isValid: Boolean,
  val errorMessage: String? = null
)

data class SellOrderPreview(
  val grossAmount: Double,
  val feeAmount: Double,
  val netProceeds: Double,
  val costBasisSold: Double,
  val realizedPnl: Double,
  val realizedPnlPct: Double,
  val remainingLots: Long,
  val isValid: Boolean,
  val errorMessage: String? = null
)

data class HoldingSummary(
  val ticker: String,
  val lots: Long,
  val avgBuyPrice: Double,
  val currentPrice: Double?,
  val costBasis: Double,
  val marketValue: Double?,
  val unrealizedPnl: Double?,
  val unrealizedPnlPct: Double?
)

data class VirtualPortfolioSummary(
  val initialCash: Double,
  val cashBalance: Double,
  val holdingsMarketValue: Double,
  val totalEquity: Double,
  val unrealizedPnl: Double,
  val totalReturnAmount: Double,
  val totalReturnPct: Double,
  val totalRealizedPnl: Double,
  val holdings: List<HoldingSummary>,
  val missingPriceCount: Int
)

/**
 * Pure calculation engine for IDX virtual trading (paper trading) using 1 lot = 100 shares
 * and real broker fee percentages.
 */
object VirtualTradingEngine {
  const val SHARES_PER_LOT = 100L
  const val DEFAULT_INITIAL_CASH = 100_000_000.0

  fun previewBuy(
    cashBalance: Double,
    price: Double,
    lots: Long,
    buyFeePct: Double,
    existingLots: Long = 0L,
    existingTotalCost: Double = 0.0
  ): BuyOrderPreview {
    if (price <= 0.0 || lots <= 0L) {
      return BuyOrderPreview(0.0, 0.0, 0.0, cashBalance, existingLots, 0.0, false, "Masukkan harga dan jumlah lot yang valid")
    }
    val gross = price * lots * SHARES_PER_LOT
    val fee = gross * (buyFeePct.coerceAtLeast(0.0) / 100.0)
    val totalCost = gross + fee
    val remaining = cashBalance - totalCost
    val newTotalLots = existingLots + lots
    val newTotalCost = existingTotalCost + totalCost
    val newAvg = if (newTotalLots > 0L) newTotalCost / (newTotalLots * SHARES_PER_LOT) else price

    return if (totalCost > cashBalance + 1e-6) {
      BuyOrderPreview(
        grossAmount = gross,
        feeAmount = fee,
        totalCost = totalCost,
        remainingCash = remaining,
        newTotalLots = newTotalLots,
        newAvgPrice = newAvg,
        isValid = false,
        errorMessage = "Saldo kas virtual tidak mencukupi"
      )
    } else {
      BuyOrderPreview(
        grossAmount = gross,
        feeAmount = fee,
        totalCost = totalCost,
        remainingCash = remaining.coerceAtLeast(0.0),
        newTotalLots = newTotalLots,
        newAvgPrice = newAvg,
        isValid = true
      )
    }
  }

  fun previewSell(
    availableLots: Long,
    totalCostBasis: Double,
    price: Double,
    lots: Long,
    sellFeePct: Double
  ): SellOrderPreview {
    if (price <= 0.0 || lots <= 0L) {
      return SellOrderPreview(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, availableLots, false, "Masukkan harga dan jumlah lot yang valid")
    }
    if (availableLots <= 0L || lots > availableLots) {
      return SellOrderPreview(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, availableLots, false, "Jumlah lot melebihi kepemilikan ($availableLots lot)")
    }
    val gross = price * lots * SHARES_PER_LOT
    val fee = gross * (sellFeePct.coerceAtLeast(0.0) / 100.0)
    val netProceeds = gross - fee
    val portion = lots.toDouble() / availableLots.toDouble()
    val costSold = totalCostBasis * portion
    val realized = netProceeds - costSold
    val realizedPct = if (costSold > 0.0) (realized / costSold) * 100.0 else 0.0

    return SellOrderPreview(
      grossAmount = gross,
      feeAmount = fee,
      netProceeds = netProceeds,
      costBasisSold = costSold,
      realizedPnl = realized,
      realizedPnlPct = realizedPct,
      remainingLots = availableLots - lots,
      isValid = true
    )
  }

  fun maxAffordableLots(cashBalance: Double, price: Double, buyFeePct: Double): Long {
    if (cashBalance <= 0.0 || price <= 0.0) return 0L
    val costPerLot = price * SHARES_PER_LOT * (1.0 + buyFeePct.coerceAtLeast(0.0) / 100.0)
    return if (costPerLot > 0.0) (cashBalance / costPerLot).toLong().coerceAtLeast(0L) else 0L
  }

  fun summarizePortfolio(
    initialCash: Double,
    cashBalance: Double,
    positions: List<Triple<String, Long, Pair<Double, Double>>>, // ticker, lots, (avgBuyPrice, totalCostBasis)
    latestPrices: Map<String, Double?>,
    totalRealizedPnl: Double
  ): VirtualPortfolioSummary {
    var holdingsValue = 0.0
    var unrealizedTotal = 0.0
    var missing = 0

    val holdingList = positions.map { (ticker, lots, pair) ->
      val (avgPrice, costBasis) = pair
      val livePrice = latestPrices[ticker]?.takeIf { it > 0.0 }
      if (livePrice != null) {
        val mktVal = livePrice * lots * SHARES_PER_LOT
        val uPnl = mktVal - costBasis
        val uPnlPct = if (costBasis > 0.0) (uPnl / costBasis) * 100.0 else 0.0
        holdingsValue += mktVal
        unrealizedTotal += uPnl
        HoldingSummary(ticker, lots, avgPrice, livePrice, costBasis, mktVal, uPnl, uPnlPct)
      } else {
        missing++
        // Fall back conservatively to cost basis only for equity total while showing price = null ("N/A")
        holdingsValue += costBasis
        HoldingSummary(ticker, lots, avgPrice, null, costBasis, null, null, null)
      }
    }

    val totalEquity = cashBalance + holdingsValue
    val totalReturn = totalEquity - initialCash
    val totalReturnPct = if (initialCash > 0.0) (totalReturn / initialCash) * 100.0 else 0.0

    return VirtualPortfolioSummary(
      initialCash = initialCash,
      cashBalance = cashBalance,
      holdingsMarketValue = holdingsValue,
      totalEquity = totalEquity,
      unrealizedPnl = unrealizedTotal,
      totalReturnAmount = totalReturn,
      totalReturnPct = totalReturnPct,
      totalRealizedPnl = totalRealizedPnl,
      holdings = holdingList.sortedByDescending { it.marketValue ?: it.costBasis },
      missingPriceCount = missing
    )
  }
}
