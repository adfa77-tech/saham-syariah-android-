package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.StockOverview
import com.example.domain.model.UniverseFilter
import com.example.ui.components.Formatters
import com.example.ui.components.FreshnessBadge
import com.example.ui.components.IndexTagChip
import com.example.ui.components.RecommendationBadge
import com.example.ui.components.StockbitLinkChip
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.MonoNumberStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoversScreen(
  stocks: List<StockOverview>,
  universeFilter: UniverseFilter,
  isSyncing: Boolean,
  onUniverseChange: (UniverseFilter) -> Unit,
  onRefresh: () -> Unit,
  onStockClick: (String) -> Unit,
  onBack: () -> Unit,
  initialTab: Int = 0,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) }

  val universeStocks = remember(stocks, universeFilter) {
    stocks.filter { s ->
      when (universeFilter) {
        UniverseFilter.JII70 -> s.isJii70
        UniverseFilter.ISSI -> s.isIssi
        UniverseFilter.ALL -> true
      }
    }
  }

  val withPrice = remember(universeStocks) {
    universeStocks.filter { it.price != null && it.changePercent != null }
  }

  val gainers = remember(withPrice) {
    withPrice.filter { (it.changePercent ?: 0.0) > 0.0 }
      .sortedByDescending { it.changePercent ?: Double.NEGATIVE_INFINITY }
  }
  val losers = remember(withPrice) {
    withPrice.filter { (it.changePercent ?: 0.0) < 0.0 }
      .sortedBy { it.changePercent ?: Double.POSITIVE_INFINITY }
  }
  val flatCount = remember(withPrice) {
    withPrice.count { (it.changePercent ?: 0.0) == 0.0 }
  }
  val topVolume = remember(universeStocks) {
    universeStocks.filter { (it.volume ?: 0L) > 0L }
      .sortedByDescending { it.volume ?: 0L }
  }

  val displayed = when (selectedTab) {
    0 -> gainers
    1 -> losers
    else -> topVolume
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(cs.background)
      .testTag("movers_screen")
  ) {
    TopAppBar(
      colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.background),
      navigationIcon = {
        IconButton(onClick = onBack, modifier = Modifier.testTag("movers_back_button")) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
        }
      },
      title = {
        Column {
          Text(
            text = "Top Gainer & Loser",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "${withPrice.size} emiten dengan data harga aktif",
            style = MaterialTheme.typography.labelSmall,
            color = mc.mutedText
          )
        }
      },
      actions = {
        IconButton(
          onClick = onRefresh,
          enabled = !isSyncing,
          modifier = Modifier.testTag("movers_refresh_button")
        ) {
          if (isSyncing) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = cs.primary)
          } else {
            Icon(Icons.Rounded.Refresh, contentDescription = "Perbarui harga", tint = cs.primary)
          }
        }
      }
    )

    // Universe chips
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      UniverseFilter.entries.forEach { u ->
        FilterChip(
          selected = universeFilter == u,
          onClick = { onUniverseChange(u) },
          label = { Text(u.label) }
        )
      }
    }

    // Market Breadth Summary Strip
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      val avgGain = gainers.takeIf { it.isNotEmpty() }?.mapNotNull { it.changePercent }?.average()
      val avgLoss = losers.takeIf { it.isNotEmpty() }?.mapNotNull { it.changePercent }?.average()
      BreadthBox(
        label = "Naik",
        count = "${gainers.size}",
        sub = avgGain?.let { Formatters.percent(it) } ?: Formatters.NA,
        accent = mc.bullish,
        modifier = Modifier.weight(1f)
      )
      BreadthBox(
        label = "Turun",
        count = "${losers.size}",
        sub = avgLoss?.let { Formatters.percent(it) } ?: Formatters.NA,
        accent = mc.bearish,
        modifier = Modifier.weight(1f)
      )
      BreadthBox(
        label = "Stagnan",
        count = "$flatCount",
        sub = "0,00%",
        accent = mc.mutedText,
        modifier = Modifier.weight(1f)
      )
    }

    // Tabs
    PrimaryTabRow(selectedTabIndex = selectedTab, containerColor = cs.background) {
      listOf("Top Gainer", "Top Loser", "Vol Tinggi").forEachIndexed { idx, label ->
        Tab(
          selected = selectedTab == idx,
          onClick = { selectedTab = idx },
          text = {
            Text(
              text = label,
              fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium
            )
          },
          modifier = Modifier.testTag("movers_tab_$idx")
        )
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      if (displayed.isEmpty()) {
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
                .padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Text(
                text = if (withPrice.isEmpty()) "Data harga belum dimuat (N/A)" else "Tidak ada saham pada kategori ini",
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurface
              )
              Spacer(Modifier.height(6.dp))
              Text(
                text = "Tekan perbarui untuk menarik harga terakhir langsung dari BEI / Yahoo Finance.",
                style = MaterialTheme.typography.bodySmall,
                color = mc.mutedText
              )
              Spacer(Modifier.height(12.dp))
              Button(onClick = onRefresh, enabled = !isSyncing) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Muat Harga Terbaru")
              }
            }
          }
        }
      } else {
        itemsIndexed(displayed, key = { _, item -> "mover_${selectedTab}_${item.ticker}" }) { index, stock ->
          MoverRankCard(
            rank = index + 1,
            stock = stock,
            onClick = { onStockClick(stock.ticker) }
          )
        }
      }
      item { Spacer(Modifier.height(16.dp)) }
    }
  }
}

@Composable
private fun BreadthBox(
  label: String,
  count: String,
  sub: String,
  accent: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = accent.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurface)
      Text(
        text = count,
        style = MonoNumberStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
        color = accent
      )
      Text(
        text = sub,
        style = MonoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
        color = accent
      )
    }
  }
}

@Composable
private fun MoverRankCard(
  rank: Int,
  stock: StockOverview,
  onClick: () -> Unit
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  val pct = stock.changePercent
  val isPos = (pct ?: 0.0) >= 0.0
  val color = when {
    pct == null -> mc.mutedText
    pct > 0 -> mc.bullish
    pct < 0 -> mc.bearish
    else -> mc.mutedText
  }
  val rankBg = when (rank) {
    1 -> GoldAccent.copy(alpha = 0.22f)
    2, 3 -> color.copy(alpha = 0.16f)
    else -> cs.surfaceVariant
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .testTag("mover_card_${stock.ticker}"),
    color = cs.surface,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, mc.cardBorder)
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .background(rankBg, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = "#$rank",
          style = MonoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
          color = cs.onSurface
        )
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
          Text(
            text = stock.ticker,
            style = MonoNumberStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
            color = cs.onSurface
          )
          if (stock.isJii70) IndexTagChip("JII70", highlighted = true)
        }
        Text(
          text = stock.name,
          style = MaterialTheme.typography.bodySmall,
          color = mc.mutedText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          RecommendationBadge(stock.technical.recommendation)
          FreshnessBadge(stock.freshness)
        }
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = Formatters.rupiah(stock.price, withPrefix = true),
          style = MonoNumberStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
          color = cs.onSurface
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = if (isPos) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp)
          )
          Spacer(Modifier.width(2.dp))
          Text(
            text = Formatters.percent(pct),
            style = MonoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
            color = color
          )
        }
        Text(
          text = "Vol ${Formatters.volumeCompact(stock.volume)}",
          style = MonoNumberStyle.copy(fontSize = 10.sp),
          color = mc.mutedText
        )
        StockbitLinkChip(ticker = stock.ticker)
      }
    }
  }
}
