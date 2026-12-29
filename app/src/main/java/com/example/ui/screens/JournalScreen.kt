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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppSettings
import com.example.data.local.TradeJournalEntity
import com.example.domain.model.StockOverview
import com.example.domain.technical.JournalCalculator
import com.example.ui.components.Formatters
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.MonoNumberStyle
import com.example.ui.viewmodel.JournalPreset

private val STRATEGIES = listOf("Swing", "Akumulasi", "Rebound", "Scalping", "Investasi")
private val EMOTIONS = listOf("Tenang", "Disiplin", "Ragu", "FOMO", "Serakah")

@Composable
fun JournalScreen(
  entries: List<TradeJournalEntity>,
  stocks: List<StockOverview>,
  settings: AppSettings,
  preset: JournalPreset,
  onClearPreset: () -> Unit,
  onSaveEntry: (TradeJournalEntity) -> Unit,
  onCloseTrade: (id: Long, sellPrice: Double, sellFeePct: Double, exitNotes: String) -> Unit,
  onDeleteEntry: (Long) -> Unit,
  onStockClick: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current

  var selectedTab by remember { mutableIntStateOf(0) } // 0=Semua, 1=Terbuka, 2=Ditutup
  var showAddDialog by remember { mutableStateOf(false) }
  var editingEntry by remember { mutableStateOf<TradeJournalEntity?>(null) }
  var closingEntry by remember { mutableStateOf<TradeJournalEntity?>(null) }
  var deletingEntry by remember { mutableStateOf<TradeJournalEntity?>(null) }

  LaunchedEffect(preset.requestId) {
    if (preset.requestId > 0L && preset.ticker.isNotBlank()) {
      editingEntry = null
      showAddDialog = true
    }
  }

  val livePrices = remember(stocks) { stocks.associate { it.ticker to it.price } }
  val summary = remember(entries, livePrices) {
    JournalCalculator.computeSummary(entries, livePrices)
  }

  val filtered = remember(entries, selectedTab) {
    when (selectedTab) {
      1 -> entries.filter { it.status != "CLOSED" }
      2 -> entries.filter { it.status == "CLOSED" }
      else -> entries
    }
  }

  Scaffold(
    modifier = modifier
      .fillMaxSize()
      .testTag("journal_screen"),
    containerColor = cs.background,
    floatingActionButton = {
      FloatingActionButton(
        onClick = {
          editingEntry = null
          showAddDialog = true
        },
        containerColor = cs.primary,
        contentColor = cs.onPrimary,
        modifier = Modifier.testTag("add_journal_fab")
      ) {
        Icon(Icons.Rounded.Add, contentDescription = "Tambah catatan jurnal")
      }
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(
          text = "Jurnal Trading",
          style = MaterialTheme.typography.headlineMedium,
          color = cs.onBackground
        )
        Text(
          text = "Catat transaksi, evaluasi psikologi & hitung P&L bersih setelah fee broker",
          style = MaterialTheme.typography.bodySmall,
          color = mc.mutedText
        )
      }

      // KPI Summary Grid
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        JournalKpiCard(
          label = "Realized P&L",
          value = if (summary.closedTrades > 0) Formatters.rupiah(summary.realizedPnl, true) else Formatters.NA,
          accent = when {
            summary.closedTrades == 0 -> mc.mutedText
            summary.realizedPnl >= 0 -> mc.bullish
            else -> mc.bearish
          },
          modifier = Modifier.weight(1f)
        )
        JournalKpiCard(
          label = "Unrealized P&L",
          value = summary.unrealizedPnl?.let { Formatters.rupiah(it, true) } ?: Formatters.NA,
          accent = when {
            summary.unrealizedPnl == null -> mc.mutedText
            summary.unrealizedPnl >= 0 -> mc.bullish
            else -> mc.bearish
          },
          modifier = Modifier.weight(1f)
        )
      }

      Spacer(Modifier.height(8.dp))

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        JournalKpiCard(
          label = "Win Rate",
          value = summary.winRatePct?.let { Formatters.percent(it, signed = false) } ?: Formatters.NA,
          accent = cs.onSurface,
          modifier = Modifier.weight(1f)
        )
        JournalKpiCard(
          label = "Profit Factor",
          value = when {
            summary.profitFactor == null -> Formatters.NA
            summary.profitFactor.isInfinite() -> "∞"
            else -> Formatters.number2(summary.profitFactor)
          },
          accent = cs.onSurface,
          modifier = Modifier.weight(1f)
        )
        JournalKpiCard(
          label = "Posisi",
          value = "${summary.openTrades}/${summary.closedTrades}",
          accent = cs.primary,
          modifier = Modifier.weight(0.8f)
        )
      }

      Spacer(Modifier.height(10.dp))

      PrimaryTabRow(selectedTabIndex = selectedTab, containerColor = cs.background) {
        listOf("Semua (${entries.size})", "Terbuka (${summary.openTrades})", "Ditutup (${summary.closedTrades})")
          .forEachIndexed { idx, label ->
            Tab(
              selected = selectedTab == idx,
              onClick = { selectedTab = idx },
              text = { Text(label, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium) },
              modifier = Modifier.testTag("journal_tab_$idx")
            )
          }
      }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        if (filtered.isEmpty()) {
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
                  imageVector = Icons.Rounded.MenuBook,
                  contentDescription = null,
                  tint = mc.mutedText,
                  modifier = Modifier.size(40.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                  text = "Belum ada catatan jurnal",
                  style = MaterialTheme.typography.titleMedium,
                  color = cs.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                  text = "Tekan tombol + untuk mencatat rencana atau realisasi transaksi saham Anda, atau gunakan tombol \"Catat ke Jurnal\" di detail saham.",
                  style = MaterialTheme.typography.bodySmall,
                  color = mc.mutedText
                )
              }
            }
          }
        } else {
          items(filtered, key = { it.id }) { entry ->
            JournalEntryCard(
              entry = entry,
              livePrice = livePrices[entry.ticker],
              onTickerClick = { onStockClick(entry.ticker) },
              onEdit = {
                editingEntry = entry
                showAddDialog = true
              },
              onCloseTrade = { closingEntry = entry },
              onDelete = { deletingEntry = entry }
            )
          }
        }
      }
    }
  }

  if (showAddDialog) {
    AddEditJournalDialog(
      existing = editingEntry,
      preset = if (editingEntry == null) preset else JournalPreset(),
      defaultBuyFee = settings.brokerBuyFeePct,
      defaultSellFee = settings.brokerSellFeePct,
      livePrices = livePrices,
      onDismiss = {
        showAddDialog = false
        editingEntry = null
        onClearPreset()
      },
      onSave = { saved ->
        onSaveEntry(saved)
        showAddDialog = false
        editingEntry = null
        onClearPreset()
      }
    )
  }

  closingEntry?.let { entry ->
    CloseTradeDialog(
      entry = entry,
      suggestedExitPrice = livePrices[entry.ticker] ?: entry.targetPrice ?: entry.buyPrice,
      defaultSellFee = settings.brokerSellFeePct,
      onDismiss = { closingEntry = null },
      onConfirm = { sellPrice, sellFee, notes ->
        onCloseTrade(entry.id, sellPrice, sellFee, notes)
        closingEntry = null
      }
    )
  }

  deletingEntry?.let { entry ->
    AlertDialog(
      onDismissRequest = { deletingEntry = null },
      title = { Text("Hapus Catatan ${entry.ticker}?") },
      text = { Text("Catatan transaksi ini akan dihapus permanen dari database lokal.") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteEntry(entry.id)
            deletingEntry = null
          }
        ) {
          Text("Hapus")
        }
      },
      dismissButton = {
        TextButton(onClick = { deletingEntry = null }) { Text("Batal") }
      }
    )
  }
}

@Composable
private fun JournalKpiCard(
  label: String,
  value: String,
  accent: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = cs.surface,
    border = BorderStroke(1.dp, mc.cardBorder)
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = mc.mutedText, maxLines = 1)
      Spacer(Modifier.height(2.dp))
      Text(
        text = value,
        style = MonoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
        color = accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun JournalEntryCard(
  entry: TradeJournalEntity,
  livePrice: Double?,
  onTickerClick: () -> Unit,
  onEdit: () -> Unit,
  onCloseTrade: () -> Unit,
  onDelete: () -> Unit
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  val isClosed = entry.status == "CLOSED"
  val refPrice = if (isClosed) entry.sellPrice else livePrice
  val pnlPair = refPrice?.takeIf { it > 0.0 }?.let { JournalCalculator.computeNetPnl(entry, it) }
  val pnlColor = when {
    pnlPair == null -> mc.mutedText
    pnlPair.first >= 0 -> mc.bullish
    else -> mc.bearish
  }

  Surface(
    color = cs.surface,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, mc.cardBorder),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("journal_card_${entry.ticker}")
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          TextButton(
            onClick = onTickerClick,
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
          ) {
            Text(
              text = entry.ticker,
              style = MonoNumberStyle.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold),
              color = cs.onSurface
            )
          }
          Surface(
            color = if (isClosed) cs.surfaceVariant else cs.primaryContainer,
            shape = RoundedCornerShape(6.dp)
          ) {
            Text(
              text = if (isClosed) "DITUTUP" else "TERBUKA",
              style = MaterialTheme.typography.labelSmall,
              color = if (isClosed) cs.onSurface else cs.onPrimaryContainer,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
          }
          Surface(color = cs.surfaceVariant, shape = RoundedCornerShape(6.dp)) {
            Text(
              text = entry.strategy,
              style = MaterialTheme.typography.labelSmall,
              color = cs.onSurface,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
          }
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = pnlPair?.let { Formatters.rupiah(it.first, true) } ?: Formatters.NA,
            style = MonoNumberStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
            color = pnlColor
          )
          Text(
            text = pnlPair?.let { Formatters.percent(it.second) } ?: "N/A",
            style = MonoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
            color = pnlColor
          )
        }
      }

      Spacer(Modifier.height(6.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = "Beli: ${Formatters.rupiah(entry.buyPrice)} × ${entry.lots} lot",
          style = MonoNumberStyle.copy(fontSize = 12.sp),
          color = cs.onSurface
        )
        Text(
          text = if (isClosed) "Jual: ${Formatters.rupiah(entry.sellPrice)}" else "Live: ${Formatters.rupiah(livePrice)}",
          style = MonoNumberStyle.copy(fontSize = 12.sp),
          color = cs.onSurface
        )
      }

      Spacer(Modifier.height(4.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = "TP: ${Formatters.rupiah(entry.targetPrice)} • SL: ${Formatters.rupiah(entry.stopLossPrice)}",
          style = MonoNumberStyle.copy(fontSize = 11.sp),
          color = mc.mutedText
        )
        Text(
          text = "Psikologi: ${entry.emotion}",
          style = MaterialTheme.typography.labelSmall,
          color = mc.mutedText
        )
      }

      if (entry.notes.isNotBlank()) {
        Spacer(Modifier.height(6.dp))
        Text(
          text = entry.notes,
          style = MaterialTheme.typography.bodySmall,
          color = cs.onSurface
        )
      }

      Spacer(Modifier.height(8.dp))
      HorizontalDivider(color = mc.cardBorder)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = Formatters.dateFull(entry.buyDateMs),
          style = MaterialTheme.typography.labelSmall,
          color = mc.mutedText
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (!isClosed) {
            OutlinedButton(
              onClick = onCloseTrade,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              shape = RoundedCornerShape(8.dp)
            ) {
              Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
              Spacer(Modifier.width(4.dp))
              Text("Tutup", style = MaterialTheme.typography.labelMedium)
            }
          }
          IconButton(onClick = onEdit) {
            Icon(Icons.Rounded.Edit, contentDescription = "Edit jurnal", tint = cs.onSurface, modifier = Modifier.size(18.dp))
          }
          IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus jurnal", tint = mc.bearish, modifier = Modifier.size(18.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun AddEditJournalDialog(
  existing: TradeJournalEntity?,
  preset: JournalPreset,
  defaultBuyFee: Double,
  defaultSellFee: Double,
  livePrices: Map<String, Double?>,
  onDismiss: () -> Unit,
  onSave: (TradeJournalEntity) -> Unit
) {
  var ticker by remember { mutableStateOf(existing?.ticker ?: preset.ticker) }
  var buyPriceText by remember { mutableStateOf(existing?.buyPrice?.toLong()?.toString() ?: preset.buyPrice) }
  var lotsText by remember { mutableStateOf(existing?.lots?.toString() ?: "10") }
  var targetText by remember { mutableStateOf(existing?.targetPrice?.toLong()?.toString() ?: preset.targetPrice) }
  var slText by remember { mutableStateOf(existing?.stopLossPrice?.toLong()?.toString() ?: preset.stopLossPrice) }
  var strategy by remember { mutableStateOf(existing?.strategy ?: preset.strategy.ifBlank { "Swing" }) }
  var emotion by remember { mutableStateOf(existing?.emotion ?: "Tenang") }
  var notes by remember { mutableStateOf(existing?.notes ?: preset.notes) }

  val cleanTicker = ticker.trim().uppercase()
  val buyVal = buyPriceText.replace(',', '.').toDoubleOrNull()
  val lotsVal = lotsText.toLongOrNull()
  val canSave = cleanTicker.length >= 2 && buyVal != null && buyVal > 0.0 && lotsVal != null && lotsVal > 0L

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing != null) "Edit Transaksi ${existing.ticker}" else "Catat Transaksi Baru") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedTextField(
          value = ticker,
          onValueChange = {
            ticker = it.uppercase()
            val lp = livePrices[it.trim().uppercase()]
            if (buyPriceText.isBlank() && lp != null) {
              buyPriceText = lp.toLong().toString()
            }
          },
          label = { Text("Kode Saham (contoh: TLKM)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
          modifier = Modifier.fillMaxWidth().testTag("journal_ticker_input")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = buyPriceText,
            onValueChange = { buyPriceText = it },
            label = { Text("Harga Beli") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("journal_buy_input")
          )
          OutlinedTextField(
            value = lotsText,
            onValueChange = { lotsText = it },
            label = { Text("Lot") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("journal_lots_input")
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = targetText,
            onValueChange = { targetText = it },
            label = { Text("Target TP") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = slText,
            onValueChange = { slText = it },
            label = { Text("Stop Loss") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }
        Text("Strategi", style = MaterialTheme.typography.labelMedium)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          STRATEGIES.forEach { s ->
            FilterChip(selected = strategy == s, onClick = { strategy = s }, label = { Text(s) })
          }
        }
        Text("Kondisi Psikologi", style = MaterialTheme.typography.labelMedium)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          EMOTIONS.forEach { e ->
            FilterChip(selected = emotion == e, onClick = { emotion = e }, label = { Text(e) })
          }
        }
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Alasan Entry / Catatan") },
          minLines = 2,
          maxLines = 4,
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    confirmButton = {
      Button(
        enabled = canSave,
        onClick = {
          val now = System.currentTimeMillis()
          onSave(
            TradeJournalEntity(
              id = existing?.id ?: 0L,
              ticker = cleanTicker,
              strategy = strategy,
              status = existing?.status ?: "OPEN",
              buyDateMs = existing?.buyDateMs ?: now,
              buyPrice = buyVal!!,
              lots = lotsVal!!,
              buyFeePct = existing?.buyFeePct ?: defaultBuyFee,
              targetPrice = targetText.replace(',', '.').toDoubleOrNull(),
              stopLossPrice = slText.replace(',', '.').toDoubleOrNull(),
              sellDateMs = existing?.sellDateMs,
              sellPrice = existing?.sellPrice,
              sellFeePct = existing?.sellFeePct ?: defaultSellFee,
              emotion = emotion,
              notes = notes.trim(),
              createdAtMs = existing?.createdAtMs ?: now,
              updatedAtMs = now
            )
          )
        },
        modifier = Modifier.testTag("journal_save_button")
      ) {
        Text("Simpan")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    }
  )
}

@Composable
private fun CloseTradeDialog(
  entry: TradeJournalEntity,
  suggestedExitPrice: Double,
  defaultSellFee: Double,
  onDismiss: () -> Unit,
  onConfirm: (sellPrice: Double, sellFeePct: Double, notes: String) -> Unit
) {
  var sellPriceText by remember { mutableStateOf(suggestedExitPrice.toLong().toString()) }
  var sellFeeText by remember { mutableStateOf(defaultSellFee.toString()) }
  var exitNotes by remember { mutableStateOf("") }

  val sellVal = sellPriceText.replace(',', '.').toDoubleOrNull()
  val feeVal = sellFeeText.replace(',', '.').toDoubleOrNull() ?: defaultSellFee
  val preview = remember(sellVal, feeVal) {
    sellVal?.takeIf { it > 0.0 }?.let {
      JournalCalculator.computeNetPnl(entry.copy(sellFeePct = feeVal), it)
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Tutup Posisi ${entry.ticker}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = sellPriceText,
          onValueChange = { sellPriceText = it },
          label = { Text("Harga Jual (Rp)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = sellFeeText,
          onValueChange = { sellFeeText = it },
          label = { Text("Fee Jual (%)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = exitNotes,
          onValueChange = { exitNotes = it },
          label = { Text("Evaluasi Exit (Opsional)") },
          modifier = Modifier.fillMaxWidth()
        )
        preview?.let { (pnl, pct) ->
          val mc = LocalMarketColors.current
          Text(
            text = "Estimasi Bersih: ${Formatters.rupiah(pnl, true)} (${Formatters.percent(pct)})",
            style = MonoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
            color = if (pnl >= 0) mc.bullish else mc.bearish
          )
        }
      }
    },
    confirmButton = {
      Button(
        enabled = sellVal != null && sellVal > 0.0,
        onClick = { onConfirm(sellVal!!, feeVal, exitNotes.trim()) }
      ) {
        Text("Tutup Posisi")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    }
  )
}
