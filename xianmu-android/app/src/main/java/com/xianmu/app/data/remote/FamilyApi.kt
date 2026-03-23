package com.xianmu.app.data.remote

import com.xianmu.app.data.model.ApiResponse
import retrofit2.http.*

data class Family(
    val id: Long = 0,
    val name: String = "",
    val ownerId: Long = 0,
    val inviteCode: String = "",
    val memberCount: Int = 0,
    val createdAt: String? = null
)

data class FamilyMember(
    val id: Long = 0,
    val familyId: Long = 0,
    val userId: Long = 0,
    val nickname: String = "",
    val role: String = "member",
    val joinedAt: String? = null
)

interface FamilyApi {
    @GET("family")
    suspend fun getFamily(): ApiResponse<Family>

    @POST("family")
    suspend fun createFamily(@Body data: Map<String, String>): ApiResponse<Family>

    @POST("family/join")
    suspend fun joinFamily(@Body data: Map<String, String>): ApiResponse<Family>

    @GET("family/members")
    suspend fun getMembers(): ApiResponse<List<FamilyMember>>

    @DELETE("family/member/{userId}")
    suspend fun removeMember(@Path("userId") userId: Long): ApiResponse<Any>

    @GET("family/inviteCode")
    suspend fun getInviteCode(): ApiResponse<String>
}
