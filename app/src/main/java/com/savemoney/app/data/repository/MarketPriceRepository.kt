package com.savemoney.app.data.repository

import com.savemoney.app.data.local.dao.MarketPriceDao
import com.savemoney.app.data.local.entity.MarketPriceEntity
import com.savemoney.app.data.remote.api.MarketPriceApi
import com.savemoney.app.data.remote.dto.MarketPriceDto
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MarketPriceRepository @Inject constructor(
    private val dao: MarketPriceDao,
    private val api: MarketPriceApi
) {
    fun getAllPrices(): Flow<List<MarketPriceEntity>> = dao.getAllPrices()

    suspend fun getLatestUpdate(): MarketPriceEntity? = dao.getLatestUpdate()

    suspend fun refreshPrices(): Result<Unit> = runCatching {
        val dtos = api.getMarketPrices()
        val entities = dtos.map { it.toEntity() }
        dao.clearAll()
        dao.insertAll(entities)
    }

    // Fallback: provide mock data when offline
    fun getMockPrices(): List<MarketPriceEntity> = listOf(
        MarketPriceEntity("fuel_ron95", "Xăng RON 95", "FUEL", 21500.0, 20800.0, "₫/lít"),
        MarketPriceEntity("fuel_e5", "Xăng E5 RON 92", "FUEL", 20700.0, 20300.0, "₫/lít"),
        MarketPriceEntity("electricity_block1", "Điện (0-50 kWh)", "ELECTRICITY", 1728.0, 1728.0, "₫/kWh"),
        MarketPriceEntity("electricity_block2", "Điện (51-100 kWh)", "ELECTRICITY", 1786.0, 1786.0, "₫/kWh"),
        MarketPriceEntity("gas_12kg", "Gas bình 12kg", "GAS", 385000.0, 360000.0, "₫/bình"),
        MarketPriceEntity("rice_plain", "Gạo tẻ thường", "FOOD", 20000.0, 18500.0, "₫/kg"),
    )

    private fun MarketPriceDto.toEntity() = MarketPriceEntity(
        id = id,
        itemName = itemName,
        itemType = itemType,
        currentPrice = currentPrice,
        previousPrice = previousPrice,
        unit = unit,
        region = region,
        updatedAt = updatedAt
    )
}
