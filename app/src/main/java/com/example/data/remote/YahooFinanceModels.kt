package com.example.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class YahooChartResponse(
  val chart: YahooChartContainer? = null
)

@JsonClass(generateAdapter = true)
data class YahooChartContainer(
  val result: List<YahooChartResult>? = null,
  val error: YahooChartError? = null
)

@JsonClass(generateAdapter = true)
data class YahooChartError(
  val code: String? = null,
  val description: String? = null
)

@JsonClass(generateAdapter = true)
data class YahooChartResult(
  val meta: YahooChartMeta? = null,
  val timestamp: List<Long>? = null,
  val indicators: YahooIndicators? = null
)

@JsonClass(generateAdapter = true)
data class YahooChartMeta(
  val currency: String? = null,
  val symbol: String? = null,
  val exchangeName: String? = null,
  val fullExchangeName: String? = null,
  val instrumentType: String? = null,
  val regularMarketPrice: Double? = null,
  val regularMarketDayHigh: Double? = null,
  val regularMarketDayLow: Double? = null,
  val regularMarketVolume: Long? = null,
  val regularMarketTime: Long? = null,
  val chartPreviousClose: Double? = null,
  val previousClose: Double? = null,
  val fiftyTwoWeekHigh: Double? = null,
  val fiftyTwoWeekLow: Double? = null,
  val longName: String? = null,
  val shortName: String? = null,
  val exchangeDataDelayedBy: Int? = null
)

@JsonClass(generateAdapter = true)
data class YahooIndicators(
  val quote: List<YahooQuoteSeries>? = null
)

@JsonClass(generateAdapter = true)
data class YahooQuoteSeries(
  val open: List<Double?>? = null,
  val high: List<Double?>? = null,
  val low: List<Double?>? = null,
  val close: List<Double?>? = null,
  val volume: List<Long?>? = null
)

@JsonClass(generateAdapter = true)
data class YahooSearchResponse(
  val quotes: List<YahooSearchQuote>? = null,
  val news: List<YahooSearchNews>? = null
)

@JsonClass(generateAdapter = true)
data class YahooSearchQuote(
  val symbol: String? = null,
  val shortname: String? = null,
  val longname: String? = null,
  val sector: String? = null,
  val industry: String? = null,
  val exchange: String? = null
)

@JsonClass(generateAdapter = true)
data class YahooSearchNews(
  val uuid: String? = null,
  val title: String? = null,
  val publisher: String? = null,
  val link: String? = null,
  val providerPublishTime: Long? = null
)
