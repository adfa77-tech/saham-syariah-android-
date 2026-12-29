package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "jii70_settings")

data class AppSettings(
  val themeMode: ThemeMode = ThemeMode.DARK,
  val refreshIntervalMinutes: Int = 15, // 0 = manual only
  val notificationsEnabled: Boolean = true,
  val brokerBuyFeePct: Double = 0.15,
  val brokerSellFeePct: Double = 0.25,
  val customBeiEndpoint: String = "",
  val lastSyncTimestampMs: Long = 0L,
  val universeLastUpdatedMs: Long = 0L
)

class SettingsDataStore(private val context: Context) {

  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val REFRESH_INTERVAL = intPreferencesKey("refresh_interval_minutes")
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val BUY_FEE_PCT = doublePreferencesKey("broker_buy_fee_pct")
    val SELL_FEE_PCT = doublePreferencesKey("broker_sell_fee_pct")
    val CUSTOM_BEI_ENDPOINT = stringPreferencesKey("custom_bei_endpoint")
    val LAST_SYNC_MS = longPreferencesKey("last_sync_timestamp_ms")
    val UNIVERSE_UPDATED_MS = longPreferencesKey("universe_last_updated_ms")
  }

  val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
    val modeName = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
    val themeMode = runCatching { ThemeMode.valueOf(modeName) }.getOrDefault(ThemeMode.DARK)
    AppSettings(
      themeMode = themeMode,
      refreshIntervalMinutes = prefs[Keys.REFRESH_INTERVAL] ?: 15,
      notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
      brokerBuyFeePct = prefs[Keys.BUY_FEE_PCT] ?: 0.15,
      brokerSellFeePct = prefs[Keys.SELL_FEE_PCT] ?: 0.25,
      customBeiEndpoint = prefs[Keys.CUSTOM_BEI_ENDPOINT] ?: "",
      lastSyncTimestampMs = prefs[Keys.LAST_SYNC_MS] ?: 0L,
      universeLastUpdatedMs = prefs[Keys.UNIVERSE_UPDATED_MS] ?: 0L
    )
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setRefreshIntervalMinutes(minutes: Int) {
    context.settingsDataStore.edit { it[Keys.REFRESH_INTERVAL] = minutes }
  }

  suspend fun setNotificationsEnabled(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
  }

  suspend fun setBrokerFees(buyPct: Double, sellPct: Double) {
    context.settingsDataStore.edit {
      it[Keys.BUY_FEE_PCT] = buyPct.coerceIn(0.0, 5.0)
      it[Keys.SELL_FEE_PCT] = sellPct.coerceIn(0.0, 5.0)
    }
  }

  suspend fun setCustomBeiEndpoint(url: String) {
    context.settingsDataStore.edit { it[Keys.CUSTOM_BEI_ENDPOINT] = url.trim() }
  }

  suspend fun setLastSyncTimestampMs(ms: Long) {
    context.settingsDataStore.edit { it[Keys.LAST_SYNC_MS] = ms }
  }

  suspend fun setUniverseLastUpdatedMs(ms: Long) {
    context.settingsDataStore.edit { it[Keys.UNIVERSE_UPDATED_MS] = ms }
  }
}
