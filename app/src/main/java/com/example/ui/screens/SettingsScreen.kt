package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettings
import com.example.domain.model.ThemeMode
import com.example.ui.components.Formatters
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.MonoNumberStyle

@Composable
fun SettingsScreen(
  settings: AppSettings,
  issiCount: Int,
  jii70Count: Int,
  onThemeChange: (ThemeMode) -> Unit,
  onRefreshIntervalChange: (Int) -> Unit,
  onNotificationsToggle: (Boolean) -> Unit,
  onSaveCustomBeiEndpoint: (String) -> Unit,
  onImportIssiCsv: (String) -> Unit,
  onImportJii70Csv: (String) -> Unit,
  onResetUniverse: () -> Unit,
  onClearCache: () -> Unit,
  onBack: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  val context = LocalContext.current

  var customEndpoint by remember(settings.customBeiEndpoint) { mutableStateOf(settings.customBeiEndpoint) }

  val notifPermissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { granted ->
    onNotificationsToggle(granted)
  }

  val issiCsvLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      val content = runCatching {
        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
      }.getOrNull()
      if (!content.isNullOrBlank()) onImportIssiCsv(content)
    }
  }

  val jii70CsvLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      val content = runCatching {
        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
      }.getOrNull()
      if (!content.isNullOrBlank()) onImportJii70Csv(content)
    }
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(cs.background)
      .testTag("settings_screen"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        if (onBack != null) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = cs.onBackground)
          }
        }
        Column {
          Text(
            text = "Pengaturan",
            style = MaterialTheme.typography.headlineMedium,
            color = cs.onBackground
          )
          Text(
            text = "Tema, interval pembaruan, universe saham, dan sumber data",
            style = MaterialTheme.typography.bodySmall,
            color = mc.mutedText
          )
        }
      }
    }

    // Theme Section
    item {
      SettingsCard(title = "Tampilan Tema") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ThemeMode.entries.forEach { mode ->
            FilterChip(
              selected = settings.themeMode == mode,
              onClick = { onThemeChange(mode) },
              label = { Text(mode.label) },
              modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
            )
          }
        }
      }
    }

    // Refresh Interval & Last Updated
    item {
      SettingsCard(title = "Interval Pembaruan Otomatis") {
        val intervals = listOf(0 to "Manual", 5 to "5 mnt", 15 to "15 mnt", 30 to "30 mnt", 60 to "60 mnt")
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          intervals.forEach { (mins, label) ->
            FilterChip(
              selected = settings.refreshIntervalMinutes == mins,
              onClick = { onRefreshIntervalChange(mins) },
              label = { Text(label, maxLines = 1) }
            )
          }
        }
        Spacer(Modifier.height(8.dp))
        Text(
          text = "Sinkronisasi harga terakhir: ${Formatters.dateTime(settings.lastSyncTimestampMs.takeIf { it > 0L })}",
          style = MonoNumberStyle,
          color = mc.mutedText
        )
      }
    }

    // Notifications
    item {
      SettingsCard(title = "Notifikasi Sinyal") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Kirim notifikasi perubahan sinyal",
              style = MaterialTheme.typography.bodyMedium,
              color = cs.onSurface
            )
            Text(
              text = "Aktif saat saham watchlist atau sinyal Sangat Layak Beli berubah",
              style = MaterialTheme.typography.bodySmall,
              color = mc.mutedText
            )
          }
          Switch(
            checked = settings.notificationsEnabled,
            onCheckedChange = { wantEnable ->
              if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              } else {
                onNotificationsToggle(wantEnable)
              }
            },
            modifier = Modifier.testTag("notifications_switch")
          )
        }
      }
    }

    // Universe Management (ISSI & JII70 CSV Update)
    item {
      SettingsCard(title = "Universe Saham ISSI & JII70") {
        Text(
          text = "Terdaftar di Room: $issiCount saham ISSI • $jii70Count saham JII70",
          style = MonoNumberStyle,
          color = cs.onSurface
        )
        Text(
          text = "Pembaruan daftar: ${Formatters.dateTime(settings.universeLastUpdatedMs.takeIf { it > 0L })}",
          style = MaterialTheme.typography.labelSmall,
          color = mc.mutedText
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = { issiCsvLauncher.launch(arrayOf("text/*", "application/csv", "application/octet-stream")) },
            modifier = Modifier.weight(1f)
          ) {
            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Impor ISSI CSV")
          }
          OutlinedButton(
            onClick = { jii70CsvLauncher.launch(arrayOf("text/*", "application/csv", "application/octet-stream")) },
            modifier = Modifier.weight(1f)
          ) {
            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Impor JII70 CSV")
          }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onResetUniverse, modifier = Modifier.fillMaxWidth()) {
          Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Reset ke CSV Bawaan Aplikasi")
        }
      }
    }

    // Data Source & Optional Official BEI Endpoint
    item {
      SettingsCard(title = "Sumber Data (Yahoo Finance & BEI)") {
        Text(
          text = "Secara default aplikasi mengambil harga dan candle historis harian 1 tahun langsung dari Yahoo Finance (.JK dan ^JKSE) tanpa API key palsu. Status data diberi label REAL-TIME, TERTUNDA, atau HISTORIS secara jujur.",
          style = MaterialTheme.typography.bodySmall,
          color = mc.mutedText
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
          value = customEndpoint,
          onValueChange = { customEndpoint = it },
          label = { Text("Endpoint Resmi BEI (HTTPS Opsional)") },
          placeholder = { Text("https://.../quote?symbol={ticker}") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Button(
          onClick = { onSaveCustomBeiEndpoint(customEndpoint) },
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(10.dp)
        ) {
          Text("Simpan Endpoint")
        }
      }
    }

    // Cache & Info
    item {
      SettingsCard(title = "Database Lokal Room") {
        OutlinedButton(onClick = onClearCache, modifier = Modifier.fillMaxWidth()) {
          Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Bersihkan Cache Harga & Candle")
        }
        Spacer(Modifier.height(8.dp))
        Text(
          text = "Data saham, candle historis, berita, watchlist, dan riwayat alert disimpan secara lokal di perangkat menggunakan Room SQLite.",
          style = MaterialTheme.typography.bodySmall,
          color = mc.mutedText
        )
      }
    }

    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun SettingsCard(
  title: String,
  content: @Composable () -> Unit
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  Surface(
    color = cs.surface,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, mc.cardBorder),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = cs.onSurface,
        fontWeight = FontWeight.SemiBold
      )
      Spacer(Modifier.height(10.dp))
      content()
    }
  }
}
