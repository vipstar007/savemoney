package com.savemoney.app.data.remote.api

import com.savemoney.app.data.remote.dto.MarketPriceDto
import retrofit2.http.GET
import retrofit2.http.Query

interface MarketPriceApi {
    // Uses a free mock/public endpoint; replace with real provider
    @GET("api/market-prices")
    suspend fun getMarketPrices(
        @Query("region") region: String = "VN"
    ): List<MarketPriceDto>
}
