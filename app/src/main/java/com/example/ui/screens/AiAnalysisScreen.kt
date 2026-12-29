package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.StockOverview
import com.example.ui.components.Formatters
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.MonoNumberStyle
import com.example.ui.viewmodel.AiAnalysisViewModel
import com.example.ui.viewmodel.AiPromptMode
import com.example.ui.viewmodel.AiUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAnalysisScreen(
  aiViewModel: AiAnalysisViewModel,
  stocks: List<StockOverview>,
  initialTicker: String?,
  onBack: () -> Unit,
  onOpenStockDetail: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  val clipboard = LocalClipboardManager.current

  val uiState by aiViewModel.uiState.collectAsStateWithLifecycle()
  val selectedTicker by aiViewModel.selectedTicker.collectAsStateWithLifecycle()

  var selectedMode by remember {
    mutableStateOf(if (initialTicker.isNullOrBlank()) AiPromptMode.MARKET else AiPromptMode.FULL)
  }
  var customQuestion by remember { mutableStateOf("") }
  var showTickerPicker by remember { mutableStateOf(false) }
  var tickerSearch by remember { mutableStateOf("") }

  LaunchedEffect(initialTicker) {
    if (!initialTicker.isNullOrBlank()) {
      aiViewModel.selectTicker(initialTicker)
      selectedMode = AiPromptMode.FULL
    }
  }

  val activeStock = remember(stocks, selectedTicker) {
    selectedTicker?.let { t -> stocks.firstOrNull { it.ticker.equals(t, ignoreCase = true) } }
      ?: stocks.firstOrNull { it.isIssi && it.technical.technicalScore != null }
      ?: stocks.firstOrNull { it.isIssi }
  }

  Scaffold(
    modifier = modifier.fillMaxSize().testTag("ai_analysis_screen"),
    containerColor = cs.background,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.background),
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("ai_back_button")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = cs.onBackground)
          }
        },
        title = {
          Column {
            Text(
              text = "Analisa AI Saham ISSI",
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              color = cs.onBackground
            )
            Text(
              text = "Engine Lokal • 100% Gratis • Tanpa Kuota & API Key",
              style = MaterialTheme.typography.labelSmall,
              color = mc.mutedText
            )
          }
        }
      )
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Selected Stock Card
      if (selectedMode != AiPromptMode.MARKET) {
        item {
          Surface(
            color = cs.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, mc.cardBorder),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .clickable { showTickerPicker = true }
              .testTag("ai_stock_picker_card")
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Emiten Dianalisa", style = MaterialTheme.typography.labelSmall, color = mc.mutedText)
                Text(
                  text = activeStock?.let { "${it.ticker} — ${it.name}" } ?: "Pilih Saham ISSI",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = cs.onSurface,
                  maxLines = 1
                )
                if (activeStock != null) {
                  val flow = activeStock.technical.institutionalFlow
                  Text(
                    text = "${Formatters.rupiah(activeStock.price)} (${Formatters.percent(activeStock.changePercent)}) • Skor ${activeStock.technical.technicalScore ?: "N/A"} • Flow: ${flow.label}",
                    style = MonoNumberStyle.copy(fontSize = 11.sp),
                    color = cs.primary
                  )
                }
              }
              OutlinedButton(onClick = { showTickerPicker = true }) {
                Text("Ganti")
              }
            }
          }
        }
      }

      // Mode Chips
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          AiPromptMode.entries.forEach { mode ->
            FilterChip(
              selected = selectedMode == mode,
              onClick = { selectedMode = mode },
              label = { Text(mode.label, maxLines = 1) },
              modifier = Modifier.testTag("ai_mode_${mode.name.lowercase()}")
            )
          }
        }
      }

      // Custom question + Analyze button
      item {
        Surface(
          color = cs.surface,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, mc.cardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = customQuestion,
              onValueChange = { customQuestion = it },
              placeholder = { Text("Tanya khusus (opsional), mis: apakah aman entry besok?") },
              trailingIcon = {
                if (customQuestion.isNotEmpty()) {
                  IconButton(onClick = { customQuestion = "" }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Hapus pertanyaan")
                  }
                }
              },
              minLines = 2,
              maxLines = 4,
              modifier = Modifier.fillMaxWidth().testTag("ai_question_input")
            )
            val quickPrompts = if (selectedMode == AiPromptMode.MARKET) {
              listOf("Saham akumulasi?", "Rekomendasi terbaik?", "Sentimen berita?")
            } else {
              listOf("Apakah aman beli?", "Bandar akumulasi?", "Daytrade vs Swing?", "TP & Cut Loss?", "Sentimen berita?")
            }
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              quickPrompts.forEach { q ->
                FilterChip(
                  selected = customQuestion == q,
                  onClick = { customQuestion = q },
                  label = { Text(q, fontSize = 11.sp, maxLines = 1) }
                )
              }
            }
            val isBusy = uiState is AiUiState.Loading || uiState is AiUiState.Streaming
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              Button(
                onClick = {
                  aiViewModel.analyzeStock(
                    stock = activeStock,
                    mode = selectedMode,
                    allStocks = stocks,
                    customQuestion = customQuestion.trim()
                  )
                },
                enabled = !isBusy && (selectedMode == AiPromptMode.MARKET || activeStock != null),
                modifier = Modifier.weight(1f).testTag("ai_analyze_button")
              ) {
                if (isBusy) {
                  CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = cs.onPrimary)
                } else {
                  Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(if (isBusy) "Menganalisa..." else "Analisa Sekarang (Gratis)")
              }
              if (selectedMode != AiPromptMode.MARKET && activeStock != null) {
                IconButton(
                  onClick = { onOpenStockDetail(activeStock.ticker) },
                  modifier = Modifier.testTag("ai_open_detail_button")
                ) {
                  Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Lihat detail saham", tint = cs.primary)
                }
              }
            }
          }
        }
      }

      // Result Card
      item {
        when (val state = uiState) {
          AiUiState.Idle -> {
            Surface(
              color = cs.surfaceVariant.copy(alpha = 0.65f),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, mc.cardBorder),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = cs.primary, modifier = Modifier.size(32.dp))
                Spacer(Modifier.height(8.dp))
                Text(
                  text = "Siap Menganalisa Tanpa Kuota",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = cs.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                  text = "Analisa berjalan 100% di perangkat Anda tanpa Gemini/server berbayar, tanpa API key, dan tanpa batas kuota harian. Memproses indikator OHLCV asli, proxy arus volume bandar/institusi, serta sentimen berita multi-sumber.",
                  style = MaterialTheme.typography.bodySmall,
                  color = mc.mutedText
                )
              }
            }
          }

          AiUiState.Loading -> {
            Surface(
              color = cs.surface,
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, mc.cardBorder),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = cs.primary)
                Text("Menyiapkan data pasar real & menjalankan analisa AI...", color = cs.onSurface)
              }
            }
          }

          is AiUiState.Streaming -> {
            AiOutputCard(
              title = "Analisa AI Berjalan (${state.modelLabel})",
              text = state.text,
              onCopy = { clipboard.setText(AnnotatedString(state.text)) },
              showSpinner = true
            )
          }

          is AiUiState.Success -> {
            AiOutputCard(
              title = "Hasil Analisa AI (${state.modelLabel})",
              text = state.text,
              onCopy = { clipboard.setText(AnnotatedString(state.text)) },
              showSpinner = false
            )
          }

          is AiUiState.Error -> {
            Surface(
              color = cs.error.copy(alpha = 0.16f),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, cs.error.copy(alpha = 0.45f)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
              ) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = cs.error)
                Column(modifier = Modifier.weight(1f)) {
                  Text("Analisa AI Gagal", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.error)
                  Spacer(Modifier.height(4.dp))
                  Text(state.message, style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                }
              }
            }
          }
        }
      }

      // Disclaimer
      item {
        Text(
          text = "Catatan: Analisa dihasilkan secara lokal di perangkat oleh Engine Kuantitatif & Sentimen Berita (100% gratis tanpa kuota, tanpa Gemini/API cloud). Bersifat edukasi dan bukan rekomendasi investasi resmi.",
          style = MaterialTheme.typography.labelSmall,
          color = mc.mutedText,
          modifier = Modifier.padding(bottom = 16.dp)
        )
      }
    }
  }

  if (showTickerPicker) {
    val issiList = remember(stocks, tickerSearch) {
      val q = tickerSearch.trim()
      stocks.filter { s ->
        s.isIssi && (q.isEmpty() || s.ticker.contains(q, ignoreCase = true) || s.name.contains(q, ignoreCase = true))
      }.sortedWith(
        compareByDescending<StockOverview> { it.technical.institutionalFlow.isBandarAccumulation }
          .thenByDescending { it.technical.technicalScore ?: -1 }
          .thenBy { it.ticker }
      )
    }

    ModalBottomSheet(onDismissRequest = { showTickerPicker = false }) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp)
      ) {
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
        Spacer(Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.height(360.dp)) {
          items(issiList, key = { it.ticker }) { s ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  aiViewModel.selectTicker(s.ticker)
                  showTickerPicker = false
                }
                .padding(vertical = 10.dp, horizontal = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(s.ticker, style = MonoNumberStyle.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp), color = cs.onSurface)
                Text(s.name, style = MaterialTheme.typography.bodySmall, color = mc.mutedText, maxLines = 1)
              }
              Column(horizontalAlignment = Alignment.End) {
                Text(Formatters.rupiah(s.price), style = MonoNumberStyle.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp), color = cs.onSurface)
                if (s.technical.institutionalFlow.isBandarAccumulation) {
                  Text("Bandar Akum.", style = MaterialTheme.typography.labelSmall, color = mc.warning)
                }
              }
            }
          }
        }
        Spacer(Modifier.height(16.dp))
      }
    }
  }
}

@Composable
private fun AiOutputCard(
  title: String,
  text: String,
  onCopy: () -> Unit,
  showSpinner: Boolean
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  Surface(
    color = cs.surface,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, mc.cardBorder),
    modifier = Modifier.fillMaxWidth().testTag("ai_output_card")
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (showSpinner) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = cs.primary)
          } else {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
          }
          Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.primary)
        }
        IconButton(onClick = onCopy) {
          Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin hasil analisa", tint = mc.mutedText, modifier = Modifier.size(18.dp))
        }
      }
      Spacer(Modifier.height(8.dp))
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(cs.surfaceVariant.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
          .padding(12.dp)
      ) {
        Text(
          text = text,
          style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
          color = cs.onSurface
        )
      }
    }
  }
}
