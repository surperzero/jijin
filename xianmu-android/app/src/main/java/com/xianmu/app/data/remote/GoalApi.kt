package com.xianmu.app.data.remote

import com.xianmu.app.data.model.*
import retrofit2.http.*

interface GoalApi {
    @GET("goal/list")
    suspend fun getGoalList(): ApiResponse<List<Goal>>

    @GET("goal/{id}")
    suspend fun getGoalDetail(@Path("id") id: Long): ApiResponse<Goal>

    @POST("goal")
    suspend fun createGoal(@Body data: Map<String, Any>): ApiResponse<Goal>

    @PUT("goal/{id}")
    suspend fun updateGoal(@Path("id") id: Long, @Body data: Map<String, Any>): ApiResponse<Goal>

    @DELETE("goal/{id}")
    suspend fun deleteGoal(@Path("id") id: Long): ApiResponse<Any>

    @POST("goal/{id}/bindPortfolio")
    suspend fun bindPortfolio(@Path("id") id: Long, @Body data: Map<String, Long>): ApiResponse<Any>
}
