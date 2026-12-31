package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppSettings
import com.example.domain.model.MarketIndexState
import com.example.domain.model.Recommendation
import com.example.domain.model.ScreenerMode
import com.example.domain.model.StockOverview
import com.example.domain.model.SyncProgress
import com.example.domain.model.UniverseFilter
import com.example.domain.glossary.StockGlossaryRepository
import com.example.domain.tips.TradingTipsRepository
import com.example.ui.components.Formatters
import com.example.ui.components.FreshnessBadge
import com.example.ui.components.GlowCard
import com.example.ui.components.RecommendationBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.SparklineChart
import com.example.ui.components.StockListCard
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.MonoNumberStyle

@Composable
fun DashboardScreen(
  stocks: List<StockOverview>,
  ihsg: MarketIndexState,
  syncProgress: SyncProgress,
  settings: AppSettings,
  searchQuery: String,
  universeFilter: UniverseFilter,
  onSearchChange: (String) -> Unit,
  onUniverseChange: (UniverseFilter) -> Unit,
  onStockClick: (String) -> Unit,
  onToggleWatchlist: (String) -> Unit,
  onSyncJii70: () -> Unit,
  onSyncIssiBatch: () -> Unit,
  onRefreshIhsg: () -> Unit,
  onOpenScanner: (ScreenerMode) -> Unit,
  onOpenMovers: (Int) -> Unit,
  onOpenAi: () -> Unit,
  onOpenNews: () -> Unit,
  onOpenVirtualTrading: () -> Unit,
  onOpenTips: () -> Unit = {},
  onOpenGlossary: () -> Unit = {},
  onDismissSyncMessage: () -> Unit,
  onToggleTheme: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current

  val jii70Count = remember(stocks) { stocks.count { it.isJii70 } }
  val issiCount = remember(stocks) { stocks.count { it.isIssi } }
  val issiPriceCount = remember(stocks) { stocks.count { it.isIssi && it.price != null } }
  val issiRecCount = remember(stocks) { stocks.count { it.isIssi && it.technical.technicalScore != null } }
  val loadedCount = remember(stocks) { stocks.count { it.price != null } }
  val accCount = remember(stocks) { stocks.count { it.technical.isAccumulationCandidate } }
  val rebCount = remember(stocks) { stocks.count { it.technical.isReboundCandidate } }
  val strongBuyCount = remember(stocks) {
    stocks.count { it.technical.recommendation == Recommendation.STRONG_BUY }
  }

  val topRanked = remember(stocks, universeFilter) {
    stocks.filter { stock ->
      val uMatch = when (universeFilter) {
        UniverseFilter.JII70 -> stock.isJii70
        UniverseFilter.ISSI -> stock.isIssi
        UniverseFilter.ALL -> true
      }
      uMatch && stock.technical.technicalScore != null
    }
      .sortedByDescending { it.technical.technicalScore }
      .take(10)
  }

  val filteredStocks = remember(stocks, searchQuery, universeFilter) {
    val q = searchQuery.trim()
    stocks.filter { stock ->
      val matchUniverse = when (universeFilter) {
        UniverseFilter.JII70 -> stock.isJii70
        UniverseFilter.ISSI -> stock.isIssi
        UniverseFilter.ALL -> true
      }
      val matchQuery = q.isEmpty() ||
        stock.ticker.contains(q, ignoreCase = true) ||
        stock.name.contains(q, ignoreCase = true) ||
        stock.sector.contains(q, ignoreCase = true)
      matchUniverse && matchQuery
    }.sortedWith(
      compareByDescending<StockOverview> { it.technical.technicalScore ?: -1 }
        .thenByDescending { it.price != null }
        .thenBy { it.ticker }
    )
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(cs.background)
      .testTag("dashboard_screen"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Top Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Sinyal Jual beli saham ISSI",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = cs.onBackground
          )
          Text(
            text = "Pembaruan: ${Formatters.dateTime(settings.lastSyncTimestampMs.takeIf { it > 0L })}",
            style = MaterialTheme.typography.bodySmall,
            color = mc.mutedText
          )
        }
        IconButton(onClick = onToggleTheme, modifier = Modifier.testTag("quick_theme_toggle")) {
          Icon(
            imageVector = if (settings.themeMode == com.example.domain.model.ThemeMode.LIGHT) {
              Icons.Rounded.DarkMode
            } else {
              Icons.Rounded.LightMode
            },
            contentDescription = "Ganti tema gelap/terang",
            tint = cs.onBackground
          )
        }
        IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("open_settings_button")) {
          Icon(
            imageVector = Icons.Rounded.Settings,
            contentDescription = "Setelan",
            tint = cs.onBackground
          )
        }
        IconButton(
          onClick = onSyncJii70,
          enabled = !syncProgress.isSyncing,
          modifier = Modifier.testTag("sync_jii70_button")
        ) {
          if (syncProgress.isSyncing) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              strokeWidth = 2.dp,
              color = cs.primary
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "Perbarui harga & rekomendasi semua saham ISSI",
              tint = cs.primary
            )
          }
        }
      }
    }

    // Sync progress bar & message
    item {
      AnimatedVisibility(visible = syncProgress.isSyncing || !syncProgress.message.isNullOrBlank() || !syncProgress.lastError.isNullOrBlank()) {
        Surface(
          color = if (!syncProgress.lastError.isNullOrBlank()) cs.error.copy(alpha = 0.14f) else cs.surfaceVariant,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(
            1.dp,
            if (!syncProgress.lastError.isNullOrBlank()) cs.error.copy(alpha = 0.4f) else mc.cardBorder
          ),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = syncProgress.lastError ?: syncProgress.message.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = if (!syncProgress.lastError.isNullOrBlank()) cs.error else cs.onSurface,
                modifier = Modifier.weight(1f)
              )
              if (!syncProgress.isSyncing) {
                IconButton(onClick = onDismissSyncMessage) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Tutup pesan",
                    tint = mc.mutedText,
                    modifier = Modifier.size(18.dp)
                  )
                }
              }
            }
            if (syncProgress.isSyncing && syncProgress.total > 0) {
              Spacer(Modifier.height(6.dp))
              LinearProgressIndicator(
                progress = { syncProgress.current.toFloat() / syncProgress.total.coerceAtLeast(1) },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp)
                  .clip(RoundedCornerShape(3.dp)),
                color = cs.primary,
                trackColor = cs.surface
              )
            }
          }
        }
      }
    }

    // IHSG Hero Card
    item {
      IhsgHeroCard(
        ihsg = ihsg,
        onRefresh = onRefreshIhsg
      )
    }

    // Market Breadth Stats Row
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        StatCard(
          label = "JII70",
          value = "$jii70Count",
          sub = "Universe",
          modifier = Modifier.weight(1f)
        )
        StatCard(
          label = "ISSI",
          value = "$issiCount",
          sub = "Universe",
          modifier = Modifier.weight(1f)
        )
        StatCard(
          label = "Dimuat",
          value = "$loadedCount",
          sub = "Live/Hist",
          modifier = Modifier.weight(1f),
          accent = if (loadedCount > 0) mc.bullish else mc.mutedText
        )
        StatCard(
          label = "SLB",
          value = "$strongBuyCount",
          sub = "Sangat Layak",
          modifier = Modifier.weight(1f),
          accent = if (strongBuyCount > 0) mc.bullish else mc.mutedText
        )
      }
    }

    // Quick Strategy & Scanner Entry Cards
    item {
      val daytradeCount = remember(stocks) {
        stocks.count { it.technical.daytrade.signal == com.example.domain.model.StrategySignal.BUY }
      }
      val swingCount = remember(stocks) {
        stocks.count { it.technical.swing.signal == com.example.domain.model.StrategySignal.BUY }
      }
      val bandarCount = remember(stocks) {
        stocks.count { it.isIssi && it.technical.institutionalFlow.isBandarAccumulation }
      }
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Highlighted Bandar / Institutional Volume Accumulation Filter Card
        GlowCard(
          onClick = { onOpenScanner(ScreenerMode.BANDAR_ACCUMULATION) },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("open_bandar_scanner"),
          shape = RoundedCornerShape(14.dp),
          containerColor = cs.primaryContainer.copy(alpha = 0.25f),
          baseBorderColor = cs.primary.copy(alpha = 0.55f),
          glowColor = cs.primary
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Icon(
              imageVector = Icons.Rounded.ShowChart,
              contentDescription = null,
              tint = cs.primary,
              modifier = Modifier.size(26.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Akumulasi Volume Bandar / Institusi (ISSI)",
                style = MaterialTheme.typography.titleSmall,
                color = cs.onSurface,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Filter proxy OHLCV: CMF20 • MFI14 • OBV • Up/Down Vol • RVol",
                style = MaterialTheme.typography.labelSmall,
                color = mc.mutedText
              )
            }
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = cs.primary.copy(alpha = 0.18f)
            ) {
              Text(
                text = "$bandarCount emiten",
                style = MonoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                color = cs.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
              )
            }
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          QuickScannerCard(
            title = "Daytrade",
            count = "$daytradeCount layak beli",
            subtitle = "Pivot • VWAP • RVol",
            accent = mc.bullish,
            onClick = { onOpenScanner(ScreenerMode.DAYTRADE) },
            modifier = Modifier.weight(1f).testTag("open_daytrade_scanner")
          )
          QuickScannerCard(
            title = "Swing",
            count = "$swingCount layak beli",
            subtitle = "EMA • ADX • MACD",
            accent = cs.primary,
            onClick = { onOpenScanner(ScreenerMode.SWING) },
            modifier = Modifier.weight(1f).testTag("open_swing_scanner")
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          QuickScannerCard(
            title = "Akumulasi",
            count = "$accCount kandidat",
            subtitle = "Pre-Breakout",
            accent = mc.warning,
            onClick = { onOpenScanner(ScreenerMode.ACCUMULATION) },
            modifier = Modifier.weight(1f).testTag("open_accumulation_scanner")
          )
          QuickScannerCard(
            title = "Rebound",
            count = "$rebCount kandidat",
            subtitle = "Oversold Pullback",
            accent = mc.info,
            onClick = { onOpenScanner(ScreenerMode.REBOUND) },
            modifier = Modifier.weight(1f).testTag("open_rebound_scanner")
          )
        }
        // Quick Feature Shortcuts: AI Analysis, Multi-Source News, Virtual Trading
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          FeatureShortcutCard(
            title = "Analisa AI",
            subtitle = "Tanpa Kuota",
            icon = Icons.Rounded.AutoAwesome,
            accent = cs.primary,
            onClick = onOpenAi,
            modifier = Modifier.weight(1f).testTag("open_ai_button")
          )
          FeatureShortcutCard(
            title = "Berita",
            subtitle = "Multi-Sumber",
            icon = Icons.Rounded.Newspaper,
            accent = mc.info,
            onClick = onOpenNews,
            modifier = Modifier.weight(1f).testTag("open_news_button")
          )
          FeatureShortcutCard(
            title = "Virtual Trade",
            subtitle = "Paper Portofolio",
            icon = Icons.Rounded.AccountBalanceWallet,
            accent = mc.bullish,
            onClick = onOpenVirtualTrading,
            modifier = Modifier.weight(1f).testTag("open_virtual_trading_button")
          )
        }
        // Highlighted Tips & Tricks Anti-Boncos Card (Daily & Swing + Simulation)
        GlowCard(
          onClick = onOpenTips,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("open_tips_anti_boncos_card"),
          shape = RoundedCornerShape(14.dp),
          containerColor = cs.surface,
          baseBorderColor = mc.glowAccent.copy(alpha = 0.55f),
          glowColor = mc.glowAccent
        ) {
          Box(
            modifier = Modifier.background(
              Brush.horizontalGradient(
                listOf(
                  mc.glowAccent.copy(alpha = 0.14f),
                  cs.surface
                )
              )
            )
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Surface(
                color = mc.glowAccent.copy(alpha = 0.18f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(40.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.School,
                    contentDescription = "Tips dan trik trading anti boncos",
                    tint = mc.glowAccent,
                    modifier = Modifier.size(22.dp)
                  )
                }
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Tips & Trik Anti Boncos (Harian & Swing)",
                  style = MaterialTheme.typography.titleSmall,
                  color = cs.onSurface,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "Rahasia trader sukses + contoh IDX & simulasi risiko",
                  style = MaterialTheme.typography.labelSmall,
                  color = mc.mutedText,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = mc.glowAccent.copy(alpha = 0.18f)
              ) {
                Text(
                  text = "${TradingTipsRepository.allTips.size} Prinsip",
                  style = MonoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                  color = cs.primary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
              }
            }
          }
        }
        // Highlighted Stock Glossary Card (Complete IDX, Technical, Fundamental & Syariah Terms)
        GlowCard(
          onClick = onOpenGlossary,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("open_glossary_card"),
          shape = RoundedCornerShape(14.dp),
          containerColor = cs.surface,
          baseBorderColor = mc.info.copy(alpha = 0.45f),
          glowColor = mc.info
        ) {
          Box(
            modifier = Modifier.background(
              Brush.horizontalGradient(
                listOf(
                  mc.info.copy(alpha = 0.12f),
                  cs.surface
                )
              )
            )
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Surface(
                color = mc.info.copy(alpha = 0.18f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(40.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = "Kamus istilah saham lengkap",
                    tint = mc.info,
                    modifier = Modifier.size(22.dp)
                  )
                }
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Kamus Istilah Saham Lengkap",
                  style = MaterialTheme.typography.titleSmall,
                  color = cs.onSurface,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "ARA, ARB, PER, PBV, MACD, HAKA, ISSI & rumus lengkap",
                  style = MaterialTheme.typography.labelSmall,
                  color = mc.mutedText,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = mc.info.copy(alpha = 0.18f)
              ) {
                Text(
                  text = "${StockGlossaryRepository.allTerms.size} Istilah",
                  style = MonoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                  color = mc.info,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
              }
            }
          }
        }
      }
    }

    // Top Gainer & Loser live preview card
    item {
      val topGainer = remember(stocks) {
        stocks.filter { (it.changePercent ?: 0.0) > 0.0 }.maxByOrNull { it.changePercent ?: Double.NEGATIVE_INFINITY }
      }
      val topLoser = remember(stocks) {
        stocks.filter { (it.changePercent ?: 0.0) < 0.0 }.minByOrNull { it.changePercent ?: Double.POSITIVE_INFINITY }
      }
      GlowCard(
        onClick = { onOpenMovers(0) },
        containerColor = cs.surface,
        shape = RoundedCornerShape(14.dp),
        baseBorderColor = mc.cardBorder,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("open_movers_card")
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Top Gainer & Loser",
              style = MaterialTheme.typography.titleSmall,
              color = cs.onSurface,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "Lihat Semua →",
              style = MaterialTheme.typography.labelMedium,
              color = cs.primary,
              fontWeight = FontWeight.SemiBold
            )
          }
          Spacer(Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Column(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(mc.bullish.copy(alpha = 0.12f))
                .clickable { onOpenMovers(0) }
                .padding(10.dp)
            ) {
              Text("Top Gainer", style = MaterialTheme.typography.labelSmall, color = cs.onSurface)
              Text(
                text = topGainer?.ticker ?: Formatters.NA,
                style = MonoNumberStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                color = mc.bullish
              )
              Text(
                text = topGainer?.let { "${Formatters.rupiah(it.price)} (${Formatters.percent(it.changePercent)})" } ?: "N/A",
                style = MonoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = mc.bullish,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            Column(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(mc.bearish.copy(alpha = 0.12f))
                .clickable { onOpenMovers(1) }
                .padding(10.dp)
            ) {
              Text("Top Loser", style = MaterialTheme.typography.labelSmall, color = cs.onSurface)
              Text(
                text = topLoser?.ticker ?: Formatters.NA,
                style = MonoNumberStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                color = mc.bearish
              )
              Text(
                text = topLoser?.let { "${Formatters.rupiah(it.price)} (${Formatters.percent(it.changePercent)})" } ?: "N/A",
                style = MonoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = mc.bearish,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }
    }

    // Honest no-data onboarding notice when no live market data fetched yet
    if (loadedCount == 0 && !syncProgress.isSyncing) {
      item {
        Surface(
          color = cs.secondaryContainer.copy(alpha = 0.45f),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, mc.info.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
          ) {
            Icon(
              imageVector = Icons.Rounded.Info,
              contentDescription = null,
              tint = mc.info,
              modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Data Harga Sedang Disinkronkan",
            style = MaterialTheme.typography.titleSmall,
            color = cs.onSurface,
            fontWeight = FontWeight.SemiBold
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = "Menghubungkan langsung ke BEI / Yahoo Finance untuk menampilkan harga & rekomendasi seluruh saham ISSI dan IHSG tanpa data simulasi.",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurface
          )
            }
          }
        }
      }
    }

    // Top Ranking Carousel
    if (topRanked.isNotEmpty()) {
      item {
        SectionHeader(
          title = "Ranking Skor Teknikal",
          subtitle = "Berdasarkan MA, RSI, MACD, VWAP, BB & Volume",
          action = {
            TextButton(onClick = { onOpenScanner(ScreenerMode.RANKING) }) {
              Text("Semua")
            }
          }
        )
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          items(topRanked, key = { "top_${it.ticker}" }) { stock ->
            GlowCard(
              onClick = { onStockClick(stock.ticker) },
              modifier = Modifier.width(156.dp),
              containerColor = cs.surface,
              shape = MaterialTheme.shapes.medium,
              baseBorderColor = mc.cardBorder
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = stock.ticker,
                    style = MonoNumberStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                  )
                  Text(
                    text = "${stock.technical.technicalScore ?: "N/A"}",
                    style = MonoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = mc.bullish
                  )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                  text = Formatters.rupiah(stock.price, withPrefix = true),
                  style = MonoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                  color = cs.onSurface
                )
                Text(
                  text = Formatters.percent(stock.changePercent),
                  style = MonoNumberStyle.copy(fontSize = 12.sp),
                  color = if ((stock.changePercent ?: 0.0) >= 0) mc.bullish else mc.bearish
                )
                Spacer(Modifier.height(6.dp))
                RecommendationBadge(stock.technical.recommendation)
              }
            }
          }
        }
      }
    }

    // Search & Universe Filter
    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchChange,
        placeholder = { Text("Cari kode, nama emiten, atau sektor...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchChange("") }) {
              Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = cs.surface,
          unfocusedContainerColor = cs.surface,
          focusedBorderColor = cs.primary,
          unfocusedBorderColor = mc.cardBorder
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("dashboard_search_input")
      )
      Spacer(Modifier.height(8.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        UniverseFilter.entries.forEach { filter ->
            val count = when (filter) {
              UniverseFilter.JII70 -> jii70Count
              UniverseFilter.ISSI -> issiCount
              UniverseFilter.ALL -> stocks.size
            }
            FilterChip(
              selected = universeFilter == filter,
              onClick = { onUniverseChange(filter) },
              label = { Text("${filter.label} ($count)", maxLines = 1) },
              modifier = Modifier.testTag("universe_chip_${filter.name.lowercase()}")
            )
          }
      }
      if (universeFilter == UniverseFilter.ISSI || universeFilter == UniverseFilter.ALL) {
        val missingIssi = (issiCount - issiRecCount).coerceAtLeast(0)
        Spacer(Modifier.height(6.dp))
        Surface(
          color = cs.surfaceVariant.copy(alpha = 0.65f),
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, mc.cardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "ISSI Harga: $issiPriceCount/$issiCount • Rekomendasi: $issiRecCount/$issiCount",
                style = MonoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = cs.onSurface
              )
              if (missingIssi > 0) {
                Text(
                  text = "$missingIssi saham belum memiliki rekomendasi teknikal lengkap",
                  style = MaterialTheme.typography.labelSmall,
                  color = mc.mutedText
                )
              }
            }
            if (missingIssi > 0) {
              TextButton(
                onClick = onSyncIssiBatch,
                enabled = !syncProgress.isSyncing,
                modifier = Modifier.testTag("sync_all_issi_button")
              ) {
                Icon(Icons.Rounded.AutoGraph, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (issiRecCount == 0) "Sync Semua" else "Lengkapi")
              }
            }
          }
        }
      }
    }

    // Stock List
    items(filteredStocks, key = { it.ticker }) { stock ->
      StockListCard(
        stock = stock,
        onClick = { onStockClick(stock.ticker) },
        onToggleWatchlist = { onToggleWatchlist(stock.ticker) }
      )
    }

    if (filteredStocks.isEmpty()) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = "Tidak ada emiten yang cocok dengan filter saat ini.",
            style = MaterialTheme.typography.bodyMedium,
            color = mc.mutedText
          )
        }
      }
    }

    item {
      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
private fun IhsgHeroCard(
  ihsg: MarketIndexState,
  onRefresh: () -> Unit
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  val isPos = (ihsg.changePercent ?: 0.0) >= 0.0
  val chgColor = when {
    ihsg.changePercent == null -> mc.mutedText
    isPos -> mc.bullish
    else -> mc.bearish
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("ihsg_hero_card"),
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, mc.cardBorder),
    color = cs.surface
  ) {
    Box(
      modifier = Modifier
        .background(
          Brush.linearGradient(
            listOf(
              cs.primaryContainer.copy(alpha = 0.28f),
              cs.surface
            )
          )
        )
        .padding(16.dp)
    ) {
      Column {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = "IHSG (^JKSE)",
                style = MaterialTheme.typography.titleSmall,
                color = mc.mutedText,
                fontWeight = FontWeight.SemiBold
              )
              FreshnessBadge(ihsg.freshness)
            }
            Spacer(Modifier.height(4.dp))
            Text(
              text = Formatters.indexPoints(ihsg.price),
              style = MonoNumberStyle.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
              color = cs.onSurface
            )
            Text(
              text = "${Formatters.number2(ihsg.changeAmount)} (${Formatters.percent(ihsg.changePercent)})",
              style = MonoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
              color = chgColor
            )
          }

          Column(horizontalAlignment = Alignment.End) {
            IconButton(
              onClick = onRefresh,
              modifier = Modifier.testTag("refresh_ihsg_button")
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Perbarui IHSG",
                tint = cs.primary,
                modifier = Modifier.size(20.dp)
              )
            }
            if (ihsg.candles.size >= 2) {
              SparklineChart(
                values = ihsg.candles.takeLast(60).map { it.close },
                isPositive = isPos,
                modifier = Modifier
                  .width(108.dp)
                  .height(44.dp)
              )
            }
          }
        }
        Spacer(Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = "O: ${Formatters.indexPoints(ihsg.open)}  H: ${Formatters.indexPoints(ihsg.high)}  L: ${Formatters.indexPoints(ihsg.low)}",
            style = MonoNumberStyle.copy(fontSize = 10.sp),
            color = mc.mutedText
          )
          Text(
            text = ihsg.source ?: Formatters.NA,
            style = MaterialTheme.typography.labelSmall,
            color = mc.mutedText
          )
        }
      }
    }
  }
}

@Composable
private fun StatCard(
  label: String,
  value: String,
  sub: String,
  modifier: Modifier = Modifier,
  accent: androidx.compose.ui.graphics.Color? = null
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = cs.surface,
    border = BorderStroke(1.dp, mc.cardBorder)
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.Start
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = mc.mutedText,
        maxLines = 1
      )
      Text(
        text = value,
        style = MonoNumberStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
        color = accent ?: cs.onSurface,
        maxLines = 1
      )
      Text(
        text = sub,
        style = MaterialTheme.typography.labelSmall,
        color = mc.mutedText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun QuickScannerCard(
  title: String,
  count: String,
  subtitle: String,
  accent: androidx.compose.ui.graphics.Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  GlowCard(
    onClick = onClick,
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    containerColor = accent.copy(alpha = 0.12f),
    baseBorderColor = accent.copy(alpha = 0.35f),
    glowColor = accent
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Icon(
        imageVector = Icons.Rounded.TrendingUp,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(22.dp)
      )
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = cs.onSurface,
          fontWeight = FontWeight.Bold
        )
        Text(
          text = count,
          style = MonoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
          color = accent
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = LocalMarketColors.current.mutedText
        )
      }
    }
  }
}

@Composable
private fun FeatureShortcutCard(
  title: String,
  subtitle: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  accent: androidx.compose.ui.graphics.Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  GlowCard(
    onClick = onClick,
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    containerColor = cs.surface,
    baseBorderColor = accent.copy(alpha = 0.45f),
    glowColor = accent
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = accent,
        modifier = Modifier.size(22.dp)
      )
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = cs.onSurface,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = LocalMarketColors.current.mutedText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}
