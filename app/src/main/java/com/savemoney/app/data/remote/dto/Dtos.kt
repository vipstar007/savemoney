package com.savemoney.app.data.remote.dto

data class MarketPriceDto(
    val id: String,
    val itemName: String,
    val itemType: String,
    val currentPrice: Double,
    val previousPrice: Double,
    val unit: String,
    val region: String = "VN",
    val updatedAt: Long
)

data class CommunityPostDto(
    val id: String,
    val authorName: String,
    val authorAvatar: String = "",
    val title: String,
    val content: String,
    val strategyType: String,
    val likes: Int = 0,
    val createdAt: Long
)

data class CreatePostRequest(
    val title: String,
    val content: String,
    val strategyType: String,
    val authorName: String
)

data class LikeResponse(
    val id: String,
    val likes: Int,
    val isLiked: Boolean
)
