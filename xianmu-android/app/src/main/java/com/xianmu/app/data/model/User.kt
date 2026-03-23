package com.xianmu.app.data.model

data class User(
    val id: Long = 0,
    val username: String = "",
    val nickname: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val avatar: String? = null,
    val gender: Int = 0,
    val riskLevel: Int = 0,
    val status: Int = 1
)

data class LoginRequest(val username: String, val password: String)
data class RegisterRequest(val username: String, val password: String, val nickname: String? = null)
data class LoginResponse(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val username: String,
    val nickname: String?
)
