package com.xianmu.app.data.model

data class StockInfo(
    val id: Long = 0,
    val stockCode: String = "",
    val stockName: String = "",
    val market: String? = null,
    val sector: String? = null,
    val industry: String? = null,
    val currentPrice: Double = 0.0,
    val changePct: Double = 0.0,
    val volume: Long = 0,
    val turnover: Double = 0.0,
    val marketCap: Double = 0.0,
    val peRatio: Double = 0.0,
    val pbRatio: Double = 0.0
)

data class FundInfo(
    val id: Long = 0,
    val fundCode: String = "",
    val fundName: String = "",
    val fundType: String? = null,
    val company: String? = null,
    val manager: String? = null,
    val fundSize: Double = 0.0,
    val nav: Double = 0.0,
    val dayGrowth: Double = 0.0,
    val weekGrowth: Double = 0.0,
    val monthGrowth: Double = 0.0,
    val yearGrowth: Double = 0.0
)

data class KlinePoint(
    val date: String = "",
    val open: Double = 0.0,
    val close: Double = 0.0,
    val high: Double = 0.0,
    val low: Double = 0.0,
    val volume: Long = 0
)

data class FundNavPoint(
    val date: String = "",
    val nav: Double = 0.0,
    val accNav: Double = 0.0
)

data class PageData<T>(
    val records: List<T> = emptyList(),
    val total: Long = 0,
    val size: Long = 20,
    val current: Long = 1
)
