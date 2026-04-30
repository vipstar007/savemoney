package com.savemoney.app.data.local.dao

import androidx.room.*
import com.savemoney.app.data.local.entity.CommunityPostEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CommunityPostDao {
    @Query("SELECT * FROM community_posts ORDER BY createdAt DESC")
    fun getAllPosts(): Flow<List<CommunityPostEntity>>

    @Query("SELECT * FROM community_posts WHERE strategyType = :type ORDER BY createdAt DESC")
    fun getPostsByType(type: String): Flow<List<CommunityPostEntity>>

    @Query("SELECT * FROM community_posts WHERE id = :id")
    suspend fun getPostById(id: String): CommunityPostEntity?

    @Query("SELECT * FROM community_posts WHERE isSavedByMe = 1 ORDER BY cachedAt DESC")
    fun getSavedPosts(): Flow<List<CommunityPostEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(posts: List<CommunityPostEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(post: CommunityPostEntity)

    @Update
    suspend fun update(post: CommunityPostEntity)

    @Query("UPDATE community_posts SET isLikedByMe = :liked, likes = likes + :delta WHERE id = :id")
    suspend fun updateLike(id: String, liked: Boolean, delta: Int)

    @Query("UPDATE community_posts SET isSavedByMe = :saved WHERE id = :id")
    suspend fun updateSaved(id: String, saved: Boolean)

    @Query("DELETE FROM community_posts WHERE cachedAt < :before")
    suspend fun deleteOlderThan(before: Long)
}
