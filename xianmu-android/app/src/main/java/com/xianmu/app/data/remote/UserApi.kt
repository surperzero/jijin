package com.xianmu.app.data.remote

import com.xianmu.app.data.model.*
import retrofit2.http.*

interface UserApi {
    @GET("user/profile")
    suspend fun getProfile(): ApiResponse<User>

    @PUT("user/profile")
    suspend fun updateProfile(@Body data: Map<String, Any>): ApiResponse<User>
}
