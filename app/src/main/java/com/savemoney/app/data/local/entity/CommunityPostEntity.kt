package com.savemoney.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "community_posts")
data class CommunityPostEntity(
    @PrimaryKey val id: String,
    val authorName: String,
    val authorAvatar: String = "",
    val title: String,
    val content: String,
    val strategyType: String,  // "50_30_20" | "ENVELOPE" | "ZERO_BASED" | "OTHER"
    val likes: Int = 0,
    val isLikedByMe: Boolean = false,
    val isSavedByMe: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val cachedAt: Long = System.currentTimeMillis()
)
