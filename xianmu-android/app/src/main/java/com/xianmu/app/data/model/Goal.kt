package com.xianmu.app.data.model

data class Goal(
    val id: Long = 0,
    val userId: Long = 0,
    val name: String = "",
    val targetAmount: Double = 0.0,
    val currentAmount: Double = 0.0,
    val deadline: String? = null,
    val portfolioId: Long? = null,
    val portfolioName: String? = null,
    val progress: Double = 0.0,
    val status: Int = 1,
    val createdAt: String? = null
)
