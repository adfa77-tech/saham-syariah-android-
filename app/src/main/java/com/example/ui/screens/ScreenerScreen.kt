package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.Recommendation
import com.example.domain.model.ScreenerMode
import com.example.domain.model.SortOption
import com.example.domain.model.StockOverview
import com.example.domain.model.StrategySignal
import com.example.domain.model.UniverseFilter
import com.example.ui.components.StockListCard
import com.example.ui.theme.LocalMarketColors

@Composable
fun ScreenerScreen(
  stocks: List<StockOverview>,
  screenerMode: ScreenerMode,
  universeFilter: UniverseFilter,
  recommendationFilter: Recommendation?,
  selectedSector: String,
  sortOption: SortOption,
  onModeChange: (ScreenerMode) -> Unit,
  onUniverseChange: (UniverseFilter) -> Unit,
  onRecommendationChange: (Recommendation?) -> Unit,
  onSectorChange: (String) -> Unit,
  onSortChange: (SortOption) -> Unit,
  onStockClick: (String) -> Unit,
  onToggleWatchlist: (String) -> Unit,
  onSyncJii70: () -> Unit,
  isSyncing: Boolean,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  var showSortMenu by remember { mutableStateOf(false) }

  val sectors = remember(stocks) {
    listOf("Semua") + stocks.map { it.sector }.filter { it.isNotBlank() }.distinct().sorted()
  }

  val results = remember(stocks, screenerMode, universeFilter, recommendationFilter, selectedSector, sortOption) {
    val base = stocks.filter { s ->
      val uMatch = when (universeFilter) {
        UniverseFilter.JII70 -> s.isJii70
        UniverseFilter.ISSI -> s.isIssi
        UniverseFilter.ALL -> true
      }
      val recMatch = recommendationFilter == null || s.technical.recommendation == recommendationFilter
      val secMatch = selectedSector == "Semua" || s.sector.equals(selectedSector, ignoreCase = true)
      val modeMatch = when (screenerMode) {
        ScreenerMode.RANKING -> true
        ScreenerMode.DAYTRADE -> s.technical.daytrade.signal == StrategySignal.BUY || s.technical.daytrade.signal == StrategySignal.WATCH
        ScreenerMode.SWING -> s.technical.swing.signal == StrategySignal.BUY || s.technical.swing.signal == StrategySignal.WATCH
        ScreenerMode.ACCUMULATION -> s.technical.isAccumulationCandidate
        ScreenerMode.BANDAR_ACCUMULATION -> s.technical.institutionalFlow.isBandarAccumulation
        ScreenerMode.REBOUND -> s.technical.isReboundCandidate
      }
      uMatch && recMatch && secMatch && modeMatch
    }

    when (screenerMode) {
      ScreenerMode.DAYTRADE -> base.sortedByDescending { it.technical.daytrade.score ?: -1 }
      ScreenerMode.SWING -> base.sortedByDescending { it.technical.swing.score ?: -1 }
      ScreenerMode.ACCUMULATION -> base.sortedByDescending { it.technical.accumulationScore }
      ScreenerMode.BANDAR_ACCUMULATION -> base.sortedByDescending { it.technical.institutionalFlow.score }
      ScreenerMode.REBOUND -> base.sortedByDescending { it.technical.reboundScore }
      ScreenerMode.RANKING -> when (sortOption) {
        SortOption.SCORE_DESC -> base.sortedByDescending { it.technical.technicalScore ?: -1 }
        SortOption.CHANGE_DESC -> base.sortedByDescending { it.changePercent ?: Double.NEGATIVE_INFINITY }
        SortOption.CHANGE_ASC -> base.sortedBy { it.changePercent ?: Double.POSITIVE_INFINITY }
        SortOption.RVOL_DESC -> base.sortedByDescending { it.technical.relativeVolume ?: -1.0 }
        SortOption.TICKER_ASC -> base.sortedBy { it.ticker }
      }
    }
  }

  val loadedCount = remember(stocks) { stocks.count { it.candleCount >= 20 } }
  val universeTotal = remember(stocks, universeFilter) {
    stocks.count { s ->
      when (universeFilter) {
        UniverseFilter.JII70 -> s.isJii70
        UniverseFilter.ISSI -> s.isIssi
        UniverseFilter.ALL -> true
      }
    }
  }
  val universeRecCount = remember(stocks, universeFilter) {
    stocks.count { s ->
      val uMatch = when (universeFilter) {
        UniverseFilter.JII70 -> s.isJii70
        UniverseFilter.ISSI -> s.isIssi
        UniverseFilter.ALL -> true
      }
      uMatch && s.technical.technicalScore != null
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(cs.background)
      .testTag("screener_screen")
  ) {
    // Header
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column {
        Text(
          text = "Screener Teknikal",
          style = MaterialTheme.typography.headlineMedium,
          color = cs.onBackground
        )
        Text(
          text = "MA20/50/200 • RSI • MACD • VWAP • ATR • BB",
          style = MaterialTheme.typography.bodySmall,
          color = mc.mutedText
        )
      }
      Box {
        IconButton(onClick = { showSortMenu = true }, modifier = Modifier.testTag("screener_sort_button")) {
          Icon(Icons.Rounded.Sort, contentDescription = "Urutkan", tint = cs.onBackground)
        }
        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
          SortOption.entries.forEach { option ->
            DropdownMenuItem(
              text = { Text(option.label) },
              onClick = {
                onSortChange(option)
                showSortMenu = false
              }
            )
          }
        }
      }
    }

    // Mode Tabs: Ranking / Daytrade / Swing / Akumulasi / Rebound
    val tabs = ScreenerMode.entries
    PrimaryScrollableTabRow(
      selectedTabIndex = tabs.indexOf(screenerMode),
      containerColor = cs.background,
      edgePadding = 12.dp
    ) {
      tabs.forEach { mode ->
        Tab(
          selected = screenerMode == mode,
          onClick = {
            onModeChange(mode)
            if (mode == ScreenerMode.BANDAR_ACCUMULATION && universeFilter != UniverseFilter.ISSI) {
              onUniverseChange(UniverseFilter.ISSI)
            }
          },
          text = {
            Text(
              text = mode.label,
              fontWeight = if (screenerMode == mode) FontWeight.Bold else FontWeight.Medium
            )
          },
          modifier = Modifier.testTag("screener_tab_${mode.name.lowercase()}")
        )
      }
    }

    // Filter Chips Row 1: Universe & Recommendation
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      UniverseFilter.entries.forEach { u ->
        FilterChip(
          selected = universeFilter == u,
          onClick = { onUniverseChange(u) },
          label = { Text(u.label) }
        )
      }
      FilterChip(
        selected = recommendationFilter == null,
        onClick = { onRecommendationChange(null) },
        label = { Text("Semua Sinyal") }
      )
      Recommendation.entries.forEach { rec ->
        FilterChip(
          selected = recommendationFilter == rec,
          onClick = {
            onRecommendationChange(if (recommendationFilter == rec) null else rec)
          },
          label = { Text(rec.label) }
        )
      }
    }

    // Filter Chips Row 2: Sectors
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      sectors.forEach { sector ->
        FilterChip(
          selected = selectedSector == sector,
          onClick = { onSectorChange(sector) },
          label = { Text(sector) }
        )
      }
    }

    // Mode explanation banner
    val modeDesc = when (screenerMode) {
      ScreenerMode.RANKING -> "Urutan skor teknikal 0–100 (${results.size} saham). Minimal 20 candle harian untuk perhitungan skor."
      ScreenerMode.DAYTRADE -> "Rumus Daytrade (Intraday): Classic Floor Pivot (PP/R1/S1), VWAP, Relative Volume, ATR% > fee broker, & Buying Pressure."
      ScreenerMode.SWING -> "Rumus Swing (3–15 Hari): EMA9/21 + MA50/200 stack, Wilder ADX(14) (+DI/-DI), MACD, RSI, & struktur Higher Low."
      ScreenerMode.ACCUMULATION -> "Scanner Akumulasi Pre-Breakout: Volume relatif tinggi, BB squeeze ketat, harga dekat resistance & bertahan di atas MA20/VWAP."
      ScreenerMode.BANDAR_ACCUMULATION -> "Filter Akumulasi Volume Bandar/Institusi (Proxy OHLCV • ${results.size} saham): CMF(20), MFI(14), tren OBV 20H, rasio volume naik/turun, RVol/lonjakan 5H vs 15H, serapan harga & likuiditas ≥ Rp 300 jt/hari. Bukan data broker summary."
      ScreenerMode.REBOUND -> "Scanner Rebound: Tertekan dari puncak 60H, RSI berbalik naik dari area oversold, histogram MACD membaik & candle reversal."
    }

    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp),
      shape = RoundedCornerShape(10.dp),
      color = cs.surfaceVariant.copy(alpha = 0.7f),
      border = BorderStroke(1.dp, mc.cardBorder)
    ) {
      Row(
        modifier = Modifier.padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(Icons.Rounded.FilterList, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = modeDesc,
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurface
          )
          if (universeRecCount < universeTotal) {
            Text(
              text = "Terhitung: $universeRecCount/$universeTotal emiten ${universeFilter.label}",
              style = MaterialTheme.typography.labelSmall,
              color = mc.mutedText
            )
          }
        }
        if (universeRecCount < universeTotal) {
          androidx.compose.material3.TextButton(
            onClick = onSyncJii70,
            enabled = !isSyncing
          ) {
            Text("Sync")
          }
        }
      }
    }

    // Results List
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      if (results.isEmpty()) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            color = cs.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, mc.cardBorder)
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Text(
                text = if (loadedCount == 0) "Data historis belum dimuat" else "Tidak ada kandidat saat ini",
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurface
              )
              Spacer(Modifier.height(6.dp))
              Text(
                text = if (loadedCount == 0) {
                  "Tekan Sync Semua ISSI untuk menarik harga & data OHLCV asli dari Yahoo Finance dan menjalankan scanner."
                } else {
                  "Coba ubah filter sektor/rekomendasi atau lengkapi data saham terbaru."
                },
                style = MaterialTheme.typography.bodySmall,
                color = mc.mutedText
              )
              if (loadedCount == 0) {
                Spacer(Modifier.height(14.dp))
                Button(onClick = onSyncJii70, enabled = !isSyncing) {
                  Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.padding(start = 6.dp))
                  Text("Sync Semua ISSI Sekarang")
                }
              }
            }
          }
        }
      } else {
        items(results, key = { "${screenerMode.name}_${it.ticker}" }) { stock ->
          val reasonText = when (screenerMode) {
            ScreenerMode.DAYTRADE -> {
              val dt = stock.technical.daytrade
              "Daytrade ${dt.score ?: "N/A"} (${dt.signal.label}) • Beli: ${dt.buyReasons.firstOrNull() ?: "N/A"} • Jual: TP1 ${dt.target1?.toLong() ?: "N/A"} / SL ${dt.stopLoss?.toLong() ?: "N/A"}"
            }
            ScreenerMode.SWING -> {
              val sw = stock.technical.swing
              "Swing ${sw.score ?: "N/A"} (${sw.signal.label}) • Beli: ${sw.buyReasons.firstOrNull() ?: "N/A"} • Jual: TP1 ${sw.target1?.toLong() ?: "N/A"} / SL ${sw.stopLoss?.toLong() ?: "N/A"}"
            }
            ScreenerMode.ACCUMULATION -> "Skor Akumulasi ${stock.technical.accumulationScore}: " +
              stock.technical.accumulationReasons.joinToString(" • ")
            ScreenerMode.BANDAR_ACCUMULATION -> {
              val fl = stock.technical.institutionalFlow
              val cmf = fl.cmf20?.let { com.example.ui.components.Formatters.number2(it) } ?: com.example.ui.components.Formatters.NA
              val mfi = fl.mfi14?.let { com.example.ui.components.Formatters.number1(it) } ?: com.example.ui.components.Formatters.NA
              val ud = fl.upDownVolumeRatio?.let { "${com.example.ui.components.Formatters.number2(it)}x" } ?: com.example.ui.components.Formatters.NA
              "Bandar ${fl.score} (${fl.label}) • CMF $cmf • MFI $mfi • Up/Dn $ud • ${fl.reasons.firstOrNull().orEmpty()}"
            }
            ScreenerMode.REBOUND -> "Skor Rebound ${stock.technical.reboundScore}: " +
              stock.technical.reboundReasons.joinToString(" • ")
            ScreenerMode.RANKING -> stock.technical.recommendationReasons.take(2).joinToString(" • ")
          }
          StockListCard(
            stock = stock,
            onClick = { onStockClick(stock.ticker) },
            onToggleWatchlist = { onToggleWatchlist(stock.ticker) },
            extraSubtitle = reasonText.takeIf { it.isNotBlank() }
          )
        }
      }
      item { Spacer(Modifier.height(16.dp)) }
    }
  }
}
