package com.savemoney.app.data.remote.api

import com.savemoney.app.data.remote.dto.CommunityPostDto
import com.savemoney.app.data.remote.dto.CreatePostRequest
import com.savemoney.app.data.remote.dto.LikeResponse
import retrofit2.http.*

interface CommunityApi {
    @GET("api/strategies")
    suspend fun getStrategies(
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20,
        @Query("type") type: String? = null
    ): List<CommunityPostDto>

    @GET("api/strategies/{id}")
    suspend fun getStrategyById(@Path("id") id: String): CommunityPostDto

    @POST("api/strategies")
    suspend fun createStrategy(@Body request: CreatePostRequest): CommunityPostDto

    @POST("api/strategies/{id}/like")
    suspend fun likeStrategy(@Path("id") id: String): LikeResponse
}
