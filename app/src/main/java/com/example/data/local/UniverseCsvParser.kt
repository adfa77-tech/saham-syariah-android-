package com.example.data.local

import java.util.Locale

data class ParsedUniverseEntry(
  val ticker: String,
  val name: String,
  val sector: String
)

object UniverseCsvParser {

  private val TICKER_REGEX = Regex("^[A-Z]{4}$")

  /**
   * Parses ISSI CSV format:
   * - `no;ticker;name;sector` (semicolon or comma separated)
   * - Handles UTF-8 BOM, CRLF, and header rows gracefully.
   */
  fun parseIssiCsv(rawContent: String): List<ParsedUniverseEntry> {
    val result = linkedMapOf<String, ParsedUniverseEntry>()
    val clean = stripBom(rawContent)
    clean.lineSequence().forEach { rawLine ->
      val line = rawLine.trim()
      if (line.isBlank()) return@forEach
      val delimiter = if (line.contains(';')) ';' else ','
      val parts = line.split(delimiter).map { it.trim().trim('"') }
      if (parts.isEmpty()) return@forEach

      val entry = when {
        parts.size >= 4 && parts[0].toIntOrNull() != null -> {
          val ticker = normalizeTicker(parts[1])
          ParsedUniverseEntry(
            ticker = ticker,
            name = parts[2].ifBlank { ticker },
            sector = parts[3].ifBlank { "Lainnya" }
          )
        }
        parts.size >= 3 && TICKER_REGEX.matches(normalizeTicker(parts[0])) -> {
          val ticker = normalizeTicker(parts[0])
          ParsedUniverseEntry(
            ticker = ticker,
            name = parts[1].ifBlank { ticker },
            sector = parts[2].ifBlank { "Lainnya" }
          )
        }
        parts.size >= 2 && TICKER_REGEX.matches(normalizeTicker(parts[0])) -> {
          val ticker = normalizeTicker(parts[0])
          ParsedUniverseEntry(
            ticker = ticker,
            name = parts[1].ifBlank { ticker },
            sector = "Lainnya"
          )
        }
        else -> null
      }

      if (entry != null && TICKER_REGEX.matches(entry.ticker)) {
        result[entry.ticker] = entry
      }
    }
    return result.values.toList()
  }

  /**
   * Parses JII70 CSV format:
   * - `ticker;name` (or `no;ticker;name;sector`)
   */
  fun parseJii70Csv(rawContent: String): List<ParsedUniverseEntry> {
    val result = linkedMapOf<String, ParsedUniverseEntry>()
    val clean = stripBom(rawContent)
    clean.lineSequence().forEach { rawLine ->
      val line = rawLine.trim()
      if (line.isBlank()) return@forEach
      val delimiter = if (line.contains(';')) ';' else ','
      val parts = line.split(delimiter).map { it.trim().trim('"') }
      val entry = when {
        parts.size >= 2 && TICKER_REGEX.matches(normalizeTicker(parts[0])) -> {
          val ticker = normalizeTicker(parts[0])
          ParsedUniverseEntry(
            ticker = ticker,
            name = parts[1].ifBlank { ticker },
            sector = parts.getOrNull(2)?.takeIf { it.isNotBlank() } ?: "Lainnya"
          )
        }
        parts.size >= 3 && parts[0].toIntOrNull() != null && TICKER_REGEX.matches(normalizeTicker(parts[1])) -> {
          val ticker = normalizeTicker(parts[1])
          ParsedUniverseEntry(
            ticker = ticker,
            name = parts[2].ifBlank { ticker },
            sector = parts.getOrNull(3)?.takeIf { it.isNotBlank() } ?: "Lainnya"
          )
        }
        parts.size == 1 && TICKER_REGEX.matches(normalizeTicker(parts[0])) -> {
          val ticker = normalizeTicker(parts[0])
          ParsedUniverseEntry(ticker = ticker, name = ticker, sector = "Lainnya")
        }
        else -> null
      }

      if (entry != null && TICKER_REGEX.matches(entry.ticker)) {
        result[entry.ticker] = entry
      }
    }
    return result.values.toList()
  }

  fun normalizeTicker(raw: String): String {
    return raw.trim()
      .removeSuffix(".JK")
      .removeSuffix(".jk")
      .uppercase(Locale.ROOT)
  }

  private fun stripBom(input: String): String {
    return if (input.startsWith("\uFEFF")) input.substring(1) else input
  }
}
