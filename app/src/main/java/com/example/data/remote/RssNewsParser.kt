package com.example.data.remote

import com.example.domain.model.NewsItem
import java.io.ByteArrayInputStream
import java.text.SimpleDateFormat
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

object RssNewsParser {

  private val datePatterns = listOf(
    "EEE, dd MMM yyyy HH:mm:ss zzz",
    "EEE, dd MMM yyyy HH:mm:ss Z",
    "yyyy-MM-dd'T'HH:mm:ss'Z'",
    "yyyy-MM-dd'T'HH:mm:ssXXX"
  )

  fun parseRss(
    xml: String,
    ticker: String,
    defaultPublisher: String = "Google News"
  ): List<NewsItem> {
    if (xml.isBlank()) return emptyList()
    return try {
      val factory = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = false
        runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
      }
      val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
      val items = doc.getElementsByTagName("item")
      val out = mutableListOf<NewsItem>()

      for (i in 0 until items.length) {
        val el = items.item(i) as? Element ?: continue
        val rawTitle = el.childText("title")?.trim().orEmpty()
        if (rawTitle.isBlank()) continue
        val link = el.childText("link")?.trim().orEmpty()
        val source = el.childText("source")?.trim()?.takeIf { it.isNotBlank() }
        val pubDateStr = el.childText("pubDate")?.trim().orEmpty()

        val publisher = source ?: extractTrailingPublisher(rawTitle) ?: defaultPublisher
        val cleanTitle = cleanHeadline(rawTitle, source)
        val publishedMs = parseRssDate(pubDateStr)
        val id = "${ticker}_${(cleanTitle + link).hashCode()}"

        out.add(
          NewsItem(
            id = id,
            ticker = ticker,
            title = cleanTitle,
            publisher = publisher,
            url = link,
            publishedAtMs = publishedMs
          )
        )
      }
      out
    } catch (_: Exception) {
      emptyList()
    }
  }

  /**
   * Deduplicates news from multiple sources by normalized title and sorts newest first.
   */
  fun mergeAndDeduplicate(vararg lists: List<NewsItem>, limit: Int = 25): List<NewsItem> {
    val seen = mutableSetOf<String>()
    val merged = mutableListOf<NewsItem>()
    for (list in lists) {
      for (item in list) {
        val key = item.title
          .lowercase(Locale.ROOT)
          .replace(Regex("[^a-z0-9]+"), " ")
          .trim()
        if (key.length < 6) continue
        if (seen.add(key)) {
          merged.add(item)
        }
      }
    }
    return merged.sortedByDescending { it.publishedAtMs }.take(limit)
  }

  private fun Element.childText(tag: String): String? {
    val nodes = getElementsByTagName(tag)
    if (nodes.length == 0) return null
    return nodes.item(0)?.textContent
  }

  private fun extractTrailingPublisher(title: String): String? {
    val idx = title.lastIndexOf(" - ")
    if (idx <= 10 || idx >= title.length - 3) return null
    return title.substring(idx + 3).trim().takeIf { it.length in 2..40 }
  }

  private fun cleanHeadline(title: String, source: String?): String {
    if (!source.isNullOrBlank() && title.endsWith(" - $source")) {
      return title.removeSuffix(" - $source").trim()
    }
    val idx = title.lastIndexOf(" - ")
    if (idx > 20 && title.length - idx <= 42) {
      return title.substring(0, idx).trim()
    }
    return title
  }

  fun parseRssDate(raw: String): Long {
    if (raw.isBlank()) return 0L
    for (pattern in datePatterns) {
      try {
        val sdf = SimpleDateFormat(pattern, Locale.ENGLISH)
        val parsed = sdf.parse(raw)
        if (parsed != null) return parsed.time
      } catch (_: Exception) {
        // try next pattern
      }
    }
    return 0L
  }
}
