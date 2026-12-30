package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Candle
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.RelativeStrengthResult
import com.example.domain.model.SupportResistanceLevels
import com.example.domain.model.TechnicalSnapshot
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.MonoNumberStyle
import kotlin.math.max
import kotlin.math.min

/**
 * Interactive Candlestick Chart with Volume histogram, optional overlays
 * (MA20, MA50, MA200, BB, VWAP), Support/Resistance levels, Entry/TP/SL levels,
 * timeframe-aware axis formatting, and touch crosshair scrubbing.
 */
@Composable
fun CandlestickChart(
  candles: List<Candle>,
  technical: TechnicalSnapshot,
  showMa20: Boolean,
  showMa50: Boolean,
  showMa200: Boolean,
  showBollinger: Boolean,
  showVwap: Boolean,
  showTradeLevels: Boolean,
  modifier: Modifier = Modifier,
  timeframe: ChartTimeframe = ChartTimeframe.M6,
  showSupportResistance: Boolean = true,
  supportResistance: SupportResistanceLevels = SupportResistanceLevels()
) {
  val mc = LocalMarketColors.current
  val cs = MaterialTheme.colorScheme
  val displayCount = min(160, candles.size)
  val startIdx = (candles.size - displayCount).coerceAtLeast(0)
  val visibleCandles = remember(candles, startIdx) { candles.drop(startIdx) }

  var selectedIndex by remember(visibleCandles) { mutableStateOf<Int?>(null) }

  if (visibleCandles.isEmpty()) {
    Box(
      modifier = modifier
        .fillMaxWidth()
        .height(240.dp)
        .background(cs.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = "Data candlestick ${timeframe.fullTitle.lowercase()} belum tersedia (N/A)",
        style = MaterialTheme.typography.bodySmall,
        color = mc.mutedText
      )
    }
    return
  }

  val activeCandle = selectedIndex?.let { visibleCandles.getOrNull(it) } ?: visibleCandles.last()

  fun formatScrubTime(ms: Long): String = when (timeframe) {
    ChartTimeframe.D1 -> Formatters.dateTimeShort(ms)
    ChartTimeframe.W1 -> Formatters.dateTimeShort(ms)
    else -> Formatters.dateFull(ms)
  }

  fun formatAxisTime(ms: Long): String = when {
    timeframe == ChartTimeframe.D1 -> Formatters.timeShort(ms)
    timeframe == ChartTimeframe.W1 -> Formatters.dateShort(ms)
    timeframe.showYear -> Formatters.monthYearShort(ms)
    else -> Formatters.dateShort(ms)
  }

  Column(modifier = modifier.fillMaxWidth()) {
    // Live scrub readout
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 6.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = formatScrubTime(activeCandle.timestampMs),
        style = MonoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
        color = cs.onSurface
      )
      Text(
        text = "O:${Formatters.rupiah(activeCandle.open)}  H:${Formatters.rupiah(activeCandle.high)}  L:${Formatters.rupiah(activeCandle.low)}  C:${Formatters.rupiah(activeCandle.close)}",
        style = MonoNumberStyle.copy(fontSize = 10.sp),
        color = mc.mutedText
      )
    }

    val ma20Vis = technical.ma20Series.takeLast(visibleCandles.size)
    val ma50Vis = technical.ma50Series.takeLast(visibleCandles.size)
    val ma200Vis = technical.ma200Series.takeLast(visibleCandles.size)
    val bbUpVis = technical.bbUpperSeries.takeLast(visibleCandles.size)
    val bbLowVis = technical.bbLowerSeries.takeLast(visibleCandles.size)
    val vwapVis = technical.vwapSeries.takeLast(visibleCandles.size)

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(256.dp)
    ) {
      Canvas(
        modifier = Modifier
          .fillMaxSize()
          .pointerInput(visibleCandles.size) {
            detectTapGestures { offset ->
              val step = size.width.toFloat() / visibleCandles.size.coerceAtLeast(1)
              val idx = (offset.x / step).toInt().coerceIn(0, visibleCandles.lastIndex)
              selectedIndex = idx
            }
          }
          .pointerInput(visibleCandles.size) {
            detectHorizontalDragGestures(
              onDragEnd = { },
              onHorizontalDrag = { change, _ ->
                val step = size.width.toFloat() / visibleCandles.size.coerceAtLeast(1)
                val idx = (change.position.x / step).toInt().coerceIn(0, visibleCandles.lastIndex)
                selectedIndex = idx
              }
            )
          }
      ) {
        val chartHeight = size.height * 0.78f
        val volTop = size.height * 0.82f
        val volHeight = size.height * 0.17f

        var minPrice = visibleCandles.minOf { it.low }
        var maxPrice = visibleCandles.maxOf { it.high }

        if (showBollinger) {
          bbLowVis.filterNotNull().minOrNull()?.let { minPrice = min(minPrice, it) }
          bbUpVis.filterNotNull().maxOrNull()?.let { maxPrice = max(maxPrice, it) }
        }
        if (showTradeLevels) {
          technical.stopLoss?.let { minPrice = min(minPrice, it) }
          technical.targetProfit1?.let { maxPrice = max(maxPrice, it) }
        }
        if (showSupportResistance) {
          val candleSpan = (maxPrice - minPrice).coerceAtLeast(1.0)
          listOfNotNull(
            supportResistance.support2,
            supportResistance.support1,
            supportResistance.resistance1,
            supportResistance.resistance2
          ).forEach { lvl ->
            if (lvl in (minPrice - candleSpan * 0.35)..(maxPrice + candleSpan * 0.35)) {
              minPrice = min(minPrice, lvl)
              maxPrice = max(maxPrice, lvl)
            }
          }
        }

        val priceRange = (maxPrice - minPrice).coerceAtLeast(1.0)
        val pad = priceRange * 0.07
        val yMin = minPrice - pad
        val yMax = maxPrice + pad
        val ySpan = (yMax - yMin).coerceAtLeast(1.0)

        fun priceToY(p: Double): Float {
          val ratio = (p - yMin) / ySpan
          return (chartHeight - (ratio * chartHeight)).toFloat()
        }

        // Horizontal grid lines
        val gridDash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
        for (g in 0..3) {
          val y = chartHeight * g / 3f
          drawLine(
            color = mc.chartGrid,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1f,
            pathEffect = gridDash
          )
        }

        // Bollinger band shading
        if (showBollinger && bbUpVis.size == visibleCandles.size && bbLowVis.size == visibleCandles.size) {
          val step = size.width / visibleCandles.size
          val fillPath = Path()
          var started = false
          var lastValidIdx = -1
          for (i in visibleCandles.indices) {
            val u = bbUpVis[i]
            val l = bbLowVis[i]
            if (u != null && l != null) {
              val x = i * step + step / 2f
              val y = priceToY(u)
              if (!started) {
                fillPath.moveTo(x, y)
                started = true
              } else {
                fillPath.lineTo(x, y)
              }
              lastValidIdx = i
            }
          }
          if (started && lastValidIdx >= 0) {
            for (i in lastValidIdx downTo 0) {
              val l = bbLowVis[i]
              if (l != null) {
                val x = i * step + step / 2f
                fillPath.lineTo(x, priceToY(l))
              }
            }
            fillPath.close()
            drawPath(fillPath, color = mc.bbLine.copy(alpha = 0.09f))
          }
        }

        val maxVol = visibleCandles.maxOf { it.volume }.coerceAtLeast(1L).toDouble()
        val slotW = size.width / visibleCandles.size
        val candleW = (slotW * 0.64f).coerceIn(1.8f, 14f)

        // Draw candles & volume bars
        visibleCandles.forEachIndexed { idx, c ->
          val cx = idx * slotW + slotW / 2f
          val isBull = c.close >= c.open
          val color = if (isBull) mc.candleUp else mc.candleDown

          // Wick
          drawLine(
            color = color,
            start = Offset(cx, priceToY(c.high)),
            end = Offset(cx, priceToY(c.low)),
            strokeWidth = 1.5f
          )

          // Body
          val bodyTop = priceToY(max(c.open, c.close))
          val bodyBottom = priceToY(min(c.open, c.close))
          val bodyH = (bodyBottom - bodyTop).coerceAtLeast(1.8f)
          drawRect(
            color = color,
            topLeft = Offset(cx - candleW / 2f, bodyTop),
            size = Size(candleW, bodyH)
          )

          // Volume bar
          val vRatio = (c.volume.toDouble() / maxVol).toFloat().coerceIn(0f, 1f)
          val vh = (vRatio * volHeight).coerceAtLeast(1.5f)
          drawRect(
            color = color.copy(alpha = 0.42f),
            topLeft = Offset(cx - candleW / 2f, volTop + (volHeight - vh)),
            size = Size(candleW, vh)
          )
        }

        // Overlay line helper
        fun drawLineOverlay(series: List<Double?>, lineColor: Color, width: Float = 2.2f) {
          if (series.size != visibleCandles.size) return
          val path = Path()
          var started = false
          for (i in series.indices) {
            val v = series[i] ?: continue
            val x = i * slotW + slotW / 2f
            val y = priceToY(v)
            if (!started) {
              path.moveTo(x, y)
              started = true
            } else {
              path.lineTo(x, y)
            }
          }
          if (started) {
            drawPath(path, color = lineColor, style = Stroke(width = width, cap = StrokeCap.Round))
          }
        }

        if (showBollinger) {
          drawLineOverlay(bbUpVis, mc.bbLine.copy(alpha = 0.7f), 1.4f)
          drawLineOverlay(bbLowVis, mc.bbLine.copy(alpha = 0.7f), 1.4f)
        }
        if (showMa20) drawLineOverlay(ma20Vis, mc.ma20, 2.2f)
        if (showMa50) drawLineOverlay(ma50Vis, mc.ma50, 2.2f)
        if (showMa200) drawLineOverlay(ma200Vis, mc.ma200, 2.2f)
        if (showVwap) drawLineOverlay(vwapVis, mc.vwap, 2.0f)

        // Support & Resistance horizontal dashed lines with pill labels
        if (showSupportResistance) {
          val srDash = PathEffect.dashPathEffect(floatArrayOf(12f, 7f), 0f)
          val textPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            textSize = 9.5.sp.toPx()
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
            color = cs.onSurface.toArgb()
          }
          val bgPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            style = android.graphics.Paint.Style.FILL
          }

          fun drawSrLevel(tag: String, price: Double?, lineColor: Color, alpha: Float) {
            if (price == null) return
            val y = priceToY(price)
            if (y !in 0f..chartHeight) return
            drawLine(
              color = lineColor.copy(alpha = alpha),
              start = Offset(0f, y),
              end = Offset(size.width, y),
              strokeWidth = 1.6f,
              pathEffect = srDash
            )
            val label = "$tag ${Formatters.rupiah(price)}"
            val textW = textPaint.measureText(label)
            val padX = 5.dp.toPx()
            val padY = 2.dp.toPx()
            val fm = textPaint.fontMetrics
            val boxH = (fm.descent - fm.ascent) + padY * 2
            val boxLeft = 2.dp.toPx()
            val boxTop = (y - boxH / 2f).coerceIn(0f, (chartHeight - boxH).coerceAtLeast(0f))
            bgPaint.color = cs.surface.copy(alpha = 0.88f).toArgb()
            textPaint.color = lineColor.toArgb()
            val rect = android.graphics.RectF(boxLeft, boxTop, boxLeft + textW + padX * 2, boxTop + boxH)
            drawContext.canvas.nativeCanvas.drawRoundRect(rect, 6f, 6f, bgPaint)
            drawContext.canvas.nativeCanvas.drawText(
              label,
              boxLeft + padX,
              boxTop + padY - fm.ascent,
              textPaint
            )
          }

          drawSrLevel("R2", supportResistance.resistance2, mc.candleDown, 0.72f)
          drawSrLevel("R1", supportResistance.resistance1, mc.candleDown, 0.92f)
          drawSrLevel("S1", supportResistance.support1, mc.candleUp, 0.92f)
          drawSrLevel("S2", supportResistance.support2, mc.candleUp, 0.72f)
        }

        // Entry / TP / SL horizontal guides
        if (showTradeLevels) {
          val levelDash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
          technical.targetProfit1?.let { tp ->
            val y = priceToY(tp)
            if (y in 0f..chartHeight) {
              drawLine(mc.candleUp, Offset(0f, y), Offset(size.width, y), 1.8f, pathEffect = levelDash)
            }
          }
          technical.entryPrice?.let { en ->
            val y = priceToY(en)
            if (y in 0f..chartHeight) {
              drawLine(mc.info, Offset(0f, y), Offset(size.width, y), 1.8f, pathEffect = levelDash)
            }
          }
          technical.stopLoss?.let { sl ->
            val y = priceToY(sl)
            if (y in 0f..chartHeight) {
              drawLine(mc.candleDown, Offset(0f, y), Offset(size.width, y), 1.8f, pathEffect = levelDash)
            }
          }
        }

        // Crosshair vertical line
        selectedIndex?.let { idx ->
          val cx = idx * slotW + slotW / 2f
          drawLine(
            color = cs.onSurface.copy(alpha = 0.55f),
            start = Offset(cx, 0f),
            end = Offset(cx, size.height),
            strokeWidth = 1.4f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
          )
        }
      }

      // Price scale right labels
      val maxVal = visibleCandles.maxOf { it.high }
      val minVal = visibleCandles.minOf { it.low }
      Text(
        text = Formatters.rupiah(maxVal),
        style = MonoNumberStyle.copy(fontSize = 9.sp),
        color = mc.mutedText,
        modifier = Modifier
          .align(Alignment.TopEnd)
          .background(cs.surface.copy(alpha = 0.78f), RoundedCornerShape(4.dp))
          .padding(horizontal = 4.dp, vertical = 1.dp)
      )
      Text(
        text = Formatters.rupiah(minVal),
        style = MonoNumberStyle.copy(fontSize = 9.sp),
        color = mc.mutedText,
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(bottom = 54.dp)
          .background(cs.surface.copy(alpha = 0.78f), RoundedCornerShape(4.dp))
          .padding(horizontal = 4.dp, vertical = 1.dp)
      )
    }

    Spacer(Modifier.height(4.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        text = formatAxisTime(visibleCandles.first().timestampMs),
        style = MonoNumberStyle.copy(fontSize = 10.sp),
        color = mc.mutedText
      )
      Text(
        text = "Vol: ${Formatters.volumeCompact(activeCandle.volume)}",
        style = MonoNumberStyle.copy(fontSize = 10.sp),
        color = mc.mutedText
      )
      Text(
        text = formatAxisTime(visibleCandles.last().timestampMs),
        style = MonoNumberStyle.copy(fontSize = 10.sp),
        color = mc.mutedText
      )
    }
    Spacer(Modifier.height(4.dp))
    Row(
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      LegendDot(color = mc.candleUp, label = "Naik")
      LegendDot(color = mc.candleDown, label = "Turun")
      if (showSupportResistance) {
        LegendDot(color = mc.candleUp, label = "Support")
        LegendDot(color = mc.candleDown, label = "Resist")
      }
      if (showTradeLevels) {
        LegendDot(color = mc.info, label = "Entry")
      }
    }

    if (showSupportResistance && (supportResistance.support1 != null || supportResistance.resistance1 != null)) {
      Spacer(Modifier.height(6.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(cs.surfaceVariant.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
          .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        SrSummaryChip("S2", supportResistance.support2, mc.candleUp)
        SrSummaryChip("S1", supportResistance.support1, mc.candleUp)
        SrSummaryChip("R1", supportResistance.resistance1, mc.candleDown)
        SrSummaryChip("R2", supportResistance.resistance2, mc.candleDown)
      }
    }
  }
}

@Composable
private fun SrSummaryChip(label: String, value: Double?, accent: Color) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(3.dp)
  ) {
    Text(
      text = label,
      style = MonoNumberStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
      color = accent
    )
    Text(
      text = Formatters.rupiah(value),
      style = MonoNumberStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
      color = MaterialTheme.colorScheme.onSurface
    )
  }
}

/**
 * Dual-line Relative Strength comparison chart (Stock vs IHSG indexed to 100).
 */
@Composable
fun RelativeStrengthChart(
  ticker: String,
  rs: RelativeStrengthResult,
  modifier: Modifier = Modifier
) {
  val mc = LocalMarketColors.current
  val cs = MaterialTheme.colorScheme

  if (rs.stockIndexed.size < 2 || rs.ihsgIndexed.size < 2) {
    Box(
      modifier = modifier
        .fillMaxWidth()
        .height(160.dp)
        .background(cs.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = "Muat IHSG & data historis saham untuk perbandingan RS",
        style = MaterialTheme.typography.bodySmall,
        color = mc.mutedText
      )
    }
    return
  }

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      LegendDot(color = mc.bullish, label = "$ticker (${Formatters.percent(rs.stockReturnPct)})")
      LegendDot(color = mc.info, label = "IHSG (${Formatters.percent(rs.ihsgReturnPct)})")
    }
    Spacer(Modifier.height(8.dp))
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(160.dp)
    ) {
      val allVals = rs.stockIndexed + rs.ihsgIndexed
      val minVal = allVals.minOrNull() ?: 90.0
      val maxVal = allVals.maxOrNull() ?: 110.0
      val span = (maxVal - minVal).coerceAtLeast(1.0)
      val yPad = span * 0.08
      val yMin = minVal - yPad
      val yMax = maxVal + yPad
      val ySpan = (yMax - yMin).coerceAtLeast(1.0)

      fun toY(v: Double): Float = (size.height - ((v - yMin) / ySpan) * size.height).toFloat()

      // Baseline 100
      val baseY = toY(100.0)
      if (baseY in 0f..size.height) {
        drawLine(
          color = mc.chartGrid,
          start = Offset(0f, baseY),
          end = Offset(size.width, baseY),
          strokeWidth = 1.5f,
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
        )
      }

      fun drawSeries(values: List<Double>, color: Color, strokeWidth: Float) {
        val step = size.width / (values.size - 1).coerceAtLeast(1)
        val path = Path()
        values.forEachIndexed { i, v ->
          val x = i * step
          val y = toY(v)
          if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
      }

      drawSeries(rs.ihsgIndexed, mc.info, 2.5f)
      drawSeries(rs.stockIndexed, mc.bullish, 3.0f)
    }
    Spacer(Modifier.height(4.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        text = Formatters.dateShort(rs.timestamps.first()),
        style = MonoNumberStyle.copy(fontSize = 10.sp),
        color = mc.mutedText
      )
      Text(
        text = "Base = 100",
        style = MonoNumberStyle.copy(fontSize = 10.sp),
        color = mc.mutedText
      )
      Text(
        text = Formatters.dateShort(rs.timestamps.last()),
        style = MonoNumberStyle.copy(fontSize = 10.sp),
        color = mc.mutedText
      )
    }
  }
}

/**
 * Compact RSI (14) sub-chart with 70/30 overbought/oversold reference lines.
 */
@Composable
fun RsiSubChart(
  rsiSeries: List<Double?>,
  modifier: Modifier = Modifier,
  maxPoints: Int = 160
) {
  val mc = LocalMarketColors.current
  val visible = rsiSeries.takeLast(maxPoints)
  if (visible.count { it != null } < 2) return

  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(74.dp)
  ) {
    fun toY(v: Double): Float = (size.height - (v.coerceIn(0.0, 100.0) / 100.0) * size.height).toFloat()
    val dash = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
    drawLine(mc.candleDown.copy(alpha = 0.6f), Offset(0f, toY(70.0)), Offset(size.width, toY(70.0)), 1.2f, pathEffect = dash)
    drawLine(mc.chartGrid, Offset(0f, toY(50.0)), Offset(size.width, toY(50.0)), 1f, pathEffect = dash)
    drawLine(mc.candleUp.copy(alpha = 0.6f), Offset(0f, toY(30.0)), Offset(size.width, toY(30.0)), 1.2f, pathEffect = dash)

    val step = size.width / (visible.size - 1).coerceAtLeast(1)
    val path = Path()
    var started = false
    visible.forEachIndexed { i, v ->
      if (v != null) {
        val x = i * step
        val y = toY(v)
        if (!started) {
          path.moveTo(x, y)
          started = true
        } else {
          path.lineTo(x, y)
        }
      }
    }
    if (started) {
      drawPath(path, color = mc.ma200, style = Stroke(width = 2.2f, cap = StrokeCap.Round))
    }
  }
}

/**
 * Compact MACD histogram & signal chart.
 */
@Composable
fun MacdSubChart(
  macdLine: List<Double?>,
  signalLine: List<Double?>,
  histogram: List<Double?>,
  modifier: Modifier = Modifier,
  maxPoints: Int = 160
) {
  val mc = LocalMarketColors.current
  val mVis = macdLine.takeLast(maxPoints)
  val sVis = signalLine.takeLast(maxPoints)
  val hVis = histogram.takeLast(maxPoints)
  val all = (mVis + sVis + hVis).filterNotNull()
  if (all.size < 2) return

  val maxAbs = all.maxOf { kotlin.math.abs(it) }.coerceAtLeast(0.01)

  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(74.dp)
  ) {
    val midY = size.height / 2f
    fun toY(v: Double): Float = (midY - (v / maxAbs) * (midY * 0.85f)).toFloat()

    drawLine(mc.chartGrid, Offset(0f, midY), Offset(size.width, midY), 1.2f)

    val slot = size.width / hVis.size.coerceAtLeast(1)
    hVis.forEachIndexed { i, h ->
      if (h != null) {
        val y = toY(h)
        val top = min(y, midY)
        val bottom = max(y, midY)
        drawRect(
          color = (if (h >= 0) mc.candleUp else mc.candleDown).copy(alpha = 0.68f),
          topLeft = Offset(i * slot + slot * 0.18f, top),
          size = Size((slot * 0.64f).coerceAtLeast(1.5f), (bottom - top).coerceAtLeast(1f))
        )
      }
    }

    fun drawLineSeries(series: List<Double?>, color: Color) {
      val path = Path()
      var started = false
      series.forEachIndexed { i, v ->
        if (v != null) {
          val x = i * slot + slot / 2f
          val y = toY(v)
          if (!started) {
            path.moveTo(x, y)
            started = true
          } else {
            path.lineTo(x, y)
          }
        }
      }
      if (started) drawPath(path, color = color, style = Stroke(width = 2f, cap = StrokeCap.Round))
    }

    drawLineSeries(mVis, mc.info)
    drawLineSeries(sVis, mc.warning)
  }
}

/**
 * Minimal sparkline for IHSG index summary card.
 */
@Composable
fun SparklineChart(
  values: List<Double>,
  isPositive: Boolean,
  modifier: Modifier = Modifier
) {
  val mc = LocalMarketColors.current
  val lineColor = if (isPositive) mc.bullish else mc.bearish
  if (values.size < 2) return

  Canvas(modifier = modifier) {
    val minVal = values.minOrNull() ?: 0.0
    val maxVal = values.maxOrNull() ?: 1.0
    val span = (maxVal - minVal).coerceAtLeast(0.01)
    val step = size.width / (values.size - 1).coerceAtLeast(1)
    val linePath = Path()
    val fillPath = Path()

    values.forEachIndexed { i, v ->
      val x = i * step
      val y = (size.height - ((v - minVal) / span) * size.height * 0.85f - size.height * 0.07f).toFloat()
      if (i == 0) {
        linePath.moveTo(x, y)
        fillPath.moveTo(x, size.height)
        fillPath.lineTo(x, y)
      } else {
        linePath.lineTo(x, y)
        fillPath.lineTo(x, y)
      }
    }
    fillPath.lineTo(size.width, size.height)
    fillPath.close()

    drawPath(
      path = fillPath,
      brush = Brush.verticalGradient(
        listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)
      )
    )
    drawPath(linePath, color = lineColor, style = Stroke(width = 2.6f, cap = StrokeCap.Round))
  }
}

@Composable
private fun LegendDot(color: Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
    Box(
      modifier = Modifier
        .height(3.dp)
        .padding(end = 2.dp)
        .background(color, RoundedCornerShape(2.dp))
    )
    Text(
      text = "● $label",
      style = MonoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
      color = color
    )
  }
}
