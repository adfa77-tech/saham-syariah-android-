package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StockDao {
  @Query("SELECT * FROM stocks ORDER BY ticker ASC")
  fun observeAllStocks(): Flow<List<StockEntity>>

  @Query("SELECT * FROM stocks ORDER BY ticker ASC")
  suspend fun getAllStocksOnce(): List<StockEntity>

  @Query("SELECT * FROM stocks WHERE ticker = :ticker LIMIT 1")
  fun observeStock(ticker: String): Flow<StockEntity?>

  @Query("SELECT COUNT(*) FROM stocks")
  suspend fun countStocks(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertStocks(stocks: List<StockEntity>)

  @Query("UPDATE stocks SET isIssi = 0")
  suspend fun clearIssiFlags()

  @Query("UPDATE stocks SET isJii70 = 0")
  suspend fun clearJii70Flags()

  @Query("DELETE FROM stocks")
  suspend fun clearAll()
}

@Dao
interface CandleDao {
  @Query("SELECT * FROM candles WHERE ticker = :ticker ORDER BY timestampMs ASC")
  fun observeCandles(ticker: String): Flow<List<CandleEntity>>

  @Query("SELECT * FROM candles ORDER BY ticker ASC, timestampMs ASC")
  fun observeAllCandles(): Flow<List<CandleEntity>>

  @Query("SELECT * FROM candles WHERE ticker = :ticker ORDER BY timestampMs ASC")
  suspend fun getCandlesOnce(ticker: String): List<CandleEntity>

  @Query("SELECT COUNT(*) FROM candles WHERE ticker = :ticker")
  suspend fun getCandleCount(ticker: String): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCandles(candles: List<CandleEntity>)

  @Query("DELETE FROM candles WHERE ticker = :ticker")
  suspend fun deleteForTicker(ticker: String)

  @Query("DELETE FROM candles")
  suspend fun clearAll()
}

@Dao
interface QuoteDao {
  @Query("SELECT * FROM quotes")
  fun observeAllQuotes(): Flow<List<QuoteEntity>>

  @Query("SELECT * FROM quotes WHERE ticker = :ticker LIMIT 1")
  fun observeQuote(ticker: String): Flow<QuoteEntity?>

  @Query("SELECT * FROM quotes WHERE ticker = :ticker LIMIT 1")
  suspend fun getQuoteOnce(ticker: String): QuoteEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertQuote(quote: QuoteEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertQuotes(quotes: List<QuoteEntity>)

  @Query("DELETE FROM quotes")
  suspend fun clearAll()
}

@Dao
interface WatchlistDao {
  @Query("SELECT * FROM watchlist ORDER BY addedAtMs DESC")
  fun observeWatchlist(): Flow<List<WatchlistEntity>>

  @Query("SELECT * FROM watchlist WHERE ticker = :ticker LIMIT 1")
  suspend fun getByTicker(ticker: String): WatchlistEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entry: WatchlistEntity)

  @Query("DELETE FROM watchlist WHERE ticker = :ticker")
  suspend fun delete(ticker: String)

  @Query("UPDATE watchlist SET alertEnabled = :enabled WHERE ticker = :ticker")
  suspend fun setAlertEnabled(ticker: String, enabled: Boolean)
}

@Dao
interface NewsDao {
  @Query("SELECT * FROM news WHERE ticker = :ticker ORDER BY publishedAtMs DESC LIMIT 25")
  fun observeNews(ticker: String): Flow<List<NewsEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertNews(items: List<NewsEntity>)

  @Query("DELETE FROM news WHERE ticker = :ticker")
  suspend fun deleteForTicker(ticker: String)
}

@Dao
interface CompanyProfileDao {
  @Query("SELECT * FROM company_profiles WHERE ticker = :ticker LIMIT 1")
  fun observeProfile(ticker: String): Flow<CompanyProfileEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProfile(profile: CompanyProfileEntity)
}

@Dao
interface SignalAlertDao {
  @Query("SELECT * FROM signal_alerts ORDER BY createdAtMs DESC LIMIT 100")
  fun observeAlerts(): Flow<List<SignalAlertEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAlert(alert: SignalAlertEntity)

  @Query("UPDATE signal_alerts SET isRead = 1")
  suspend fun markAllRead()

  @Query("DELETE FROM signal_alerts")
  suspend fun clearAll()
}

@Dao
interface TradeJournalDao {
  @Query("SELECT * FROM trade_journal ORDER BY buyDateMs DESC, id DESC")
  fun observeAll(): Flow<List<TradeJournalEntity>>

  @Query("SELECT * FROM trade_journal WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): TradeJournalEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entry: TradeJournalEntity): Long

  @Query("DELETE FROM trade_journal WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface VirtualTradingDao {
  @Query("SELECT * FROM virtual_account WHERE id = 1 LIMIT 1")
  fun observeAccount(): Flow<VirtualAccountEntity?>

  @Query("SELECT * FROM virtual_account WHERE id = 1 LIMIT 1")
  suspend fun getAccountOnce(): VirtualAccountEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAccount(account: VirtualAccountEntity)

  @Query("SELECT * FROM virtual_positions ORDER BY ticker ASC")
  fun observePositions(): Flow<List<VirtualPositionEntity>>

  @Query("SELECT * FROM virtual_positions WHERE ticker = :ticker LIMIT 1")
  suspend fun getPositionOnce(ticker: String): VirtualPositionEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPosition(position: VirtualPositionEntity)

  @Query("DELETE FROM virtual_positions WHERE ticker = :ticker")
  suspend fun deletePosition(ticker: String)

  @Query("DELETE FROM virtual_positions")
  suspend fun clearPositions()

  @Query("SELECT * FROM virtual_orders ORDER BY executedAtMs DESC, id DESC LIMIT 200")
  fun observeOrders(): Flow<List<VirtualOrderEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertOrder(order: VirtualOrderEntity)

  @Query("DELETE FROM virtual_orders")
  suspend fun clearOrders()
}
