package com.example

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.remote.MarketDataService
import com.example.data.repository.StockRepository

class AppContainer(context: Context) {
  private val appContext = context.applicationContext
  val database: AppDatabase = AppDatabase.getInstance(appContext)
  val settingsStore: SettingsDataStore = SettingsDataStore(appContext)
  val marketDataService: MarketDataService = MarketDataService()
  val stockRepository: StockRepository = StockRepository(
    context = appContext,
    database = database,
    marketService = marketDataService,
    settingsStore = settingsStore
  )
}
