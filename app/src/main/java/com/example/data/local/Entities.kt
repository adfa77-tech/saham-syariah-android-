package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "stocks")
data class StockEntity(
  @PrimaryKey val ticker: String,
  val name: String,
  val sector: String,
  val isIssi: Boolean,
  val isJii70: Boolean,
  val updatedAtMs: Long
)

@Entity(
  tableName = "candles",
  primaryKeys = ["ticker", "timestampMs"],
  indices = [Index(value = ["ticker"])]
)
data class CandleEntity(
  val ticker: String,
  val timestampMs: Long,
  val open: Double,
  val high: Double,
  val low: Double,
  val close: Double,
  val volume: Long
)

@Entity(tableName = "quotes")
data class QuoteEntity(
  @PrimaryKey val ticker: String,
  val price: Double?,
  val open: Double?,
  val high: Double?,
  val low: Double?,
  val close: Double?,
  val previousClose: Double?,
  val volume: Long?,
  val changeAmount: Double?,
  val changePercent: Double?,
  val freshness: String,
  val dataSource: String?,
  val marketTimeMs: Long?,
  val fetchedAtMs: Long,
  val exchangeName: String?,
  val currency: String?,
  val fiftyTwoWeekHigh: Double?,
  val fiftyTwoWeekLow: Double?,
  val technicalScore: Int?,
  val recommendation: String
)

@Entity(tableName = "watchlist")
data class WatchlistEntity(
  @PrimaryKey val ticker: String,
  val addedAtMs: Long,
  val alertEnabled: Boolean = true,
  val targetAlertPrice: Double? = null
)

@Entity(
  tableName = "news",
  indices = [Index(value = ["ticker"])]
)
data class NewsEntity(
  @PrimaryKey val id: String,
  val ticker: String,
  val title: String,
  val publisher: String,
  val url: String,
  val publishedAtMs: Long
)

@Entity(tableName = "company_profiles")
data class CompanyProfileEntity(
  @PrimaryKey val ticker: String,
  val name: String,
  val sector: String,
  val industry: String?,
  val exchange: String?,
  val marketCap: Double?,
  val fiftyTwoWeekHigh: Double?,
  val fiftyTwoWeekLow: Double?,
  val website: String?,
  val summary: String?,
  val source: String?,
  val updatedAtMs: Long
)

@Entity(
  tableName = "signal_alerts",
  indices = [Index(value = ["ticker"])]
)
data class SignalAlertEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val ticker: String,
  val title: String,
  val message: String,
  val recommendation: String,
  val score: Int?,
  val price: Double?,
  val createdAtMs: Long,
  val isRead: Boolean = false
)

@Entity(
  tableName = "trade_journal",
  indices = [Index(value = ["ticker"]), Index(value = ["status"])]
)
data class TradeJournalEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val ticker: String,
  val strategy: String,
  val status: String, // "OPEN" or "CLOSED"
  val buyDateMs: Long,
  val buyPrice: Double,
  val lots: Long,
  val buyFeePct: Double,
  val targetPrice: Double? = null,
  val stopLossPrice: Double? = null,
  val sellDateMs: Long? = null,
  val sellPrice: Double? = null,
  val sellFeePct: Double = 0.25,
  val emotion: String = "Tenang",
  val notes: String = "",
  val createdAtMs: Long = System.currentTimeMillis(),
  val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "virtual_account")
data class VirtualAccountEntity(
  @PrimaryKey val id: Int = 1,
  val initialCash: Double,
  val cashBalance: Double,
  val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "virtual_positions")
data class VirtualPositionEntity(
  @PrimaryKey val ticker: String,
  val lots: Long,
  val avgBuyPrice: Double,
  val totalCostBasis: Double,
  val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "virtual_orders",
  indices = [Index(value = ["ticker"]), Index(value = ["executedAtMs"])]
)
data class VirtualOrderEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val ticker: String,
  val side: String, // "BUY" or "SELL"
  val price: Double,
  val lots: Long,
  val feePct: Double,
  val feeAmount: Double,
  val grossAmount: Double,
  val netAmount: Double,
  val realizedPnl: Double? = null,
  val notes: String = "",
  val executedAtMs: Long = System.currentTimeMillis()
)
