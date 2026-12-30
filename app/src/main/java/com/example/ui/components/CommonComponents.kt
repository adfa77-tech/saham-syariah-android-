package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingFlat
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.DataFreshness
import com.example.domain.model.Recommendation
import com.example.domain.model.StockOverview
import com.example.ui.theme.LocalMarketColors
import com.example.ui.theme.MonoNumberStyle

@Composable
fun FreshnessBadge(
  freshness: DataFreshness,
  modifier: Modifier = Modifier
) {
  val mc = LocalMarketColors.current
  val (bg, fg, dot) = when (freshness) {
    DataFreshness.REAL_TIME -> Triple(mc.bullish.copy(alpha = 0.16f), mc.bullish, mc.bullish)
    DataFreshness.DELAYED -> Triple(mc.warning.copy(alpha = 0.16f), mc.warning, mc.warning)
    DataFreshness.HISTORICAL -> Triple(mc.info.copy(alpha = 0.16f), mc.info, mc.info)
    DataFreshness.UNAVAILABLE -> Triple(mc.neutralBadgeBg, mc.neutralBadgeFg, mc.neutralBadgeFg)
  }

  Surface(
    modifier = modifier,
    color = bg,
    shape = RoundedCornerShape(6.dp)
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      Box(
        modifier = Modifier
          .size(5.dp)
          .clip(CircleShape)
          .background(dot)
      )
      Text(
        text = freshness.label,
        style = MaterialTheme.typography.labelSmall,
        color = fg,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1
      )
    }
  }
}

@Composable
fun RecommendationBadge(
  recommendation: Recommendation,
  modifier: Modifier = Modifier
) {
  val mc = LocalMarketColors.current
  val (bg, fg) = when (recommendation) {
    Recommendation.STRONG_BUY -> mc.bullish.copy(alpha = 0.18f) to mc.bullish
    Recommendation.BUY -> mc.info.copy(alpha = 0.16f) to mc.info
    Recommendation.SELL -> mc.bearish.copy(alpha = 0.16f) to mc.bearish
    Recommendation.NO_RECOMMENDATION -> mc.neutralBadgeBg to mc.neutralBadgeFg
  }

  Surface(
    modifier = modifier,
    color = bg,
    shape = RoundedCornerShape(6.dp)
  ) {
    Text(
      text = recommendation.label,
      style = MaterialTheme.typography.labelSmall,
      color = fg,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
    )
  }
}

@Composable
fun IndexTagChip(text: String, highlighted: Boolean = false) {
  val cs = MaterialTheme.colorScheme
  val bg = if (highlighted) cs.primaryContainer else cs.surfaceVariant
  val fg = if (highlighted) cs.onPrimaryContainer else cs.onSurfaceVariant
  Surface(color = bg, shape = RoundedCornerShape(5.dp)) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = fg,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
    )
  }
}

@Composable
fun ScorePill(score: Int?, modifier: Modifier = Modifier) {
  val mc = LocalMarketColors.current
  val color = when {
    score == null -> mc.mutedText
    score >= 76 -> mc.bullish
    score >= 60 -> mc.info
    score <= 35 -> mc.bearish
    else -> mc.warning
  }

  Surface(
    modifier = modifier,
    color = color.copy(alpha = 0.14f),
    shape = RoundedCornerShape(8.dp),
    border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
      Text(
        text = score?.toString() ?: Formatters.NA,
        style = MonoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
        color = color
      )
      Text(
        text = "SKOR",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
        color = color.copy(alpha = 0.85f)
      )
    }
  }
}

@Composable
fun StockListCard(
  stock: StockOverview,
  onClick: () -> Unit,
  onToggleWatchlist: () -> Unit,
  modifier: Modifier = Modifier,
  extraSubtitle: String? = null
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  val chgPct = stock.changePercent
  val chgColor = when {
    chgPct == null -> mc.mutedText
    chgPct > 0 -> mc.bullish
    chgPct < 0 -> mc.bearish
    else -> mc.mutedText
  }

  GlowCard(
    onClick = onClick,
    modifier = modifier
      .fillMaxWidth()
      .testTag("stock_card_${stock.ticker}"),
    containerColor = cs.surface,
    shape = MaterialTheme.shapes.medium
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        ScorePill(score = stock.technical.technicalScore)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = stock.ticker,
              style = MonoNumberStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
              color = cs.onSurface
            )
            if (stock.isJii70) IndexTagChip("JII70", highlighted = true)
            if (stock.isIssi) IndexTagChip("ISSI", highlighted = false)
          }
          Text(
            text = stock.name,
            style = MaterialTheme.typography.bodySmall,
            color = mc.mutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = Formatters.rupiah(stock.price),
            style = MonoNumberStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
            color = cs.onSurface
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            val trendIcon = when {
              chgPct == null -> null
              chgPct > 0 -> Icons.Rounded.TrendingUp
              chgPct < 0 -> Icons.Rounded.TrendingDown
              else -> Icons.Rounded.TrendingFlat
            }
            if (trendIcon != null) {
              Icon(
                imageVector = trendIcon,
                contentDescription = null,
                tint = chgColor,
                modifier = Modifier.size(14.dp)
              )
              Spacer(Modifier.width(2.dp))
            }
            Text(
              text = Formatters.percent(chgPct),
              style = MonoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
              color = chgColor
            )
          }
        }
        IconButton(
          onClick = onToggleWatchlist,
          modifier = Modifier.testTag("watchlist_toggle_${stock.ticker}")
        ) {
          Icon(
            imageVector = if (stock.isWatchlist) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
            contentDescription = if (stock.isWatchlist) "Hapus dari watchlist" else "Tambah ke watchlist",
            tint = if (stock.isWatchlist) cs.primary else mc.mutedText,
            modifier = Modifier.size(20.dp)
          )
        }
      }

      Spacer(Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        MiniMetric("O", Formatters.rupiah(stock.open))
        MiniMetric("H", Formatters.rupiah(stock.high))
        MiniMetric("L", Formatters.rupiah(stock.low))
        MiniMetric("Vol", Formatters.volumeCompact(stock.volume))
        MiniMetric("RVol", Formatters.relativeVolume(stock.technical.relativeVolume))
      }

      Spacer(Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          RecommendationBadge(stock.technical.recommendation)
          FreshnessBadge(stock.freshness)
        }
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          if (stock.technical.rsi14 != null) {
            Text(
              text = "RSI ${Formatters.number1(stock.technical.rsi14)}",
              style = MonoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
              color = mc.mutedText
            )
          }
          StockbitLinkChip(ticker = stock.ticker)
        }
      }

      if (!extraSubtitle.isNullOrBlank()) {
        Spacer(Modifier.height(6.dp))
        Text(
          text = extraSubtitle,
          style = MaterialTheme.typography.bodySmall,
          color = cs.primary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

fun stockbitUrl(ticker: String): String =
  "https://stockbit.com/symbol/${ticker.trim().uppercase()}"

fun openStockbit(context: Context, ticker: String) {
  runCatching {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(stockbitUrl(ticker))))
  }
}

/**
 * Aesthetic Surface card that displays a radiant luminous glow, warm highlighted border,
 * and subtle tactile press scale when tapped.
 */
@Composable
fun GlowCard(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  shape: Shape = MaterialTheme.shapes.medium,
  containerColor: Color = MaterialTheme.colorScheme.surface,
  baseBorderColor: Color = LocalMarketColors.current.cardBorder,
  glowColor: Color = LocalMarketColors.current.glowAccent,
  content: @Composable () -> Unit
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val glowElevation by animateDpAsState(
    targetValue = if (isPressed) 18.dp else 0.dp,
    animationSpec = tween(durationMillis = if (isPressed) 110 else 320),
    label = "card_glow_elevation"
  )
  val borderColor by animateColorAsState(
    targetValue = if (isPressed) glowColor.copy(alpha = 0.92f) else baseBorderColor,
    animationSpec = tween(durationMillis = if (isPressed) 110 else 320),
    label = "card_glow_border"
  )
  val borderWidth by animateDpAsState(
    targetValue = if (isPressed) 2.dp else 1.dp,
    animationSpec = tween(durationMillis = if (isPressed) 110 else 320),
    label = "card_glow_border_width"
  )
  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.985f else 1f,
    animationSpec = tween(durationMillis = if (isPressed) 90 else 220),
    label = "card_press_scale"
  )
  val overlayAlpha by animateFloatAsState(
    targetValue = if (isPressed) 0.14f else 0f,
    animationSpec = tween(durationMillis = if (isPressed) 90 else 280),
    label = "card_glow_overlay"
  )

  Surface(
    modifier = modifier
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .shadow(
        elevation = glowElevation,
        shape = shape,
        ambientColor = glowColor,
        spotColor = glowColor,
        clip = false
      )
      .clip(shape)
      .clickable(
        interactionSource = interactionSource,
        indication = androidx.compose.material3.ripple(color = glowColor),
        onClick = onClick
      ),
    color = containerColor,
    shape = shape,
    border = BorderStroke(borderWidth, borderColor)
  ) {
    Box {
      content()
      if (overlayAlpha > 0f) {
        Box(
          modifier = Modifier
            .matchParentSize()
            .background(glowColor.copy(alpha = overlayAlpha))
        )
      }
    }
  }
}

@Composable
fun StockbitLinkChip(
  ticker: String,
  modifier: Modifier = Modifier,
  label: String = "Stockbit"
) {
  val context = LocalContext.current
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  Surface(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(8.dp))
      .clickable { openStockbit(context, ticker) }
      .semantics { contentDescription = "Buka $ticker di Stockbit" }
      .testTag("stockbit_link_${ticker.uppercase()}"),
    shape = RoundedCornerShape(8.dp),
    color = mc.info.copy(alpha = 0.14f),
    border = BorderStroke(1.dp, mc.info.copy(alpha = 0.45f))
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = cs.onSurface,
        maxLines = 1
      )
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
        contentDescription = null,
        tint = mc.info,
        modifier = Modifier.size(12.dp)
      )
    }
  }
}

@Composable
private fun MiniMetric(label: String, value: String) {
  val mc = LocalMarketColors.current
  val cs = MaterialTheme.colorScheme
  Column {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = mc.mutedText
    )
    Text(
      text = value,
      style = MonoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
      color = cs.onSurface
    )
  }
}

@Composable
fun SectionHeader(
  title: String,
  subtitle: String? = null,
  action: @Composable (() -> Unit)? = null
) {
  val cs = MaterialTheme.colorScheme
  val mc = LocalMarketColors.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = cs.onSurface
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = mc.mutedText
        )
      }
    }
    action?.invoke()
  }
}
