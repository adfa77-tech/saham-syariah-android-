package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.model.ThemeMode

data class MarketColors(
  val bullish: Color,
  val bearish: Color,
  val warning: Color,
  val info: Color,
  val neutralBadgeBg: Color,
  val neutralBadgeFg: Color,
  val mutedText: Color,
  val cardBorder: Color,
  val chartGrid: Color,
  val ma20: Color,
  val ma50: Color,
  val ma200: Color,
  val vwap: Color,
  val bbLine: Color,
  val candleUp: Color,
  val candleDown: Color,
  val glowAccent: Color
)

val LocalMarketColors = compositionLocalOf {
  MarketColors(
    bullish = BullishGreenBright,
    bearish = BearishRed,
    warning = WarningAmber,
    info = InfoCyan,
    neutralBadgeBg = DarkSurfaceVariant,
    neutralBadgeFg = DarkOnSurfaceMuted,
    mutedText = DarkOnSurfaceMuted,
    cardBorder = DarkOutline,
    chartGrid = Color(0xFF52382B),
    ma20 = InfoCyan,
    ma50 = WarningAmber,
    ma200 = PurpleMa,
    vwap = GoldAccent,
    bbLine = Color(0xFFEBD7C8),
    candleUp = CandleUpDark,
    candleDown = CandleDownDark,
    glowAccent = CardGlowDark
  )
}

private val DarkColorScheme = darkColorScheme(
  primary = EmeraldPrimaryDark,
  onPrimary = EmeraldOnPrimaryDark,
  primaryContainer = EmeraldContainerDark,
  onPrimaryContainer = EmeraldOnContainerDark,
  secondary = CyanSecondaryDark,
  onSecondary = DarkBackground,
  secondaryContainer = CyanContainerDark,
  onSecondaryContainer = CyanOnContainerDark,
  tertiary = AmberTertiaryDark,
  onTertiary = DarkBackground,
  tertiaryContainer = AmberContainerDark,
  onTertiaryContainer = AmberOnContainerDark,
  background = DarkBackground,
  onBackground = DarkOnBackground,
  surface = DarkSurface,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkOnSurfaceMuted,
  outline = DarkOutline,
  outlineVariant = Color(0xFF4F3728),
  error = BearishRed,
  onError = Color(0xFF330A18)
)

private val LightColorScheme = lightColorScheme(
  primary = EmeraldPrimaryLight,
  onPrimary = EmeraldOnPrimaryLight,
  primaryContainer = EmeraldContainerLight,
  onPrimaryContainer = EmeraldOnContainerLight,
  secondary = CyanSecondaryLight,
  onSecondary = Color.White,
  secondaryContainer = CyanContainerLight,
  onSecondaryContainer = CyanOnContainerLight,
  tertiary = AmberTertiaryLight,
  onTertiary = Color.White,
  tertiaryContainer = AmberContainerLight,
  onTertiaryContainer = AmberOnContainerLight,
  background = LightBackground,
  onBackground = LightOnBackground,
  surface = LightSurface,
  onSurface = LightOnSurface,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightOnSurfaceMuted,
  outline = LightOutline,
  outlineVariant = Color(0xFFE5EAF2),
  error = BearishRedLight,
  onError = Color.White
)

private val AppShapes = Shapes(
  extraSmall = RoundedCornerShape(6.dp),
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(18.dp),
  extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun Jii70Theme(
  themeMode: ThemeMode = ThemeMode.DARK,
  content: @Composable () -> Unit
) {
  val isDark = when (themeMode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
  }

  val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
  val marketColors = if (isDark) {
    MarketColors(
      bullish = BullishGreenBright,
      bearish = BearishRed,
      warning = WarningAmber,
      info = InfoCyan,
      neutralBadgeBg = DarkSurfaceElevated,
      neutralBadgeFg = DarkOnSurfaceMuted,
      mutedText = DarkOnSurfaceMuted,
      cardBorder = DarkOutline,
      chartGrid = Color(0xFF52382B),
      ma20 = InfoCyan,
      ma50 = WarningAmber,
      ma200 = PurpleMa,
      vwap = GoldAccent,
      bbLine = Color(0xFFEBD7C8),
      candleUp = CandleUpDark,
      candleDown = CandleDownDark,
      glowAccent = CardGlowDark
    )
  } else {
    MarketColors(
      bullish = BullishGreenLight,
      bearish = BearishRedLight,
      warning = WarningAmberLight,
      info = InfoCyanLight,
      neutralBadgeBg = LightSurfaceVariant,
      neutralBadgeFg = LightOnSurface,
      mutedText = LightOnSurfaceMuted,
      cardBorder = LightOutline,
      chartGrid = Color(0xFFD6CCC2),
      ma20 = InfoCyanLight,
      ma50 = WarningAmberLight,
      ma200 = Color(0xFF7B1FA2),
      vwap = Color(0xFF8A5100),
      bbLine = Color(0xFF4A3A2E),
      candleUp = CandleUpLight,
      candleDown = CandleDownLight,
      glowAccent = CardGlowLight
    )
  }

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        WindowCompat.getInsetsController(window, view).apply {
          isAppearanceLightStatusBars = !isDark
          isAppearanceLightNavigationBars = !isDark
        }
      }
    }
  }

  CompositionLocalProvider(LocalMarketColors provides marketColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = AppShapes,
      content = content
    )
  }
}
