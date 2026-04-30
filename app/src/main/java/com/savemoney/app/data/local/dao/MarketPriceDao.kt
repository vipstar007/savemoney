package com.savemoney.app.data.local.dao

import androidx.room.*
import com.savemoney.app.data.local.entity.MarketPriceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MarketPriceDao {
    @Query("SELECT * FROM market_prices ORDER BY updatedAt DESC")
    fun getAllPrices(): Flow<List<MarketPriceEntity>>

    @Query("SELECT * FROM market_prices WHERE itemType = :type ORDER BY updatedAt DESC")
    fun getPricesByType(type: String): Flow<List<MarketPriceEntity>>

    @Query("SELECT * FROM market_prices ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestUpdate(): MarketPriceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(prices: List<MarketPriceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(price: MarketPriceEntity)

    @Query("DELETE FROM market_prices")
    suspend fun clearAll()
}
