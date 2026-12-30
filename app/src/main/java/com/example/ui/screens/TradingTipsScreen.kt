package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.tips.AntiBoncosSimulationResult
import com.example.domain.tips.AntiBoncosSimulator
import com.example.domain.tips.TenTradeSimulationResult
import com.example.domain.tips.TipCategory
import com.example.domain.tips.TradingTip
import com.example.domain.tips.TradingTipsRepository
import com.example.ui.components.Formatters
import com.example.ui.components.GlowCard
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.MonoNumberStyle
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TradingTipsScreen(
  buyFeePct: Double,
  sellFeePct: Double,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current

  var selectedTab by remember { mutableIntStateOf(0) } // 0 = Tips & Contoh, 1 = Simulator
  var selectedCategory by remember { mutableStateOf(TipCategory.ALL) }
  var expandedTipId by remember { mutableStateOf<String?>(TradingTipsRepository.allTips.first().id) }

  // Simulator state (can be pre-filled from any trader example card)
  var capitalText by remember { mutableStateOf("10000000") }
  var riskPct by remember { mutableFloatStateOf(1.0f) }
  var entryText by remember { mutableStateOf("2000") }
  var slText by remember { mutableStateOf("1900") }
  var tpText by remember { mutableStateOf("2250") }
  var winRatePct by remember { mutableFloatStateOf(40f) }
  var activeSimLabel by remember { mutableStateOf("Contoh default: Swing Breakout VCP") }

  val filteredTips = remember(selectedCategory) {
    if (selectedCategory == TipCategory.ALL) {
      TradingTipsRepository.allTips
    } else {
      TradingTipsRepository.allTips.filter { it.category == selectedCategory }
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(cs.background)
      .testTag("trading_tips_screen")
  ) {
    TopAppBar(
      colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.background),
      navigationIcon = {
        IconButton(onClick = onBack, modifier = Modifier.testTag("tips_back_button")) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
        }
      },
      title = {
        Column {
          Text(
            text = "Tips & Trik Anti Boncos",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "Strategi harian & swing dari trader sukses",
            style = MaterialTheme.typography.labelSmall,
            color = mc.mutedText
          )
        }
      }
    )

    PrimaryTabRow(
      selectedTabIndex = selectedTab,
      containerColor = cs.background
    ) {
      Tab(
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        text = {
          Text(
            text = "Tips & Contoh",
            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium
          )
        },
        icon = { Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp)) },
        modifier = Modifier.testTag("tips_tab_guides")
      )
      Tab(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        text = {
          Text(
            text = "Simulator",
            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium
          )
        },
        icon = { Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp)) },
        modifier = Modifier.testTag("tips_tab_simulator")
      )
    }

    if (selectedTab == 0) {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // Honest educational notice
        item {
          Surface(
            color = cs.primaryContainer.copy(alpha = 0.25f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.Top
            ) {
              Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = "Seluruh angka contoh di halaman ini bersifat edukasi ilustratif (bukan harga live & bukan ajakan beli/jual). Sesuaikan selalu dengan profil risiko dan fee broker Anda (beli ${Formatters.number2(buyFeePct)}% / jual ${Formatters.number2(sellFeePct)}%).",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurface
              )
            }
          }
        }

        // Category filter chips
        item {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            TipCategory.entries.forEach { cat ->
              FilterChip(
                selected = selectedCategory == cat,
                onClick = { selectedCategory = cat },
                label = { Text(cat.label, maxLines = 1) },
                modifier = Modifier.testTag("tips_filter_${cat.name.lowercase()}")
              )
            }
          }
        }

        // Drawdown Recovery Reality Card
        item {
          DrawdownRecoveryCard()
        }

        // Trader Principle Cards
        items(filteredTips, key = { it.id }) { tip ->
          val isExpanded = expandedTipId == tip.id
          TraderTipCard(
            tip = tip,
            buyFeePct = buyFeePct,
            sellFeePct = sellFeePct,
            expanded = isExpanded,
            onToggleExpand = {
              expandedTipId = if (isExpanded) null else tip.id
            },
            onLoadIntoSimulator = {
              capitalText = tip.example.defaultCapital.toLong().toString()
              riskPct = tip.example.riskPct.toFloat()
              entryText = tip.example.entryPrice.toLong().toString()
              slText = tip.example.stopLoss.toLong().toString()
              tpText = tip.example.target2.toLong().toString()
              activeSimLabel = "${tip.traderName}: ${tip.example.title}"
              selectedTab = 1
            }
          )
        }

        item { Spacer(Modifier.height(16.dp)) }
      }
    } else {
      val capitalVal = capitalText.filter { it.isDigit() }.toDoubleOrNull() ?: 0.0
      val entryVal = entryText.filter { it.isDigit() }.toDoubleOrNull() ?: 0.0
      val slVal = slText.filter { it.isDigit() }.toDoubleOrNull() ?: 0.0
      val tpVal = tpText.filter { it.isDigit() }.toDoubleOrNull() ?: 0.0

      val sim = remember(capitalVal, riskPct, entryVal, slVal, tpVal, buyFeePct, sellFeePct) {
        AntiBoncosSimulator.simulate(
          capitalRp = capitalVal,
          riskPct = riskPct.toDouble(),
          entryPrice = entryVal,
          stopLossPrice = slVal,
          targetPrice = tpVal,
          buyFeePct = buyFeePct,
          sellFeePct = sellFeePct
        )
      }

      val tenTradeSim = remember(capitalVal, riskPct, winRatePct, sim.riskRewardRatio) {
        val rr = if (sim.isValid && sim.riskRewardRatio > 0.0) sim.riskRewardRatio else 2.0
        AntiBoncosSimulator.simulateTenTrades(
          startingCapitalRp = capitalVal.coerceAtLeast(1_000_000.0),
          riskPctPerTrade = riskPct.toDouble(),
          winRatePct = winRatePct.toDouble(),
          rewardToRisk = rr
        )
      }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // Active scenario label
        item {
          Surface(
            color = cs.surfaceVariant,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, mc.cardBorder),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(Icons.Rounded.Shield, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
              Text(
                text = "Skenario aktif: $activeSimLabel",
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurface,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
              )
            }
          }
        }

        // Inputs Card
        item {
          Surface(
            color = cs.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, mc.cardBorder),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Text(
                text = "Input Simulasi Position Sizing (Anti Boncos)",
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurface
              )

              val presets = listOf(
                "1 jt" to "1000000",
                "5 jt" to "5000000",
                "10 jt" to "10000000",
                "25 jt" to "25000000",
                "50 jt" to "50000000",
                "100 jt" to "100000000"
              )
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                presets.forEach { (label, amount) ->
                  FilterChip(
                    selected = capitalText == amount,
                    onClick = { capitalText = amount },
                    label = { Text(label) }
                  )
                }
              }

              OutlinedTextField(
                value = capitalText,
                onValueChange = { input -> capitalText = input.filter { it.isDigit() }.take(12) },
                label = { Text("Modal Trading (Rp)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = cs.primary,
                  unfocusedBorderColor = mc.cardBorder
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("sim_capital_input")
              )

              Column {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "Risiko Maksimal per Trade",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurface
                  )
                  Text(
                    text = "${Formatters.number1(riskPct.toDouble())}% (${Formatters.rupiah(capitalVal * riskPct / 100.0, withPrefix = true)})",
                    style = MonoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    color = when {
                      riskPct <= 1.5f -> mc.bullish
                      riskPct <= 2.5f -> mc.warning
                      else -> mc.bearish
                    }
                  )
                }
                Slider(
                  value = riskPct,
                  onValueChange = { riskPct = (it * 2f).roundToInt() / 2f },
                  valueRange = 0.5f..5.0f,
                  steps = 8,
                  colors = SliderDefaults.colors(
                    thumbColor = cs.primary,
                    activeTrackColor = cs.primary
                  ),
                  modifier = Modifier.testTag("sim_risk_slider")
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                OutlinedTextField(
                  value = entryText,
                  onValueChange = { entryText = it.filter { ch -> ch.isDigit() }.take(7) },
                  label = { Text("Entry (Rp)") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  modifier = Modifier
                    .weight(1f)
                    .testTag("sim_entry_input")
                )
                OutlinedTextField(
                  value = slText,
                  onValueChange = { slText = it.filter { ch -> ch.isDigit() }.take(7) },
                  label = { Text("Stop Loss") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  modifier = Modifier
                    .weight(1f)
                    .testTag("sim_sl_input")
                )
                OutlinedTextField(
                  value = tpText,
                  onValueChange = { tpText = it.filter { ch -> ch.isDigit() }.take(7) },
                  label = { Text("Target TP") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  modifier = Modifier
                    .weight(1f)
                    .testTag("sim_tp_input")
                )
              }
              Text(
                text = "Perhitungan otomatis menyertakan fee beli ${Formatters.number2(buyFeePct)}% & fee jual ${Formatters.number2(sellFeePct)}% (1 lot = 100 lembar).",
                style = MaterialTheme.typography.labelSmall,
                color = mc.mutedText
              )
            }
          }
        }

        // Simulation Result & All-in Comparison Card
        item {
          SimulationResultCard(sim = sim)
        }

        // 10-Trade Win Rate vs R:R Simulation Card
        item {
          TenTradeExpectancyCard(
            winRatePct = winRatePct,
            onWinRateChange = { winRatePct = it },
            rewardToRisk = if (sim.isValid && sim.riskRewardRatio > 0.0) sim.riskRewardRatio else 2.0,
            result = tenTradeSim
          )
        }

        item { Spacer(Modifier.height(16.dp)) }
      }
    }
  }
}

@Composable
private fun DrawdownRecoveryCard() {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  val rows = listOf(10.0, 20.0, 30.0, 50.0)

  Surface(
    color = cs.surface,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, mc.cardBorder),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = mc.warning, modifier = Modifier.size(20.dp))
        Text(
          text = "Kenapa Harus Cut Loss? (Matematika Balik Modal)",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = cs.onSurface
        )
      }
      Spacer(Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        rows.forEach { dd ->
          val need = AntiBoncosSimulator.recoveryGainNeededPct(dd)
          val accent = if (dd >= 30.0) mc.bearish else mc.warning
          Surface(
            color = accent.copy(alpha = 0.12f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
            modifier = Modifier.weight(1f)
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Text(
                text = "Rugi -${dd.toInt()}%",
                style = MonoNumberStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = mc.bearish
              )
              Spacer(Modifier.height(2.dp))
              Text(
                text = "+${need.roundToInt()}%",
                style = MonoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                color = cs.onSurface
              )
              Text(
                text = "balik modal",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = mc.mutedText,
                maxLines = 1
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TraderTipCard(
  tip: TradingTip,
  buyFeePct: Double,
  sellFeePct: Double,
  expanded: Boolean,
  onToggleExpand: () -> Unit,
  onLoadIntoSimulator: () -> Unit
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  val catColor = when (tip.category) {
    TipCategory.DAYTRADE -> mc.info
    TipCategory.SWING -> cs.primary
    TipCategory.RISK -> mc.bullish
    TipCategory.ALL -> cs.primary
  }

  val exampleSim = remember(tip, buyFeePct, sellFeePct) {
    AntiBoncosSimulator.simulate(
      capitalRp = tip.example.defaultCapital,
      riskPct = tip.example.riskPct,
      entryPrice = tip.example.entryPrice,
      stopLossPrice = tip.example.stopLoss,
      targetPrice = tip.example.target2,
      buyFeePct = buyFeePct,
      sellFeePct = sellFeePct
    )
  }

  GlowCard(
    onClick = onToggleExpand,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("tip_card_${tip.id}"),
    shape = RoundedCornerShape(16.dp),
    containerColor = cs.surface,
    baseBorderColor = if (expanded) catColor.copy(alpha = 0.65f) else mc.cardBorder,
    glowColor = catColor
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Surface(
              color = catColor.copy(alpha = 0.16f),
              shape = RoundedCornerShape(6.dp)
            ) {
              Text(
                text = tip.category.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = catColor,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
              )
            }
            Text(
              text = tip.traderName,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = cs.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          Spacer(Modifier.height(4.dp))
          Text(
            text = tip.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = cs.onSurface
          )
          Text(
            text = tip.traderBadge,
            style = MaterialTheme.typography.labelSmall,
            color = mc.mutedText
          )
        }
        Icon(
          imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
          contentDescription = if (expanded) "Tutup detail" else "Buka detail",
          tint = mc.mutedText,
          modifier = Modifier.size(22.dp)
        )
      }

      AnimatedVisibility(visible = expanded) {
        Column(modifier = Modifier.padding(top = 10.dp)) {
          Surface(
            color = cs.surfaceVariant.copy(alpha = 0.65f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = "“${tip.quote}”",
              style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
              color = cs.onSurface,
              modifier = Modifier.padding(10.dp)
            )
          }

          Spacer(Modifier.height(10.dp))
          Text(
            text = "Aturan Praktis:",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = cs.onSurface
          )
          Spacer(Modifier.height(4.dp))
          tip.rules.forEach { rule ->
            Row(
              modifier = Modifier.padding(vertical = 2.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.Top
            ) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = mc.bullish,
                modifier = Modifier
                  .padding(top = 2.dp)
                  .size(14.dp)
              )
              Text(
                text = rule,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurface
              )
            }
          }

          Spacer(Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Surface(
              color = mc.bearish.copy(alpha = 0.1f),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, mc.bearish.copy(alpha = 0.3f)),
              modifier = Modifier.weight(1f)
            ) {
              Column(modifier = Modifier.padding(8.dp)) {
                Text(
                  text = "Penyebab Boncos",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = mc.bearish
                )
                Spacer(Modifier.height(2.dp))
                Text(
                  text = tip.boncosMistake,
                  style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                  color = cs.onSurface
                )
              }
            }
            Surface(
              color = mc.bullish.copy(alpha = 0.1f),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, mc.bullish.copy(alpha = 0.3f)),
              modifier = Modifier.weight(1f)
            ) {
              Column(modifier = Modifier.padding(8.dp)) {
                Text(
                  text = "Cara Anti Boncos",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = mc.bullish
                )
                Spacer(Modifier.height(2.dp))
                Text(
                  text = tip.antiBoncosAction,
                  style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                  color = cs.onSurface
                )
              }
            }
          }

          // Example IDX trade block
          Spacer(Modifier.height(10.dp))
          HorizontalDivider(color = mc.cardBorder)
          Spacer(Modifier.height(10.dp))

          Text(
            text = tip.example.title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = cs.primary
          )
          Text(
            text = "${tip.example.setupLabel} • Modal ${Formatters.rupiah(tip.example.defaultCapital, withPrefix = true)} (Risiko ${Formatters.number1(tip.example.riskPct)}%)",
            style = MaterialTheme.typography.labelSmall,
            color = mc.mutedText
          )
          Spacer(Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            MiniLevelBox("Entry", Formatters.rupiah(tip.example.entryPrice), mc.info, Modifier.weight(1f))
            MiniLevelBox("SL", Formatters.rupiah(tip.example.stopLoss), mc.bearish, Modifier.weight(1f))
            MiniLevelBox("TP1", Formatters.rupiah(tip.example.target1), mc.bullish, Modifier.weight(1f))
            MiniLevelBox("TP2", Formatters.rupiah(tip.example.target2), mc.bullish, Modifier.weight(1f))
          }
          Spacer(Modifier.height(8.dp))
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(cs.surfaceVariant.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
              .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column {
              Text("Lot Aman", style = MaterialTheme.typography.labelSmall, color = mc.mutedText)
              Text(
                text = "${exampleSim.recommendedLots} lot",
                style = MonoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                color = cs.onSurface
              )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("Jika Kena SL", style = MaterialTheme.typography.labelSmall, color = mc.mutedText)
              Text(
                text = "-${Formatters.rupiah(exampleSim.netLossIfSlRp, withPrefix = true)}",
                style = MonoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                color = mc.bearish
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text("Jika Kena TP2", style = MaterialTheme.typography.labelSmall, color = mc.mutedText)
              Text(
                text = "+${Formatters.rupiah(exampleSim.netProfitIfTpRp, withPrefix = true)}",
                style = MonoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                color = mc.bullish
              )
            }
          }
          Spacer(Modifier.height(6.dp))
          Text(
            text = "✓ ${tip.example.outcomeWinNote}",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = mc.bullish
          )
          Text(
            text = "• ${tip.example.outcomeLossNote}",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = mc.mutedText
          )

          Spacer(Modifier.height(10.dp))
          Button(
            onClick = onLoadIntoSimulator,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("load_sim_${tip.id}")
          ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Uji Contoh Ini di Simulator")
          }
        }
      }
    }
  }
}

@Composable
private fun SimulationResultCard(sim: AntiBoncosSimulationResult) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current

  Surface(
    color = cs.surface,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, mc.cardBorder),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("sim_result_card")
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      if (!sim.isValid) {
        Text(
          text = sim.errorMessage ?: "Input simulasi belum valid.",
          style = MaterialTheme.typography.bodyMedium,
          color = mc.bearish
        )
        return@Column
      }

      val (rrLabel, rrColor) = when {
        sim.riskRewardRatio >= 2.0 -> "IDEAL (≥ 1:2)" to mc.bullish
        sim.riskRewardRatio >= 1.5 -> "CUKUP (≥ 1:1,5)" to mc.warning
        else -> "BERISIKO (< 1:1,5)" to mc.bearish
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = "Rekomendasi Lot Anti Boncos",
            style = MaterialTheme.typography.labelLarge,
            color = mc.mutedText
          )
          Text(
            text = "${sim.recommendedLots} lot (${sim.recommendedLots * 100} lembar)",
            style = MonoNumberStyle.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
            color = cs.primary
          )
        }
        Surface(
          color = rrColor.copy(alpha = 0.16f),
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, rrColor.copy(alpha = 0.45f))
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.End
          ) {
            Text(
              text = "R:R 1 : ${Formatters.number2(sim.riskRewardRatio)}",
              style = MonoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
              color = rrColor
            )
            Text(
              text = rrLabel,
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
              color = rrColor
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        MiniLevelBox(
          label = "Jarak SL",
          value = "-${Formatters.number2(sim.stopLossPct)}%",
          accent = mc.bearish,
          modifier = Modifier.weight(1f)
        )
        MiniLevelBox(
          label = "Potensi TP",
          value = "+${Formatters.number2(sim.targetGainPct)}%",
          accent = mc.bullish,
          modifier = Modifier.weight(1f)
        )
        MiniLevelBox(
          label = "Nilai Beli",
          value = Formatters.rupiah(sim.totalCostRp, withPrefix = false),
          accent = mc.info,
          modifier = Modifier.weight(1f)
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Surface(
          color = mc.bearish.copy(alpha = 0.12f),
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, mc.bearish.copy(alpha = 0.35f)),
          modifier = Modifier.weight(1f)
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text("Rugi Bersih jika SL", style = MaterialTheme.typography.labelSmall, color = mc.bearish)
            Text(
              text = "-${Formatters.rupiah(sim.netLossIfSlRp, withPrefix = true)}",
              style = MonoNumberStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
              color = mc.bearish
            )
            Text(
              text = "${Formatters.number2(sim.actualRiskPctOfCapital)}% dari modal",
              style = MaterialTheme.typography.labelSmall,
              color = mc.mutedText
            )
          }
        }
        Surface(
          color = mc.bullish.copy(alpha = 0.12f),
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, mc.bullish.copy(alpha = 0.35f)),
          modifier = Modifier.weight(1f)
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text("Untung Bersih jika TP", style = MaterialTheme.typography.labelSmall, color = mc.bullish)
            Text(
              text = "+${Formatters.rupiah(sim.netProfitIfTpRp, withPrefix = true)}",
              style = MonoNumberStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
              color = mc.bullish
            )
            Text(
              text = "Sisa kas ${Formatters.rupiah(sim.remainingCashRp, withPrefix = true)}",
              style = MaterialTheme.typography.labelSmall,
              color = mc.mutedText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }

      HorizontalDivider(color = mc.cardBorder)

      Text(
        text = "Perbandingan: Anti Boncos vs All-In 100% Modal",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = cs.onSurface
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Column(
          modifier = Modifier
            .weight(1f)
            .background(mc.bullish.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
            .padding(10.dp)
        ) {
          Text("Lot Aman (${sim.recommendedLots} lot)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = mc.bullish)
          Text(
            text = "Rugi -${Formatters.rupiah(sim.netLossIfSlRp, withPrefix = true)}",
            style = MonoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
            color = cs.onSurface
          )
          Text(
            text = "Tahan ${sim.lossesToLose20PctSafe}x SL beruntun sebelum turun 20%",
            style = MaterialTheme.typography.labelSmall,
            color = mc.mutedText
          )
        }
        Column(
          modifier = Modifier
            .weight(1f)
            .background(mc.bearish.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
            .padding(10.dp)
        ) {
          Text("All-In (${sim.allInLots} lot)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = mc.bearish)
          Text(
            text = "Rugi -${Formatters.rupiah(sim.allInLossRp, withPrefix = true)}",
            style = MonoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
            color = mc.bearish
          )
          Text(
            text = "Drawdown -${Formatters.number2(sim.allInDrawdownPct)}% • Tahan hanya ${sim.lossesToLose20PctAllIn}x SL",
            style = MaterialTheme.typography.labelSmall,
            color = mc.mutedText
          )
        }
      }
    }
  }
}

@Composable
private fun TenTradeExpectancyCard(
  winRatePct: Float,
  onWinRateChange: (Float) -> Unit,
  rewardToRisk: Double,
  result: TenTradeSimulationResult
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  val isProfit = result.netProfitRp >= 0.0
  val lineColor = if (isProfit) mc.bullish else mc.bearish

  Surface(
    color = cs.surface,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, mc.cardBorder),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("sim_ten_trade_card")
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = "Simulasi 10 Transaksi (Win Rate vs R:R 1:${Formatters.number2(rewardToRisk)})",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = cs.onSurface
      )
      Text(
        text = "Buktikan kenapa rasio untung/rugi lebih penting daripada selalu benar.",
        style = MaterialTheme.typography.labelSmall,
        color = mc.mutedText
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text("Win Rate", style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
        Text(
          text = "${winRatePct.roundToInt()}% (${result.winCount} menang / ${result.lossCount} kalah)",
          style = MonoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
          color = cs.primary
        )
      }
      Slider(
        value = winRatePct,
        onValueChange = { onWinRateChange((it / 10f).roundToInt() * 10f) },
        valueRange = 10f..90f,
        steps = 7,
        colors = SliderDefaults.colors(
          thumbColor = cs.primary,
          activeTrackColor = cs.primary
        ),
        modifier = Modifier.testTag("sim_winrate_slider")
      )

      // Equity curve Canvas
      if (result.equityCurve.size >= 2) {
        Canvas(
          modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .background(cs.surfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .padding(8.dp)
        ) {
          val minV = result.equityCurve.minOrNull() ?: 0.0
          val maxV = result.equityCurve.maxOrNull() ?: 1.0
          val span = (maxV - minV).coerceAtLeast(1.0)
          val startV = result.equityCurve.first()
          fun toY(v: Double): Float = (size.height - ((v - minV) / span) * size.height * 0.84f - size.height * 0.08f).toFloat()

          val startY = toY(startV)
          drawLine(
            color = mc.chartGrid,
            start = Offset(0f, startY),
            end = Offset(size.width, startY),
            strokeWidth = 1.4f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
          )

          val step = size.width / (result.equityCurve.size - 1).coerceAtLeast(1)
          val path = Path()
          val fill = Path()
          result.equityCurve.forEachIndexed { i, v ->
            val x = i * step
            val y = toY(v)
            if (i == 0) {
              path.moveTo(x, y)
              fill.moveTo(x, size.height)
              fill.lineTo(x, y)
            } else {
              path.lineTo(x, y)
              fill.lineTo(x, y)
            }
            drawCircle(color = lineColor, radius = 4f, center = Offset(x, y))
          }
          fill.lineTo(size.width, size.height)
          fill.close()
          drawPath(
            path = fill,
            brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.25f), Color.Transparent))
          )
          drawPath(path, color = lineColor, style = Stroke(width = 2.6f, cap = StrokeCap.Round))
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column {
          Text("Modal Akhir", style = MaterialTheme.typography.labelSmall, color = mc.mutedText)
          Text(
            text = Formatters.rupiah(result.endingCapitalRp, withPrefix = true),
            style = MonoNumberStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
            color = cs.onSurface
          )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text("Expectancy", style = MaterialTheme.typography.labelSmall, color = mc.mutedText)
          Text(
            text = "${if (result.expectancyPerTradeR >= 0) "+" else ""}${Formatters.number2(result.expectancyPerTradeR)}R",
            style = MonoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
            color = lineColor
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          Text("Hasil Bersih", style = MaterialTheme.typography.labelSmall, color = mc.mutedText)
          Text(
            text = Formatters.percent(result.netReturnPct, signed = true),
            style = MonoNumberStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
            color = lineColor
          )
        }
      }
    }
  }
}

@Composable
private fun MiniLevelBox(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(8.dp),
    color = accent.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.32f))
  ) {
    Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
      Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = accent)
      Text(
        text = value,
        style = MonoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}
