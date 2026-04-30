package com.savemoney.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "market_prices")
data class MarketPriceEntity(
    @PrimaryKey val id: String,          // e.g. "fuel_ron95_hcm"
    val itemName: String,
    val itemType: String,                // "FUEL" | "ELECTRICITY" | "FOOD" | "GAS" | "OTHER"
    val currentPrice: Double,
    val previousPrice: Double,
    val unit: String,                    // "VND/lít", "VND/kWh"
    val region: String = "VN",
    val updatedAt: Long = System.currentTimeMillis()
)
