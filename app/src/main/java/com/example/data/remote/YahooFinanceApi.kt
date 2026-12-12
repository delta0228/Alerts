package com.example.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

data class YahooChartResponse(
    val chart: YahooChartPayload? = null
)

data class YahooChartPayload(
    val result: List<YahooChartResult>? = null,
    val error: YahooChartError? = null
)

data class YahooChartError(
    val code: String? = null,
    val description: String? = null
)

data class YahooChartResult(
    val meta: YahooChartMeta? = null,
    val timestamp: List<Long?>? = null,
    val indicators: YahooIndicators? = null
)

data class YahooChartMeta(
    val currency: String? = null,
    val symbol: String? = null,
    val exchangeName: String? = null,
    val fullExchangeName: String? = null,
    val shortName: String? = null,
    val longName: String? = null,
    val regularMarketPrice: Double? = null,
    val chartPreviousClose: Double? = null,
    val previousClose: Double? = null,
    val regularMarketPreviousClose: Double? = null,
    val regularMarketDayHigh: Double? = null,
    val regularMarketDayLow: Double? = null,
    val regularMarketVolume: Long? = null,
    val fiftyTwoWeekHigh: Double? = null,
    val fiftyTwoWeekLow: Double? = null,
    val regularMarketTime: Long? = null
)

data class YahooIndicators(
    val quote: List<YahooQuoteSeries>? = null
)

data class YahooQuoteSeries(
    val open: List<Double?>? = null,
    val high: List<Double?>? = null,
    val low: List<Double?>? = null,
    val close: List<Double?>? = null,
    val volume: List<Long?>? = null
)

data class YahooSearchResponse(
    val quotes: List<YahooSearchQuote>? = null,
    val news: List<YahooNewsItem>? = null
)

data class YahooNewsItem(
    val uuid: String? = null,
    val title: String? = null,
    val publisher: String? = null,
    val link: String? = null,
    val providerPublishTime: Long? = null
)

data class YahooSearchQuote(
    val symbol: String? = null,
    val shortname: String? = null,
    val longname: String? = null,
    val exchange: String? = null,
    val quoteType: String? = null
)

interface YahooFinanceApi {
    @GET("v8/finance/chart/{symbol}")
    suspend fun getChart(
        @Path("symbol") symbol: String,
        @Query("interval") interval: String,
        @Query("range") range: String,
        @Query("includePrePost") includePrePost: Boolean = false
    ): YahooChartResponse

    @GET("v8/finance/chart/{symbol}")
    suspend fun getChartByPeriod(
        @Path("symbol") symbol: String,
        @Query("interval") interval: String,
        @Query("period1") period1: Long,
        @Query("period2") period2: Long,
        @Query("includePrePost") includePrePost: Boolean = false
    ): YahooChartResponse

    @GET("v1/finance/search")
    suspend fun searchSymbols(
        @Query("q") query: String,
        @Query("quotesCount") quotesCount: Int = 10,
        @Query("newsCount") newsCount: Int = 0
    ): YahooSearchResponse
}
