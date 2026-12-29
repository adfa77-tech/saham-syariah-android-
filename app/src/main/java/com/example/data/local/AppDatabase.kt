package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    StockEntity::class,
    CandleEntity::class,
    QuoteEntity::class,
    WatchlistEntity::class,
    NewsEntity::class,
    CompanyProfileEntity::class,
    SignalAlertEntity::class,
    TradeJournalEntity::class,
    VirtualAccountEntity::class,
    VirtualPositionEntity::class,
    VirtualOrderEntity::class
  ],
  version = 3,
  exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun stockDao(): StockDao
  abstract fun candleDao(): CandleDao
  abstract fun quoteDao(): QuoteDao
  abstract fun watchlistDao(): WatchlistDao
  abstract fun newsDao(): NewsDao
  abstract fun companyProfileDao(): CompanyProfileDao
  abstract fun signalAlertDao(): SignalAlertDao
  abstract fun tradeJournalDao(): TradeJournalDao
  abstract fun virtualTradingDao(): VirtualTradingDao

  companion object {
    @Volatile
    private var INSTANCE: AppDatabase? = null

    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `trade_journal` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `ticker` TEXT NOT NULL,
            `strategy` TEXT NOT NULL,
            `status` TEXT NOT NULL,
            `buyDateMs` INTEGER NOT NULL,
            `buyPrice` REAL NOT NULL,
            `lots` INTEGER NOT NULL,
            `buyFeePct` REAL NOT NULL,
            `targetPrice` REAL,
            `stopLossPrice` REAL,
            `sellDateMs` INTEGER,
            `sellPrice` REAL,
            `sellFeePct` REAL NOT NULL,
            `emotion` TEXT NOT NULL,
            `notes` TEXT NOT NULL,
            `createdAtMs` INTEGER NOT NULL,
            `updatedAtMs` INTEGER NOT NULL
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_trade_journal_ticker` ON `trade_journal` (`ticker`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_trade_journal_status` ON `trade_journal` (`status`)")
      }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `virtual_account` (
            `id` INTEGER NOT NULL PRIMARY KEY,
            `initialCash` REAL NOT NULL,
            `cashBalance` REAL NOT NULL,
            `updatedAtMs` INTEGER NOT NULL
          )
          """.trimIndent()
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `virtual_positions` (
            `ticker` TEXT NOT NULL PRIMARY KEY,
            `lots` INTEGER NOT NULL,
            `avgBuyPrice` REAL NOT NULL,
            `totalCostBasis` REAL NOT NULL,
            `updatedAtMs` INTEGER NOT NULL
          )
          """.trimIndent()
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `virtual_orders` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `ticker` TEXT NOT NULL,
            `side` TEXT NOT NULL,
            `price` REAL NOT NULL,
            `lots` INTEGER NOT NULL,
            `feePct` REAL NOT NULL,
            `feeAmount` REAL NOT NULL,
            `grossAmount` REAL NOT NULL,
            `netAmount` REAL NOT NULL,
            `realizedPnl` REAL,
            `notes` TEXT NOT NULL,
            `executedAtMs` INTEGER NOT NULL
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_virtual_orders_ticker` ON `virtual_orders` (`ticker`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_virtual_orders_executedAtMs` ON `virtual_orders` (`executedAtMs`)")
      }
    }

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          AppDatabase::class.java,
          "jii70_screener_pro.db"
        )
          .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
          .fallbackToDestructiveMigration(true)
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
