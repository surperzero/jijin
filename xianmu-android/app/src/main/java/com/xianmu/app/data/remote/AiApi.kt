package com.xianmu.app.data.remote

import com.xianmu.app.data.model.ApiResponse
import retrofit2.http.*

data class AiChatMessage(
    val id: Long = 0,
    val sessionId: Long = 0,
    val role: String = "",
    val content: String = "",
    val createdAt: String? = null
)

data class AiChatSession(
    val id: Long = 0,
    val userId: Long = 0,
    val title: String = "",
    val createdAt: String? = null,
    val updatedAt: String? = null
)

data class AiQuota(
    val totalQuota: Int = 100,
    val usedQuota: Int = 0
)

data class AiDiagnoseResult(
    val portfolioId: Long = 0,
    val summary: String = "",
    val suggestions: List<String> = emptyList(),
    val riskScore: Int = 0,
    val createdAt: String? = null
)

interface AiApi {
    @POST("ai/chat")
    suspend fun chat(@Body data: Map<String, Any>): ApiResponse<AiChatMessage>

    @GET("ai/chat/history/{sessionId}")
    suspend fun getChatHistory(@Path("sessionId") sessionId: Long): ApiResponse<List<AiChatMessage>>

    @GET("ai/chat/sessions")
    suspend fun getChatSessions(): ApiResponse<List<AiChatSession>>

    @POST("ai/chat/session")
    suspend fun createSession(@Body data: Map<String, String>): ApiResponse<AiChatSession>

    @GET("ai/quota")
    suspend fun getQuota(): ApiResponse<AiQuota>

    @POST("ai/diagnose")
    suspend fun diagnose(@Body data: Map<String, Long>): ApiResponse<AiDiagnoseResult>
}
