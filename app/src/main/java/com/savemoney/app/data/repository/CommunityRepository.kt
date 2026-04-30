package com.savemoney.app.data.repository

import com.savemoney.app.data.local.dao.CommunityPostDao
import com.savemoney.app.data.local.entity.CommunityPostEntity
import com.savemoney.app.data.remote.api.CommunityApi
import com.savemoney.app.data.remote.dto.CreatePostRequest
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CommunityRepository @Inject constructor(
    private val dao: CommunityPostDao,
    private val api: CommunityApi
) {
    fun getAllPosts(): Flow<List<CommunityPostEntity>> = dao.getAllPosts()
    fun getSavedPosts(): Flow<List<CommunityPostEntity>> = dao.getSavedPosts()

    suspend fun refreshPosts(type: String? = null): Result<Unit> = runCatching {
        val dtos = api.getStrategies(type = type)
        val entities = dtos.map {
            CommunityPostEntity(
                id = it.id,
                authorName = it.authorName,
                authorAvatar = it.authorAvatar,
                title = it.title,
                content = it.content,
                strategyType = it.strategyType,
                likes = it.likes,
                createdAt = it.createdAt
            )
        }
        dao.insertAll(entities)
    }

    suspend fun createPost(request: CreatePostRequest): Result<CommunityPostEntity> = runCatching {
        val dto = api.createStrategy(request)
        val entity = CommunityPostEntity(
            id = dto.id,
            authorName = dto.authorName,
            title = dto.title,
            content = dto.content,
            strategyType = dto.strategyType,
            createdAt = dto.createdAt
        )
        dao.insert(entity)
        entity
    }

    suspend fun likePost(id: String): Result<Unit> = runCatching {
        val response = api.likeStrategy(id)
        dao.updateLike(id, response.isLiked, if (response.isLiked) 1 else -1)
    }

    suspend fun savePost(id: String, saved: Boolean) = dao.updateSaved(id, saved)
}
