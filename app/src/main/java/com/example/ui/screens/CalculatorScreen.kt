package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppSettings
import com.example.domain.technical.TechnicalCalculator
import com.example.ui.components.Formatters
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.MonoNumberStyle
import com.example.ui.viewmodel.CalculatorPreset

@Composable
fun CalculatorScreen(
  preset: CalculatorPreset,
  settings: AppSettings,
  onSaveFees: (Double, Double) -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current

  var buyPriceText by remember { mutableStateOf(preset.buyPrice) }
  var sellPriceText by remember { mutableStateOf(preset.sellPrice) }
  var stopLossText by remember { mutableStateOf(preset.stopLossPrice) }
  var lotsText by remember { mutableStateOf(preset.lots.ifBlank { "10" }) }
  var buyFeeText by remember { mutableStateOf(settings.brokerBuyFeePct.toString()) }
  var sellFeeText by remember { mutableStateOf(settings.brokerSellFeePct.toString()) }

  LaunchedEffect(preset) {
    if (preset.ticker.isNotBlank()) {
      buyPriceText = preset.buyPrice
      sellPriceText = preset.sellPrice
      stopLossText = preset.stopLossPrice
      lotsText = preset.lots.ifBlank { "10" }
    }
  }

  val buyPrice = buyPriceText.replace(',', '.').toDoubleOrNull()
  val sellPrice = sellPriceText.replace(',', '.').toDoubleOrNull()
  val slPrice = stopLossText.replace(',', '.').toDoubleOrNull()
  val lots = lotsText.toLongOrNull() ?: 0L
  val buyFee = buyFeeText.replace(',', '.').toDoubleOrNull() ?: 0.15
  val sellFee = sellFeeText.replace(',', '.').toDoubleOrNull() ?: 0.25

  val result = remember(buyPrice, sellPrice, slPrice, lots, buyFee, sellFee) {
    if (buyPrice != null && sellPrice != null && buyPrice > 0.0 && sellPrice > 0.0 && lots > 0L) {
      TechnicalCalculator.calculateProfitAfterFees(
        buyPrice = buyPrice,
        sellPrice = sellPrice,
        lots = lots,
        buyFeePct = buyFee,
        sellFeePct = sellFee,
        stopLossPrice = slPrice
      )
    } else null
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(cs.background)
      .testTag("calculator_screen"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Column {
        Text(
          text = "Kalkulator Profit Broker",
          style = MaterialTheme.typography.headlineMedium,
          color = cs.onBackground
        )
        Text(
          text = if (preset.ticker.isNotBlank()) {
            "Preset emiten ${preset.ticker} • 1 lot = 100 lembar BEI"
          } else {
            "Hitung untung/rugi bersih setelah fee beli & fee jual (1 lot = 100 lembar)"
          },
          style = MaterialTheme.typography.bodySmall,
          color = mc.mutedText
        )
      }
    }

    item {
      Surface(
        color = cs.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, mc.cardBorder),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = buyPriceText,
              onValueChange = { buyPriceText = it },
              label = { Text("Harga Beli (Rp)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier
                .weight(1f)
                .testTag("calc_buy_price_input")
            )
            OutlinedTextField(
              value = sellPriceText,
              onValueChange = { sellPriceText = it },
              label = { Text("Target Jual (Rp)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier
                .weight(1f)
                .testTag("calc_sell_price_input")
            )
          }

          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = lotsText,
              onValueChange = { lotsText = it },
              label = { Text("Jumlah Lot") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier
                .weight(1f)
                .testTag("calc_lots_input")
            )
            OutlinedTextField(
              value = stopLossText,
              onValueChange = { stopLossText = it },
              label = { Text("Stop Loss (Opsional)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
          }

          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = buyFeeText,
              onValueChange = {
                buyFeeText = it
                val b = it.replace(',', '.').toDoubleOrNull()
                if (b != null) onSaveFees(b, sellFee)
              },
              label = { Text("Fee Beli (%)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
              value = sellFeeText,
              onValueChange = {
                sellFeeText = it
                val s = it.replace(',', '.').toDoubleOrNull()
                if (s != null) onSaveFees(buyFee, s)
              },
              label = { Text("Fee Jual (%)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
          }
          Text(
            text = "Default sekuritas BEI: Fee Beli 0,15% • Fee Jual 0,25% (termasuk PPh final 0,1%).",
            style = MaterialTheme.typography.labelSmall,
            color = mc.mutedText
          )
        }
      }
    }

    item {
      Surface(
        color = cs.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
          1.dp,
          if (result == null) mc.cardBorder
          else if (result.netProfit >= 0) mc.bullish.copy(alpha = 0.45f)
          else mc.bearish.copy(alpha = 0.45f)
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("calc_result_card")
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Ringkasan Estimasi Bersih",
            style = MaterialTheme.typography.titleMedium,
            color = cs.onSurface
          )
          if (result == null) {
            Text(
              text = "Masukkan Harga Beli, Target Jual, dan Jumlah Lot untuk menghitung profit bersih (N/A).",
              style = MaterialTheme.typography.bodySmall,
              color = mc.mutedText
            )
          } else {
            val profitColor = if (result.netProfit >= 0) mc.bullish else mc.bearish
            Text(
              text = Formatters.rupiah(result.netProfit, withPrefix = true),
              style = MonoNumberStyle.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
              color = profitColor
            )
            Text(
              text = "Return Bersih: ${Formatters.percent(result.netReturnPct)}  •  ${result.lots} lot (${result.shares} lbr)",
              style = MonoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
              color = profitColor
            )
            HorizontalDivider(color = mc.cardBorder, modifier = Modifier.padding(vertical = 4.dp))
            CalcLine("Nilai Beli Kotor", Formatters.rupiah(result.grossBuy, withPrefix = true))
            CalcLine("Biaya Broker Beli (${Formatters.number2(result.buyFeePct)}%)", Formatters.rupiah(result.buyFeeAmount, withPrefix = true))
            CalcLine("Total Modal Keluar", Formatters.rupiah(result.totalCost, withPrefix = true), bold = true)
            Spacer(Modifier.height(4.dp))
            CalcLine("Nilai Jual Kotor", Formatters.rupiah(result.grossSell, withPrefix = true))
            CalcLine("Biaya Broker Jual (${Formatters.number2(result.sellFeePct)}%)", Formatters.rupiah(result.sellFeeAmount, withPrefix = true))
            CalcLine("Hasil Jual Bersih", Formatters.rupiah(result.netProceeds, withPrefix = true), bold = true)
            HorizontalDivider(color = mc.cardBorder, modifier = Modifier.padding(vertical = 4.dp))
            CalcLine("Harga Break-Even (BEP)", Formatters.rupiah(result.breakEvenPrice, withPrefix = true), accent = mc.warning)
            if (result.stopLossNetLoss != null && result.stopLossPrice != null) {
              CalcLine(
                "Risiko Stop Loss (${Formatters.rupiah(result.stopLossPrice)})",
                "${Formatters.rupiah(result.stopLossNetLoss, withPrefix = true)} (${Formatters.percent(result.stopLossReturnPct)})",
                accent = mc.bearish
              )
            }
          }
        }
      }
    }

    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun CalcLine(
  label: String,
  value: String,
  bold: Boolean = false,
  accent: androidx.compose.ui.graphics.Color? = null
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = LocalMarketColors.current.mutedText,
      fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal
    )
    Text(
      text = value,
      style = MonoNumberStyle.copy(
        fontSize = 13.sp,
        fontWeight = if (bold || accent != null) FontWeight.Bold else FontWeight.Medium
      ),
      color = accent ?: MaterialTheme.colorScheme.onSurface
    )
  }
}
