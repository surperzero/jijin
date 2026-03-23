package com.xianmu.app.data.model

data class WatchlistGroup(
    val id: Long = 0,
    val userId: Long = 0,
    val name: String = "",
    val sortOrder: Int = 0
)

data class WatchlistStock(
    val id: Long = 0,
    val groupId: Long = 0,
    val code: String = "",
    val name: String = "",
    val type: Int = 0,
    val currentPrice: Double = 0.0,
    val changePct: Double = 0.0
)
