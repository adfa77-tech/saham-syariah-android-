package com.example.ui.components

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
  private val idLocale = Locale.forLanguageTag("id-ID")
  private val idSymbols = DecimalFormatSymbols(idLocale).apply {
    groupingSeparator = '.'
    decimalSeparator = ','
  }

  private val intFormat = DecimalFormat("#,##0", idSymbols)
  private val dec1Format = DecimalFormat("#,##0.0", idSymbols)
  private val dec2Format = DecimalFormat("#,##0.00", idSymbols)
  private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy HH:mm", idLocale)
  private val dateShortFormat = SimpleDateFormat("dd MMM", idLocale)
  private val dateFullFormat = SimpleDateFormat("dd MMM yyyy", idLocale)
  private val timeShortFormat = SimpleDateFormat("HH:mm", idLocale)
  private val dateTimeShortFormat = SimpleDateFormat("dd MMM HH:mm", idLocale)
  private val monthYearShortFormat = SimpleDateFormat("MMM yy", idLocale)

  const val NA = "N/A"

  fun rupiah(value: Double?, withPrefix: Boolean = false): String {
    if (value == null || value.isNaN() || value.isInfinite()) return NA
    val formatted = intFormat.format(value)
    return if (withPrefix) "Rp $formatted" else formatted
  }

  fun indexPoints(value: Double?): String {
    if (value == null || value.isNaN() || value.isInfinite()) return NA
    return dec2Format.format(value)
  }

  fun percent(value: Double?, signed: Boolean = true): String {
    if (value == null || value.isNaN() || value.isInfinite()) return NA
    val sign = when {
      signed && value > 0.0 -> "+"
      value < 0.0 -> "-"
      else -> ""
    }
    return "$sign${dec2Format.format(abs(value))}%"
  }

  fun number1(value: Double?): String {
    if (value == null || value.isNaN() || value.isInfinite()) return NA
    return dec1Format.format(value)
  }

  fun number2(value: Double?): String {
    if (value == null || value.isNaN() || value.isInfinite()) return NA
    return dec2Format.format(value)
  }

  fun volumeCompact(volume: Long?): String {
    if (volume == null || volume < 0L) return NA
    return when {
      volume >= 1_000_000_000L -> "${dec2Format.format(volume / 1_000_000_000.0)} M"
      volume >= 1_000_000L -> "${dec2Format.format(volume / 1_000_000.0)} jt"
      volume >= 1_000L -> "${dec1Format.format(volume / 1_000.0)} rb"
      else -> intFormat.format(volume)
    }
  }

  fun relativeVolume(rvol: Double?): String {
    if (rvol == null || rvol.isNaN() || rvol.isInfinite()) return NA
    return "${dec2Format.format(rvol)}x"
  }

  fun dateTime(timestampMs: Long?): String {
    if (timestampMs == null || timestampMs <= 0L) return NA
    return dateTimeFormat.format(Date(timestampMs))
  }

  fun dateShort(timestampMs: Long): String {
    return if (timestampMs > 0L) dateShortFormat.format(Date(timestampMs)) else NA
  }

  fun dateFull(timestampMs: Long): String {
    return if (timestampMs > 0L) dateFullFormat.format(Date(timestampMs)) else NA
  }

  fun timeShort(timestampMs: Long): String {
    return if (timestampMs > 0L) timeShortFormat.format(Date(timestampMs)) else NA
  }

  fun dateTimeShort(timestampMs: Long): String {
    return if (timestampMs > 0L) dateTimeShortFormat.format(Date(timestampMs)) else NA
  }

  fun monthYearShort(timestampMs: Long): String {
    return if (timestampMs > 0L) monthYearShortFormat.format(Date(timestampMs)) else NA
  }
}
