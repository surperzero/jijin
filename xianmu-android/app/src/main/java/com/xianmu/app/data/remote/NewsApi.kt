package com.xianmu.app.data.remote

import com.xianmu.app.data.model.*
import retrofit2.http.*

data class NewsItem(
    val id: Long = 0,
    val title: String = "",
    val summary: String = "",
    val source: String = "",
    val url: String? = null,
    val publishTime: String? = null
)

interface NewsApi {
    @GET("news/list")
    suspend fun getNewsList(@Query("page") page: Int, @Query("size") size: Int): ApiResponse<PageData<NewsItem>>
}
