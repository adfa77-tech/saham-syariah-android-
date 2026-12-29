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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppSettings
import com.example.data.local.VirtualAccountEntity
import com.example.data.local.VirtualOrderEntity
import com.example.data.local.VirtualPositionEntity
import com.example.domain.model.StockOverview
import com.example.domain.trading.VirtualTradingEngine
import com.example.ui.components.Formatters
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.MonoNumberStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VirtualTradingScreen(
  account: VirtualAccountEntity?,
  positions: List<VirtualPositionEntity>,
  orders: List<VirtualOrderEntity>,
  stocks: List<StockOverview>,
  settings: AppSettings,
  statusMessage: String?,
  initialTicker: String?,
  onBuy: (ticker: String, price: Double, lots: Long, feePct: Double, notes: String) -> Unit,
  onSell: (ticker: String, price: Double, lots: Long, feePct: Double, notes: String) -> Unit,
  onResetAccount: (Double) -> Unit,
  onClearMessage: () -> Unit,
  onStockClick: (String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current

  var selectedTab by remember { mutableIntStateOf(if (!initialTicker.isNullOrBlank()) 1 else 0) }
  var orderSide by remember { mutableStateOf("BUY") }
  var orderTicker by remember { mutableStateOf(initialTicker?.uppercase().orEmpty()) }
  var orderPriceText by remember { mutableStateOf("") }
  var orderLotsText by remember { mutableStateOf("10") }
  var orderNotes by remember { mutableStateOf("") }
  var showTickerPicker by remember { mutableStateOf(false) }
  var tickerSearch by remember { mutableStateOf("") }
  var showResetDialog by remember { mutableStateOf(false) }

  val priceMap = remember(stocks) { stocks.associate { it.ticker to it.price } }
  val initialCash = account?.initialCash ?: VirtualTradingEngine.DEFAULT_INITIAL_CASH
  val cashBalance = account?.cashBalance ?: VirtualTradingEngine.DEFAULT_INITIAL_CASH
  val realizedTotal = remember(orders) { orders.mapNotNull { it.realizedPnl }.sum() }

  val summary = remember(initialCash, cashBalance, positions, priceMap, realizedTotal) {
    VirtualTradingEngine.summarizePortfolio(
      initialCash = initialCash,
      cashBalance = cashBalance,
      positions = positions.map { Triple(it.ticker, it.lots, it.avgBuyPrice to it.totalCostBasis) },
      latestPrices = priceMap,
      totalRealizedPnl = realizedTotal
    )
  }

  LaunchedEffect(orderTicker, stocks) {
    if (orderTicker.isBlank()) {
      val firstPriced = stocks.firstOrNull { it.isIssi && it.price != null }
      if (firstPriced != null) {
        orderTicker = firstPriced.ticker
        orderPriceText = firstPriced.price?.toLong()?.toString().orEmpty()
      }
    } else if (orderPriceText.isBlank()) {
      priceMap[orderTicker]?.let { orderPriceText = it.toLong().toString() }
    }
  }

  val activePosition = remember(positions, orderTicker) {
    positions.firstOrNull { it.ticker.equals(orderTicker, ignoreCase = true) }
  }
  val orderPrice = orderPriceText.replace(",", ".").toDoubleOrNull() ?: 0.0
  val orderLots = orderLotsText.toLongOrNull() ?: 0L

  val buyPreview = remember(cashBalance, orderPrice, orderLots, settings.brokerBuyFeePct, activePosition) {
    VirtualTradingEngine.previewBuy(
      cashBalance = cashBalance,
      price = orderPrice,
      lots = orderLots,
      buyFeePct = settings.brokerBuyFeePct,
      existingLots = activePosition?.lots ?: 0L,
      existingTotalCost = activePosition?.totalCostBasis ?: 0.0
    )
  }
  val sellPreview = remember(activePosition, orderPrice, orderLots, settings.brokerSellFeePct) {
    VirtualTradingEngine.previewSell(
      availableLots = activePosition?.lots ?: 0L,
      totalCostBasis = activePosition?.totalCostBasis ?: 0.0,
      price = orderPrice,
      lots = orderLots,
      sellFeePct = settings.brokerSellFeePct
    )
  }

  Scaffold(
    modifier = modifier.fillMaxSize().testTag("virtual_trading_screen"),
    containerColor = cs.background,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.background),
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = cs.onBackground)
          }
        },
        title = {
          Column {
            Text(
              text = "Virtual Trading ISSI",
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              color = cs.onBackground
            )
            Text(
              text = "Simulasi order harga real BEI/Yahoo (tanpa risiko uang asli)",
              style = MaterialTheme.typography.labelSmall,
              color = mc.mutedText
            )
          }
        },
        actions = {
          IconButton(onClick = { showResetDialog = true }, modifier = Modifier.testTag("virtual_reset_button")) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Reset modal virtual", tint = cs.primary)
          }
        }
      )
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      // Hero Equity Summary
      Surface(
        color = cs.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, mc.cardBorder),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 8.dp)
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Text("Total Ekuitas Virtual", style = MaterialTheme.typography.labelSmall, color = mc.mutedText)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
          ) {
            Text(
              text = Formatters.rupiah(summary.totalEquity, withPrefix = true),
              style = MonoNumberStyle.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
              color = cs.onSurface
            )
            val retColor = if (summary.totalReturnAmount >= 0.0) mc.bullish else mc.bearish
            Text(
              text = Formatters.percent(summary.totalReturnPct),
              style = MonoNumberStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
              color = retColor
            )
          }
          Spacer(Modifier.height(10.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            VirtualMetric("Kas Virtual", Formatters.rupiah(summary.cashBalance, withPrefix = true), cs.onSurface)
            VirtualMetric("Nilai Saham", Formatters.rupiah(summary.holdingsMarketValue, withPrefix = true), cs.onSurface)
            VirtualMetric(
              "Unrealized P/L",
              Formatters.rupiah(summary.unrealizedPnl, withPrefix = true),
              if (summary.unrealizedPnl >= 0.0) mc.bullish else mc.bearish
            )
          }
        }
      }

      if (!statusMessage.isNullOrBlank()) {
        Surface(
          color = cs.primaryContainer,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable { onClearMessage() }
        ) {
          Text(
            text = statusMessage,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = cs.onPrimaryContainer,
            modifier = Modifier.padding(10.dp)
          )
        }
      }

      PrimaryTabRow(selectedTabIndex = selectedTab, containerColor = cs.background) {
        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Portofolio (${positions.size})") })
        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Order Baru") })
        Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Riwayat (${orders.size})") })
      }

      when (selectedTab) {
        0 -> {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            if (summary.holdings.isEmpty()) {
              item {
                Surface(
                  color = cs.surface,
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, mc.cardBorder),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                  ) {
                    Text("Portofolio Virtual Kosong", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    Spacer(Modifier.height(6.dp))
                    Text(
                      "Gunakan tab Order Baru untuk simulasi beli saham ISSI menggunakan harga pasar terakhir.",
                      style = MaterialTheme.typography.bodySmall,
                      color = mc.mutedText
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { selectedTab = 1 }) { Text("Buat Order Pertama") }
                  }
                }
              }
            } else {
              items(summary.holdings, key = { it.ticker }) { h ->
                val pnlColor = when {
                  h.unrealizedPnl == null -> mc.mutedText
                  h.unrealizedPnl >= 0.0 -> mc.bullish
                  else -> mc.bearish
                }
                Surface(
                  color = cs.surface,
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, mc.cardBorder),
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onStockClick(h.ticker) }
                ) {
                  Column(modifier = Modifier.padding(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                      Column {
                        Text(h.ticker, style = MonoNumberStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text("${h.lots} lot • Avg ${Formatters.rupiah(h.avgBuyPrice)}", style = MonoNumberStyle.copy(fontSize = 12.sp), color = mc.mutedText)
                      }
                      Column(horizontalAlignment = Alignment.End) {
                        Text(
                          text = h.currentPrice?.let { Formatters.rupiah(it, withPrefix = true) } ?: "N/A",
                          style = MonoNumberStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                          color = cs.onSurface
                        )
                        Text(
                          text = h.unrealizedPnl?.let { "${Formatters.rupiah(it, withPrefix = true)} (${Formatters.percent(h.unrealizedPnlPct)})" } ?: "Harga N/A",
                          style = MonoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                          color = pnlColor
                        )
                      }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      OutlinedButton(
                        onClick = {
                          orderTicker = h.ticker
                          orderSide = "BUY"
                          orderPriceText = h.currentPrice?.toLong()?.toString() ?: h.avgBuyPrice.toLong().toString()
                          selectedTab = 1
                        },
                        modifier = Modifier.weight(1f)
                      ) { Text("Tambah") }
                      Button(
                        onClick = {
                          orderTicker = h.ticker
                          orderSide = "SELL"
                          orderLotsText = h.lots.toString()
                          orderPriceText = h.currentPrice?.toLong()?.toString() ?: h.avgBuyPrice.toLong().toString()
                          selectedTab = 1
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = mc.bearish),
                        modifier = Modifier.weight(1f)
                      ) { Text("Jual") }
                    }
                  }
                }
              }
            }
          }
        }

        1 -> {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            item {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                  selected = orderSide == "BUY",
                  onClick = { orderSide = "BUY" },
                  label = { Text("BELI (BUY)") },
                  modifier = Modifier.weight(1f)
                )
                FilterChip(
                  selected = orderSide == "SELL",
                  onClick = { orderSide = "SELL" },
                  label = { Text("JUAL (SELL)") },
                  modifier = Modifier.weight(1f)
                )
              }
            }
            item {
              Surface(
                color = cs.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, mc.cardBorder),
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { showTickerPicker = true }
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column {
                    Text("Kode Emiten", style = MaterialTheme.typography.labelSmall, color = mc.mutedText)
                    Text(
                      text = orderTicker.ifBlank { "Pilih Emiten" },
                      style = MonoNumberStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                      color = cs.onSurface
                    )
                    if (activePosition != null) {
                      Text("Dimiliki: ${activePosition.lots} lot", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                    }
                  }
                  Text("Ganti →", color = cs.primary, fontWeight = FontWeight.SemiBold)
                }
              }
            }
            item {
              OutlinedTextField(
                value = orderPriceText,
                onValueChange = { orderPriceText = it },
                label = { Text("Harga Eksekusi (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
              )
            }
            item {
              OutlinedTextField(
                value = orderLotsText,
                onValueChange = { orderLotsText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Jumlah Lot (1 lot = 100 lembar)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
              )
            }
            if (orderSide == "BUY" && orderPrice > 0.0) {
              item {
                val maxLots = VirtualTradingEngine.maxAffordableLots(cashBalance, orderPrice, settings.brokerBuyFeePct)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                  listOf(0.25 to "25%", 0.50 to "50%", 0.75 to "75%", 1.0 to "MAX").forEach { (pct, label) ->
                    OutlinedButton(
                      onClick = { orderLotsText = (maxLots * pct).toLong().coerceAtLeast(1L).toString() },
                      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                      modifier = Modifier.weight(1f)
                    ) {
                      Text(label, fontSize = 11.sp)
                    }
                  }
                }
              }
            }
            item {
              OutlinedTextField(
                value = orderNotes,
                onValueChange = { orderNotes = it },
                label = { Text("Alasan / Catatan Order (opsional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
              )
            }
            item {
              Surface(
                color = cs.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, mc.cardBorder),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  if (orderSide == "BUY") {
                    Text("Fee Beli: ${settings.brokerBuyFeePct}% (${Formatters.rupiah(buyPreview.feeAmount, withPrefix = true)})", style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                    Text("Total Biaya: ${Formatters.rupiah(buyPreview.totalCost, withPrefix = true)}", style = MonoNumberStyle.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    Text("Sisa Kas: ${Formatters.rupiah(buyPreview.remainingCash, withPrefix = true)}", style = MaterialTheme.typography.bodySmall, color = mc.mutedText)
                    if (!buyPreview.isValid && buyPreview.errorMessage != null) {
                      Text(buyPreview.errorMessage, style = MaterialTheme.typography.bodySmall, color = cs.error)
                    }
                  } else {
                    Text("Fee Jual: ${settings.brokerSellFeePct}% (${Formatters.rupiah(sellPreview.feeAmount, withPrefix = true)})", style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                    Text("Dana Masuk: ${Formatters.rupiah(sellPreview.netProceeds, withPrefix = true)}", style = MonoNumberStyle.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    Text(
                      "Est. Realized P/L: ${Formatters.rupiah(sellPreview.realizedPnl, withPrefix = true)} (${Formatters.percent(sellPreview.realizedPnlPct)})",
                      style = MonoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                      color = if (sellPreview.realizedPnl >= 0.0) mc.bullish else mc.bearish
                    )
                    if (!sellPreview.isValid && sellPreview.errorMessage != null) {
                      Text(sellPreview.errorMessage, style = MaterialTheme.typography.bodySmall, color = cs.error)
                    }
                  }
                }
              }
            }
            item {
              val valid = if (orderSide == "BUY") buyPreview.isValid else sellPreview.isValid
              Button(
                onClick = {
                  if (orderSide == "BUY") {
                    onBuy(orderTicker, orderPrice, orderLots, settings.brokerBuyFeePct, orderNotes)
                  } else {
                    onSell(orderTicker, orderPrice, orderLots, settings.brokerSellFeePct, orderNotes)
                  }
                  orderNotes = ""
                  selectedTab = 0
                },
                enabled = valid && orderTicker.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                  containerColor = if (orderSide == "BUY") cs.primary else mc.bearish
                ),
                modifier = Modifier.fillMaxWidth().testTag("virtual_submit_order_button")
              ) {
                Text(if (orderSide == "BUY") "Eksekusi Beli Virtual $orderTicker" else "Eksekusi Jual Virtual $orderTicker")
              }
            }
          }
        }

        else -> {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            if (orders.isEmpty()) {
              item {
                Text("Belum ada riwayat transaksi virtual.", style = MaterialTheme.typography.bodySmall, color = mc.mutedText)
              }
            } else {
              items(orders, key = { it.id }) { o ->
                val isBuy = o.side == "BUY"
                Surface(
                  color = cs.surface,
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, mc.cardBorder),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "${o.side} ${o.ticker} • ${o.lots} lot @ ${Formatters.rupiah(o.price)}",
                        style = MonoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        color = if (isBuy) mc.bullish else mc.bearish
                      )
                      Text(Formatters.dateTime(o.executedAtMs), style = MaterialTheme.typography.labelSmall, color = mc.mutedText)
                      if (o.notes.isNotBlank()) {
                        Text(o.notes, style = MaterialTheme.typography.labelSmall, color = cs.onSurface)
                      }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                      Text(Formatters.rupiah(o.netAmount, withPrefix = true), style = MonoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                      o.realizedPnl?.let { pnl ->
                        Text(
                          text = "P/L ${Formatters.rupiah(pnl, withPrefix = true)}",
                          style = MonoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                          color = if (pnl >= 0.0) mc.bullish else mc.bearish
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showTickerPicker) {
    val list = remember(stocks, tickerSearch) {
      val q = tickerSearch.trim()
      stocks.filter {
        it.isIssi && (q.isEmpty() || it.ticker.contains(q, ignoreCase = true) || it.name.contains(q, ignoreCase = true))
      }.sortedWith(compareByDescending<StockOverview> { it.price != null }.thenBy { it.ticker })
    }
    ModalBottomSheet(onDismissRequest = { showTickerPicker = false }) {
      Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text("Pilih Saham ISSI", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
          value = tickerSearch,
          onValueChange = { tickerSearch = it },
          placeholder = { Text("Cari kode atau nama emiten...") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        LazyColumn(modifier = Modifier.height(340.dp)) {
          items(list, key = { it.ticker }) { s ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  orderTicker = s.ticker
                  orderPriceText = s.price?.toLong()?.toString().orEmpty()
                  showTickerPicker = false
                }
                .padding(vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(s.ticker, style = MonoNumberStyle.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                Text(s.name, style = MaterialTheme.typography.bodySmall, color = mc.mutedText, maxLines = 1)
              }
              Text(Formatters.rupiah(s.price), style = MonoNumberStyle.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
            }
          }
        }
        Spacer(Modifier.height(16.dp))
      }
    }
  }

  if (showResetDialog) {
    AlertDialog(
      onDismissRequest = { showResetDialog = false },
      title = { Text("Reset Modal Virtual Trading") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Pilih modal awal baru (menghapus seluruh posisi & riwayat order simulasi):")
          listOf(10_000_000.0 to "Rp 10 Juta", 50_000_000.0 to "Rp 50 Juta", 100_000_000.0 to "Rp 100 Juta", 500_000_000.0 to "Rp 500 Juta").forEach { (amount, label) ->
            OutlinedButton(
              onClick = {
                onResetAccount(amount)
                showResetDialog = false
              },
              modifier = Modifier.fillMaxWidth()
            ) { Text(label) }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showResetDialog = false }) { Text("Batal") }
      }
    )
  }
}

@Composable
private fun VirtualMetric(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
  val mc = LocalMarketColors.current
  Column {
    Text(label, style = MaterialTheme.typography.labelSmall, color = mc.mutedText)
    Text(value, style = MonoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold), color = color)
  }
}
