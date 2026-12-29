package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.SignalAlertEntity
import com.example.data.local.WatchlistEntity
import com.example.domain.model.StockOverview
import com.example.ui.components.Formatters
import com.example.ui.components.SectionHeader
import com.example.ui.components.StockListCard
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.MonoNumberStyle

@Composable
fun WatchlistScreen(
  stocks: List<StockOverview>,
  watchlistEntries: List<WatchlistEntity>,
  alerts: List<SignalAlertEntity>,
  isSyncing: Boolean,
  onSyncWatchlist: () -> Unit,
  onStockClick: (String) -> Unit,
  onToggleWatchlist: (String) -> Unit,
  onToggleAlert: (String, Boolean) -> Unit,
  onClearAlerts: () -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  val alertMap = remember(watchlistEntries) { watchlistEntries.associateBy { it.ticker } }
  val watchlistStocks = remember(stocks, watchlistEntries) {
    val tickers = watchlistEntries.map { it.ticker }.toSet()
    stocks.filter { it.ticker in tickers }.sortedByDescending { it.technical.technicalScore ?: -1 }
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(cs.background)
      .testTag("watchlist_screen"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = "Watchlist & Notifikasi",
            style = MaterialTheme.typography.headlineMedium,
            color = cs.onBackground
          )
          Text(
            text = "${watchlistStocks.size} saham dipantau • ${alerts.size} riwayat sinyal",
            style = MaterialTheme.typography.bodySmall,
            color = mc.mutedText
          )
        }
        Button(
          onClick = onSyncWatchlist,
          enabled = !isSyncing,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.testTag("refresh_watchlist_button")
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Perbarui")
        }
      }
    }

    if (watchlistStocks.isEmpty()) {
      item {
        Surface(
          color = cs.surface,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, mc.cardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Icon(
              imageVector = Icons.Rounded.BookmarkBorder,
              contentDescription = null,
              tint = mc.mutedText,
              modifier = Modifier.size(40.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
              text = "Watchlist masih kosong",
              style = MaterialTheme.typography.titleMedium,
              color = cs.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Tekan ikon bookmark pada saham di halaman Pasar atau Screener untuk memantau perubahan sinyal otomatis.",
              style = MaterialTheme.typography.bodySmall,
              color = mc.mutedText
            )
          }
        }
      }
    } else {
      items(watchlistStocks, key = { "wl_${it.ticker}" }) { stock ->
        val alertEnabled = alertMap[stock.ticker]?.alertEnabled ?: true
        Column {
          StockListCard(
            stock = stock,
            onClick = { onStockClick(stock.ticker) },
            onToggleWatchlist = { onToggleWatchlist(stock.ticker) }
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = if (alertEnabled) "Alert perubahan sinyal aktif" else "Alert dimatikan",
              style = MaterialTheme.typography.labelSmall,
              color = if (alertEnabled) cs.primary else mc.mutedText
            )
            IconButton(
              onClick = { onToggleAlert(stock.ticker, !alertEnabled) },
              modifier = Modifier.testTag("toggle_alert_${stock.ticker}")
            ) {
              Icon(
                imageVector = if (alertEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                contentDescription = "Ubah notifikasi sinyal ${stock.ticker}",
                tint = if (alertEnabled) cs.primary else mc.mutedText,
                modifier = Modifier.size(20.dp)
              )
            }
          }
        }
      }
    }

    item {
      Spacer(Modifier.height(6.dp))
      SectionHeader(
        title = "Riwayat Notifikasi Sinyal",
        subtitle = "Tercatat saat rekomendasi saham berubah setelah pembaruan data",
        action = {
          if (alerts.isNotEmpty()) {
            TextButton(onClick = onClearAlerts) {
              Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Hapus")
            }
          }
        }
      )
    }

    if (alerts.isEmpty()) {
      item {
        Surface(
          color = cs.surfaceVariant.copy(alpha = 0.5f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = "Belum ada perubahan sinyal yang tercatat.",
            style = MaterialTheme.typography.bodySmall,
            color = mc.mutedText,
            modifier = Modifier.padding(16.dp)
          )
        }
      }
    } else {
      items(alerts, key = { "alert_${it.id}" }) { alert ->
        Surface(
          color = cs.surface,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, mc.cardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = alert.title,
                style = MaterialTheme.typography.titleSmall,
                color = cs.onSurface,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = Formatters.dateTime(alert.createdAtMs),
                style = MonoNumberStyle,
                color = mc.mutedText
              )
            }
            Spacer(Modifier.height(4.dp))
            Text(
              text = alert.message,
              style = MaterialTheme.typography.bodySmall,
              color = cs.onSurface
            )
          }
        }
      }
    }

    item { Spacer(Modifier.height(16.dp)) }
  }
}
