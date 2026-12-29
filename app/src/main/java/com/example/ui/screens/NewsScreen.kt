package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.NewsItem
import com.example.ui.components.Formatters
import com.example.ui.theme.LocalMarketColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsScreen(
  news: List<NewsItem>,
  isLoading: Boolean,
  errorMessage: String?,
  onLoadCategory: (String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  val context = LocalContext.current

  var category by remember { mutableStateOf("SEMUA") }
  var selectedPublisher by remember { mutableStateOf("Semua") }
  var searchQuery by remember { mutableStateOf("") }

  LaunchedEffect(category) {
    onLoadCategory(category)
  }

  val publishers = remember(news) {
    listOf("Semua") + news.map { it.publisher }.filter { it.isNotBlank() }.distinct().sorted()
  }

  val filtered = remember(news, selectedPublisher, searchQuery) {
    val q = searchQuery.trim()
    news.filter { item ->
      val pMatch = selectedPublisher == "Semua" || item.publisher.equals(selectedPublisher, ignoreCase = true)
      val qMatch = q.isEmpty() ||
        item.title.contains(q, ignoreCase = true) ||
        item.publisher.contains(q, ignoreCase = true)
      pMatch && qMatch
    }
  }

  val quickPortals = remember {
    listOf(
      "BEI / IDX" to "https://www.idx.co.id/id/berita/berita",
      "Kontan" to "https://investasi.kontan.co.id",
      "CNBC ID" to "https://www.cnbcindonesia.com/market",
      "Bisnis" to "https://market.bisnis.com",
      "Investor.id" to "https://investor.id/market",
      "Yahoo Finance" to "https://finance.yahoo.com/quote/%5EJKSE/"
    )
  }

  Scaffold(
    modifier = modifier.fillMaxSize().testTag("news_hub_screen"),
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
              text = "Berita Saham Multi-Sumber",
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              color = cs.onBackground
            )
            Text(
              text = "Kontan • CNBC • Bisnis • Investor.id • IDX • Yahoo",
              style = MaterialTheme.typography.labelSmall,
              color = mc.mutedText
            )
          }
        },
        actions = {
          IconButton(
            onClick = { onLoadCategory(category) },
            enabled = !isLoading,
            modifier = Modifier.testTag("news_refresh_button")
          ) {
            if (isLoading) {
              CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = cs.primary)
            } else {
              Icon(Icons.Rounded.Refresh, contentDescription = "Muat ulang berita", tint = cs.primary)
            }
          }
        }
      )
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      // Category Chips
      item {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          listOf("SEMUA" to "Semua Pasar", "ISSI" to "Saham ISSI", "KORPORASI" to "Aksi Korporasi").forEach { (key, label) ->
            FilterChip(
              selected = category == key,
              onClick = {
                selectedPublisher = "Semua"
                category = key
              },
              label = { Text(label) }
            )
          }
        }
      }

      // Search
      item {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Cari kode saham, dividen, IHSG, sumber...") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(Icons.Rounded.Close, contentDescription = "Hapus")
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth()
        )
      }

      // Publisher Filter Chips
      if (publishers.size > 2) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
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
      }

      // Direct News Portals
      item {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          quickPortals.forEach { (label, url) ->
            AssistChip(
              onClick = {
                runCatching {
                  context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
              },
              label = { Text(label, maxLines = 1) },
              trailingIcon = {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
              }
            )
          }
        }
      }

      if (!errorMessage.isNullOrBlank()) {
        item {
          Surface(
            color = cs.error.copy(alpha = 0.16f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, cs.error.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = errorMessage,
              style = MaterialTheme.typography.bodySmall,
              color = cs.onSurface,
              modifier = Modifier.padding(12.dp)
            )
          }
        }
      }

      if (isLoading && filtered.isEmpty()) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
          ) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = cs.primary)
            Spacer(Modifier.size(10.dp))
            Text("Mengambil berita dari berbagai sumber...", color = cs.onSurface)
          }
        }
      } else if (filtered.isEmpty()) {
        item {
          Surface(
            color = cs.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, mc.cardBorder),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = "Belum ada berita yang cocok dengan filter saat ini.",
              style = MaterialTheme.typography.bodySmall,
              color = mc.mutedText,
              modifier = Modifier.padding(20.dp)
            )
          }
        }
      } else {
        items(filtered, key = { it.id }) { item ->
          Surface(
            color = cs.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, mc.cardBorder),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .clickable {
                if (item.url.isNotBlank()) {
                  runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url)))
                  }
                }
              }
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Surface(
                  color = cs.primaryContainer,
                  shape = RoundedCornerShape(6.dp)
                ) {
                  Text(
                    text = item.publisher,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                    color = cs.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    maxLines = 1
                  )
                }
                Text(
                  text = Formatters.dateTime(item.publishedAtMs.takeIf { it > 0L }),
                  style = MaterialTheme.typography.labelSmall,
                  color = mc.mutedText
                )
              }
              Spacer(Modifier.height(8.dp))
              Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = cs.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }

      item { Spacer(Modifier.height(16.dp)) }
    }
  }
}
