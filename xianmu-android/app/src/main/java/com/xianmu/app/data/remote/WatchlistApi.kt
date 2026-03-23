package com.xianmu.app.data.remote

import com.xianmu.app.data.model.*
import retrofit2.http.*

interface WatchlistApi {
    @GET("watchlist/groups")
    suspend fun getGroups(): ApiResponse<List<WatchlistGroup>>

    @POST("watchlist/group")
    suspend fun createGroup(@Body data: Map<String, String>): ApiResponse<WatchlistGroup>

    @PUT("watchlist/group/{id}")
    suspend fun updateGroup(@Path("id") id: Long, @Body data: Map<String, String>): ApiResponse<WatchlistGroup>

    @DELETE("watchlist/group/{id}")
    suspend fun deleteGroup(@Path("id") id: Long): ApiResponse<Any>

    @GET("watchlist/group/{groupId}/stocks")
    suspend fun getStocks(@Path("groupId") groupId: Long): ApiResponse<List<WatchlistStock>>

    @POST("watchlist/stock")
    suspend fun addStock(@Body data: Map<String, Any>): ApiResponse<WatchlistStock>

    @DELETE("watchlist/stock/{id}")
    suspend fun removeStock(@Path("id") id: Long): ApiResponse<Any>

    @GET("watchlist/check")
    suspend fun checkStock(@Query("code") code: String): ApiResponse<Boolean>
}
