package com.xianmu.app.data.remote

import com.xianmu.app.data.model.*
import retrofit2.http.*

interface TradeApi {
    @GET("trade/portfolio/list")
    suspend fun getPortfolioList(): ApiResponse<List<Portfolio>>

    @GET("trade/portfolio/{id}")
    suspend fun getPortfolioDetail(@Path("id") id: Long): ApiResponse<Portfolio>

    @POST("trade/portfolio")
    suspend fun createPortfolio(@Body data: Map<String, Any>): ApiResponse<Portfolio>

    @PUT("trade/portfolio/{id}")
    suspend fun updatePortfolio(@Path("id") id: Long, @Body data: Map<String, Any>): ApiResponse<Portfolio>

    @DELETE("trade/portfolio/{id}")
    suspend fun deletePortfolio(@Path("id") id: Long): ApiResponse<Any>

    @POST("trade/portfolio/{id}/refresh")
    suspend fun refreshPortfolio(@Path("id") id: Long): ApiResponse<Portfolio>

    @GET("trade/position/{portfolioId}")
    suspend fun getPositions(@Path("portfolioId") portfolioId: Long): ApiResponse<List<Position>>

    @POST("trade/order")
    suspend fun placeOrder(@Body data: Map<String, Any>): ApiResponse<TradeOrder>

    @POST("trade/order/stock")
    suspend fun placeStockOrder(@Body data: Map<String, Any>): ApiResponse<TradeOrder>

    @POST("trade/order/fund/buy")
    suspend fun buyFund(@Body data: Map<String, Any>): ApiResponse<TradeOrder>

    @POST("trade/order/fund/sell")
    suspend fun sellFund(@Body data: Map<String, Any>): ApiResponse<TradeOrder>

    @POST("trade/order/fund/dca")
    suspend fun createFundDca(@Body data: Map<String, Any>): ApiResponse<Any>

    @GET("trade/order/list")
    suspend fun getOrderList(@Query("page") page: Int, @Query("size") size: Int): ApiResponse<PageData<TradeOrder>>

    @GET("trade/order/portfolio/{portfolioId}")
    suspend fun getPortfolioOrders(@Path("portfolioId") portfolioId: Long, @Query("page") page: Int, @Query("size") size: Int): ApiResponse<PageData<TradeOrder>>
}
