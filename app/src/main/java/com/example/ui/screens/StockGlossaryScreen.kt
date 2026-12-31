package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.unit.sp
import com.example.domain.glossary.GlossaryCategory
import com.example.domain.glossary.GlossaryTerm
import com.example.domain.glossary.StockGlossaryRepository
import com.example.ui.components.GlowCard
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.MonoNumberStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockGlossaryScreen(
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  val allTerms = StockGlossaryRepository.allTerms

  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf(GlossaryCategory.ALL) }
  var expandedId by remember { mutableStateOf<String?>(allTerms.firstOrNull()?.id) }

  val filteredTerms = remember(searchQuery, selectedCategory) {
    val q = searchQuery.trim()
    allTerms.filter { item ->
      val catMatch = selectedCategory == GlossaryCategory.ALL || item.category == selectedCategory
      val qMatch = q.isEmpty() ||
        item.term.contains(q, ignoreCase = true) ||
        (item.shortCode?.contains(q, ignoreCase = true) == true) ||
        item.definition.contains(q, ignoreCase = true) ||
        item.example.contains(q, ignoreCase = true) ||
        (item.formula?.contains(q, ignoreCase = true) == true)
      catMatch && qMatch
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(cs.background)
      .testTag("stock_glossary_screen")
  ) {
    TopAppBar(
      colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.background),
      navigationIcon = {
        IconButton(onClick = onBack, modifier = Modifier.testTag("glossary_back_button")) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
        }
      },
      title = {
        Column {
          Text(
            text = "Kamus Istilah Saham",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "${filteredTerms.size} dari ${allTerms.size} istilah BEI, teknikal & syariah",
            style = MaterialTheme.typography.labelSmall,
            color = mc.mutedText
          )
        }
      }
    )

    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      placeholder = { Text("Cari istilah (mis. ARA, PER, MACD, HAKA)...") },
      leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
      trailingIcon = {
        if (searchQuery.isNotEmpty()) {
          IconButton(onClick = { searchQuery = "" }) {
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
        .padding(horizontal = 16.dp, vertical = 6.dp)
        .testTag("glossary_search_input")
    )

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      GlossaryCategory.entries.forEach { cat ->
        val count = remember(cat) {
          if (cat == GlossaryCategory.ALL) allTerms.size else allTerms.count { it.category == cat }
        }
        FilterChip(
          selected = selectedCategory == cat,
          onClick = { selectedCategory = cat },
          label = { Text("${cat.label} ($count)", maxLines = 1) },
          modifier = Modifier.testTag("glossary_cat_${cat.name.lowercase()}")
        )
      }
    }

    if (filteredTerms.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(32.dp),
        contentAlignment = Alignment.Center
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Icon(
            imageVector = Icons.Rounded.AutoStories,
            contentDescription = null,
            tint = mc.mutedText,
            modifier = Modifier.size(44.dp)
          )
          Spacer(Modifier.height(10.dp))
          Text(
            text = "Istilah tidak ditemukan",
            style = MaterialTheme.typography.titleMedium,
            color = cs.onSurface
          )
          Text(
            text = "Coba kata kunci lain atau tampilkan semua kategori.",
            style = MaterialTheme.typography.bodySmall,
            color = mc.mutedText
          )
          Spacer(Modifier.height(12.dp))
          Button(onClick = {
            searchQuery = ""
            selectedCategory = GlossaryCategory.ALL
          }) {
            Text("Reset Pencarian")
          }
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        items(filteredTerms, key = { it.id }) { item ->
          val isExpanded = expandedId == item.id || searchQuery.trim().length >= 2
          GlossaryTermCard(
            item = item,
            expanded = isExpanded,
            onClick = {
              expandedId = if (expandedId == item.id) null else item.id
            }
          )
        }
        item { Spacer(Modifier.height(16.dp)) }
      }
    }
  }
}

@Composable
private fun GlossaryTermCard(
  item: GlossaryTerm,
  expanded: Boolean,
  onClick: () -> Unit
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  val accent = when (item.category) {
    GlossaryCategory.BASIC -> mc.info
    GlossaryCategory.IDX -> cs.primary
    GlossaryCategory.TECHNICAL -> mc.bullish
    GlossaryCategory.BANDAR -> mc.warning
    GlossaryCategory.FUNDAMENTAL -> mc.info
    GlossaryCategory.ACTION -> mc.glowAccent
    GlossaryCategory.SYARIAH -> mc.bullish
    GlossaryCategory.RISK -> mc.bearish
    GlossaryCategory.ALL -> cs.primary
  }

  GlowCard(
    onClick = onClick,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("glossary_card_${item.id}"),
    shape = RoundedCornerShape(14.dp),
    containerColor = cs.surface,
    baseBorderColor = if (expanded) accent.copy(alpha = 0.6f) else mc.cardBorder,
    glowColor = accent
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            if (!item.shortCode.isNullOrBlank()) {
              Surface(
                color = accent.copy(alpha = 0.18f),
                shape = RoundedCornerShape(6.dp)
              ) {
                Text(
                  text = item.shortCode,
                  style = MonoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                  color = accent,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
              }
            }
            Text(
              text = item.category.label,
              style = MaterialTheme.typography.labelSmall,
              color = mc.mutedText
            )
          }
          Spacer(Modifier.height(3.dp))
          Text(
            text = item.term,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = cs.onSurface
          )
        }
        Icon(
          imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
          contentDescription = if (expanded) "Tutup definisi" else "Buka definisi",
          tint = mc.mutedText,
          modifier = Modifier.size(22.dp)
        )
      }

      AnimatedVisibility(visible = expanded) {
        Column(
          modifier = Modifier.padding(top = 8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            text = item.definition,
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurface
          )

          item.formula?.let { formula ->
            Surface(
              color = cs.primaryContainer.copy(alpha = 0.28f),
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Icon(
                  imageVector = Icons.Rounded.Functions,
                  contentDescription = null,
                  tint = cs.primary,
                  modifier = Modifier.size(16.dp)
                )
                Text(
                  text = formula,
                  style = MonoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                  color = cs.primary
                )
              }
            }
          }

          Surface(
            color = cs.surfaceVariant.copy(alpha = 0.55f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Text(
                text = "Contoh Praktis",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = mc.bullish
              )
              Spacer(Modifier.height(2.dp))
              Text(
                text = item.example,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = cs.onSurface
              )
            }
          }
        }
      }
    }
  }
}
