package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Candle
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.CompanyProfile
import com.example.domain.model.NewsItem
import com.example.domain.model.RelativeStrengthResult
import com.example.domain.model.StockOverview
import com.example.domain.model.StrategyAnalysis
import com.example.domain.model.StrategySignal
import com.example.domain.technical.SupportResistanceCalculator
import com.example.domain.technical.TechnicalCalculator
import com.example.ui.components.CandlestickChart
import com.example.ui.components.Formatters
import com.example.ui.components.FreshnessBadge
import com.example.ui.components.IndexTagChip
import com.example.ui.components.MacdSubChart
import com.example.ui.components.RecommendationBadge
import com.example.ui.components.RelativeStrengthChart
import com.example.ui.components.RsiSubChart
import com.example.ui.components.ScorePill
import com.example.ui.components.openStockbit
import com.example.ui.components.stockbitUrl
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.MonoNumberStyle
import com.example.ui.viewmodel.ChartTimeframeState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockDetailScreen(
  ticker: String,
  stock: StockOverview?,
  candles: List<Candle>,
  relativeStrength: RelativeStrengthResult,
  profile: CompanyProfile?,
  news: List<NewsItem>,
  statusMessage: String?,
  onBack: () -> Unit,
  onRefresh: () -> Unit,
  onToggleWatchlist: () -> Unit,
  onOpenCalculator: (StockOverview, StrategyAnalysis) -> Unit,
  onLogToJournal: (StockOverview, StrategyAnalysis) -> Unit,
  onOpenAi: (String) -> Unit = {},
  onOpenVirtualTrade: (String) -> Unit = {},
  chartTimeframeState: ChartTimeframeState = ChartTimeframeState(),
  onLoadChartTimeframe: (ChartTimeframe) -> Unit = {},
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  val context = LocalContext.current

  var selectedTimeframe by remember(ticker) { mutableStateOf(ChartTimeframe.M6) }
  var showSr by remember { mutableStateOf(true) }
  var showMa20 by remember { mutableStateOf(true) }
  var showMa50 by remember { mutableStateOf(true) }
  var showMa200 by remember { mutableStateOf(false) }
  var showBb by remember { mutableStateOf(true) }
  var showVwap by remember { mutableStateOf(false) }
  var showLevels by remember { mutableStateOf(true) }

  LaunchedEffect(ticker) {
    if (candles.isEmpty() || news.isEmpty()) {
      onRefresh()
    }
  }

  LaunchedEffect(ticker, selectedTimeframe) {
    if (selectedTimeframe != ChartTimeframe.M6) {
      onLoadChartTimeframe(selectedTimeframe)
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(cs.background)
      .testTag("stock_detail_screen")
  ) {
    TopAppBar(
      colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.background),
      navigationIcon = {
        IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
        }
      },
      title = {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = ticker,
            style = MonoNumberStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold)
          )
          if (stock?.isJii70 == true) IndexTagChip("JII70", highlighted = true)
          if (stock?.isIssi == true) IndexTagChip("ISSI")
        }
      },
      actions = {
        IconButton(onClick = onRefresh, modifier = Modifier.testTag("detail_refresh_button")) {
          Icon(Icons.Rounded.Refresh, contentDescription = "Perbarui data $ticker")
        }
        IconButton(onClick = onToggleWatchlist, modifier = Modifier.testTag("detail_watchlist_button")) {
          Icon(
            imageVector = if (stock?.isWatchlist == true) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
            contentDescription = "Toggle watchlist",
            tint = if (stock?.isWatchlist == true) cs.primary else cs.onBackground
          )
        }
      }
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      if (!statusMessage.isNullOrBlank()) {
        item {
          Surface(
            color = cs.surfaceVariant,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = statusMessage,
              style = MaterialTheme.typography.bodySmall,
              color = cs.onSurface,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
          }
        }
      }

      // Price Hero Section
      if (stock != null) {
        item {
          val tech = stock.technical
          val chgColor = when {
            stock.changePercent == null -> mc.mutedText
            stock.changePercent >= 0 -> mc.bullish
            else -> mc.bearish
          }
          Surface(
            color = cs.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, mc.cardBorder),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text(
                text = stock.name,
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurface
              )
              Text(
                text = "${stock.sector} • Sumber: ${stock.dataSource ?: Formatters.NA}",
                style = MaterialTheme.typography.bodySmall,
                color = mc.mutedText
              )
              Spacer(Modifier.height(10.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column {
                  Text(
                    text = Formatters.rupiah(stock.price, withPrefix = true),
                    style = MonoNumberStyle.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                  )
                  Text(
                    text = "${Formatters.rupiah(stock.changeAmount)} (${Formatters.percent(stock.changePercent)})",
                    style = MonoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    color = chgColor
                  )
                }
                ScorePill(score = tech.technicalScore)
              }
              Spacer(Modifier.height(10.dp))
              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                RecommendationBadge(tech.recommendation)
                FreshnessBadge(stock.freshness)
              }
              Spacer(Modifier.height(10.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                DetailMiniStat("Open", Formatters.rupiah(stock.open))
                DetailMiniStat("High", Formatters.rupiah(stock.high))
                DetailMiniStat("Low", Formatters.rupiah(stock.low))
                DetailMiniStat("Prev", Formatters.rupiah(stock.previousClose))
                DetailMiniStat("Vol", Formatters.volumeCompact(stock.volume))
              }
              Spacer(Modifier.height(6.dp))
              Text(
                text = "Waktu data terakhir: ${Formatters.dateTime(stock.marketTimeMs ?: stock.lastUpdatedMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = mc.mutedText
              )
              Spacer(Modifier.height(10.dp))
              OutlinedButton(
                onClick = { openStockbit(context, stock.ticker) },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("detail_open_stockbit_button"),
                shape = RoundedCornerShape(12.dp)
              ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Buka ${stock.ticker} di Stockbit")
              }
            }
          }
        }

        // Stacked Technical Charts Card: Candlestick -> RSI (14) -> MACD (12, 26, 9)
        item {
          val activeKey = "${ticker.uppercase()}|${selectedTimeframe.name}"
          val matchesTimeframe = chartTimeframeState.key == activeKey
          val displayCandles = remember(selectedTimeframe, candles, chartTimeframeState.key, chartTimeframeState.candles) {
            if (selectedTimeframe == ChartTimeframe.M6) {
              candles.takeLast(130)
            } else if (matchesTimeframe) {
              chartTimeframeState.candles
            } else {
              emptyList()
            }
          }
          val isTimeframeLoading = selectedTimeframe != ChartTimeframe.M6 &&
            (!matchesTimeframe || chartTimeframeState.isLoading) &&
            displayCandles.isEmpty()
          val timeframeError = if (selectedTimeframe != ChartTimeframe.M6 && matchesTimeframe) {
            chartTimeframeState.error
          } else {
            null
          }
          val displayTech = remember(selectedTimeframe, stock.technical, displayCandles) {
            if (selectedTimeframe == ChartTimeframe.M6) {
              stock.technical
            } else {
              TechnicalCalculator.analyze(displayCandles)
            }
          }
          val srLevels = remember(displayCandles) {
            SupportResistanceCalculator.calculate(displayCandles)
          }

          Surface(
            color = cs.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, mc.cardBorder),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("stacked_charts_card")
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Chart Candlestick • RSI • MACD",
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface
                  )
                  Text(
                    text = "Periode ${selectedTimeframe.fullTitle} • ${if (selectedTimeframe.isIntraday) "Intraday (${selectedTimeframe.interval})" else "Interval ${selectedTimeframe.interval}"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = mc.mutedText
                  )
                }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  if (selectedTimeframe != ChartTimeframe.M6 && matchesTimeframe && chartTimeframeState.isLoading) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(14.dp),
                      strokeWidth = 2.dp,
                      color = cs.primary
                    )
                  }
                  Text(
                    text = "${displayCandles.size} candle",
                    style = MaterialTheme.typography.labelSmall,
                    color = mc.mutedText
                  )
                }
              }

              // Timeframe selector row: 1H, 1M, 1B, 6B, 1T, 2T, 3T
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState())
                  .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                ChartTimeframe.entries.forEach { tf ->
                  FilterChip(
                    selected = selectedTimeframe == tf,
                    onClick = { selectedTimeframe = tf },
                    label = {
                      Text(
                        text = tf.label,
                        fontWeight = if (selectedTimeframe == tf) FontWeight.Bold else FontWeight.Medium
                      )
                    },
                    modifier = Modifier.testTag("timeframe_chip_${tf.name.lowercase()}")
                  )
                }
              }

              // Overlay indicator chips row (S/R enabled by default)
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState())
                  .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                FilterChip(
                  selected = showSr,
                  onClick = { showSr = !showSr },
                  label = { Text("S/R") },
                  modifier = Modifier.testTag("overlay_chip_sr")
                )
                FilterChip(selected = showMa20, onClick = { showMa20 = !showMa20 }, label = { Text("MA20") })
                FilterChip(selected = showMa50, onClick = { showMa50 = !showMa50 }, label = { Text("MA50") })
                FilterChip(selected = showMa200, onClick = { showMa200 = !showMa200 }, label = { Text("MA200") })
                FilterChip(selected = showBb, onClick = { showBb = !showBb }, label = { Text("BB") })
                FilterChip(selected = showVwap, onClick = { showVwap = !showVwap }, label = { Text("VWAP") })
                FilterChip(selected = showLevels, onClick = { showLevels = !showLevels }, label = { Text("Entry/TP/SL") })
              }

              if (!timeframeError.isNullOrBlank()) {
                Surface(
                  color = cs.error.copy(alpha = 0.14f),
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                ) {
                  Text(
                    text = timeframeError,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.error,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                  )
                }
              }

              if (isTimeframeLoading) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(256.dp)
                    .background(cs.surfaceVariant.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                  contentAlignment = Alignment.Center
                ) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(28.dp),
                      strokeWidth = 2.5.dp,
                      color = cs.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                      text = "Memuat chart ${selectedTimeframe.fullTitle}...",
                      style = MaterialTheme.typography.bodySmall,
                      color = mc.mutedText
                    )
                  }
                }
              } else {
                CandlestickChart(
                  candles = displayCandles,
                  technical = displayTech,
                  showMa20 = showMa20,
                  showMa50 = showMa50,
                  showMa200 = showMa200,
                  showBollinger = showBb,
                  showVwap = showVwap,
                  showTradeLevels = showLevels && selectedTimeframe == ChartTimeframe.M6,
                  timeframe = selectedTimeframe,
                  showSupportResistance = showSr,
                  supportResistance = srLevels
                )
              }

              if (displayTech.rsiSeries.count { it != null } >= 5) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = mc.cardBorder.copy(alpha = 0.7f))
                Spacer(Modifier.height(8.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "RSI (14)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurface
                  )
                  Text(
                    text = Formatters.number2(displayTech.rsi14),
                    style = MonoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    color = when {
                      (displayTech.rsi14 ?: 50.0) >= 70.0 -> mc.candleDown
                      (displayTech.rsi14 ?: 50.0) <= 30.0 -> mc.candleUp
                      else -> cs.onSurface
                    }
                  )
                }
                Spacer(Modifier.height(4.dp))
                RsiSubChart(displayTech.rsiSeries)
              }

              if (displayTech.macdLineSeries.count { it != null } >= 5) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = mc.cardBorder.copy(alpha = 0.7f))
                Spacer(Modifier.height(8.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "MACD (12, 26, 9)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurface
                  )
                  val hist = displayTech.macdHistogram
                  Text(
                    text = "L:${Formatters.number2(displayTech.macdLine)} • S:${Formatters.number2(displayTech.macdSignal)} • H:${Formatters.number2(hist)}",
                    style = MonoNumberStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                    color = if ((hist ?: 0.0) >= 0.0) mc.candleUp else mc.candleDown
                  )
                }
                Spacer(Modifier.height(4.dp))
                MacdSubChart(displayTech.macdLineSeries, displayTech.macdSignalSeries, displayTech.macdHistSeries)
              }
            }
          }
        }

        // Interactive Daytrade & Swing Strategy Card (Entry / TP1 / TP2 / SL / Alasan Beli & Jual)
        item {
          val tech = stock.technical
          var selectedStrategyTab by remember { mutableStateOf(0) } // 0 = Daytrade, 1 = Swing
          val plan = if (selectedStrategyTab == 0) tech.daytrade else tech.swing
          val sigColor = when (plan.signal) {
            StrategySignal.BUY -> mc.bullish
            StrategySignal.WATCH -> mc.warning
            StrategySignal.SELL -> mc.bearish
            StrategySignal.UNAVAILABLE -> mc.mutedText
          }

          Surface(
            color = cs.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, mc.cardBorder),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("strategy_plan_card")
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Strategi Daytrade & Swing",
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface
                  )
                  Text(
                    text = "Horizon: ${plan.horizonLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = mc.mutedText
                  )
                }
                Surface(
                  color = sigColor.copy(alpha = 0.16f),
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(1.dp, sigColor.copy(alpha = 0.45f))
                ) {
                  Text(
                    text = "${plan.signal.label} • ${plan.score ?: Formatters.NA}",
                    style = MonoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    color = sigColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                  )
                }
              }

              Spacer(Modifier.height(10.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                  selected = selectedStrategyTab == 0,
                  onClick = { selectedStrategyTab = 0 },
                  label = { Text("Daytrade (${tech.daytrade.score ?: "N/A"})") },
                  modifier = Modifier.testTag("detail_strategy_daytrade")
                )
                FilterChip(
                  selected = selectedStrategyTab == 1,
                  onClick = { selectedStrategyTab = 1 },
                  label = { Text("Swing (${tech.swing.score ?: "N/A"})") },
                  modifier = Modifier.testTag("detail_strategy_swing")
                )
              }

              Spacer(Modifier.height(10.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                PlanBox("Entry", Formatters.rupiah(plan.entryPrice), mc.info, Modifier.weight(1f))
                PlanBox("TP 1", Formatters.rupiah(plan.target1), mc.bullish, Modifier.weight(1f))
                PlanBox("TP 2", Formatters.rupiah(plan.target2), mc.bullish, Modifier.weight(1f))
                PlanBox("Stop Loss", Formatters.rupiah(plan.stopLoss), mc.bearish, Modifier.weight(1f))
              }
              Spacer(Modifier.height(8.dp))
              if (selectedStrategyTab == 0) {
                Text(
                  text = "Pivot PP: ${Formatters.rupiah(plan.pivotPoint)}  •  R1: ${Formatters.rupiah(plan.resistance1)}  •  S1: ${Formatters.rupiah(plan.support1)}  •  ATR%: ${Formatters.percent(plan.atrPct, signed = false)}",
                  style = MonoNumberStyle.copy(fontSize = 11.sp),
                  color = mc.mutedText
                )
              } else {
                Text(
                  text = "ADX(14): ${Formatters.number1(tech.adx14)}  •  +DI: ${Formatters.number1(tech.plusDi14)}  •  -DI: ${Formatters.number1(tech.minusDi14)}  •  EMA21: ${Formatters.rupiah(tech.ema21)}",
                  style = MonoNumberStyle.copy(fontSize = 11.sp),
                  color = mc.mutedText
                )
              }
              Text(
                text = "Risk / Reward (TP1): ${plan.riskRewardRatio?.let { "1 : ${Formatters.number2(it)}" } ?: Formatters.NA}  •  Skor Umum: ${tech.technicalScore ?: Formatters.NA}",
                style = MonoNumberStyle.copy(fontSize = 11.sp),
                color = mc.mutedText
              )

              Spacer(Modifier.height(10.dp))
              Surface(
                color = mc.bullish.copy(alpha = 0.08f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, mc.bullish.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Text(
                    text = "Alasan Beli (${plan.strategyName})",
                    style = MaterialTheme.typography.labelLarge,
                    color = mc.bullish,
                    fontWeight = FontWeight.Bold
                  )
                  Spacer(Modifier.height(4.dp))
                  plan.buyReasons.forEach { reason ->
                    Text(
                      text = "✓ $reason",
                      style = MaterialTheme.typography.bodySmall,
                      color = cs.onSurface,
                      modifier = Modifier.padding(vertical = 1.5.dp)
                    )
                  }
                }
              }

              Spacer(Modifier.height(8.dp))
              Surface(
                color = mc.bearish.copy(alpha = 0.08f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, mc.bearish.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Text(
                    text = "Alasan Jual / Exit (${plan.strategyName})",
                    style = MaterialTheme.typography.labelLarge,
                    color = mc.bearish,
                    fontWeight = FontWeight.Bold
                  )
                  Spacer(Modifier.height(4.dp))
                  plan.sellReasons.forEach { reason ->
                    Text(
                      text = "• $reason",
                      style = MaterialTheme.typography.bodySmall,
                      color = cs.onSurface,
                      modifier = Modifier.padding(vertical = 1.5.dp)
                    )
                  }
                }
              }

              Spacer(Modifier.height(12.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Button(
                  onClick = { onOpenCalculator(stock, plan) },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("open_calc_from_detail_button"),
                  shape = RoundedCornerShape(12.dp)
                ) {
                  Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Kalkulator")
                }
                OutlinedButton(
                  onClick = { onLogToJournal(stock, plan) },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("log_journal_from_detail_button"),
                  shape = RoundedCornerShape(12.dp)
                ) {
                  Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Catat Jurnal")
                }
              }
              Spacer(Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                OutlinedButton(
                  onClick = { onOpenAi(stock.ticker) },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("open_ai_from_detail_button"),
                  shape = RoundedCornerShape(12.dp)
                ) {
                  Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Analisa AI")
                }
                Button(
                  onClick = { onOpenVirtualTrade(stock.ticker) },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("open_virtual_from_detail_button"),
                  shape = RoundedCornerShape(12.dp)
                ) {
                  Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Paper Trade")
                }
              }
            }
          }
        }

        // Institutional / Bandar Volume Flow Card (OHLCV Proxy)
        item {
          val flow = stock.technical.institutionalFlow
          val flowColor = when {
            flow.isBandarAccumulation -> mc.bullish
            flow.label == "Distribusi" -> mc.bearish
            else -> mc.mutedText
          }
          Surface(
            color = cs.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, mc.cardBorder),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("institutional_flow_card")
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Arus Volume Bandar / Institusi",
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface
                  )
                  Text(
                    text = "Proxy OHLCV murni (bukan data broker summary)",
                    style = MaterialTheme.typography.labelSmall,
                    color = mc.mutedText
                  )
                }
                Surface(
                  color = flowColor.copy(alpha = 0.16f),
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(1.dp, flowColor.copy(alpha = 0.45f))
                ) {
                  Text(
                    text = "${flow.label} • ${flow.score}",
                    style = MonoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    color = flowColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                  )
                }
              }
              Spacer(Modifier.height(10.dp))
              IndicatorRow(
                "CMF (20H)",
                Formatters.number2(flow.cmf20),
                "MFI (14H)",
                Formatters.number1(flow.mfi14)
              )
              IndicatorRow(
                "Tren OBV (20H)",
                Formatters.percent(flow.obvChange20Pct),
                "Rasio Vol Naik/Turun",
                flow.upDownVolumeRatio?.let { "${Formatters.number2(it)}x" } ?: Formatters.NA
              )
              IndicatorRow(
                "Lonjakan 5H vs 15H",
                flow.vol5vs15Ratio?.let { "${Formatters.number2(it)}x" } ?: Formatters.NA,
                "Likuiditas Harian",
                flow.avgDailyValue?.let { Formatters.rupiah(it, withPrefix = true) } ?: Formatters.NA
              )
              if (flow.reasons.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                flow.reasons.forEach { reason ->
                  Text(
                    text = "• $reason",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurface,
                    modifier = Modifier.padding(vertical = 1.5.dp)
                  )
                }
              }
            }
          }
        }

        // Full Technical Indicators Grid
        item {
          val tech = stock.technical
          Surface(
            color = cs.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, mc.cardBorder),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text(
                text = "Indikator Teknikal Lengkap",
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurface
              )
              Spacer(Modifier.height(10.dp))
              IndicatorRow("EMA 9", Formatters.rupiah(tech.ema9), "EMA 21", Formatters.rupiah(tech.ema21))
              IndicatorRow("MA 20", Formatters.rupiah(tech.ma20), "MA 50", Formatters.rupiah(tech.ma50))
              IndicatorRow("MA 200", Formatters.rupiah(tech.ma200), "VWAP (20H)", Formatters.rupiah(tech.vwap20))
              IndicatorRow("RSI (14)", Formatters.number2(tech.rsi14), "ADX (14)", Formatters.number1(tech.adx14))
              IndicatorRow("ATR (14)", Formatters.number2(tech.atr14), "Rel. Volume", Formatters.relativeVolume(tech.relativeVolume))
              IndicatorRow("MACD Line", Formatters.number2(tech.macdLine), "MACD Signal", Formatters.number2(tech.macdSignal))
              IndicatorRow("BB Upper", Formatters.rupiah(tech.bbUpper), "BB Lower", Formatters.rupiah(tech.bbLower))
              IndicatorRow("BB Width", Formatters.percent(tech.bbBandwidthPct, signed = false), "+DI / -DI", "${Formatters.number1(tech.plusDi14)} / ${Formatters.number1(tech.minusDi14)}")
            }
          }
        }

        // Relative Strength vs IHSG Chart
        item {
          Surface(
            color = cs.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, mc.cardBorder),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "Relative Strength vs IHSG",
                  style = MaterialTheme.typography.titleMedium,
                  color = cs.onSurface
                )
                relativeStrength.alphaPct?.let { alpha ->
                  val color = if (alpha >= 0) mc.bullish else mc.bearish
                  Text(
                    text = "Alpha ${Formatters.percent(alpha)}",
                    style = MonoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    color = color
                  )
                }
              }
              Spacer(Modifier.height(10.dp))
              RelativeStrengthChart(ticker = ticker, rs = relativeStrength)
            }
          }
        }

        // Company Profile
        item {
          Surface(
            color = cs.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, mc.cardBorder),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text(
                text = "Profil Perusahaan",
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurface
              )
              Spacer(Modifier.height(8.dp))
              IndicatorRow("Emiten", profile?.name ?: stock.name, "Bursa", profile?.exchange ?: stock.exchangeName ?: "IDX")
              IndicatorRow("Sektor", profile?.sector ?: stock.sector, "Industri", profile?.industry ?: Formatters.NA)
              IndicatorRow(
                "52W High",
                Formatters.rupiah(profile?.fiftyTwoWeekHigh),
                "52W Low",
                Formatters.rupiah(profile?.fiftyTwoWeekLow)
              )
            }
          }
        }

        // Multi-source News Section
        item {
          val publishers = remember(news) {
            listOf("Semua") + news.map { it.publisher }.distinct().sorted()
          }
          var selectedPublisher by remember(news) { mutableStateOf("Semua") }
          val filteredNews = remember(news, selectedPublisher) {
            if (selectedPublisher == "Semua") news else news.filter { it.publisher == selectedPublisher }
          }

          Surface(
            color = cs.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, mc.cardBorder),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Berita Emiten Multi-Sumber",
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface
                  )
                  Text(
                    text = "${news.size} artikel • Yahoo Finance, Google News ID & media pasar modal",
                    style = MaterialTheme.typography.labelSmall,
                    color = mc.mutedText
                  )
                }
                IconButton(onClick = onRefresh) {
                  Icon(Icons.Rounded.Refresh, contentDescription = "Muat ulang berita", tint = cs.primary, modifier = Modifier.size(20.dp))
                }
              }

              // Quick official portal links for this exact stock
              Spacer(Modifier.height(6.dp))
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                val portals = listOf(
                  "Stockbit" to stockbitUrl(ticker),
                  "IDX / BEI" to "https://www.idx.co.id/id/perusahaan-tercatat/profil-perusahaan-tercatat/$ticker",
                  "Kontan" to "https://investasi.kontan.co.id/search/?search=$ticker",
                  "CNBC ID" to "https://www.cnbcindonesia.com/search?query=$ticker",
                  "Bisnis" to "https://search.bisnis.com/?q=$ticker",
                  "Yahoo" to "https://finance.yahoo.com/quote/$ticker.JK/news"
                )
                portals.forEach { (label, url) ->
                  FilterChip(
                    selected = false,
                    onClick = {
                      runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                      }
                    },
                    label = { Text(label) }
                  )
                }
              }

              // Source filter chips when articles come from multiple publishers
              if (publishers.size > 2) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 4.dp),
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  publishers.forEach { pub ->
                    FilterChip(
                      selected = selectedPublisher == pub,
                      onClick = { selectedPublisher = pub },
                      label = { Text(pub, maxLines = 1) }
                    )
                  }
                }
              }

              Spacer(Modifier.height(8.dp))
              if (filteredNews.isEmpty()) {
                Text(
                  text = "Belum ada berita tersedia untuk $ticker (N/A). Tekan tombol muat ulang di atas atau buka portal resmi BEI / Kontan / CNBC ID.",
                  style = MaterialTheme.typography.bodySmall,
                  color = mc.mutedText
                )
              } else {
                filteredNews.forEachIndexed { idx, item ->
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(8.dp))
                      .clickable(enabled = item.url.startsWith("http")) {
                        runCatching {
                          context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url)))
                        }
                      }
                      .padding(vertical = 8.dp)
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.Top
                    ) {
                      Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurface,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                      )
                      if (item.url.startsWith("http")) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                          imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                          contentDescription = "Buka berita",
                          tint = cs.primary,
                          modifier = Modifier.size(16.dp)
                        )
                      }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Surface(
                        color = cs.primaryContainer,
                        shape = RoundedCornerShape(5.dp)
                      ) {
                        Text(
                          text = item.publisher,
                          style = MaterialTheme.typography.labelSmall,
                          color = cs.onPrimaryContainer,
                          fontWeight = FontWeight.SemiBold,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                      }
                      Text(
                        text = Formatters.dateTime(item.publishedAtMs.takeIf { it > 0L }),
                        style = MaterialTheme.typography.labelSmall,
                        color = mc.mutedText
                      )
                    }
                  }
                  if (idx < filteredNews.lastIndex) {
                    HorizontalDivider(color = mc.cardBorder)
                  }
                }
              }
            }
          }
        }
      } else {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(32.dp),
            contentAlignment = Alignment.Center
          ) {
            Text("Emiten $ticker tidak ditemukan di database lokal.", color = mc.mutedText)
          }
        }
      }

      item { Spacer(Modifier.height(24.dp)) }
    }
  }
}

@Composable
private fun DetailMiniStat(label: String, value: String) {
  Column {
    Text(label, style = MaterialTheme.typography.labelSmall, color = LocalMarketColors.current.mutedText)
    Text(value, style = MonoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
  }
}

@Composable
private fun PlanBox(
  label: String,
  value: String,
  accent: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = accent.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
  ) {
    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
      Text(value, style = MonoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
    }
  }
}

@Composable
private fun IndicatorRow(l1: String, v1: String, l2: String, v2: String) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 5.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(l1, style = MaterialTheme.typography.labelSmall, color = LocalMarketColors.current.mutedText)
      Text(v1, style = MonoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(l2, style = MaterialTheme.typography.labelSmall, color = LocalMarketColors.current.mutedText)
      Text(v2, style = MonoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
    }
  }
}
