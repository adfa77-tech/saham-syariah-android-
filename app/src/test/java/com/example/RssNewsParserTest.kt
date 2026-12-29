package com.example

import com.example.data.remote.RssNewsParser
import com.example.domain.model.NewsItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RssNewsParserTest {

  @Test
  fun testParseGoogleNewsRssExtractsSourceAndCleansHeadline() {
    val xml = """
      <?xml version="1.0" encoding="UTF-8"?>
      <rss version="2.0">
        <channel>
          <item>
            <title>Saham TLKM Menguat di Tengah Kinerja Kuartal III - CNBC Indonesia</title>
            <link>https://news.google.com/rss/articles/sample1</link>
            <pubDate>Fri, 20 Dec 2026 08:30:00 GMT</pubDate>
            <source url="https://www.cnbcindonesia.com">CNBC Indonesia</source>
          </item>
          <item>
            <title>Prospek Dividen Telkom Tahun Depan - Kontan</title>
            <link>https://news.google.com/rss/articles/sample2</link>
            <pubDate>Sat, 21 Dec 2026 09:00:00 GMT</pubDate>
          </item>
        </channel>
      </rss>
    """.trimIndent()

    val parsed = RssNewsParser.parseRss(xml, "TLKM", "Google News ID")
    assertEquals(2, parsed.size)
    assertEquals("CNBC Indonesia", parsed[0].publisher)
    assertEquals("Saham TLKM Menguat di Tengah Kinerja Kuartal III", parsed[0].title)
    assertTrue(parsed[0].publishedAtMs > 0L)
    assertEquals("Kontan", parsed[1].publisher)
    assertEquals("Prospek Dividen Telkom Tahun Depan", parsed[1].title)
  }

  @Test
  fun testMergeAndDeduplicateOrdersNewestFirst() {
    val a = listOf(
      NewsItem("1", "TLKM", "Laba TLKM Naik Tajam", "Kontan", "https://a", 1000L),
      NewsItem("2", "TLKM", "Rencana Ekspansi Data Center", "Bisnis.com", "https://b", 3000L)
    )
    val b = listOf(
      NewsItem("3", "TLKM", "Laba TLKM Naik Tajam!", "Yahoo Finance", "https://c", 2000L)
    )
    val merged = RssNewsParser.mergeAndDeduplicate(a, b)
    assertEquals(2, merged.size)
    assertEquals("Rencana Ekspansi Data Center", merged[0].title)
    assertEquals("Laba TLKM Naik Tajam", merged[1].title)
  }
}
