package com.xianmu.app.data.remote

import com.xianmu.app.data.model.*
import retrofit2.http.*

interface SocialApi {
    @GET("social/post/list")
    suspend fun getPostList(@Query("page") page: Int, @Query("size") size: Int): ApiResponse<PageData<Post>>

    @GET("social/post/{id}")
    suspend fun getPostDetail(@Path("id") id: Long): ApiResponse<Post>

    @POST("social/post")
    suspend fun publishPost(@Body data: Map<String, Any>): ApiResponse<Post>

    @GET("social/post/{id}/comments")
    suspend fun getComments(@Path("id") postId: Long, @Query("page") page: Int, @Query("size") size: Int): ApiResponse<PageData<Comment>>

    @POST("social/post/{id}/comment")
    suspend fun addComment(@Path("id") postId: Long, @Body data: Map<String, String>): ApiResponse<Comment>

    @POST("social/post/{id}/like")
    suspend fun likePost(@Path("id") id: Long): ApiResponse<Any>

    @DELETE("social/post/{id}/like")
    suspend fun unlikePost(@Path("id") id: Long): ApiResponse<Any>

    @POST("social/user/{id}/follow")
    suspend fun followUser(@Path("id") userId: Long): ApiResponse<Any>

    @DELETE("social/user/{id}/follow")
    suspend fun unfollowUser(@Path("id") userId: Long): ApiResponse<Any>

    @GET("news/flash")
    suspend fun getFlashNews(): ApiResponse<List<FlashNews>>
}
