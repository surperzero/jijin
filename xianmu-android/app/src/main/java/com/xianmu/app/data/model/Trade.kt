package com.xianmu.app.data.model

data class Portfolio(
    val id: Long = 0,
    val userId: Long = 0,
    val name: String = "",
    val description: String? = null,
    val type: Int = 1,
    val initialAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val totalProfit: Double = 0.0,
    val profitRate: Double = 0.0,
    val visibility: Int = 0,
    val status: Int = 1
)

data class Position(
    val id: Long = 0,
    val portfolioId: Long = 0,
    val code: String = "",
    val name: String? = null,
    val type: Int = 0,
    val quantity: Double = 0.0,
    val avgCost: Double = 0.0,
    val currentPrice: Double = 0.0,
    val marketValue: Double = 0.0,
    val profit: Double = 0.0,
    val profitRate: Double = 0.0
)

data class TradeOrder(
    val id: Long = 0,
    val orderNo: String = "",
    val code: String = "",
    val name: String? = null,
    val direction: Int = 1,
    val quantity: Double = 0.0,
    val price: Double = 0.0,
    val amount: Double = 0.0,
    val status: Int = 1,
    val createdAt: String? = null
)
