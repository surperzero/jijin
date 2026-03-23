package com.xianmu.app.data.remote

import com.xianmu.app.data.model.*
import retrofit2.http.*

interface MarketApi {
    @GET("market/stock/list")
    suspend fun getStockList(@Query("page") page: Int, @Query("size") size: Int): ApiResponse<PageData<StockInfo>>

    @GET("market/stock/{code}")
    suspend fun getStockDetail(@Path("code") code: String): ApiResponse<StockInfo>

    @GET("market/stock/{code}/kline")
    suspend fun getStockKline(@Path("code") code: String, @Query("period") period: String = "daily"): ApiResponse<List<KlinePoint>>

    @GET("market/stock/{code}/trends")
    suspend fun getStockTrends(@Path("code") code: String): ApiResponse<List<KlinePoint>>

    @GET("market/fund/list")
    suspend fun getFundList(@Query("page") page: Int, @Query("size") size: Int): ApiResponse<PageData<FundInfo>>

    @GET("market/fund/{code}")
    suspend fun getFundDetail(@Path("code") code: String): ApiResponse<FundInfo>

    @GET("market/fund/{code}/nav")
    suspend fun getFundNav(@Path("code") code: String): ApiResponse<List<FundNavPoint>>

    @GET("market/search")
    suspend fun search(@Query("keyword") keyword: String): ApiResponse<Map<String, Any>>
}
